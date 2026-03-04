package poly.library.ui.core;

import poly.library.ui.theme.ColorRole;
import poly.library.ui.theme.Theme;
import poly.library.ui.theme.ThemeManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public abstract class AppButton extends JButton {

    private Color bgNormal;
    private Color bgHover;
    private Color bgPress;

    private Color fgNormal;
    private Color bgDisabled;
    private Color fgDisabled;

    protected AppButton(String text) {
        super(text);

        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false); // tự vẽ background
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setHorizontalAlignment(CENTER);

        setMargin(new Insets(0, 0, 0, 0));
        setIconTextGap(iconTextGap());
        setHorizontalTextPosition(SwingConstants.CENTER);
        setVerticalTextPosition(SwingConstants.CENTER);

        // Áp theme lần đầu
        applyTheme(ThemeManager.getTheme());

        // Tự update khi đổi theme
        ThemeManager.addChangeListener(() ->
                SwingUtilities.invokeLater(() -> applyTheme(ThemeManager.getTheme()))
        );

        // Hover / pressed chung
        addMouseListener(new MouseAdapter() {
            private boolean pressedInside = false;

            @Override
            public void mouseEntered(MouseEvent e) {
                if (!isEnabled()) return;
                if (bgHover != null) {
                    setBackground(bgHover);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (!isEnabled()) return;
                pressedInside = false;
                if (bgNormal != null) {
                    setBackground(bgNormal);
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (!isEnabled()) return;
                if (contains(e.getPoint())) {
                    pressedInside = true;
                    if (bgPress != null) {
                        setBackground(bgPress);
                    }
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!isEnabled()) return;
                if (contains(e.getPoint()) && pressedInside) {
                    if (bgHover != null) {
                        setBackground(bgHover);
                    }
                } else {
                    if (bgNormal != null) {
                        setBackground(bgNormal);
                    }
                }
                pressedInside = false;
            }
        });
    }

    // Subclass phải cung cấp role background chính
    protected abstract ColorRole backgroundRole();

    // Foreground mặc định: BUTTON_TEXT nếu có, hoặc ON_PRIMARY
    protected ColorRole foregroundRole() {
        return ColorRole.BUTTON_TEXT;
    }

    // Cho phép override padding / font nếu muốn
    protected Insets padding() {
        return new Insets(6, 14, 6, 14); // top, left, bottom, right
    }

    protected float fontSize() {
        return 13f;
    }

    protected int fontStyle() {
        return Font.BOLD;
    }

    // Bán kính bo góc
    protected int cornerRadius() {
        return 14;
    }

    // Mức lighten / darken cho hover / pressed
    protected float hoverLightenAmount() {
        return 0.08f;
    }

    protected float pressDarkenAmount() {
        return 0.12f;
    }

    // Khoảng cách icon - text (nếu có icon)
    protected int iconTextGap() {
        return 6;
    }

    protected void applyTheme(Theme theme) {
        Color bg = theme.colors().get(backgroundRole());

        Color fg;
        try {
            fg = theme.colors().get(foregroundRole());
        } catch (Exception ex) {
            // fallback
            fg = theme.colors().get(ColorRole.ON_PRIMARY);
        }

        this.bgNormal = bg;
        this.bgHover = lighten(bg, hoverLightenAmount());
        this.bgPress = darken(bg, pressDarkenAmount());
        this.fgNormal = fg;

        // Disabled màu hơi “mờ” hơn
        this.bgDisabled = desaturate(bg, 0.4f);
        this.fgDisabled = withAlpha(fg, 140);

        Font base = theme.typography().buttonFont != null
                ? theme.typography().buttonFont
                : (theme.typography().bodyFont != null ? theme.typography().bodyFont : getFont());

        setFont(base.deriveFont(fontStyle(), fontSize()));
        setBorder(new EmptyBorder(padding()));

        // Áp lại màu theo trạng thái hiện tại
        if (isEnabled()) {
            setBackground(bgNormal);
            setForeground(fgNormal);
        } else {
            applyDisabledColors();
        }
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (enabled) {
            if (bgNormal != null) {
                setBackground(bgNormal);
            }
            if (fgNormal != null) {
                setForeground(fgNormal);
            }
        } else {
            applyDisabledColors();
        }
        repaint();
    }

    private void applyDisabledColors() {
        if (bgDisabled != null) {
            setBackground(bgDisabled);
        }
        if (fgDisabled != null) {
            setForeground(fgDisabled);
        }
    }

    // ==== custom paint (rounded + focus ring) ====

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int arc = cornerRadius();

            // Background
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, w, h, arc, arc);

            // Focus ring mỏng nếu đang focus và enabled
            if (isFocusOwner() && isEnabled()) {
                Color focusColor = lighten(getBackground(), 0.25f);
                g2.setColor(focusColor);
                g2.setStroke(new BasicStroke(1.5f));
                int inset = 2;
                g2.drawRoundRect(inset, inset,
                        w - inset * 2 - 1,
                        h - inset * 2 - 1,
                        arc - 4, arc - 4);
            }
        } finally {
            g2.dispose();
        }

        // Vẽ text/icon
        super.paintComponent(g);
    }

    // ==== util màu ====

    private static Color lighten(Color c, float amount) {
        amount = clamp(amount);
        int r = c.getRed();
        int g = c.getGreen();
        int b = c.getBlue();
        int nr = (int) (r + (255 - r) * amount);
        int ng = (int) (g + (255 - g) * amount);
        int nb = (int) (b + (255 - b) * amount);
        return new Color(nr, ng, nb, c.getAlpha());
    }

    private static Color darken(Color c, float amount) {
        amount = clamp(amount);
        int r = c.getRed();
        int g = c.getGreen();
        int b = c.getBlue();
        int nr = (int) (r * (1 - amount));
        int ng = (int) (g * (1 - amount));
        int nb = (int) (b * (1 - amount));
        return new Color(nr, ng, nb, c.getAlpha());
    }

    // Desaturate đơn giản: kéo màu về xám dựa trên mức factor
    private static Color desaturate(Color c, float factor) {
        factor = clamp(factor);
        int r = c.getRed();
        int g = c.getGreen();
        int b = c.getBlue();
        int gray = (r + g + b) / 3;
        int nr = (int) (r * (1 - factor) + gray * factor);
        int ng = (int) (g * (1 - factor) + gray * factor);
        int nb = (int) (b * (1 - factor) + gray * factor);
        return new Color(nr, ng, nb, c.getAlpha());
    }

    private static Color withAlpha(Color c, int alpha) {
        alpha = Math.max(0, Math.min(alpha, 255));
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(v, 1f));
    }
}
