import app.exteraless.components.ComposerActionState;
import static app.exteraless.components.ComposerActionState.Action.*;

public class ComposerActionStateTest {
    private static void expect(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        ComposerActionState state = new ComposerActionState();
        state.configure(false, false);
        expect(state.primary() == ATTACH && state.alternate() == null, "ordinary chats retain attachment");
        state.configure(true, false);
        expect(state.primary() == BOT && state.alternate() == ATTACH, "bot Open takes the attachment slot");
        expect(state.selectAlternate() == ATTACH && state.primary() == ATTACH, "selecting attachment replaces Open");
        state.configure(true, false);
        expect(state.primary() == ATTACH && state.alternate() == BOT, "layout updates preserve the selection");
        state.configure(false, false);
        state.configure(true, false);
        expect(state.primary() == ATTACH && state.alternate() == BOT, "bot metadata refresh lost selection");
        state.selectAlternate();
        expect(state.primary() == BOT, "Open can be restored");
        state.selectAlternate();
        state.reset();
        expect(state.primary() == BOT, "the next chat starts with its own bot action");
        state.configure(false, true);
        expect(state.primary() == ATTACH && state.alternate() == TOGGLE_SILENT, "channel notification mode is secondary");
        state.selectAlternate();
        expect(state.primary() == ATTACH && state.alternate() == TOGGLE_SILENT, "notification action never replaces attachment");
        state.configure(false, false);
        expect(state.alternate() == null, "channel rights do not leak to another chat");
        System.out.println("Composer actions: all checks passed");
    }
}
