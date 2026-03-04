package poly.library.ui.theme;

import java.awt.Font;

public final class Theme {

    private final ColorScheme colors;
    private final LayoutMetrics layout;
    private final Typography typography;
    private final String name;    // "Coffee", "Dark", ...

    public Theme(String name, ColorScheme colors, LayoutMetrics layout, Typography typography) {
        this.name = name;
        this.colors = colors;
        this.layout = layout;
        this.typography = typography;
    }

    public String getName() {
        return name;
    }

    public ColorScheme colors() {
        return colors;
    }

    public LayoutMetrics layout() {
        return layout;
    }

    public Typography typography() {
        return typography;
    }

    // ===== Layout / spacing / size =====
    public static final class LayoutMetrics {

        public final int contentPaddingTop;
        public final int contentPaddingLeft;
        public final int contentPaddingBottom;
        public final int contentPaddingRight;

        public final int sidebarWidth;
        public final int sidebarCollapsedWidth;

        public final int windowMinWidth;
        public final int windowMinHeight;

        public LayoutMetrics(
                int contentPaddingTop,
                int contentPaddingLeft,
                int contentPaddingBottom,
                int contentPaddingRight,
                int sidebarWidth,
                int sidebarCollapsedWidth,
                int windowMinWidth,
                int windowMinHeight
        ) {
            this.contentPaddingTop = contentPaddingTop;
            this.contentPaddingLeft = contentPaddingLeft;
            this.contentPaddingBottom = contentPaddingBottom;
            this.contentPaddingRight = contentPaddingRight;
            this.sidebarWidth = sidebarWidth;
            this.sidebarCollapsedWidth = sidebarCollapsedWidth;
            this.windowMinWidth = windowMinWidth;
            this.windowMinHeight = windowMinHeight;
        }
    }

    // ===== Typography =====
    public static final class Typography {

        public final Font titleFont;
        public final Font bodyFont;
        public final Font captionFont;
        public final Font buttonFont;

        public Typography(Font titleFont, Font bodyFont, Font captionFont, Font buttonFont) {
            this.titleFont = titleFont;
            this.bodyFont = bodyFont;
            this.captionFont = captionFont;
            this.buttonFont = buttonFont;
        }
    }

}
