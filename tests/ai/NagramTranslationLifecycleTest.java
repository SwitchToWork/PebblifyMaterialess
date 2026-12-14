import java.util.*;

@interface NonNull {}
class Bitmap {}
class TextUtils {static boolean isEmpty(String s) {return s == null || s.isEmpty();}}
class TLRPC {
    static class TL_messageMediaPoll {}
    static class MessageEntity {}
    static class TL_textWithEntities {String text = "translated";}
    static class Message {
        boolean translated;
        String message = "original", translatedToLanguage, translatedMessage;
        TL_textWithEntities translatedText;
        TranslateController.PollText translatedPoll;
        ArrayList<MessageEntity> entities;
        Object media;
    }
}
class MessageObject {
    final TLRPC.Message messageOwner = new TLRPC.Message();
    String caption;
    boolean translated;
    static Object getMedia(TLRPC.Message m) {return m.media;}
    void applyNewText(String value) {}
    void generateCaption() {}
}
class TranslatorKt {
    static Locale getCode2Locale(String ignored) {return Locale.FRENCH;}
    static String getLocale2code(Locale locale) {return locale.toLanguageTag();}
}
class NaConfig {
    static final NaConfig INSTANCE = new NaConfig();
    NaConfig getTranslatorMode() {return this;}
    int Int() {return 0;}
}
class NekoConfig {
    static final NekoConfig translateToLang = new NekoConfig();
    String String() {return "fr";}
}
class MessageHelper {
    static boolean shouldKeepOriginalForManualTranslation(int mode) {return false;}
    static String buildTranslatedDisplayText(String text, TLRPC.TL_textWithEntities value, boolean keep) {return text;}
}
class AlertUtil {
    static Runnable retry;
    static void showTransFailedDialog(Object ctx, boolean unsupported, String message, Runnable action) {retry = action;}
}
class Translator {
    static class Companion {
        interface TranslateCallBack2 {
            void onSuccess(TLRPC.TL_textWithEntities result);
            void onFailed(boolean unsupported, String message);
        }
        interface TranslateCallBack3 {
            void onSuccess(TranslateController.PollText result);
            void onFailed(boolean unsupported, String message);
        }
    }
    static final ArrayList<Runnable> success = new ArrayList<>(), failure = new ArrayList<>();
    static void translatePoll(Locale locale, TranslateController.PollText poll, Companion.TranslateCallBack3 callback) {
        success.add(() -> callback.onSuccess(new TranslateController.PollText()));
        failure.add(() -> callback.onFailed(false, "failure"));
    }
    static void translate(Locale locale, String text, List<TLRPC.MessageEntity> entities, Companion.TranslateCallBack2 callback) {
        success.add(() -> callback.onSuccess(new TLRPC.TL_textWithEntities()));
        failure.add(() -> callback.onFailed(false, "failure"));
    }
}

class ChatMessageCell {
    MessageObject object;
    ChatMessageCell(MessageObject object) {this.object = object;}
    MessageObject getMessageObject() {return object;}
    void invalidate() {}
}

class TranslateController {
    static class PollText {static PollText fromPoll(Object media) {return new PollText();}}
    boolean loading, manual;
    void addAsTranslatingItem(MessageObject message) {loading = true;}
    void addAsManualTranslate(MessageObject message) {manual = true;}
    void removeAsTranslatingItem(MessageObject message) {loading = false;}
    void removeAsManualTranslate(MessageObject message) {manual = false;}
}

class Fragment {
    boolean isFinished;
    public void onFragmentDestroy() {isFinished = true;}
    boolean isFinishing() {return false;}
}
public class NagramTranslationLifecycleTest extends Fragment {
    static class Bulletin {static void removeDelegate(Object o) {}}
    void cancelAyuMessageAnimations() {}
    void dimBehindView(boolean show) {}
    Object getParentActivity() {return this;}
    void prepareMessageCellForSnapshot(ChatMessageCell c) {}
    boolean shouldCaptureSnapshot(ChatMessageCell c) {return false;}
    Bitmap captureCellSnapshot(ChatMessageCell c) {return null;}
    int updates;
    void updateMessageCellAnimated(ChatMessageCell c, MessageObject m, Bitmap b) {updates++;}
    private final TranslateController controller = new TranslateController();
    private TranslateController getTranslateController() {return controller;}

    // HANDLERS
    // DESTROY

    public static void main(String[] args) {
        NagramTranslationLifecycleTest test = new NagramTranslationLifecycleTest();
        MessageObject original = new MessageObject();
        if (args[0].equals("poll")) original.messageOwner.media = new TLRPC.TL_messageMediaPoll();
        ChatMessageCell cell = new ChatMessageCell(original);
        TranslateController state = test.controller;
        test.toggleOrTranslate(cell, original, Locale.FRENCH);
        assert state.loading && state.manual;
        switch (args[1]) {
            case "destroy":
                test.onFragmentDestroy();
                assert !state.loading && !state.manual;
                Translator.success.get(0).run();
                assert test.updates == 0 && !original.translated;
                return;
            case "recycled":
                cell.object = new MessageObject();
                Translator.success.get(0).run();
                assert !state.loading && !state.manual && test.updates == 0;
                return;
            case "late-success":
                test.toggleOrTranslate(cell, original, Locale.GERMAN);
                Translator.success.get(1).run();
                Translator.success.get(0).run();
                assert "de".equals(original.messageOwner.translatedToLanguage) && test.updates == 1;
                break;
            case "late-failure":
                test.toggleOrTranslate(cell, original, Locale.GERMAN);
                Translator.failure.get(0).run();
                assert state.loading && state.manual && AlertUtil.retry == null;
                Translator.success.get(1).run();
                break;
            case "retry":
                Translator.failure.get(0).run();
                assert !state.loading && !state.manual;
                AlertUtil.retry.run();
                Translator.success.get(1).run();
                assert "fr".equals(original.messageOwner.translatedToLanguage);
                break;
            case "late-retry":
                Translator.failure.get(0).run();
                test.toggleOrTranslate(cell, original, Locale.GERMAN);
                Translator.success.get(1).run();
                AlertUtil.retry.run();
                assert "de".equals(original.messageOwner.translatedToLanguage) && test.updates == 1;
                break;
            case "toggle":
                Translator.success.get(0).run();
                test.toggleOrTranslate(cell, original, null);
                assert !state.loading && !state.manual && !original.translated && test.updates == 2;
                return;
            default: throw new AssertionError(args[1]);
        }
        assert !state.loading && state.manual && original.translated;
    }
}
