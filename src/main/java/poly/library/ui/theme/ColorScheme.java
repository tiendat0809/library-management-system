package poly.library.ui.theme;

import java.awt.Color;
import java.util.EnumMap;
import java.util.Map;

public final class ColorScheme {

    private final Map<ColorRole, Color> colors = new EnumMap<>(ColorRole.class);

    public ColorScheme map(ColorRole role, Color color) {
        colors.put(role, color);
        return this;
    }

    public Color get(ColorRole role) {
        Color c = colors.get(role);
        if (c == null) {
            throw new IllegalArgumentException("No color mapped for role: " + role);
        }
        return c;
    }
}
