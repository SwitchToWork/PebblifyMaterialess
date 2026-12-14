"""Run fork-owned compatibility helpers with the callers' real Java methods."""
import shutil
import subprocess
from pathlib import Path

import pytest

from java_source import java_block

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "TMessagesProj/src/main/java"


@pytest.fixture(scope="module")
def javac():
    if not shutil.which("javac"):
        pytest.skip("JDK required")
    return shutil.which("javac")


def compile_and_run(tmp_path, source, main, javac):
    path = tmp_path / f"{main}.java"
    path.write_text(source, encoding="utf-8")
    subprocess.run([javac, "-encoding", "UTF-8", "-d", tmp_path, path], check=True)
    subprocess.run(["java", "-ea", "-cp", tmp_path, main], check=True, timeout=8)


def test_username_spans_stop_at_non_username_characters(tmp_path, javac):
    code = (JAVA / "com/exteragram/messenger/utils/text/LocaleUtils.java").read_text(encoding="utf-8")
    method = java_block(code, "public static CharSequence formatWithUsernames(CharSequence text, final BaseFragment fragment,")
    source = '''import java.util.*;
class LocaleUsernameHarness {
    static class TextUtils { static boolean isEmpty(CharSequence s) { return s == null || s.length() == 0; } }
    static class FileLog { static void e(Throwable error) {} }
    static class View {}
    static class MessagesController { void openByUserName(String name, BaseFragment fragment, int mode) {} }
    static class BaseFragment { MessagesController getMessagesController() { return new MessagesController(); } }
    static class URLSpan {
        final String url; URLSpan(String url) { this.url = url; }
        public void onClick(View view) {}
    }
    static class URLSpanNoUnderline extends URLSpan { URLSpanNoUnderline(String url) { super(url); } }
    static class Spannable { static final int SPAN_EXCLUSIVE_EXCLUSIVE = 33; }
    static class SpannableStringBuilder implements CharSequence {
        final String value; final ArrayList<URLSpan> spans = new ArrayList<>();
        final ArrayList<Integer> starts = new ArrayList<>(), ends = new ArrayList<>();
        SpannableStringBuilder(CharSequence value) { this.value = value.toString(); }
        URLSpan[] getSpans(int start, int end, Class<URLSpan> kind) {
            ArrayList<URLSpan> result = new ArrayList<>();
            for (int i = 0; i < spans.size(); i++) if (starts.get(i) < end && ends.get(i) > start) result.add(spans.get(i));
            return result.toArray(new URLSpan[0]);
        }
        void setSpan(URLSpan span, int start, int end, int flags) { spans.add(span); starts.add(start); ends.add(end); }
        public int length() { return value.length(); }
        public char charAt(int i) { return value.charAt(i); }
        public CharSequence subSequence(int a, int b) { return value.subSequence(a, b); }
        public String toString() { return value; }
    }
    // METHOD
    public static void main(String[] args) {
        BaseFragment fragment = new BaseFragment();
        SpannableStringBuilder spaces = (SpannableStringBuilder) formatWithUsernames("@ hello", fragment, null);
        assert spaces.spans.isEmpty() : spaces.spans.size();
        SpannableStringBuilder punctuation = (SpannableStringBuilder) formatWithUsernames("@user_12!", fragment, null);
        assert punctuation.spans.size() == 1;
        assert punctuation.starts.get(0) == 0 && punctuation.ends.get(0) == 8;
        assert punctuation.spans.get(0).url.equals("@user_12");
        SpannableStringBuilder repeated = (SpannableStringBuilder) formatWithUsernames("@a, @b_2.", fragment, null);
        assert repeated.spans.size() == 2;
        assert repeated.starts.equals(List.of(0, 4)) && repeated.ends.equals(List.of(2, 8));
    }
}'''.replace("// METHOD", method)
    compile_and_run(tmp_path, source, "LocaleUsernameHarness", javac)


