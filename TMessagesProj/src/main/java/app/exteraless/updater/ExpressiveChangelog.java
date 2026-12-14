package app.exteraless.updater;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
import static org.telegram.messenger.AndroidUtilities.dp;
import static app.exteraless.appearance.FloatingDockConfig.tr;
import static app.exteraless.settingslist.ExpressiveStyle.label;
import static app.exteraless.settingslist.ExpressiveStyle.row;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Build;
import android.text.method.LinkMovementMethod;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.Emoji;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.CubicBezierInterpolator;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import app.exteraless.settingslist.ExpressiveSettings;
import app.exteraless.settingslist.ExpressiveStyle;

/** A single scrolling document with a persistent acknowledgement button. */
final class ExpressiveChangelog extends LinearLayout {
    private final ExpressiveStyle colors;
    private final List<String> versions, bodies;
    private final int[] offsets;
    private final Set<String> expanded = new HashSet<>();
    private final LinearLayout content, sections, tabs;
    private final ScrollView scroll;
    private final HorizontalScrollView strip;
    private final TextView subtitle, number;
    private final Stamp stamp;
    private int page;
    private boolean restorePage, animateTab;

    ExpressiveChangelog(Context context, Theme.ResourcesProvider provider, List<String> versions,
                        List<String> bodies, int start, Runnable close) {
        super(context);
        this.versions = versions;
        this.bodies = bodies;
        colors = new ExpressiveStyle(provider);
        offsets = new int[versions.size()];
        page = start;
        setOrientation(VERTICAL);
        setClickable(true);
        setPadding(dp(16), dp(10), dp(16), dp(16));
        setBackground(ExpressiveStyle.shape(colors.canvas, 32, 32));
        View handle = new View(context);
        handle.setBackground(ExpressiveStyle.shape(colors.outline, 4, 4));
        LayoutParams grip = row(dp(36), dp(4), 0, 0);
        grip.gravity = Gravity.CENTER_HORIZONTAL;
        addView(handle, grip);

        scroll = new ScrollView(context) {
            float downX, downY;
            @Override public boolean dispatchTouchEvent(MotionEvent event) {
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    downX = event.getX(); downY = event.getY();
                } else if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                    float dx = event.getX() - downX, dy = event.getY() - downY;
                    if (downY + getScrollY() >= sections.getTop() && Math.abs(dx) > dp(64) && Math.abs(dx) > 2 * Math.abs(dy)) {
                        MotionEvent cancel = MotionEvent.obtain(event);
                        cancel.setAction(MotionEvent.ACTION_CANCEL);
                        super.dispatchTouchEvent(cancel);
                        cancel.recycle();
                        select(page + ((dx < 0) != (getLayoutDirection() == LAYOUT_DIRECTION_RTL) ? 1 : -1));
                        return true;
                    }
                }
                return super.dispatchTouchEvent(event);
            }
        };
        scroll.setVerticalScrollBarEnabled(false);
        content = column(context);
        scroll.addView(content, new FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        addView(scroll, row(MATCH_PARENT, WRAP_CONTENT, 1, 6));

        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, dp(6), 0, dp(8));
        stamp = new Stamp(context);
        number = label(context, "", 17, colors.text, true);
        number.setGravity(Gravity.CENTER);
        number.setMaxLines(1);
        number.setTextDirection(TEXT_DIRECTION_LTR);
        number.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        if (Build.VERSION.SDK_INT >= 26) number.setAutoSizeTextTypeUniformWithConfiguration(9, 17, 1, TypedValue.COMPLEX_UNIT_DIP);
        stamp.addView(number, new FrameLayout.LayoutParams(dp(56), dp(35), Gravity.CENTER));
        header.addView(stamp, row(dp(76), dp(76), 0, 0));
        LinearLayout titles = column(context);
        titles.setPaddingRelative(dp(14), 0, 0, 0);
        TextView title = label(context, tr("Что нового", "What’s new"), 24, colors.text, true);
        if (Build.VERSION.SDK_INT >= 28) title.setAccessibilityHeading(true);
        titles.addView(title);
        subtitle = label(context, "", 13, colors.secondary, false);
        subtitle.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        titles.addView(subtitle, row(MATCH_PARENT, WRAP_CONTENT, 0, 5));
        header.addView(titles, row(0, WRAP_CONTENT, 1, 0));
        content.addView(header);

        tabs = new LinearLayout(context);
        strip = new HorizontalScrollView(context);
        strip.setHorizontalScrollBarEnabled(false);
        strip.addView(tabs);
        if (versions.size() > 1) {
            content.addView(strip, row(MATCH_PARENT, WRAP_CONTENT, 0, 5));
            for (int i = 0; i < versions.size(); i++) {
                int index = i;
                TextView chip = label(context, versions.get(i), 14, colors.text, true);
                chip.setGravity(Gravity.CENTER);
                chip.setMinHeight(dp(48));
                chip.setMinWidth(dp(68));
                chip.setPadding(dp(12), dp(8), dp(12), dp(8));
                chip.setOnClickListener(v -> select(index));
                chip.setContentDescription(tr("Версия ", "Version ") + versions.get(i));
                LayoutParams lp = row(WRAP_CONTENT, WRAP_CONTENT, 0, 0);
                lp.setMarginEnd(dp(7));
                tabs.addView(chip, lp);
            }
        }
        sections = column(context);
        content.addView(sections);
        TextView done = label(context, tr("Понятно", "Got it"), 16, colors.text, true);
        done.setGravity(Gravity.CENTER);
        done.setMinHeight(dp(52));
        done.setPadding(dp(10), dp(10), dp(10), dp(10));
        done.setBackground(ExpressiveStyle.button(colors.canvas, 18, colors.outline));
        done.setOnClickListener(v -> {
            done.setEnabled(false);
            done.setText(tr("✓  Готово", "✓  Done"));
            done.setBackground(ExpressiveStyle.shape(colors.primary, 18, 18));
            done.setTextColor(ExpressiveStyle.ink(colors.primary));
            if (motion()) done.postDelayed(close, 160); else close.run();
        });
        addView(done, row(MATCH_PARENT, WRAP_CONTENT, 0, 12));
        bind(false);
    }

    private static LinearLayout column(Context c) {
        LinearLayout group = new LinearLayout(c);
        group.setOrientation(VERTICAL);
        return group;
    }

    private static boolean motion() { return Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled(); }

    @Override protected void onMeasure(int w, int h) {
        int width = Math.min(dp(432), MeasureSpec.getSize(w));
        int height = MeasureSpec.getSize(h);
        super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(height, MeasureSpec.AT_MOST));
    }

    private void select(int target) {
        if (target < 0 || target >= versions.size()) return;
        if (page == target) { scroll.smoothScrollTo(0, 0); return; }
        offsets[page] = scroll.getScrollY();
        page = target;
        bind(motion());
    }

    private void bind(boolean animate) {
        String version = versions.get(page);
        boolean russian = tr("ru", "en").equals("ru");
        subtitle.setText(tr("Версия ", "Version ") + version + ChangelogEntries.date(version, russian));
        number.setText(version);
        stamp.change(page, animate);
        for (int i = 0; i < tabs.getChildCount(); i++) {
            TextView chip = (TextView) tabs.getChildAt(i);
            boolean selected = i == page;
            chip.setSelected(selected);
            chip.setTextColor(selected ? ExpressiveStyle.ink(colors.primary) : colors.text);
            chip.setBackground(ExpressiveStyle.button(selected ? colors.primary : colors.canvas, 15, selected ? 0 : colors.outline));
        }
        sections.removeAllViews();
        List<ChangelogEntries.Section> list = ChangelogEntries.parse(bodies.get(page));
        for (int i = 0; i < list.size(); i++) {
            ChangelogEntries.Section section = list.get(i);
            int kind = section.kind();
            int accent = colors.accent(kind == 0 ? 0 : kind == 1 ? -52 : 66);
            if (!section.title.isEmpty()) {
                LinearLayout heading = new LinearLayout(getContext());
                heading.setGravity(Gravity.CENTER_VERTICAL);
                ImageView icon = new ImageView(getContext());
                icon.setImageResource(kind == 0 ? R.drawable.msg_premium_liststar : kind == 1 ? R.drawable.msg_customize : R.drawable.msg_check);
                icon.setColorFilter(accent);
                icon.setPadding(dp(5), dp(5), dp(5), dp(5));
                icon.setBackground(ExpressiveStyle.shape(ExpressiveStyle.mix(colors.canvas, accent, .14f), 10, 10));
                icon.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
                heading.addView(icon, row(dp(28), dp(28), 0, 0));
                TextView caption = label(getContext(), section.title, 15, accent, true);
                if (Build.VERSION.SDK_INT >= 28) caption.setAccessibilityHeading(true);
                caption.setPaddingRelative(dp(9), 0, 0, 0);
                heading.addView(caption);
                sections.addView(heading, row(MATCH_PARENT, WRAP_CONTENT, 0, 14));
            }
            LinearLayout rows = column(getContext());
            sections.addView(rows, row(MATCH_PARENT, WRAP_CONTENT, 0, 7));
            bindGroup(rows, section, page + "/" + i, accent, russian);
            if (animate && i < 5) {
                rows.setAlpha(0f);
                rows.setTranslationY(dp(10));
                rows.animate().translationY(0).alpha(1).setStartDelay(i * 36L).setDuration(230)
                        .setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT).start();
            }
        }
        if (list.isEmpty()) sections.addView(label(getContext(), tr("Список изменений пуст.", "The changelog is empty."), 15, colors.secondary, false));
        restorePage = true;
        animateTab = animate;
        requestLayout();
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (!restorePage) return;
        restorePage = false;
        scroll.scrollTo(0, offsets[page]);
        View chip = tabs.getChildAt(page);
        if (chip == null) return;
        int x = chip.getLeft() - (strip.getWidth() - chip.getWidth()) / 2;
        if (animateTab) strip.smoothScrollTo(x, 0); else strip.scrollTo(x, 0);
    }

    private void bindGroup(LinearLayout rows, ChangelogEntries.Section group, String key, int accent, boolean ru) {
        rows.removeAllViews();
        boolean open = expanded.contains(key);
        int count = group.entries.size();
        for (int i = 0; i < (open ? count : Math.min(count, 2)); i++) {
            ChangelogEntries.Entry item = group.entries.get(i);
            LinearLayout card = column(getContext());
            card.setPadding(dp(15), dp(13), dp(15), dp(13));
            card.setBackground(ExpressiveStyle.shape(colors.surface, i == 0 ? 22 : 5, i == count - 1 && count <= 2 ? 22 : 5));
            if (!item.title.isEmpty()) card.addView(note(item.title, true));
            if (!item.body.isEmpty()) card.addView(note(item.body, false), row(MATCH_PARENT, WRAP_CONTENT, 0, item.title.isEmpty() ? 0 : 4));
            rows.addView(card, row(MATCH_PARENT, WRAP_CONTENT, 0, i == 0 ? 0 : 3));
        }
        if (count <= 2) return;
        LinearLayout more = new LinearLayout(getContext());
        more.setGravity(Gravity.CENTER_VERTICAL);
        more.setMinimumHeight(dp(48));
        more.setPadding(dp(15), dp(8), dp(14), dp(8));
        more.setBackground(ExpressiveStyle.ripple(ExpressiveStyle.shape(colors.surface, 5, 22), accent));
        String action = open ? tr("Свернуть", "Collapse") : ChangelogEntries.more(count - 2, ru);
        TextView toggle = label(getContext(), action, 14, colors.secondary, false);
        toggle.setTextAlignment(TEXT_ALIGNMENT_VIEW_START);
        toggle.setPaddingRelative(0, 0, dp(8), 0);
        more.addView(toggle, row(0, WRAP_CONTENT, 1, 0));
        ImageView arrow = new ImageView(getContext());
        arrow.setImageResource(R.drawable.msg_arrowright);
        arrow.setRotation(open ? -90 : 90);
        arrow.setColorFilter(accent);
        more.addView(arrow, row(dp(20), dp(20), 0, 0));
        more.setContentDescription(group.title + ", " + action);
        more.setOnClickListener(v -> {
            int top = sections.getTop() + rows.getTop();
            if (open) expanded.remove(key); else expanded.add(key);
            bindGroup(rows, group, key, accent, ru);
            if (open && scroll.getScrollY() > top) scroll.scrollTo(0, Math.max(0, top - dp(44)));
            if (!open && motion()) {
                View first = rows.getChildAt(2);
                first.setAlpha(0f);
                first.animate().alpha(1f).setDuration(180).start();
            }
        });
        rows.addView(more, row(MATCH_PARENT, WRAP_CONTENT, 0, 3));
    }

    private TextView note(String source, boolean title) {
        TextView text = label(getContext(), "", title ? 16 : 14, title ? colors.text : colors.secondary, title);
        text.setLineSpacing(dp(2), 1f);
        text.setLinkTextColor(colors.accent(0));
        text.setText(Emoji.replaceEmoji(UpdateSheet.format(source), text.getPaint().getFontMetricsInt(), false));
        if (source.contains("](")) text.setMovementMethod(LinkMovementMethod.getInstance());
        return text;
    }

    private final class Stamp extends FrameLayout {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private int petals;
        private float angle;
        private ValueAnimator turn;

        Stamp(Context context) { super(context); setWillNotDraw(false); }

        void change(int index, boolean animate) {
            if (turn != null) turn.cancel();
            petals = new int[]{8, 12, 5, 10, 6}[index % 5];
            int color = colors.pastel(new int[]{-22, 18, -42, 62, 185}[index % 5]);
            paint.setColor(color);
            number.setTextColor(ExpressiveStyle.ink(color));
            angle = 0;
            rebuild();
            if (animate) {
                turn = ValueAnimator.ofFloat(-38f, 0f);
                turn.setDuration(460);
                turn.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
                turn.addUpdateListener(a -> { angle = (float) a.getAnimatedValue(); invalidate(); });
                turn.start();
            }
        }
        @Override protected void onDetachedFromWindow() {
            if (turn != null) turn.cancel();
            super.onDetachedFromWindow();
        }
        @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) { rebuild(); }
        private void rebuild() {
            ExpressiveSettings.cookie(path, getWidth() / 2f, getHeight() / 2f, getWidth() / 2f, petals, petals <= 6 ? .12f : .079f);
            invalidate();
        }
        @Override protected void onDraw(Canvas canvas) {
            canvas.save();
            canvas.rotate(angle, getWidth() / 2f, getHeight() / 2f);
            canvas.drawPath(path, paint);
            canvas.restore();
        }
    }
}
