package poly.library.ui.report;

import poly.library.dao.core.JdbcHelper;
import poly.library.ui.core.PrimaryButton;
import poly.library.ui.core.SecondaryButton;
import poly.library.ui.theme.ColorRole;
import poly.library.ui.theme.Theme;
import poly.library.ui.theme.ThemeManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Panel "Thống kê Độc giả & Thẻ" cho ADMIN.
 *
 * - Thanh filter chung (trên cùng): dateFrom, dateTo, cboKieuNgay, cboTrangThaiThe, Apply/Reset.
 * - Trái: Dashboard nhanh (tổng số độc giả, phân trạng thái, thẻ mới trong khoảng, gia hạn trong khoảng).
 * - Phải: Tab chi tiết
 *   + Tab 1: Tổng quan độc giả & thẻ (bảng tổng quan + bảng đăng ký mới theo tháng).
 *   + Tab 2: Thẻ sắp hết hạn / đã hết hạn (danh sách để xử lý).
 *   + Tab 3: Thu phí thẻ (làm mới / gia hạn / cấp lại).
 *
 * Chỉ dùng các bảng:
 *  - DocGia
 *  - PhieuThu
 *  - CT_PhieuThu
 *  - ThamSoThuPhi (nếu cần sau này)
 */
public class ReaderCardStatsPanel extends JPanel {

    // ====================== CONSTANTS =======================

    private static final String DATE_FORMAT = "yyyy-MM-dd";

    private static final String STATUS_HOAT_DONG = "HOAT_DONG";
    private static final String STATUS_HET_HAN   = "HET_HAN";
    private static final String STATUS_KHOA      = "KHOA";

    // Loại thu phí thẻ
    private static final String LOAI_LE_PHI_THE  = "LE_PHI_THE";
    private static final String LOAI_GIA_HAN_THE = "GIA_HAN_THE";
    private static final String LOAI_CAP_LAI_THE = "CAP_LAI_THE";

    private enum DateFilterType {
        DANG_KY,
        HET_HAN,
        THU_PHI_THE
    }

    private final LocalDate today = LocalDate.now();
    private final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern(DATE_FORMAT);

    // =================== FILTER / COMMON STATE ==============

    private JTextField txtDateFrom;
    private JTextField txtDateTo;
    private JComboBox<String> cboKieuNgay;     // Đăng ký / Hết hạn / Thu phí thẻ
    private JComboBox<String> cboTrangThaiThe; // Tất cả / HOAT_DONG / HET_HAN / KHOA
    private JButton btnApplyFilter;
    private JButton btnResetFilter;

    private LocalDate filterFrom = null;
    private LocalDate filterTo   = null;

    // =================== DASHBOARD (LEFT) ===================

    private JLabel lblTotalReaders;
    private JLabel lblTotalActive;
    private JLabel lblTotalExpired;
    private JLabel lblTotalLocked;
    private JLabel lblNewInRange;
    private JLabel lblRenewInRange;

    // =================== TABS (RIGHT) =======================

    private JTabbedPane tabMain;

    // Tab 1 – Tổng quan
    private JTable tblDocGiaSummary;
    private DefaultTableModel modelDocGiaSummary;
    private JTable tblRegisterMonthly;
    private DefaultTableModel modelRegisterMonthly;

    // Tab 2 – Sắp hết hạn / đã hết hạn
    private JSpinner spnSoNgay;
    private JComboBox<String> cboLoaiDanhSach;  // Sắp hết hạn / Đã hết hạn
    private JTable tblExpireList;
    private DefaultTableModel modelExpireList;

    // Tab 3 – Thu phí thẻ
    private JComboBox<String> cboLoaiPhi;
    private JTable tblCardFeeSummary;
    private DefaultTableModel modelCardFeeSummary;
    private JTable tblCardFeeDetail;
    private DefaultTableModel modelCardFeeDetail;
    private JLabel lblTongThuThe;

    // ========================================================
    // CONSTRUCTOR
    // ========================================================

    public ReaderCardStatsPanel() {
        initUI();
        initKeyBindings();
        initDefaultDateRange();
        applyCommonFilter();
    }

    // ========================================================
    // INIT UI
    // ========================================================

