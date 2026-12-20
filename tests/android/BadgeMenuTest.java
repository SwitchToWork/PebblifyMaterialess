import app.exteraless.badges.BadgesRepository;
import java.util.ArrayList;
import java.util.function.Consumer;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;

class BadgeMenuTest {
    boolean closed, isFinished;
    int published;
    interface Click {void click(Object dialog, int index);}
    static class AlertDialog {
        static class Builder {
            Click actions;
            Builder(Object context) {assert context != null;}
            void setTitle(CharSequence title) {}
            void setItems(CharSequence[] labels, Click click) {actions = click;}
            Click create() {return actions;}
        }
    }
    Click action;
    Consumer<String> input;
    Consumer<Long> emoji;
    boolean ready() {return !closed;}
    static String tr(String ru, String en) {return en;}
    Object getParentActivity() {return closed ? null : this;}
    String userTitle(long id) {return Long.toString(id);}
    void showDialog(Click callback) {action = callback;}
    void addBadgeTo(long id) {throw new AssertionError();}
    void pickEmoji(Consumer<Long> callback) {emoji = callback;}
    void prompt(String title, String value, boolean secret, Consumer<String> callback) {input = callback;}
    void publish(String message) {published++;}
    void update() {}
    void toast(boolean ok, String message) {assert !ok;}
    static class BaseFragment extends BadgeMenuTest {}
    static class BadgePicker {
        static void showActions(BadgeMenuTest host, CharSequence title, CharSequence[] labels, IntConsumer select) {
            host.action = (dialog, index) -> select.accept(index);
        }
        static void show(BadgeMenuTest host, CharSequence recipient, long id, String text, BiConsumer<Long, String> apply) {
            host.emoji = document -> apply.accept(document, text);
        }
    }
    static boolean ready(BaseFragment f) {return f.ready();}
    static String title(BaseFragment f, long id) {return f.userTitle(id);}
    static void addBadge(BaseFragment f, long id) {f.addBadgeTo(id);}
    static void publish(BaseFragment f, String text) {f.publish(text);}
    static void toast(BaseFragment f, boolean ok, String text) {f.toast(ok, text);}
    static void pickEmoji(BaseFragment f, Consumer<Long> callback) {f.pickEmoji(callback);}
    static void prompt(BaseFragment f, String title, String value, Consumer<String> callback) {f.input = callback;}
    // ADMIN_MENU

    void run(String scenario) {
        var repo = BadgesRepository.INSTANCE;
        repo.addBadge(12, 77, "second");
        if (scenario.startsWith("grant-")) {
            BaseFragment fragment = new BaseFragment();
            showEntryMenu(fragment, repo.get(12));
            fragment.choose(scenario.replace("grant-", "menu-"));
        } else {
            showEntryMenu(repo.get(12));
            choose(scenario);
        }
    }

    void choose(String scenario) {
        var repo = BadgesRepository.INSTANCE;
        if (scenario.equals("menu-all")) {
            repo.addBadge(12, 78, "third");
            action.click(null, 3);
            assert repo.get(12) != null && repo.get(12).badges.size() == 3 && published == 0;
            return;
        }
        if (scenario.equals("menu-old-entry")) repo.removeBadge(12, 0);
        action.click(null, 1);
        if (scenario.equals("menu-revoke")) {
            repo.removeBadge(12, 0);
            action.click(null, 2);
        } else if (scenario.equals("menu-emoji")) {
            action.click(null, 0);
            repo.removeBadge(12, 0);
            emoji.accept(98L);
        } else {
            action.click(null, 1);
            if (scenario.equals("menu-edit")) repo.removeBadge(12, 0);
            if (scenario.equals("menu-closed")) closed = isFinished = true;
            input.accept("edited");
        }
        var after = repo.get(12);
        assert after != null;
        if (scenario.equals("menu-update")) {
            assert published == 1 && after.documentId == 51 && after.text.equals("edited");
        } else if (closed) {
            assert published == 0 && after.text.equals("кофе");
        } else {
            assert published == 0 && after.documentId == 77 && after.text.equals("second");
        }
    }
}
