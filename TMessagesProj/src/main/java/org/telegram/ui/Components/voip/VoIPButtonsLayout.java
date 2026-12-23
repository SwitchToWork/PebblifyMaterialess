package org.telegram.ui.Components.voip;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;

import org.telegram.messenger.AndroidUtilities;

public class VoIPButtonsLayout extends FrameLayout {

    public VoIPButtonsLayout(@NonNull Context context) {
        super(context);
    }

    int visibleChildCount;
    int childWidth;
    int childPadding;

    private int childSize = 68;
    private boolean startPadding = true;
    private VoIPToggleButton materialEndCall;
    private int materialRowHeight;

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (!isEnabled()) {
            return false;
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);

        if (materialEndCall != null) {
            measureMaterialButtons(width, heightMeasureSpec);
            return;
        }

        visibleChildCount = 0;
        for (int i = 0; i < getChildCount(); i++) {
            if (getChildAt(i).getVisibility() != View.GONE) {
                visibleChildCount++;
            }
        }
        childWidth = AndroidUtilities.dp(childSize);
        int maxChildHeigth = 0;
        childPadding = (width / getChildCount() - childWidth) / 2;
        for (int i = 0; i < getChildCount(); i++) {
            if (getChildAt(i).getVisibility() != View.GONE) {
                getChildAt(i).measure(MeasureSpec.makeMeasureSpec(childWidth, MeasureSpec.EXACTLY), heightMeasureSpec);
                if (getChildAt(i).getMeasuredHeight() > maxChildHeigth) {
                    maxChildHeigth = getChildAt(i).getMeasuredHeight();
                }
            }
        }

        int h = Math.max(maxChildHeigth, AndroidUtilities.dp(80));
        setMeasuredDimension(width, h);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        if (materialEndCall != null) {
            int x = AndroidUtilities.dp(12);
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                if (child.getVisibility() == View.GONE) continue;
                if (child == materialEndCall) {
                    child.layout(AndroidUtilities.dp(12), materialRowHeight,
                            AndroidUtilities.dp(12) + child.getMeasuredWidth(), materialRowHeight + child.getMeasuredHeight());
                } else {
                    child.layout(x, 0, x + child.getMeasuredWidth(), child.getMeasuredHeight());
                    x += child.getMeasuredWidth() + AndroidUtilities.dp(4);
                }
            }
            return;
        }
        if (startPadding) {
            int startFrom = (int) ((getChildCount() - visibleChildCount) / 2f * (childWidth + childPadding * 2));
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                if (child.getVisibility() != View.GONE) {
                    child.layout(startFrom + childPadding, 0, startFrom + childPadding + child.getMeasuredWidth(), child.getMeasuredHeight());
                    startFrom += childPadding * 2 + child.getMeasuredWidth();
                }
            }
        } else  {
            int padding = visibleChildCount > 0 ? (getMeasuredWidth() - childWidth) / (visibleChildCount - 1) : 0;
            int k = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                if (child.getVisibility() != View.GONE) {
                    child.layout(k * padding, 0, k * padding + child.getMeasuredWidth(), child.getMeasuredHeight());
                    k++;
                }
            }
        }
    }

    public void setChildSize(int childSize) {
        this.childSize = childSize;
    }

    public void setUseStartPadding(boolean startPadding) {
        this.startPadding = startPadding;
    }

    public void setMaterialEndCall(VoIPToggleButton endCall) {
        materialEndCall = endCall;
        requestLayout();
    }

    private void measureMaterialButtons(int width, int heightMeasureSpec) {
        int contentWidth = Math.max(0, width - AndroidUtilities.dp(24));
        int count = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child != materialEndCall && child.getVisibility() != View.GONE) count++;
        }
        int cellWidth = count == 0 ? 0
                : Math.max(0, contentWidth - AndroidUtilities.dp(4) * (count - 1)) / count;
        materialRowHeight = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child == materialEndCall || child.getVisibility() == View.GONE) continue;
            child.measure(MeasureSpec.makeMeasureSpec(cellWidth, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(92), MeasureSpec.EXACTLY));
            materialRowHeight = Math.max(materialRowHeight, child.getMeasuredHeight());
        }
        int height = materialRowHeight;
        if (materialEndCall.getVisibility() != View.GONE) {
            materialEndCall.measure(MeasureSpec.makeMeasureSpec(contentWidth, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(MaterialCallStyle.BUTTON_HEIGHT), MeasureSpec.EXACTLY));
            materialRowHeight += AndroidUtilities.dp(10);
            height = materialRowHeight + materialEndCall.getMeasuredHeight();
        }
        setMeasuredDimension(width, Math.max(height, AndroidUtilities.dp(80)));
    }
}
