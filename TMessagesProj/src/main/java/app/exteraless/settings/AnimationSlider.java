package app.exteraless.settings;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;

import app.exteraless.appearance.FloatingDockConfig;
import app.exteraless.settingslist.ExpressiveStyle;

final class AnimationSlider extends LinearLayout {
    private final SeekBar slider;
    private final TextView labelValue;
    private final TextView decrease, increase;
    private final int min, max;
    private final IntSupplier read;
    private final IntConsumer write;
    private final IntFunction<String> format;

    AnimationSlider(Context context, ExpressiveStyle colors, String label, int min, int max, int step,
                    IntSupplier read, IntConsumer write, IntFunction<String> format) {
        super(context);
        this.min = min;
        this.max = max;
        this.read = read;
        this.write = write;
        this.format = format;

        setOrientation(VERTICAL);
        setPadding(dp(12), dp(14), dp(12), dp(8));
        setBackground(ExpressiveStyle.shape(colors.surface, 22, 22));

        LinearLayout title = new LinearLayout(context);
        title.setPaddingRelative(dp(8), 0, dp(8), 0);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.addView(ExpressiveStyle.label(context, label, 16, colors.text, true), new LayoutParams(0, -2, 1));
        labelValue = ExpressiveStyle.label(context, "", 15, colors.primary, true);
        title.addView(labelValue);
        addView(title, -1, -2);

        LinearLayout controls = new LinearLayout(context);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        decrease = changeButton(context, colors, "−", FloatingDockConfig.tr("Уменьшить", "Decrease") + " · " + label);
        increase = changeButton(context, colors, "+", FloatingDockConfig.tr("Увеличить", "Increase") + " · " + label);
        controls.addView(decrease, dp(48), dp(48));
        slider = new SeekBar(context) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            protected synchronized void onDraw(Canvas canvas) {
                float start = getPaddingLeft();
                float end = getWidth() - getPaddingRight();
                float center = getHeight() / 2f;
                float ratio = getProgress() / (float) getMax();
                boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
                float thumb = start + (end - start) * (rtl ? 1f - ratio : ratio);
                float radius = dp(4);
                paint.setColor(colors.outline);
                canvas.drawRoundRect(start, center - radius, end, center + radius, radius, radius, paint);
                paint.setColor(colors.primary);
                canvas.drawRoundRect(rtl ? thumb : start, center - radius, rtl ? end : thumb,
                        center + radius, radius, radius, paint);
                if (isPressed() || isFocused()) {
                    paint.setColor(ExpressiveStyle.mix(colors.surface, colors.primary, .28f));
                    canvas.drawCircle(thumb, center, dp(17), paint);
                }
                paint.setColor(colors.primary);
                canvas.drawCircle(thumb, center, dp(11), paint);
            }
        };
        slider.setBackground(null);
        slider.setPadding(dp(17), 0, dp(17), 0);
        slider.setMax(max - min);
        slider.setContentDescription(label);
        controls.addView(slider, new LayoutParams(0, dp(58), 1f));
        controls.addView(increase, dp(48), dp(48));
        addView(controls, -1, -2);

        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int value = min + progress;
                updateValue(value);
                if (fromUser) AnimationSlider.this.write.accept(value);
            }

            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        decrease.setOnClickListener(v -> step(-step));
        increase.setOnClickListener(v -> step(step));
        refresh();
    }

    private TextView changeButton(Context context, ExpressiveStyle colors, String glyph, String label) {
        TextView button = ExpressiveStyle.label(context, glyph, 24, colors.text, false);
        button.setGravity(Gravity.CENTER);
        button.setContentDescription(label);
        button.setBackground(ExpressiveStyle.ripple(ExpressiveStyle.shape(colors.hero, 16, 16), colors.text));
        return button;
    }

    private void updateValue(int value) {
        labelValue.setText(format.apply(value));
        decrease.setEnabled(value > min);
        increase.setEnabled(value < max);
        decrease.setAlpha(decrease.isEnabled() ? 1f : .45f);
        increase.setAlpha(increase.isEnabled() ? 1f : .45f);
    }

    private void step(int amount) {
        int value = Math.max(min, Math.min(max, min + slider.getProgress() + amount));
        write.accept(value);
        slider.setProgress(value - min);
    }

    void refresh() {
        int value = Math.max(min, Math.min(max, read.getAsInt()));
        slider.setProgress(value - min);
        updateValue(value);
    }
}
