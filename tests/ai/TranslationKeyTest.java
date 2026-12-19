import java.util.*;
import java.util.function.BiConsumer;

@interface NonNull {}
class LocaleController {
    static Locale current = Locale.TAIWAN;
    static LocaleController getInstance() {return new LocaleController();}
    Locale getCurrentLocale() {return current;}
    static String getString(int key) {return "error";}
}
class TextUtils {
    static boolean isEmpty(String s) {return s == null || s.isEmpty();}
    static boolean equals(String a, String b) {return Objects.equals(a, b);}
}
class TranslatorKt {
    static Locale getCode2Locale(String code) {return code.isEmpty() ? LocaleController.current : Locale.forLanguageTag(code.replace('_', '-'));}
    static String getLocale2code(Locale locale) {return locale.toLanguageTag();}
}
class NekoConfig {
    static final NekoConfig translateToLang = new NekoConfig(), translationProvider = new NekoConfig();
    int provider = 1;
    String lang = "";
    String String() {return lang;}
    int Int() {return provider;}
}
class TranslatorUtils {
    // RESOLVE
    // MATCH
}
class TLRPC {
    static class MessageEntity {}
    static class TL_textWithEntities {String text; ArrayList<MessageEntity> entities;}
    static class TL_messages_translateText {
        int flags;
        String to_lang;
        final List<TL_textWithEntities> text = new ArrayList<>();
    }
    static class TL_messages_translateResult {ArrayList<TL_textWithEntities> result = new ArrayList<>();}
}
class Translator {
    static final int providerTelegram = 8;
    static class Companion {
        interface TranslateCallBack2 {
            void onSuccess(TLRPC.TL_textWithEntities result);
            void onFailed(boolean unsupported, String error);
        }
    }
    static Companion.TranslateCallBack2 pending;
    static Locale requested;
    static void translate(Locale target, String text, ArrayList<TLRPC.MessageEntity> entities, Companion.TranslateCallBack2 result) {
        Objects.requireNonNull(entities);
        requested = target;
        pending = result;
    }
}
class AndroidUtilities {
    static void runOnUIThread(Runnable r) {r.run();}
    static void runOnUIThread(Runnable r, long delay) {r.run();}
}
class Emoji {static boolean fullyConsistsOfEmojis(String caption) {return false;}}
class R {static class string {static int TranslationFailedAlert2;}}
class Bulletin {static int TYPE_ERROR;}
class NotificationCenter {
    static int showBulletin, messageTranslated;
    static NotificationCenter getInstance(int account) {return new NotificationCenter();}
    static NotificationCenter getGlobalInstance() {return new NotificationCenter();}
    void postNotificationName(Object... args) {}
}
class TranslateAlert2 {
    static TLRPC.TL_textWithEntities preprocess(Object source, TLRPC.TL_textWithEntities result) {return result;}
}

class TL_stories {
    static final class StoryItem {
        String caption = "original", detectedLng, translatedLng;
        TLRPC.TL_textWithEntities translatedText;
        ArrayList<TLRPC.MessageEntity> entities = new ArrayList<>();
        long dialogId;
        int id;
        StoryItem(long dialogId, int id) {this.dialogId = dialogId; this.id = id;}
    }
}

class MessageObject {
    static class Owner {
        String message = "original", originalLanguage, translatedToLanguage;
        TLRPC.TL_textWithEntities translatedText;
        ArrayList<TLRPC.MessageEntity> entities = new ArrayList<>();
    }
    final Owner messageOwner = new Owner();
    boolean translated;
    private final long dialogId;
    private final int id;
    MessageObject(long dialogId, int id) {this.dialogId = dialogId; this.id = id;}
    long getDialogId() {return dialogId;}
    int getId() {return id;}
}

