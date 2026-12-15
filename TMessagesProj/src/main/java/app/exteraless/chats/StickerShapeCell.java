package app.exteraless.chats;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.util.Arrays;

import app.exteraless.appearance.ShapePreview;
import app.exteraless.features.BuiltInFeatures;

/** Плитки выбора формы стикеров с общей областью нажатия для подписи и примера. */
public class StickerShapeCell extends LinearLayout {
    private static class StickerShape extends ShapePreview {
        private final int shape;
        private final TextView caption;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Path bubble = new Path();
        private final float[] corners = new float[8];
        private final float longestWord;
        private boolean compact;

        StickerShape(Context context, int shape, String label) {
            super(context, label, 8);
            this.shape = shape;
            caption = new TextView(context);
            caption.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            caption.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            caption.setText(label);
            caption.setIncludeFontPadding(false);
            float longest = 0;
            for (String word : label.split("\\s+")) longest = Math.max(longest, caption.getPaint().measureText(word));
            longestWord = longest;
            addView(caption);
            arrange(false);
        }

        private void arrange(boolean compact) {
            this.compact = compact;
            setMinimumHeight(dp(compact ? 64 : 108));
            caption.setGravity(compact ? Gravity.START | Gravity.CENTER_VERTICAL : Gravity.CENTER);
            caption.setLayoutParams(compact
                    ? LayoutHelper.createFrameRelatively(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                        Gravity.CENTER_VERTICAL, 84, 6, 0, 6)
                    : LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                        Gravity.TOP, 0, 88, 0, 0));
        }

        void updateColor() {
            int surface = Theme.getColor(Theme.key_windowBackgroundWhite) | Color.BLACK;
            int accent = Theme.getColor(Theme.key_windowBackgroundWhiteValueText);
            caption.setTextColor(isSelected() && ColorUtils.calculateContrast(accent, surface) >= 4.5
                    ? accent : Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        }

        @Override protected void onDraw(Canvas canvas) {
            if (compact) {
                drawCard(canvas, LocaleController.isRTL ? getWidth() - dp(72) : 0, (getHeight() - dp(60)) / 2, dp(72), dp(60));
            } else {
                drawCard(canvas, 0, 0, getWidth(), dp(80));
            }
        }

        @Override protected void drawSample(Canvas canvas, int width, int height, float selection) {
            int color = BuiltInFeatures.expressiveSettings()
                    ? ColorUtils.blendARGB(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2),
                        Theme.getColor(Theme.key_windowBackgroundWhiteValueText), selection)
                    : Theme.getColor(Theme.key_switchTrack);
            paint.setColor(Theme.multAlpha(color, .36f + .17f * selection));
            float inset = dp(10) + dp(3) * selection;
            rect.set(inset, inset, width - inset, height - inset);
            if (shape == 2) {
                Arrays.fill(corners, dp(SharedConfig.bubbleRadius));
                int tail = LocaleController.isRTL ? 4 : 6;
                corners[tail] = corners[tail + 1] = corners[0] / 3f;
                bubble.rewind();
                bubble.addRoundRect(rect, corners, Path.Direction.CW);
                canvas.drawPath(bubble, paint);
            } else {
                int radius = shape == 1 ? dp(6) : 0;
                canvas.drawRoundRect(rect, radius, radius, paint);
            }
        }
    }

    private final StickerShape[] options = new StickerShape[3];

    public StickerShapeCell(Context context) {
        super(context);
        setBaselineAligned(false);
        setLayoutDirection(LocaleController.isRTL ? LAYOUT_DIRECTION_RTL : LAYOUT_DIRECTION_LTR);
        setPadding(dp(17), dp(10), dp(17), dp(12));
        setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        for (int i = 0; i < options.length; i++) {
            final int index = i;
            String label = LocaleController.getString(i == 0 ? R.string.Default : i == 1
                    ? R.string.OEChatsStickerShapeRounded : R.string.OEChatsStickerShapeMessage);
            StickerShape option = options[i] = new StickerShape(context, index, label);
            addView(option, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 4, 0, 4, 0));
            option.setOnClickListener(v -> {
                if (ChatsConfig.stickerShape() == index) return;
                ChatsConfig.stickerShape.setConfigInt(index);
                updateSelection(true);
                updateStickerPreview();
            });
        }
        updateSelection(false);
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec) - getPaddingLeft() - getPaddingRight();
        int tile = width / options.length - 2 * dp(4);
        boolean stack = tile < dp(56);
        for (StickerShape option : options) stack |= option.longestWord > tile;
        if (stack != (getOrientation() == VERTICAL)) {
            setOrientation(stack ? VERTICAL : HORIZONTAL);
            for (StickerShape option : options) {
                option.arrange(stack);
                option.setLayoutParams(stack
                        ? LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 4, 2, 4, 2)
                        : LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 4, 0, 4, 0));
            }
        }
        super.onMeasure(widthSpec, heightSpec);
    }

    public void updateSelection(boolean animated) {
        int selected = ChatsConfig.stickerShape();
        for (StickerShape option : options) {
            option.setChecked(option.shape == selected, animated);
            option.updateColor();
        }
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        updateSelection(false);
    }

    @Override public void invalidate() {
        super.invalidate();
        if (options == null) return;
        for (StickerShape option : options) {
            if (option != null) {
                option.updateColor();
                option.invalidate();
            }
        }
    }

    protected void updateStickerPreview() {}
}
