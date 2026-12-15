package app.exteraless.components;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.ColorFilter;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;

import app.exteraless.appearance.MaterialMotion;
import app.exteraless.icons.BaseIconPacks;
import app.exteraless.icons.IconPackManager;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.ChatActivityEnterViewAnimatedIconView;
import org.telegram.ui.Components.LayoutHelper;

/**
 * Статичные иконки поля ввода вместо анимаций RLottie.
 *
 * Анимацию иконпаком не подменишь — в паке лежат обычные картинки, поэтому при активном
 * наборе иконок кнопка эмодзи и кнопка голоса/видео собираются из этого класса: две
 * наложенные ImageView, между которыми состояние перетекает масштабом и прозрачностью.
 */
@SuppressLint("ViewConstructor")
public class ChatActivityEnterViewStaticIconView extends FrameLayout {

    private static final int TRANSITION_DURATION = 200;
    private static final float HIDDEN_SCALE = 0.1f;

    public enum State {
        VOICE(R.drawable.input_mic_pressed),
        VIDEO(R.drawable.input_video_pressed),
        STICKER(R.drawable.msg_sticker),
        KEYBOARD(R.drawable.input_keyboard),
        SMILE(R.drawable.input_smile),
        GIF(R.drawable.msg_gif),
        MENU(R.drawable.ic_ab_other);

        final int resource;

        State(int resource) {
            this.resource = resource;
        }
    }

    private final ImageView[] buttonViews = new ImageView[2];
    private ValueAnimator buttonsAnimation;
    private int selected;
    private final int[] displayed = new int[2];
    private State currentState;
    private boolean formatMode;

    public ChatActivityEnterViewStaticIconView(Context context, ChatActivityEnterView enterView) {
        this(context, enterView, 32);
    }

    public ChatActivityEnterViewStaticIconView(Context context, ChatActivityEnterView enterView, int sizeDp) {
        super(context);
        setWillNotDraw(false);
        for (int i = 0; i < buttonViews.length; i++) {
            buttonViews[i] = new ImageView(context);
            buttonViews[i].setColorFilter(new PorterDuffColorFilter(enterView.getThemedColor(Theme.key_chat_messagePanelIcons), PorterDuff.Mode.MULTIPLY));
            buttonViews[i].setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            addView(buttonViews[i], LayoutHelper.createFrame(sizeDp, sizeDp, Gravity.CENTER));
        }
        settle();
    }

    /**
     * Нужны ли статичные иконки: порт {@code IconManager.isBasePackOnly(IconPackType.DEFAULT)}.
     * Анимации остаются, только пока не выбран ни встроенный набор, ни пользовательский пак.
     */
    public static boolean isStaticIconsEnabled() {
        try {
            return BaseIconPacks.getSelected() != BaseIconPacks.BASE_DEFAULT
                    || IconPackManager.getInstance().hasReplacements();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static State fromAnimatedState(ChatActivityEnterViewAnimatedIconView.State state) {
        if (state == null) {
            return null;
        }
        switch (state) {
            case VOICE: return State.VOICE;
            case VIDEO: return State.VIDEO;
            case STICKER: return State.STICKER;
            case KEYBOARD: return State.KEYBOARD;
            case GIF: return State.GIF;
            case MENU: return State.MENU;
            default: return State.SMILE;
        }
    }

    public static ChatActivityEnterViewAnimatedIconView.State toAnimatedState(State state) {
        if (state == null) {
            return null;
        }
        switch (state) {
            case VOICE: return ChatActivityEnterViewAnimatedIconView.State.VOICE;
            case VIDEO: return ChatActivityEnterViewAnimatedIconView.State.VIDEO;
            case STICKER: return ChatActivityEnterViewAnimatedIconView.State.STICKER;
            case KEYBOARD: return ChatActivityEnterViewAnimatedIconView.State.KEYBOARD;
            case GIF: return ChatActivityEnterViewAnimatedIconView.State.GIF;
            case MENU: return ChatActivityEnterViewAnimatedIconView.State.MENU;
            default: return ChatActivityEnterViewAnimatedIconView.State.SMILE;
        }
    }

    public State getCurrentState() {
        return currentState;
    }

    public void setColorFilter(ColorFilter colorFilter) {
        buttonViews[0].setColorFilter(colorFilter);
        buttonViews[1].setColorFilter(colorFilter);
    }

    private void stopTransition() {
        if (buttonsAnimation != null) {
            ValueAnimator previous = buttonsAnimation;
            buttonsAnimation = null;
            previous.cancel();
        }
    }

    private void blend(float fraction) {
        for (int i = 0; i < buttonViews.length; i++) {
            float alpha = i == selected ? fraction : 1f - fraction;
            float scale = HIDDEN_SCALE + (1f - HIDDEN_SCALE) * alpha;
            buttonViews[i].setAlpha(alpha);
            buttonViews[i].setScaleX(scale);
            buttonViews[i].setScaleY(scale);
        }
    }

    private void settle() {
        blend(1f);
        buttonViews[selected].setVisibility(VISIBLE);
        buttonViews[1 - selected].setVisibility(GONE);
    }

    @Override
    protected void onDetachedFromWindow() {
        stopTransition();
        settle();
        super.onDetachedFromWindow();
    }

    public void setState(State state, boolean animate) {
        if (state == null) return;
        currentState = state;
        if (!formatMode) showIcon(state.resource, animate);
        if (state == State.VOICE || state == State.VIDEO || state == State.MENU) {
            setContentDescription(LocaleController.getString(state == State.MENU ? R.string.AccDescrOpenMenu2
                    : state == State.VOICE ? R.string.AccDescrVoiceMessage : R.string.AccDescrVideoMessage));
        }
    }

    public void setFormatMode(boolean format, boolean animated) {
        if (formatMode == format) return;
        formatMode = format;
        showIcon(format ? R.drawable.msg_edit : currentState == null ? State.SMILE.resource : currentState.resource, animated);
    }

    private void showIcon(int resource, boolean animate) {
        animate = animate && displayed[selected] != 0 && isAttachedToWindow() && MaterialMotion.enabled();
        if (animate && resource == displayed[selected]) return;
        stopTransition();
        // On reversal keep both layers exactly where the previous frame left them.
        // For a third state replace the less visible layer.
        if (animate && (displayed[1 - selected] == resource || buttonViews[selected].getAlpha() >= .5f)) {
            selected = 1 - selected;
        }
        displayed[selected] = resource;
        buttonViews[selected].setImageResource(resource);
        float start = buttonViews[selected].getAlpha();
        if (!animate || start >= 1f) {
            settle();
        } else {
            buttonViews[selected].setVisibility(VISIBLE);
            buttonsAnimation = ValueAnimator.ofFloat(start, 1f);
            buttonsAnimation.addUpdateListener(a -> blend((float) a.getAnimatedValue()));
            buttonsAnimation.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    if (animation == buttonsAnimation) {
                        buttonsAnimation = null;
                        settle();
                    }
                }
            });
            buttonsAnimation.setDuration(Math.round(TRANSITION_DURATION * (1f - start)));
            buttonsAnimation.start();
        }

    }
}
