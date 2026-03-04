package poly.library.ui.main;

import com.formdev.flatlaf.FlatLightLaf;
import poly.library.common.constant.RoleConstant;
import poly.library.common.exception.AuthContext;
import poly.library.domain.entity.NhanVien;
import poly.library.domain.entity.TaiKhoan;
import poly.library.ui.manager.*;

import poly.library.ui.report.*;

import poly.library.ui.theme.ColorRole;
import poly.library.ui.theme.Theme;
import poly.library.ui.theme.ThemeManager;
import poly.library.ui.theme.Themes;

import javax.swing.*;
import javax.swing.tree.DefaultTreeModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Supplier;

public class MainFrame extends JFrame {

    // ===== FIELDS =====
    private final ContentRouter router = new ContentRouter();

    private JSplitPane split;
    private JPanel leftCards;          // CardLayout: "full" / "collapsed"
    private JPanel leftFull;           // sidebar đầy đủ
    private JPanel leftCollapsed;      // rail thu gọn
    private JScrollPane menuScroll;    // scroll chứa tree
    private JPanel contentPanel;       // panel nội dung (do router quản lý)

    private int rememberedWidth;       // nhớ bề rộng sidebar khi thu gọn

    public MainFrame() {
        super("QL Thư Viện – Menu Chính");

        Theme theme = ThemeManager.getTheme();
        this.rememberedWidth = theme.layout().sidebarWidth;

        initFrameProperties(theme);
        initGlobalUI(theme);
        initSplitPane();
        buildLeftPanels(theme);
        buildContentPanel(theme);
        registerScreens(); // bây giờ chỉ register LazyPanel nhẹ

        router.show("home"); // mở mặc định trang chủ

        // Đặt vị trí divider theo rememberedWidth
        SwingUtilities.invokeLater(() ->
                split.setDividerLocation(rememberedWidth)
        );

        // Áp dụng theme hiện tại
        applyTheme();

        // Khi theme đổi (Coffee <-> Dark...), UI tự cập nhật
        ThemeManager.addChangeListener(() ->
                SwingUtilities.invokeLater(() -> {
                    applyTheme();
                    SwingUtilities.updateComponentTreeUI(this);
                })
        );

        UiZoom.install(this);
    }

    // ================== QUYỀN TRUY CẬP ==================

    /**
     * Kiểm tra quyền truy cập theo route:
     * home, accounts, books, searchBooks, readermanager, readers, borrow, authors, reports
     */
    private boolean canAccess(String route) {
        TaiKhoan tk = AuthContext.getCurrentAccount();
        if (tk == null || tk.getRole() == null) {
            return false;
        }

        String role = tk.getRole().toUpperCase();

        // ADMIN: full quyền
        if (RoleConstant.ADMIN.equals(role)) {
            return true;
        }

        // THUTHU: chỉ được mượn - trả, tra cứu sách, quản lý độc giả + thẻ (+ home)
        if (RoleConstant.THUTHU.equals(role)) {
            return switch (route) {
                case "home",
                     "borrow",
                     "searchBooks",
                     "readermanager",
                     "readers" -> true;
                default -> false;
            };
        }

        // Role lạ thì chặn hết
        return false;
    }

    // ================== INIT ==================

    private void initFrameProperties(Theme theme) {
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        setMinimumSize(
                new Dimension(
                        theme.layout().windowMinWidth,
                        theme.layout().windowMinHeight
                )
        );
        setLayout(new BorderLayout());
    }

    private void initGlobalUI(Theme theme) {
        Color arrowColor = theme.colors().get(ColorRole.SIDEBAR_TEXT);

        UIManager.put("Tree.expandedIcon",
                new ArrowIcon(ArrowIcon.Dir.DOWN, 10, arrowColor));
        UIManager.put("Tree.collapsedIcon",
                new ArrowIcon(ArrowIcon.Dir.RIGHT, 10, arrowColor));
        UIManager.put("Tree.leafIcon", null);
        UIManager.put("Tree.openIcon", null);
        UIManager.put("Tree.closedIcon", null);
    }

    private void initSplitPane() {
        split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setResizeWeight(0);
        split.setEnabled(false);
        split.setDividerSize(0); // ẩn divider
        split.setOneTouchExpandable(false);
        split.setFocusable(false);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setOpaque(false);
        split.setBackground(new Color(0, 0, 0, 0));

        add(split, BorderLayout.CENTER);
    }

