package app.exteraless.settings;

import static app.exteraless.appearance.FloatingDockConfig.tr;
import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Color;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl;

import java.util.ArrayList;
import java.util.Locale;

import app.exteraless.features.BuiltInFeatures;
import app.exteraless.settingslist.ExpressiveStyle;
import tw.nekomimi.nekogram.helpers.MonetHelper;

final class MaterialAccentActivity extends BaseFragment {
    private final EditText[] fields = new EditText[3];
    private ExpressiveStyle colors;

    @Override public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle(tr("Акценты темы", "Theme accents"));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override public void onItemClick(int id) { if (id == -1) finishFragment(); }
        });
        if (BuiltInFeatures.expressiveSettings()) {
            actionBar.setCenterTitleAndGlass(true);
            actionBar.doNotDrawCenterGlass = true;
            actionBar.setupGlass(getBaseSimpleGlass().factoryColor, BlurredBackgroundProviderImpl.simpleActionBar(getResourceProvider()));
            getBaseSimpleGlass().applyMaterialHeader(actionBar, getResourceProvider());
        }
        colors = new ExpressiveStyle(getResourceProvider());
        ScrollView scroll = new ScrollView(context);
        scroll.setBackgroundColor(colors.canvas);
        LinearLayout form = new LinearLayout(context);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(16), dp(12), dp(16), dp(16));
        form.setFocusableInTouchMode(true);
        scroll.addView(form);
        String[] seeds = MonetHelper.getCustomAccents().split(" ");
        String[] labels = {tr("Основной", "Primary"), tr("Дополнительный", "Secondary"),
                tr("Третий (необязательно)", "Third (optional)")};
        for (int i = 0; i < fields.length; i++) {
            form.addView(ExpressiveStyle.label(context, labels[i], 14, colors.text, true),
                    ExpressiveStyle.row(-1, -2, 0, i == 0 ? 0 : 14));
            EditText field = fields[i] = new EditText(context);
            field.setSingleLine(true);
            field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            field.setFilters(new InputFilter[] { new InputFilter.LengthFilter(7) });
            field.setTextColor(colors.text);
            field.setHintTextColor(colors.text);
            field.setHint("#RRGGBB");
            field.setContentDescription(labels[i]);
            field.setPadding(dp(16), dp(8), dp(16), dp(8));
            field.setBackground(ExpressiveStyle.shape(colors.surface, 18, 18));
            if (i < seeds.length) field.setText(seeds[i]);
            form.addView(field, ExpressiveStyle.row(-1, 52, 0, 6));
        }
        addButton(form, tr("Применить", "Apply"), colors.primary, this::apply);
        addButton(form, tr("Цвета обоев", "Use wallpaper colors"), colors.surface, () -> setAccents(""));
        form.requestFocus();
        return fragmentView = scroll;
    }

    private void addButton(LinearLayout form, String text, int color, Runnable action) {
        TextView button = ExpressiveStyle.label(form.getContext(), text, 16, ExpressiveStyle.ink(color), true);
        button.setGravity(Gravity.CENTER);
        button.setBackground(ExpressiveStyle.button(color, 24, 0));
        button.setOnClickListener(v -> action.run());
        form.addView(button, ExpressiveStyle.row(-1, 48, 0, 12));
    }

    private void apply() {
        ArrayList<String> seeds = new ArrayList<>(3);
        for (int i = 0; i < fields.length; i++) {
            EditText field = fields[i];
            String text = field.getText().toString().trim();
            if (i == 2 && text.isEmpty()) continue;
            if (!text.matches("#?[0-9a-fA-F]{6}")) {
                field.setError(tr("Введите цвет в формате #RRGGBB", "Enter a color in #RRGGBB format"));
                field.requestFocus();
                return;
            }
            int color = Color.parseColor(text.startsWith("#") ? text : "#" + text);
            seeds.add(String.format(Locale.ROOT, "#%06X", color & 0xFFFFFF));
        }
        setAccents(String.join(" ", seeds));
    }

    private void setAccents(String value) {
        AndroidUtilities.hideKeyboard(fragmentView);
        finishFragment();
        MonetHelper.setCustomAccents(value);
    }
}
