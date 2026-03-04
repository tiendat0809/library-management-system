package poly.library.common.exception;

import java.util.prefs.Preferences;

public final class RememberMeStore {


    private static final Preferences PREFS =
            Preferences.userRoot().node("poly.library.rememberLogin");

    private static final String KEY_REMEMBER = "remember";
    private static final String KEY_USERNAME = "username";

    private RememberMeStore() {
    }

    // Lưu trạng thái
    public static void save(String username, boolean remember) {
        PREFS.putBoolean(KEY_REMEMBER, remember);

        if (remember && username != null && !username.isBlank()) {
            PREFS.put(KEY_USERNAME, username);
        } else {
            PREFS.remove(KEY_USERNAME);
        }
    }

    public static boolean isRememberEnabled() {
        return PREFS.getBoolean(KEY_REMEMBER, false);
    }

    public static String getRememberedUsername() {
        if (!isRememberEnabled()) return "";
        return PREFS.get(KEY_USERNAME, "");
    }
}
