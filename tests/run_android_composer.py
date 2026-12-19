"""Exercise the input plate with Android views in the same creation order as ChatActivityEnterView."""
import re
import shutil
import sys
from pathlib import Path

from java_source import java_block
from run_android_formatting import JAVA, ROOT, between, run_instrumentation, source

PACKAGE = 'app.materialless.composertest'


def generate(out):
    def write(name, code):
        code = re.sub(r'^(package |import (org.telegram|app.exteraless|tw.nekomimi)\.).*$', '', code, flags=re.M)
        code = re.sub(r'app\.exteraless\.(components|appearance)\.', '', code)
        code = code.replace('org.telegram.messenger.R.id.materialless_input_plate_state', '0x7f010001')
        code = re.sub(r'R\.string\.(\w+)', r'"\1"', code)
        (out / (name + '.java')).write_text('package ' + PACKAGE + ';\n' + code, encoding='utf-8')

    for name in ('ComposerActionState', 'ComposerActionButton', 'ChatActivityEnterViewStaticIconView', 'VerticalImageSpan'):
        write(name, source('app/exteraless/components/' + name + '.java'))
    plate = source('app/exteraless/appearance/InputPlate.java')
    plate = plate.replace(java_block(plate, 'private static void setSystemBarHidden('),
                          'private static void setSystemBarHidden(ChatActivityEnterView v, boolean hidden) {}')
    write('InputPlate', plate)
    enter = source('org/telegram/ui/Components/ChatActivityEnterView.java')
    test = (ROOT / 'tests/android/ComposerLayoutTest.java').read_text(encoding='utf-8')
    animated = source('org/telegram/ui/Components/ChatActivityEnterViewAnimatedIconView.java')
    test = test.replace('// ICON STATES', java_block(animated, 'public enum State'))
    test = test.replace('// FORMAT MODE', between(enter, '    private boolean staticEmojiButtonFormatMode;', '    private boolean drawDictTrashInEmojiButton('))
    methods = [java_block(enter, sig) for sig in ('public enum BotMenuButtonType', 'public boolean hasBotWebView()',
               'private void updateBotButton(', 'private void beginDelayedTransition()',
               'public app.exteraless.components.ComposerActionButton updatePlateComposerAction(')]
    methods += [java_block(enter, sig) for sig in ('public boolean canShowPlateAction(',
                'private boolean plateOwnsBotMenu(', 'private void resetPlateBotMenu(')]
    measure = between(enter, 'int wasHeight = textFieldContainer.getMeasuredHeight();', '        updateBotCommandsMenuContainerTopPadding();')
    dialog = between(enter, 'public void setDialogId(long id, int account) {', '        dialog_id = id;')
    test = test.replace('// PRODUCTION', '\n'.join(methods)).replace('// MARGINS', measure)
    test = test.replace('// DIALOG', dialog + 'dialog_id = id; currentAccount = account; }')
    write('ComposerLayoutTest', test)
    dest = out / 'res/drawable-xhdpi'
    dest.mkdir(parents=True)
    for name in ('input_notify_on', 'input_smile', 'input_bot1', 'input_bot2', 'msg_input_attach2', 'msg_input_gift', 'msg_send',
                 'input_mic_pressed', 'input_video_pressed', 'msg_sticker', 'input_keyboard', 'msg_gif', 'ic_ab_other', 'search_arrow', 'msg_edit'):
        file = next((JAVA.parent / 'res/drawable-xhdpi').glob(name + '.*'))
        shutil.copyfile(file, dest / file.name)


if __name__ == '__main__':
    run_instrumentation(sys.argv[1], PACKAGE, 'ComposerLayoutTest', 'composer', generate, screenshots=Path(sys.argv[2]),
                        components='<activity android:name=".ComposerLayoutTest$Host" android:theme="@android:style/Theme.Material.Light.NoActionBar"/>')
