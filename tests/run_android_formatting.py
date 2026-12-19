"""Run the real Android span and HTML parsers on a connected test emulator."""
import os
import re
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'TMessagesProj/src/main/java'
SDK = Path(os.environ['ANDROID_HOME'])
GRADLE = Path(os.environ.get('GRADLE_USER_HOME', Path.home() / '.gradle'))
PLATFORM = SDK / 'platforms/android-37.0/android.jar'
TOOLS = SDK / 'build-tools/36.0.0'
ADB = SDK / 'platform-tools' / ('adb.exe' if os.name == 'nt' else 'adb')
PACKAGE = 'app.materialless.formattingtest'


def source(relative):
    return (JAVA / relative).read_text(encoding='utf-8')


def between(text, start, end):
    return text[text.index(start):text.index(end, text.index(start))]


def generate(out):
    def write(name, text):
        path = out / (name + '.java')
        path.write_text(f'package {PACKAGE};\n' + text, encoding='utf-8')

    prefix = 'tw/nekomimi/nekogram/translate/'
    keeper = source(prefix + 'HTMLKeeper.java')
    for name in ('HTMLKeeper', 'CustomElementHandler', 'HTMLTagAttributesHandler'):
        code = source(prefix + name + '.java')
        code = re.sub(r'^(?:package |import (?:org\.telegram|androidx)\.).*$', '', code, flags=re.M)
        write(name, 'import android.util.Pair;\n' + code)

    # Keep the app's style-run calculation and the Android span boundaries. Omit drawing and navigation.
    media = source('org/telegram/messenger/MediaDataController.java')
    style = source('org/telegram/ui/Components/TextStyleSpan.java')
    locale = source('com/exteragram/messenger/utils/text/LocaleUtils.java')
    formatters = between(locale, 'private static final Pattern MARKDOWN_LINK_PATTERN', 'public static String getAppName(')
    runs = (between(media, 'private static CharacterStyle createNewSpan(', 'public static void addTextStyleRuns(MessageObject')
            + between(media, 'public static void addTextStyleRuns(ArrayList<', 'public static void addAnimatedEmojiSpans(')
            + between(media, 'public static ArrayList<TextStyleSpan.TextStyleRun> getTextStyleRuns(', 'public void addStyle('))
    names = sorted(set(re.findall(r'TLRPC\.(TL_\w+)', keeper + runs)))
    entities = ''.join('static class ' + name + ' extends MessageEntity {}\n' for name in names)
    write('Adapters', '''import java.util.*;
import java.util.regex.*;
import android.text.*;
import android.text.style.*;
import android.view.View;
class TLRPC {
    static class MessageEntity { int offset, length; long user_id, document_id; String language, url; boolean collapsed; }
    // ENTITIES
}
class AndroidUtilities {
    static final Pattern WEB_URL = android.util.Patterns.WEB_URL;
    static void addLinksSafe(Spannable text, int mask, boolean a, boolean b) { throw new AssertionError(); }
    static CharSequence replaceTags(CharSequence text) { return text; }
}
class Theme { static int key_chat_messagePanelText; static int getColor(int key) { return 0xff000000; } }
class HtmlCompat {
    static int FROM_HTML_MODE_LEGACY = Html.FROM_HTML_MODE_LEGACY;
    static Spanned fromHtml(String s, int flags, Html.ImageGetter images, Html.TagHandler tags) {
        return Html.fromHtml(s, flags, images, tags);
    }
}
class FileLog { static void e(Throwable e) { throw new AssertionError(e); } }
class URLSpanReplacement extends URLSpan {
    TextStyleSpan.TextStyleRun style;
    URLSpanReplacement(String url) { super(url); }
    URLSpanReplacement(String url, TextStyleSpan.TextStyleRun run) { super(url); style = run; }
    TextStyleSpan.TextStyleRun getTextStyleRun() { return style; }
    public void onClick(View view) {}
}
class URLSpanNoUnderline extends URLSpan { URLSpanNoUnderline(String url) { super(url); } }
class LaunchActivity { static BaseFragment getSafeLastFragment() { return null; } }
class BaseFragment {
    String opened;
    BaseFragment getMessagesController() { return this; }
    void openByUserName(String name, BaseFragment fragment, int mode) { opened = name; }
}
class AnimatedEmojiSpan extends CharacterStyle {
    long documentId;
    AnimatedEmojiSpan(long id, Object metrics) { documentId = id; }
    public void updateDrawState(TextPaint paint) {}
}
class TextStyleSpan extends CharacterStyle {
    TextStyleRun style;
    // RUN
    }
    // FLAGS
    TextStyleSpan(TextStyleRun run) { style = run; }
    int getStyleFlags() { return style.flags; }
    TextStyleRun getTextStyleRun() { return style; }
    public void updateDrawState(TextPaint paint) {}
}
class MediaDataController {
    // RUNS
}
class LocaleUtils {
    // FORMAT
}'''.replace('// ENTITIES', entities).replace('// RUN', between(style, 'public static class TextStyleRun', 'public void applyStyle('), 1)
          .replace('// FLAGS', between(style, 'public final static int FLAG_STYLE_BOLD', 'public TextStyleSpan('))
          .replace('// RUNS', runs).replace('// FORMAT', formatters))
    write('FormatTest', (ROOT / 'tests/android/FormatTest.java').read_text(encoding='utf-8'))


