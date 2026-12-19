package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;

public class PhotoViewerPollAttachButtons extends LinearLayout {
    private static final int GAP_DP = 3;

    public final View editButton;
    public final View replaceButton;
    private int fillColor;
    private int textColor = Color.WHITE;

    public PhotoViewerPollAttachButtons(Context context) {
        super(context);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER);
        setPadding(dp(8), dp(3), dp(8), dp(3));

        LayoutParams replaceParams = LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.MATCH_PARENT);
        replaceParams.setMarginEnd(dp(GAP_DP));
        addView(replaceButton = createButton(R.drawable.msg_replace, getString(R.string.ReplaceAttachedPollMedia)), replaceParams);
        addView(editButton = createButton(R.drawable.media_button_restore, getString(R.string.Edit)),
                LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.MATCH_PARENT));
    }

    public void setColors(int fill, int ink) {
        if (fillColor == fill && textColor == ink) return;
        fillColor = fill;
        textColor = ink;
        updateBackgrounds();
    }

    @Override
    public void onRtlPropertiesChanged(int direction) {
        super.onRtlPropertiesChanged(direction);
        if (replaceButton != null && editButton != null) updateBackgrounds();
    }

    private void updateBackgrounds() {
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        styleButton((LinearLayout) replaceButton, !rtl);
        styleButton((LinearLayout) editButton, rtl);
    }

    private void styleButton(LinearLayout button, boolean left) {
        float outer = dp(25), inner = dp(5);
        float start = left ? outer : inner;
        float end = left ? inner : outer;
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fillColor);
        shape.setCornerRadii(new float[]{start, start, end, end, end, end, start, start});
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(Theme.multAlpha(textColor, .18f)), shape, null));
        ((ImageView) button.getChildAt(0)).setColorFilter(textColor);
        ((TextView) button.getChildAt(1)).setTextColor(textColor);
    }

    private View createButton(int iconRes, String text) {
        Context context = getContext();
        LinearLayout button = new LinearLayout(context);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(12), dp(7), dp(12), dp(7));

        ImageView icon = new ImageView(context);
        icon.setImageResource(iconRes);
        LayoutParams iconParams = LayoutHelper.createLinear(22, 22);
        iconParams.setMarginEnd(dp(6));
        button.addView(icon, iconParams);

        TextView title = new TextView(context);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setText(text);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        button.addView(title, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
        return button;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int availableWidth = Math.max(0, MeasureSpec.getSize(widthMeasureSpec) - getPaddingLeft()
                - getPaddingRight() - dp(GAP_DP));
        int availableHeight = Math.max(0, MeasureSpec.getSize(heightMeasureSpec) - getPaddingTop() - getPaddingBottom());
        int childWidth = MeasureSpec.makeMeasureSpec(availableWidth, MeasureSpec.AT_MOST);
        int childHeight = MeasureSpec.makeMeasureSpec(availableHeight, MeasureSpec.EXACTLY);
        editButton.measure(childWidth, childHeight);
        replaceButton.measure(childWidth, childHeight);
        int width = Math.min(availableWidth / 2, Math.max(editButton.getMeasuredWidth(), replaceButton.getMeasuredWidth()));
        editButton.getLayoutParams().width = width;
        replaceButton.getLayoutParams().width = width;
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }
}
