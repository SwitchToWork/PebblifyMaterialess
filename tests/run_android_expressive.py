"""Render production profile controls, About and the release sheet in an isolated emulator app."""
import io
import re
import shutil
import sys
import tempfile
import zipfile
from pathlib import Path

from java_source import java_block
from run_android_formatting import GRADLE, JAVA, ROOT, between, run_instrumentation, source

PACKAGE = 'app.materialless.expressivetest'


def generate(out):
    def write(name, code):
        (out / f'{name}.java').write_text(f'package {PACKAGE};\n' + code, encoding='utf-8')

    icons = set()
    for path in ('settingslist/ExpressiveStyle', 'settingslist/ExpressiveProfile', 'settingslist/ExpressiveAbout',
                 'updater/ChangelogEntries', 'updater/ExpressiveChangelog'):
        code = source('app/exteraless/' + path + '.java')
        code = re.sub(r'^(?:package |import (?:org.telegram|app.exteraless|androidx.annotation)\.).*$', '', code, flags=re.M)
        code = re.sub(r'import static (?:org.telegram.messenger|org.telegram.ui.Components|app.exteraless.\w+)\.',
                      f'import static {PACKAGE}.', code)
        icons.update(re.findall(r'R.drawable.(\w+)', code))
        write(path.split('/')[1], code.replace('@NonNull ', '').replace('R.string.AddMember', '1'))

    for icon in icons:
        candidates = [p for folder in ('drawable', 'drawable-xxhdpi', 'drawable-xhdpi', 'drawable-mdpi')
                      for p in (JAVA.parent / 'res' / folder).glob(icon + '.*')]
        assert candidates, icon
        path = candidates[0]
        dest = out / 'res' / path.parent.name
        dest.mkdir(exist_ok=True, parents=True)
        shutil.copyfile(path, dest / path.name)

    settings = source('app/exteraless/settingslist/ExpressiveSettings.java')
    actions = source('org/telegram/ui/Components/ProfileActionsView.java')
    update = source('app/exteraless/updater/UpdateSheet.java')
    about = source('app/exteraless/settings/MateriallessAboutActivity.java')
    keys = '\n'.join(re.findall(r'public static final int KEY_\w+ = \d+;', actions))
    write('Adapters', '''import android.graphics.*;
import android.text.*;
import android.text.style.*;
import android.view.View;
import java.util.regex.*;
class AndroidUtilities {
    static float density;
    static int dp(float x) { return (int)Math.ceil(density * x); }
    static Typeface regular() { return Typeface.DEFAULT; }
    static Typeface bold() { return Typeface.DEFAULT_BOLD; }
    static Typeface mono() { return Typeface.MONOSPACE; }
}
class FloatingDockConfig {
    static boolean ru;
    static String tr(String ru, String en) { return FloatingDockConfig.ru ? ru : en; }
}
class LocaleController {
    static boolean isRTL;
    static String getString(int id) {return FloatingDockConfig.tr("Добавить участника", "Add member");}
}
class Emoji {static CharSequence replaceEmoji(CharSequence text, Object metrics, boolean value) {return text;}}
class Theme {
    interface ResourcesProvider {}
    static boolean dark;
    static final int key_windowBackgroundGray=1, key_featuredStickers_addButton=2, key_featuredStickers_unread=3,
        key_windowBackgroundWhite=4, key_windowBackgroundWhiteBlackText=5, key_windowBackgroundWhiteGrayText=6;
    static Theme getActiveTheme() {return new Theme();}
    boolean isMonetNight() {return false;}
    static boolean isCurrentThemeDark() {return dark;}
    static int getColor(int key, ResourcesProvider ignored) {
        switch(key) {
            case 1: return dark ? 0xff16110e : 0xfff1f3fa;
            case 4: return dark ? 0xff29201a : 0xffffffff;
            case 5: return dark ? 0xfffff1e4 : 0xff1c1b25;
            case 6: return dark ? 0xffd4c7ba : 0xff585668;
            default:return dark ? 0xffe89967 : 0xff5654af;
        }
    }
}
class CubicBezierInterpolator {
    static final android.view.animation.Interpolator EASE_OUT_QUINT = new android.view.animation.DecelerateInterpolator(2.5f);
}
class ScaleStateListAnimator {static void apply(View v) {}}
class LayoutHelper {static final int WRAP_CONTENT=-2;}
class UItem {
    View view;
    static UItem asCustomShadow(View view,int height) {UItem i = new UItem(); i.view=view; return i;}
}
class ExpressiveSettings { // COOKIE
}
class ProfileActionsView { // KEYS
}
class UpdateSheet {
    // FORMAT
}
'''.replace('// COOKIE', java_block(settings, 'public static void cookie(')).replace('// KEYS', keys)
          .replace('// FORMAT', between(update, 'private static final Pattern LINK', 'private final Delegate delegate')
                   + java_block(update, 'public static CharSequence format(').replace('URLSpanNoUnderline', 'URLSpan')
                   + java_block(update, 'private static void applyMarker(')))
    test = (ROOT / 'tests/android/ExpressiveTest.java').read_text(encoding='utf-8')
    write('ExpressiveTest', test.replace('// INSETS', java_block(about, 'public void onInsets(')))


def run():
    core = next((GRADLE / 'caches/modules-2/files-2.1/androidx.core/core/1.19.0').glob('*/*.aar'))
    with tempfile.TemporaryDirectory() as temp:
        jar = Path(temp) / 'colors.jar'
        with zipfile.ZipFile(core) as aar, zipfile.ZipFile(io.BytesIO(aar.read('classes.jar'))) as src, zipfile.ZipFile(jar, 'w') as dest:
            for path in src.namelist():
                if path.startswith('androidx/core/graphics/ColorUtils'):
                    dest.writestr(path, src.read(path))
        run_instrumentation(sys.argv[1], PACKAGE, 'ExpressiveTest', 'expressive', generate, [jar],
                            screenshots=Path(sys.argv[2]))


if __name__ == '__main__':
    run()
