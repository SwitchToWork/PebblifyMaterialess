"""Exercise real AccountManager and ContactsProvider on an emulator with a separate account type."""
import re
import sys
import xml.etree.ElementTree as ET

from java_source import java_block
from run_android_formatting import ROOT, between, run_instrumentation, source

PACKAGE = 'app.materialless.contactstest'
MAIN = ROOT / 'TMessagesProj/src/main'
ANDROID = '{http://schemas.android.com/apk/res/android}'
APP_ID = re.search(r'^APP_PACKAGE=(\S+)', (ROOT / 'gradle.properties').read_text(encoding='utf-8'), re.M)[1]


def components():
    manifest = ET.parse(MAIN / 'AndroidManifest.xml')
    entries = []
    for service in manifest.findall('application/service'):
        if service.get(ANDROID + 'name') in ('.AuthenticatorService', '.ContactsSyncAdapterService'):
            entries.append(ET.tostring(service, encoding='unicode'))
    for kind, name in [('activity', 'LaunchActivity'), ('activity-alias', 'CallsActivity')]:
        original = next(a for a in manifest.findall('application/' + kind)
                        if a.get(ANDROID + 'name') == 'org.telegram.ui.' + name)
        element = ET.Element(kind, {ANDROID + 'name': '.' + name, ANDROID + 'exported': 'true'})
        if kind == 'activity-alias':
            element.set(ANDROID + 'targetActivity', '.LaunchActivity')
        for f in original.findall('intent-filter'):
            if any(d.get(ANDROID + 'mimeType', '').startswith('vnd.android.cursor.item/vnd.') for d in f.findall('data')):
                element.append(f)
        entries.append(ET.tostring(element, encoding='unicode'))
    return '\n'.join(entries).replace(APP_ID, PACKAGE)


def generate(out):
    def write(name, code):
        (out / (name + '.java')).write_text(f'package {PACKAGE};\n' + code, encoding='utf-8')

    xml = out / 'res/xml'
    xml.mkdir(parents=True)
    for name in ('auth', 'sync_contacts', 'contacts'):
        resource = (MAIN / f'res/xml/{name}.xml').read_text(encoding='utf-8')
        resource = re.sub(r'@mipmap/\w+', '@android:drawable/sym_def_app_icon', resource)
        resource = resource.replace('@string/AppName', 'Contacts test').replace('android:accountPreferences="@xml/auth_menu"', '')
        assert APP_ID in resource
        (xml / f'{name}.xml').write_text(resource.replace(APP_ID, PACKAGE), encoding='utf-8')
    for path in ('org/telegram/messenger/AuthenticatorService', 'org/telegram/messenger/ContactsSyncAdapterService',
                 'app/exteraless/contacts/SystemContacts'):
        code = re.sub(r'^(?:package |import (?:org\.telegram|tw\.nekomimi)\.).*$', '', source(path + '.java'), flags=re.M)
        write(path.split('/')[-1], code)
    controller = source('org/telegram/messenger/ContactsController.java')
    fields = between(controller, 'public class ContactsController extends BaseController {', 'private boolean loadingContacts;').split('{', 1)[1]
    methods = (fields + between(controller, '    private static final String[] projectionPhones', '    private static final String[] projectionNames')
               + java_block(controller, 'private static LongSparseArray<String> phoneAccountTypes(')
               + between(controller, '    public void checkAppAccount()', '    public void checkContacts()')
               + between(controller, '    private void performWriteContactsToPhoneBookInternal(', '    private void applyContactsUpdates(')
               + between(controller, '    public long addContactToPhoneBook(', '    protected void markAsContacted(')
               + between(controller, '    public void createOrUpdateConnectionServiceContact(', '    public static String formatName(TLObject')
               + java_block(controller, 'public static String formatName(String firstName, String lastName)')
               + java_block(controller, 'public static String formatName(String firstName, String lastName, int maxLength)'))
    write('LaunchActivity', 'public class LaunchActivity extends android.app.Activity {}')
    template = (ROOT / 'tests/android/PhoneBookTest.java').read_text(encoding='utf-8')
    write('PhoneBookTest', template.replace('// CONTROLLER', methods).replace('APPLICATION_PACKAGE', PACKAGE))


if __name__ == '__main__':
    for target in (36, 37):
        print(f'Target SDK {target}', flush=True)
        run_instrumentation(sys.argv[1], PACKAGE, 'PhoneBookTest', 'contacts', generate, components=components(),
                            permissions=('android.permission.READ_CONTACTS', 'android.permission.WRITE_CONTACTS'), target=target)
