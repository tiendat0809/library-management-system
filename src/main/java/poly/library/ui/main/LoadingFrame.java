package poly.library.ui.main;

import com.formdev.flatlaf.FlatLightLaf;
import poly.library.dao.core.JdbcHelper;
import poly.library.ui.theme.ColorRole;
import poly.library.ui.theme.Theme;
import poly.library.ui.theme.ThemeManager;
import poly.library.ui.theme.Themes;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Form loading / khởi động ứng dụng:
 * - Logo + tên app + tagline
 * - JProgressBar + status label theo từng bước
 * - Dùng SwingWorker để init (không chặn UI)
 * - Nếu lỗi: hiện message + nút Thử lại / Thoát
 * - Khi xong: tùy chế độ:
 *      + STARTUP  -> mở LoginFrame
 *      + MAIN_UI  -> mở MainFrame
 */
public class LoadingFrame extends JFrame {

    public enum Mode {
        STARTUP,   // khởi động app, xong mở Login
        MAIN_UI    // sau login, xong mở MainFrame
    }

    private final Mode mode;

    private JLabel statusLabel;
    private JLabel errorLabel;

    private JProgressBar progressBar;
    private JPanel errorPanel;

    private JButton retryButton;
    private JButton exitButton;

    private LoaderWorker worker;

    // Mặc định: dùng cho khởi động app
    public LoadingFrame() {
        this(Mode.STARTUP);
    }

    public LoadingFrame(Mode mode) {
        super(mode == Mode.STARTUP
                ? "Đang khởi động – Thư viện POLY"
                : "Đang mở màn hình chính – Thư viện POLY");
        this.mode = mode;

        initUI();
        pack();                     // để layout tự tính, không méo
        setLocationRelativeTo(null);
        setResizable(false);
        startLoading();
    }

    // ================== INIT UI ==================

