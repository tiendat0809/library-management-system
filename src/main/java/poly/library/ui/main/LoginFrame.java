package poly.library.ui.main;

import poly.library.common.exception.AppException;
import poly.library.common.exception.AuthContext;
import poly.library.common.exception.RememberMeStore;
import poly.library.domain.entity.TaiKhoan;
import poly.library.service.impl.AuthService;
import poly.library.ui.core.PrimaryButton;
import poly.library.ui.core.SecondaryButton;
import poly.library.ui.theme.ColorRole;
import poly.library.ui.theme.Theme;
import poly.library.ui.theme.ThemeManager;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.util.Arrays;

public class LoginFrame extends JFrame {

    private final AuthService authService = new AuthService();

    private JTextField txtUsername;
    private JPasswordField txtPassword;

    private JLabel errorLabel;
    private JLabel statusLabel;

    private PrimaryButton btnLogin;
    private SecondaryButton btnExit;

    private JCheckBox chkRemember;

    private LoginWorker worker;

    public LoginFrame() {
        super("Đăng nhập – Thư viện POLY");
        initUI();
        pack();
        setLocationRelativeTo(null);
        setResizable(false);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }

    // =============== INIT UI ===============

    private void initUI() {
        Theme theme = ThemeManager.getTheme();

        // Root panel
        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(new EmptyBorder(16, 20, 16, 20));
        root.setBackground(theme.colors().get(ColorRole.SURFACE));
        setContentPane(root);

        // Panel ngoài để căn giữa card
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setOpaque(false);
        root.add(outer, BorderLayout.CENTER);

        // Card chính – custom bo góc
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

                    // Nền card
                    g2.setColor(theme.colors().get(ColorRole.SURFACE_VARIANT));
                    g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);

                    // Viền mỏng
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
        card.setPreferredSize(new Dimension(380, 313));

        GridBagConstraints gbcOuter = new GridBagConstraints();
        gbcOuter.gridx = 0;
        gbcOuter.gridy = 0;
        gbcOuter.fill = GridBagConstraints.NONE;
        gbcOuter.anchor = GridBagConstraints.CENTER;
        gbcOuter.weightx = 1;
        gbcOuter.weighty = 1;
        outer.add(card, gbcOuter);

