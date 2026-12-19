import java.util.*;

import com.radolyn.ayugram.messages.AyuForwardLoader;
import org.telegram.messenger.*;
import org.telegram.ui.ActionBar.*;
import org.telegram.ui.Components.BulletinFactory;

public class ForwardLoaderTest {
    static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        String scenario = args[0];
        BaseFragment fragment = new BaseFragment();
        MessageObject media = new MessageObject("video.mp4");
        ArrayList<MessageObject> missing = new ArrayList<>(Arrays.asList(media));
        int[] ready = {0};
        NotificationCenter center = NotificationCenter.getInstance(0);
        FileLoader files = FileLoader.getInstance(0);
        if (scenario.equals("finished-start") || scenario.equals("empty-finished")) fragment.isFinished = true;
        if (scenario.equals("no-activity")) fragment.hasActivity = false;
        if (scenario.equals("show-rejected")) fragment.canShow = false;
        if (scenario.equals("logged-out")) UserConfig.users[0] = 0;
        if (scenario.equals("empty") || scenario.equals("empty-finished")) missing.clear();
        if (scenario.equals("existing")) media.exists = true;
        AyuForwardLoader.load(scenario.equals("null-fragment") ? null : fragment, missing, () -> ready[0]++);
        boolean rejected = Arrays.asList("finished-start", "no-activity", "show-rejected", "logged-out", "empty-finished", "null-fragment").contains(scenario);
        if (rejected) {
            center.post(NotificationCenter.fileLoaded, media.name);
            check(ready[0] == 0 && files.loads == 0 && center.subscriptions() == 0,
                    "An unavailable screen started loading, sent messages or retained subscriptions");
            return;
        }
        if (scenario.equals("empty") || scenario.equals("existing")) {
            check(ready[0] == 1 && center.subscriptions() == 0, "Existing media did not complete exactly once");
            return;
        }
        if (scenario.equals("selected-account")) UserConfig.selectedAccount = 1;
        if (scenario.equals("dismiss")) AlertDialog.last.dismiss();
        if (scenario.equals("cancel") || scenario.equals("cancel-event")) {
            files.eventOnCancel = scenario.equals("cancel-event");
            AlertDialog.last.negative.run(AlertDialog.last, -2);
        }
        if (scenario.equals("pause")) fragment.onPause();
        if (scenario.equals("finished-end")) fragment.isFinished = true;
        if (scenario.equals("owner-change")) UserConfig.users[0] = 300;
        if (scenario.equals("fragment-account")) fragment.account = 1;
        if (scenario.equals("logout")) center.post(NotificationCenter.appDidLogout);
        if (scenario.equals("owner-on-dismiss")) fragment.afterDismiss = () -> UserConfig.users[0] = 300;
        if (scenario.equals("foreign-event")) {
            center.deliverAs(1, NotificationCenter.fileLoaded, media.name);
            check(ready[0] == 0 && center.subscriptions() > 0, "Another account completed the source load");
        }
        if (scenario.equals("failure")) center.post(NotificationCenter.fileLoadFailed, media.name);
        boolean success = Arrays.asList("active", "selected-account", "foreign-event").contains(scenario);
        center.post(NotificationCenter.fileLoaded, media.name);
        center.post(NotificationCenter.fileLoaded, media.name);
        check(ready[0] == (success ? 1 : 0), "Forward completion survived cancellation, a dead screen or another owner");
        check(center.subscriptions() == 0 && NotificationCenter.getInstance(1).subscriptions() == 0,
                "Finished forward loader retained notification subscriptions");
        check(!AlertDialog.last.showing, "Finished forward loader retained its dialog");
        check(BulletinFactory.errors == (scenario.equals("failure") ? 1 : 0), "Unexpected or missing load error");
        if (Arrays.asList("dismiss", "cancel", "pause", "cancel-event", "logout").contains(scenario))
            check(files.cancels == 1, "Cancellation did not stop the pending file");
        check(FileLoader.getInstance(1).loads == 0 && FileLoader.getInstance(1).cancels == 0,
                "Forward loader touched another account");
    }
}
