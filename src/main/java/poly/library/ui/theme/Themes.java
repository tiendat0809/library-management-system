package poly.library.ui.theme;

import java.awt.Color;
import java.awt.Font;

public final class Themes {

    private Themes() {
    }

    // ===== Coffee Theme (light, tông nâu cà phê) =====
    public static Theme coffee() {
        ColorScheme scheme = new ColorScheme();

        // Palette gốc
        Color BROWN_DARK   = new Color(0x4B3B2F);
        Color BROWN_MID    = new Color(0x7E5E4B);
        Color BROWN_LIGHT  = new Color(0xA67B5B);
        Color WOOD_LIGHT   = new Color(0xC6A77D);

        Color CREAM_APP_BG = new Color(0xF5E9DA);
        Color CREAM_PANEL  = new Color(0xFAF8F5);

        Color WHITE        = Color.WHITE;
        Color WHITE_WEAK   = new Color(255, 255, 255, 170);
        Color BLACK_SOFT   = new Color(0x2B211A);


        Color PANTONE_TRUE_RED    = new Color(0xBF1932); // delete
        Color PANTONE_CLASSIC_BLUE= new Color(0x0F4C81); // edit
        Color PANTONE_EMERALD     = new Color(0x009473); // add

        // Mapping role -> màu
        scheme
                // Cơ bản
                .map(ColorRole.PRIMARY, BROWN_DARK)
                .map(ColorRole.ON_PRIMARY, WHITE)

                .map(ColorRole.SURFACE, CREAM_APP_BG)
                .map(ColorRole.ON_SURFACE, BLACK_SOFT)

                .map(ColorRole.SURFACE_VARIANT, CREAM_PANEL)
                .map(ColorRole.ON_SURFACE_VARIANT, BROWN_DARK)

                // Sidebar
                .map(ColorRole.SIDEBAR_BG, BROWN_DARK)
                .map(ColorRole.SIDEBAR_TEXT, WHITE)
                .map(ColorRole.SIDEBAR_TEXT_INACTIVE, WHITE_WEAK)
                .map(ColorRole.SIDEBAR_ITEM_ACTIVE_BG, BROWN_LIGHT)
                .map(ColorRole.SIDEBAR_ITEM_ACTIVE_FG, WHITE)

                .map(ColorRole.HEADER_GRADIENT_TOP, BROWN_MID)
                .map(ColorRole.HEADER_GRADIENT_BOTTOM, BROWN_DARK)
                .map(ColorRole.HEADER_BOTTOM_BORDER, new Color(0xA97465))

                // Tree / navigation
                .map(ColorRole.TREE_LINE, new Color(255, 255, 255, 60))
                .map(ColorRole.TREE_SELECTION_BG, BROWN_MID)
                .map(ColorRole.TREE_SELECTION_FG, WHITE)

                // Selection chung
                .map(ColorRole.SELECTION_BG, BROWN_MID)
                .map(ColorRole.SELECTION_FG, WHITE)
                // CRUD buttons
                .map(ColorRole.BUTTON_ADD_BG,    PANTONE_EMERALD)
                .map(ColorRole.BUTTON_ADD_FG,    Color.WHITE)

                .map(ColorRole.BUTTON_EDIT_BG,   PANTONE_CLASSIC_BLUE)
                .map(ColorRole.BUTTON_EDIT_FG,   Color.WHITE)

                .map(ColorRole.BUTTON_DELETE_BG, PANTONE_TRUE_RED)
                .map(ColorRole.BUTTON_DELETE_FG, Color.WHITE)

                .map(ColorRole.BUTTON_ADD_BG,    new Color(0x009473)) // Emerald
                .map(ColorRole.BUTTON_EDIT_BG,   new Color(0x0F4C81)) // Classic Blue
                .map(ColorRole.BUTTON_DELETE_BG, new Color(0xBF1932)) // True Red
                .map(ColorRole.BUTTON_TEXT,      Color.WHITE);

        Theme.LayoutMetrics layout = new Theme.LayoutMetrics(
                20,   // contentPaddingTop
                24,   // contentPaddingLeft
                20,   // contentPaddingBottom
                24,   // contentPaddingRight
                260,  // sidebarWidth
                48,   // sidebarCollapsedWidth
                1000, // windowMinWidth
                600   // windowMinHeight
        );

        Theme.Typography typography = new Theme.Typography(
                new Font("Segoe UI", Font.BOLD, 18),  // title
                new Font("Segoe UI", Font.PLAIN, 14), // body
                new Font("Segoe UI", Font.PLAIN, 12), // caption
                new Font("Segoe UI", Font.BOLD, 13)   // button
        );


        return new Theme("Coffee", scheme, layout, typography);
    }

