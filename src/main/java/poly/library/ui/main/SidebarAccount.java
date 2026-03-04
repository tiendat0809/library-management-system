package poly.library.ui.main;

import poly.library.ui.theme.ColorRole;
import poly.library.ui.theme.Theme;
import poly.library.ui.theme.ThemeManager;
import poly.library.ui.theme.Themes;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

public class SidebarAccount extends JPanel {

    public interface AccountHandler {
        void onShowProfile();
        void onChangePassword();
        void onLogout();
        void onCollapse();
    }

    private AccountHandler handler;
    private final JPanel menuPanel;
    private final List<JButton> menuButtons = new ArrayList<>();

    private final JLabel nameLabel;
    private final JLabel mailLabel;
    private final JButton collapseBtn;

    private boolean expanded = false;

    public SidebarAccount(String fullName, String email, Image avatarImg) {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        Theme theme = ThemeManager.getTheme();

        JLabel avatar = new JLabel(new AvatarIcon(34, makeInitials(fullName), avatarImg));
        nameLabel = new JLabel(fullName);
        mailLabel = new JLabel(email);

        // Font theo theme
        nameLabel.setFont(theme.typography().bodyFont.deriveFont(Font.BOLD, 13f));
        mailLabel.setFont(theme.typography().captionFont.deriveFont(Font.PLAIN, 11f));

        JPanel text = new JPanel(new GridLayout(2, 1, 0, 2));
        text.setOpaque(false);
        text.add(nameLabel);
        text.add(mailLabel);

        JPanel info = new JPanel(new BorderLayout(10, 0));
        info.setOpaque(false);
        info.add(avatar, BorderLayout.WEST);
        info.add(text, BorderLayout.CENTER);

        collapseBtn = new JButton("⟨");
        styleFlat(collapseBtn);
        collapseBtn.addActionListener(e -> {
            if (handler != null) handler.onCollapse();
        });

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(info, BorderLayout.CENTER);
        wrapper.add(collapseBtn, BorderLayout.EAST);
        add(wrapper, BorderLayout.CENTER);

        // Menu account
        menuPanel = new JPanel(new GridLayout(0, 1));
        menuPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Color.GRAY)); // màu sẽ chỉnh trong applyTheme
        addMenuItem("Thông tin cá nhân", e -> {
            if (handler != null) handler.onShowProfile();
        });
        addMenuItem("Đổi mật khẩu", e -> {
            if (handler != null) handler.onChangePassword();
        });
        addMenuItem("Đăng xuất", e -> {
            if (handler != null) handler.onLogout();
        });
        addMenuItem("Chế độ sáng / tối", e -> {
            Theme current = ThemeManager.getTheme();
            if ("Coffee".equals(current.getName())) {
                ThemeManager.setTheme(Themes.dark());
            } else {
                ThemeManager.setTheme(Themes.coffee());
            }
        });
        menuPanel.setVisible(false);
        add(menuPanel, BorderLayout.NORTH);

        // Toggle menu khi click
        MouseAdapter toggleMenu = new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { toggle(); }
        };
        wrapper.addMouseListener(toggleMenu);
        avatar.addMouseListener(toggleMenu);
        nameLabel.addMouseListener(toggleMenu);
        mailLabel.addMouseListener(toggleMenu);

        // Áp dụng theme lúc khởi tạo
        applyTheme();

        // Khi theme đổi -> cập nhật lại
        ThemeManager.addChangeListener(() ->
                SwingUtilities.invokeLater(this::applyTheme)
        );
    }

    private void addMenuItem(String text, java.awt.event.ActionListener action) {
        JButton btn = new JButton(text);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(true);

        btn.setBorder(BorderFactory.createEmptyBorder(8, 22, 8, 10));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setFont(btn.getFont().deriveFont(Font.PLAIN, 13f));

        // Hover/press dùng màu theo ThemeManager
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                Theme t = ThemeManager.getTheme();
                btn.setBackground(t.colors().get(ColorRole.SIDEBAR_ITEM_ACTIVE_BG));
            }
            @Override public void mouseExited(MouseEvent e) {
                Theme t = ThemeManager.getTheme();
                btn.setBackground(t.colors().get(ColorRole.SIDEBAR_BG));
            }
            @Override public void mousePressed(MouseEvent e) {
                Theme t = ThemeManager.getTheme();
                Color active = t.colors().get(ColorRole.SIDEBAR_ITEM_ACTIVE_BG);
                btn.setBackground(active.darker());
            }
            @Override public void mouseReleased(MouseEvent e) {
                Theme t = ThemeManager.getTheme();
                Color active = t.colors().get(ColorRole.SIDEBAR_ITEM_ACTIVE_BG);
                Color normalBg = t.colors().get(ColorRole.SIDEBAR_BG);

                if (btn.getBounds().contains(e.getPoint())) {
                    btn.setBackground(active);
                } else {
                    btn.setBackground(normalBg);
                }
            }
        });

        btn.addActionListener(action);
        menuPanel.add(btn);
        menuButtons.add(btn);
    }

    private void styleFlat(AbstractButton b) {
        Theme theme = ThemeManager.getTheme();
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setContentAreaFilled(false);
        b.setForeground(theme.colors().get(ColorRole.SIDEBAR_TEXT));
        b.setFont(b.getFont().deriveFont(Font.BOLD, 16f));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private void toggle() {
        expanded = !expanded;
        menuPanel.setVisible(expanded);
        revalidate();
        repaint();
    }

    private static String makeInitials(String name) {
        if (name == null || name.isBlank()) return "U";
        String[] parts = name.trim().split("\\s+");
        String a = parts[0].substring(0, 1);
        String b = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (a + b).toUpperCase();
    }

    public void setHandler(AccountHandler h) {
        this.handler = h;
    }

    // ===== ÁP DỤNG THEME =====
    private void applyTheme() {
        Theme theme = ThemeManager.getTheme();

        Color sidebarBg      = theme.colors().get(ColorRole.SIDEBAR_BG);
        Color sidebarText    = theme.colors().get(ColorRole.SIDEBAR_TEXT);
        Color sidebarTextSub = theme.colors().get(ColorRole.SIDEBAR_TEXT_INACTIVE);
        Color splitLine      = theme.colors().get(ColorRole.TREE_LINE);

        setBackground(sidebarBg);
        menuPanel.setBackground(sidebarBg);
        menuPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, splitLine));

        nameLabel.setForeground(sidebarText);
        mailLabel.setForeground(sidebarTextSub);

        // Cập nhật màu nút menu
        for (JButton btn : menuButtons) {
            btn.setBackground(sidebarBg);
            btn.setForeground(sidebarText);
        }

        // Nút collapse
        collapseBtn.setForeground(sidebarText);

        repaint();
    }
}
