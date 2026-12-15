"""Draw the production typing effects on Android with a controllable cursor clock."""
import re
import sys
from pathlib import Path

from run_android_formatting import JAVA, run_instrumentation

PACKAGE = 'app.materialless.typingtest'


def generate(out):
    for path in (JAVA / 'app/exteraless/textanimation').glob('*.java'):
        code = path.read_text(encoding='utf-8')
        code = re.sub(r'^(?:package |import (?:org\.telegram|app\.exteraless)\.).*$', '', code, flags=re.M)
        code = code.replace('app.exteraless.appearance.MaterialMotion.', 'MaterialMotion.')
        if path.stem == 'CursorRenderer':
            code = re.sub(r'(?:System\.currentTimeMillis|(?:android\.os\.)?SystemClock\.uptimeMillis)\(\)', 'Clock.now', code)
        if path.stem == 'TextAnimationCore':
            code = code.replace('    private ', '    ')
        (out / path.name).write_text('package ' + PACKAGE + ';\n' + code, encoding='utf-8')
    test = Path(__file__).with_name('android') / 'TypingTest.java'
    (out / test.name).write_bytes(test.read_bytes())


if __name__ == '__main__':
    run_instrumentation(sys.argv[1], PACKAGE, 'TypingTest', 'typing', generate, screenshots=Path(sys.argv[2]),
                        components='<activity android:name=".TypingTest$Host" android:theme="@android:style/Theme.Material.Light.NoActionBar"/>')
