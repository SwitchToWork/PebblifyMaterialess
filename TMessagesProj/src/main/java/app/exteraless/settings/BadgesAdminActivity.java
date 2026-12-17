package app.exteraless.settings;

import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;

import java.util.ArrayList;

import app.exteraless.appearance.FloatingDockConfig;
import app.exteraless.badges.BadgesConfig;
import app.exteraless.badges.BadgesCrypto;
import app.exteraless.badges.BadgesRepository;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stars;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;
import org.telegram.ui.SelectAnimatedEmojiDialog;

/**
 * Меню владельца: ключ подписи, доступ к GitHub и выдача бейджей пользователям.
 * Всё хранится только на этом устройстве; без приватного ключа изменить список бейджей нельзя.
 */
public class BadgesAdminActivity extends BaseFragment {

    private static final int ID_GENERATE = -401;
    private static final int ID_COPY_PUBLIC = -402;
    private static final int ID_IMPORT = -403;
    private static final int ID_REPO = -404;
    private static final int ID_PATH = -405;
    private static final int ID_BRANCH = -406;
    private static final int ID_TOKEN = -407;
    private static final int ID_GIVE = -408;
    private static final int ID_REFRESH = -409;
    private static final int ID_AUTO = -410;
    private static final int ID_PUSH = -411;
    /** Варианты автообновления для всех пользователей, минуты (0 = только при запуске приложения). */
    private static final int[] AUTO_MINUTES = {1, 5, 15, 30, 60, 360, 1440, 0};
    private static final int ID_USER = 1_000_000;

    private UniversalRecyclerView listView;

