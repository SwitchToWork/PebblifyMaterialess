package app.exteraless.settings;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
import static app.exteraless.appearance.FloatingDockConfig.tr;
import static app.exteraless.settingslist.ExpressiveStyle.label;
import static app.exteraless.settingslist.ExpressiveStyle.row;
import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.SectionsScrollView;

import java.io.IOException;
import java.io.InputStream;

import app.exteraless.appearance.InterfaceFonts;
import app.exteraless.appearance.MaterialMotion;
import app.exteraless.settingslist.ExpressiveStyle;

public final class MaterialFontsActivity extends BaseFragment {
    private static final int PICK_FONT = 7931;
    private final TextView[] choices = new TextView[InterfaceFonts.CUSTOM + 1];
    private ExpressiveStyle colors;
    private SectionsScrollView scroll;
    private TextView headline, sample, apply, pick;
    private InterfaceFonts.Preview preview;
    private int selection = -1, generation;
    private boolean loading;

    @Override public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle(tr("Шрифт интерфейса", "Interface font"));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override public void onItemClick(int id) { if (id == -1) finishFragment(); }
        });
        colors = new ExpressiveStyle(getResourceProvider());
        FrameLayout frame = new FrameLayout(context);
        frame.setBackgroundColor(colors.canvas);
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        scroll = new SectionsScrollView(context, column, getResourceProvider());
        scroll.setDrawBackground(false);
        scroll.setDrawSectionCorners(false);
        scroll.addView(column, MATCH_PARENT, WRAP_CONTENT);
        frame.addView(scroll, MATCH_PARENT, MATCH_PARENT);

        LinearLayout hero = new LinearLayout(context);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(22), dp(20), dp(22), dp(22));
        hero.setBackground(ExpressiveStyle.shape(colors.hero, 32, 32));
        headline = label(context, "Аа Бб  ·  Aa Bb", 30, colors.text, true);
        sample = label(context, "Встретимся у метро в 18:30?\nSee you at the café!", 17, colors.text, false);
        hero.addView(headline, row(MATCH_PARENT, WRAP_CONTENT, 0, 0));
        hero.addView(sample, row(MATCH_PARENT, WRAP_CONTENT, 0, 10));
        column.addView(hero, row(MATCH_PARENT, WRAP_CONTENT, 0, 4));

        String[] names = {tr("По умолчанию", "Default"), "Roboto", tr("Узкий", "Condensed"),
                tr("С засечками", "Serif"), tr("Системный", "System"), tr("Мой шрифт", "My font")};
        for (int i = 0; i < names.length; i++) {
            int family = i;
            TextView choice = choices[i] = label(context, names[i], 17, colors.text, false);
            choice.setTag(names[i]);
            choice.setPaddingRelative(dp(20), dp(12), dp(20), dp(12));
            choice.setMinHeight(dp(52));
            choice.setOnClickListener(v -> select(family, true));
            column.addView(choice, row(MATCH_PARENT, WRAP_CONTENT, 0, i == 0 ? 14 : 3));
        }
        pick = button(context, tr("Открыть файл TTF или OTF", "Open TTF or OTF file"), colors.surface);
        pick.setOnClickListener(v -> openFile());
        column.addView(pick, row(MATCH_PARENT, WRAP_CONTENT, 0, 14));
        apply = button(context, tr("Применить", "Apply"), colors.primary);
        apply.setOnClickListener(v -> {
            if (loading || !InterfaceFonts.apply(selection, preview)) { error(); return; }
            if (selection == InterfaceFonts.CUSTOM) preview = null;
            if (getParentLayout() != null) getParentLayout().rebuildAllFragmentViews(false, false);
            finishFragment();
        });
        column.addView(apply, row(MATCH_PARENT, WRAP_CONTENT, 0, 8));
        boolean hasLocal = preview != null || InterfaceFonts.local() != null;
        if (selection < 0) selection = InterfaceFonts.selected();
        select(!hasLocal && selection == InterfaceFonts.CUSTOM ? InterfaceFonts.DEFAULT : selection, false);
        setLoading(loading);
        return fragmentView = frame;
    }

    private TextView button(Context context, String name, int bg) {
        TextView button = label(context, name, 16, ExpressiveStyle.ink(bg), true);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(dp(52));
        button.setPadding(dp(14), dp(12), dp(14), dp(12));
        button.setBackground(ExpressiveStyle.button(bg, 26, 0));
        return button;
    }

    private void select(int family, boolean animate) {
        selection = family;
        Typeface local = preview == null ? InterfaceFonts.local() : preview.face;
        int last = local == null ? InterfaceFonts.SYSTEM : InterfaceFonts.CUSTOM;
        choices[InterfaceFonts.CUSTOM].setVisibility(local == null ? View.GONE : View.VISIBLE);
        for (int i = 0; i <= last; i++) {
            TextView option = choices[i];
            boolean active = i == family;
            option.setSelected(active);
            option.setText((active ? "✓  " : "") + option.getTag());
            option.setTypeface(i == InterfaceFonts.CUSTOM ? local : InterfaceFonts.sample(i, false));
            option.setBackground(ExpressiveStyle.ripple(ExpressiveStyle.shape(active ? colors.hero : colors.surface,
                    i == 0 ? 24 : 6, i == last ? 24 : 6), colors.text));
        }
        boolean custom = family == InterfaceFonts.CUSTOM;
        headline.setTypeface(custom ? Typeface.create(local, Typeface.BOLD) : InterfaceFonts.sample(family, true));
        sample.setTypeface(custom ? local : InterfaceFonts.sample(family, false));
        if (animate) {
            MaterialMotion.changed(headline, 5);
            MaterialMotion.changed(sample, 3);
            if (MaterialMotion.enabled()) scroll.smoothScrollTo(0, 0); else scroll.scrollTo(0, 0);
        }
    }

    private void openFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
        try { startActivityForResult(intent, PICK_FONT); }
        catch (RuntimeException e) { error(); }
    }

    private void setLoading(boolean value) {
        loading = value;
        pick.setEnabled(!value);
        apply.setEnabled(!value);
        apply.setAlpha(value ? .5f : 1f);
        pick.setText(value ? tr("Читаем шрифт…", "Loading font…") : tr("Открыть файл TTF или OTF", "Open TTF or OTF file"));
    }

    @Override public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (requestCode != PICK_FONT) { super.onActivityResultFragment(requestCode, resultCode, data); return; }
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null || isFinished) return;
        Uri uri = data.getData();
        int request = ++generation;
        setLoading(true);
        Utilities.globalQueue.postRunnable(() -> {
            InterfaceFonts.Preview loaded = null;
            try (InputStream in = ApplicationLoader.applicationContext.getContentResolver().openInputStream(uri)) {
                loaded = InterfaceFonts.prepare(in);
            } catch (RuntimeException | IOException ignored) {
                if (loaded != null) loaded.discard();
                loaded = null;
            }
            InterfaceFonts.Preview result = loaded;
            AndroidUtilities.runOnUIThread(() -> {
                if (request != generation || isFinished || isFinishing()) {
                    if (result != null) result.discard();
                    return;
                }
                setLoading(false);
                if (result == null) { error(); return; }
                if (preview != null) preview.discard();
                preview = result;
                select(InterfaceFonts.CUSTOM, true);
            });
        });
    }

    private void error() {
        BulletinFactory.of(this).createErrorBulletin(tr("Выберите файл TTF или OTF до 16 МБ", "Choose a TTF or OTF file up to 16 MB")).show();
    }

    @Override public void onFragmentDestroy() {
        generation++;
        if (preview != null) preview.discard();
        super.onFragmentDestroy();
    }

    @Override protected SectionsScrollView getScrollViewForSimpleGlass() { return scroll; }
    @Override public boolean isSupportEdgeToEdge() { return true; }
}