def run(serial):
    cache = GRADLE / 'caches/modules-2/files-2.1/org.apache.commons'
    jars = [next(cache.glob(f'{name}/{version}/*/{name}-{version}.jar'))
            for name, version in [('commons-text', '1.15.0'), ('commons-lang3', '3.20.0')]]
    run_instrumentation(serial, PACKAGE, 'FormatTest', 'formatting', generate, jars)


def run_instrumentation(serial, package, entry, suite, generate, jars=(), components='', permissions=(), target=37,
                        screenshots=None, timeout=30):
    if not re.fullmatch(r'emulator-\d+', serial):
        raise SystemExit('Pass the emulator serial shown by adb devices')
    with tempfile.TemporaryDirectory() as temp:
        out = Path(temp)
        generate(out)
        manifest = out / 'AndroidManifest.xml'
        uses = ''.join(f'<uses-permission android:name="{name}"/>' for name in permissions)
        manifest.write_text(f'''<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="{package}">
            <uses-sdk android:minSdkVersion="36" android:targetSdkVersion="{target}"/>
            {uses}
            <application android:label="{suite} tests" android:debuggable="true" android:supportsRtl="true">{components}</application>
            <instrumentation android:name=".{entry}" android:targetPackage="{package}"/>
        </manifest>''', encoding='utf-8')
        suffix = '.exe' if os.name == 'nt' else ''
        aapt = TOOLS / ('aapt2' + suffix)
        resources = []
        if (out / 'res').is_dir():
            subprocess.run([aapt, 'compile', '--dir', 'res', '-o', 'res.zip'], cwd=out, check=True)
            resources.append('res.zip')
        subprocess.run([aapt, 'link', '-I', PLATFORM, '--manifest', manifest,
                        *(['--java', out] if screenshots else []), '-o', 'test.apk', *resources], cwd=out, check=True)
        classpath = os.pathsep.join(map(str, [PLATFORM, *jars]))
        subprocess.run(['javac', '--release', '17', '-encoding', 'UTF-8', '-cp', classpath, '-d', out, *out.rglob('*.java')], check=True)
        subprocess.run(['jar', 'cf', 'tests.jar', 'app'], cwd=out, check=True)
        subprocess.run(['java', '-cp', TOOLS / 'lib/d8.jar', 'com.android.tools.r8.D8', '--min-api', '36',
                        '--lib', PLATFORM, '--output', out, out / 'tests.jar', *jars], check=True)
        with zipfile.ZipFile(out / 'test.apk', 'a') as apk:
            apk.write(out / 'classes.dex', 'classes.dex')
            for asset in (out / 'assets').rglob('*'):
                if asset.is_file():
                    apk.write(asset, asset.relative_to(out).as_posix())
        subprocess.run([TOOLS / ('zipalign' + suffix), '4', 'test.apk', 'aligned.apk'], cwd=out, check=True)
        subprocess.run(['keytool', '-genkeypair', '-keystore', 'test.jks', '-storepass', 'android', '-keypass', 'android',
                        '-alias', 'test', '-keyalg', 'RSA', '-validity', '1', '-dname', 'CN=Formatting Test'], cwd=out, check=True)
        subprocess.run(['java', '-jar', TOOLS / 'lib/apksigner.jar', 'sign', '--ks', 'test.jks', '--ks-pass',
                        'pass:android', '--out', 'signed.apk', 'aligned.apk'], cwd=out, check=True)
        adb = [ADB, '-s', serial]
        subprocess.run([*adb, 'install', '-t', *(['-g'] if permissions else []), out / 'signed.apk'], check=True)
        try:
            report = subprocess.check_output([*adb, 'shell', 'am', 'instrument', '-w', '-r', f'{package}/.{entry}'], timeout=timeout).decode('utf-8')
            print(report)
            if screenshots:
                screenshots.mkdir(exist_ok=True, parents=True)
                for name in subprocess.check_output([*adb, 'shell', 'run-as', package, 'ls', 'files']).decode().split():
                    if re.fullmatch(r'[a-z0-9-]+\.png', name):
                        image = subprocess.check_output([*adb, 'exec-out', 'run-as', package, 'cat', 'files/' + name])
                        (screenshots / name).write_bytes(image)
            if 'INSTRUMENTATION_CODE: -1' not in report or f'Android {suite} checks passed' not in report:
                raise SystemExit(1)
        finally:
            subprocess.run([*adb, 'uninstall', package], check=True)


if __name__ == '__main__':
    run(sys.argv[1])