    private static String tr(String ru, String en) {
        return FloatingDockConfig.tr(ru, en);
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(tr("Бейджи", "Badges"));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });
        final FrameLayout content = new FrameLayout(context);
        content.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        listView = new UniversalRecyclerView(this, this::fillItems, this::onItemClick, (item, view, position, x, y) -> false);
        listView.setSections();
        content.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        if (app.exteraless.features.BuiltInFeatures.expressiveSettings()) {
            actionBar.setCenterTitleAndGlass(true);
            actionBar.doNotDrawCenterGlass = false;
            actionBar.setupGlass(getBaseSimpleGlass().factoryColor,
                    org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl.simpleActionBar(getResourceProvider()));
            getBaseSimpleGlass().applyMaterialHeader(actionBar, getResourceProvider());
        } else {
            actionBar.setAdaptiveBackground(listView);
        }
        fragmentView = content;
        // подтянуть свежий список, чтобы не затереть чужие правки
        BadgesRepository.INSTANCE.ensureStarted();
        BadgesRepository.INSTANCE.refresh((ok, message) -> update());
        return fragmentView;
    }

    private void update() {
        if (!isFinished && !isFinishing() && listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    private static String mask(String s) {
        return s.isEmpty() ? tr("не задан", "not set") : "••••" + (s.length() > 4 ? s.substring(s.length() - 4) : "");
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        final boolean owner = BadgesConfig.isOwner();

        items.add(UItem.asHeader(tr("Ключ подписи", "Signing key")));
        items.add(UItem.asButton(ID_GENERATE, tr("Создать новую пару ключей", "Generate a new key pair"),
                owner ? tr("есть", "present") : tr("нет", "missing")));
        if (owner) {
            items.add(UItem.asButton(ID_COPY_PUBLIC, tr("Скопировать публичный ключ", "Copy public key")));
        }
        items.add(UItem.asButton(ID_IMPORT, tr("Импортировать ключи", "Import keys")));
        items.add(UItem.asShadow(tr(
                "Приватный ключ остаётся только на этом устройстве. Публичный ключ нужно один раз вставить в BadgesConfig.OWNER_PUBLIC_KEY и пересобрать клиент, иначе чужие устройства не примут подпись.",
                "The private key stays on this device only. Paste the public key into BadgesConfig.OWNER_PUBLIC_KEY once and rebuild the client, otherwise other devices will reject the signature.")));

        items.add(UItem.asHeader(tr("GitHub", "GitHub")));
        items.add(UItem.asButton(ID_REPO, tr("Репозиторий", "Repository"),
                BadgesConfig.repo().isEmpty() ? tr("не задан", "not set") : BadgesConfig.repo()));
        items.add(UItem.asButton(ID_PATH, tr("Файл", "File"), BadgesConfig.path()));
        items.add(UItem.asButton(ID_BRANCH, tr("Ветка", "Branch"), BadgesConfig.branch()));
        items.add(UItem.asButton(ID_TOKEN, tr("Токен доступа", "Access token"), mask(BadgesConfig.token())));
        items.add(UItem.asShadow(tr(
                "Репозиторий в формате владелец/название. Токен: fine-grained, доступ только к этому репозиторию и только Contents: Read and write. Хранится на устройстве, в клиент не вшивается.",
                "Repository as owner/name. Token: fine-grained, access to this repository only with Contents: Read and write. Stored on the device, never built into the client.")));

        items.add(UItem.asHeader(tr("Обновление у пользователей", "Updates for users")));
        items.add(UItem.asButton(ID_AUTO, tr("Автообновление", "Auto-update"), autoLabel(BadgesConfig.autoMinutes())));
        items.add(UItem.asButton(ID_PUSH, tr("Обновить у всех сейчас", "Update everyone now")));
        items.add(UItem.asShadow(tr(
                "Интервал уходит в опубликованный список, и все клиенты проверяют его с этим периодом. «Обновить у всех сейчас» публикует список заново: пользователи получат его при ближайшей проверке, то есть не позже выбранного интервала.",
                "The interval is stored in the published list and every client checks it at that period. “Update everyone now” republishes the list: users get it on their next check, no later than the chosen interval.")));

        items.add(UItem.asHeader(tr("Выданные бейджи", "Issued badges")));
        items.add(UItem.asButton(ID_GIVE, R.drawable.msg_add, tr("Выдать бейдж", "Give a badge")));
        for (BadgesRepository.Entry e : BadgesRepository.INSTANCE.list()) {
            UItem row = UItem.asButton(ID_USER, userTitle(e.id), entrySubtitle(e));
            row.dialogId = e.id;
            items.add(row);
        }
        items.add(UItem.asButton(ID_REFRESH, tr("Обновить список с сервера", "Reload list from the server")));
        items.add(UItem.asShadow(tr(
                "Любое изменение сразу подписывается и публикуется. Бейдж появляется у пользователя при его следующей проверке списка (период задан выше).",
                "Every change is signed and published right away. The badge appears for the user on their next list check (period is set above).")));
    }

    private static String autoLabel(int minutes) {
        if (minutes <= 0) {
            return tr("только при запуске", "on app start only");
        }
        if (minutes % 60 == 0) {
            return tr("каждые ", "every ") + (minutes / 60) + tr(" ч", " h");
        }
        return tr("каждые ", "every ") + minutes + tr(" мин", " min");
    }

    private void chooseAuto() {
        final CharSequence[] labels = new CharSequence[AUTO_MINUTES.length];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = autoLabel(AUTO_MINUTES[i]);
        }
        AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
        b.setTitle(tr("Как часто проверять", "Check frequency"));
        b.setItems(labels, (d, which) -> {
            BadgesConfig.setAutoMinutes(AUTO_MINUTES[which]);
            update();
            if (ready()) {
                publish(tr("Интервал сохранён и опубликован", "Interval saved and published"));
            }
        });
        showDialog(b.create());
    }

    private String entrySubtitle(BadgesRepository.Entry e) {
        StringBuilder sb = new StringBuilder();
        for (BadgesRepository.Badge b : e.badges) {
            if (sb.length() > 0) {
                sb.append(" · ");
            }
            sb.append(b.text.isEmpty() ? "—" : b.text);
        }
        return e.badges.size() + "/" + BadgesRepository.MAX_BADGES + ": " + sb;
    }

    private CharSequence userTitle(long id) {
        if (id < 0) {
            TLRPC.Chat chat = MessagesController.getInstance(currentAccount).getChat(-id);
            return (chat != null ? chat.title + " " : "") + "(" + tr("канал", "channel") + " " + (-id) + ")";
        }
        TLObject obj = MessagesController.getInstance(currentAccount).getUserOrChat(id);
        if (obj instanceof TLRPC.User) {
            return UserObject.getUserName((TLRPC.User) obj) + " (" + id + ")";
        }
        return String.valueOf(id);
    }

    private void onItemClick(UItem item, View view, int position, float x, float y) {
        if (getParentActivity() == null) {
            return;
        }
        if (item.id == ID_USER) {
            BadgesRepository.Entry entry = BadgesRepository.INSTANCE.get(item.dialogId);
            if (entry != null) showEntryMenu(entry);
            else update();
            return;
        }
        switch (item.id) {
            case ID_GENERATE:
                confirmGenerate();
                break;
            case ID_COPY_PUBLIC:
                AndroidUtilities.addToClipboard(BadgesConfig.localPublicKey());
                toast(true, tr("Публичный ключ скопирован", "Public key copied"));
                break;
            case ID_IMPORT:
                importKeys();
                break;
            case ID_REPO:
                prompt(tr("Репозиторий (владелец/название)", "Repository (owner/name)"), BadgesConfig.repo(), false, v -> {
                    BadgesConfig.setRepo(v.trim());
                    update();
                });
                break;
            case ID_PATH:
                prompt(tr("Путь к файлу", "File path"), BadgesConfig.path(), false, v -> {
                    BadgesConfig.setPath(v.trim());
                    update();
                });
                break;
            case ID_BRANCH:
                prompt(tr("Ветка", "Branch"), BadgesConfig.branch(), false, v -> {
                    BadgesConfig.setBranch(v.trim());
                    update();
                });
                break;
            case ID_TOKEN:
                prompt(tr("Токен GitHub", "GitHub token"), "", true, v -> {
                    BadgesConfig.setToken(v.trim());
                    update();
                });
                break;
            case ID_GIVE:
                giveBadge();
                break;
            case ID_AUTO:
                chooseAuto();
                break;
            case ID_PUSH:
                if (ready()) {
                    publish(tr("Список опубликован", "List published"));
                }
                break;
            case ID_REFRESH:
                long revision = BadgesRepository.INSTANCE.pendingRevision();
                if (revision < 0) {
                    reload(revision);
                } else {
                    AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
                    b.setTitle(tr("Есть неопубликованные изменения", "Unpublished changes"));
                    b.setMessage(tr("Повторить публикацию или заменить свои правки списком с сервера?",
                            "Retry publishing or replace your edits with the list from the server?"));
                    b.setPositiveButton(tr("Опубликовать", "Publish"), (d, w) -> {
                        if (ready() && revision == BadgesRepository.INSTANCE.pendingRevision()) {
                            publish(tr("Список опубликован", "List published"));
                        }
                    });
                    b.setNegativeButton(tr("Загрузить с сервера", "Reload from server"), (d, w) -> reload(revision));
                    showDialog(b.create());
                }
                break;
        }
    }

    private void reload(long revision) {
        if (isFinished || isFinishing() || getParentActivity() == null) return;
        BadgesRepository.INSTANCE.refresh(revision, (ok, message) -> {
            toast(ok, ok ? tr("Список обновлён", "List reloaded")
                    : tr("Не удалось обновить: ", "Reload failed: ") + message);
            update();
        });
    }

    // ------------------------------------------------------------------ ключи

    private void confirmGenerate() {
        if (!BadgesConfig.isOwner()) {
            generateKeys();
            return;
        }
        AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
        b.setTitle(tr("Новая пара ключей?", "New key pair?"));
        b.setMessage(tr("Старый приватный ключ будет заменён. Все ранее подписанные списки перестанут проходить проверку, пока ты не опубликуешь список заново и не обновишь публичный ключ в клиенте.",
                "The old private key will be replaced. Previously signed lists will fail verification until you republish and update the public key in the client."));
        b.setPositiveButton(tr("Создать", "Generate"), (d, w) -> generateKeys());
        b.setNegativeButton(getParentActivity().getString(R.string.Cancel), null);
        showDialog(b.create());
    }

    private void generateKeys() {
        try {
            String[] keys = BadgesCrypto.generateKeys();
            BadgesConfig.setKeys(keys[0], keys[1]);
            AndroidUtilities.addToClipboard(keys[0]);
            toast(true, tr("Ключи созданы, публичный ключ в буфере обмена", "Keys created, public key copied"));
        } catch (Throwable t) {
            toast(false, String.valueOf(t.getMessage()));
        }
        update();
    }

    private void importKeys() {
        prompt(tr("Публичный ключ (Base64)", "Public key (Base64)"), "", false, pub ->
                prompt(tr("Приватный ключ (Base64)", "Private key (Base64)"), "", true, priv -> {
                    try {
                        String probe = "probe";
                        if (!BadgesCrypto.verify(pub, probe, BadgesCrypto.sign(priv, probe))) {
                            toast(false, tr("Ключи не подходят друг к другу", "Keys do not match"));
                            return;
                        }
                        BadgesConfig.setKeys(pub.trim(), priv.trim());
                        toast(true, tr("Ключи импортированы", "Keys imported"));
                    } catch (Throwable t) {
                        toast(false, tr("Неверный формат ключей", "Invalid key format"));
                    }
                    update();
                }));
    }

    // ------------------------------------------------------------------ выдача

    private boolean ready() {
        if (isFinished || isFinishing() || getParentActivity() == null) return false;
        if (!BadgesConfig.isOwner()) {
            toast(false, tr("Сначала создай или импортируй ключи", "Generate or import keys first"));
            return false;
        }
        if (BadgesConfig.repo().isEmpty() || BadgesConfig.token().isEmpty()) {
            toast(false, tr("Укажи репозиторий и токен GitHub", "Set the repository and the GitHub token"));
            return false;
        }
        return true;
    }

    private void giveBadge() {
        if (!ready()) {
            return;
        }
        prompt(tr("ID или @username пользователя, канала, группы", "ID or @username of a user, channel or group"), "", false, input -> {
            long id = resolveUser(input.trim());
            if (id == 0) {
                toast(false, tr("Не нашёл. Введи числовой ID (для канала с минусом, можно -100…) или @username, который клиент уже видел.",
                        "Not found. Enter a numeric ID (with a minus for a channel, -100… works too) or a @username the client has already seen."));
                return;
            }
            BadgesRepository.Entry existing = BadgesRepository.INSTANCE.get(id);
            if (existing != null && existing.badges.size() >= BadgesRepository.MAX_BADGES) {
                toast(false, tr("У пользователя уже 3 бейджа. Забери один или замени.",
                        "The user already has 3 badges. Revoke or replace one."));
                return;
            }
            addBadgeTo(id);
        });
    }

    /** Выбор эмодзи и подписи, затем добавление ещё одного бейджа (максимум три на человека). */
    private void addBadgeTo(long id) {
        pickEmoji(documentId -> prompt(tr("Подпись бейджа (по нажатию)", "Badge text (shown on tap)"), "", false,
                text -> {
                    if (!ready()) return;
                    if (!BadgesRepository.INSTANCE.addBadge(id, documentId, text)) {
                        toast(false, tr("У пользователя уже 3 бейджа", "The user already has 3 badges"));
                        return;
                    }
                    publish(tr("Бейдж выдан", "Badge issued"));
                }));
    }

    private long resolveUser(String input) {
        if (input.isEmpty()) {
            return 0;
        }
        try {
            if (input.startsWith("@")) {
                TLObject obj = MessagesController.getInstance(currentAccount).getUserOrChat(input.substring(1));
                if (obj instanceof TLRPC.User) {
                    return ((TLRPC.User) obj).id;
                }
                // канал или группа хранятся с минусом
                return obj instanceof TLRPC.Chat ? -((TLRPC.Chat) obj).id : 0;
            }
            long id = Long.parseLong(input);
            if (id < 0) {
                long chatId = -id;
                if (chatId > 1000000000000L) {
                    chatId -= 1000000000000L; // формат -100XXXXXXXXXX
                }
                return chatId > 0 ? -chatId : 0;
            }
            return id;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void showEntryMenu(BadgesRepository.Entry e) {
        final ArrayList<CharSequence> labels = new ArrayList<>();
        final boolean canAdd = e.badges.size() < BadgesRepository.MAX_BADGES;
        if (canAdd) {
            labels.add(tr("Добавить бейдж", "Add a badge"));
        }
        for (int i = 0; i < e.badges.size(); i++) {
            BadgesRepository.Badge badge = e.badges.get(i);
            labels.add(tr("Бейдж ", "Badge ") + (i + 1) + ": " + (badge.text.isEmpty() ? "—" : badge.text));
        }
        labels.add(tr("Забрать все бейджи", "Revoke all badges"));
        AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
        b.setTitle(userTitle(e.id));
        b.setItems(labels.toArray(new CharSequence[0]), (d, which) -> {
            if (!ready()) {
                return;
            }
            int index = which - (canAdd ? 1 : 0);
            if (canAdd && which == 0) {
                addBadgeTo(e.id);
            } else if (which == labels.size() - 1) {
                if (changed(BadgesRepository.INSTANCE.remove(e))) publish(tr("Бейджи забраны", "Badges revoked"));
            } else {
                showBadgeMenu(e, index);
            }
        });
        showDialog(b.create());
    }

    private boolean changed(boolean applied) {
        if (!applied) {
            toast(false, tr("Список изменился. Выбери бейдж ещё раз.", "The list changed. Select the badge again."));
            update();
        }
        return applied;
    }

    private void showBadgeMenu(BadgesRepository.Entry e, int index) {
        if (e == null || index < 0 || index >= e.badges.size()) {
            return;
        }
        final BadgesRepository.Badge badge = e.badges.get(index);
        AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
        b.setTitle(tr("Бейдж ", "Badge ") + (index + 1));
        b.setItems(new CharSequence[]{
                tr("Сменить эмодзи", "Change emoji"),
                tr("Изменить подпись", "Edit text"),
                tr("Забрать этот бейдж", "Revoke this badge")
        }, (d, which) -> {
            if (!ready()) {
                return;
            }
            if (which == 0) {
                pickEmoji(doc -> {
                    if (ready() && changed(BadgesRepository.INSTANCE.setBadge(e, index, doc, badge.text))) {
                        publish(tr("Бейдж обновлён", "Badge updated"));
                    }
                });
            } else if (which == 1) {
                prompt(tr("Подпись бейджа", "Badge text"), badge.text, false, text -> {
                    if (ready() && changed(BadgesRepository.INSTANCE.setBadge(e, index, badge.documentId, text))) {
                        publish(tr("Бейдж обновлён", "Badge updated"));
                    }
                });
            } else {
                if (changed(BadgesRepository.INSTANCE.removeBadge(e, index))) publish(tr("Бейдж забран", "Badge revoked"));
            }
        });
        showDialog(b.create());
    }

    private void publish(String successText) {
        BadgesRepository.INSTANCE.publish((ok, message) -> {
            toast(ok, ok ? successText : tr("Не удалось опубликовать: ", "Publish failed: ") + message);
            update();
        });
        update();
    }

    // ------------------------------------------------------------------ ввод и выбор эмодзи

    private void prompt(String title, String initial, boolean secret, Utilities.Callback<String> onDone) {
        final Context context = getParentActivity();
        if (context == null || isFinished || isFinishing()) return;
        EditText edit = new EditText(context);
        edit.setText(initial);
        edit.setSingleLine(true);
        edit.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        edit.setInputType(secret ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD
                : InputType.TYPE_CLASS_TEXT);
        FrameLayout frame = new FrameLayout(context);
        frame.addView(edit, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                Gravity.CENTER, 24, 0, 24, 0));
        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle(title);
        b.setView(frame);
        b.setPositiveButton("OK", (d, w) -> {
            if (!isFinished && !isFinishing() && context == getParentActivity()) onDone.run(edit.getText().toString());
        });
        b.setNegativeButton(context.getString(R.string.Cancel), null);
        showDialog(b.create());
    }

    private void pickEmoji(Utilities.Callback<Long> onPicked) {
        final SelectAnimatedEmojiDialog.SelectAnimatedEmojiDialogWindow[] popup = new SelectAnimatedEmojiDialog.SelectAnimatedEmojiDialogWindow[1];
        final int popupWidth = (int) Math.min(AndroidUtilities.dp(340 - 16), AndroidUtilities.displaySize.x * .95f);
        final int xoff = Math.max(0, (AndroidUtilities.displaySize.x - popupWidth) / 2);
        final int yoff = -(fragmentView.getMeasuredHeight() - AndroidUtilities.dp(120));
        SelectAnimatedEmojiDialog layout = new SelectAnimatedEmojiDialog(this, getParentActivity(), false, null,
                SelectAnimatedEmojiDialog.TYPE_EMOJI_STATUS, true, getResourceProvider(), 16) {
            @Override
            protected void onEmojiSelected(View emojiView, Long documentId, TLRPC.Document document, TL_stars.TL_starGiftUnique gift, Integer until) {
                if (documentId == null || gift != null) {
                    return;
                }
                if (popup[0] != null) {
                    popup[0].dismiss();
                }
                onPicked.run(documentId);
            }
        };
        popup[0] = new SelectAnimatedEmojiDialog.SelectAnimatedEmojiDialogWindow(layout, LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT);
        popup[0].showAsDropDown(fragmentView, xoff, yoff, Gravity.TOP | Gravity.LEFT);
        popup[0].dimBehind();
    }

    private void toast(boolean ok, String text) {
        if (isFinished || isFinishing() || getParentActivity() == null) return;
        BulletinFactory factory = BulletinFactory.of(this);
        if (factory != null) {
            factory.createSimpleBulletin(ok ? R.raw.done : R.raw.error, text).show();
        }
    }
}
