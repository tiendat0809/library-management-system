package poly.library.ui.theme;

import java.util.ArrayList;
import java.util.List;

/**
 * Quản lý theme hiện tại và notify cho UI khi theme thay đổi.
 */
public final class ThemeManager {

    private static Theme current = Themes.coffee();   // theme mặc định
    private static final List<Runnable> listeners = new ArrayList<>();

    private ThemeManager() {
    }

    public static Theme getTheme() {
        return current;
    }

    public static void setTheme(Theme theme) {
        if (theme == null) {
            throw new IllegalArgumentException("theme is null");
        }
        current = theme;
        notifyListeners();
    }

    public static void addChangeListener(Runnable listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    public static void removeChangeListener(Runnable listener) {
        listeners.remove(listener);
    }

    private static void notifyListeners() {
        for (Runnable r : new ArrayList<>(listeners)) {
            try {
                r.run();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }
}
