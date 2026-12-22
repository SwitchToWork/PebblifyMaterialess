import java.util.*;

public class SettingsDeepLinkTest {
    static final String HOST_NAGRAM="nasettings",HOST_EXTERALESS="exteraless";
    static final String MATERIALLESS_CHANNEL="oppochatt";
    static final String HOST_MATERIALLESS="materialless",MATERIALLESS_SETTINGS_DOMAIN="materialless.bonanalama.workers.dev";
    static final Map<String,String> TRANSLATOR_ROWS=new HashMap<>(),MOVED_ROWS=new HashMap<>(),NAGRAM_ROWS=new HashMap<>();
    // PRODUCTION_SCREENS
    // PRODUCTION_ROUTES
    static class Activity {}
    static class Uri {
        final List<String> segments;
        final String row, host;
        Uri(String path,String row){this(MATERIALLESS_SETTINGS_DOMAIN,path,row);}
        Uri(String host,String path,String row){segments=Arrays.asList(path.split("/"));this.row=row;this.host=host;}
        List<String> getPathSegments(){return segments;}
        String getScheme(){return "https";}
        String getHost(){return host;}
        String getPath(){return "/"+String.join("/",segments);}
        static String encode(String value){return value.replace(" ", "%20");}
        String getQueryParameter(String key){return "r".equals(key)?row:null;}
    }
    static class TextUtils {static boolean isEmpty(String value){return value==null||value.isEmpty();}}
    static class AndroidUtilities {static void runOnUIThread(Runnable task){task.run();}}
    static class BaseFragment {}
    static class BaseNekoSettingsActivity extends BaseFragment {String target;void scrollToRow(String key,Runnable unknown){target=key;}}
    static class BaseNekoXSettingsActivity extends BaseFragment {void scrollToRow(String key,Runnable unknown){}void importToRow(String key,String value,Runnable unknown){}}
    interface Callback {void presentFragment(BaseFragment fragment);}
    static class PasscodeHelper {static String getSettingsKey(){return "passcode";}}
    static class OpenExteraSettingsActivity extends BaseNekoSettingsActivity {}
    static class OpenExteraGeneralActivity extends BaseNekoSettingsActivity {}
    static class OpenExteraAppearanceActivity extends BaseNekoSettingsActivity {}
    static class OpenExteraOtherActivity extends BaseNekoSettingsActivity {}
    static class OpenExteraAyuMomentsActivity extends BaseNekoSettingsActivity {}
    static class PillStackSettingsActivity extends BaseNekoSettingsActivity {}
    static class MateriallessSettingsActivity extends BaseNekoSettingsActivity {
        String requested;
        static MateriallessSettingsActivity forRow(String row){
            var screen=new MateriallessSettingsActivity();screen.requested=row;return screen;
        }
    }
    static class MessageMotionSettingsActivity extends BaseNekoSettingsActivity {}
    static class QuickStickersSettingsActivity extends BaseNekoSettingsActivity {}
    static class InAppNotificationsSettingsActivity extends BaseNekoSettingsActivity {}
    static class OpenExteraCloudActivity extends BaseNekoSettingsActivity {}
    static class OpenExteraGlyphActivity extends BaseNekoSettingsActivity {}
    static class WeatherSettingsActivity extends BaseNekoSettingsActivity {}
    static class IconPacksActivity extends BaseNekoSettingsActivity {}
    static class AiSettingsActivity extends BaseNekoSettingsActivity {}
    static class NekoPasscodeSettingsActivity extends BaseNekoSettingsActivity {}
    static class NekoEmojiSettingsActivity extends BaseNekoSettingsActivity {}
    static class NekoTranslatorSettingsActivity extends BaseNekoXSettingsActivity {}
    static class NekoAboutActivity extends BaseFragment {}
    static class PluginsActivity extends BaseFragment {}
    static class PrivacySettingsActivity extends BaseFragment {}
    static class LiteModeSettingsActivity extends BaseFragment {}
    static class OpenExteraChatsActivity extends BaseNekoSettingsActivity {
        static final int SCREEN_MENUS=1,SCREEN_MEDIA=2,SCREEN_HIDING=3;
        OpenExteraChatsActivity(){}OpenExteraChatsActivity(int screen){}
    }
    static class OpenExteraAppNavigationActivity extends BaseFragment {void scrollToRow(String key,Runnable unknown){}}
    static void sendLogs(Activity activity,boolean value){}

    static void roundTrip(String key,String row,Class<?> expected) {
        String path=linkPathFor(key);
        if(!isDeepLink(path))throw new AssertionError("Generated link not recognized: "+path);
        BaseFragment[] opened={null};boolean[] unknown={false};
        processDeepLink(new Activity(),new Uri(path,row),screen->opened[0]=screen,()->unknown[0]=true);
        if(unknown[0]||opened[0]==null||opened[0].getClass()!=expected)throw new AssertionError("Broken settings link: "+path);
        if(!row.equals(((BaseNekoSettingsActivity)opened[0]).target))throw new AssertionError("Row was lost: "+row);
        if(opened[0] instanceof MateriallessSettingsActivity s && !row.equals(s.requested))throw new AssertionError("Did not resolve destination before opening");
    }
    public static void main(String[] args) {
        roundTrip("materialless","inputPlate",MateriallessSettingsActivity.class);
        if (!isMateriallessSettingsLink(new Uri("materialless","inputPlate"))
                || !isTelegramSettingsLink("exteraless/materialless")
                || isTelegramSettingsLink("materialless")
                || !isTelegramSettingsLink("oppochatt/materialless")
                || !isTelegramSettingsLink("oppochatt/materialless/appearance")
                || isTelegramSettingsLink("oppochatt/materialless/unknown")
                || isTelegramSettingsLink("oppochatt/1234")
                || isMateriallessSettingsLink(new Uri("v1/profiles","inputPlate"))
                || !settingsLink("t.me","materialless","inputPlate",null)
                        .equals("https://materialless/materialless?r=inputPlate")
                || !isMateriallessSettingsLink(new Uri("materialless","materialless","hideViaBot"))
                || isMateriallessSettingsLink(new Uri("materialless.invalid","materialless","hideViaBot"))
                || !withChannelLink(settingsLink("t.me","materialless","hideViaBot",null))
                        .equals("https://materialless/materialless?r=hideViaBot\nhttps://t.me/oppochatt")) {
            throw new AssertionError("Wrong materialless settings link");
        }
        BaseFragment[] opened = {null};
        processDeepLink(new Activity(), new Uri("oppochatt/materialless", "inputPlate"),
                screen -> opened[0] = screen, () -> { throw new AssertionError("Channel URL was rejected"); });
        if (!(opened[0] instanceof MateriallessSettingsActivity screen) || !"inputPlate".equals(screen.target)) {
            throw new AssertionError("Channel URL lost the target row");
        }
        roundTrip("exteraless_general","pushServiceType",OpenExteraGeneralActivity.class);
        roundTrip("quick_stickers","qsSpeed",QuickStickersSettingsActivity.class);
        roundTrip("message_motion","message_motion_in_style",MessageMotionSettingsActivity.class);
        roundTrip("in_app_notifications","in_app_private",InAppNotificationsSettingsActivity.class);
        System.out.println("Settings links and row navigation: all checks passed");
    }
}
