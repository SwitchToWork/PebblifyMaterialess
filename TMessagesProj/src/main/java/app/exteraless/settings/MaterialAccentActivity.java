package app.exteraless.settings;

import static app.exteraless.appearance.FloatingDockConfig.tr;
import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.content.SharedPreferences;
import android.widget.HorizontalScrollView;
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
    private static final int MAX_PRESETS = 5;
    private ExpressiveStyle colors;
    private SharedPreferences presets;
    private LinearLayout presetButtons;
    private int preset, presetCount;

    @Override public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle(tr("Акценты темы", "Theme accents"));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override public void onItemClick(int id) { if (id == -1) finishFragment(); }
        });
        if (BuiltInFeatures.expressiveSettings()) {
            actionBar.setCenterTitleAndGlass(true);
            actionBar.doNotDrawCenterGlass = false;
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
        presets = context.getSharedPreferences("materialless_accent_presets", Context.MODE_PRIVATE);
        presetCount = Math.max(1, Math.min(MAX_PRESETS, presets.getInt("count", 1)));
        preset = Math.max(0, Math.min(presetCount - 1, presets.getInt("selected", 0)));
        if (!presets.contains("preset_0")) {
            presets.edit().putString("preset_0", MonetHelper.getCustomAccents()).apply();
        }
        HorizontalScrollView presetScroll = new HorizontalScrollView(context);
        presetScroll.setHorizontalScrollBarEnabled(false);
        presetButtons = new LinearLayout(context);
        presetScroll.addView(presetButtons);
        form.addView(presetScroll, ExpressiveStyle.row(-1, -2, 0, 0));
        updatePresetButtons();
        String[] labels = {tr("Основной", "Primary"), tr("Дополнительный", "Secondary"),
                tr("Третий (необязательно)", "Third (optional)")};
        for (int i = 0; i < fields.length; i++) {
            form.addView(ExpressiveStyle.label(context, labels[i], 14, colors.text, true),
                    ExpressiveStyle.row(-1, -2, 0, 14));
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
            field.setMinHeight(dp(52));
            form.addView(field, ExpressiveStyle.row(-1, -2, 0, 6));
        }
        addButton(form, tr("Применить", "Apply"), colors.primary, this::apply);
        addButton(form, tr("Цвета обоев", "Use wallpaper colors"), colors.surface, () -> setAccents(""));
        selectPreset(preset);
        form.requestFocus();
        return fragmentView = scroll;
    }

    private void addButton(LinearLayout form, String text, int color, Runnable action) {
        TextView button = ExpressiveStyle.label(form.getContext(), text, 16, ExpressiveStyle.ink(color), true);
        button.setGravity(Gravity.CENTER);
        button.setBackground(ExpressiveStyle.button(color, 24, 0));
        button.setOnClickListener(v -> action.run());
        button.setMinHeight(dp(48));
        button.setPadding(dp(12), dp(8), dp(12), dp(8));
        form.addView(button, ExpressiveStyle.row(-1, -2, 0, 12));
    }

    private void updatePresetButtons() {
        presetButtons.removeAllViews();
        for (int i = 0; i < presetCount; i++) {
            int index = i;
            addPresetButton(Integer.toString(i + 1), i == preset, () -> selectPreset(index));
        }
        if (presetCount < MAX_PRESETS) {
            addPresetButton("+", false, () -> {
                int next = presetCount++;
                presets.edit().putInt("count", presetCount).apply();
                selectPreset(next);
            });
        }
    }

    private void addPresetButton(String title, boolean selected, Runnable action) {
        int fill = selected ? colors.primary : colors.surface;
        TextView button = ExpressiveStyle.label(presetButtons.getContext(), title, 16, ExpressiveStyle.ink(fill), true);
        button.setGravity(Gravity.CENTER);
        button.setMinWidth(dp(46));
        button.setMinHeight(dp(42));
        button.setBackground(ExpressiveStyle.button(fill, 22, 0));
        button.setSelected(selected);
        button.setContentDescription(title.equals("+") ? tr("Добавить пресет", "Add preset") : tr("Пресет ", "Preset ") + title);
        button.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, -2);
        params.setMarginEnd(dp(6));
        presetButtons.addView(button, params);
    }

    private void selectPreset(int index) {
        preset = index;
        presets.edit().putInt("selected", index).apply();
        String[] seeds = presets.getString("preset_" + index, "").split(" ");
        for (int i = 0; i < fields.length; i++) {
            fields[i].setError(null);
            fields[i].setText(i < seeds.length ? seeds[i] : "");
        }
        updatePresetButtons();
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
        String value = String.join(" ", seeds);
        presets.edit().putString("preset_" + preset, value).apply();
        setAccents(value);
    }

    private void setAccents(String value) {
        AndroidUtilities.hideKeyboard(fragmentView);
        finishFragment();
        MonetHelper.setCustomAccents(value);
    }
}
