package poly.library.ui.manager;

import javax.swing.*;
import java.awt.*;
import java.net.URL;

public class BannerPanel extends JPanel {
    private CardLayout cardLayout;
    private JPanel cards;

    // --- Color Scheme ---
    private static final Color PRIMARY_COLOR = new Color(41, 128, 185); // Blue
    private static final Color BG_COLOR = new Color(236, 240, 241); // Light Gray Background

    public BannerPanel() {
        setLayout(new BorderLayout(10, 10)); // Thêm khoảng cách
        setBackground(BG_COLOR);

        // CardLayout chứa các banner
        cardLayout = new CardLayout();
        cards = new JPanel(cardLayout);
        cards.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));

        // KHẮC PHỤC: Truyền đường dẫn tệp chính xác
        cards.add(createBanner("icons/banner1.jpg", Color.CYAN), "1");
        cards.add(createBanner("icons/banner4.png", Color.PINK), "2");
        cards.add(createBanner("icons/banner3.jpg", Color.ORANGE), "3");

        add(cards, BorderLayout.CENTER);

        // Panel chứa nút điều hướng
        JPanel btnPanel = new JPanel();
        btnPanel.setBackground(BG_COLOR);

        JButton prevBtn = createStyledButton("← TRƯỚC", PRIMARY_COLOR.darker(), PRIMARY_COLOR);
        JButton nextBtn = createStyledButton("TIẾP →", PRIMARY_COLOR.darker(), PRIMARY_COLOR);

        prevBtn.addActionListener(e -> cardLayout.previous(cards));
        nextBtn.addActionListener(e -> cardLayout.next(cards));

        btnPanel.add(prevBtn);
        btnPanel.add(nextBtn);

        add(btnPanel, BorderLayout.SOUTH);
    }

    /**
     * Phương thức tạo Panel Banner, cố gắng load ảnh từ classpath
     * và ghi log chi tiết nếu load thất bại.
     */
    private JPanel createBanner(String imagePath, Color color) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(color); // Màu nền mặc định

        // 1. Tải tài nguyên từ Classpath
        // Sử dụng getResource() để tìm tệp trong thư mục "resources" (Classpath)
        // Lưu ý: Đường dẫn phải khớp chính xác với structure: icons/tên_tệp
        URL imageUrl = getClass().getClassLoader().getResource(imagePath);

        if (imageUrl != null) {
            try {
                // 2. Load ảnh
                ImageIcon icon = new ImageIcon(imageUrl);
                Image img = icon.getImage();

                // 3. Co giãn ảnh cho phù hợp với kích thước Panel (ví dụ 700x250)
                int panelWidth = 1000;
                int panelHeight = 250;

                Image scaledImg = img.getScaledInstance(
                        panelWidth,
                        panelHeight,
                        Image.SCALE_SMOOTH);

                JLabel imageLabel = new JLabel(new ImageIcon(scaledImg));
                imageLabel.setHorizontalAlignment(SwingConstants.CENTER);

                panel.setPreferredSize(new Dimension(panelWidth, panelHeight));
                panel.add(imageLabel, BorderLayout.CENTER);

                // Ghi log thành công
                System.out.println("✅ Thành công: Load ảnh '" + imagePath + "' từ: " + imageUrl);

            } catch (Exception e) {
                // Ghi log lỗi nếu quá trình xử lý ảnh thất bại (ví dụ tệp bị hỏng)
                logError(imagePath, "Lỗi xử lý ảnh", e);
                // Thêm label cảnh báo
                panel.add(createErrorLabel("Lỗi xử lý tệp ảnh!"), BorderLayout.CENTER);
            }
        } else {
            // Ghi log lỗi nếu không tìm thấy tệp ảnh
            logError(imagePath, "Không tìm thấy tệp ảnh", null);
            // Thêm label cảnh báo
            panel.add(createErrorLabel("Không tìm thấy ảnh: " + imagePath), BorderLayout.CENTER);
        }

        // Đặt kích thước mặc định cho panel ngay cả khi load lỗi để không làm hỏng CardLayout
        if (panel.getPreferredSize() == null) {
            panel.setPreferredSize(new Dimension(1000, 250));
        }

        return panel;
    }

    /**
     * Phương thức ghi log lỗi chi tiết
     */
    private void logError(String imagePath, String message, Exception e) {
        System.err.println("❌ LỖI BANNER: " + message);
        System.err.println("   - Đường dẫn: " + imagePath);
        System.err.println("   - Vị trí Resource (Class): " + getClass().getName());
        if (e != null) {
            e.printStackTrace(System.err);
        }
    }

    /**
     * Helper tạo label cảnh báo lỗi
     */
    private JLabel createErrorLabel(String text) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setForeground(Color.RED.darker());
        label.setFont(new Font("Segoe UI", Font.BOLD, 14));
        return label;
    }

    /**
     * Helper tạo nút điều hướng
     */
    private JButton createStyledButton(String text, Color bgColor, Color hoverColor) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setForeground(Color.WHITE);
        button.setBackground(bgColor);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setPreferredSize(new Dimension(100, 35));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));

        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(hoverColor);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(bgColor);
            }
        });
        return button;
    }


    // Test standalone
    public static void main(String[] args) {
        // Đảm bảo rằng khi chạy main, thư mục "resources/icons" được đặt trong classpath.
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Home Banner");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.add(new BannerPanel());
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}