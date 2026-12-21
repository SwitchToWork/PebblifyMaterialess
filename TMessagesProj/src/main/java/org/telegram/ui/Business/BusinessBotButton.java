package org.telegram.ui.Business;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.PorterDuff;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.browser.Browser;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AnimatedTextView;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.LayoutHelper;

public class BusinessBotButton extends LinearLayout {

    private final int currentAccount;

    private final AvatarDrawable avatarDrawable;
    private final BackupImageView avatarView;
    private final LinearLayout textLayout;
    private final AnimatedTextView titleView;
    private final AnimatedTextView subtitleView;
    private final TextView pauseButton;
    private final ImageView menuView;
    private boolean paused;

    private long dialogId;
    private long botId;
    private int flags;
    private String manageUrl;

    public BusinessBotButton(Context context, ChatActivity chatActivity, Theme.ResourcesProvider resourcesProvider) {
        super(context);

        this.currentAccount = chatActivity.getCurrentAccount();
        paused = false;
        setGravity(Gravity.CENTER_VERTICAL);
        setPaddingRelative(dp(10), 0, dp(4), 0);
        setLayoutDirection(LocaleController.isRTL ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);

        avatarView = new BackupImageView(context);
        TLRPC.User user = chatActivity.getMessagesController().getUser(botId);
        avatarDrawable = new AvatarDrawable();
        avatarDrawable.setInfo(user);
        avatarView.setRoundRadius(dp(16));
        avatarView.setForUserOrChat(user, avatarDrawable);
        addView(avatarView, LayoutHelper.createLinear(32, 32));

        textLayout = new LinearLayout(context);
        textLayout.setOrientation(LinearLayout.VERTICAL);

        titleView = new AnimatedTextView(context);
        titleView.adaptWidth = false;
        titleView.getDrawable().setHacks(true, true, false);
        titleView.setTypeface(AndroidUtilities.bold());
        titleView.setTextSize(dp(14));
        titleView.setText(UserObject.getUserName(user));
        ThemeBind.textColor(titleView, Theme.key_windowBackgroundWhiteBlackText, resourcesProvider);
        titleView.setGravity(LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT);
        titleView.setEllipsizeByGradient(true);
        textLayout.addView(titleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 17, 0, 0, 0, 1));

        subtitleView = new AnimatedTextView(context);
        subtitleView.adaptWidth = false;
        subtitleView.getDrawable().setHacks(true, true, false);
        subtitleView.setTextSize(dp(13));
        subtitleView.setText(LocaleController.getString(R.string.BizBotStatusManages));
        ThemeBind.textColor(subtitleView, Theme.key_chat_topPanelMessage, resourcesProvider);
        subtitleView.setGravity(LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT);
        subtitleView.setEllipsizeByGradient(true);
        textLayout.addView(subtitleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 17));

        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1);
        textParams.setMarginStart(dp(8));
        addView(textLayout, textParams);

        pauseButton = new TextView(context);
        pauseButton.setTypeface(AndroidUtilities.bold());
        pauseButton.setTextSize(14);
        pauseButton.setGravity(Gravity.CENTER);
        pauseButton.setSingleLine(true);
        pauseButton.setEllipsize(TextUtils.TruncateAt.END);
        pauseButton.setMaxWidth(dp(108));
        ThemeBind.textColor(pauseButton, Theme.key_chat_addContact, resourcesProvider);
        ThemeBind.selectorBackground(pauseButton, Theme.createCircleSelectorDrawable(Theme.getColor(Theme.key_listSelector, resourcesProvider), 0, 0), null, ThemeBind.of(Theme.key_listSelector), resourcesProvider);
        pauseButton.setPadding(dp(9), 0, dp(9), 0);
        pauseButton.setOnClickListener(v -> {
            paused = !paused;
            pauseButton.setText(LocaleController.getString(paused ? R.string.BizBotStart : R.string.BizBotStop));
            subtitleView.cancelAnimation();
            subtitleView.setText(LocaleController.getString(paused ? R.string.BizBotStatusStopped : R.string.BizBotStatusManages), true);

            if (paused) {
                flags |= 1;
            } else {
                flags &=~ 1;
            }
            MessagesController.getNotificationsSettings(currentAccount).edit()
                .putInt("dialog_botflags" + dialogId, flags)
                .apply();

            TL_account.toggleConnectedBotPaused req = new TL_account.toggleConnectedBotPaused();
            req.peer = MessagesController.getInstance(currentAccount).getInputPeer(dialogId);
            req.paused = paused;
            ConnectionsManager.getInstance(currentAccount).sendRequest(req, null);
        });
        pauseButton.setText(LocaleController.getString(paused ? R.string.BizBotStart : R.string.BizBotStop));
        addView(pauseButton, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 40));

        menuView = new ImageView(context);
        menuView.setScaleType(ImageView.ScaleType.CENTER);
        menuView.setImageResource(R.drawable.msg_mini_customize);
        menuView.setContentDescription(LocaleController.getString(R.string.AccDescrMoreOptions));
        ThemeBind.selectorBackground(menuView, Theme.createCircleSelectorDrawable(Theme.getColor(Theme.key_listSelector, resourcesProvider), 0, 0), null, ThemeBind.of(Theme.key_listSelector), resourcesProvider);
        ThemeBind.colorFilter(menuView, Theme.key_chat_topPanelClose, resourcesProvider, PorterDuff.Mode.MULTIPLY);
        menuView.setOnClickListener(e -> {
            ItemOptions itemOptions = ItemOptions.makeOptions(chatActivity.getLayoutContainer(), resourcesProvider, menuView);
            itemOptions.add(R.drawable.msg_cancel, LocaleController.getString(R.string.BizBotRemove), true, () -> {
                TL_account.disablePeerConnectedBot req = new TL_account.disablePeerConnectedBot();
                req.peer = MessagesController.getInstance(currentAccount).getInputPeer(dialogId);
                ConnectionsManager.getInstance(currentAccount).sendRequest(req, null);

                MessagesController.getNotificationsSettings(currentAccount).edit()
                    .remove("dialog_botid" + dialogId).remove("dialog_boturl" + dialogId).remove("dialog_botflags" + dialogId)
                    .apply();
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.peerSettingsDidLoad, dialogId);

                BusinessChatbotController.getInstance(currentAccount).invalidate(false);

            }).makeMultiline(false);
            if (manageUrl != null) {
                itemOptions.add(R.drawable.msg_settings, LocaleController.getString(R.string.BizBotManage), () -> {
                    Browser.openUrl(getContext(), manageUrl);
                });
            }
            itemOptions.translate(dp(10), dp(7));
            itemOptions.setDimAlpha(0);
            itemOptions.show();
        });
        addView(menuView, LayoutHelper.createLinear(36, 40));
    }

    public void set(
        long dialogId,
        long botId,
        String url,
        int flags
    ) {
        this.dialogId = dialogId;
        this.botId = botId;
        this.manageUrl = url;
        this.flags = flags;
        this.paused = (flags & 1) != 0;

        TLRPC.User user = MessagesController.getInstance(currentAccount).getUser(botId);
        avatarDrawable.setInfo(user);
        avatarView.setForUserOrChat(user, avatarDrawable);
        titleView.setText(UserObject.getUserName(user));
        subtitleView.setText(LocaleController.getString(paused ? R.string.BizBotStatusStopped : R.string.BizBotStatusManages));
        pauseButton.setText(LocaleController.getString(paused ? R.string.BizBotStart : R.string.BizBotStop));
    }

}
