package app.exteraless.textanimation;

import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import org.telegram.ui.Components.EditTextBoldCursor;

import java.lang.reflect.Method;

/**
 * Мост к классам клиента. В плагине здесь была рефлексия, в клиенте всё обращается напрямую;
 * рефлексия осталась только для скрытого TextView.getVerticalOffset (как и в самом EditTextBoldCursor).
 */
final class TelegramReflection {
    private Method textViewGetVerticalOffsetMethod;

    TelegramReflection() {
        try {
            Method method = TextView.class.getDeclaredMethod("getVerticalOffset", Boolean.TYPE);
            method.setAccessible(true);
            textViewGetVerticalOffsetMethod = method;
        } catch (Throwable th) {
            AnimLog.report("getVerticalOffset lookup", th);
        }
    }

    boolean isEditTextBoldCursor(View view) {
        return view instanceof EditTextBoldCursor;
    }

    boolean readAllowDrawCursor(EditText editText) {
        return !(editText instanceof EditTextBoldCursor) || ((EditTextBoldCursor) editText).isAllowDrawCursor();
    }

    void setAllowDrawCursor(EditText editText, boolean allow) {
        if (editText instanceof EditTextBoldCursor) {
            ((EditTextBoldCursor) editText).setAllowDrawCursor(allow);
        }
    }

    float getVerticalOffset(TextView textView) {
        try {
            if (textViewGetVerticalOffsetMethod != null) {
                Object result = textViewGetVerticalOffsetMethod.invoke(textView, Boolean.FALSE);
                if (result instanceof Integer) {
                    return ((Integer) result).floatValue();
                }
            }
        } catch (Throwable th) {
            AnimLog.report("getVerticalOffset", th);
        }
        return 0.0f;
    }

    /** Цвет курсора поля: его уже выставил ThemeBind.cursorColor(..., key_chat_messagePanelCursor). */
    int getCursorColor(View view, int fallback) {
        if (view instanceof EditTextBoldCursor) {
            int color = ((EditTextBoldCursor) view).getCursorColor();
            if (color != 0) {
                return color;
            }
        }
        return fallback;
    }
}