    // ================== SIDEBAR ==================

    private void buildLeftPanels(Theme theme) {
        leftCards = new JPanel(new CardLayout());

        SidebarTree tree = buildTree();
        menuScroll = new JScrollPane(tree);
        menuScroll.setBorder(BorderFactory.createEmptyBorder());
        menuScroll.getVerticalScrollBar().setUnitIncrement(16);

        SidebarHeader header = new SidebarHeader(
                "Thư viện POLY",
                "Sắp xếp tri thức – Gắn kết độc giả"
        );

        SidebarAccount account = buildSidebarAccount();

        leftFull = new JPanel(new BorderLayout());
        leftFull.add(header, BorderLayout.NORTH);
        leftFull.add(menuScroll, BorderLayout.CENTER);
        leftFull.add(account, BorderLayout.SOUTH);
        leftFull.setPreferredSize(
                new Dimension(theme.layout().sidebarWidth, 600)
        );
        leftFull.setMinimumSize(new Dimension(280, 0));

        // Khi click node -> kiểm tra quyền rồi mới show
        tree.addActionListener(e -> {
            String route = e.getActionCommand();
            if (canAccess(route)) {
                router.show(route);
            } else {
                JOptionPane.showMessageDialog(
                        MainFrame.this,
                        "Bạn không có quyền truy cập chức năng này.",
                        "Không đủ quyền",
                        JOptionPane.WARNING_MESSAGE
                );
            }
        });
        expandAllTreeRows(tree);

        // Rail thu gọn
        leftCollapsed = buildCollapsedRail(theme);

        // Card: "full" / "collapsed"
        leftCards.add(leftFull, "full");
        leftCards.add(leftCollapsed, "collapsed");
        showLeft("full");

        split.setLeftComponent(leftCards);
    }

    private SidebarAccount buildSidebarAccount() {
        // Lấy user hiện tại từ AuthContext
        TaiKhoan tk = AuthContext.getCurrentAccount();

        String fullName = "Người dùng";
        String email = "no-email@example.com";

        if (tk != null) {
            NhanVien nv = tk.getNhanVien();
            if (nv != null) {
                if (nv.getHoTen() != null && !nv.getHoTen().isBlank()) {
                    fullName = nv.getHoTen();
                } else if (tk.getUsername() != null) {
                    fullName = tk.getUsername();
                }

                if (nv.getEmail() != null && !nv.getEmail().isBlank()) {
                    email = nv.getEmail();
                } else if (tk.getUsername() != null) {
                    email = tk.getUsername() + "@example.com";
                }
            } else {
                // fallback: chỉ có username
                if (tk.getUsername() != null && !tk.getUsername().isBlank()) {
                    fullName = tk.getUsername();
                    email = tk.getUsername() + "@example.com";
                }
            }
        }

        SidebarAccount account = new SidebarAccount(fullName, email, null);

        account.setHandler(new SidebarAccount.AccountHandler() {
            @Override
            public void onShowProfile() {
                JOptionPane.showMessageDialog(MainFrame.this, "Mở hồ sơ cá nhân");
            }

            @Override
            public void onChangePassword() {
                JOptionPane.showMessageDialog(MainFrame.this, "Đổi mật khẩu");
            }

            @Override
            public void onLogout() {
                // Đăng xuất thật luôn cho đẹp
                AuthContext.clear();
                dispose();                         // đóng MainFrame
                new LoginFrame().setVisible(true); // quay về màn login
            }

            @Override
            public void onCollapse() {
                collapseSidebar();
            }
        });

        return account;
    }