def test_model_progress_uses_a_finite_clamped_value(tmp_path, javac):
    code = (JAVA / "com/exteragram/messenger/speech/ui/LoadingModelView.java").read_text(encoding="utf-8")
    method = java_block(code, "public void setProgress(float value)", after="protected void onMeasure(")
    inner = java_block(code, "public void setProgress(float value)")
    source = '''import java.util.Locale;
class LoadingProgressHarness {
    static class MathUtils { static float clamp(float v, float low, float high) { return Math.max(low, Math.min(high, v)); } }
    static class AnimatedTextView { String text; void cancelAnimation() {} void setText(String s, boolean rtl) { text = s; } }
    static class ProgressView {
        private float progress;
        void invalidate() {}
        // INNER
    }
    static class LocaleController { static boolean isRTL = false; static String getString(int id) { return "Unzipping"; } }
    static class R { static class string { static int ModelUnzipping; } }
    AnimatedTextView percentsTextView = new AnimatedTextView();
    ProgressView progressView = new ProgressView();
    // METHOD
    public static void main(String[] args) {
        LoadingProgressHarness view = new LoadingProgressHarness();
        view.setProgress(-0.25f); assert view.progressView.progress == 0f && view.percentsTextView.text.equals("0%");
        view.setProgress(Float.NaN); assert view.progressView.progress == 0f && view.percentsTextView.text.equals("0%");
        view.setProgress(1.5f); assert view.progressView.progress == 1f && view.percentsTextView.text.equals("Unzipping");
        view.setProgress(0.255f); assert view.progressView.progress == 0.255f && view.percentsTextView.text.equals("26%");
        view.progressView.setProgress(Float.POSITIVE_INFINITY); assert view.progressView.progress == 1f;
        view.progressView.setProgress(Float.NaN); assert view.progressView.progress == 0f;
    }
}'''.replace("// METHOD", method).replace("// INNER", inner)
    compile_and_run(tmp_path, source, "LoadingProgressHarness", javac)


def test_plugin_document_lookup_uses_message_account(tmp_path, javac):
    paths = JAVA / "com/exteragram/messenger/plugins/ui/components/InstallPluginBottomSheet.java"
    code = paths.read_text(encoding="utf-8")
    method = java_block(code, "public static PluginInstallParams of(MessageObject messageObject)")
    source = '''import java.io.File;
class PluginMessageAccountHarness {
    static class UserConfig { static int selectedAccount = 1; }
    static class MessageObject { int currentAccount; Object messageOwner = new Object(); }
    static class FileLoader {
        static int lastAccount = -1;
        static FileLoader getInstance(int account) { lastAccount = account; return new FileLoader(account); }
        final int account; FileLoader(int account) { this.account = account; }
        File getPathToMessage(Object message) { return new File("account" + account + ".plugin"); }
    }
    static class PluginInstallParams {
        final String filePath; boolean trusted;
        PluginInstallParams(String path, boolean trusted) { filePath = path; this.trusted = trusted; }
        String getFilePath() { return filePath; }
        // METHOD
    }
    public static void main(String[] args) {
        MessageObject message = new MessageObject(); message.currentAccount = 0;
        PluginInstallParams params = PluginInstallParams.of(message);
        assert FileLoader.lastAccount == 0;
        assert params.getFilePath().endsWith("account0.plugin");
    }
}'''.replace("// METHOD", method)
    compile_and_run(tmp_path, source, "PluginMessageAccountHarness", javac)


def test_chat_plugin_handlers_use_message_account(tmp_path, javac):
    helper = (JAVA / "app/exteraless/plugins/PluginInstallHelper.java").read_text(encoding="utf-8")
    tap = java_block(helper, "public static boolean handleMessageTap(Activity activity, MessageObject message)")
    controller = (JAVA / "app/exteraless/plugins/PluginsController.java").read_text(encoding="utf-8")
    is_plugin = java_block(controller, "public static boolean isPlugin(MessageObject message)")
    has_extension = java_block(controller, "private static boolean hasPluginExtension(String name)")
    source = '''import java.io.File;
import java.util.Locale;
class PluginChatAccountHarness {
    static class Activity {}
    static class UserConfig { static int selectedAccount = 1; }
    static class MessageObject {
        final int currentAccount = 0; final Object messageOwner = new Object();
        String getDocumentName() { return "demo.plugin"; }
    }
    static class PluginsConstants {
        static final String PLUGIN_EXT = ".plugin", PLUGIN_EXT_PY = ".py", PLUGIN_EXT_ELYX = ".elyx", PLUGIN_EXT_EAF = ".eaf";
    }
    static class FileLoader {
        static int lastAccount = -1;
        static FileLoader getInstance(int account) { lastAccount = account; return new FileLoader(account); }
        final int account; FileLoader(int account) { this.account = account; }
        File getPathToMessage(Object owner) { return new File("account" + account + ".plugin"); }
    }
    static File shown;
    static String pluginExtension(String name) { return name != null && name.endsWith(".plugin") ? ".plugin" : null; }
    static boolean showDownloadedPlugin(File file) { shown = file; return file != null && file.getName().equals("account0.plugin"); }
    // CHAT_TAP
    // IS_PLUGIN
    public static void main(String[] args) {
        MessageObject message = new MessageObject();
        assert handleMessageTap(new Activity(), message);
        assert FileLoader.lastAccount == 0 && shown.getName().equals("account0.plugin");
        assert isPlugin(message);
        assert FileLoader.lastAccount == 0;
    }
}'''.replace("// CHAT_TAP", tap).replace("// IS_PLUGIN", has_extension + "\n" + is_plugin)
    compile_and_run(tmp_path, source, "PluginChatAccountHarness", javac)


