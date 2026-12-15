package app.exteraless.icons.picker;

import android.os.Looper;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.Nullable;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.ui.LaunchActivity;

import app.exteraless.icons.IconPacksConfig;

/**
 * Контроллер плавающего пикера иконок (порт
 * {@code com.exteragram.messenger.icons.ui.picker.IconPickerController}).
 *
 * Держит единственный экземпляр {@link IconPickerView}, добавленный поверх основного контейнера
 * {@link LaunchActivity}. Появляется сам, как только {@link IconObserver} видит первую иконку
 * в режиме редактирования пака.
 */
public class IconPickerController {

    @Nullable
    private static volatile IconPickerView pickerView;
    private static boolean initializing;

    private IconPickerController() {
    }

    public static boolean isActive() {
        return pickerView != null;
    }

    /** Включает/выключает пикер. Безопасно звать с любого потока. */
    public static void setActive(LaunchActivity activity, boolean active) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            AndroidUtilities.runOnUIThread(() -> setActive(activity, active));
            return;
        }
        if (!active) {
            if (pickerView != null && pickerView.getContext() == activity) hide();
            return;
        }
        if (initializing || activity == null || activity != LaunchActivity.instance
                || activity.isFinishing() || activity.isDestroyed() || !IconPacksConfig.isEditing()) return;
        if (pickerView != null && pickerView.getContext() == activity
                && pickerView.getParent() == activity.getMainContainerFrameLayout()) return;
        show(activity);
    }

    private static void show(LaunchActivity activity) {
        initializing = true;
        try {
            FrameLayout container = activity.getMainContainerFrameLayout();
            if (container == null) {
                return;
            }
            onDestroy();
            IconObserver.setSuspended(true);
            IconPickerView view = new IconPickerView(activity);
            pickerView = view;
            container.addView(view, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            view.showFab();
        } catch (Throwable t) {
            FileLog.e("openExtera: failed to show icon picker", t);
            onDestroy(activity);
        } finally {
            IconObserver.setSuspended(false);
            initializing = false;
        }
    }

    private static void hide() {
        IconPickerView view = pickerView;
        IconObserver.clear();
        if (view == null) {
            return;
        }
        pickerView = null;
        view.dismiss(() -> removeFromParent(view));
    }

    private static void removeFromParent(IconPickerView view) {
        if (view.getParent() instanceof ViewGroup) {
            ((ViewGroup) view.getParent()).removeView(view);
        }
    }

    /** Обновляет список иконок после смены экрана. */
    public static void invalidateIcons() {
        IconPickerView view = pickerView;
        if (view != null) {
            AndroidUtilities.runOnUIThread(() -> {
                if (view == pickerView) view.updateItems();
            });
        }
    }

    /**
     * Точка для {@code LaunchActivity.onBackPressed}: свёрнутый пикер назад не перехватывает,
     * развёрнутый — сворачивается и съедает нажатие.
     */
    public static boolean onBackPressed(boolean invoked) {
        IconPickerView view = pickerView;
        return view != null && view.onBackPressed(invoked);
    }

    public static void onDestroy(LaunchActivity owner) {
        IconPickerView view = pickerView;
        if (view != null && view.getContext() == owner) onDestroy();
    }

    /** Оставляем вызов без аргументов для плагинов. */
    public static void onDestroy() {
        IconPickerView view = pickerView;
        pickerView = null;
        if (view != null) {
            view.saveConfig();
            removeFromParent(view);
        }
    }

    /** Завершает сессию редактирования и убирает пикер. */
    public static void finishEditing() {
        IconPacksConfig.setEditingPackId(null);
        if (Looper.myLooper() == Looper.getMainLooper()) {
            hide();
        } else {
            AndroidUtilities.runOnUIThread(() -> {
                if (!IconPacksConfig.isEditing()) hide();
            });
        }
    }
}
