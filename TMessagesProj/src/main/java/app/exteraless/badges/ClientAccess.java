package app.exteraless.badges;

import org.telegram.messenger.UserConfig;

public final class ClientAccess {
    private ClientAccess() {
    }

    public static boolean isDenied(int account) {
        if (!UserConfig.isValidAccount(account)) return false;
        long userId = UserConfig.getInstance(account).getClientUserId();
        return BadgesRepository.validClientUserId(userId)
                && BadgesRepository.INSTANCE.isClientAccessDenied(userId);
    }
}
