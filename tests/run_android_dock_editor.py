"""Run the dock editor, its SharedPreferences, icon resources and shape picker on Android."""
import re
import shutil
import sys
from pathlib import Path

from run_android_formatting import JAVA, ROOT, run_instrumentation, source

PACKAGE = 'app.materialless.docktest'


def generate(out):
    def write(name, code):
        code = re.sub(r'^(package |import (org.telegram|app.exteraless|androidx|tw.nekomimi|xyz.nextalone)\.).*$', '', code, flags=re.M)
        code = code.replace('org.telegram.messenger.AndroidUtilities', PACKAGE + '.AndroidUtilities')
        code = code.replace('org.telegram.messenger.LocaleController', PACKAGE + '.LocaleController')
        code = re.sub(r'(?<!android\.)R\.string\.(\w+)', r'"\1"', code)
        code = code.replace('@Nullable', '').replace('@NonNull', '')
        (out / (name + '.java')).write_text('package ' + PACKAGE + ';\n' + code, encoding='utf-8')

    for name in ('FloatingDockEditor', 'FloatingDockStyle', 'FloatingDockConfig', 'FloatingDockIcons'):
        code = source('app/exteraless/appearance/' + name + '.java')
        if name == 'FloatingDockEditor':
            code = code.replace('    private ', '    ')
        write(name, code)
    write('IconsResources', source('tw/nekomimi/nekogram/ui/icons/IconsResources.java'))
    write('IconPickerView', source('app/exteraless/icons/picker/IconPickerView.java'))
    write('DockEditorTest', (ROOT / 'tests/android/DockEditorTest.java').read_text(encoding='utf-8'))
    dest = out / 'res/drawable-xhdpi'
    dest.mkdir(parents=True)
    for name in ('ic_ab_back', 'msg_reset', 'msg_discussion', 'menu_chats', 'msg_edit', 'msg_close', 'msg_photoeditor'):
        file = next((JAVA.parent / 'res/drawable-xhdpi').glob(name + '.*'))
        shutil.copyfile(file, dest / file.name)


if __name__ == '__main__':
    run_instrumentation(sys.argv[1], PACKAGE, 'DockEditorTest', 'dock', generate, screenshots=Path(sys.argv[2]),
                        components='<activity android:name=".DockEditorTest$Host" android:theme="@android:style/Theme.Material.Light.NoActionBar"/>')
