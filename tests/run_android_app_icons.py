"""Check alias switching, PNG writes and the pin receiver in an isolated emulator app."""
import re
import sys
import xml.etree.ElementTree as ET

from run_android_formatting import ROOT, run_instrumentation, source

PACKAGE = 'app.materialless.launchertest'
ANDROID = '{http://schemas.android.com/apk/res/android}'


def components():
    manifest = ET.parse(ROOT / 'TMessagesProj/src/main/AndroidManifest.xml')
    entries = ['<activity android:name=".LaunchActivity" android:exported="true"/>']
    for alias in manifest.findall('application/activity-alias'):
        if not any(c.get(ANDROID + 'name') == 'android.intent.category.LAUNCHER' for c in alias.findall('intent-filter/category')):
            continue
        name = alias.attrib[ANDROID + 'name']
        enabled = alias.attrib[ANDROID + 'enabled']
        entries.append(f'''<activity-alias android:name="{name}" android:enabled="{enabled}"
            android:targetActivity=".LaunchActivity" android:exported="true">
            <intent-filter><action android:name="android.intent.action.MAIN"/>
                <category android:name="android.intent.category.LAUNCHER"/></intent-filter>
        </activity-alias>''')
    receiver = next(r for r in manifest.findall('application/receiver')
                    if r.get(ANDROID + 'name') == 'app.exteraless.appicons.CustomAppIcon$PinResultReceiver')
    assert receiver.attrib[ANDROID + 'exported'] == 'false'
    entries.append('<receiver android:name=".CustomAppIcon$PinResultReceiver" android:exported="false"/>')
    return '\n'.join(entries)


def generate(out):
    def write(name, text):
        (out / (name + '.java')).write_text(f'package {PACKAGE};\n' + text, encoding='utf-8')

    for relative in ('org/telegram/ui/LauncherIconController', 'app/exteraless/appicons/CustomAppIcon'):
        code = re.sub(r'^(?:package |import org\.telegram\.).*$', '', source(relative + '.java'), flags=re.M)
        code = re.sub(r'\bR\.\w+\.\w+', '0', code)
        write(relative.split('/')[-1], code)
    write('LaunchActivity', 'public class LaunchActivity extends android.app.Activity {}')
    write('LauncherTest', (ROOT / 'tests/android/LauncherTest.java').read_text(encoding='utf-8'))


if __name__ == '__main__':
    run_instrumentation(sys.argv[1], PACKAGE, 'LauncherTest', 'launcher', generate, components=components())
