"""Exercise a recycled plugin setting with the production SeekBar callbacks."""
import re
import sys

from run_android_formatting import ROOT, run_instrumentation, source

PACKAGE = 'app.materialless.slidertest'


def generate(out):
    cell = source('app/exteraless/plugins/ui/PluginSliderCell.java')
    cell = re.sub(r'^(?:package |import (?:org\.telegram|app\.exteraless)\.).*$', '', cell, flags=re.M)
    (out / 'PluginSliderCell.java').write_text('package ' + PACKAGE + ';\n' + cell, encoding='utf-8')
    test = ROOT / 'tests/android/PluginSliderTest.java'
    (out / test.name).write_bytes(test.read_bytes())


if __name__ == '__main__':
    run_instrumentation(sys.argv[1], PACKAGE, 'PluginSliderTest', 'slider', generate)
