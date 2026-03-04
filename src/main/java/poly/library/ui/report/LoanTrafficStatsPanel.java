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
import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.List;

/**
 * Thống kê "Mượn–trả & lưu thông".
 *
 * Chỉ dùng các bảng:
 *  - PhieuMuon, CT_PhieuMuon
 *  - DocGia, CuonSach, Sach, Sach_TheLoai, TheLoai, NhanVien
 *  - ThamSoMuonTra (có thể dùng sau nếu cần).
 *
 * Cấu trúc:
 *  - Trên: thanh filter (thời gian + độc giả + nhân viên + thể loại).
 *  - Trái: Dashboard lưu thông.
 *  - Phải: Tab chi tiết:
 *      + Tab 1: Luồng mượn–trả theo thời gian.
 *      + Tab 2: Đang mượn & quá hạn.
 *      + Tab 3: Top sách / Top độc giả / Theo thể loại.
 */
public class LoanTrafficStatsPanel extends JPanel {

    // ====================== FILTER STATE =======================

    private JComboBox<String> cboKieuThoiGian; // UI, hiện tại chủ yếu để hiển thị
    private JTextField txtDateFrom;
    private JTextField txtDateTo;
    private JTextField txtDocGia;
    private JTextField txtNhanVien;
    private JComboBox<IdNameItem> cboTheLoai;

    private LocalDate filterFromDate;
    private LocalDate filterToDate;
    private String docGiaKeyword;
    private String nhanVienKeyword;
    private Integer filterTheLoaiId;

    // ====================== DASHBOARD (LEFT) ===================

    private JLabel lblSoPhieuMuon;
    private JLabel lblSoCuonMuon;
    private JLabel lblSoCuonTra;

    private JLabel lblSoPhieuDangMuon;
    private JLabel lblSoPhieuDaTra;
    private JLabel lblSoPhieuQuaHan;

    private JLabel lblAvgBorrowDays;

    // ====================== TABS (RIGHT) =======================

    private JTabbedPane tabMain;

    // --- Tab 1: Luồng mượn–trả theo thời gian ---
    private JTable tblFlowByDate;
    private DefaultTableModel modelFlowByDate;

    // --- Tab 2: Đang mượn & quá hạn ---
    private JComboBox<String> cboLoaiActive;
    private JTable tblActiveLoans;
    private DefaultTableModel modelActiveLoans;
    private JTable tblActiveLoanDetails;
    private DefaultTableModel modelActiveLoanDetails;

    // --- Tab 3: Top sách / độc giả / thể loại ---
    private JTable tblTopBooks;
    private DefaultTableModel modelTopBooks;

    private JTable tblTopReaders;
    private DefaultTableModel modelTopReaders;

    private JTable tblTopLateReaders;
    private DefaultTableModel modelTopLateReaders;

    private JTable tblTrafficByCategory;
    private DefaultTableModel modelTrafficByCategory;

    // ===========================================================
    // INNER TYPES
    // ===========================================================

    private static class IdNameItem {
        final Integer id;
        final String name;

        IdNameItem(Integer id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private static class FlowRow {
        long soPhieuMuon;
        long soCuonMuon;
        long soCuonTra;
        long soPhieuHetHan;
    }

    // ===========================================================
    // CONSTRUCTOR
    // ===========================================================

    public LoanTrafficStatsPanel() {
        initUI();
        initKeyBindings();
        loadFilterOptions();
        resetCommonFilter(); // sẽ set date range mặc định + load dữ liệu
    }

    // ===========================================================
    // INIT UI
    // ===========================================================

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
        Theme theme = ThemeManager.getTheme();

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createTitledBorder("Bộ lọc mượn–trả & lưu thông"));

        cboKieuThoiGian = new JComboBox<>(new String[]{
                "Theo ngày mượn",
                "Theo ngày trả",
                "Theo hạn trả"
        });

        txtDateFrom = new JTextField(10);
        txtDateTo = new JTextField(10);

        txtDocGia = new JTextField(10);
        txtNhanVien = new JTextField(10);

        cboTheLoai = new JComboBox<>();

        JButton btnApply = new PrimaryButton("Lọc");
        JButton btnReset = new SecondaryButton("Xóa lọc");

        btnApply.addActionListener(e -> applyCommonFilter());
        btnReset.addActionListener(e -> resetCommonFilter());

        JLabel lblKieu = new JLabel("Kiểu thời gian:");
        JLabel lblFrom = new JLabel("Từ ngày (yyyy-MM-dd):");
        JLabel lblTo = new JLabel("Đến ngày:");
        JLabel lblDocGia = new JLabel("Độc giả (Mã/Tên/SĐT):");
        JLabel lblNhanVien = new JLabel("Nhân viên (Mã/Tên):");
        JLabel lblTheLoai = new JLabel("Thể loại:");

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;

