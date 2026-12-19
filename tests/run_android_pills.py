"""Drive the real PillStackView with Android touch events and frame callbacks."""
import re
import sys

from run_android_formatting import ROOT, run_instrumentation, source

PACKAGE = 'app.materialless.pilltest'


def generate(out):
    view = source('app/exteraless/pillstack/PillStackView.java')
    view = re.sub(r'^(?:package |import (?:org.telegram|app.exteraless)\.).*$', '', view, flags=re.M)
    test = (ROOT / 'tests/android/PillStackTest.java').read_text('utf-8')
    for name, code in [('PillStackTest', test), ('PillStackView', view)]:
        (out / (name + '.java')).write_text(f'package {PACKAGE};\n' + code, 'utf-8')


if __name__ == '__main__':
    run_instrumentation(sys.argv[1], PACKAGE, 'PillStackTest', 'pill stack', generate)
