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
import java.util.ArrayList;
import java.util.List;

/**
 * Thống kê "Phạt & Thu nhập".
 *
 * Dữ liệu sử dụng:
 *  - Phạt phát sinh: CT_PhieuMuon.TienPhat (join PhieuMuon, DocGia, NhanVien, ...)
 *  - Thu nhập thực thu: PhieuThu + CT_PhieuThu.SoTien
 *
 * Không thêm bảng/cột mới, chỉ đọc schema hiện tại:
 *  - PhieuMuon, CT_PhieuMuon
 *  - PhieuThu, CT_PhieuThu
 *  - DocGia, NhanVien, CuonSach, Sach
 */
public class FineRevenueStatsPanel extends JPanel {

    // ====================== ENUM & FILTER STATE =======================

    private enum LoaiThuFilter {
        ALL,       // Tất cả
        FINE,      // Phạt mượn–trả: PHAT_TRE_HAN, LAM_MAT_SACH, HU_HONG_SACH
        CARD,      // Phí thẻ: LE_PHI_THE (và tương lai GIA_HAN_THE, CAP_LAI_THE)
        OTHER      // KHAC
    }

    private JComboBox<String> cboKieuThoiGian; // Nhãn UI, hiện tại filter tách riêng cho phạt và thu

    private JTextField txtDateFrom;
    private JTextField txtDateTo;

    private JComboBox<String> cboLoaiThu; // lọc phần thu nhập
    private JTextField txtDocGia;
    private JTextField txtNhanVien; // nhân viên thu tiền (PhieuThu.NhanVienID)

    private LocalDate filterFromDate;
    private LocalDate filterToDate;
    private LoaiThuFilter loaiThuFilter = LoaiThuFilter.ALL;
    private String docGiaKeyword;
    private String nhanVienKeyword;

    // ====================== DASHBOARD (LEFT) =========================

    private JLabel lblTongPhatPhatSinh;
    private JLabel lblThuPhat;
    private JLabel lblThuPhiThe;
    private JLabel lblThuKhac;
    private JLabel lblThuTong;

    private JLabel lblNoPhatTong; // Nợ phạt toàn hệ thống (không theo date filter)

    // ====================== TABS (RIGHT) =============================

    private JTabbedPane tabMain;

    // --- Tab 1: Tổng quan thu nhập ---
    private JTable tblRevenueByType;
    private DefaultTableModel modelRevenueByType;

    private JTable tblRevenueByDate;
    private DefaultTableModel modelRevenueByDate;

    private JTable tblReceiptDetail;
    private DefaultTableModel modelReceiptDetail;

    // --- Tab 2: Phạt mượn–trả ---
    private JTable tblFineGenerated;
    private DefaultTableModel modelFineGenerated;

    private JTable tblFinePaid;
    private DefaultTableModel modelFinePaid;

    private JTable tblFineDebtByReader;
    private DefaultTableModel modelFineDebtByReader;

    // --- Tab 3: Thu nhập theo nhân viên ---
    private JTable tblRevenueByStaff;
    private DefaultTableModel modelRevenueByStaff;

    private JTable tblStaffReceiptDetail;
    private DefaultTableModel modelStaffReceiptDetail;

    // --- Tab 4: Thu nhập / phạt theo độc giả ---
    private JTable tblRevenueByReader;
    private DefaultTableModel modelRevenueByReader;

    private JTable tblReaderLoanHistory;
    private DefaultTableModel modelReaderLoanHistory;

    private JTable tblReaderReceiptHistory;
    private DefaultTableModel modelReaderReceiptHistory;

    // ===========================================================
    // CONSTRUCTOR
    // ===========================================================

    public FineRevenueStatsPanel() {
        initUI();
        initKeyBindings();
        resetCommonFilter(); // set filter mặc định + load dữ liệu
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
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createTitledBorder("Bộ lọc Phạt & Thu nhập"));

        cboKieuThoiGian = new JComboBox<>(new String[]{
                "Theo ngày phát sinh phạt (Ngày trả)",
                "Theo ngày thu tiền (Ngày thu phiếu thu)"
        });

        txtDateFrom = new JTextField(10);
        txtDateTo   = new JTextField(10);

        cboLoaiThu = new JComboBox<>(new String[]{
                "Tất cả loại thu",
                "Phạt mượn–trả",
                "Phí thẻ",
                "Khác"
        });

        txtDocGia   = new JTextField(10);
        txtNhanVien = new JTextField(10);

        JButton btnApply = new PrimaryButton("Lọc");
        JButton btnReset = new SecondaryButton("Xóa lọc");

        btnApply.addActionListener(e -> applyCommonFilter());
        btnReset.addActionListener(e -> resetCommonFilter());

        JLabel lblKieu       = new JLabel("Kiểu thời gian:");
        JLabel lblFrom       = new JLabel("Từ ngày (yyyy-MM-dd):");
        JLabel lblTo         = new JLabel("Đến ngày:");
        JLabel lblLoaiThu    = new JLabel("Loại thu:");
        JLabel lblDocGia     = new JLabel("Độc giả (Mã/Tên/SĐT):");
        JLabel lblNhanVien   = new JLabel("Nhân viên thu:");

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill   = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;