def test_file_loader_resolves_path_in_its_own_database(tmp_path, javac):
    code = (JAVA / "org/telegram/messenger/FileLoader.java").read_text(encoding="utf-8")
    marker = "        if (dir == null) {"
    start = code.index(marker, code.index("public File getPathToAttach(TLObject attach, String size"))
    end = code.index("        return new File(dir, getAttachFileName(attach, ext));", start)
    path_logic = code[start:end]
    source = '''import java.io.File;
class FileLoaderAccountHarness {
    static class UserConfig { static int selectedAccount = 1; }
    static class FilePathDatabase {
        final int account; FilePathDatabase(int account) { this.account = account; }
        String getPath(long document, int dc, int type, boolean queued) { return "database-" + account + ".plugin"; }
    }
    static class Loader {
        final int account; final FilePathDatabase database;
        Loader(int account) { this.account = account; database = new FilePathDatabase(account); }
        FilePathDatabase getFileDatabase() { return database; }
        static Loader getInstance(int account) { return new Loader(account); }
        String getAttachFileName(Object attach, String ext) { return "fallback.plugin"; }
        File resolve(Object attach, String ext, long documentId, int dcId, int type, boolean useFileDatabaseQueue) {
            File dir = new File("cache");
            // PATH
            return new File(dir, getAttachFileName(attach, ext));
        }
    }
    public static void main(String[] args) {
        Loader sourceAccount = new Loader(0);
        File resolved = sourceAccount.resolve(new Object(), ".plugin", 42, 3, 2, true);
        assert resolved.getPath().equals("database-0.plugin") : resolved;
    }
}'''.replace("// PATH", path_logic)
    compile_and_run(tmp_path, source, "FileLoaderAccountHarness", javac)


def test_preview_observes_and_removes_same_account_center(tmp_path, javac):
    code = (JAVA / "com/exteragram/messenger/preferences/appearance/components/FilterTabsPreviewCell.java").read_text(encoding="utf-8")
    attach = java_block(code, "protected void onAttachedToWindow()")
    detach = java_block(code, "protected void onDetachedFromWindow()")
    notification = java_block(code, "public void didReceivedNotification(int id, int account, Object... args)")
    source = '''import java.util.*;
interface NotificationCenterDelegate { void didReceivedNotification(int id, int account, Object... args); }
class FrameLayout {
    protected void onAttachedToWindow() {} protected void onDetachedFromWindow() {}
    public void wrapperAttach() { onAttachedToWindow(); }
    public void wrapperDetach() { onDetachedFromWindow(); }
}
class NotificationCenter {
    static final int dialogFiltersUpdated = 1;
    static final Map<Integer, NotificationCenter> centers = new HashMap<>();
    final int account; Object observer;
    NotificationCenter(int account) { this.account = account; }
    static NotificationCenter getInstance(int account) { return centers.computeIfAbsent(account, NotificationCenter::new); }
    void addObserver(Object observer, int id) { this.observer = observer; }
    void removeObserver(Object observer, int id) { if (this.observer == observer) this.observer = null; }
}
class FilterPreviewAccountHarness extends FrameLayout implements NotificationCenterDelegate {
    static class UserConfig { static int selectedAccount; }
    final int currentAccount = 0;
    NotificationCenter observedNotificationCenter;
    int refreshes;
    void updateTabs(boolean animated) { refreshes++; }
    // ATTACH
    // DETACH
    // NOTIFICATION
    public static void main(String[] args) {
        FilterPreviewAccountHarness preview = new FilterPreviewAccountHarness();
        UserConfig.selectedAccount = 0;
        preview.wrapperAttach();
        NotificationCenter original = NotificationCenter.getInstance(0);
        assert original.observer == preview;
        UserConfig.selectedAccount = 1;
        preview.wrapperDetach();
        assert original.observer == null;
        assert NotificationCenter.getInstance(1).observer == null;
        preview.didReceivedNotification(1, 1);
        preview.didReceivedNotification(1, 0);
        assert preview.refreshes == 0;
        preview.wrapperAttach();
        assert original.observer == preview;
        preview.didReceivedNotification(1, 1);
        preview.didReceivedNotification(1, 0);
        assert preview.refreshes == 1;
        preview.wrapperDetach();
        assert original.observer == null;
    }
}'''.replace("// ATTACH", attach).replace("// DETACH", detach).replace("// NOTIFICATION", notification)
    compile_and_run(tmp_path, source, "FilterPreviewAccountHarness", javac)


