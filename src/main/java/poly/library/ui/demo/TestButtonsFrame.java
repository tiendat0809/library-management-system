package poly.library.ui.demo;

import com.formdev.flatlaf.FlatLightLaf;
import poly.library.ui.core.AddButton;
import poly.library.ui.core.EditButton;
import poly.library.ui.core.DeleteButton;
import poly.library.ui.theme.ThemeManager;
import poly.library.ui.theme.Themes;

import javax.swing.*;
import java.awt.*;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class TestButtonsFrame extends JFrame {

    public TestButtonsFrame() {
        super("Test AppButton – CRUD + Theme");

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(520, 240);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(0, 16));

        // ===== Thanh trên: đổi theme =====
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));

        JButton btnLight = new JButton("Coffee (Light)");
        JButton btnDark  = new JButton("Dark");

        btnLight.addActionListener(e -> {
            ThemeManager.setTheme(Themes.coffee());
            SwingUtilities.updateComponentTreeUI(this);
        });

        btnDark.addActionListener(e -> {
            ThemeManager.setTheme(Themes.dark());
            SwingUtilities.updateComponentTreeUI(this);
        });

        topBar.add(new JLabel("Theme:"));
        topBar.add(btnLight);
        topBar.add(btnDark);

        add(topBar, BorderLayout.NORTH);

        // ===== Khu vực chính: các nút CRUD =====
        JPanel center = new JPanel();
        center.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);

        AddButton    btnAdd    = new AddButton("Thêm bản ghi");
        EditButton   btnEdit   = new EditButton("Sửa bản ghi");
        DeleteButton btnDelete = new DeleteButton("Xóa bản ghi");

        gbc.gridx = 0; gbc.gridy = 0;
        center.add(btnAdd, gbc);

        gbc.gridx = 1; gbc.gridy = 0;
        center.add(btnEdit, gbc);

        gbc.gridx = 2; gbc.gridy = 0;
        center.add(btnDelete, gbc);

        add(center, BorderLayout.CENTER);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FlatLightLaf.setup();
            class TestSqlServer {
                public static void main(String[] args) throws SQLException {
                    String url = "jdbc:sqlserver://localhost;databaseName=QL_ThuVien;encrypt=false;trustServerCertificate=true;";
                    String user = "sa";
                    String pass = "123";

                    try (Connection con = DriverManager.getConnection(url, user, pass)) {
                        System.out.println("Kết nối OK: " + con.getMetaData().getURL());
                    } catch (SQLException e) {
                        Connection con = null;
                        System.out.println("Kết nối OK:cc " + con.getMetaData().getURL());
                        e.printStackTrace();
                    }
                }
            }

            // theme mặc định khi mở form test
            ThemeManager.setTheme(Themes.coffee());
new TestSqlServer();
        });
    }
}