        // Hàng 0
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(lblKieu, gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 0.5;
        panel.add(cboKieuThoiGian, gbc);

        gbc.gridx = 2; gbc.gridy = row; gbc.weightx = 0;
        panel.add(lblFrom, gbc);
        gbc.gridx = 3; gbc.gridy = row; gbc.weightx = 0.3;
        panel.add(txtDateFrom, gbc);

        gbc.gridx = 4; gbc.gridy = row; gbc.weightx = 0;
        panel.add(lblTo, gbc);
        gbc.gridx = 5; gbc.gridy = row; gbc.weightx = 0.3;
        panel.add(txtDateTo, gbc);

        // Hàng 1
        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(lblLoaiThu, gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 0.5;
        panel.add(cboLoaiThu, gbc);

        gbc.gridx = 2; gbc.gridy = row; gbc.weightx = 0;
        panel.add(lblDocGia, gbc);
        gbc.gridx = 3; gbc.gridy = row; gbc.weightx = 0.5;
        panel.add(txtDocGia, gbc);

        gbc.gridx = 4; gbc.gridy = row; gbc.weightx = 0;
        panel.add(lblNhanVien, gbc);
        gbc.gridx = 5; gbc.gridy = row; gbc.weightx = 0.5;
        panel.add(txtNhanVien, gbc);

        // Hàng 2 – nút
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

        // Box 1: Phạt & thu trong khoảng
        JPanel box1 = createDashboardBox("Phạt & Thu trong khoảng lọc");

        lblTongPhatPhatSinh = createDashboardValueLabel();
        lblThuPhat          = createDashboardValueLabel();
        lblThuPhiThe        = createDashboardValueLabel();
        lblThuKhac          = createDashboardValueLabel();
        lblThuTong          = createDashboardValueLabel();

        box1.add(new JLabel("Tổng phạt phát sinh:"));
        box1.add(lblTongPhatPhatSinh);
        box1.add(new JLabel("Thu phạt/bồi thường:"));
        box1.add(lblThuPhat);
        box1.add(new JLabel("Thu phí thẻ:"));
        box1.add(lblThuPhiThe);
        box1.add(new JLabel("Thu khác:"));
        box1.add(lblThuKhac);
        box1.add(new JLabel("Tổng thu tất cả:"));
        box1.add(lblThuTong);

        // Box 2: Nợ phạt toàn hệ thống
        JPanel box2 = createDashboardBox("Nợ phạt toàn hệ thống (không theo ngày)");

        lblNoPhatTong = createDashboardValueLabel();
        box2.add(new JLabel("Nợ phạt ước tính:"));
        box2.add(lblNoPhatTong);

        root.add(box1);
        root.add(Box.createVerticalStrut(8));
        root.add(box2);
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

        tabMain.addTab("Tổng quan thu nhập", buildTabRevenueOverview());
        tabMain.addTab("Phạt mượn–trả", buildTabFine());
        tabMain.addTab("Thu theo nhân viên", buildTabRevenueByStaff());
        tabMain.addTab("Thu / phạt theo độc giả", buildTabRevenueByReader());

        return tabMain;
    }

    // ===========================================================
    // TAB 1 – TỔNG QUAN THU NHẬP
    // ===========================================================

    private JComponent buildTabRevenueOverview() {
        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        // Bảng theo loại thu
        modelRevenueByType = new DefaultTableModel(
                new Object[]{"Loại thu", "Số lần", "Tổng tiền"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblRevenueByType = new JTable(modelRevenueByType);
        styleTable(tblRevenueByType);
        JScrollPane spType = new JScrollPane(tblRevenueByType);
        spType.setBorder(BorderFactory.createTitledBorder("Tổng hợp theo loại thu"));

        // Bảng theo ngày
        modelRevenueByDate = new DefaultTableModel(
                new Object[]{"Ngày", "Thu phạt", "Thu phí thẻ", "Thu khác", "Tổng thu"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblRevenueByDate = new JTable(modelRevenueByDate);
        styleTable(tblRevenueByDate);
        JScrollPane spDate = new JScrollPane(tblRevenueByDate);
        spDate.setBorder(BorderFactory.createTitledBorder("Thu nhập theo ngày (dựa trên Ngày thu)"));

        JSplitPane splitTop = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, spType, spDate);
        splitTop.setResizeWeight(0.4);
        splitTop.setBorder(BorderFactory.createEmptyBorder());

        // Bảng chi tiết phiếu thu
        modelReceiptDetail = new DefaultTableModel(
                new Object[]{"Ngày thu", "Mã phiếu thu", "Loại thu", "Độc giả", "Số tiền", "Nhân viên thu", "Ghi chú"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblReceiptDetail = new JTable(modelReceiptDetail);
        styleTable(tblReceiptDetail);
        JScrollPane spDetail = new JScrollPane(tblReceiptDetail);
        spDetail.setBorder(BorderFactory.createTitledBorder("Chi tiết phiếu thu"));

        JSplitPane splitMain = new JSplitPane(JSplitPane.VERTICAL_SPLIT, splitTop, spDetail);
        splitMain.setResizeWeight(0.5);
        splitMain.setBorder(BorderFactory.createEmptyBorder());

        root.add(splitMain, BorderLayout.CENTER);
        return root;
    }

    // ===========================================================
    // TAB 2 – PHẠT MƯỢN–TRẢ
    // ===========================================================

    private JComponent buildTabFine() {
        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        // Phạt phát sinh theo phiếu mượn
        modelFineGenerated = new DefaultTableModel(
                new Object[]{"Mã phiếu", "Độc giả", "Ngày mượn", "Hạn trả", "Ngày trả cuối", "Tổng phạt", "Số cuốn bị phạt"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblFineGenerated = new JTable(modelFineGenerated);
        styleTable(tblFineGenerated);
        JScrollPane spGen = new JScrollPane(tblFineGenerated);
        spGen.setBorder(BorderFactory.createTitledBorder("Phạt phát sinh theo phiếu mượn"));

        // Phạt đã thu (phiếu thu)
        modelFinePaid = new DefaultTableModel(
                new Object[]{"Ngày thu", "Mã phiếu thu", "Mã phiếu mượn", "Độc giả", "Loại phạt", "Số tiền", "Nhân viên thu", "Ghi chú"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblFinePaid = new JTable(modelFinePaid);
        styleTable(tblFinePaid);
        JScrollPane spPaid = new JScrollPane(tblFinePaid);
        spPaid.setBorder(BorderFactory.createTitledBorder("Phạt / bồi thường đã thu"));

        JSplitPane splitTop = new JSplitPane(JSplitPane.VERTICAL_SPLIT, spGen, spPaid);
        splitTop.setResizeWeight(0.5);
        splitTop.setBorder(BorderFactory.createEmptyBorder());

        // Nợ phạt theo độc giả
        modelFineDebtByReader = new DefaultTableModel(
                new Object[]{"Mã độc giả", "Họ tên", "Tổng phạt phát sinh", "Tổng phạt đã thu", "Nợ phạt"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblFineDebtByReader = new JTable(modelFineDebtByReader);
        styleTable(tblFineDebtByReader);
        JScrollPane spDebt = new JScrollPane(tblFineDebtByReader);
        spDebt.setBorder(BorderFactory.createTitledBorder("Nợ phạt theo độc giả (toàn hệ thống)"));

        JSplitPane splitMain = new JSplitPane(JSplitPane.VERTICAL_SPLIT, splitTop, spDebt);
        splitMain.setResizeWeight(0.7);
        splitMain.setBorder(BorderFactory.createEmptyBorder());

        root.add(splitMain, BorderLayout.CENTER);
        return root;
    }

    // ===========================================================
    // TAB 3 – THU THEO NHÂN VIÊN
    // ===========================================================

    private JComponent buildTabRevenueByStaff() {
        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        modelRevenueByStaff = new DefaultTableModel(
                new Object[]{"Mã NV", "Họ tên", "Thu phạt", "Thu phí thẻ", "Thu khác", "Tổng thu"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblRevenueByStaff = new JTable(modelRevenueByStaff);
        styleTable(tblRevenueByStaff);
        JScrollPane spStaff = new JScrollPane(tblRevenueByStaff);
        spStaff.setBorder(BorderFactory.createTitledBorder("Tổng hợp thu theo nhân viên (Ngày thu)"));

        modelStaffReceiptDetail = new DefaultTableModel(
                new Object[]{"Ngày thu", "Mã phiếu thu", "Loại thu", "Độc giả", "Số tiền", "Ghi chú"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblStaffReceiptDetail = new JTable(modelStaffReceiptDetail);
        styleTable(tblStaffReceiptDetail);
        JScrollPane spDetail = new JScrollPane(tblStaffReceiptDetail);
        spDetail.setBorder(BorderFactory.createTitledBorder("Chi tiết phiếu thu của nhân viên chọn"));

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, spStaff, spDetail);
        split.setResizeWeight(0.5);
        split.setBorder(BorderFactory.createEmptyBorder());

        tblRevenueByStaff.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadStaffReceiptDetail();
            }
        });

        root.add(split, BorderLayout.CENTER);
        return root;
    }

    // ===========================================================
    // TAB 4 – THU / PHẠT THEO ĐỘC GIẢ
    // ===========================================================

    private JComponent buildTabRevenueByReader() {
        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        modelRevenueByReader = new DefaultTableModel(
                new Object[]{"Mã độc giả", "Họ tên", "Số phiếu mượn", "Tổng phạt phát sinh",
                        "Phạt đã thu", "Phí thẻ đã thu", "Thu khác", "Tổng thu", "Nợ phạt"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblRevenueByReader = new JTable(modelRevenueByReader);
        styleTable(tblRevenueByReader);
        JScrollPane spSummary = new JScrollPane(tblRevenueByReader);
        spSummary.setBorder(BorderFactory.createTitledBorder("Tổng hợp thu / phạt theo độc giả (toàn hệ thống)"));

        // Lịch sử phiếu mượn
        modelReaderLoanHistory = new DefaultTableModel(
                new Object[]{"Mã phiếu", "Ngày mượn", "Hạn trả", "Ngày trả cuối", "Tổng phạt"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblReaderLoanHistory = new JTable(modelReaderLoanHistory);
        styleTable(tblReaderLoanHistory);
        JScrollPane spLoan = new JScrollPane(tblReaderLoanHistory);
        spLoan.setBorder(BorderFactory.createTitledBorder("Lịch sử phiếu mượn & phạt"));

        // Lịch sử phiếu thu
        modelReaderReceiptHistory = new DefaultTableModel(
                new Object[]{"Ngày thu", "Mã phiếu thu", "Loại thu", "Số tiền", "Nhân viên thu", "Ghi chú"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblReaderReceiptHistory = new JTable(modelReaderReceiptHistory);
        styleTable(tblReaderReceiptHistory);
        JScrollPane spReceipt = new JScrollPane(tblReaderReceiptHistory);
        spReceipt.setBorder(BorderFactory.createTitledBorder("Lịch sử phiếu thu"));

        JSplitPane splitBottom = new JSplitPane(JSplitPane.VERTICAL_SPLIT, spLoan, spReceipt);
        splitBottom.setResizeWeight(0.5);
        splitBottom.setBorder(BorderFactory.createEmptyBorder());

        JSplitPane splitMain = new JSplitPane(JSplitPane.VERTICAL_SPLIT, spSummary, splitBottom);
        splitMain.setResizeWeight(0.5);
        splitMain.setBorder(BorderFactory.createEmptyBorder());

        tblRevenueByReader.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadReaderDetail();
            }
        });

        root.add(splitMain, BorderLayout.CENTER);
        return root;
    }

    // ===========================================================
    // KEY BINDINGS
    // ===========================================================

    private void initKeyBindings() {
        InputMap im = getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        ActionMap am = getActionMap();

        im.put(KeyStroke.getKeyStroke("control R"), "applyFilter");
        am.put("applyFilter", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                applyCommonFilter();
            }
        });

        im.put(KeyStroke.getKeyStroke("control 0"), "resetFilter");
        am.put("resetFilter", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                resetCommonFilter();
            }
        });

        im.put(KeyStroke.getKeyStroke("F5"), "reloadAll");
        am.put("reloadAll", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                reloadAll();
            }
        });
    }

    // ===========================================================
    // FILTER LOGIC
    // ===========================================================

    private void resetCommonFilter() {
        cboKieuThoiGian.setSelectedIndex(0); // nhãn

        LocalDate today = LocalDate.now();
        filterToDate   = today;
        filterFromDate = today.minusDays(29);

        txtDateFrom.setText(filterFromDate.toString());
        txtDateTo.setText(filterToDate.toString());

        cboLoaiThu.setSelectedIndex(0);
        loaiThuFilter = LoaiThuFilter.ALL;

        txtDocGia.setText("");
        txtNhanVien.setText("");

        docGiaKeyword   = null;
        nhanVienKeyword = null;

        reloadAll();
    }

    private void applyCommonFilter() {
        // Ngày
        String fromText = txtDateFrom.getText().trim();
        String toText   = txtDateTo.getText().trim();

        LocalDate from = null;
        LocalDate to   = null;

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
            LocalDate tmp = from;
            from = to;
            to   = tmp;
            txtDateFrom.setText(from.toString());
            txtDateTo.setText(to.toString());
        }

        if (from == null && to == null) {
            LocalDate today = LocalDate.now();
            from = today.minusDays(29);
            to   = today;
            txtDateFrom.setText(from.toString());
            txtDateTo.setText(to.toString());
        }

        filterFromDate = from;
        filterToDate   = to;

        // Loại thu
        switch (cboLoaiThu.getSelectedIndex()) {
            case 1 -> loaiThuFilter = LoaiThuFilter.FINE;
            case 2 -> loaiThuFilter = LoaiThuFilter.CARD;
            case 3 -> loaiThuFilter = LoaiThuFilter.OTHER;
            default -> loaiThuFilter = LoaiThuFilter.ALL;
        }

        docGiaKeyword   = normalizeKeyword(txtDocGia.getText());
        nhanVienKeyword = normalizeKeyword(txtNhanVien.getText());

        reloadAll();
    }

    private String normalizeKeyword(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private void reloadAll() {
        loadDashboard();
        loadRevenueByType();
        loadRevenueByDate();
        loadReceiptDetail();

        loadFineGenerated();
        loadFinePaid();
        loadFineDebtByReader();

        loadRevenueByStaff();
        loadStaffReceiptDetail();

        loadRevenueByReaderSummary();
        loadReaderDetail();
    }

    // Helpers cho WHERE

    private void appendFineDateRange(StringBuilder sql, List<Object> params, String column) {
        if (filterFromDate != null) {
            sql.append(" AND ").append(column).append(" >= ?");
            params.add(java.sql.Date.valueOf(filterFromDate));
        }
        if (filterToDate != null) {
            sql.append(" AND ").append(column).append(" <= ?");
            params.add(java.sql.Date.valueOf(filterToDate));
        }
    }

    private void appendRevenueDateRange(StringBuilder sql, List<Object> params, String column) {
        if (filterFromDate != null) {
            sql.append(" AND ").append(column).append(" >= ?");
            params.add(java.sql.Date.valueOf(filterFromDate));
        }
        if (filterToDate != null) {
            sql.append(" AND ").append(column).append(" <= ?");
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

    private void appendLoaiThuFilter(StringBuilder sql, String alias) {
        switch (loaiThuFilter) {
            case FINE -> sql.append(" AND ").append(alias)
                    .append(".LoaiThu IN (N'PHAT_TRE_HAN', N'LAM_MAT_SACH', N'HU_HONG_SACH')");
            case CARD -> sql.append(" AND ").append(alias)
                    .append(".LoaiThu IN (N'LE_PHI_THE', N'GIA_HAN_THE', N'CAP_LAI_THE')");
            case OTHER -> sql.append(" AND ").append(alias)
                    .append(".LoaiThu = N'KHAC'");
            case ALL -> {
                // không thêm điều kiện
            }
        }
    }

    // ===========================================================
    // DASHBOARD
    // ===========================================================

    private void loadDashboard() {
        loadDashboardFineAndRevenue();
        loadDashboardFineDebtTotal();
    }

    private void loadDashboardFineAndRevenue() {
        double tongPhat = 0;
        double thuPhat  = 0;
        double thuThe   = 0;
        double thuKhac  = 0;
        double thuTong  = 0;

        // 1. Tổng phạt phát sinh trong khoảng (CT_PhieuMuon.TienPhat)
        StringBuilder sqlFine = new StringBuilder("""
                SELECT SUM(ct.TienPhat) AS TongPhat
                FROM CT_PhieuMuon ct
                JOIN PhieuMuon pm ON pm.PhieuMuonID = ct.PhieuMuonID
                JOIN DocGia dg ON dg.DocGiaID = pm.DocGiaID
                WHERE ct.TienPhat > 0
                """);
        List<Object> paramsFine = new ArrayList<>();
        appendFineDateRange(sqlFine, paramsFine, "ct.NgayTra"); // theo ngày phát sinh phạt
        appendDocGiaFilter(sqlFine, paramsFine, "dg");

        // 2. Thu nhập các loại trong khoảng (PhieuThu + CT_PhieuThu)
        StringBuilder sqlRev = new StringBuilder("""
                SELECT
                    SUM(CASE WHEN ct.LoaiThu IN (N'PHAT_TRE_HAN', N'LAM_MAT_SACH', N'HU_HONG_SACH') THEN ct.SoTien ELSE 0 END) AS ThuPhat,
                    SUM(CASE WHEN ct.LoaiThu IN (N'LE_PHI_THE', N'GIA_HAN_THE', N'CAP_LAI_THE') THEN ct.SoTien ELSE 0 END) AS ThuThe,
                    SUM(CASE WHEN ct.LoaiThu = N'KHAC' THEN ct.SoTien ELSE 0 END) AS ThuKhac,
                    SUM(ct.SoTien) AS ThuTong
                FROM CT_PhieuThu ct
                JOIN PhieuThu pt ON pt.PhieuThuID = ct.PhieuThuID
                JOIN DocGia dg ON dg.DocGiaID = pt.DocGiaID
                JOIN NhanVien nv ON nv.NhanVienID = pt.NhanVienID
                WHERE 1=1
                """);
        List<Object> paramsRev = new ArrayList<>();
        appendRevenueDateRange(sqlRev, paramsRev, "pt.NgayThu");      // theo ngày thu tiền
        appendDocGiaFilter(sqlRev, paramsRev, "dg");
        appendNhanVienFilter(sqlRev, paramsRev, "nv");
        // Dashboard luôn xem tổng tất cả loại thu, không áp dụng cboLoaiThu ở đây

        try (Connection con = JdbcHelper.getConnection()) {
            // Fine
            try (PreparedStatement ps = con.prepareStatement(sqlFine.toString())) {
                for (int i = 0; i < paramsFine.size(); i++) {
                    ps.setObject(i + 1, paramsFine.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        tongPhat = rs.getDouble("TongPhat");
                    }
                }
            }

            // Revenue
            try (PreparedStatement ps = con.prepareStatement(sqlRev.toString())) {
                for (int i = 0; i < paramsRev.size(); i++) {
                    ps.setObject(i + 1, paramsRev.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        thuPhat = rs.getDouble("ThuPhat");
                        thuThe  = rs.getDouble("ThuThe");
                        thuKhac = rs.getDouble("ThuKhac");
                        thuTong = rs.getDouble("ThuTong");
                    }
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi dashboard phạt & thu: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }

        lblTongPhatPhatSinh.setText(formatMoney(tongPhat));
        lblThuPhat.setText(formatMoney(thuPhat));
        lblThuPhiThe.setText(formatMoney(thuThe));
        lblThuKhac.setText(formatMoney(thuKhac));
        lblThuTong.setText(formatMoney(thuTong));
    }

    private void loadDashboardFineDebtTotal() {
        double tongPhat = 0;
        double tongThu  = 0;

        String sql = """
                SELECT
                    ISNULL(f.TotalFine, 0) AS TongPhat,
                    ISNULL(p.TotalPaid, 0) AS TongThu
                FROM
                (
                    SELECT SUM(ct.TienPhat) AS TotalFine
                    FROM CT_PhieuMuon ct
                ) f
                CROSS JOIN
                (
                    SELECT SUM(ct2.SoTien) AS TotalPaid
                    FROM CT_PhieuThu ct2
                    JOIN PhieuThu pt2 ON pt2.PhieuThuID = ct2.PhieuThuID
                    WHERE ct2.LoaiThu IN (N'PHAT_TRE_HAN', N'LAM_MAT_SACH', N'HU_HONG_SACH')
                ) p
                """;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                tongPhat = rs.getDouble("TongPhat");
                tongThu  = rs.getDouble("TongThu");
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi dashboard nợ phạt tổng: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }

        double noPhat = tongPhat - tongThu;
        lblNoPhatTong.setText(formatMoney(noPhat));
    }

    // ===========================================================
    // TAB 1 – DATA
    // ===========================================================

    private void loadRevenueByType() {
        clearTable(modelRevenueByType);

        StringBuilder sql = new StringBuilder("""
                SELECT ct.LoaiThu,
                       COUNT(*) AS SoLan,
                       SUM(ct.SoTien) AS TongTien
                FROM CT_PhieuThu ct
                JOIN PhieuThu pt ON pt.PhieuThuID = ct.PhieuThuID
                JOIN DocGia dg ON dg.DocGiaID = pt.DocGiaID
                JOIN NhanVien nv ON nv.NhanVienID = pt.NhanVienID
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        appendRevenueDateRange(sql, params, "pt.NgayThu");
        appendDocGiaFilter(sql, params, "dg");
        appendNhanVienFilter(sql, params, "nv");
        appendLoaiThuFilter(sql, "ct");
        sql.append(" GROUP BY ct.LoaiThu ORDER BY ct.LoaiThu");

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String loai = rs.getNString("LoaiThu");
                    long soLan  = rs.getLong("SoLan");
                    double tong = rs.getDouble("TongTien");

                    modelRevenueByType.addRow(new Object[]{
                            loai,
                            soLan,
                            formatMoney(tong)
                    });
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi tổng hợp thu theo loại: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadRevenueByDate() {
        clearTable(modelRevenueByDate);

        StringBuilder sql = new StringBuilder("""
                SELECT
                    CAST(pt.NgayThu AS DATE) AS Ngay,
                    SUM(CASE WHEN ct.LoaiThu IN (N'PHAT_TRE_HAN', N'LAM_MAT_SACH', N'HU_HONG_SACH') THEN ct.SoTien ELSE 0 END) AS ThuPhat,
                    SUM(CASE WHEN ct.LoaiThu IN (N'LE_PHI_THE', N'GIA_HAN_THE', N'CAP_LAI_THE') THEN ct.SoTien ELSE 0 END) AS ThuThe,
                    SUM(CASE WHEN ct.LoaiThu = N'KHAC' THEN ct.SoTien ELSE 0 END) AS ThuKhac,
                    SUM(ct.SoTien) AS ThuTong
                FROM CT_PhieuThu ct
                JOIN PhieuThu pt ON pt.PhieuThuID = ct.PhieuThuID
                JOIN DocGia dg ON dg.DocGiaID = pt.DocGiaID
                JOIN NhanVien nv ON nv.NhanVienID = pt.NhanVienID
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        appendRevenueDateRange(sql, params, "pt.NgayThu");
        appendDocGiaFilter(sql, params, "dg");
        appendNhanVienFilter(sql, params, "nv");
        appendLoaiThuFilter(sql, "ct");
        sql.append("""
                GROUP BY CAST(pt.NgayThu AS DATE)
                ORDER BY Ngay
                """);

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date d = rs.getDate("Ngay");
                    if (d == null) continue;
                    LocalDate ngay = d.toLocalDate();

                    double thuPhat = rs.getDouble("ThuPhat");
                    double thuThe  = rs.getDouble("ThuThe");
                    double thuKhac = rs.getDouble("ThuKhac");
                    double thuTong = rs.getDouble("ThuTong");

                    modelRevenueByDate.addRow(new Object[]{
                            ngay,
                            formatMoney(thuPhat),
                            formatMoney(thuThe),
                            formatMoney(thuKhac),
                            formatMoney(thuTong)
                    });
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi thu theo ngày: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadReceiptDetail() {
        clearTable(modelReceiptDetail);

        StringBuilder sql = new StringBuilder("""
                SELECT
                    pt.NgayThu,
                    pt.MaPhieuThu,
                    ct.LoaiThu,
                    dg.MaDocGia,
                    dg.HoTen,
                    ct.SoTien,
                    nv.MaNhanVien,
                    nv.HoTen AS TenNV,
                    ct.GhiChu
                FROM CT_PhieuThu ct
                JOIN PhieuThu pt ON pt.PhieuThuID = ct.PhieuThuID
                JOIN DocGia dg ON dg.DocGiaID = pt.DocGiaID
                JOIN NhanVien nv ON nv.NhanVienID = pt.NhanVienID
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        appendRevenueDateRange(sql, params, "pt.NgayThu");
        appendDocGiaFilter(sql, params, "dg");
        appendNhanVienFilter(sql, params, "nv");
        appendLoaiThuFilter(sql, "ct");
        sql.append(" ORDER BY pt.NgayThu DESC, pt.PhieuThuID DESC");

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp dNgay = rs.getTimestamp("NgayThu");
                    LocalDate ngay = dNgay != null ? LocalDate.from(dNgay.toLocalDateTime()) : null;

                    String maPT   = rs.getString("MaPhieuThu");
                    String loai   = rs.getNString("LoaiThu");
                    String maDG   = rs.getString("MaDocGia");
                    String tenDG  = rs.getNString("HoTen");
                    double soTien = rs.getDouble("SoTien");
                    String maNV   = rs.getString("MaNhanVien");
                    String tenNV  = rs.getNString("TenNV");
                    String ghiChu = rs.getNString("GhiChu");

                    modelReceiptDetail.addRow(new Object[]{
                            ngay,
                            maPT,
                            loai,
                            maDG + " - " + tenDG,
                            formatMoney(soTien),
                            maNV + " - " + tenNV,
                            ghiChu
                    });
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc chi tiết phiếu thu: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ===========================================================
    // TAB 2 – DATA
    // ===========================================================

    private void loadFineGenerated() {
        clearTable(modelFineGenerated);

        StringBuilder sql = new StringBuilder("""
                SELECT
                    pm.PhieuMuonID,
                    pm.MaPhieu,
                    dg.MaDocGia,
                    dg.HoTen,
                    pm.NgayMuon,
                    pm.HanTra,
                    MAX(ct.NgayTra) AS NgayTraCuoi,
                    SUM(ct.TienPhat) AS TongTienPhat,
                    SUM(CASE WHEN ct.TienPhat > 0 THEN 1 ELSE 0 END) AS SoCuonBiPhat
                FROM CT_PhieuMuon ct
                JOIN PhieuMuon pm ON pm.PhieuMuonID = ct.PhieuMuonID
                JOIN DocGia dg ON dg.DocGiaID = pm.DocGiaID
                WHERE ct.TienPhat > 0
                """);
        List<Object> params = new ArrayList<>();
        appendFineDateRange(sql, params, "ct.NgayTra");
        appendDocGiaFilter(sql, params, "dg");
        sql.append("""
                GROUP BY pm.PhieuMuonID, pm.MaPhieu, dg.MaDocGia, dg.HoTen, pm.NgayMuon, pm.HanTra
                ORDER BY pm.NgayMuon DESC, pm.PhieuMuonID DESC
                """);

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String maPhieu = rs.getString("MaPhieu");
                    String maDG    = rs.getString("MaDocGia");
                    String tenDG   = rs.getNString("HoTen");
                    Date dNM       = rs.getDate("NgayMuon");
                    Date dHT       = rs.getDate("HanTra");
                    Date dNTC      = rs.getDate("NgayTraCuoi");
                    double tong    = rs.getDouble("TongTienPhat");
                    long soCuon    = rs.getLong("SoCuonBiPhat");

                    LocalDate ngayMuon    = dNM != null ? dNM.toLocalDate() : null;
                    LocalDate hanTra      = dHT != null ? dHT.toLocalDate() : null;
                    LocalDate ngayTraCuoi = dNTC != null ? dNTC.toLocalDate() : null;

                    modelFineGenerated.addRow(new Object[]{
                            maPhieu,
                            maDG + " - " + tenDG,
                            ngayMuon,
                            hanTra,
                            ngayTraCuoi,
                            formatMoney(tong),
                            soCuon
                    });
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc phạt phát sinh: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadFinePaid() {
        clearTable(modelFinePaid);

        StringBuilder sql = new StringBuilder("""
                SELECT
                    pt.NgayThu,
                    pt.MaPhieuThu,
                    pm.MaPhieu AS MaPhieuMuon,
                    dg.MaDocGia,
                    dg.HoTen,
                    ct.LoaiThu,
                    ct.SoTien,
                    nv.MaNhanVien,
                    nv.HoTen AS TenNV,
                    ct.GhiChu
                FROM CT_PhieuThu ct
                JOIN PhieuThu pt ON pt.PhieuThuID = ct.PhieuThuID
                JOIN DocGia dg ON dg.DocGiaID = pt.DocGiaID
                JOIN NhanVien nv ON nv.NhanVienID = pt.NhanVienID
                LEFT JOIN PhieuMuon pm ON pm.PhieuMuonID = ct.PhieuMuonID
                WHERE ct.LoaiThu IN (N'PHAT_TRE_HAN', N'LAM_MAT_SACH', N'HU_HONG_SACH')
                """);
        List<Object> params = new ArrayList<>();
        appendRevenueDateRange(sql, params, "pt.NgayThu");
        appendDocGiaFilter(sql, params, "dg");
        appendNhanVienFilter(sql, params, "nv");
        sql.append(" ORDER BY pt.NgayThu DESC, pt.PhieuThuID DESC");

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp dNgay   = rs.getTimestamp("NgayThu");
                    LocalDate ngay = dNgay != null ? LocalDate.from(dNgay.toLocalDateTime()) : null;
                    String maPT  = rs.getString("MaPhieuThu");
                    String maPM  = rs.getString("MaPhieuMuon");
                    String maDG  = rs.getString("MaDocGia");
                    String tenDG = rs.getNString("HoTen");
                    String loai  = rs.getNString("LoaiThu");
                    double soTien= rs.getDouble("SoTien");
                    String maNV  = rs.getString("MaNhanVien");
                    String tenNV = rs.getNString("TenNV");
                    String ghiChu= rs.getNString("GhiChu");

                    modelFinePaid.addRow(new Object[]{
                            ngay,
                            maPT,
                            maPM,
                            maDG + " - " + tenDG,
                            loai,
                            formatMoney(soTien),
                            maNV + " - " + tenNV,
                            ghiChu
                    });
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc phạt đã thu: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadFineDebtByReader() {
        clearTable(modelFineDebtByReader);

        StringBuilder sql = new StringBuilder("""
                SELECT
                    dg.MaDocGia,
                    dg.HoTen,
                    ISNULL(f.TotalFine, 0) AS TongPhat,
                    ISNULL(p.TotalPaid, 0) AS TongThu,
                    ISNULL(f.TotalFine, 0) - ISNULL(p.TotalPaid, 0) AS NoPhat
                FROM DocGia dg
                LEFT JOIN (
                    SELECT pm.DocGiaID, SUM(ct.TienPhat) AS TotalFine
                    FROM PhieuMuon pm
                    JOIN CT_PhieuMuon ct ON ct.PhieuMuonID = pm.PhieuMuonID
                    WHERE ct.TienPhat > 0
                    GROUP BY pm.DocGiaID
                ) f ON f.DocGiaID = dg.DocGiaID
                LEFT JOIN (
                    SELECT pt.DocGiaID, SUM(ct2.SoTien) AS TotalPaid
                    FROM PhieuThu pt
                    JOIN CT_PhieuThu ct2 ON ct2.PhieuThuID = pt.PhieuThuID
                    WHERE ct2.LoaiThu IN (N'PHAT_TRE_HAN', N'LAM_MAT_SACH', N'HU_HONG_SACH')
                    GROUP BY pt.DocGiaID
                ) p ON p.DocGiaID = dg.DocGiaID
                WHERE (ISNULL(f.TotalFine,0) > 0 OR ISNULL(p.TotalPaid,0) > 0)
                """);
        List<Object> params = new ArrayList<>();
        appendDocGiaFilter(sql, params, "dg");
        sql.append(" ORDER BY NoPhat DESC, TongPhat DESC");

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String maDG   = rs.getString("MaDocGia");
                    String hoTen  = rs.getNString("HoTen");
                    double tongPh = rs.getDouble("TongPhat");
                    double tongThu= rs.getDouble("TongThu");
                    double noPhat = rs.getDouble("NoPhat");

                    modelFineDebtByReader.addRow(new Object[]{
                            maDG,
                            hoTen,
                            formatMoney(tongPh),
                            formatMoney(tongThu),
                            formatMoney(noPhat)
                    });
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi nợ phạt theo độc giả: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ===========================================================
    // TAB 3 – DATA
    // ===========================================================

    private void loadRevenueByStaff() {
        clearTable(modelRevenueByStaff);

        StringBuilder sql = new StringBuilder("""
                SELECT
                    nv.NhanVienID,
                    nv.MaNhanVien,
                    nv.HoTen,
                    SUM(CASE WHEN ct.LoaiThu IN (N'PHAT_TRE_HAN', N'LAM_MAT_SACH', N'HU_HONG_SACH') THEN ct.SoTien ELSE 0 END) AS ThuPhat,
                    SUM(CASE WHEN ct.LoaiThu IN (N'LE_PHI_THE', N'GIA_HAN_THE', N'CAP_LAI_THE') THEN ct.SoTien ELSE 0 END) AS ThuThe,
                    SUM(CASE WHEN ct.LoaiThu = N'KHAC' THEN ct.SoTien ELSE 0 END) AS ThuKhac,
                    SUM(ct.SoTien) AS ThuTong
                FROM CT_PhieuThu ct
                JOIN PhieuThu pt ON pt.PhieuThuID = ct.PhieuThuID
                JOIN DocGia dg ON dg.DocGiaID = pt.DocGiaID
                JOIN NhanVien nv ON nv.NhanVienID = pt.NhanVienID
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        appendRevenueDateRange(sql, params, "pt.NgayThu");
        appendDocGiaFilter(sql, params, "dg");
        appendNhanVienFilter(sql, params, "nv");
        appendLoaiThuFilter(sql, "ct");
        sql.append("""
                GROUP BY nv.NhanVienID, nv.MaNhanVien, nv.HoTen
                ORDER BY ThuTong DESC, nv.NhanVienID
                """);

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int nvId       = rs.getInt("NhanVienID");
                    String maNV    = rs.getString("MaNhanVien");
                    String tenNV   = rs.getNString("HoTen");
                    double thuPhat = rs.getDouble("ThuPhat");
                    double thuThe  = rs.getDouble("ThuThe");
                    double thuKhac = rs.getDouble("ThuKhac");
                    double thuTong = rs.getDouble("ThuTong");

                    modelRevenueByStaff.addRow(new Object[]{
                            maNV,
                            tenNV,
                            formatMoney(thuPhat),
                            formatMoney(thuThe),
                            formatMoney(thuKhac),
                            formatMoney(thuTong)
                    });
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi tổng hợp thu theo nhân viên: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadStaffReceiptDetail() {
        clearTable(modelStaffReceiptDetail);

        int row = tblRevenueByStaff.getSelectedRow();
        if (row < 0) return;
        row = tblRevenueByStaff.convertRowIndexToModel(row);

        String maNV = (String) modelRevenueByStaff.getValueAt(row, 0);

        StringBuilder sql = new StringBuilder("""
                SELECT
                    pt.NgayThu,
                    pt.MaPhieuThu,
                    ct.LoaiThu,
                    dg.MaDocGia,
                    dg.HoTen,
                    ct.SoTien,
                    ct.GhiChu
                FROM CT_PhieuThu ct
                JOIN PhieuThu pt ON pt.PhieuThuID = ct.PhieuThuID
                JOIN DocGia dg ON dg.DocGiaID = pt.DocGiaID
                JOIN NhanVien nv ON nv.NhanVienID = pt.NhanVienID
                WHERE nv.MaNhanVien = ?
                """);

        List<Object> params = new ArrayList<>();
        params.add(maNV);
        appendRevenueDateRange(sql, params, "pt.NgayThu");
        sql.append(" ORDER BY pt.NgayThu DESC, pt.PhieuThuID DESC");

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp dNgay   = rs.getTimestamp("NgayThu");
                    LocalDate ngay = dNgay != null ? LocalDate.from(dNgay.toLocalDateTime()) : null;
                    String maPT  = rs.getString("MaPhieuThu");
                    String loai  = rs.getNString("LoaiThu");
                    String maDG  = rs.getString("MaDocGia");
                    String tenDG = rs.getNString("HoTen");
                    double soTien= rs.getDouble("SoTien");
                    String ghiChu= rs.getNString("GhiChu");

                    modelStaffReceiptDetail.addRow(new Object[]{
                            ngay,
                            maPT,
                            loai,
                            maDG + " - " + tenDG,
                            formatMoney(soTien),
                            ghiChu
                    });
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi chi tiết thu theo nhân viên: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ===========================================================
    // TAB 4 – DATA
    // ===========================================================

    private void loadRevenueByReaderSummary() {
        clearTable(modelRevenueByReader);

        String sql = """
                SELECT
                    dg.DocGiaID,
                    dg.MaDocGia,
                    dg.HoTen,
                    ISNULL(f.SoPhieu, 0) AS SoPhieuMuon,
                    ISNULL(f.TotalFine, 0) AS TongPhatPhatSinh,
                    ISNULL(r.ThuPhat, 0) AS ThuPhat,
                    ISNULL(r.ThuThe, 0) AS ThuPhiThe,
                    ISNULL(r.ThuKhac, 0) AS ThuKhac,
                    ISNULL(r.TongThu, 0) AS TongThu
                FROM DocGia dg
                LEFT JOIN (
                    SELECT
                        pm.DocGiaID,
                        COUNT(DISTINCT pm.PhieuMuonID) AS SoPhieu,
                        SUM(ct.TienPhat) AS TotalFine
                    FROM PhieuMuon pm
                    LEFT JOIN CT_PhieuMuon ct ON ct.PhieuMuonID = pm.PhieuMuonID
                    GROUP BY pm.DocGiaID
                ) f ON f.DocGiaID = dg.DocGiaID
                LEFT JOIN (
                    SELECT
                        pt.DocGiaID,
                        SUM(CASE WHEN ct.LoaiThu IN (N'PHAT_TRE_HAN', N'LAM_MAT_SACH', N'HU_HONG_SACH') THEN ct.SoTien ELSE 0 END) AS ThuPhat,
                        SUM(CASE WHEN ct.LoaiThu IN (N'LE_PHI_THE', N'GIA_HAN_THE', N'CAP_LAI_THE') THEN ct.SoTien ELSE 0 END) AS ThuThe,
                        SUM(CASE WHEN ct.LoaiThu = N'KHAC' THEN ct.SoTien ELSE 0 END) AS ThuKhac,
                        SUM(ct.SoTien) AS TongThu
                    FROM CT_PhieuThu ct
                    JOIN PhieuThu pt ON pt.PhieuThuID = ct.PhieuThuID
                    GROUP BY pt.DocGiaID
                ) r ON r.DocGiaID = dg.DocGiaID
                WHERE (ISNULL(f.TotalFine,0) > 0 OR ISNULL(r.TongThu,0) > 0)
                """;
        StringBuilder sb = new StringBuilder(sql);
        List<Object> params = new ArrayList<>();
        appendDocGiaFilter(sb, params, "dg");
        String finalSql = sb.append(" ORDER BY (ISNULL(f.TotalFine,0) - ISNULL(r.ThuPhat,0)) DESC, r.TongThu DESC")
                .toString();

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(finalSql)) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int docGiaId      = rs.getInt("DocGiaID");
                    String maDG       = rs.getString("MaDocGia");
                    String hoTen      = rs.getNString("HoTen");
                    long soPhieu      = rs.getLong("SoPhieuMuon");
                    double tongPhat   = rs.getDouble("TongPhatPhatSinh");
                    double thuPhat    = rs.getDouble("ThuPhat");
                    double thuThe     = rs.getDouble("ThuPhiThe");
                    double thuKhac    = rs.getDouble("ThuKhac");
                    double tongThu    = rs.getDouble("TongThu");
                    double noPhat     = tongPhat - thuPhat;

                    modelRevenueByReader.addRow(new Object[]{
                            maDG,
                            hoTen,
                            soPhieu,
                            formatMoney(tongPhat),
                            formatMoney(thuPhat),
                            formatMoney(thuThe),
                            formatMoney(thuKhac),
                            formatMoney(tongThu),
                            formatMoney(noPhat)
                    });
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi tổng hợp thu/phạt theo độc giả: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadReaderDetail() {
        clearTable(modelReaderLoanHistory);
        clearTable(modelReaderReceiptHistory);

        int row = tblRevenueByReader.getSelectedRow();
        if (row < 0) return;
        row = tblRevenueByReader.convertRowIndexToModel(row);

        String maDocGia = (String) modelRevenueByReader.getValueAt(row, 0);

        // Lịch sử phiếu mượn
        String sqlLoan = """
                SELECT
                    pm.PhieuMuonID,
                    pm.MaPhieu,
                    pm.NgayMuon,
                    pm.HanTra,
                    MAX(ct.NgayTra) AS NgayTraCuoi,
                    SUM(ct.TienPhat) AS TongPhat
                FROM PhieuMuon pm
                JOIN DocGia dg ON dg.DocGiaID = pm.DocGiaID
                LEFT JOIN CT_PhieuMuon ct ON ct.PhieuMuonID = pm.PhieuMuonID
                WHERE dg.MaDocGia = ?
                GROUP BY pm.PhieuMuonID, pm.MaPhieu, pm.NgayMuon, pm.HanTra
                ORDER BY pm.NgayMuon DESC, pm.PhieuMuonID DESC
                """;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sqlLoan)) {

            ps.setString(1, maDocGia);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String maPM   = rs.getString("MaPhieu");
                    Date dNM      = rs.getDate("NgayMuon");
                    Date dHT      = rs.getDate("HanTra");
                    Date dNTC     = rs.getDate("NgayTraCuoi");
                    double tongPh = rs.getDouble("TongPhat");

                    LocalDate nm  = dNM != null ? dNM.toLocalDate() : null;
                    LocalDate ht  = dHT != null ? dHT.toLocalDate() : null;
                    LocalDate ntc = dNTC != null ? dNTC.toLocalDate() : null;

                    modelReaderLoanHistory.addRow(new Object[]{
                            maPM,
                            nm,
                            ht,
                            ntc,
                            formatMoney(tongPh)
                    });
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi lịch sử phiếu mượn của độc giả: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }

        // Lịch sử phiếu thu
        String sqlReceipt = """
                SELECT
                    pt.NgayThu,
                    pt.MaPhieuThu,
                    ct.LoaiThu,
                    ct.SoTien,
                    nv.MaNhanVien,
                    nv.HoTen AS TenNV,
                    ct.GhiChu
                FROM CT_PhieuThu ct
                JOIN PhieuThu pt ON pt.PhieuThuID = ct.PhieuThuID
                JOIN DocGia dg ON dg.DocGiaID = pt.DocGiaID
                JOIN NhanVien nv ON nv.NhanVienID = pt.NhanVienID
                WHERE dg.MaDocGia = ?
                ORDER BY pt.NgayThu DESC, pt.PhieuThuID DESC
                """;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sqlReceipt)) {

            ps.setString(1, maDocGia);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp dNgay   = rs.getTimestamp("NgayThu");
                    LocalDate ngay = dNgay != null ? LocalDate.from(dNgay.toLocalDateTime()) : null;
                    String maPT  = rs.getString("MaPhieuThu");
                    String loai  = rs.getNString("LoaiThu");
                    double soTien= rs.getDouble("SoTien");
                    String maNV  = rs.getString("MaNhanVien");
                    String tenNV = rs.getNString("TenNV");
                    String ghiChu= rs.getNString("GhiChu");

                    modelReaderReceiptHistory.addRow(new Object[]{
                            ngay,
                            maPT,
                            loai,
                            formatMoney(soTien),
                            maNV + " - " + tenNV,
                            ghiChu
                    });
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi lịch sử phiếu thu của độc giả: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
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

    private String formatMoney(double v) {
        // đơn giản: #,### đ
        long rounded = Math.round(v);
        return String.format("%,d đ", rounded);
    }
}
