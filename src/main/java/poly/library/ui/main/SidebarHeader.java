package poly.library.ui.main;

import poly.library.ui.theme.ColorRole;
import poly.library.ui.theme.Theme;
import poly.library.ui.theme.ThemeManager;

import javax.swing.*;
import java.awt.*;

public class SidebarHeader extends JPanel {

    private final JLabel title;
    private final JLabel sub;

    public SidebarHeader(String appName, String slogan) {
        setLayout(new BorderLayout());
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 12, 14));

        ImageIcon img = new ImageIcon(
                getClass().getResource("/icons/library.png")
        );
        Image scaled = img.getImage().getScaledInstance(44, 44, Image.SCALE_SMOOTH);
        JLabel icon = new JLabel(new ImageIcon(scaled));

        // Tên + slogan (không fix màu bằng HTML nữa)
        title = new JLabel("<html><b>" + appName + "</b></html>");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));

        sub = new JLabel(slogan);
        sub.setFont(sub.getFont().deriveFont(Font.PLAIN, 12f));

        JPanel text = new JPanel(new GridLayout(2, 1, 0, 2));
        text.setOpaque(false);
        text.add(title);
        text.add(sub);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        left.add(icon);
        left.add(text);

        add(left, BorderLayout.CENTER);

        // Đường phân cách dưới
        JComponent sep = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Theme theme = ThemeManager.getTheme();
                g.setColor(theme.colors().get(ColorRole.HEADER_BOTTOM_BORDER));
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        sep.setPreferredSize(new Dimension(1, 1));
        add(sep, BorderLayout.SOUTH);

        // Áp dụng theme ban đầu
        applyTheme();

        // Khi theme đổi -> cập nhật lại màu
        ThemeManager.addChangeListener(() ->
                SwingUtilities.invokeLater(this::applyTheme)
        );
    }

    private void applyTheme() {
        Theme theme = ThemeManager.getTheme();
        // màu chữ chính / phụ
        title.setForeground(theme.colors().get(ColorRole.SIDEBAR_TEXT));
        sub.setForeground(theme.colors().get(ColorRole.SIDEBAR_TEXT_INACTIVE));
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        // Nền gradient riêng header để phân cấp với menu
        Theme theme = ThemeManager.getTheme();
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setPaint(new GradientPaint(
                    0, 0,
                    theme.colors().get(ColorRole.HEADER_GRADIENT_TOP),
                    0, getHeight(),
                    theme.colors().get(ColorRole.HEADER_GRADIENT_BOTTOM)
            ));
            g2.fillRect(0, 0, getWidth(), getHeight());
        } finally {
            g2.dispose();
        }
    }
}
