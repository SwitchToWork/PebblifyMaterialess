/*
 * This is the source code of AyuGram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright @Radolyn, 2023
 */

package com.radolyn.ayugram.utils;

import android.util.LongSparseArray;

import org.telegram.messenger.UserConfig;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

import tw.nekomimi.nekogram.NekoConfig;

public class AyuState {
    private static final int MAX_PERMITTED_DIALOGS = 64;
    private static final int MAX_PERMITTED_MESSAGES = 20000;
    private static final AccountState[] accountStates = new AccountState[UserConfig.MAX_ACCOUNT_COUNT];

    private static final class AccountState {
        final long ownerId;
        final AyuStateVariable allowReadPacket = new AyuStateVariable();
        final AyuStateVariable hideSelection = new AyuStateVariable();
        final LinkedHashMap<Long, LinkedHashMap<Integer, Integer>> permitted = new LinkedHashMap<>(16, 0.75f, true);
        final LongSparseArray<ArrayList<Integer>> kept = new LongSparseArray<>();
        int count;

        AccountState(long ownerId) {
            this.ownerId = ownerId;
        }
    }

    private static AccountState accountState(int account) {
        long ownerId = UserConfig.getInstance(account).getClientUserId();
        AccountState state = accountStates[account];
        if (state == null || state.ownerId != ownerId) {
            state = accountStates[account] = new AccountState(ownerId);
        }
        return state;
    }

    public static synchronized void setAllowReadPacket(int account, boolean val, int resetAfter) {
        AyuStateVariable allowReadPacket = accountState(account).allowReadPacket;
        allowReadPacket.val = val;
        allowReadPacket.resetAfter = resetAfter;
    }

    public static synchronized boolean getAllowReadPacket(int account) {
        return NekoConfig.sendReadMessagePackets.Bool() || accountState(account).allowReadPacket.process();
    }

    public static synchronized void setHideSelection(int account, boolean val, int resetAfter) {
        AyuStateVariable hideSelection = accountState(account).hideSelection;
        hideSelection.val = val;
        hideSelection.resetAfter = resetAfter;
    }

    public static synchronized boolean getHideSelection(int account) {
        return accountState(account).hideSelection.process();
    }

    public static synchronized void permitDeleteMessage(int account, long dialogId, int messageId) {
        AccountState state = accountState(account);
        var map = state.permitted.get(dialogId);
        if (map == null) {
            map = new LinkedHashMap<>();
            state.permitted.put(dialogId, map);
        }
        Integer count = map.get(messageId);
        if (count == null) {
            map.put(messageId, 1);
            state.count++;
        } else {
            map.put(messageId, count + 1);
        }
        trimDeletePermitted(state, dialogId);
    }

    private static void trimDeletePermitted(AccountState state, long keepDialogId) {
        Iterator<Map.Entry<Long, LinkedHashMap<Integer, Integer>>> it = state.permitted.entrySet().iterator();
        while ((state.permitted.size() > MAX_PERMITTED_DIALOGS || state.count > MAX_PERMITTED_MESSAGES) && it.hasNext()) {
            Map.Entry<Long, LinkedHashMap<Integer, Integer>> e = it.next();
            if (e.getKey() == keepDialogId) {
                continue;
            }
            state.count -= e.getValue().size();
            it.remove();
        }
        if (state.count > MAX_PERMITTED_MESSAGES) {
            var map = state.permitted.get(keepDialogId);
            if (map != null) {
                Iterator<Integer> ids = map.keySet().iterator();
                while (state.count > MAX_PERMITTED_MESSAGES && ids.hasNext()) {
                    ids.next();
                    ids.remove();
                    state.count--;
                }
            }
        }
    }

    public static synchronized boolean isDeletePermitted(int account, long dialogId, int messageId) {
        var map = accountState(account).permitted.get(dialogId);
        if (map == null) {
            return false;
        }

        return map.containsKey(messageId);
    }

    public static synchronized void keepDeletedMessages(int account, long dialogId, ArrayList<Integer> messageIds) {
        AccountState state = accountState(account);
        var list = state.kept.get(dialogId);
        if (list == null) {
            list = new ArrayList<>();
            state.kept.put(dialogId, list);
        }

        list.addAll(messageIds);
    }

    public static synchronized boolean isDeleteKept(int account, long dialogId, int messageId) {
        var list = accountState(account).kept.get(dialogId);
        if (list == null) {
            return false;
        }

        return list.contains(messageId);
    }

    public static synchronized void releaseKeptMessages(int account, long dialogId) {
        accountState(account).kept.remove(dialogId);
    }

    public static synchronized void messageDeleted(int account, long dialogId, int messageId) {
        AccountState state = accountState(account);
        var map = state.permitted.get(dialogId);
        if (map == null) {
            return;
        }

        Integer count = map.get(messageId);
        if (count == null) {
            return;
        }
        if (count > 1) {
            map.put(messageId, count - 1);
            return;
        }
        map.remove(messageId);
        state.count--;
        if (map.isEmpty()) {
            state.permitted.remove(dialogId);
        }
    }

    // Compatibility for plugins using the former selected-account API.
    public static void setAllowReadPacket(boolean val, int resetAfter) {
        setAllowReadPacket(UserConfig.selectedAccount, val, resetAfter);
    }

    public static boolean getAllowReadPacket() {
        return getAllowReadPacket(UserConfig.selectedAccount);
    }

    public static void setHideSelection(boolean val, int resetAfter) {
        setHideSelection(UserConfig.selectedAccount, val, resetAfter);
    }

    public static boolean getHideSelection() {
        return getHideSelection(UserConfig.selectedAccount);
    }

    public static void permitDeleteMessage(long dialogId, int messageId) {
        permitDeleteMessage(UserConfig.selectedAccount, dialogId, messageId);
    }

    public static boolean isDeletePermitted(long dialogId, int messageId) {
        return isDeletePermitted(UserConfig.selectedAccount, dialogId, messageId);
    }

    public static void keepDeletedMessages(long dialogId, ArrayList<Integer> messageIds) {
        keepDeletedMessages(UserConfig.selectedAccount, dialogId, messageIds);
    }

    public static boolean isDeleteKept(long dialogId, int messageId) {
        return isDeleteKept(UserConfig.selectedAccount, dialogId, messageId);
    }

    public static void releaseKeptMessages(long dialogId) {
        releaseKeptMessages(UserConfig.selectedAccount, dialogId);
    }

    public static void messageDeleted(long dialogId, int messageId) {
        messageDeleted(UserConfig.selectedAccount, dialogId, messageId);
    }
}