        // Hàng 0: Kiểu thời gian + từ / đến
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(lblKieu, gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 0.4;
        panel.add(cboKieuThoiGian, gbc);

        gbc.gridx = 2; gbc.gridy = row; gbc.weightx = 0;
        panel.add(lblFrom, gbc);
        gbc.gridx = 3; gbc.gridy = row; gbc.weightx = 0.3;
        panel.add(txtDateFrom, gbc);

        gbc.gridx = 4; gbc.gridy = row; gbc.weightx = 0;
        panel.add(lblTo, gbc);
        gbc.gridx = 5; gbc.gridy = row; gbc.weightx = 0.3;
        panel.add(txtDateTo, gbc);

        // Hàng 1: Độc giả + Nhân viên
        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(lblDocGia, gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 0.4;
        panel.add(txtDocGia, gbc);

        gbc.gridx = 2; gbc.gridy = row; gbc.weightx = 0;
        panel.add(lblNhanVien, gbc);
        gbc.gridx = 3; gbc.gridy = row; gbc.weightx = 0.4;
        panel.add(txtNhanVien, gbc);

        gbc.gridx = 4; gbc.gridy = row; gbc.weightx = 0;
        panel.add(lblTheLoai, gbc);
        gbc.gridx = 5; gbc.gridy = row; gbc.weightx = 0.3;
        panel.add(cboTheLoai, gbc);

        // Hàng 2: nút
        row++;
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        btnPanel.setOpaque(false);
        btnPanel.add(btnReset);
        btnPanel.add(btnApply);

        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 6; gbc.weightx = 1;
        panel.add(btnPanel, gbc);

        return panel;
    }

    private JComponent buildMainBody() {
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setResizeWeight(0.3);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setLeftComponent(buildDashboard());
        split.setRightComponent(buildTabs());
        return split;
    }

    private JComponent buildDashboard() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        // Box 1: Lượt mượn / trả
        JPanel boxTraffic = createDashboardBox("Lượt mượn / trả trong khoảng thời gian");

        lblSoPhieuMuon = createDashboardValueLabel();
        lblSoCuonMuon = createDashboardValueLabel();
        lblSoCuonTra = createDashboardValueLabel();

        boxTraffic.add(new JLabel("Số phiếu mượn:"));
        boxTraffic.add(lblSoPhieuMuon);
        boxTraffic.add(new JLabel("Số cuốn mượn:"));
        boxTraffic.add(lblSoCuonMuon);
        boxTraffic.add(new JLabel("Số cuốn trả:"));
        boxTraffic.add(lblSoCuonTra);

        // Box 2: Trạng thái hiện tại
        JPanel boxCurrent = createDashboardBox("Trạng thái phiếu hiện tại (không theo ngày)");

        lblSoPhieuDangMuon = createDashboardValueLabel();
        lblSoPhieuDaTra = createDashboardValueLabel();
        lblSoPhieuQuaHan = createDashboardValueLabel();

        boxCurrent.add(new JLabel("Phiếu đang mượn:"));
        boxCurrent.add(lblSoPhieuDangMuon);
        boxCurrent.add(new JLabel("Phiếu đã trả:"));
        boxCurrent.add(lblSoPhieuDaTra);
        boxCurrent.add(new JLabel("Phiếu quá hạn:"));
        boxCurrent.add(lblSoPhieuQuaHan);

        // Box 3: Thời gian mượn trung bình
        JPanel boxAvg = createDashboardBox("Thời gian mượn trung bình (phiếu đã trả)");

        lblAvgBorrowDays = createDashboardValueLabel();
        boxAvg.add(new JLabel("Số ngày mượn trung bình:"));
        boxAvg.add(lblAvgBorrowDays);

        root.add(boxTraffic);
        root.add(Box.createVerticalStrut(8));
        root.add(boxCurrent);
        root.add(Box.createVerticalStrut(8));
        root.add(boxAvg);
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

        tabMain.addTab("Luồng mượn–trả theo thời gian", buildTabFlowByDate());
        tabMain.addTab("Đang mượn & quá hạn", buildTabActiveLoans());
        tabMain.addTab("Top sách / độc giả / thể loại", buildTabTop());

        return tabMain;
    }

    // ===========================================================
    // TAB 1 – LUỒNG MƯỢN–TRẢ
    // ===========================================================

    private JComponent buildTabFlowByDate() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        modelFlowByDate = new DefaultTableModel(
                new Object[]{"Ngày", "Số phiếu mượn", "Số cuốn mượn", "Số cuốn trả", "Số phiếu hết hạn"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblFlowByDate = new JTable(modelFlowByDate);
        styleTable(tblFlowByDate);

        JScrollPane sp = new JScrollPane(tblFlowByDate);
        sp.setBorder(BorderFactory.createTitledBorder("Luồng mượn–trả theo ngày (dựa trên NgayMuon / NgayTra / HanTra)"));

        root.add(sp, BorderLayout.CENTER);
        return root;
    }

    // ===========================================================
    // TAB 2 – ĐANG MƯỢN & QUÁ HẠN
    // ===========================================================

    private JComponent buildTabActiveLoans() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        // Filter loại
        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        filter.setOpaque(false);
        filter.setBorder(BorderFactory.createTitledBorder("Bộ lọc phiếu đang mượn"));

        cboLoaiActive = new JComboBox<>(new String[]{
                "Tất cả",
                "Chỉ đang mượn",
                "Chỉ quá hạn"
        });

        JButton btnReloadActive = new PrimaryButton("Tải danh sách");
        btnReloadActive.addActionListener(e -> loadActiveLoans());

        filter.add(new JLabel("Loại:"));
        filter.add(cboLoaiActive);
        filter.add(btnReloadActive);

        // Bảng phiếu
        modelActiveLoans = new DefaultTableModel(
                new Object[]{"ID", "Mã phiếu", "Độc giả", "Ngày mượn", "Hạn trả", "Số cuốn đang mượn", "Trạng thái"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblActiveLoans = new JTable(modelActiveLoans);
        styleTable(tblActiveLoans);
        // Ẩn cột ID
        tblActiveLoans.getColumnModel().getColumn(0).setMinWidth(0);
        tblActiveLoans.getColumnModel().getColumn(0).setMaxWidth(0);
        tblActiveLoans.getColumnModel().getColumn(0).setPreferredWidth(0);

        JScrollPane spTop = new JScrollPane(tblActiveLoans);
        spTop.setBorder(BorderFactory.createTitledBorder("Phiếu đang mượn / quá hạn"));

        // Bảng chi tiết
        modelActiveLoanDetails = new DefaultTableModel(
                new Object[]{"Mã cuốn", "Tiêu đề", "Trạng thái cuốn", "Ngày trả", "Trễ / còn lại"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblActiveLoanDetails = new JTable(modelActiveLoanDetails);
        styleTable(tblActiveLoanDetails);

        JScrollPane spBottom = new JScrollPane(tblActiveLoanDetails);
        spBottom.setBorder(BorderFactory.createTitledBorder("Chi tiết cuốn của phiếu chọn"));

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, spTop, spBottom);
        split.setResizeWeight(0.6);
        split.setBorder(BorderFactory.createEmptyBorder());

        tblActiveLoans.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadActiveLoanDetails();
            }
        });

        root.add(filter, BorderLayout.NORTH);
        root.add(split, BorderLayout.CENTER);

        return root;
    }

    // ===========================================================
    // TAB 3 – TOP SÁCH / ĐỘC GIẢ / THỂ LOẠI
    // ===========================================================

