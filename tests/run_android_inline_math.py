"""Exercise actual EditText filters, input connection, calculator and asynchronous suggestions."""
import re
import sys
from pathlib import Path

from run_android_formatting import run_instrumentation, source

PACKAGE = 'app.materialless.inlinetest'


def generate(out):
    for name in ('InlineMathController', 'InlineResults', 'MathExpression', 'InlineCurrencies', 'InlineOptions',
                 'InlineTime', 'InlineUnits', 'GhostTextLayout', 'MathRevealAnimation', 'CalcmulaCurrency'):
        code = source('app/exteraless/math/' + name + '.java')
        code = re.sub(r'^(?:package |import (?:androidx|app\.exteraless|org\.telegram)\.).*$', '', code, flags=re.M)
        code = code.replace('app.exteraless.appearance.MaterialMotion.', 'MaterialMotion.')
        code = code.replace('    private ', '    ')
        (out / (name + '.java')).write_text('package ' + PACKAGE + ';\n' + code, 'utf-8')
    for name in ('InlineTest.java', 'InlineAdapters.java'):
        (out / name).write_bytes((Path(__file__).with_name('android') / name).read_bytes())


if __name__ == '__main__':
    run_instrumentation(sys.argv[1], PACKAGE, 'InlineTest', 'inline', generate,
                        components='<activity android:name=".InlineTest$Host" android:theme="@android:style/Theme.Material.Light.NoActionBar"/>')
