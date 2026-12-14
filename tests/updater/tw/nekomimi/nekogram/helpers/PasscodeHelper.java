package tw.nekomimi.nekogram.helpers;

public class PasscodeHelper {
    public static int hiddenAccount = 1;
    public static boolean isAccountHidden(int account) { return account == hiddenAccount; }
}