    // ===== Dark Theme =====
    public static Theme dark() {
        ColorScheme scheme = new ColorScheme();

        // Palette gốc dark
        Color GRAY_900 = new Color(0x121212);
        Color GRAY_850 = new Color(0x1E1E1E);
        Color GRAY_800 = new Color(0x242424);
        Color GRAY_700 = new Color(0x2F2F2F);

        Color ACCENT_COFFEE = new Color(0xA67B5B);
        Color ACCENT_BLUE   = new Color(0x4A90E2);

        Color WHITE         = Color.WHITE;
        Color WHITE_WEAK    = new Color(255, 255, 255, 160);
        Color GRAY_TEXT     = new Color(0xDDDDDD);

        // Mapping role -> màu
        scheme
                // Cơ bản
                .map(ColorRole.PRIMARY, ACCENT_COFFEE)
                .map(ColorRole.ON_PRIMARY, GRAY_900)

                .map(ColorRole.SURFACE, GRAY_900)
                .map(ColorRole.ON_SURFACE, GRAY_TEXT)

                .map(ColorRole.SURFACE_VARIANT, GRAY_850)
                .map(ColorRole.ON_SURFACE_VARIANT, WHITE)

                // Sidebar
                .map(ColorRole.SIDEBAR_BG, GRAY_850)
                .map(ColorRole.SIDEBAR_TEXT, WHITE)
                .map(ColorRole.SIDEBAR_TEXT_INACTIVE, WHITE_WEAK)
                .map(ColorRole.SIDEBAR_ITEM_ACTIVE_BG, ACCENT_COFFEE)
                .map(ColorRole.SIDEBAR_ITEM_ACTIVE_FG, GRAY_900)

                .map(ColorRole.HEADER_GRADIENT_TOP, GRAY_800)
                .map(ColorRole.HEADER_GRADIENT_BOTTOM, GRAY_900)
                .map(ColorRole.HEADER_BOTTOM_BORDER, ACCENT_BLUE)

                // Tree / navigation
                .map(ColorRole.TREE_LINE, new Color(255, 255, 255, 40))
                .map(ColorRole.TREE_SELECTION_BG, ACCENT_COFFEE)
                .map(ColorRole.TREE_SELECTION_FG, GRAY_900)

                // Selection chung
                .map(ColorRole.SELECTION_BG, ACCENT_BLUE)
                .map(ColorRole.SELECTION_FG, WHITE)

                .map(ColorRole.BUTTON_ADD_BG,       new Color(0x007A60)) // Emerald (dịu)
                .map(ColorRole.BUTTON_EDIT_BG,      new Color(0x114A7A)) // Classic Blue (dịu)
                .map(ColorRole.BUTTON_DELETE_BG,    new Color(0xA0162A)) // True Red (dịu)
                .map(ColorRole.BUTTON_TEXT,         new Color(0xFAFAFA)); // trắng dịu


        Theme.LayoutMetrics layout = new Theme.LayoutMetrics(
                20,
                24,
                20,
                24,
                260,
                48,
                1000,
                600
        );

        Theme.Typography typography = new Theme.Typography(
                new Font("Segoe UI", Font.BOLD, 18),
                new Font("Segoe UI", Font.PLAIN, 14),
                new Font("Segoe UI", Font.PLAIN, 12),
                new Font("Segoe UI", Font.BOLD, 13)
        );


        return new Theme("Dark", scheme, layout, typography);
    }
}
