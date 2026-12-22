# Bot Privacy Account

Settings → exteraless → General → Bot Privacy Account. The feature is off by
default. Enabling it opens the native account picker. Both the picker and setting
show names and public usernames. The global preference stores the Telegram user ID,
not the reusable account slot. GeneralConfig supplies persistence, typed backup
and reset; SettingsHelper supplies settings search. English and Russian are included.

## Always ask

The **Always ask** switch uses the same privacy routing feature without requiring a
preselected account. For each new private bot conversation, the native picker asks
which currently logged-in, visible account to use. Cancelling does not open/start
the bot. Existing conversations still retain their original accounts; generic
links with several established conversations still offer only those accounts.

The two switches are mutually exclusive: turning Always ask on turns Use Selected
Account off and hides the dedicated-account row; turning Use Selected Account on
turns Always ask off. Turning the active switch off disables routing. The saved
account identity is retained; enabling dedicated mode asks for an account only if
that identity is unavailable. Cancelling that picker leaves the current mode intact.
Legacy test-build settings with both flags on normalize to Always ask. Visible
switches animate with TextCheckCell.setChecked; account rows use granular adapter
insert/remove notifications instead of rebinding the checkbox rows. The boolean is global and participates in backup/reset/search.
Changing the mode invalidates pending asynchronous decisions and cached handoffs.
One navigation uses one picker: its selected identity is handed to chat/start/Mini
App handling without asking again for the same action.

Manual follow-up (not run by the agent): enable Always ask without selecting an
account, open a fresh bot from each logged-in account and choose different accounts.
Cancel one picker and check that no message/start was sent. Confirm Start preserves
the chosen identity and deep-link payload without a second picker. Reopen an
established bot and confirm its original account. Switch modes during username or
Mini App resolution and verify no deferred start. Restart/export/import/reset and
verify the mode preference. Switch between both modes and verify the other switch animates off. Turn the
active mode off and confirm normal routing. Enable dedicated mode without a valid
saved account and cancel its picker: the previous mode must remain unchanged.

## Routing and history

BotAccountPolicy makes the decision independently of Android. BotAccountRouter
checks actual Telegram `User.bot` metadata before applying the policy. It reads
account-local dialogs and message storage, without folder restrictions, so archives
and pending outgoing messages count. A cached user or an empty dialog does not count.
Read state retained after clearing history is positive evidence.

When local evidence is absent, the router reads
[messages.getPeerDialogs](https://core.telegram.org/method/messages.getPeerDialogs).
It uses that account's own resolved user/access hash, verifies the returned bot ID,
and examines top-message/read maxima. It never sends probing messages. Uncertain,
failed or timed-out checks block new routing rather than assuming no prior contact.
An explicit chat with positive history on its requested account can continue
immediately, including notification replies without an Activity.

A generic link with one established account uses that account. With several, it
asks the user which existing account to use. Explicit existing chat navigation
keeps its account. With none, it uses the configured identity. A removed, logged-out
or hidden configured account cannot be replaced silently. The error dialog offers
selecting another account or disabling the setting; opening the bot again is required.
Hidden accounts do not appear in the picker or automatically become visible.

Navigation is intercepted before ChatActivity.onFragmentCreate, which can itself
send a start payload. The original fragment/arguments preserve the payload, reply
and navigation context. Generic username links are checked before bot-specific
handling and re-resolved on the chosen account. A short, single-use handoff avoids
repeating history queries for the same navigation. The app's normal switchToAccount
changes the navigation identity; a bulletin identifies the account used.

Private Mini App requests are checked before either webview sheet requests a URL.
Cross-account app metadata is fetched again on the destination account. Dismissing
the sheet cancels the deferred webview launch. Group, inline, attachment-menu,
authentication and verification workflows retain their existing identity. Inline
switch-to-PM retains its originating account so the inline continuation works;
this flow is explicitly outside the feature's protection.

Send/start/forward boundaries also validate stale chats opened before the setting
changed. The text composer validates before clearing its draft. When that check
is asynchronous, successful validation asks for a fresh Send tap, avoiding sending
text edited while waiting. An incompatible stale chat must be reopened; messages
are never copied to another account. Opening the attachment menu also checks first.
Already-open attachment selectors should be closed/reopened after changing settings.

Account identities, the active account and the configured identity are captured
for asynchronous decisions; changed snapshots cancel them. No histories are moved,
merged, deleted or recreated. While enabled, identical account/bot/start-payload
requests are suppressed for the process lifetime; failed requests can retry.
Different payloads/accounts remain independent. An explicit typed `/start` is still
an ordinary message.

## Privacy limits

This is client-side account isolation, not anonymity or a Bot API restriction.
The [Bot API User object](https://core.telegram.org/bots/api#user) includes identifiers
and profile fields; a bot can retain previously received information. This setting
cannot revoke it. Telegram servers still know which accounts are used.

A conversation whose history AND all retained dialog/read state have been fully
deleted locally and on Telegram's servers cannot be identified as prior contact.
There is intentionally no new permanent account-to-bot database. Mini App sessions
without private dialog history are not a permanent conversation-history record.

Generic/new routing may require metadata and peer-dialog reads on every logged-in
account. Checks run in parallel, never scan the full message history, and time out
at 15 seconds. Offline/unresolvable accounts can block new routing. Explicit
positive-history chats avoid this dependency. Bot-only third-party plugins that
send raw MTProto requests outside Telegram's navigation/send paths are not covered.
Cold background sends with no established history are blocked; account-selection UI
requires opening the app. In-flight sends initiated before changing the setting
cannot be revoked.