    private void initUI() {
        Theme theme = ThemeManager.getTheme();
        Theme.Typography typo = theme.typography();

        setDefaultCloseOperation(EXIT_ON_CLOSE);

        // Root
        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(new EmptyBorder(16, 20, 16, 20));
        root.setBackground(theme.colors().get(ColorRole.SURFACE));
        setContentPane(root);

        // Outer để căn card giữa
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setOpaque(false);
        root.add(outer, BorderLayout.CENTER);

        // Card chính – bo góc, viền mỏng
        JPanel card = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);

                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);

                    int w = getWidth();
                    int h = getHeight();
                    int arc = 18;

                    g2.setColor(theme.colors().get(ColorRole.SURFACE_VARIANT));
                    g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);

                    Color p = theme.colors().get(ColorRole.PRIMARY);
                    g2.setColor(new Color(p.getRed(), p.getGreen(), p.getBlue(), 60));
                    g2.setStroke(new BasicStroke(1.1f));
                    g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
                } finally {
                    g2.dispose();
                }
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(18, 22, 18, 22));
        card.setPreferredSize(new Dimension(460, 230));

        GridBagConstraints gbcOuter = new GridBagConstraints();
        gbcOuter.gridx = 0;
        gbcOuter.gridy = 0;
        gbcOuter.anchor = GridBagConstraints.CENTER;
        gbcOuter.fill = GridBagConstraints.NONE;
        gbcOuter.weightx = 1;
        gbcOuter.weighty = 1;
        outer.add(card, gbcOuter);

        // ===== Header: logo + tên app + tagline =====
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 8, 0));

        JLabel logoLabel;
        try {
            ImageIcon icon = new ImageIcon(
                    getClass().getResource("/icons/library.png")
            );
            Image scaled = icon.getImage().getScaledInstance(48, 48, Image.SCALE_SMOOTH);
            logoLabel = new JLabel(new ImageIcon(scaled));
        } catch (Exception ex) {
            logoLabel = new JLabel("📚");
            logoLabel.setFont(logoLabel.getFont().deriveFont(26f));
        }

        JLabel titleLabel = new JLabel("Thư viện POLY");
        titleLabel.setFont(typo.titleFont.deriveFont(Font.BOLD, 20f));
        titleLabel.setForeground(theme.colors().get(ColorRole.ON_SURFACE));

        JLabel taglineLabel = new JLabel(
                mode == Mode.STARTUP
                        ? "Sắp xếp tri thức – Gắn kết độc giả"
                        : "Đang chuẩn bị màn hình chính, vui lòng chờ..."
        );
        taglineLabel.setFont(typo.bodyFont.deriveFont(Font.PLAIN, 13f));
        taglineLabel.setForeground(theme.colors().get(ColorRole.ON_SURFACE_VARIANT));

        JPanel textBox = new JPanel();
        textBox.setOpaque(false);
        textBox.setLayout(new BoxLayout(textBox, BoxLayout.Y_AXIS));
        textBox.add(titleLabel);
        textBox.add(Box.createVerticalStrut(4));
        textBox.add(taglineLabel);

        header.add(logoLabel, BorderLayout.WEST);
        header.add(textBox, BorderLayout.CENTER);

        card.add(header, BorderLayout.NORTH);

        // ===== Center: progress + status =====
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setBorder(new EmptyBorder(8, 4, 4, 4));

        center.add(Box.createVerticalStrut(6));

        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setAlignmentX(Component.CENTER_ALIGNMENT);
        progressBar.setPreferredSize(new Dimension(360, 22));
        progressBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

        statusLabel = new JLabel(mode == Mode.STARTUP
                ? "Đang khởi động..."
                : "Đang chuẩn bị màn hình chính...");
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        statusLabel.setFont(typo.captionFont.deriveFont(Font.PLAIN, 12f));
        statusLabel.setForeground(theme.colors().get(ColorRole.ON_SURFACE_VARIANT));

        center.add(progressBar);
        center.add(Box.createVerticalStrut(10));
        center.add(statusLabel);
        center.add(Box.createVerticalGlue());

        card.add(center, BorderLayout.CENTER);

        // ===== South: error panel (ẩn khi bình thường) =====
        errorPanel = new JPanel();
        errorPanel.setOpaque(false);
        errorPanel.setLayout(new BoxLayout(errorPanel, BoxLayout.Y_AXIS));
        errorPanel.setBorder(new EmptyBorder(8, 0, 0, 0));

        JPanel errorBox = new JPanel(new BorderLayout(8, 0));
        errorBox.setOpaque(false);

        JLabel errorIcon = new JLabel(UIManager.getIcon("OptionPane.errorIcon"));

        errorLabel = new JLabel("Đã xảy ra lỗi khi xử lý.");
        errorLabel.setFont(typo.bodyFont.deriveFont(Font.PLAIN, 12f));
        errorLabel.setForeground(theme.colors().get(ColorRole.BUTTON_DELETE_BG));

        JPanel msgAndButtons = new JPanel();
        msgAndButtons.setOpaque(false);
        msgAndButtons.setLayout(new BoxLayout(msgAndButtons, BoxLayout.Y_AXIS));

        msgAndButtons.add(errorLabel);
        msgAndButtons.add(Box.createVerticalStrut(6));

        JPanel btnBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnBox.setOpaque(false);

        retryButton = createPrimaryButton("Thử lại");
        exitButton  = createDangerButton("Thoát");

        retryButton.addActionListener(e -> retry());
        exitButton.addActionListener(e -> System.exit(0));

        btnBox.add(retryButton);
        btnBox.add(exitButton);

        msgAndButtons.add(btnBox);

        errorBox.add(errorIcon, BorderLayout.WEST);
        errorBox.add(msgAndButtons, BorderLayout.CENTER);

        JPanel errorCard = new JPanel(new BorderLayout());
        errorCard.setOpaque(false);
        errorCard.setBorder(new CompoundBorder(
                new LineBorder(
                        new Color(
                                theme.colors().get(ColorRole.BUTTON_DELETE_BG).getRed(),
                                theme.colors().get(ColorRole.BUTTON_DELETE_BG).getGreen(),
                                theme.colors().get(ColorRole.BUTTON_DELETE_BG).getBlue(),
                                60
                        ),
                        1,
                        true
                ),
                new EmptyBorder(8, 10, 8, 10)
        ));
        errorCard.add(errorBox, BorderLayout.CENTER);

        errorPanel.add(errorCard);
        errorPanel.setVisible(false);

        card.add(errorPanel, BorderLayout.SOUTH);
    }

    // ===== Helper tạo nút primary =====
    private JButton createPrimaryButton(String text) {
        Theme theme = ThemeManager.getTheme();

        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setContentAreaFilled(true);
        b.setBorderPainted(false);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        b.setBackground(theme.colors().get(ColorRole.PRIMARY));
        b.setForeground(theme.colors().get(ColorRole.ON_PRIMARY));

        Font base = theme.typography().buttonFont != null
                ? theme.typography().buttonFont
                : theme.typography().bodyFont;
        b.setFont(base.deriveFont(Font.BOLD, 12f));
        b.setBorder(new EmptyBorder(6, 14, 6, 14));

        return b;
    }

    // ===== Helper tạo nút danger =====
    private JButton createDangerButton(String text) {
        Theme theme = ThemeManager.getTheme();

        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setContentAreaFilled(true);
        b.setBorderPainted(false);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        b.setBackground(theme.colors().get(ColorRole.BUTTON_DELETE_BG));
        b.setForeground(theme.colors().get(ColorRole.BUTTON_TEXT));

        Font base = theme.typography().buttonFont != null
                ? theme.typography().buttonFont
                : theme.typography().bodyFont;
        b.setFont(base.deriveFont(Font.BOLD, 12f));
        b.setBorder(new EmptyBorder(6, 14, 6, 14));

        return b;
    }

    // ================== LOGIC LOADING ==================

    private void startLoading() {
        clearError();
        worker = new LoaderWorker();

        worker.addPropertyChangeListener(evt -> {
            if ("progress".equals(evt.getPropertyName())) {
                int value = (Integer) evt.getNewValue();
                progressBar.setValue(value);
            }
        });

        worker.execute();
    }

    private void retry() {
        if (worker != null && !worker.isDone()) {
            worker.cancel(true);
        }
        startLoading();
    }

    private void showError(String message) {
        progressBar.setIndeterminate(false);
        progressBar.setValue(0);
        statusLabel.setText("Thao tác thất bại.");

        if (message != null && !message.isBlank()) {
            errorLabel.setText(message);
        } else {
            errorLabel.setText("Đã xảy ra lỗi. Vui lòng thử lại hoặc thoát.");
        }

        errorPanel.setVisible(true);
        revalidate();
        repaint();
    }

    private void clearError() {
        errorPanel.setVisible(false);
        statusLabel.setText(mode == Mode.STARTUP
                ? "Đang khởi động..."
                : "Đang chuẩn bị màn hình chính...");
        progressBar.setValue(0);
        progressBar.setIndeterminate(false);
    }

    private void openLogin() {
        SwingUtilities.invokeLater(() -> {
            dispose();
            new LoginFrame().setVisible(true);
        });
    }

    /**
     * Mở MainFrame:
     * - Trong lúc new MainFrame() (nặng) chạy trên EDT, LoadingFrame vẫn còn hiển thị
     * - Sau khi MainFrame setVisible xong mới dispose() LoadingFrame
     */
    private void openMain() {
        SwingUtilities.invokeLater(() -> {
            // Tạo MainFrame (có thể nặng)
            MainFrame main = new MainFrame();

            // Nếu muốn preload thêm bên trong MainFrame, có thể thêm 1 hàm warm-up tại đây

            main.setVisible(true);
            dispose();
        });
    }

    // ================== SWINGWORKER ==================

    private class LoaderWorker extends SwingWorker<Boolean, String> {

        private Exception error;

        @Override
        protected Boolean doInBackground() {
            try {
                if (mode == Mode.STARTUP) {
                    // ===== BƯỚC KHỞI ĐỘNG APP =====
                    if (isCancelled()) return false;
                    publish("Đang đọc cấu hình hệ thống...");
                    setProgress(10);
                    Thread.sleep(300);

                    if (isCancelled()) return false;
                    publish("Đang kết nối cơ sở dữ liệu...");
                    setProgress(40);

                    try (Connection con = JdbcHelper.getConnection()) {
                        // test kết nối
                    } catch (SQLException ex) {
                        throw new RuntimeException(": " + ex.getMessage(), ex);
                    }

                    if (isCancelled()) return false;
                    publish("Đang tải dữ liệu ban đầu...");
                    setProgress(70);
                    Thread.sleep(400);

                    if (isCancelled()) return false;
                    publish("Đang khởi tạo giao diện...");
                    setProgress(90);
                    Thread.sleep(300);

                    if (isCancelled()) return false;
                    publish("Hoàn tất. Chuẩn bị mở màn hình đăng nhập...");
                    setProgress(100);
                    Thread.sleep(200);

                    return true;
                } else {
                    // ===== BƯỚC MỞ MÀN HÌNH CHÍNH SAU LOGIN =====
                    if (isCancelled()) return false;
                    publish("Đang chuẩn bị màn hình chính...");
                    setProgress(25);
                    Thread.sleep(200);

                    if (isCancelled()) return false;
                    publish("Đang khởi tạo các chức năng quản lý...");
                    setProgress(65);
                    Thread.sleep(300);

                    if (isCancelled()) return false;
                    publish("Hoàn tất. Đang mở màn hình chính...");
                    setProgress(100);
                    Thread.sleep(200);

                    return true;
                }
            } catch (Exception ex) {
                this.error = ex;
                return false;
            }
        }

        @Override
        protected void process(List<String> chunks) {
            if (chunks == null || chunks.isEmpty()) return;
            String last = chunks.get(chunks.size() - 1);
            statusLabel.setText(last);
        }

        @Override
        protected void done() {
            if (isCancelled()) {
                showError("Đã hủy thao tác.");
                return;
            }

            try {
                boolean ok = get();
                if (ok) {
                    if (mode == Mode.STARTUP) {
                        openLogin();
                    } else {
                        openMain();
                    }
                } else {
                    showError(error != null
                            ? "Lỗi: " + error.getMessage()
                            : "Thao tác thất bại. Vui lòng thử lại.");
                }
            } catch (Exception ex) {
                showError("Lỗi không mong muốn: " + ex.getMessage());
            }
        }
    }

    // ================== MAIN DEMO ==================

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FlatLightLaf.setup();
            ThemeManager.setTheme(Themes.coffee());
            new LoadingFrame().setVisible(true); // STARTUP
        });
    }
}