    private void initUI() {
        Theme theme = ThemeManager.getTheme();

        setLayout(new BorderLayout(8, 8));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        setOpaque(true);
        setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));

        add(buildFilterBar(), BorderLayout.NORTH);
        add(buildMainBody(), BorderLayout.CENTER);
    }

    private JComponent buildFilterBar() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createTitledBorder("Bộ lọc chung"));

        txtDateFrom = new JTextField(10);
        txtDateTo   = new JTextField(10);

        cboKieuNgay = new JComboBox<>(new String[]{
                "Đăng ký",
                "Hết hạn",
                "Thu phí thẻ"
        });

        cboTrangThaiThe = new JComboBox<>(new String[]{
                "Tất cả",
                STATUS_HOAT_DONG,
                STATUS_HET_HAN,
                STATUS_KHOA
        });

        btnApplyFilter = new PrimaryButton("Áp dụng lọc");
        btnResetFilter = new SecondaryButton("Xóa lọc");

        JLabel lblFrom      = new JLabel("Từ ngày (" + DATE_FORMAT + "):");
        JLabel lblTo        = new JLabel("Đến ngày:");
        JLabel lblKieu      = new JLabel("Theo ngày:");
        JLabel lblTrangThai = new JLabel("Trạng thái thẻ:");

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill   = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        int col = 0;

        // From
        gbc.gridx = col++; gbc.gridy = 0; gbc.weightx = 0;
        panel.add(lblFrom, gbc);
        gbc.gridx = col++; gbc.gridy = 0; gbc.weightx = 0.2;
        panel.add(txtDateFrom, gbc);

        // To
        gbc.gridx = col++; gbc.gridy = 0; gbc.weightx = 0;
        panel.add(lblTo, gbc);
        gbc.gridx = col++; gbc.gridy = 0; gbc.weightx = 0.2;
        panel.add(txtDateTo, gbc);

        // Kiểu ngày
        gbc.gridx = col++; gbc.gridy = 0; gbc.weightx = 0;
        panel.add(lblKieu, gbc);
        gbc.gridx = col++; gbc.gridy = 0; gbc.weightx = 0.2;
        panel.add(cboKieuNgay, gbc);

        // Trạng thái thẻ
        gbc.gridx = col++; gbc.gridy = 0; gbc.weightx = 0;
        panel.add(lblTrangThai, gbc);
        gbc.gridx = col++; gbc.gridy = 0; gbc.weightx = 0.2;
        panel.add(cboTrangThaiThe, gbc);

        // Buttons
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        btnPanel.setOpaque(false);
        btnPanel.add(btnResetFilter);
        btnPanel.add(btnApplyFilter);

        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = col; gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(btnPanel, gbc);

        btnApplyFilter.addActionListener(e -> applyCommonFilter());
        btnResetFilter.addActionListener(e -> resetCommonFilter());


        return panel;
    }
    /** Đặt sẵn khoảng ngày mặc định: từ đầu tháng hiện tại đến hôm nay. */
    private void initDefaultDateRange() {
        LocalDate firstDay = today.withDayOfMonth(1);
        LocalDate now      = today;

        filterFrom = firstDay;
        filterTo   = now;

        txtDateFrom.setText(firstDay.format(DATE_FMT));
        txtDateTo.setText(now.format(DATE_FMT));
    }

    private JComponent buildMainBody() {
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setResizeWeight(0.28);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setLeftComponent(buildDashboardPanel());
        split.setRightComponent(buildTabs());
        return split;
    }

    private JComponent buildDashboardPanel() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        JPanel boxTotal = createDashboardBox("Tổng số độc giả");
        lblTotalReaders = createDashboardValueLabel();
        boxTotal.add(lblTotalReaders);

        JPanel boxStatus = createDashboardBox("Theo trạng thái thẻ");
        lblTotalActive  = createDashboardValueLabel();
        lblTotalExpired = createDashboardValueLabel();
        lblTotalLocked  = createDashboardValueLabel();
        boxStatus.add(new JLabel("HOAT_DONG:"));
        boxStatus.add(lblTotalActive);
        boxStatus.add(new JLabel("HET_HAN:"));
        boxStatus.add(lblTotalExpired);
        boxStatus.add(new JLabel("KHOA:"));
        boxStatus.add(lblTotalLocked);

        JPanel boxNew = createDashboardBox("Thẻ mới trong khoảng filter (NgayDangKy)");
        lblNewInRange = createDashboardValueLabel();
        boxNew.add(lblNewInRange);

        JPanel boxRenew = createDashboardBox("Gia hạn thẻ trong khoảng filter (LoaiThu = GIA_HAN_THE)");
        lblRenewInRange = createDashboardValueLabel();
        boxRenew.add(lblRenewInRange);

        root.add(boxTotal);
        root.add(Box.createVerticalStrut(6));
        root.add(boxStatus);
        root.add(Box.createVerticalStrut(6));
        root.add(boxNew);
        root.add(Box.createVerticalStrut(6));
        root.add(boxRenew);
        root.add(Box.createVerticalGlue());

        return root;
    }

    private JPanel createDashboardBox(String title) {
        Theme theme = ThemeManager.getTheme();
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(true);
        p.setBackground(theme.colors().get(ColorRole.SURFACE));
        p.setBorder(BorderFactory.createTitledBorder(title));
        return p;
    }

    private JLabel createDashboardValueLabel() {
        Theme theme = ThemeManager.getTheme();
        JLabel lbl = new JLabel("-");
        lbl.setFont(theme.typography().bodyFont.deriveFont(Font.BOLD, 14f));
        return lbl;
    }

    private JComponent buildTabs() {
        Theme theme = ThemeManager.getTheme();

        tabMain = new JTabbedPane();
        tabMain.setFont(theme.typography().bodyFont.deriveFont(13f));
        tabMain.setOpaque(true);
        tabMain.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));

        tabMain.addTab("Tổng quan Độc giả & Thẻ", buildTabOverview());
        tabMain.addTab("Thẻ sắp hết hạn / đã hết hạn", buildTabExpire());
        tabMain.addTab("Thu phí thẻ", buildTabCardFees());

        return tabMain;
    }

    // ========================================================
    // TAB 1 – TỔNG QUAN ĐỘC GIẢ & THẺ
    // ========================================================

    private JComponent buildTabOverview() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        // Bảng tổng quan DocGia
        modelDocGiaSummary = new DefaultTableModel(
                new Object[]{
                        "Mã độc giả",
                        "Họ tên",
                        "Email",
                        "SĐT",
                        "Ngày đăng ký",
                        "Ngày hết hạn",
                        "Trạng thái",
                        "Còn lại / Trễ"
                }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblDocGiaSummary = new JTable(modelDocGiaSummary);
        styleTable(tblDocGiaSummary);

        JScrollPane spSummary = new JScrollPane(tblDocGiaSummary);
        spSummary.setBorder(BorderFactory.createTitledBorder("Danh sách tổng quan độc giả & thẻ"));

        // Bảng đăng ký mới theo tháng
        modelRegisterMonthly = new DefaultTableModel(
                new Object[]{"Năm", "Tháng", "Số độc giả mới"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblRegisterMonthly = new JTable(modelRegisterMonthly);
        styleTable(tblRegisterMonthly);

        JScrollPane spMonthly = new JScrollPane(tblRegisterMonthly);
        spMonthly.setBorder(BorderFactory.createTitledBorder("Đăng ký mới theo tháng (DocGia.NgayDangKy)"));

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, spSummary, spMonthly);
        split.setResizeWeight(0.7);
        split.setBorder(BorderFactory.createEmptyBorder());

        root.add(split, BorderLayout.CENTER);

        return root;
    }

    // ========================================================
    // TAB 2 – THẺ SẮP HẾT HẠN / ĐÃ HẾT HẠN
    // ========================================================

    private JComponent buildTabExpire() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        filter.setOpaque(false);
        filter.setBorder(BorderFactory.createTitledBorder("Bộ lọc thẻ hết hạn"));

        spnSoNgay = new JSpinner(new SpinnerNumberModel(7, 1, 365, 1));
        cboLoaiDanhSach = new JComboBox<>(new String[]{
                "Sắp hết hạn trong X ngày",
                "Đã hết hạn quá X ngày"
        });

        JButton btnApplyExpire = new PrimaryButton("Lọc danh sách");
        btnApplyExpire.addActionListener(e -> loadExpireList());

        filter.add(new JLabel("X (ngày):"));
        filter.add(spnSoNgay);
        filter.add(cboLoaiDanhSach);
        filter.add(btnApplyExpire);

        modelExpireList = new DefaultTableModel(
                new Object[]{
                        "Mã độc giả",
                        "Họ tên",
                        "Email",
                        "SĐT",
                        "Ngày hết hạn",
                        "Còn lại / Trễ",
                        "Trạng thái"
                }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblExpireList = new JTable(modelExpireList);
        styleTable(tblExpireList);

        JScrollPane spExpire = new JScrollPane(tblExpireList);
        spExpire.setBorder(BorderFactory.createTitledBorder("Danh sách thẻ cần chú ý"));

        root.add(filter, BorderLayout.NORTH);
        root.add(spExpire, BorderLayout.CENTER);

        return root;
    }

    // ========================================================
    // TAB 3 – THU PHÍ THẺ
    // ========================================================

    private JComponent buildTabCardFees() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        // Bộ lọc loại phí
        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        filter.setOpaque(false);
        filter.setBorder(BorderFactory.createTitledBorder("Bộ lọc thu phí thẻ"));

        cboLoaiPhi = new JComboBox<>(new String[]{
                "Tất cả",
                "Lệ phí làm thẻ",
                "Gia hạn thẻ",
                "Cấp lại thẻ"
        });

        JButton btnRefreshFees = new PrimaryButton("Lọc thu phí thẻ");
        btnRefreshFees.addActionListener(e -> loadCardFeeSummaryAndDetail());

        filter.add(new JLabel("Loại phí:"));
        filter.add(cboLoaiPhi);
        filter.add(btnRefreshFees);

        // Bảng tổng hợp
        modelCardFeeSummary = new DefaultTableModel(
                new Object[]{"Loại thu", "Số dòng CT", "Tổng tiền (đ)"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblCardFeeSummary = new JTable(modelCardFeeSummary);
        styleTable(tblCardFeeSummary);

        JScrollPane spSummary = new JScrollPane(tblCardFeeSummary);
        spSummary.setBorder(BorderFactory.createTitledBorder("Tổng hợp thu phí thẻ"));

        lblTongThuThe = new JLabel("Tổng thu thẻ: 0 đ");
        lblTongThuThe.setFont(theme.typography().bodyFont.deriveFont(Font.BOLD, 13f));

        JPanel summaryBottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        summaryBottom.setOpaque(false);
        summaryBottom.add(lblTongThuThe);

        JPanel summaryPanel = new JPanel(new BorderLayout(4, 4));
        summaryPanel.setOpaque(false);
        summaryPanel.add(spSummary, BorderLayout.CENTER);
        summaryPanel.add(summaryBottom, BorderLayout.SOUTH);

        // Bảng chi tiết
        modelCardFeeDetail = new DefaultTableModel(
                new Object[]{
                        "Ngày thu",
                        "Mã phiếu thu",
                        "Loại thu",
                        "Mã độc giả",
                        "Tên độc giả",
                        "Số tiền (đ)",
                        "Ghi chú"
                }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblCardFeeDetail = new JTable(modelCardFeeDetail);
        styleTable(tblCardFeeDetail);

        JScrollPane spDetail = new JScrollPane(tblCardFeeDetail);
        spDetail.setBorder(BorderFactory.createTitledBorder("Chi tiết thu phí thẻ"));

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, summaryPanel, spDetail);
        split.setResizeWeight(0.35);
        split.setBorder(BorderFactory.createEmptyBorder());

        root.add(filter, BorderLayout.NORTH);
        root.add(split, BorderLayout.CENTER);

        return root;
    }

    // ========================================================
    // KEY BINDINGS
    // ========================================================

    private void initKeyBindings() {
        InputMap im = getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        ActionMap am = getActionMap();

        // Ctrl+R -> Apply filter
        im.put(KeyStroke.getKeyStroke("control R"), "applyFilter");
        am.put("applyFilter", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                applyCommonFilter();
            }
        });

        // Ctrl+0 -> Reset filter
        im.put(KeyStroke.getKeyStroke("control 0"), "resetFilter");
        am.put("resetFilter", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                resetCommonFilter();
            }
        });

        // Ctrl+E -> reload tab2 expire list
        im.put(KeyStroke.getKeyStroke("control E"), "reloadExpire");
        am.put("reloadExpire", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadExpireList();
            }
        });

        // Ctrl+T -> reload card fee tab
        im.put(KeyStroke.getKeyStroke("control T"), "reloadFees");
        am.put("reloadFees", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadCardFeeSummaryAndDetail();
            }
        });
    }

    // ========================================================
    // FILTER LOGIC
    // ========================================================

    private void resetCommonFilter() {
        txtDateFrom.setText("");
        txtDateTo.setText("");
        cboKieuNgay.setSelectedIndex(0);       // Đăng ký
        cboTrangThaiThe.setSelectedIndex(0);   // Tất cả
        filterFrom = null;
        filterTo   = null;
        applyCommonFilter();
    }

    private DateFilterType getDateFilterType() {
        int idx = cboKieuNgay.getSelectedIndex();
        return switch (idx) {
            case 0 -> DateFilterType.DANG_KY;
            case 1 -> DateFilterType.HET_HAN;
            default -> DateFilterType.THU_PHI_THE;
        };
    }

    private LocalDate parseDate(String text) throws DateTimeParseException {
        if (text == null || text.trim().isEmpty()) return null;
        return LocalDate.parse(text.trim(), DATE_FMT);
    }

    private void applyCommonFilter() {
        String fromText = txtDateFrom.getText().trim();
        String toText   = txtDateTo.getText().trim();

        LocalDate from = null;
        LocalDate to   = null;

        try {
            if (!fromText.isEmpty()) {
                from = parseDate(fromText);
            }
            if (!toText.isEmpty()) {
                to = parseDate(toText);
            }
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this,
                    "Ngày không đúng định dạng (" + DATE_FORMAT + ").",
                    "Lỗi ngày", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (from != null && to != null && from.isAfter(to)) {
            LocalDate tmp = from;
            from = to;
            to   = tmp;
        }

        filterFrom = from;
        filterTo   = to;

        loadDashboard();
        loadDocGiaSummary();
        loadRegisterMonthly();
        loadCardFeeSummaryAndDetail();
    }

    // ========================================================
    // DASHBOARD
    // ========================================================

    private void loadDashboard() {
        loadDashboardCounts();
        loadDashboardNewReadersInRange();
        loadDashboardRenewInRange();
    }

    private void loadDashboardCounts() {
        String sqlTotal = "SELECT COUNT(*) AS Total FROM DocGia";
        String sqlByStatus = """
                SELECT TrangThai, COUNT(*) AS Cnt
                FROM DocGia
                GROUP BY TrangThai
                """;

        long total     = 0;
        long hoatDong  = 0;
        long hetHan    = 0;
        long khoa      = 0;

        try (Connection con = JdbcHelper.getConnection();
             Statement st = con.createStatement()) {

            try (ResultSet rs = st.executeQuery(sqlTotal)) {
                if (rs.next()) {
                    total = rs.getLong("Total");
                }
            }

            try (ResultSet rs = st.executeQuery(sqlByStatus)) {
                while (rs.next()) {
                    String tt = rs.getNString("TrangThai");
                    long cnt  = rs.getLong("Cnt");
                    if (STATUS_HOAT_DONG.equalsIgnoreCase(tt)) {
                        hoatDong = cnt;
                    } else if (STATUS_HET_HAN.equalsIgnoreCase(tt)) {
                        hetHan = cnt;
                    } else if (STATUS_KHOA.equalsIgnoreCase(tt)) {
                        khoa = cnt;
                    }
                }
            }

            lblTotalReaders.setText(String.valueOf(total));
            lblTotalActive.setText(String.valueOf(hoatDong));
            lblTotalExpired.setText(String.valueOf(hetHan));
            lblTotalLocked.setText(String.valueOf(khoa));

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi dashboard (tổng độc giả): " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadDashboardNewReadersInRange() {
        if (filterFrom == null && filterTo == null) {
            lblNewInRange.setText("Không giới hạn (đặt khoảng ngày để lọc)");
            return;
        }

        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) AS Cnt FROM DocGia WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, "NgayDangKy");

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            long cnt = 0;
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    cnt = rs.getLong("Cnt");
                }
            }
            lblNewInRange.setText(cnt + " độc giả mới");

        } catch (SQLException e) {
            lblNewInRange.setText("Lỗi: " + e.getMessage());
        }
    }

    private void loadDashboardRenewInRange() {
        if (filterFrom == null && filterTo == null) {
            lblRenewInRange.setText("Không giới hạn (đặt khoảng ngày để lọc)");
            return;
        }

        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(*) AS Cnt
                FROM CT_PhieuThu ct
                JOIN PhieuThu pt ON ct.PhieuThuID = pt.PhieuThuID
                WHERE ct.LoaiThu = N'GIA_HAN_THE'
                """);

        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, "CAST(pt.NgayThu AS DATE)");

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            long cnt = 0;
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    cnt = rs.getLong("Cnt");
                }
            }
            lblRenewInRange.setText(cnt + " lần gia hạn");

        } catch (SQLException e) {
            lblRenewInRange.setText("Lỗi: " + e.getMessage());
        }
    }

    // ========================================================
    // TAB 1 – DỮ LIỆU
    // ========================================================

    private void loadDocGiaSummary() {
        clearTable(modelDocGiaSummary);

        DateFilterType dateType   = getDateFilterType();
        String trangThaiSel       = (String) cboTrangThaiThe.getSelectedItem();

        StringBuilder sql = new StringBuilder("""
                SELECT DocGiaID, MaDocGia, HoTen, Email, SoDienThoai,
                       NgayDangKy, NgayHetHan, TrangThai
                FROM DocGia dg
                WHERE 1=1
                """);

        List<Object> params = new ArrayList<>();

        // Lọc trạng thái nếu cần
        if (trangThaiSel != null && !"Tất cả".equals(trangThaiSel)) {
            sql.append(" AND dg.TrangThai = ?");
            params.add(trangThaiSel);
        }

        // Lọc theo kiểu ngày
        switch (dateType) {
            case DANG_KY -> appendDateRange(sql, params, "dg.NgayDangKy");
            case HET_HAN -> appendDateRange(sql, params, "dg.NgayHetHan");
            case THU_PHI_THE -> {
                sql.append("""
                        AND EXISTS (
                            SELECT 1
                            FROM PhieuThu pt
                            JOIN CT_PhieuThu ct ON pt.PhieuThuID = ct.PhieuThuID
                            WHERE pt.DocGiaID = dg.DocGiaID
                              AND ct.LoaiThu IN (N'LE_PHI_THE', N'GIA_HAN_THE', N'CAP_LAI_THE')
                        """);
                // Khoảng ngày theo NgayThu
                if (filterFrom != null) {
                    sql.append(" AND CAST(pt.NgayThu AS DATE) >= ?");
                    params.add(Date.valueOf(filterFrom));
                }
                if (filterTo != null) {
                    sql.append(" AND CAST(pt.NgayThu AS DATE) <= ?");
                    params.add(Date.valueOf(filterTo));
                }
                sql.append(")");
            }
        }

        sql.append(" ORDER BY dg.DocGiaID DESC");

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String ma    = rs.getString("MaDocGia");
                    String hoTen = rs.getNString("HoTen");
                    String email = rs.getString("Email");
                    String sdt   = rs.getString("SoDienThoai");
                    Date ndk     = rs.getDate("NgayDangKy");
                    Date nhh     = rs.getDate("NgayHetHan");
                    String tt    = rs.getNString("TrangThai");

                    LocalDate dDangKy = ndk != null ? ndk.toLocalDate() : null;
                    LocalDate dHetHan = nhh != null ? nhh.toLocalDate() : null;

                    modelDocGiaSummary.addRow(new Object[]{
                            ma,
                            hoTen,
                            email,
                            sdt,
                            formatDate(dDangKy),
                            formatDate(dHetHan),
                            tt,
                            formatDaysInfo(dHetHan)
                    });
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc tổng quan DocGia: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadRegisterMonthly() {
        clearTable(modelRegisterMonthly);

        StringBuilder sql = new StringBuilder("""
                SELECT YEAR(NgayDangKy) AS Nam, MONTH(NgayDangKy) AS Thang,
                       COUNT(*) AS SoDocGia
                FROM DocGia
                WHERE 1=1
                """);

        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, "NgayDangKy");

        sql.append(" GROUP BY YEAR(NgayDangKy), MONTH(NgayDangKy)");
        sql.append(" ORDER BY YEAR(NgayDangKy), MONTH(NgayDangKy)");

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int nam   = rs.getInt("Nam");
                    int thang = rs.getInt("Thang");
                    long so   = rs.getLong("SoDocGia");
                    modelRegisterMonthly.addRow(new Object[]{nam, thang, so});
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc đăng ký mới theo tháng: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ========================================================
    // TAB 2 – SẮP HẾT HẠN / ĐÃ HẾT HẠN
    // ========================================================

    private void loadExpireList() {
        clearTable(modelExpireList);

        int soNgay = (Integer) spnSoNgay.getValue();
        String loai = (String) cboLoaiDanhSach.getSelectedItem();

        LocalDate base = today;

        String sql;
        List<Object> params = new ArrayList<>();

        if ("Sắp hết hạn trong X ngày".equals(loai)) {
            sql = """
                    SELECT MaDocGia, HoTen, Email, SoDienThoai,
                           NgayHetHan, TrangThai
                    FROM DocGia
                    WHERE TrangThai = N'HOAT_DONG'
                      AND NgayHetHan IS NOT NULL
                      AND NgayHetHan BETWEEN ? AND ?
                    ORDER BY NgayHetHan
                    """;
            params.add(Date.valueOf(base));
            params.add(Date.valueOf(base.plusDays(soNgay)));
        } else {
            sql = """
                    SELECT MaDocGia, HoTen, Email, SoDienThoai,
                           NgayHetHan, TrangThai
                    FROM DocGia
                    WHERE NgayHetHan IS NOT NULL
                      AND NgayHetHan < ?
                    ORDER BY NgayHetHan
                    """;
            params.add(Date.valueOf(base.minusDays(soNgay)));
        }

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String ma    = rs.getString("MaDocGia");
                    String hoTen = rs.getNString("HoTen");
                    String email = rs.getString("Email");
                    String sdt   = rs.getString("SoDienThoai");
                    Date nhh     = rs.getDate("NgayHetHan");
                    String tt    = rs.getNString("TrangThai");

                    LocalDate dHetHan = nhh != null ? nhh.toLocalDate() : null;

                    modelExpireList.addRow(new Object[]{
                            ma,
                            hoTen,
                            email,
                            sdt,
                            formatDate(dHetHan),
                            formatDaysInfo(dHetHan),
                            tt
                    });
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc danh sách thẻ sắp/hết hạn: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ========================================================
    // TAB 3 – THU PHÍ THẺ
    // ========================================================

    private void loadCardFeeSummaryAndDetail() {
        loadCardFeeSummary();
        loadCardFeeDetail();
    }

    private String mapLoaiPhiFilterToCode(String uiValue) {
        if (uiValue == null) return null;
        return switch (uiValue) {
            case "Lệ phí làm thẻ" -> LOAI_LE_PHI_THE;
            case "Gia hạn thẻ"    -> LOAI_GIA_HAN_THE;
            case "Cấp lại thẻ"    -> LOAI_CAP_LAI_THE;
            default -> null; // Tất cả
        };
    }

    private void loadCardFeeSummary() {
        clearTable(modelCardFeeSummary);
        lblTongThuThe.setText("Tổng thu thẻ: 0 đ");

        String loaiUI   = (String) cboLoaiPhi.getSelectedItem();
        String loaiCode = mapLoaiPhiFilterToCode(loaiUI);

        StringBuilder sql = new StringBuilder("""
                SELECT ct.LoaiThu, COUNT(*) AS SoDong, SUM(ct.SoTien) AS TongTien
                FROM CT_PhieuThu ct
                JOIN PhieuThu pt ON ct.PhieuThuID = pt.PhieuThuID
                WHERE ct.LoaiThu IN (N'LE_PHI_THE', N'GIA_HAN_THE', N'CAP_LAI_THE')
                """);

        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, "CAST(pt.NgayThu AS DATE)");

        if (loaiCode != null) {
            sql.append(" AND ct.LoaiThu = ?");
            params.add(loaiCode);
        }

        sql.append(" GROUP BY ct.LoaiThu");
        sql.append(" ORDER BY ct.LoaiThu");

        java.math.BigDecimal tongAll = java.math.BigDecimal.ZERO;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String loai                 = rs.getNString("LoaiThu");
                    long soDong                 = rs.getLong("SoDong");
                    java.math.BigDecimal tong   = rs.getBigDecimal("TongTien");
                    if (tong == null) tong      = java.math.BigDecimal.ZERO;

                    tongAll = tongAll.add(tong);

                    modelCardFeeSummary.addRow(new Object[] {
                            loai,
                            soDong,
                            formatMoney(tong)
                    });
                }
            }

            lblTongThuThe.setText("Tổng thu thẻ: " + formatMoney(tongAll));

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc tổng hợp thu phí thẻ: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadCardFeeDetail() {
        clearTable(modelCardFeeDetail);

        String loaiUI   = (String) cboLoaiPhi.getSelectedItem();
        String loaiCode = mapLoaiPhiFilterToCode(loaiUI);

        StringBuilder sql = new StringBuilder("""
                SELECT
                    pt.NgayThu,
                    pt.MaPhieuThu,
                    ct.LoaiThu,
                    dg.MaDocGia,
                    dg.HoTen,
                    ct.SoTien,
                    ISNULL(ct.GhiChu, pt.GhiChu) AS GhiChu
                FROM CT_PhieuThu ct
                JOIN PhieuThu pt ON ct.PhieuThuID = pt.PhieuThuID
                JOIN DocGia dg ON pt.DocGiaID = dg.DocGiaID
                WHERE ct.LoaiThu IN (N'LE_PHI_THE', N'GIA_HAN_THE', N'CAP_LAI_THE')
                """);

        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, "CAST(pt.NgayThu AS DATE)");

        if (loaiCode != null) {
            sql.append(" AND ct.LoaiThu = ?");
            params.add(loaiCode);
        }

        sql.append(" ORDER BY pt.NgayThu DESC, pt.PhieuThuID DESC");

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ngayThu       = rs.getTimestamp("NgayThu");
                    String maPhieuThu       = rs.getString("MaPhieuThu");
                    String loai             = rs.getNString("LoaiThu");
                    String maDocGia         = rs.getString("MaDocGia");
                    String hoTen            = rs.getNString("HoTen");
                    java.math.BigDecimal soTien = rs.getBigDecimal("SoTien");
                    String ghiChu           = rs.getNString("GhiChu");

                    String ngayThuStr = "";
                    if (ngayThu != null) {
                        LocalDate d = ngayThu.toLocalDateTime().toLocalDate();
                        ngayThuStr = formatDate(d);
                    }

                    modelCardFeeDetail.addRow(new Object[]{
                            ngayThuStr,
                            maPhieuThu,
                            loai,
                            maDocGia,
                            hoTen,
                            formatMoney(soTien != null ? soTien : java.math.BigDecimal.ZERO),
                            ghiChu
                    });
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc chi tiết thu phí thẻ: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ========================================================
    // UTILS
    // ========================================================

    private void clearTable(DefaultTableModel m) {
        if (m != null) {
            m.setRowCount(0);
        }
    }

    private void styleTable(JTable table) {
        Theme theme = ThemeManager.getTheme();
        table.setRowHeight(24);
        table.setFillsViewportHeight(true);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        table.setBackground(theme.colors().get(ColorRole.SURFACE));
        table.setForeground(theme.colors().get(ColorRole.ON_SURFACE));

        JTableHeader h = table.getTableHeader();
        h.setReorderingAllowed(false);
        h.setFont(theme.typography().bodyFont.deriveFont(Font.BOLD, 12f));
        h.setOpaque(true);
        h.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        h.setForeground(theme.colors().get(ColorRole.ON_SURFACE));
    }

    /**
     * Thêm điều kiện khoảng ngày [filterFrom, filterTo] vào SQL với cột/biểu thức column.
     * column có thể là "NgayDangKy" hoặc "CAST(pt.NgayThu AS DATE)".
     */
    private void appendDateRange(StringBuilder sql, List<Object> params, String column) {
        if (filterFrom != null) {
            sql.append(" AND ").append(column).append(" >= ?");
            params.add(Date.valueOf(filterFrom));
        }
        if (filterTo != null) {
            sql.append(" AND ").append(column).append(" <= ?");
            params.add(Date.valueOf(filterTo));
        }
    }

    private String formatDate(LocalDate date) {
        return date != null ? date.format(DATE_FMT) : "";
    }

    private String formatDaysInfo(LocalDate target) {
        if (target == null) return "-";
        long days = ChronoUnit.DAYS.between(today, target);
        if (days > 0) {
            return "Còn " + days + " ngày";
        } else if (days == 0) {
            return "Hết hạn hôm nay";
        } else {
            return "Trễ " + (-days) + " ngày";
        }
    }

    private String formatMoney(java.math.BigDecimal value) {
        if (value == null) return "0 đ";
        java.math.BigDecimal rounded = value.setScale(0, java.math.RoundingMode.HALF_UP);
        long v = rounded.longValue();
        return String.format("%,d đ", v);
    }
}