        // ===== Header trong card =====
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 8, 0));

        JLabel logoLabel;
        try {
            ImageIcon icon = new ImageIcon(getClass().getResource("/icons/library.png"));
            Image scaled = icon.getImage().getScaledInstance(40, 40, Image.SCALE_SMOOTH);
            logoLabel = new JLabel(new ImageIcon(scaled));
        } catch (Exception ex) {
            logoLabel = new JLabel("📚");
            logoLabel.setFont(logoLabel.getFont().deriveFont(26f));
        }

        JLabel lbTitle = new JLabel("Thư viện POLY");
        lbTitle.setForeground(theme.colors().get(ColorRole.ON_SURFACE));
        lbTitle.setFont(theme.typography().titleFont.deriveFont(Font.BOLD, 19f));

        JLabel lbTagline = new JLabel("Sắp xếp tri thức – Gắn kết độc giả");
        lbTagline.setForeground(theme.colors().get(ColorRole.ON_SURFACE_VARIANT));
        lbTagline.setFont(theme.typography().bodyFont.deriveFont(Font.PLAIN, 12.5f));

        JPanel textBox = new JPanel();
        textBox.setOpaque(false);
        textBox.setLayout(new BoxLayout(textBox, BoxLayout.Y_AXIS));
        textBox.add(lbTitle);
        textBox.add(Box.createVerticalStrut(3));
        textBox.add(lbTagline);

        header.add(logoLabel, BorderLayout.WEST);
        header.add(textBox, BorderLayout.CENTER);

        card.add(header, BorderLayout.NORTH);

        // ===== Center: form =====
        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        card.add(center, BorderLayout.CENTER);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        // User
        JLabel lbUser = new JLabel("Tài khoản");
        lbUser.setForeground(theme.colors().get(ColorRole.ON_SURFACE));
        lbUser.setFont(theme.typography().bodyFont.deriveFont(Font.PLAIN, 13f));

        gbc.gridy = 0;
        gbc.insets = new Insets(4, 8, 2, 0);
        center.add(lbUser, gbc);

        txtUsername = new JTextField();
        styleTextField(txtUsername, theme);
        txtUsername.setPreferredSize(new Dimension(10, 32));

        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 8, 0);
        center.add(txtUsername, gbc);

        // Password
        JLabel lbPass = new JLabel("Mật khẩu");
        lbPass.setForeground(theme.colors().get(ColorRole.ON_SURFACE));
        lbPass.setFont(theme.typography().bodyFont.deriveFont(Font.PLAIN, 13f));

        gbc.gridy = 2;
        gbc.insets = new Insets(0, 8, 2, 0);
        center.add(lbPass, gbc);

        txtPassword = new JPasswordField();
        styleTextField(txtPassword, theme);
        txtPassword.setPreferredSize(new Dimension(10, 32));

        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 4, 0);
        center.add(txtPassword, gbc);

        // Row: Remember + Quên mật khẩu
        JPanel extraRow = new JPanel(new BorderLayout());
        extraRow.setOpaque(false);
        extraRow.setBorder(new EmptyBorder(4, 2, 0, 2));

        chkRemember = new JCheckBox("Ghi nhớ đăng nhập");
        chkRemember.setOpaque(false);
        chkRemember.setForeground(theme.colors().get(ColorRole.ON_SURFACE_VARIANT));
        chkRemember.setFont(theme.typography().captionFont.deriveFont(11.5f));

        JLabel lbForgot = new JLabel("<html><u>Quên mật khẩu?</u></html>");
        lbForgot.setForeground(theme.colors().get(ColorRole.PRIMARY));
        lbForgot.setFont(theme.typography().captionFont.deriveFont(11.5f));
        lbForgot.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        extraRow.add(chkRemember, BorderLayout.WEST);
        extraRow.add(lbForgot, BorderLayout.EAST);

        gbc.gridy = 4;
        gbc.insets = new Insets(4, 0, 0, 0);
        center.add(extraRow, gbc);

        // ===== South trong card: error + status + buttons =====
        JPanel south = new JPanel();
        south.setOpaque(false);
        south.setLayout(new BoxLayout(south, BoxLayout.Y_AXIS));
        south.setBorder(new EmptyBorder(8, 0, 0, 0));

        errorLabel = new JLabel(" ");
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        errorLabel.setForeground(theme.colors().get(ColorRole.BUTTON_DELETE_BG));
        errorLabel.setFont(theme.typography().captionFont.deriveFont(Font.PLAIN, 12f));

        statusLabel = new JLabel(" ");
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        statusLabel.setForeground(theme.colors().get(ColorRole.ON_SURFACE_VARIANT));
        statusLabel.setFont(theme.typography().captionFont.deriveFont(Font.PLAIN, 11f));

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonPanel.setOpaque(false);

        btnLogin = new PrimaryButton("Đăng nhập");
        btnExit  = new SecondaryButton("Thoát");

        btnLogin.addActionListener(e -> doLogin());
        btnExit.addActionListener(e -> System.exit(0));

        buttonPanel.add(btnExit);
        buttonPanel.add(btnLogin);

        south.add(errorLabel);
        south.add(Box.createVerticalStrut(2));
        south.add(statusLabel);
        south.add(Box.createVerticalStrut(8));
        south.add(buttonPanel);

        card.add(south, BorderLayout.SOUTH);

        // Load thông tin đã ghi nhớ (nếu có)
        loadRememberedLogin();

        // Default button = Enter -> Đăng nhập
        getRootPane().setDefaultButton(btnLogin);
    }

    // Style input
    private void styleTextField(JTextField field, Theme theme) {
        field.setOpaque(true);
        field.setBackground(theme.colors().get(ColorRole.SURFACE));
        field.setForeground(theme.colors().get(ColorRole.ON_SURFACE));
        field.setFont(theme.typography().bodyFont.deriveFont(13f));

        LineBorder line = new LineBorder(new Color(0, 0, 0, 40), 1, true);
        EmptyBorder inner = new EmptyBorder(6, 8, 6, 8);
        field.setBorder(new CompoundBorder(line, inner));
    }

    // =============== REMEMBER LOGIN ===============

    private void loadRememberedLogin() {
        String rememberedUser = RememberMeStore.getRememberedUsername();
        boolean remember = RememberMeStore.isRememberEnabled();

        chkRemember.setSelected(remember);

        if (remember && rememberedUser != null && !rememberedUser.isBlank()) {
            txtUsername.setText(rememberedUser);
            txtPassword.requestFocusInWindow();
        }
    }

    // =============== LOGIN LOGIC ===============

    private void doLogin() {
        if (worker != null && !worker.isDone()) {
            return; // đang xử lý, bỏ qua
        }

        clearError();

        String username = txtUsername.getText().trim();
        char[] password = txtPassword.getPassword();

        if (username.isEmpty() || password.length == 0) {
            showError("Vui lòng nhập đầy đủ tài khoản và mật khẩu.");
            Arrays.fill(password, '\0');
            return;
        }

        setControlsEnabled(false);
        statusLabel.setText("Đang kiểm tra thông tin đăng nhập...");

        worker = new LoginWorker(username, password);
        worker.execute();
    }

    private void setControlsEnabled(boolean enabled) {
        txtUsername.setEnabled(enabled);
        txtPassword.setEnabled(enabled);
        chkRemember.setEnabled(enabled);
        btnLogin.setEnabled(enabled);
        btnExit.setEnabled(enabled);
    }

    private void clearError() {
        errorLabel.setText(" ");
        statusLabel.setText(" ");
    }

    private void showError(String message) {
        errorLabel.setText(message);
    }

    /**
     * Sau khi Auth thành công:
     * - Hiện trạng thái
     * - Mở MainFrame (đã lazy-load bên trong)
     */


    // Bằng hàm mới:
    private void onLoginSuccess(String username) {
        statusLabel.setText("Đăng nhập thành công, đang mở màn hình chính...");
        setControlsEnabled(false);

        SwingUtilities.invokeLater(() -> {
            dispose();
            // Hiện LoadingFrame ở chế độ MAIN_UI,
            // tại đó sẽ chạy hiệu ứng loading rồi mở MainFrame
            LoadingFrame lf = new LoadingFrame(LoadingFrame.Mode.MAIN_UI);
            lf.setVisible(true);
        });
    }


    // =============== SWINGWORKER ===============

    private class LoginWorker extends SwingWorker<Boolean, Void> {
        private final String username;
        private final char[] password;

        private boolean authOk = false;
        private String errorMessage = null;

        LoginWorker(String username, char[] password) {
            this.username = username;
            this.password = password.clone();
        }

        @Override
        protected Boolean doInBackground() {
            try {
                // tạo cảm giác đang xử lý
                Thread.sleep(300);

                String rawPass = String.valueOf(password);
                TaiKhoan tk = authService.login(username, rawPass);

                // nếu không ném AppException -> đăng nhập thành công
                AuthContext.setCurrentAccount(tk);
                authOk = true;
                return true;

            } catch (AppException ex) {
                errorMessage = ex.getMessage();
                authOk = false;
                return false;
            } catch (Exception ex) {
                ex.printStackTrace();
                errorMessage = "Có lỗi hệ thống, vui lòng thử lại sau.";
                authOk = false;
                return false;
            } finally {
                Arrays.fill(password, '\0');  // xóa mật khẩu khỏi bộ nhớ
            }
        }

        @Override
        protected void done() {
            setControlsEnabled(true);
            statusLabel.setText(" ");

            try {
                boolean ok = get();
                if (ok && authOk) {
                    // lưu trạng thái ghi nhớ
                    RememberMeStore.save(username, chkRemember.isSelected());
                    // GỌI MỚI: truyền username vào
                    onLoginSuccess(username);
                } else {
                    if (errorMessage == null || errorMessage.isBlank()) {
                        errorMessage = "Tài khoản hoặc mật khẩu không đúng.";
                    }
                    showError(errorMessage);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
                showError("Đăng nhập thất bại, vui lòng thử lại sau.");
            }
        }

    }
}
