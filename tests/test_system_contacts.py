"""Run the phone book, account reconciliation, intent and cache paths on synthetic profiles."""
import os
import re
import shutil
import subprocess
import xml.etree.ElementTree as ET
from pathlib import Path

import pytest

from java_source import java_block

ROOT = Path(__file__).resolve().parents[1]
MAIN = ROOT / 'TMessagesProj/src/main'
JAVA = MAIN / 'java'
TELEGRAM = JAVA / 'org/telegram'
PACKAGE = re.search(r'^APP_PACKAGE=(\S+)', (ROOT / 'gradle.properties').read_text(encoding='utf-8'), re.M)[1]
ANDROID = '{http://schemas.android.com/apk/res/android}'
MIME = 'vnd.android.cursor.item/vnd.' + PACKAGE + '.android.'


@pytest.mark.parametrize('resource,selector,attribute', [
    ('auth', '.', 'accountType'), ('sync_contacts', '.', 'accountType'),
    ('auth_menu', 'PreferenceScreen/intent', 'targetPackage'),
])
def test_account_package(resource, selector, attribute):
    assert ET.parse(MAIN / f'res/xml/{resource}.xml').find(selector).get(ANDROID + attribute) == PACKAGE


@pytest.mark.parametrize('kind', ['profile', 'call', 'call.video'])
def test_contact_actions(kind):
    manifest = ET.parse(MAIN / 'AndroidManifest.xml')
    endpoint = 'activity' if kind == 'profile' else 'activity-alias'
    target = 'org.telegram.ui.' + ('LaunchActivity' if kind == 'profile' else 'CallsActivity')
    filters = [f for a in manifest.findall('application/' + endpoint) if a.get(ANDROID + 'name') == target
               for f in a.findall('intent-filter') if any(action.get(ANDROID + 'name') == 'android.intent.action.VIEW'
                                                       for action in f.findall('action'))]
    assert MIME + kind in {d.get(ANDROID + 'mimeType') for f in filters for d in f.findall('data')}
    kinds = ET.parse(MAIN / 'res/xml/contacts.xml').findall('ContactsDataKind')
    assert [d.get(ANDROID + 'mimeType') for d in kinds].count(MIME + kind) == 1


def between(text, start, end):
    return text[text.index(start):text.index(end, text.index(start))]


def controller_code():
    controller = (TELEGRAM / 'messenger/ContactsController.java').read_text(encoding='utf-8')
    return (between(controller, 'public class ContactsController extends BaseController {', 'private boolean loadingContacts;')
            .split('{', 1)[1]
            + between(controller, '    public void checkAppAccount()', '    public void checkContacts()')
            + java_block(controller, 'public void deleteAllContacts(')
            + between(controller, '    private void performWriteContactsToPhoneBookInternal(', '    private void applyContactsUpdates(')
            + between(controller, '    public long addContactToPhoneBook(', '    protected void markAsContacted(')
            + java_block(controller, 'public void deleteContact(final ArrayList')
            + java_block(controller, 'public static String formatName(String firstName, String lastName)')
            + java_block(controller, 'public static String formatName(String firstName, String lastName, int maxLength)'))


@pytest.fixture(scope='module')
def classes(tmp_path_factory):
    if not shutil.which('javac'):
        pytest.skip('JDK required')
    cache = Path(os.environ.get('GRADLE_USER_HOME', Path.home() / '.gradle')) / 'caches/modules-2/files-2.1'
    jars = sorted((cache / 'org.xerial/sqlite-jdbc').glob('*/*/sqlite-jdbc-*.jar'))
    if not jars:
        pytest.skip('SQLite JDBC from the Gradle cache required')
    out = tmp_path_factory.mktemp('system-contacts')
    launch = (TELEGRAM / 'ui/LaunchActivity.java').read_text(encoding='utf-8')
    route = java_block(launch, 'if (cursor.moveToFirst())', 'try (Cursor cursor = getContentResolver().query(intent.getData()')
    storage = (TELEGRAM / 'messenger/MessagesStorage.java').read_text(encoding='utf-8')
    sql = (between(storage, '    public void putContacts(', '    public void putCachedPhoneBook(')
           + java_block(storage, 'public void getContacts()'))
    schema = '\n'.join('execute("' + statement + '");' for statement in re.findall(
        r'"(CREATE TABLE (?:contacts|user_phones_v7)\([^"]+)"', storage))
    helper = JAVA / 'app/exteraless/contacts/SystemContacts.java'
    owners = helper.read_text(encoding='utf-8') if helper.exists() else ''
    owners = owners[owners.find('public final class SystemContacts'):].replace('public final class', 'static final class', 1)
    utilities = (TELEGRAM / 'messenger/Utilities.java').read_text(encoding='utf-8')
    template = (ROOT / 'tests/android/SystemContactsTest.java').read_text(encoding='utf-8')
    code = (template.replace('// ACCOUNT_HELPER', owners).replace('// CONTROLLER', controller_code())
            .replace('// ROUTE', route).replace('// STORAGE', sql).replace('// SCHEMA', schema)
            .replace('// PARSE', java_block(utilities, 'public static Integer parseInt(CharSequence value)'))
            .replace('APPLICATION_PACKAGE', PACKAGE))
    path = out / 'SystemContactsTest.java'
    path.write_text(code, encoding='utf-8')
    subprocess.run(['javac', '-encoding', 'UTF-8', '-d', out, path], check=True)
    return os.pathsep.join(map(str, [out, jars[-1]]))


@pytest.mark.parametrize('scenario', [
    'same-name', 'name-order', 'rename', 'empty-name', 'legacy-number', 'legacy-reverse', 'legacy-conflict',
    'test-server', 'create-denied', 'create-error', 'locked', 'incomplete', 'disabled', 'disable-both',
    'reenable', 'hidden', 'logout', 'rename-restart', 'route-local', 'route-long', 'route-name', 'route-audio',
    'route-video', 'route-ambiguous', 'route-logged-out', 'route-hidden', 'route-disabled', 'route-foreign',
    'route-missing', 'route-zero', 'route-numeric-name', 'route-wrong-kind', 'delete-disabled', 'delete-numeric',
    'delete-named', 'delete-stale', 'delete-ui-stale', 'delete-error', 'shared-peer', 'duplicates', 'batch-duplicates',
    'failed-replace', 'failed-migration', 'migration-retry', 'late-write', 'write-switch', 'write-disabled',
    'single-delete', 'single-stale', 'single-queued', 'cache-long', 'cache-deletes', 'cache-leading-zero', 'cache-mixed',
])
def test_system_contacts(classes, scenario):
    subprocess.run(['java', '-ea', '-cp', classes, 'SystemContactsTest', scenario], check=True, timeout=15)
