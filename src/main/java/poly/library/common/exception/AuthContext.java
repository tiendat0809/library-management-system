package poly.library.common.exception;

import poly.library.common.constant.RoleConstant;
import poly.library.domain.entity.TaiKhoan;

public final class AuthContext {

    private static TaiKhoan currentAccount;

    private AuthContext() {
    }

    public static void setCurrentAccount(TaiKhoan account) {
        currentAccount = account;
    }

    public static TaiKhoan getCurrentAccount() {
        return currentAccount;
    }

    public static void clear() {
        currentAccount = null;
    }

    public static boolean isLoggedIn() {
        return currentAccount != null;
    }

    public static boolean hasRole(String role) {
        if (currentAccount == null || currentAccount.getRole() == null) return false;
        return currentAccount.getRole().equalsIgnoreCase(role);
    }

    public static boolean isAdmin() {
        return hasRole(RoleConstant.ADMIN);
    }

    public static boolean isThuThu() {
        return hasRole(RoleConstant.THUTHU);
    }
}