    private JComponent buildTabTop() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        JTabbedPane tab = new JTabbedPane();
        tab.setFont(theme.typography().bodyFont.deriveFont(13f));

        tab.addTab("Top sách được mượn", buildTabTopBooks());
        tab.addTab("Top độc giả", buildTabTopReaders());
        tab.addTab("Lưu thông theo thể loại", buildTabTrafficByCategory());

        root.add(tab, BorderLayout.CENTER);
        return root;
    }

    private JComponent buildTabTopBooks() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(false);

        modelTopBooks = new DefaultTableModel(
                new Object[]{"Mã sách", "Tiêu đề", "Tác giả", "Thể loại", "Lượt mượn", "Số độc giả"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblTopBooks = new JTable(modelTopBooks);
        styleTable(tblTopBooks);

        JScrollPane sp = new JScrollPane(tblTopBooks);
        sp.setBorder(BorderFactory.createTitledBorder("Top đầu sách được mượn nhiều (theo Ngày mượn trong khoảng)"));

        root.add(sp, BorderLayout.CENTER);
        return root;
    }

    private JComponent buildTabTopReaders() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setOpaque(false);

        // Top độc giả mượn nhiều
        modelTopReaders = new DefaultTableModel(
                new Object[]{"Mã độc giả", "Họ tên", "Số phiếu mượn", "Số cuốn mượn"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblTopReaders = new JTable(modelTopReaders);
        styleTable(tblTopReaders);
        JScrollPane spBorrow = new JScrollPane(tblTopReaders);
        spBorrow.setBorder(BorderFactory.createTitledBorder("Top độc giả mượn nhiều (theo Ngày mượn)"));

        // Top độc giả hay trả trễ
        modelTopLateReaders = new DefaultTableModel(
                new Object[]{"Mã độc giả", "Họ tên", "Số lần trễ", "Tổng ngày trễ"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblTopLateReaders = new JTable(modelTopLateReaders);
        styleTable(tblTopLateReaders);
        JScrollPane spLate = new JScrollPane(tblTopLateReaders);
        spLate.setBorder(BorderFactory.createTitledBorder("Top độc giả hay trả trễ (theo Ngày trả)"));

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, spBorrow, spLate);
        split.setResizeWeight(0.5);
        split.setBorder(BorderFactory.createEmptyBorder());

        root.add(split);
        return root;
    }

    private JComponent buildTabTrafficByCategory() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(false);

        modelTrafficByCategory = new DefaultTableModel(
                new Object[]{"Thể loại", "Lượt mượn", "Số đầu sách", "Số cuốn"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblTrafficByCategory = new JTable(modelTrafficByCategory);
        styleTable(tblTrafficByCategory);

        JScrollPane sp = new JScrollPane(tblTrafficByCategory);
        sp.setBorder(BorderFactory.createTitledBorder("Lưu thông theo thể loại (dựa trên Ngày mượn)"));

        root.add(sp, BorderLayout.CENTER);
        return root;
    }

    // ===========================================================
    // KEY BINDINGS
    // ===========================================================

    private void initKeyBindings() {
        InputMap im = getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        ActionMap am = getActionMap();

        // Ctrl+R: áp dụng filter
        im.put(KeyStroke.getKeyStroke("control R"), "applyFilter");
        am.put("applyFilter", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                applyCommonFilter();
            }
        });

        // Ctrl+0: reset filter
        im.put(KeyStroke.getKeyStroke("control 0"), "resetFilter");
        am.put("resetFilter", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                resetCommonFilter();
            }
        });

        // F5: reload all
        im.put(KeyStroke.getKeyStroke("F5"), "reloadAll");
        am.put("reloadAll", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                reloadAll();
            }
        });
    }

    // ===========================================================
    // FILTER OPTIONS
    // ===========================================================

    private void loadFilterOptions() {
        loadTheLoaiOptions();
    }

    private void loadTheLoaiOptions() {
        cboTheLoai.removeAllItems();
        cboTheLoai.addItem(new IdNameItem(null, "Tất cả"));

        String sql = "SELECT TheLoaiID, TenTheLoai FROM TheLoai ORDER BY TenTheLoai";
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                int id = rs.getInt("TheLoaiID");
                String ten = rs.getNString("TenTheLoai");
                cboTheLoai.addItem(new IdNameItem(id, ten));
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi tải danh sách thể loại: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ===========================================================
    // FILTER LOGIC
    // ===========================================================

    private void resetCommonFilter() {
        cboKieuThoiGian.setSelectedIndex(0);

        // Mặc định 30 ngày gần nhất
        LocalDate today = LocalDate.now();
        filterToDate = today;
        filterFromDate = today.minusDays(29);

        txtDateFrom.setText(filterFromDate.toString());
        txtDateTo.setText(filterToDate.toString());

        txtDocGia.setText("");
        txtNhanVien.setText("");

        if (cboTheLoai.getItemCount() > 0) {
            cboTheLoai.setSelectedIndex(0);
        }

        docGiaKeyword = null;
        nhanVienKeyword = null;
        filterTheLoaiId = null;

        reloadAll();
    }

    private void applyCommonFilter() {
        // Date
        String fromText = txtDateFrom.getText().trim();
        String toText = txtDateTo.getText().trim();

        LocalDate from = null;
        LocalDate to = null;

        if (!fromText.isEmpty()) {
            try {
                from = LocalDate.parse(fromText);
            } catch (DateTimeParseException e) {
                JOptionPane.showMessageDialog(this,
                        "Ngày 'Từ' không đúng định dạng yyyy-MM-dd.",
                        "Lỗi", JOptionPane.ERROR_MESSAGE);
                txtDateFrom.requestFocusInWindow();
                return;
            }
        }
        if (!toText.isEmpty()) {
            try {
                to = LocalDate.parse(toText);
            } catch (DateTimeParseException e) {
                JOptionPane.showMessageDialog(this,
                        "Ngày 'Đến' không đúng định dạng yyyy-MM-dd.",
                        "Lỗi", JOptionPane.ERROR_MESSAGE);
                txtDateTo.requestFocusInWindow();
                return;
            }
        }

        if (from != null && to != null && from.isAfter(to)) {
            // Đổi chỗ nếu người dùng nhập ngược
            LocalDate tmp = from;
            from = to;
            to = tmp;
            txtDateFrom.setText(from.toString());
            txtDateTo.setText(to.toString());
        }

        // Nếu cả 2 trống -> default 30 ngày gần nhất
        if (from == null && to == null) {
            LocalDate today = LocalDate.now();
            from = today.minusDays(29);
            to = today;
            txtDateFrom.setText(from.toString());
            txtDateTo.setText(to.toString());
        }

        filterFromDate = from;
        filterToDate = to;

        // Keyword
        docGiaKeyword = normalizeKeyword(txtDocGia.getText());
        nhanVienKeyword = normalizeKeyword(txtNhanVien.getText());

        // Thể loại
        IdNameItem tlItem = (IdNameItem) cboTheLoai.getSelectedItem();
        filterTheLoaiId = (tlItem != null) ? tlItem.id : null;

        reloadAll();
    }

    private String normalizeKeyword(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private void reloadAll() {
        loadDashboard();
        loadFlowByDate();
        loadActiveLoans();
        loadTopBooks();
        loadTopReaders();
        loadTopLateReaders();
        loadTrafficByCategory();
    }

    // Common WHERE helpers

    private void appendDateRangeCondition(StringBuilder sql, List<Object> params,
                                          String columnName) {
        if (filterFromDate != null) {
            sql.append(" AND ").append(columnName).append(" >= ?");
            params.add(java.sql.Date.valueOf(filterFromDate));
        }
        if (filterToDate != null) {
            sql.append(" AND ").append(columnName).append(" <= ?");
            params.add(java.sql.Date.valueOf(filterToDate));
        }
    }

    private void appendDocGiaFilter(StringBuilder sql, List<Object> params, String alias) {
        if (docGiaKeyword != null && !docGiaKeyword.isBlank()) {
            sql.append(" AND (")
                    .append(alias).append(".MaDocGia LIKE ? OR ")
                    .append(alias).append(".HoTen LIKE ? OR ")
                    .append(alias).append(".SoDienThoai LIKE ?)");
            String pat = "%" + docGiaKeyword + "%";
            params.add(pat);
            params.add(pat);
            params.add(pat);
        }
    }

    private void appendNhanVienFilter(StringBuilder sql, List<Object> params, String alias) {
        if (nhanVienKeyword != null && !nhanVienKeyword.isBlank()) {
            sql.append(" AND (")
                    .append(alias).append(".MaNhanVien LIKE ? OR ")
                    .append(alias).append(".HoTen LIKE ? OR ")
                    .append(alias).append(".Email LIKE ?)");
            String pat = "%" + nhanVienKeyword + "%";
            params.add(pat);
            params.add(pat);
            params.add(pat);
        }
    }

    private void appendTheLoaiFilterForSachAlias(StringBuilder sql, List<Object> params, String sachAlias) {
        if (filterTheLoaiId != null) {
            sql.append("""
                    AND EXISTS (
                        SELECT 1 FROM Sach_TheLoai st
                        WHERE st.SachID = """).append(sachAlias).append(".SachID AND st.TheLoaiID = ?)\n");
            params.add(filterTheLoaiId);
        }
    }

    private void appendTheLoaiFilterForPhieu(StringBuilder sql, List<Object> params, String pmAlias) {
        if (filterTheLoaiId != null) {
            sql.append("""
                    AND EXISTS (
                        SELECT 1
                        FROM CT_PhieuMuon ct2
                        JOIN CuonSach cs2 ON cs2.CuonSachID = ct2.CuonSachID
                        JOIN Sach_TheLoai st2 ON st2.SachID = cs2.SachID
                        WHERE ct2.PhieuMuonID = """).append(pmAlias).append(".PhieuMuonID")
                    .append(" AND st2.TheLoaiID = ?)\n");
            params.add(filterTheLoaiId);
        }
    }

    // ===========================================================
    // DASHBOARD
    // ===========================================================

    private void loadDashboard() {
        loadDashboardTraffic();
        loadDashboardCurrentStatus();
        loadDashboardAvgBorrowDays();
    }

    private void loadDashboardTraffic() {
        long soPhieu = 0;
        long soCuonMuon = 0;
        long soCuonTra = 0;

        // Lượt mượn (phiếu + cuốn) theo NgayMuon
        StringBuilder sqlMuon = new StringBuilder("""
                SELECT
                    COUNT(DISTINCT pm.PhieuMuonID) AS SoPhieu,
                    COUNT(ct.CTPhieuMuonID) AS SoCuon
                FROM PhieuMuon pm
                LEFT JOIN CT_PhieuMuon ct ON ct.PhieuMuonID = pm.PhieuMuonID
                JOIN DocGia dg ON dg.DocGiaID = pm.DocGiaID
                JOIN NhanVien nv ON nv.NhanVienID = pm.NhanVienID
                LEFT JOIN CuonSach cs ON cs.CuonSachID = ct.CuonSachID
                LEFT JOIN Sach s ON s.SachID = cs.SachID
                WHERE 1=1
                """);
        List<Object> paramsMuon = new ArrayList<>();
        appendDateRangeCondition(sqlMuon, paramsMuon, "pm.NgayMuon");
        appendDocGiaFilter(sqlMuon, paramsMuon, "dg");
        appendNhanVienFilter(sqlMuon, paramsMuon, "nv");
        appendTheLoaiFilterForSachAlias(sqlMuon, paramsMuon, "s");

        // Lượt trả (cuốn) theo NgayTra
        StringBuilder sqlTra = new StringBuilder("""
                SELECT COUNT(*) AS SoCuonTra
                FROM CT_PhieuMuon ct
                JOIN PhieuMuon pm ON pm.PhieuMuonID = ct.PhieuMuonID
                JOIN DocGia dg ON dg.DocGiaID = pm.DocGiaID
                JOIN NhanVien nv ON nv.NhanVienID = pm.NhanVienID
                JOIN CuonSach cs ON cs.CuonSachID = ct.CuonSachID
                JOIN Sach s ON s.SachID = cs.SachID
                WHERE ct.NgayTra IS NOT NULL
                """);
        List<Object> paramsTra = new ArrayList<>();
        appendDateRangeCondition(sqlTra, paramsTra, "ct.NgayTra");
        appendDocGiaFilter(sqlTra, paramsTra, "dg");
        appendNhanVienFilter(sqlTra, paramsTra, "nv");
        appendTheLoaiFilterForSachAlias(sqlTra, paramsTra, "s");

        try (Connection con = JdbcHelper.getConnection()) {
            // Mượn
            try (PreparedStatement ps = con.prepareStatement(sqlMuon.toString())) {
                for (int i = 0; i < paramsMuon.size(); i++) {
                    ps.setObject(i + 1, paramsMuon.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        soPhieu = rs.getLong("SoPhieu");
                        soCuonMuon = rs.getLong("SoCuon");
                    }
                }
            }

            // Trả
            try (PreparedStatement ps = con.prepareStatement(sqlTra.toString())) {
                for (int i = 0; i < paramsTra.size(); i++) {
                    ps.setObject(i + 1, paramsTra.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        soCuonTra = rs.getLong("SoCuonTra");
                    }
                }
            }

            lblSoPhieuMuon.setText(String.valueOf(soPhieu));
            lblSoCuonMuon.setText(String.valueOf(soCuonMuon));
            lblSoCuonTra.setText(String.valueOf(soCuonTra));

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi dashboard lượt mượn/trả: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadDashboardCurrentStatus() {
        long dangMuon = 0;
        long daTra = 0;
        long quaHan = 0;

        StringBuilder sql = new StringBuilder("""
                SELECT
                    SUM(CASE WHEN pm.TrangThai = N'DANG_MUON' THEN 1 ELSE 0 END) AS DangMuon,
                    SUM(CASE WHEN pm.TrangThai = N'DA_TRA' THEN 1 ELSE 0 END) AS DaTra,
                    SUM(CASE WHEN pm.TrangThai = N'DANG_MUON'
                              AND pm.HanTra < CAST(GETDATE() AS DATE)
                             THEN 1 ELSE 0 END) AS QuaHan
                FROM PhieuMuon pm
                JOIN DocGia dg ON dg.DocGiaID = pm.DocGiaID
                JOIN NhanVien nv ON nv.NhanVienID = pm.NhanVienID
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        appendDocGiaFilter(sql, params, "dg");
        appendNhanVienFilter(sql, params, "nv");
        appendTheLoaiFilterForPhieu(sql, params, "pm");

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    dangMuon = rs.getLong("DangMuon");
                    daTra = rs.getLong("DaTra");
                    quaHan = rs.getLong("QuaHan");
                }
            }

            lblSoPhieuDangMuon.setText(String.valueOf(dangMuon));
            lblSoPhieuDaTra.setText(String.valueOf(daTra));
            lblSoPhieuQuaHan.setText(String.valueOf(quaHan));

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi dashboard trạng thái phiếu: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadDashboardAvgBorrowDays() {
        double avgDays = 0.0;

        StringBuilder sql = new StringBuilder("""
                SELECT AVG(CAST(DATEDIFF(DAY, pm.NgayMuon, x.NgayTraCuoi) AS FLOAT)) AS AvgDays
                FROM PhieuMuon pm
                JOIN (
                    SELECT PhieuMuonID, MAX(NgayTra) AS NgayTraCuoi
                    FROM CT_PhieuMuon
                    WHERE NgayTra IS NOT NULL
                    GROUP BY PhieuMuonID
                ) x ON x.PhieuMuonID = pm.PhieuMuonID
                JOIN DocGia dg ON dg.DocGiaID = pm.DocGiaID
                JOIN NhanVien nv ON nv.NhanVienID = pm.NhanVienID
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        // dùng NgayTraCuoi để lọc khoảng thời gian
        if (filterFromDate != null) {
            sql.append(" AND x.NgayTraCuoi >= ?");
            params.add(java.sql.Date.valueOf(filterFromDate));
        }
        if (filterToDate != null) {
            sql.append(" AND x.NgayTraCuoi <= ?");
            params.add(java.sql.Date.valueOf(filterToDate));
        }
        appendDocGiaFilter(sql, params, "dg");
        appendNhanVienFilter(sql, params, "nv");
        appendTheLoaiFilterForPhieu(sql, params, "pm");

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    avgDays = rs.getDouble("AvgDays");
                }
            }

            if (Double.isNaN(avgDays)) {
                lblAvgBorrowDays.setText("Không có dữ liệu");
            } else {
                lblAvgBorrowDays.setText(String.format("%.2f ngày", avgDays));
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi dashboard thời gian mượn trung bình: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ===========================================================
    // TAB 1 – DATA
    // ===========================================================

    private void loadFlowByDate() {
        clearTable(modelFlowByDate);
        if (filterFromDate == null || filterToDate == null) return;

        Map<LocalDate, FlowRow> map = new TreeMap<>();

        try (Connection con = JdbcHelper.getConnection()) {
            // 1) Phiếu & cuốn mượn theo NgayMuon
            StringBuilder sqlMuon = new StringBuilder("""
                    SELECT
                        pm.NgayMuon AS Ngay,
                        COUNT(DISTINCT pm.PhieuMuonID) AS SoPhieu,
                        COUNT(ct.CTPhieuMuonID) AS SoCuon
                    FROM PhieuMuon pm
                    LEFT JOIN CT_PhieuMuon ct ON ct.PhieuMuonID = pm.PhieuMuonID
                    JOIN DocGia dg ON dg.DocGiaID = pm.DocGiaID
                    JOIN NhanVien nv ON nv.NhanVienID = pm.NhanVienID
                    LEFT JOIN CuonSach cs ON cs.CuonSachID = ct.CuonSachID
                    LEFT JOIN Sach s ON s.SachID = cs.SachID
                    WHERE 1=1
                    """);
            List<Object> paramsMuon = new ArrayList<>();
            appendDateRangeCondition(sqlMuon, paramsMuon, "pm.NgayMuon");
            appendDocGiaFilter(sqlMuon, paramsMuon, "dg");
            appendNhanVienFilter(sqlMuon, paramsMuon, "nv");
            appendTheLoaiFilterForSachAlias(sqlMuon, paramsMuon, "s");
            sqlMuon.append(" GROUP BY pm.NgayMuon");

            try (PreparedStatement ps = con.prepareStatement(sqlMuon.toString())) {
                for (int i = 0; i < paramsMuon.size(); i++) {
                    ps.setObject(i + 1, paramsMuon.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Date d = rs.getDate("Ngay");
                        if (d == null) continue;
                        LocalDate date = d.toLocalDate();
                        FlowRow row = map.computeIfAbsent(date, k -> new FlowRow());
                        row.soPhieuMuon = rs.getLong("SoPhieu");
                        row.soCuonMuon = rs.getLong("SoCuon");
                    }
                }
            }

            // 2) Cuốn trả theo NgayTra
            StringBuilder sqlTra = new StringBuilder("""
                    SELECT ct.NgayTra AS Ngay, COUNT(*) AS SoCuonTra
                    FROM CT_PhieuMuon ct
                    JOIN PhieuMuon pm ON pm.PhieuMuonID = ct.PhieuMuonID
                    JOIN DocGia dg ON dg.DocGiaID = pm.DocGiaID
                    JOIN NhanVien nv ON nv.NhanVienID = pm.NhanVienID
                    JOIN CuonSach cs ON cs.CuonSachID = ct.CuonSachID
                    JOIN Sach s ON s.SachID = cs.SachID
                    WHERE ct.NgayTra IS NOT NULL
                    """);
            List<Object> paramsTra = new ArrayList<>();
            appendDateRangeCondition(sqlTra, paramsTra, "ct.NgayTra");
            appendDocGiaFilter(sqlTra, paramsTra, "dg");
            appendNhanVienFilter(sqlTra, paramsTra, "nv");
            appendTheLoaiFilterForSachAlias(sqlTra, paramsTra, "s");
            sqlTra.append(" GROUP BY ct.NgayTra");

            try (PreparedStatement ps = con.prepareStatement(sqlTra.toString())) {
                for (int i = 0; i < paramsTra.size(); i++) {
                    ps.setObject(i + 1, paramsTra.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Date d = rs.getDate("Ngay");
                        if (d == null) continue;
                        LocalDate date = d.toLocalDate();
                        FlowRow row = map.computeIfAbsent(date, k -> new FlowRow());
                        row.soCuonTra = rs.getLong("SoCuonTra");
                    }
                }
            }

            // 3) Phiếu hết hạn theo HanTra
            StringBuilder sqlHetHan = new StringBuilder("""
                    SELECT pm.HanTra AS Ngay, COUNT(*) AS SoPhieuHetHan
                    FROM PhieuMuon pm
                    JOIN DocGia dg ON dg.DocGiaID = pm.DocGiaID
                    JOIN NhanVien nv ON nv.NhanVienID = pm.NhanVienID
                    WHERE 1=1
                    """);
            List<Object> paramsHetHan = new ArrayList<>();
            appendDateRangeCondition(sqlHetHan, paramsHetHan, "pm.HanTra");
            appendDocGiaFilter(sqlHetHan, paramsHetHan, "dg");
            appendNhanVienFilter(sqlHetHan, paramsHetHan, "nv");
            appendTheLoaiFilterForPhieu(sqlHetHan, paramsHetHan, "pm");
            sqlHetHan.append(" GROUP BY pm.HanTra");

            try (PreparedStatement ps = con.prepareStatement(sqlHetHan.toString())) {
                for (int i = 0; i < paramsHetHan.size(); i++) {
                    ps.setObject(i + 1, paramsHetHan.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Date d = rs.getDate("Ngay");
                        if (d == null) continue;
                        LocalDate date = d.toLocalDate();
                        FlowRow row = map.computeIfAbsent(date, k -> new FlowRow());
                        row.soPhieuHetHan = rs.getLong("SoPhieuHetHan");
                    }
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc luồng mượn–trả theo ngày: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Đổ bảng theo từng ngày trong khoảng
        LocalDate d = filterFromDate;
        while (!d.isAfter(filterToDate)) {
            FlowRow row = map.getOrDefault(d, new FlowRow());
            modelFlowByDate.addRow(new Object[]{
                    d,
                    row.soPhieuMuon,
                    row.soCuonMuon,
                    row.soCuonTra,
                    row.soPhieuHetHan
            });
            d = d.plusDays(1);
        }
    }

    // ===========================================================
    // TAB 2 – DATA
    // ===========================================================

    private void loadActiveLoans() {
        clearTable(modelActiveLoans);
        clearTable(modelActiveLoanDetails);

        String loai = (String) cboLoaiActive.getSelectedItem();
        LocalDate today = LocalDate.now();

        StringBuilder sql = new StringBuilder("""
                SELECT
                    pm.PhieuMuonID,
                    pm.MaPhieu,
                    dg.MaDocGia,
                    dg.HoTen,
                    pm.NgayMuon,
                    pm.HanTra,
                    SUM(CASE WHEN ct.NgayTra IS NULL THEN 1 ELSE 0 END) AS SoDangMuon
                FROM PhieuMuon pm
                JOIN DocGia dg ON dg.DocGiaID = pm.DocGiaID
                JOIN NhanVien nv ON nv.NhanVienID = pm.NhanVienID
                LEFT JOIN CT_PhieuMuon ct ON ct.PhieuMuonID = pm.PhieuMuonID
                WHERE pm.TrangThai = N'DANG_MUON'
                """);
        List<Object> params = new ArrayList<>();
        appendDocGiaFilter(sql, params, "dg");
        appendNhanVienFilter(sql, params, "nv");
        appendTheLoaiFilterForPhieu(sql, params, "pm");

        sql.append("""
                GROUP BY pm.PhieuMuonID, pm.MaPhieu, dg.MaDocGia, dg.HoTen, pm.NgayMuon, pm.HanTra
                HAVING SUM(CASE WHEN ct.NgayTra IS NULL THEN 1 ELSE 0 END) > 0
                ORDER BY pm.NgayMuon DESC, pm.PhieuMuonID DESC
                """);

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int pmId = rs.getInt("PhieuMuonID");
                    String maPhieu = rs.getString("MaPhieu");
                    String maDG = rs.getString("MaDocGia");
                    String tenDG = rs.getNString("HoTen");
                    Date nm = rs.getDate("NgayMuon");
                    Date ht = rs.getDate("HanTra");
                    long soDangMuon = rs.getLong("SoDangMuon");

                    LocalDate ngayMuon = nm != null ? nm.toLocalDate() : null;
                    LocalDate hanTra = ht != null ? ht.toLocalDate() : null;

                    long daysLate = 0;
                    if (hanTra != null) {
                        daysLate = ChronoUnit.DAYS.between(hanTra, today);
                    }

                    boolean isOverdue = hanTra != null && daysLate > 0;

                    // Lọc theo loại
                    if ("Chỉ đang mượn".equals(loai) && isOverdue) {
                        continue;
                    }
                    if ("Chỉ quá hạn".equals(loai) && !isOverdue) {
                        continue;
                    }

                    String trangThai;
                    if (isOverdue) {
                        trangThai = "Quá hạn " + daysLate + " ngày";
                    } else {
                        trangThai = "Đang mượn";
                    }

                    modelActiveLoans.addRow(new Object[]{
                            pmId,
                            maPhieu,
                            maDG + " - " + tenDG,
                            ngayMuon,
                            hanTra,
                            soDangMuon,
                            trangThai
                    });
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc danh sách phiếu đang mượn/quá hạn: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }

        if (modelActiveLoans.getRowCount() > 0) {
            tblActiveLoans.setRowSelectionInterval(0, 0);
            loadActiveLoanDetails();
        }
    }

    private void loadActiveLoanDetails() {
        clearTable(modelActiveLoanDetails);

        int row = tblActiveLoans.getSelectedRow();
        if (row < 0) return;
        row = tblActiveLoans.convertRowIndexToModel(row);

        int phieuMuonId = (Integer) modelActiveLoans.getValueAt(row, 0);
        LocalDate hanTra = (LocalDate) modelActiveLoans.getValueAt(row, 4);

        String sql = """
                SELECT
                    cs.MaCuon,
                    s.TieuDe,
                    cs.TrangThai,
                    ct.NgayTra
                FROM CT_PhieuMuon ct
                JOIN CuonSach cs ON cs.CuonSachID = ct.CuonSachID
                JOIN Sach s ON s.SachID = cs.SachID
                WHERE ct.PhieuMuonID = ?
                ORDER BY cs.MaCuon
                """;

        LocalDate today = LocalDate.now();

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, phieuMuonId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String maCuon = rs.getString("MaCuon");
                    String tieuDe = rs.getNString("TieuDe");
                    String ttCuon = rs.getNString("TrangThai");
                    Date nt = rs.getDate("NgayTra");
                    LocalDate ngayTra = nt != null ? nt.toLocalDate() : null;

                    String tinhTrang;
                    if (hanTra == null) {
                        tinhTrang = "-";
                    } else if (ngayTra != null) {
                        long diff = ChronoUnit.DAYS.between(hanTra, ngayTra);
                        if (diff > 0) {
                            tinhTrang = "Trễ " + diff + " ngày";
                        } else if (diff < 0) {
                            tinhTrang = "Trả sớm " + (-diff) + " ngày";
                        } else {
                            tinhTrang = "Trả đúng hạn";
                        }
                    } else {
                        long diff = ChronoUnit.DAYS.between(today, hanTra);
                        if (diff > 0) {
                            tinhTrang = "Còn " + diff + " ngày đến hạn";
                        } else if (diff < 0) {
                            tinhTrang = "Đang trễ " + (-diff) + " ngày";
                        } else {
                            tinhTrang = "Hết hạn hôm nay";
                        }
                    }

                    modelActiveLoanDetails.addRow(new Object[]{
                            maCuon,
                            tieuDe,
                            ttCuon,
                            ngayTra,
                            tinhTrang
                    });
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc chi tiết phiếu đang mượn: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ===========================================================
    // TAB 3 – DATA
    // ===========================================================

    private void loadTopBooks() {
        clearTable(modelTopBooks);

        StringBuilder sql = new StringBuilder("""
                SELECT TOP 20
                    s.SachID,
                    s.MaSach,
                    s.TieuDe,
                    s.TacGia,
                    COUNT(*) AS LuotMuon,
                    COUNT(DISTINCT pm.DocGiaID) AS SoDocGia
                FROM CT_PhieuMuon ct
                JOIN PhieuMuon pm ON pm.PhieuMuonID = ct.PhieuMuonID
                JOIN DocGia dg ON dg.DocGiaID = pm.DocGiaID
                JOIN NhanVien nv ON nv.NhanVienID = pm.NhanVienID
                JOIN CuonSach cs ON cs.CuonSachID = ct.CuonSachID
                JOIN Sach s ON s.SachID = cs.SachID
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        appendDateRangeCondition(sql, params, "pm.NgayMuon");
        appendDocGiaFilter(sql, params, "dg");
        appendNhanVienFilter(sql, params, "nv");
        appendTheLoaiFilterForSachAlias(sql, params, "s");
        sql.append("""
                GROUP BY s.SachID, s.MaSach, s.TieuDe, s.TacGia
                ORDER BY LuotMuon DESC, s.SachID
                """);

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int sachId = rs.getInt("SachID");
                    String maSach = rs.getString("MaSach");
                    String tieuDe = rs.getNString("TieuDe");
                    String tacGia = rs.getNString("TacGia");
                    long luotMuon = rs.getLong("LuotMuon");
                    long soDocGia = rs.getLong("SoDocGia");

                    String tenTheLoai = fetchTenTheLoaiForSach(con, sachId);

                    modelTopBooks.addRow(new Object[]{
                            maSach,
                            tieuDe,
                            tacGia,
                            tenTheLoai,
                            luotMuon,
                            soDocGia
                    });
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc Top sách: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadTopReaders() {
        clearTable(modelTopReaders);

        StringBuilder sql = new StringBuilder("""
                SELECT TOP 20
                    dg.DocGiaID,
                    dg.MaDocGia,
                    dg.HoTen,
                    COUNT(DISTINCT pm.PhieuMuonID) AS SoPhieu,
                    COUNT(ct.CTPhieuMuonID) AS SoCuon
                FROM DocGia dg
                JOIN PhieuMuon pm ON pm.DocGiaID = dg.DocGiaID
                LEFT JOIN CT_PhieuMuon ct ON ct.PhieuMuonID = pm.PhieuMuonID
                JOIN NhanVien nv ON nv.NhanVienID = pm.NhanVienID
                LEFT JOIN CuonSach cs ON cs.CuonSachID = ct.CuonSachID
                LEFT JOIN Sach s ON s.SachID = cs.SachID
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        appendDateRangeCondition(sql, params, "pm.NgayMuon");
        appendDocGiaFilter(sql, params, "dg");
        appendNhanVienFilter(sql, params, "nv");
        appendTheLoaiFilterForSachAlias(sql, params, "s");
        sql.append("""
                GROUP BY dg.DocGiaID, dg.MaDocGia, dg.HoTen
                ORDER BY SoCuon DESC, SoPhieu DESC, dg.DocGiaID
                """);

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String maDG = rs.getString("MaDocGia");
                    String hoTen = rs.getNString("HoTen");
                    long soPhieu = rs.getLong("SoPhieu");
                    long soCuon = rs.getLong("SoCuon");

                    modelTopReaders.addRow(new Object[]{
                            maDG,
                            hoTen,
                            soPhieu,
                            soCuon
                    });
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc Top độc giả mượn nhiều: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadTopLateReaders() {
        clearTable(modelTopLateReaders);

        StringBuilder sql = new StringBuilder("""
                SELECT TOP 20
                    dg.DocGiaID,
                    dg.MaDocGia,
                    dg.HoTen,
                    COUNT(*) AS SoLuotTre,
                    SUM(DATEDIFF(DAY, pm.HanTra, ct.NgayTra)) AS TongNgayTre
                FROM CT_PhieuMuon ct
                JOIN PhieuMuon pm ON pm.PhieuMuonID = ct.PhieuMuonID
                JOIN DocGia dg ON dg.DocGiaID = pm.DocGiaID
                JOIN NhanVien nv ON nv.NhanVienID = pm.NhanVienID
                JOIN CuonSach cs ON cs.CuonSachID = ct.CuonSachID
                JOIN Sach s ON s.SachID = cs.SachID
                WHERE ct.NgayTra IS NOT NULL
                  AND ct.NgayTra > pm.HanTra
                """);
        List<Object> params = new ArrayList<>();
        appendDateRangeCondition(sql, params, "ct.NgayTra");
        appendDocGiaFilter(sql, params, "dg");
        appendNhanVienFilter(sql, params, "nv");
        appendTheLoaiFilterForSachAlias(sql, params, "s");
        sql.append("""
                GROUP BY dg.DocGiaID, dg.MaDocGia, dg.HoTen
                ORDER BY SoLuotTre DESC, TongNgayTre DESC, dg.DocGiaID
                """);

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String maDG = rs.getString("MaDocGia");
                    String hoTen = rs.getNString("HoTen");
                    long soTre = rs.getLong("SoLuotTre");
                    long tongNgayTre = rs.getLong("TongNgayTre");

                    modelTopLateReaders.addRow(new Object[]{
                            maDG,
                            hoTen,
                            soTre,
                            tongNgayTre
                    });
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc Top độc giả trả trễ: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadTrafficByCategory() {
        clearTable(modelTrafficByCategory);

        StringBuilder sql = new StringBuilder("""
                SELECT
                    tl.TheLoaiID,
                    tl.TenTheLoai,
                    COUNT(*) AS LuotMuon,
                    COUNT(DISTINCT s.SachID) AS SoDauSach,
                    COUNT(DISTINCT cs.CuonSachID) AS SoCuon
                FROM CT_PhieuMuon ct
                JOIN PhieuMuon pm    ON pm.PhieuMuonID = ct.PhieuMuonID
                JOIN DocGia dg       ON dg.DocGiaID = pm.DocGiaID
                JOIN NhanVien nv     ON nv.NhanVienID = pm.NhanVienID
                JOIN CuonSach cs     ON cs.CuonSachID = ct.CuonSachID
                JOIN Sach s          ON s.SachID = cs.SachID
                JOIN Sach_TheLoai st ON st.SachID = s.SachID
                JOIN TheLoai tl      ON tl.TheLoaiID = st.TheLoaiID
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        appendDateRangeCondition(sql, params, "pm.NgayMuon");
        appendDocGiaFilter(sql, params, "dg");
        appendNhanVienFilter(sql, params, "nv");
        // Nếu filterTheLoaiId != null thì chỉ lấy chính thể loại đó, nhưng ở đây thống kê tất cả,
        // nên không áp dụng filterTheLoai tại đây (đã giới hạn sẵn ở bảng).
        sql.append("""
                GROUP BY tl.TheLoaiID, tl.TenTheLoai
                ORDER BY LuotMuon DESC, tl.TenTheLoai
                """);

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String tenTL = rs.getNString("TenTheLoai");
                    long luotMuon = rs.getLong("LuotMuon");
                    long soDauSach = rs.getLong("SoDauSach");
                    long soCuon = rs.getLong("SoCuon");

                    modelTrafficByCategory.addRow(new Object[]{
                            tenTL,
                            luotMuon,
                            soDauSach,
                            soCuon
                    });
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc lưu thông theo thể loại: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String fetchTenTheLoaiForSach(Connection con, int sachId) throws SQLException {
        String sql = """
                SELECT t.TenTheLoai
                FROM Sach_TheLoai st
                JOIN TheLoai t ON t.TheLoaiID = st.TheLoaiID
                WHERE st.SachID = ?
                ORDER BY t.TenTheLoai
                """;
        StringBuilder sb = new StringBuilder();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sachId);
            try (ResultSet rs = ps.executeQuery()) {
                boolean first = true;
                while (rs.next()) {
                    if (!first) sb.append(", ");
                    sb.append(rs.getNString("TenTheLoai"));
                    first = false;
                }
            }
        }
        return sb.length() == 0 ? "" : sb.toString();
    }

    // ===========================================================
    // UTILS
    // ===========================================================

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
}
