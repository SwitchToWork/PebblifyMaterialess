package app.exteraless.settings;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import app.exteraless.appearance.FloatingDockConfig;
import app.exteraless.appearance.FloatingDockEditor;
import app.exteraless.appearance.FloatingDockIcons;

/**
 * Настройки Floating Dock — экран-порт create_settings() плагина с подразделами:
 * «Размеры и форма», «Вид и поведение поиска», «Цвета и прозрачность», «Нажатия и анимация»,
 * «Свои названия кнопок». Изменения применяются сразу: док слушает FloatingDockConfig.
 */
public class FloatingDockSettingsActivity extends BaseFragment {

    public static final int PAGE_MAIN = 0;
    public static final int PAGE_SIZE = 1;
    public static final int PAGE_SEARCH = 2;
    public static final int PAGE_COLORS = 3;
    public static final int PAGE_BEHAVIOR = 4;
    public static final int PAGE_LABELS = 5;

    private static final int T_HEADER = 0, T_SWITCH = 1, T_VALUE = 2, T_INFO = 3;

    private static final class Row {
        int type;
        String key;
        String title;
        String sub;
        String[] items;
        Runnable action;
        boolean red;
        boolean divider = true;
    }

    private final int page;
    private final ArrayList<Row> rows = new ArrayList<>();
    private RecyclerListView listView;
    private Adapter adapter;

    public FloatingDockSettingsActivity() {
        this(PAGE_MAIN);
    }

    public FloatingDockSettingsActivity(int page) {
        this.page = page;
    }

    private static String tr(String ru, String en) {
        return FloatingDockConfig.tr(ru, en);
    }

    // ---------------------------------------------------------------- описание строк
    private Row header(String t) {
        Row r = new Row();
        r.type = T_HEADER;
        r.title = t;
        rows.add(r);
        return r;
    }

    private Row info(String t) {
        Row r = new Row();
        r.type = T_INFO;
        r.title = t;
        rows.add(r);
        return r;
    }

    private Row toggle(String key, String title, String sub) {
        Row r = new Row();
        r.type = T_SWITCH;
        r.key = key;
        r.title = title;
        r.sub = sub;
        rows.add(r);
        return r;
    }

    private Row input(String key, String title, String sub) {
        Row r = new Row();
        r.type = T_VALUE;
        r.key = key;
        r.title = title;
        r.sub = sub;
        rows.add(r);
        return r;
    }

    private Row select(String key, String title, String... items) {
        Row r = new Row();
        r.type = T_VALUE;
        r.key = key;
        r.title = title;
        r.items = items;
        rows.add(r);
        return r;
    }

    private Row action(String title, String value, Runnable run, boolean red) {
        Row r = new Row();
        r.type = T_VALUE;
        r.title = title;
        r.sub = value;
        r.action = run;
        r.red = red;
        rows.add(r);
        return r;
    }

    private void buildRows() {
        rows.clear();
        switch (page) {
            case PAGE_SIZE:
                buildSize();
                break;
            case PAGE_SEARCH:
                buildSearch();
                break;
            case PAGE_COLORS:
                buildColors();
                break;
            case PAGE_BEHAVIOR:
                buildBehavior();
                break;
            case PAGE_LABELS:
                buildLabels();
                break;
            default:
                buildMain();
                break;
        }
    }