    private JPanel buildCollapsedRail(Theme theme) {
        JPanel rail = new JPanel();
        rail.setLayout(new BoxLayout(rail, BoxLayout.Y_AXIS));
        rail.setPreferredSize(
                new Dimension(theme.layout().sidebarCollapsedWidth, 600)
        );
        rail.setMinimumSize(
                new Dimension(theme.layout().sidebarCollapsedWidth, 0)
        );

        JButton menuButton = new JButton("☰");
        styleRailButton(menuButton);
        menuButton.setToolTipText("Mở menu");
        menuButton.addActionListener(e -> expandSidebar());

        JLabel railAvatar = new JLabel(new AvatarIcon(28, "NA"));
        railAvatar.setAlignmentX(Component.CENTER_ALIGNMENT);
        railAvatar.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        railAvatar.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                expandSidebar();
            }
        });

        rail.add(Box.createVerticalStrut(8));
        rail.add(menuButton);
        rail.add(Box.createVerticalGlue());
        rail.add(railAvatar);
        rail.add(Box.createVerticalStrut(8));

        return rail;
    }

    private void styleRailButton(AbstractButton b) {
        Theme theme = ThemeManager.getTheme();
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setContentAreaFilled(false);
        b.setForeground(theme.colors().get(ColorRole.SIDEBAR_TEXT));
        b.setFont(b.getFont().deriveFont(Font.BOLD, 18f));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private void showLeft(String key) {
        CardLayout cl = (CardLayout) leftCards.getLayout();
        cl.show(leftCards, key);
    }

    private void collapseSidebar() {
        int w = leftFull.getWidth();
        rememberedWidth = (w > 0) ? w : rememberedWidth;
        showLeft("collapsed");

        Theme theme = ThemeManager.getTheme();
        int railWidth = theme.layout().sidebarCollapsedWidth;

        SwingUtilities.invokeLater(() ->
                split.setDividerLocation(railWidth)
        );
    }

    private void expandSidebar() {
        showLeft("full");
        SwingUtilities.invokeLater(() ->
                split.setDividerLocation(rememberedWidth)
        );
    }

    private SidebarTree buildTree() {
        NavNode root = new NavNode("ROOT", "ROOT");

        // Nhóm "Quản lý"
        NavNode manage = new NavNode("MAN", "Quản lý");
        if (canAccess("accounts")) {
            manage.add(new NavNode("ACCOUNTS", "Tài khoản", "accounts"));
        }
        if (manage.getChildCount() > 0) {
            root.add(manage);
        }

        // Nhóm "Thư viện"
        NavNode library = new NavNode("LIB", "Thư viện");

        // Quản lý sách (chỉ ADMIN mới được vì THUTHU không có quyền "books")
        if (canAccess("books")) {
            library.add(new NavNode("BOOK_TITLES", "Quản lý sách", "books"));
        }

        // Tra cứu sách (ADMIN + THUTHU)
        if (canAccess("searchBooks")) {
            library.add(new NavNode("BOOK_SEARCH", "Quản lý mượn trả", "searchBooks"));
            library.add(new NavNode("BOOK_READER_MNG", "Quản lý độc giả", "readermanager"));
        }
        if (library.getChildCount() > 0) {
            root.add(library);
        }

        // Nhóm "Mượn - trả" (ADMIN + THUTHU đều có quyền "borrow")
        if (canAccess("borrow")) {
            NavNode loans = new NavNode("LOAN", "Mượn - trả");
            loans.add(new NavNode("READERS", "Đăng ký độc giả", "readers"));
            loans.add(new NavNode("BORROW_SLIP", "Đăng ký mượn - trả", "borrow"));
            root.add(loans);
        }

        // Nhóm "Báo cáo" (hiện chỉ ADMIN – vì THUTHU không có quyền "reports")
        if (canAccess("reports")) {
            NavNode report = new NavNode("REP", "Báo cáo");
            report.add(new NavNode("REPORT_LOANS", "Độc giả & thẻ", "reportReaderCardStats"));
            report.add(new NavNode("REPORT_REVENUE", "Sách & kho", "reportBookStockStats"));
            report.add(new NavNode("REPORT_FINE", "Mượn–trả & lưu thông", "reportLoanTrafficStats"));
            report.add(new NavNode("REPORT_INCOME", "Phạt & Thu nhập", "reportFineRevenueStats"));
            root.add(report);
        }

        DefaultTreeModel model = new DefaultTreeModel(root);
        return new SidebarTree(model);
    }

    private void expandAllTreeRows(SidebarTree tree) {
        for (int i = 0; i < tree.getRowCount(); i++) {
            tree.expandRow(i);
        }
        SwingUtilities.invokeLater(() -> {
            for (int i = 0; i < tree.getRowCount(); i++) {
                tree.expandRow(i);
            }
        });
    }

    // ================== CONTENT ==================

    private void buildContentPanel(Theme theme) {
        contentPanel = router.getContentPanel();
        contentPanel.setBorder(
                BorderFactory.createEmptyBorder(
                        theme.layout().contentPaddingTop,
                        theme.layout().contentPaddingLeft,
                        theme.layout().contentPaddingBottom,
                        theme.layout().contentPaddingRight
                )
        );
        contentPanel.setMinimumSize(new Dimension(360, 0));

        split.setRightComponent(contentPanel);
    }

    /**
     * Panel lười khởi tạo:
     * - Khi register, chỉ đưa vào router 1 container rỗng.
     * - Khi lần đầu được hiển thị (addNotify), mới tạo panel thật.
     */
    private static class LazyPanel extends JPanel {
        private final Supplier<JComponent> factory;
        private boolean created = false;

        LazyPanel(Supplier<JComponent> factory) {
            super(new BorderLayout());
            this.factory = factory;
        }

        @Override
        public void addNotify() {
            super.addNotify();
            if (!created) {
                created = true;
                JComponent real = factory.get();
                this.add(real, BorderLayout.CENTER);
                revalidate();
                repaint();
            }
        }
    }

    private void registerScreens() {
        router.register("home",        new LazyPanel(BannerPanel::new));
        router.register("accounts",    new LazyPanel(EmployeeAccountPanel::new));
        router.register("books",       new LazyPanel(BookManagerPanel::new));
        router.register("searchBooks", new LazyPanel(AdminLoanPanel::new));
        router.register("readermanager", new LazyPanel(AdminCardPanel::new));
        router.register("borrow",      new LazyPanel(BorrowReturnPanel::new));
        router.register("authors",     new LazyPanel(TheLoaiManagerPanel::new));
        router.register("readers",     new LazyPanel(ReaderCardPanel::new));
        router.register("reportReaderCardStats", new LazyPanel(ReaderCardStatsPanel::new));
        router.register("reportBookStockStats",  new LazyPanel(BookStockStatsPanel::new));
        router.register("reportLoanTrafficStats", new LazyPanel(LoanTrafficStatsPanel::new));
        router.register("reportFineRevenueStats", new LazyPanel(FineRevenueStatsPanel::new));
    }

    private JPanel simplePanel(String text) {
        JPanel p = new JPanel(new GridBagLayout());
        JLabel lb = new JLabel(text);
        Theme theme = ThemeManager.getTheme();
        lb.setFont(theme.typography().titleFont);
        p.add(lb, new GridBagConstraints());
        return p;
    }

    // ================== THEME APPLY ==================

    private void applyTheme() {
        Theme theme = ThemeManager.getTheme();

        // Frame
        getContentPane().setBackground(theme.colors().get(ColorRole.SURFACE));

        // Sidebar panels
        if (leftFull != null) {
            leftFull.setBackground(theme.colors().get(ColorRole.SIDEBAR_BG));
        }
        if (leftCollapsed != null) {
            leftCollapsed.setBackground(theme.colors().get(ColorRole.SIDEBAR_BG));
        }
        if (menuScroll != null) {
            menuScroll.getViewport().setBackground(
                    theme.colors().get(ColorRole.SIDEBAR_BG)
            );
        }

        // Content
        if (contentPanel != null) {
            contentPanel.setBackground(
                    theme.colors().get(ColorRole.SURFACE)
            );
            contentPanel.setBorder(
                    BorderFactory.createEmptyBorder(
                            theme.layout().contentPaddingTop,
                            theme.layout().contentPaddingLeft,
                            theme.layout().contentPaddingBottom,
                            theme.layout().contentPaddingRight
                    )
            );
        }

        // Cập nhật icon tree theo theme mới
        Color arrowColor = theme.colors().get(ColorRole.SIDEBAR_TEXT);
        UIManager.put("Tree.expandedIcon",
                new ArrowIcon(ArrowIcon.Dir.DOWN, 10, arrowColor));
        UIManager.put("Tree.collapsedIcon",
                new ArrowIcon(ArrowIcon.Dir.RIGHT, 10, arrowColor));
    }

    // ================== MAIN ==================

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FlatLightLaf.setup();

            // Theme mặc định khi khởi động
            ThemeManager.setTheme(Themes.coffee());
            // Nếu muốn thử Dark:
            // ThemeManager.setTheme(Themes.dark());

            new MainFrame().setVisible(true);
        });
    }
}