public class TranslationKeyTest {
    // STORY_KEY
    // MESSAGE_KEY
    final Set<MessageKey> translatingPhotos = new HashSet<>();
    final Set<StoryKey> translatingStories = new HashSet<>();
    final int currentAccount = 0;
    TranslationKeyTest getMessagesController() {return this;}
    TranslationKeyTest getStoriesController() {return this;}
    TranslationKeyTest getStoriesStorage() {return this;}
    TranslationKeyTest getMessagesStorage() {return this;}
    TranslationKeyTest getConnectionsManager() {return this;}
    void putStoryInternal(long dialog, Object item) {}
    void updateMessageCustomParams(long dialog, Object owner) {}
    boolean isLanguageRestricted(String language) {return "en".equals(language);}
    String requested;
    BiConsumer<Object, Object> callback;
    void sendRequest(TLRPC.TL_messages_translateText req, BiConsumer<Object, Object> result) {
        requested = req.to_lang;
        callback = result;
    }
    // CONTROLLER

    void verify(String scenario) {
        MessageObject photo = new MessageObject(10, 5);
        TL_stories.StoryItem story = new TL_stories.StoryItem(10, 5);
        if (scenario.equals("restricted")) {
            assert !canTranslatePhoto(photo, "en");
            assert canTranslatePhoto(photo, "de");
            return;
        }
        if (scenario.equals("legacy")) {
            photo.messageOwner.translatedToLanguage = "zh-tw";
            photo.messageOwner.translatedText = new TLRPC.TL_textWithEntities();
            assert canTranslatePhoto(photo, null);
            LocaleController.current = Locale.CHINA;
            assert !canTranslatePhoto(photo, null);
            return;
        }
        if (scenario.equals("null-entities")) {
            story.entities = null;
            photo.messageOwner.entities = null;
            translateStory(story, null);
            translatePhoto(photo, null);
            return;
        }
        boolean isStory = scenario.endsWith("story");
        boolean telegram = scenario.startsWith("telegram");
        if (telegram) NekoConfig.translationProvider.provider = Translator.providerTelegram;
        if (scenario.equals("explicit")) NekoConfig.translateToLang.lang = "pt-BR";
        String expected = scenario.equals("explicit") ? "pt-BR" : "zh-TW";
        if (isStory) {
            translateStory(story, null);
            assert isTranslatingStory(story);
        } else translatePhoto(photo, null);
        LocaleController.current = Locale.FRENCH;
        NekoConfig.translateToLang.lang = "de";
        var result = new TLRPC.TL_textWithEntities();
        result.text = "translated";
        if (telegram) {
            assert expected.equals(requested) : requested;
            var response = new TLRPC.TL_messages_translateResult();
            response.result.add(result);
            callback.accept(response, null);
        } else {
            assert expected.equals(Translator.requested.toLanguageTag());
            Translator.pending.onSuccess(result);
        }
        assert expected.equals(isStory ? story.translatedLng : photo.messageOwner.translatedToLanguage);
        assert !isTranslatingStory(story) && translatingPhotos.isEmpty();
        assert !(isStory ? canTranslateStory(story) : canTranslatePhoto(photo, null));
        NekoConfig.translateToLang.lang = expected;
        assert isStory ? canTranslateStory(story) : canTranslatePhoto(photo, null);
    }

    public static void main(String[] args) {
        if (args.length > 0) {
            new TranslationKeyTest().verify(args[0]);
            return;
        }
        StoryKey story = new StoryKey(new TL_stories.StoryItem(-100L, 42));
        StoryKey sameStory = new StoryKey(new TL_stories.StoryItem(-100L, 42));
        StoryKey otherStory = new StoryKey(new TL_stories.StoryItem(-200L, 42));
        assert story.equals(sameStory) && story.hashCode() == sameStory.hashCode();
        assert !story.equals(otherStory);
        assert new HashSet<>(List.of(story)).contains(sameStory);

        MessageKey message = new MessageKey(new MessageObject(300L, 42));
        MessageKey sameMessage = new MessageKey(new MessageObject(300L, 42));
        MessageKey otherMessage = new MessageKey(new MessageObject(301L, 42));
        assert message.equals(sameMessage) && message.hashCode() == sameMessage.hashCode();
        assert !message.equals(otherMessage);
        assert new HashSet<>(List.of(message)).contains(sameMessage);
    }
}
