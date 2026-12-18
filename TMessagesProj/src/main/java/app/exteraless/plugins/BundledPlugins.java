package app.exteraless.plugins;

import android.app.Activity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

import app.exteraless.appearance.FloatingDockConfig;

/**
 * Плагины, которые идут вместе с materialless (assets/bundled_plugins).
 * Ставятся через обычный путь установки плагинов, с согласием на разрешения.
 */
public final class BundledPlugins {

    public static final class Entry {
        public final String id;
        public final String asset;
        public final String titleRu;
        public final String titleEn;
        public final boolean hasSettings;

        Entry(String id, String titleRu, String titleEn, boolean hasSettings) {
            this.id = id;
            this.asset = "bundled_plugins/" + id + ".plugin";
            this.titleRu = titleRu;
            this.titleEn = titleEn;
            this.hasSettings = hasSettings;
        }

        public String title() {
            return FloatingDockConfig.tr(titleRu, titleEn);
        }
    }

    public static final Entry HIDE_SHORTCUTS = new Entry("hide_shortcuts",
            "Скрыть ярлыки", "Hide shortcuts", false);
    public static final Entry IN_APP_NOTIFICATIONS = new Entry("in_app_notifications",
            "Уведомления в приложении", "In-app notifications", true);

    public static final Entry HIDE_VIA_BOT = new Entry("hide_via_bot",
            "Скрыть подпись via @bot", "Hide via @bot label", false);

    public static final Entry[] ALL = {HIDE_SHORTCUTS, IN_APP_NOTIFICATIONS, HIDE_VIA_BOT};

    public static boolean hideViaBot() {
        if (app.exteraless.features.BuiltInFeatures.hideViaBot()) return true;
        PluginsController controller = PluginsController.getInstance();
        if (!controller.isEngineEnabled() || controller.isSafeMode()) return false;
        Plugin plugin = controller.getPlugin(HIDE_VIA_BOT.id);
        return plugin != null && plugin.isEnabled() && plugin.loaded;
    }

    private BundledPlugins() {
    }

    public static Plugin installed(Entry entry) {
        try {
            return PluginsController.getInstance().getPlugin(entry.id);
        } catch (Throwable t) {
            return null;
        }
    }

    public static boolean isEnabled(Entry entry) {
        Plugin plugin = installed(entry);
        return plugin != null && plugin.isEnabled();
    }

    public static void setEnabled(Entry entry, boolean enabled) {
        PluginsController.getInstance().setPluginEnabled(entry.id, enabled);
    }

    /** Копирует плагин из assets во временный файл и запускает обычную установку с согласием. */
    public static void install(Activity activity, Entry entry) {
        try {
            File dir = new File(activity.getCacheDir(), "bundled_plugins");
            if (!dir.exists() && !dir.mkdirs()) {
                return;
            }
            File file = new File(dir, entry.id + PluginsConstants.PLUGIN_EXT);
            try (InputStream in = activity.getAssets().open(entry.asset);
                 FileOutputStream out = new FileOutputStream(file)) {
                byte[] buffer = new byte[16 * 1024];
                int n;
                while ((n = in.read(buffer)) > 0) {
                    out.write(buffer, 0, n);
                }
            }
            PluginInstallHelper.confirmAndInstall(activity, file);
        } catch (Throwable ignore) {
        }
    }
}
