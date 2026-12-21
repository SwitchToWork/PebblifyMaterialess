package app.exteraless.gifts;

import android.content.Context;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.tl.TL_stars;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Gifts.GiftSheet;
import org.telegram.ui.Gifts.GiftRecipientSheet;
import org.telegram.ui.Stars.StarGiftSheet;

import java.util.HashSet;
import java.util.UUID;

import app.exteraless.appearance.FloatingDockConfig;
import app.exteraless.premium.SharedLocalPremium;
import app.exteraless.settingslist.ExpressiveStyle;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.ui.Stars.StarsController.findAttribute;

public final class GiftCollectionActivity extends BaseFragment {
    private final long owner;
    private final HashSet<String> seen = new HashSet<>();
    private LinearLayout content;
    private ExpressiveStyle colors;
    private boolean busy;
    private boolean viewingOwn;
    private int generation;
    private String selectedGift;

    public GiftCollectionActivity(long owner) {
        this.owner = owner;
    }

    public static String title() {
        return tr("Подарки materialless", "materialless Gifts");
    }

    @Override public View createView(Context context) {
        viewingOwn = owner == getUserConfig().getClientUserId();
        colors = new ExpressiveStyle(getResourceProvider());
        actionBar.setTitle(title());
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override public void onItemClick(int id) {
                if (id == -1) finishFragment();
            }
        });
        applyStandaloneSettingsHeader();

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(colors.canvas);
        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(12), dp(16), dp(28));
        scroll.addView(content, new ScrollView.LayoutParams(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        fragmentView = scroll;
        refresh();
        return fragmentView;
    }

    private void refresh() {
        int request = ++generation;
        content.removeAllViews();
        seen.clear();
        if (viewingOwn) {
            row(content, tr("Подарить", "Send a gift"), true, GiftRecipientSheet::open);
            row(content, tr("Добавить оформление по ссылке Telegram", "Add artwork from a Telegram link"), false,
                    () -> withSession(this::createGift));
            if (!SharedLocalPremium.hasGiftSession(currentAccount)) {
                row(content, tr("Подключить подарки в чатах", "Connect gifts in chats"), false, () -> withSession(this::refresh));
            }
        }
        showCollection(request, 0);
    }

    private void showCollection(int request, long before) {
        TextView loading = row(content, tr("Загрузка…", "Loading…"), false, null);
        String path = "/v1/gifts/users/" + owner + (before == 0 ? "" : "?before=" + before);
        SharedLocalPremium.requestGifts(currentAccount, path, null, false, (result, error) -> {
            if (!current(request)) return;
            content.removeView(loading);
            if (result == null) {
                row(content, message(error), false, () -> {
                    content.removeView(content.getChildAt(content.getChildCount() - 1));
                    showCollection(request, before);
                });
                return;
            }
            if (before == 0) {
                MateriallessGifts.updateBadge(owner, result.optJSONObject("badge"));
                JSONObject badge = result.optJSONObject("badge");
                selectedGift = badge == null ? null : badge.optString("id");
            }
            JSONArray gifts = result.optJSONArray("gifts");
            if (gifts == null || gifts.length() == 0) {
                if (before == 0) row(content, tr("Здесь пока нет подарков", "No gifts yet"), false, null);
                return;
            }
            for (int i = 0; i < gifts.length(); i++) {
                JSONObject gift = gifts.optJSONObject(i);
                if (gift == null || !seen.add(gift.optString("id"))) continue;
                String label = gift.optString("icon") + "  " + gift.optString("title") + edition(gift);
                if (gift.optString("id").equals(selectedGift)) label += " ✓";
                row(content, label, false, () -> showGift(gift));
            }
            long cursor = result.optLong("before");
            if (cursor > 0) {
                TextView[] more = new TextView[1];
                more[0] = row(content, tr("Показать ещё", "Show more"), false, () -> {
                    content.removeView(more[0]);
                    showCollection(request, cursor);
                });
            }
        });
    }

    private void withSession(Runnable action) {
        if (busy || getParentActivity() == null) return;
        if (SharedLocalPremium.hasGiftSession(currentAccount)) {
            action.run();
            return;
        }
        confirm(tr("Подключить коллекцию", "Connect collection"),
                tr("materialless отправит одну команду служебному боту с этого аккаунта.",
                        "materialless will send one command to its service bot from this account."), () -> {
            busy = true;
            SharedLocalPremium.linkForGifts(currentAccount, ok -> {
                busy = false;
                if (isFinished || getParentActivity() == null) return;
                if (ok) action.run();
                else alert(tr("Не удалось подключить коллекцию. Попробуй ещё раз.", "Could not connect the collection. Try again."));
            });
        });
    }

    private void createGift() {
        LinearLayout form = form();
        EditText source = input(form, tr("Ссылка t.me/nft/…", "t.me/nft/… link"), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI, 180);
        showDialog(new AlertDialog.Builder(getParentActivity(), getResourceProvider())
                .setTitle(tr("Создать оформление materialless", "Create materialless decoration")).setView(form)
                .setNegativeButton(tr("Отмена", "Cancel"), null)
                .setPositiveButton(tr("Продолжить", "Continue"),
                        (dialog, which) -> mintFromOriginal(MateriallessGifts.parseSource(source.getText().toString())))
                .create());
    }

    private void mintFromOriginal(String slug) {
        if (busy) return;
        busy = true;
        MateriallessGifts.loadOriginal(currentAccount, slug, gift -> {
            busy = false;
            if (isFinished || getParentActivity() == null) return;
            if (gift == null) {
                alert(tr("Публичный подарок по этой ссылке не найден.", "No public gift matched that link."));
                return;
            }
            JSONObject body = operation("mint");
            put(body, "model", "comet");
            String title = gift.title == null ? StarGiftSheet.getGiftName(gift) : gift.title;
            put(body, "title", title.length() > 48 ? null : title);
            put(body, "source_slug", slug);
            confirm(tr("Создать оформление materialless?", "Create materialless decoration?"), title, () -> submit(body));
        });
    }

    private void showGift(JSONObject gift) {
        if (busy || getParentActivity() == null) return;
        LinearLayout form = form();
        String id = gift.optString("id");
        long giftOwner = gift.optLong("owner_id");
        addArtwork(form, gift);
        var user = getMessagesController().getUser(giftOwner);
        String name = user == null ? Long.toString(giftOwner) : UserObject.getUserName(user);
        row(form, tr("Владелец в materialless", "Owner in materialless") + "  " + name + edition(gift), false, null);
        final AlertDialog dialog = new AlertDialog.Builder(getParentActivity(), getResourceProvider())
                .setTitle(gift.optString("title")).setView(form).setNegativeButton(tr("Закрыть", "Close"), null).create();
        if (viewingOwn && giftOwner == owner) {
            row(form, id.equals(selectedGift) ? tr("Убрать значок", "Remove badge") : tr("Поставить рядом с ником", "Wear by name"),
                    false, () -> {
                        dialog.dismiss();
                        withSession(() -> operate(id.equals(selectedGift) ? "remove" : "wear", "gift", id));
                    });
            row(form, tr("Подарить пользователю", "Send gift"), true, () -> {
                dialog.dismiss();
                withSession(() -> sendGift(id));
            });
        }
        showDialog(dialog);
    }

    private void addArtwork(LinearLayout form, JSONObject gift) {
        TextView fallback = label(gift.optString("icon", "🎁"), 52, false);
        fallback.setGravity(Gravity.CENTER);
        form.addView(fallback, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 94));
        if (MateriallessGifts.hasArtwork(gift)) {
            FrameLayout preview = new FrameLayout(getContext());
            preview.setVisibility(View.GONE);
            form.addView(preview, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 128));
            MateriallessGifts.loadArtwork(currentAccount, gift, original -> {
                if (original == null) return;
                BackupImageView art = new BackupImageView(preview.getContext());
                art.getImageReceiver().setCurrentAccount(currentAccount);
                var document = original.getDocument();
                art.setImage(ImageLocation.getForDocument(document), "100_100", "tgs", null, document);
                GiftSheet.CardBackground background = new GiftSheet.CardBackground(preview, getResourceProvider(), false);
                background.setRoundRadius(dp(18));
                background.setBackdrop(findAttribute(original.attributes, TL_stars.starGiftAttributeBackdrop.class));
                background.setPattern(findAttribute(original.attributes, TL_stars.starGiftAttributePattern.class));
                preview.setBackground(background);
                preview.addView(art, LayoutHelper.createFrame(100, 100, Gravity.CENTER));
                preview.setVisibility(View.VISIBLE);
                fallback.setVisibility(View.GONE);
            });
        }
    }

    private void sendGift(String gift) {
        LinearLayout form = form();
        EditText recipient = input(form, "Telegram ID", InputType.TYPE_CLASS_NUMBER, 16);
        showDialog(new AlertDialog.Builder(getParentActivity(), getResourceProvider())
                .setTitle(tr("Подарить пользователю", "Send gift")).setView(form)
                .setNegativeButton(tr("Отмена", "Cancel"), null)
                .setPositiveButton(tr("Продолжить", "Continue"), (dialog, which) -> {
                    long target;
                    try { target = Long.parseLong(recipient.getText().toString().trim()); }
                    catch (NumberFormatException e) { target = 0; }
                    if (target <= 0 || target >= (1L << 52) || target == owner) {
                        alert(message("bad_recipient"));
                        return;
                    }
                    JSONObject body = operation("send");
                    put(body, "gift", gift);
                    put(body, "target", target);
                    confirm(tr("Передать подарок?", "Send this gift?"), "Telegram ID  " + target, () -> submit(body));
                }).create());
    }

    private void operate(String kind, String field, String value) {
        JSONObject body = operation(kind);
        put(body, field, value);
        submit(body);
    }

    private void submit(JSONObject body) {
        if (busy) return;
        busy = true;
        SharedLocalPremium.requestGifts(currentAccount, "/v1/gifts/operate", body, true, (result, error) -> {
            busy = false;
            if (result != null) {
                MateriallessGifts.invalidate(owner);
                long recipient = body.optLong("target");
                if (recipient > 0) MateriallessGifts.invalidate(recipient);
            }
            if (isFinished || getParentActivity() == null) return;
            if (result == null) {
                if ("network".equals(error)) {
                    confirm(tr("Проверить операцию ещё раз?", "Retry this operation?"), message(error), () -> submit(body));
                } else {
                    alert(message(error));
                }
            } else {
                refresh();
            }
        });
    }

    private boolean current(int request) {
        return request == generation && !isFinished && fragmentView != null;
    }

    private LinearLayout form() {
        LinearLayout view = new LinearLayout(getContext());
        view.setOrientation(LinearLayout.VERTICAL);
        view.setPadding(dp(18), 0, dp(18), dp(10));
        return view;
    }

    private EditText input(LinearLayout parent, String hint, int type, int maxLength) {
        EditText text = new EditText(getContext());
        text.setInputType(type);
        text.setSingleLine(true);
        text.setHint(hint);
        text.setTextColor(colors.text);
        text.setHintTextColor(colors.secondary);
        text.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLength)});
        parent.addView(text, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 52));
        return text;
    }

    private TextView row(LinearLayout parent, String title, boolean accent, Runnable click) {
        TextView view = button(title, accent, click);
        parent.addView(view, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 6, 0, 0));
        return view;
    }

    private TextView button(CharSequence title, boolean accent, Runnable click) {
        TextView view = label(title, 16, true);
        view.setMinHeight(dp(48));
        view.setPadding(dp(16), dp(9), dp(16), dp(9));
        if (accent) view.setTextColor(ExpressiveStyle.ink(colors.primary));
        view.setBackground(click == null ? ExpressiveStyle.shape(colors.surface, 18, 18)
                : ExpressiveStyle.button(accent ? colors.primary : colors.surface, 18, 0));
        if (click != null) view.setOnClickListener(v -> click.run());
        return view;
    }

    private TextView label(CharSequence text, int size, boolean bold) {
        return ExpressiveStyle.label(getContext(), text, size, colors.text, bold);
    }

    private void confirm(String title, String detail, Runnable action) {
        if (getParentActivity() == null) return;
        showDialog(new AlertDialog.Builder(getParentActivity(), getResourceProvider())
                .setTitle(title).setMessage(detail).setNegativeButton(tr("Отмена", "Cancel"), null)
                .setPositiveButton(tr("Подтвердить", "Confirm"), (dialog, which) -> action.run()).create());
    }

    private void alert(String detail) {
        if (getParentActivity() == null) return;
        showDialog(new AlertDialog.Builder(getParentActivity(), getResourceProvider())
                .setTitle(title()).setMessage(detail).setPositiveButton("OK", null).create());
    }

    private static String edition(JSONObject gift) {
        long serial = gift.optLong("edition_number");
        return serial > 0 ? "  #" + serial + "/" + gift.optLong("edition_size") : "";
    }

    private static JSONObject operation(String kind) {
        JSONObject body = new JSONObject();
        put(body, "operation_id", UUID.randomUUID().toString());
        put(body, "kind", kind);
        return body;
    }

    static void put(JSONObject json, String key, Object value) {
        try {
            json.put(key, value);
        } catch (JSONException e) {
            throw new IllegalArgumentException(e);
        }
    }

    static String message(String error) {
        return switch (error == null ? "" : error) {
            case "sold_out" -> tr("Серия распродана", "Sold out");
            case "insufficient_points" -> tr("Не хватает баллов", "Not enough points");
            case "bad_recipient" -> tr("Укажи Telegram ID другого пользователя", "Enter another user's Telegram ID");
            case "not_owner" -> tr("Подарок уже принадлежит другому пользователю", "This gift belongs to another user");
            case "unauthorized" -> tr("Подключи коллекцию через бота ещё раз", "Connect the collection through the bot again");
            case "not found", "not_found", "server error" -> tr("Сервис подарков пока недоступен", "The gift service is currently unavailable");
            default -> tr("Не удалось выполнить операцию. Попробуй ещё раз.", "Could not complete the operation. Try again.");
        };
    }

    private static String tr(String ru, String en) {
        return FloatingDockConfig.tr(ru, en);
    }
}
