package app.exteraless.textanimation;

import android.text.Layout;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

final class ViewHelper {
    private final Settings settings;
    private final TelegramReflection telegram;

    ViewHelper(Settings settings, TelegramReflection telegramReflection) {
        this.settings = settings;
        this.telegram = telegramReflection;
    }

    float textTop(TextView textView) {
        return textView.getExtendedPaddingTop() + this.telegram.getVerticalOffset(textView);
    }

    int getLastLineStart(EditText editText) {
        try {
            Layout layout = editText.getLayout();
            if (layout != null && layout.getLineCount() > 0) {
                return layout.getLineStart(layout.getLineCount() - 1);
            }
            return 0;
        } catch (Throwable th) {
            AnimLog.report("getLastLineStart", th);
            return 0;
        }
    }

    boolean isRtlGlyph(Layout layout, int i) {
        if (!this.settings.rtlEnabled || layout == null) {
            return false;
        }
        try {
            CharSequence text = layout.getText();
            int length = text == null ? 0 : text.length();
            if (length <= 0) {
                return false;
            }
            return layout.isRtlCharAt(Math.max(0, Math.min(i, length - 1)));
        } catch (Throwable th) {
            AnimLog.report("isRtlGlyph", th);
            return false;
        }
    }

    boolean isRtlView(View view) {
        return this.settings.rtlEnabled && view != null && view.getLayoutDirection() == 1;
    }

    int accentColor(View view, int i) {
        return this.telegram.getCursorColor(view, i);
    }

    static int mixRgb(int i, int i2, float f) {
        float fMax = Math.max(0.0f, Math.min(1.0f, f));
        int i3 = (i >> 16) & 255;
        int i4 = (i >> 8) & 255;
        int i5 = i & 255;
        return ((int) (i5 + (((i2 & 255) - i5) * fMax))) | (-16777216) | (((int) (i3 + ((((i2 >> 16) & 255) - i3) * fMax))) << 16) | (((int) (i4 + ((((i2 >> 8) & 255) - i4) * fMax))) << 8);
    }

    float dp(View view, float f) {
        if (view == null) {
            return f;
        }
        return f * view.getResources().getDisplayMetrics().density;
    }

    void haptic(View view, boolean z) {
        if (!this.settings.hapticEnabled || view == null) {
            return;
        }
        try {
            view.performHapticFeedback(z ? 0 : 3, 1);
        } catch (Throwable th) {
            AnimLog.report("haptic", th);
        }
    }
}