def test_sample_tabs_do_not_share_ids_with_real_folders(tmp_path, javac):
    code = (JAVA / "com/exteragram/messenger/preferences/appearance/components/FilterTabsPreviewCell.java").read_text(encoding="utf-8")
    constants = code[code.index("private static final int[] SAMPLE_IDS"):code.index("private final FilterTabsView")]
    method = java_block(code, "public void updateTabs(boolean animated)")
    source = '''import java.util.*;
class PreviewTabs {
    static class R { static class string { static int FilterContacts, FilterGroups, FilterChannels, FilterBots, FilterAllChats; } }
    static class LocaleController { static String getString(int id) { return "title"; } }
    static class UserConfig { static int selectedAccount = 1; }
    static class NekoConfig { static NekoConfig hideAllTab = new NekoConfig(); boolean Bool() { return true; } }
    static class MessagesController {
        static class DialogFilter {
            int id, localId; boolean locked;
            DialogFilter(int id, int localId) { this.id = id; this.localId = localId; }
            boolean isDefault() { return id == 0; }
        }
        static MessagesController getInstance(int account) { assert account == 0; return new MessagesController(); }
        ArrayList<DialogFilter> getDialogFilters() {
            return new ArrayList<>(List.of(new DialogFilter(0, 15), new DialogFilter(100, 101)));
        }
    }
    static class FilterTabsView {
        boolean showAllChatsTab;
        List<Integer> ids = new ArrayList<>(), stable = new ArrayList<>();
        void resetTabId() {} void removeTabs() { ids.clear(); stable.clear(); }
        void addTab(int id, int stableId, Object... args) { ids.add(id); stable.add(stableId); }
        void addFolderTab(int id, MessagesController.DialogFilter f) { addTab(id, f.localId); }
        void finishAddingTabs(boolean animated) {}
        void selectTabWithId(int id, float f) { assert ids.get(0) == id; }
        void selectFirstTab() {throw new AssertionError();}
    }
    // CONSTANTS
    final FilterTabsView filterTabsView = new FilterTabsView();
    final int currentAccount = 0, counterSeed = 40;
    final Map<Integer, Integer> idsWithCounters = new HashMap<>();
    // TABS
    public static void main(String[] args) {
        PreviewTabs preview = new PreviewTabs();
        preview.updateTabs(false);
        FilterTabsView view = preview.filterTabsView;
        assert view.ids.size() == 5 && !view.showAllChatsTab;
        assert view.ids.size() == new HashSet<>(view.ids).size() : view.ids;
        assert view.stable.size() == new HashSet<>(view.stable).size() : view.stable;
        assert preview.idsWithCounters.get(100) == 40;
        assert preview.idsWithCounters.get(view.ids.get(1)) == 20;
        List<Integer> before = List.copyOf(view.ids);
        preview.updateTabs(true);
        assert before.equals(view.ids);
    }
}'''.replace("// CONSTANTS", constants).replace("// TABS", method)
    compile_and_run(tmp_path, source, "PreviewTabs", javac)
