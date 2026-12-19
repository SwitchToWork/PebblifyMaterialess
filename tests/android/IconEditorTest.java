import java.util.*;

class EditorFragment {
    boolean isFinished;
    boolean isFinishing() {return isFinished;}
    public void onFragmentDestroy() {isFinished = true;}
}

class IconPacksEditorActivity extends EditorFragment {
    static class FileLog {static void e(String message, Throwable t) {}}
    static class Queue extends ArrayDeque<Runnable> {
        void postRunnable(Runnable r) {add(r);}
        void drain() {while (!isEmpty()) remove().run();}
    }
    static class Utilities {static final Queue globalQueue = new Queue();}
    static class AndroidUtilities {
        static final Queue ui = new Queue();
        static void runOnUIThread(Runnable r) {ui.add(r);}
        static void cancelRunOnUIThread(Runnable r) {ui.remove(r);}
    }
    static class IconPackManager {
        static final IconPackManager instance = new IconPackManager();
        static boolean failure;
        static IconPackManager getInstance() {return instance;}
        Map<String,Integer> getSystemIcons() {
            if (failure) throw new IllegalStateException("no resources");
            return Map.of("first", 5, "second", 9);
        }
    }
    int updates, visible;
    Runnable searchRunnable;
    void updateList() {
        assert !isFinished : "sent a result to a closed editor";
        updates++;
        visible = cachedIcons.size();
    }
    void open() {loadIconsAsync(); visible = cachedIcons.size();}
    // EDITOR
}

public class IconEditorTest extends IconPacksEditorActivity {
    public static void main(String[] args) {
        var first = new IconEditorTest();
        var second = new IconEditorTest();
        String scenario = args[0];
        first.open();
        if (scenario.equals("closed") || scenario.equals("reopen")) first.onFragmentDestroy();
        if (scenario.equals("late")) Utilities.globalQueue.drain();
        if (scenario.equals("failure")) IconPackManager.failure = true;
        if (!scenario.equals("closed") && !scenario.equals("cached")) second.open();
        assert Utilities.globalQueue.size() + AndroidUtilities.ui.size() == 1;
        Utilities.globalQueue.drain();
        AndroidUtilities.ui.drain();
        if (scenario.equals("failure")) {
            assert first.updates == 1 && second.updates == 1;
            IconPackManager.failure = false;
            second.open();
            Utilities.globalQueue.drain();
            AndroidUtilities.ui.drain();
        }
        if (scenario.equals("cached")) {
            second.open();
            assert Utilities.globalQueue.isEmpty();
        }
        if (!scenario.equals("closed")) assert second.visible == 2 : "new editor did not receive icons";
        if (first.isFinished) assert first.updates == 0;
        else assert first.updates == 1;
    }
}
