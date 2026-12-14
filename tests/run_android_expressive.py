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
                 'settingslist/ExpressiveSettings', 'appearance/InterfaceFonts', 'appearance/SelectionGarland',
                 'appearance/MaterialMotion', 'appearance/ScrollMotion', 'appearance/M3CircularProgress',
                 'appearance/Material3SwitchHelper', 'player/WavySeekBar', 'settings/MaterialFontsActivity',
                 'Components/SlideChooseView', 'Components/AnimatedFloat',
                 'updater/ChangelogEntries', 'updater/ExpressiveChangelog'):
        base = 'org/telegram/ui/' if path.startswith('Components/') else 'app/exteraless/'
        code = source(base + path + '.java')
        code = re.sub(r'^(?:package |import (?:org.telegram|app.exteraless|androidx.annotation|tw.nekomimi|xyz.nextalone)\.).*$', '', code, flags=re.M)
        code = re.sub(r'import static (?:org.telegram.messenger|org.telegram.ui.Components|app.exteraless.\w+)\.',
                      f'import static {PACKAGE}.', code)
        icons.update(re.findall(r'R.drawable.(\w+)', code))
        code = code.replace('org.telegram.messenger.LocaleController.', 'LocaleController.')
        code = code.replace('app.exteraless.appearance.MaterialMotion.', 'MaterialMotion.')
        write(path.split('/')[1], re.sub(r'R\.string\.\w+', '1', code.replace('@NonNull ', '')))

    fonts = out / 'assets/fonts'
    fonts.mkdir(parents=True)
    for name in ('rregular.ttf', 'rmedium.ttf', 'rmediumitalic.ttf', 'ritalic.ttf', 'rextrabold.ttf', 'mw_bold.ttf'):
        shutil.copyfile(JAVA.parent / 'assets/fonts' / name, fonts / name)

    for icon in icons:
        candidates = [p for folder in ('drawable', 'drawable-nodpi', 'drawable-xxhdpi', 'drawable-xhdpi', 'drawable-mdpi')
                      for p in (JAVA.parent / 'res' / folder).glob(icon + '.*')]
        assert candidates, icon
        path = candidates[0]
        dest = out / 'res' / path.parent.name
        dest.mkdir(exist_ok=True, parents=True)
        shutil.copyfile(path, dest / path.name)

    utilities = source('org/telegram/messenger/AndroidUtilities.java')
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
    // FONTS
    static float density;
    static float touchSlop=8;
    static void vibrateCursor(View v){}
    static void runOnUIThread(Runnable runnable){runnable.run();}
    static int dp(float x) { return (int)Math.ceil(density * x); }
    static float dpf2(float x) {return x * density;}
    static float lerp(float a, float b, float t) {return a+(b-a)*t;}
    static void clearTypefaceCache(){}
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
    static boolean isCurrentThemeMonet() {return false;}
    static final int key_switchTrackBlueThumbChecked=7;
    static final int key_switchTrack=6,key_switchTrackChecked=2,key_windowBackgroundWhiteBlueText=2;
    static int multAlpha(int color,float factor){return (color&0xffffff)|Math.round(255*factor)<<24;}
    static void refreshInterfaceFonts(){}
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
    static final android.view.animation.Interpolator DEFAULT = EASE_OUT_QUINT;
}
class NaConfig { static final NaConfig INSTANCE=new NaConfig(); NaConfig getSliderStyle(){return this;} int Int(){return 2;} }
class SeekBarView {static final int SLIDER_STYLE_MD3=2;}
abstract class SeekBarAccessibilityDelegate {
    void onInitializeAccessibilityNodeInfoInternal(View v,android.view.accessibility.AccessibilityNodeInfo info){}
    boolean performAccessibilityActionInternal(View v,int a,android.os.Bundle args){return false;}
}
abstract class IntSeekBarAccessibilityDelegate extends SeekBarAccessibilityDelegate {
    abstract int getProgress(); abstract int getMaxValue(); abstract void setProgress(int i);
    abstract CharSequence getContentDescription(View host);
}
class ScaleStateListAnimator {static void apply(View v) {}}
class LayoutHelper {static final int WRAP_CONTENT=-2;}
class UItem {
    View view;
    static UItem asCustomShadow(View view,int height) {UItem i = new UItem(); i.view=view; return i;}
}
class BuiltInFeatures {
    static boolean large,enabled=true,animated=true,lights=true;
    static boolean largeCards(){return large;}
    static boolean expressiveSettings(){return enabled;}
    static boolean materialMotion(){return animated;}
    static boolean garland(){return lights;}
}
class ApplicationLoader {static android.content.Context applicationContext;}
class NekoConfig {static NekoConfig typeface=new NekoConfig(); boolean Bool(){return false;}}
class TypefaceHelper {static Typeface createTypeface(String ignored){return Typeface.DEFAULT;}}
class LiteMode {static boolean saver;static boolean isPowerSaverApplied(){return saver;}}
class FileLog {static void e(Throwable error){throw new AssertionError(error);}}
class MessagesController {
    static boolean animated=true;
    static MessagesController getGlobalMainSettings(){return new MessagesController();}
    boolean getBoolean(String key,boolean def){return animated;}
}
class AppearanceConfig {static boolean newLoadingStyle(){return true;}}
class Utilities {
    static Utilities globalQueue=new Utilities();void postRunnable(Runnable work){}
    static float clamp01(float v){return Math.max(0f,Math.min(1f,v));}
}
class ActionBar {
    static int getCurrentActionBarHeight(){return AndroidUtilities.dp(56);}
    void setBackButtonImage(int image){} void setTitle(String value){}
    static abstract class ActionBarMenuOnItemClick {public abstract void onItemClick(int id);}
    void setActionBarMenuOnItemClick(ActionBarMenuOnItemClick listener){}
}
class SectionsScrollView extends android.widget.ScrollView {
    SectionsScrollView(android.content.Context c,android.widget.LinearLayout child,Theme.ResourcesProvider colors){super(c);int p=AndroidUtilities.dp(12);child.setPadding(p,p,p,p);}
    void setDrawBackground(boolean value){}
}
class BaseFragment {
    ActionBar actionBar=new ActionBar();View fragmentView;boolean isFinished;
    public View createView(android.content.Context c){return null;}
    Theme.ResourcesProvider getResourceProvider(){return null;}
    void startActivityForResult(android.content.Intent intent,int id){}
    public void onActivityResultFragment(int code,int result,android.content.Intent intent){}
    void finishFragment(){isFinished=true;} boolean isFinishing(){return isFinished;}
    BaseFragment getParentLayout(){return this;} void rebuildAllFragmentViews(boolean last,boolean show){}
    public void onFragmentDestroy(){} protected SectionsScrollView getScrollViewForSimpleGlass(){return null;}
    public boolean isSupportEdgeToEdge(){return true;}
}
class BulletinFactory {
    static BulletinFactory of(BaseFragment fragment){return new BulletinFactory();}
    BulletinFactory createErrorBulletin(String message){throw new AssertionError(message);}void show(){}
}
class AvatarDrawable {}
class BackupImageView extends View {BackupImageView(android.content.Context c){super(c);setBackgroundColor(0xff756299);}}
class GitHubUpdater {
    static class Release {String displayVersion(){return "1.7.6";}}
    static Release available(){return null;}
}
class ProfileActionsView { // KEYS
}
class UpdateSheet {
    // FORMAT
}
'''.replace('// FONTS', between(utilities, 'public final static String TYPEFACE_ROBOTO_MEDIUM', 'public static Typeface mediumTypeface')).replace('// KEYS', keys)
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
                if path.startswith(('androidx/core/graphics/ColorUtils', 'androidx/core/math/MathUtils')):
                    dest.writestr(path, src.read(path))
        run_instrumentation(sys.argv[1], PACKAGE, 'ExpressiveTest', 'expressive', generate, [jar],
                            screenshots=Path(sys.argv[2]))


if __name__ == '__main__':
    run()