    public void addSearchResults(ArrayList<tw.nekomimi.nekogram.helpers.SettingsSearchResult> results,
                                 tw.nekomimi.nekogram.helpers.SettingsHelper.Callback callback) {
        buildRows();
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            if (row.type != T_SWITCH && row.type != T_VALUE) continue;
            final int position = i;
            results.add(new tw.nekomimi.nekogram.helpers.SettingsSearchResult(30000 + page * 100 + i,
                    row.title, "materialless", "Floating Dock", R.drawable.msg_home, () -> {
                resetFragment();
                callback.presentFragment(this);
                AndroidUtilities.runOnUIThread(() -> {
                    if (listView == null) return;
                    listView.highlightRow(() -> {
                        ((LinearLayoutManager) listView.getLayoutManager()).scrollToPositionWithOffset(position, AndroidUtilities.dp(60));
                        return position;
                    });
                });
            }));
        }
    }

    private void buildMain() {
        header("Floating Dock");
        action(tr("Кнопки и порядок", "Buttons and order"), null,
                () -> FloatingDockEditor.show(getParentActivity(), getResourceProvider()), false);
        select("search_placement", tr("Кнопка поиска", "Search button"),
                tr("Внутри капсулы", "Inside the dock"), tr("Отдельно справа", "Separate on the right"), tr("Скрыть", "Hide"));
        toggle("show_labels", tr("Подпись у выбранной вкладки", "Selected tab label"), null);
        toggle("show_badges", tr("Счётчики на вкладках", "Tab counters"),
                tr("Повторять счётчики штатного бара", "Mirror the original tab counters"));
        String[] presets = new String[FloatingDockConfig.APPEARANCE_PRESETS.length + 1];
        presets[0] = tr("Свой стиль", "Custom");
        for (int i = 0; i < FloatingDockConfig.APPEARANCE_PRESETS.length; i++) {
            FloatingDockConfig.AppearancePreset p = FloatingDockConfig.APPEARANCE_PRESETS[i];
            presets[i + 1] = tr(p.ru, p.en);
        }
        select("style_preset", tr("Готовый стиль", "Appearance preset"), presets);
        action(tr("Размеры и форма", "Size and shape"), null, () -> presentFragment(new FloatingDockSettingsActivity(PAGE_SIZE)), false);
        action(tr("Вид и поведение поиска", "Search appearance and behavior"), null,
                () -> presentFragment(new FloatingDockSettingsActivity(PAGE_SEARCH)), false);
        action(tr("Цвета и прозрачность", "Colors and opacity"), null,
                () -> presentFragment(new FloatingDockSettingsActivity(PAGE_COLORS)), false);
        action(tr("Нажатия и анимация", "Taps and animation"), null,
                () -> presentFragment(new FloatingDockSettingsActivity(PAGE_BEHAVIOR)), false);
        action(tr("Свои названия кнопок", "Custom button labels"), null,
                () -> presentFragment(new FloatingDockSettingsActivity(PAGE_LABELS)), false);
        header(tr("Настройки и восстановление", "Backup and recovery"));
        action(tr("Скопировать настройки", "Copy settings"), null, this::exportConfig, false);
        action(tr("Импорт из буфера обмена", "Import from clipboard"), null, this::importConfig, false);
        action(tr("Проверить панель", "Check the dock"), null, this::showDiagnostics, false);
        action(tr("Пересоздать панель", "Recreate the dock"), null, FloatingDockConfig::requestRebuild, false);
        action(tr("Сбросить настройки", "Reset settings"), null, this::confirmReset, true);
        info(tr("Изменения применяются автоматически", "Changes apply automatically"));
    }

    private void buildSize() {
        header(tr("Размеры и форма", "Size and shape"));
        input("width_dp", tr("Ширина, dp", "Width, dp"), tr("0 — как штатный бар; 120–2000", "0 follows the stock bar; 120–2000"));
        input("height_dp", tr("Высота, dp", "Height, dp"), tr("0 — как штатный бар; 40–160", "0 follows the stock bar; 40–160"));
        input("bottom_offset", tr("Поднять над низом, dp", "Lift above the bottom, dp"), "0–120");
        input("elevation", tr("Тень, dp", "Shadow, dp"), "0–32");
        input("icon_size", tr("Размер иконок, dp", "Icon size, dp"), "18–32");
        input("label_size", tr("Размер подписей, sp", "Label size, sp"), "10–16");
        input("bar_radius", tr("Скругление панели, dp", "Dock corners, dp"), tr("0 — капсула; 1–48", "0 for a pill; 1–48"));
        input("indicator_radius", tr("Скругление выделения, dp", "Selection corners, dp"), tr("0 — капсула; 1–40", "0 for a pill; 1–40"));
        select("icon_source", tr("Иконки", "Icons"), tr("Пак приложения / штатные", "App icon pack / stock"),
                tr("Встроенные Material", "Built-in Material"));
        info(tr("Размер ограничивается доступным местом. Если кнопок много, подпись сокращается. "
                        + "При большом числе кнопок капсула прокручивается по горизонтали. Размеры задают всю строку, включая поиск.",
                "The available space limits the dock size. Labels shrink when many buttons are enabled. "
                        + "The dock scrolls horizontally when buttons need more room. Dimensions include the separate search button."));
    }

    private void buildSearch() {
        header(tr("Отдельная кнопка поиска", "Separate search button"));
        action(tr("Формы и предпросмотр", "Shape gallery and preview"), FloatingDockIcons.shapeLabel(FloatingDockConfig.num("search_shape")),
                () -> FloatingDockEditor.showShapePicker(getParentActivity(), getResourceProvider(), this::refresh), false);
        String[] shapes = new String[FloatingDockIcons.SEARCH_SHAPES.length];
        for (int i = 0; i < shapes.length; i++) {
            shapes[i] = FloatingDockIcons.shapeLabel(i);
        }
        select("search_shape", tr("Форма", "Shape"), shapes);
        input("search_radius", tr("Свой радиус, dp", "Custom corner radius, dp"),
                tr("0–40; для формы «Свой радиус»", "0–40; for the Custom corners shape"));
        input("search_size", tr("Размер, dp", "Size, dp"), "44–64");
        input("search_gap", tr("Расстояние до панели, dp", "Gap before search, dp"), "4–24");
        select("search_color_mode", tr("Цвет кнопки", "Button color"), tr("Как панель", "Match the dock"),
                tr("Акцентная", "Accent"), tr("Свои цвета", "Custom colors"));
        input("search_background", tr("Свой цвет фона", "Custom background color"),
                tr("HEX; для режима «Свои цвета». Пусто — автоматически.", "HEX; for Custom colors mode. Empty is automatic."));
        input("search_icon_color", tr("Свой цвет иконки", "Custom icon color"),
                tr("HEX; автоматическая читаемость учитывается", "HEX; automatic contrast applies"));
        toggle("search_chats_only", tr("Показывать только в «Чатах»", "Show only in Chats"),
                tr("В других разделах отдельный поиск плавно уходит в капсулу, освобождая место.",
                        "In other sections, separate search slides into the dock and gives it more room."));
        info(tr("Эти настройки относятся к отдельной кнопке справа. Внутри капсулы поиск выглядит как остальные действия.",
                "These options affect the separate button on the right. Inside the dock, search follows the other actions."));
    }

    private void buildColors() {
        header(tr("Цвета", "Colors"));
        String hint = tr("HEX: #RGB / #RRGGBB / #AARRGGBB. Пусто — автоматически; альфа задаётся отдельно.",
                "HEX: #RGB / #RRGGBB / #AARRGGBB. Empty is automatic; set opacity separately.");
        input("bar_color", tr("Фон панели", "Dock background"), hint);
        input("accent_color", tr("Выбранная иконка и текст", "Selected icon and text"), hint);
        input("indicator_color", tr("Фон выбранной вкладки", "Selection background"), hint);
        input("inactive_color", tr("Невыбранные иконки", "Unselected icons"), hint);
        input("border_color", tr("Цвет обводки", "Border color"), hint);
        input("tint", tr("Примесь акцента к фону, %", "Accent tint in the background, %"), "0–60");
        input("bar_opacity", tr("Непрозрачность фона, %", "Background opacity, %"), "50–100");
        input("border_width", tr("Толщина обводки, dp", "Border width, dp"), "0–3");
        toggle("auto_contrast", tr("Автоматическая читаемость", "Automatic contrast"),
                tr("Затемнять или осветлять иконки и текст для контраста с фоном",
                        "Adjust icons and text to contrast with their background"));
    }

    private void buildBehavior() {
        header(tr("Нажатия и анимация", "Taps and animation"));
        toggle("animations", tr("Анимация выделения", "Animate selection"), null);
        input("animation_ms", tr("Длительность, мс", "Duration, ms"), "0–800");
        select("animation_curve", tr("Характер анимации", "Animation curve"), "Material",
                tr("Плавное замедление", "Ease out"), tr("Линейная", "Linear"));
        toggle("haptic", tr("Виброотклик при нажатии", "Haptic feedback on tap"),
                tr("Учитывает системные настройки вибрации", "Respects the system haptic setting"));
        select("long_press", tr("Долгое нажатие", "Long press"), tr("Меню в стиле панели", "Dock-style menu"),
                tr("Редактор кнопок", "Button editor"), tr("Выключено", "Off"), tr("Штатное меню Telegram", "Native Telegram menu"));
    }

    private void buildLabels() {
        header(tr("Свои названия кнопок", "Custom button labels"));
        for (String key : FloatingDockConfig.DEFAULT_ORDER) {
            FloatingDockConfig.Button b = FloatingDockConfig.BUTTONS.get(key);
            input("label_" + key, FloatingDockConfig.isRu() ? b.ru : b.en,
                    tr("Пусто — стандартное название; до 32 символов", "Empty uses the default; up to 32 characters"));
        }
    }

    // ---------------------------------------------------------------- действия
    private void exportConfig() {
        try {
            ClipboardManager cm = (ClipboardManager) ApplicationLoader.applicationContext.getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("Floating Dock", FloatingDockConfig.exportJson()));
            toast(tr("Настройки скопированы", "Settings copied"));
        } catch (Throwable e) {
            message(tr("Не удалось скопировать", "Could not copy"), String.valueOf(e.getMessage()), null, null);
        }
    }

    private void importConfig() {
        try {
            Context ctx = ApplicationLoader.applicationContext;
            ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = cm.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) {
                throw new IllegalArgumentException(tr("Буфер обмена пуст", "The clipboard is empty"));
            }
            final Map<String, Object> values = FloatingDockConfig.parseJson(String.valueOf(clip.getItemAt(0).coerceToText(ctx)));
            message(tr("Импортировать настройки?", "Import settings?"),
                    tr("Будет применено параметров: ", "Settings to apply: ") + values.size(),
                    tr("Применить", "Apply"), () -> {
                        FloatingDockConfig.apply(values);
                        refresh();
                    });
        } catch (Throwable e) {
            message(tr("Не удалось импортировать", "Could not import"), String.valueOf(e.getMessage()), null, null);
        }
    }

    private void confirmReset() {
        message(tr("Сбросить настройки?", "Reset settings?"),
                tr("Вернутся стандартные кнопки, размеры, цвета и поведение панели.",
                        "Restore the default buttons, dimensions, colors and behavior."),
                tr("Сбросить", "Reset"), () -> {
                    FloatingDockConfig.resetAll();
                    FloatingDockConfig.requestRebuild();
                    refresh();
                });
    }

    private void showDiagnostics() {
        final String report = "Floating Dock (native)\nbuttons=" + FloatingDockConfig.join(FloatingDockConfig.enabledKeys())
                + "\nsearch_placement=" + FloatingDockConfig.num("search_placement")
                + "\nsearch_chats_only=" + FloatingDockConfig.bool("search_chats_only")
                + "\nsize=" + FloatingDockConfig.num("width_dp") + "x" + FloatingDockConfig.num("height_dp") + " dp"
                + "\nicons=" + (FloatingDockConfig.num("icon_source") == 1 ? "material" : "pack/stock");
        message(tr("Состояние панели", "Dock status"), report, tr("Скопировать", "Copy"), () -> {
            try {
                ClipboardManager cm = (ClipboardManager) ApplicationLoader.applicationContext.getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("Floating Dock", report));
            } catch (Throwable ignore) {
            }
        });
    }

    private void toast(String s) {
        try {
            Toast.makeText(getParentActivity(), s, Toast.LENGTH_SHORT).show();
        } catch (Throwable ignore) {
        }
    }

    private void message(String title, String text, String positive, final Runnable onPositive) {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
        b.setTitle(title);
        b.setMessage(text);
        if (positive != null) {
            b.setPositiveButton(positive, (d, w) -> {
                if (onPositive != null) {
                    onPositive.run();
                }
            });
            b.setNegativeButton(tr("Отмена", "Cancel"), null);
        } else {
            b.setPositiveButton("OK", null);
        }
        showDialog(b.create());
    }

    private void refresh() {
        buildRows();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    // ---------------------------------------------------------------- значения строк
    private String valueOf(Row r) {
        if (r.key == null) {
            return r.sub;
        }
        if (r.items != null) {
            int v = FloatingDockConfig.num(r.key);
            return v >= 0 && v < r.items.length ? r.items[v] : String.valueOf(v);
        }
        Object def = FloatingDockConfig.defaultValue(r.key);
        if (def instanceof Integer) {
            return String.valueOf(FloatingDockConfig.num(r.key));
        }
        String s = FloatingDockConfig.str(r.key);
        return s.isEmpty() ? tr("авто", "auto") : s;
    }

    private void onRowClick(Row r, int position) {
        if (r.type == T_SWITCH) {
            FloatingDockConfig.set(r.key, !FloatingDockConfig.bool(r.key));
            adapter.notifyItemChanged(position);
            return;
        }
        if (r.type != T_VALUE) {
            return;
        }
        if (r.action != null) {
            r.action.run();
            return;
        }
        if (r.items != null) {
            showSelector(r);
        } else {
            showInput(r);
        }
    }

    private void showSelector(final Row r) {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
        b.setTitle(r.title);
        b.setItems(r.items, (DialogInterface d, int which) -> {
            if (r.key.equals("style_preset")) {
                if (which >= 1) {
                    FloatingDockConfig.applyAppearancePreset(which);
                } else {
                    FloatingDockConfig.set("style_preset", 0);
                }
            } else {
                FloatingDockConfig.set(r.key, which);
            }
            refresh();
        });
        showDialog(b.create());
    }

    private void showInput(final Row r) {
        if (getParentActivity() == null) {
            return;
        }
        final Context ctx = getParentActivity();
        final EditText edit = new EditText(ctx);
        boolean number = FloatingDockConfig.defaultValue(r.key) instanceof Integer;
        edit.setInputType(number ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT);
        edit.setSingleLine(true);
        edit.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        edit.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        String current = number ? String.valueOf(FloatingDockConfig.num(r.key)) : FloatingDockConfig.str(r.key);
        edit.setText(current);
        edit.setSelection(edit.getText().length());
        FrameLayout box = new FrameLayout(ctx);
        box.setPadding(AndroidUtilities.dp(22), AndroidUtilities.dp(8), AndroidUtilities.dp(22), 0);
        box.addView(edit, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle(r.title);
        if (r.sub != null) {
            b.setMessage(r.sub);
        }
        b.setView(box);
        b.setPositiveButton(tr("Сохранить", "Save"), (d, w) -> {
            String value = edit.getText().toString().trim();
            if (FloatingDockConfig.COLOR_KEYS.contains(r.key) && !value.isEmpty() && FloatingDockConfig.parseHex(value) == null) {
                toast(tr("Некорректный HEX-цвет", "Invalid HEX color"));
                return;
            }
            FloatingDockConfig.set(r.key, value);
            refresh();
        });
        b.setNegativeButton(tr("Отмена", "Cancel"), null);
        showDialog(b.create());
    }

    // ---------------------------------------------------------------- BaseFragment
    @Override
    public View createView(Context context) {
        String[] titles = {"Floating Dock", tr("Размеры и форма", "Size and shape"),
                tr("Поиск", "Search"), tr("Цвета", "Colors"), tr("Нажатия и анимация", "Taps and animation"),
                tr("Названия кнопок", "Button labels")};
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(titles[Math.max(0, Math.min(titles.length - 1, page))]);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });
        FrameLayout frame = new FrameLayout(context);
        fragmentView = frame;
        frame.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        buildRows();
        listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        listView.setVerticalScrollBarEnabled(false);
        adapter = new Adapter(context);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((view, position) -> {
            if (position >= 0 && position < rows.size()) {
                onRowClick(rows.get(position), position);
            }
        });
        frame.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (adapter != null) {
            refresh();
        }
    }

    private class Adapter extends RecyclerListView.SelectionAdapter {
        private final Context context;

        Adapter(Context context) {
            this.context = context;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int type = holder.getItemViewType();
            return type == T_SWITCH || type == T_VALUE;
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }

        @Override
        public int getItemViewType(int position) {
            return rows.get(position).type;
        }

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view;
            switch (viewType) {
                case T_HEADER:
                    view = new HeaderCell(context);
                    view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                    break;
                case T_SWITCH:
                    view = new TextCheckCell(context);
                    view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                    break;
                case T_VALUE:
                    view = new TextSettingsCell(context);
                    view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                    break;
                default:
                    view = new TextInfoPrivacyCell(context);
                    break;
            }
            view.setLayoutParams(new RecyclerView.LayoutParams(RecyclerView.LayoutParams.MATCH_PARENT, RecyclerView.LayoutParams.WRAP_CONTENT));
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            Row r = rows.get(position);
            boolean divider = position + 1 < rows.size() && rows.get(position + 1).type != T_INFO
                    && rows.get(position + 1).type != T_HEADER;
            switch (holder.getItemViewType()) {
                case T_HEADER:
                    ((HeaderCell) holder.itemView).setText(r.title);
                    break;
                case T_SWITCH: {
                    TextCheckCell cell = (TextCheckCell) holder.itemView;
                    if (r.sub != null) {
                        cell.setTextAndValueAndCheck(r.title, r.sub, FloatingDockConfig.bool(r.key), true, divider);
                    } else {
                        cell.setTextAndCheck(r.title, FloatingDockConfig.bool(r.key), divider);
                    }
                    break;
                }
                case T_VALUE: {
                    TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                    cell.setTextColor(Theme.getColor(r.red ? Theme.key_text_RedBold : Theme.key_windowBackgroundWhiteBlackText));
                    String value = r.action != null ? r.sub : valueOf(r);
                    if (value != null) {
                        cell.setTextAndValue(r.title, value, divider);
                    } else {
                        cell.setText(r.title, divider);
                    }
                    break;
                }
                default:
                    ((TextInfoPrivacyCell) holder.itemView).setText(r.title);
                    holder.itemView.setBackground(Theme.getThemedDrawable(context, R.drawable.greydivider_bottom,
                            Theme.key_windowBackgroundGrayShadow));
                    break;
            }
        }
    }
}
