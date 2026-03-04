package poly.library.ui.manager;

import poly.library.common.exception.AuthContext;
import poly.library.dao.core.JdbcHelper;
import poly.library.domain.entity.TaiKhoan;
import poly.library.service.impl.ThamSoMuonTraService;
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
import java.math.BigDecimal;
import java.sql.*;
import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.List;

/**
 * Panel "Admin – Quản lý phiếu mượn–trả"
 *
 * Layout:
 *  - NORTH: thanh filter (trạng thái, khoảng ngày, độc giả, nhân viên)
 *  - WEST:  dashboard tổng quan
 *  - CENTER: tab chi tiết
 *      + Tab 1: danh sách phiếu + chi tiết + nút thao tác admin
 *      + Tab 2: cấu hình ThamSoMuonTra (số ngày mượn, số sách tối đa, tiền phạt…)
 */
public class AdminLoanPanel extends JPanel {

    // ======================== CONSTANTS ========================

    private static final String TRANG_THAI_ALL      = "Tất cả";
    private static final String TRANG_THAI_DANGMUON = "ĐANG_MƯỢN";
    private static final String TRANG_THAI_DATRA    = "ĐÃ_TRẢ";
    private static final String TRANG_THAI_QUAHAN   = "QUÁ_HẠN";
    private static final String TRANG_THAI_HUY      = "HUỶ";

    private static final String NGAY_MUON = "Ngày mượn";
    private static final String NGAY_TRA  = "Ngày trả";

    private final ThamSoMuonTraService thamSoMuonTraService = new ThamSoMuonTraService();
    private final LocalDate today = LocalDate.now();

    // ======================== FILTER BAR =======================

    private JComboBox<String> cboTrangThai;
    private JComboBox<String> cboKieuNgay;
    private JTextField txtDateFrom;
    private JTextField txtDateTo;
    private JTextField txtSearchDocGia;
    private JTextField txtSearchNhanVien;
    private JButton btnFilter;
    private JButton btnReset;

    // ======================== DASHBOARD ========================

    private JLabel lblTongPhieu;
    private JLabel lblDangMuon;
    private JLabel lblDaTra;
    private JLabel lblQuaHan;
    private JLabel lblHuy;

    private JTextArea txtTopDocGia;
    private JTextArea txtTopNhanVien;

    // ======================== TAB / TABLES =====================

    private JTabbedPane tabMain;

    // Tab 1 – danh sách phiếu
    private JTable tblPhieuMuon;
    private DefaultTableModel modelPhieuMuon;

    private JTable tblCTPhieu;
    private DefaultTableModel modelCTPhieu;

    // Thông tin chung 1 phiếu
    private JLabel lblMaPhieu;
    private JLabel lblNgayMuon;
    private JLabel lblHanTra;
    private JLabel lblTrangThaiPhieu;
    private JLabel lblDocGia;
    private JLabel lblNhanVien;
    private JLabel lblTongSach;
    private JLabel lblTongPhat;

    // Nút admin
    private JButton btnAdjustDueDate;
    private JButton btnForceClose;
    private JButton btnMarkLostDamaged;
    private JButton btnCancelLoan;
    private JButton btnViewHistory;

    private JLabel lblMessageAdmin;

    // Tab 2 – cấu hình tham số mượn–trả
    private JTextField txtSoNgayMuonToiDa;
    private JTextField txtSoSachMuonToiDa;
    private JTextField txtTienPhatMoiNgay;
    private JTextArea txtGhiChuPolicy;
    private JButton btnSavePolicy;
    private JLabel lblPolicyMessage;

    public AdminLoanPanel() {
        initUI();
        initKeyBindings();
        loadLoanList(); // tải lần đầu với filter "Tất cả"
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
        add(buildCenterArea(), BorderLayout.CENTER);
    }

    private JComponent buildFilterBar() {
        Theme theme = ThemeManager.getTheme();

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);

        cboTrangThai = new JComboBox<>(new String[]{
                TRANG_THAI_ALL,
                TRANG_THAI_DANGMUON,
                TRANG_THAI_DATRA,
                TRANG_THAI_QUAHAN,
                TRANG_THAI_HUY
        });
        cboTrangThai.setFont(theme.typography().bodyFont.deriveFont(13f));

        cboKieuNgay = new JComboBox<>(new String[]{NGAY_MUON, NGAY_TRA});
        cboKieuNgay.setFont(theme.typography().bodyFont.deriveFont(13f));

        txtDateFrom = new JTextField(10);
        txtDateTo   = new JTextField(10);

        txtSearchDocGia   = new JTextField(14);
        txtSearchNhanVien = new JTextField(14);

        btnFilter = new PrimaryButton("Lọc (Enter)");
        btnReset  = new SecondaryButton("Xóa lọc");

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(2, 4, 2, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weighty = 0;

        int col = 0;

        // Trạng thái
        gbc.gridx = col++;
        gbc.gridy = 0;
        gbc.weightx = 0;
        panel.add(new JLabel("Trạng thái:"), gbc);

        gbc.gridx = col++;
        gbc.gridy = 0;
        gbc.weightx = 0.1;
        panel.add(cboTrangThai, gbc);

        // Kiểu ngày
        gbc.gridx = col++;
        gbc.gridy = 0;
        gbc.weightx = 0;
        panel.add(new JLabel("Kiểu ngày:"), gbc);

        gbc.gridx = col++;
        gbc.gridy = 0;
        gbc.weightx = 0.1;
        panel.add(cboKieuNgay, gbc);

        // From
        gbc.gridx = col++;
        gbc.gridy = 0;
        gbc.weightx = 0;
        panel.add(new JLabel("Từ ngày (yyyy-MM-dd):"), gbc);

        gbc.gridx = col++;
        gbc.gridy = 0;
        gbc.weightx = 0.1;
        panel.add(txtDateFrom, gbc);

        // To
        gbc.gridx = col++;
        gbc.gridy = 0;
        gbc.weightx = 0;
        panel.add(new JLabel("Đến ngày:"), gbc);

        gbc.gridx = col++;
        gbc.gridy = 0;
        gbc.weightx = 0.1;
        panel.add(txtDateTo, gbc);

        // Hàng 2: độc giả, nhân viên, nút
        col = 0;
        gbc.gridy = 1;

        gbc.gridx = col++;
        gbc.weightx = 0;
        panel.add(new JLabel("Độc giả (Mã/Tên/SĐT):"), gbc);

        gbc.gridx = col++;
        gbc.weightx = 0.2;
        panel.add(txtSearchDocGia, gbc);

        gbc.gridx = col++;
        gbc.weightx = 0;
        panel.add(new JLabel("Nhân viên:"), gbc);

        gbc.gridx = col++;
        gbc.weightx = 0.2;
        panel.add(txtSearchNhanVien, gbc);

        gbc.gridx = col++;
        gbc.weightx = 0;
        panel.add(btnFilter, gbc);

        gbc.gridx = col++;
        gbc.weightx = 0;
        panel.add(btnReset, gbc);

        // events
        btnFilter.addActionListener(e -> loadLoanList());
        btnReset.addActionListener(e -> resetFilters());
        txtSearchDocGia.addActionListener(e -> loadLoanList());
        txtSearchNhanVien.addActionListener(e -> loadLoanList());
        txtDateFrom.addActionListener(e -> loadLoanList());
        txtDateTo.addActionListener(e -> loadLoanList());

        return panel;
    }

    private JComponent buildCenterArea() {
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setResizeWeight(0.26);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setLeftComponent(buildDashboard());
        split.setRightComponent(buildTabMain());
        return split;
    }

    private JComponent buildDashboard() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(BorderFactory.createTitledBorder("Tổng quan (theo filter)"));

        // Ô 1 – tổng
        JPanel block1 = new JPanel();
        block1.setLayout(new BoxLayout(block1, BoxLayout.Y_AXIS));
        block1.setOpaque(false);
        block1.setBorder(BorderFactory.createTitledBorder("Tổng phiếu"));
        lblTongPhieu = new JLabel("Tổng phiếu: 0");
        block1.add(lblTongPhieu);

        // Ô 2 – theo trạng thái
        JPanel block2 = new JPanel();
        block2.setLayout(new BoxLayout(block2, BoxLayout.Y_AXIS));
        block2.setOpaque(false);
        block2.setBorder(BorderFactory.createTitledBorder("Theo trạng thái"));

        lblDangMuon = new JLabel("Đang mượn: 0");
        lblDaTra    = new JLabel("Đã trả: 0");
        lblQuaHan   = new JLabel("Quá hạn: 0");
        lblHuy      = new JLabel("Huỷ: 0");

        block2.add(lblDangMuon);
        block2.add(lblDaTra);
        block2.add(lblQuaHan);
        block2.add(lblHuy);

        // Ô 3 – top độc giả quá hạn
        JPanel block3 = new JPanel(new BorderLayout());
        block3.setOpaque(false);
        block3.setBorder(BorderFactory.createTitledBorder("Top độc giả quá hạn"));

        txtTopDocGia = new JTextArea(6, 18);
        txtTopDocGia.setEditable(false);
        txtTopDocGia.setLineWrap(true);
        txtTopDocGia.setWrapStyleWord(true);
        JScrollPane spDocGia = new JScrollPane(txtTopDocGia);
        spDocGia.setBorder(BorderFactory.createEmptyBorder());
        block3.add(spDocGia, BorderLayout.CENTER);

        // Ô 4 – top nhân viên
        JPanel block4 = new JPanel(new BorderLayout());
        block4.setOpaque(false);
        block4.setBorder(BorderFactory.createTitledBorder("Top nhân viên lập phiếu"));

        txtTopNhanVien = new JTextArea(6, 18);
        txtTopNhanVien.setEditable(false);
        txtTopNhanVien.setLineWrap(true);
        txtTopNhanVien.setWrapStyleWord(true);
        JScrollPane spNV = new JScrollPane(txtTopNhanVien);
        spNV.setBorder(BorderFactory.createEmptyBorder());
        block4.add(spNV, BorderLayout.CENTER);

        root.add(block1);
        root.add(Box.createVerticalStrut(6));
        root.add(block2);
        root.add(Box.createVerticalStrut(6));
        root.add(block3);
        root.add(Box.createVerticalStrut(6));
        root.add(block4);

        return root;
    }

    private JComponent buildTabMain() {
        Theme theme = ThemeManager.getTheme();

        tabMain = new JTabbedPane();
        tabMain.setFont(theme.typography().bodyFont.deriveFont(13f));
        tabMain.setOpaque(true);
        tabMain.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));

        tabMain.addTab("Danh sách phiếu & thao tác", buildTabLoanAdmin());
        tabMain.addTab("Tham số mượn–trả", buildTabPolicy());

        return tabMain;
    }

    // ========================== TAB 1 =========================

    private JComponent buildTabLoanAdmin() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        // Bảng phiếu (trên)
        modelPhieuMuon = new DefaultTableModel(
                new Object[]{
                        "ID",
                        "Mã phiếu",
                        "Độc giả",
                        "Nhân viên",
                        "Ngày mượn",
                        "Hạn trả",
                        "Ngày trả cuối",
                        "Số cuốn (Đang/Tổng)",
                        "Tổng phạt",
                        "Trạng thái"
                }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return switch (columnIndex) {
                    case 0 -> Integer.class;
                    case 4, 5, 6 -> LocalDate.class;
                    case 8 -> BigDecimal.class;
                    default -> Object.class;
                };
            }
        };
        tblPhieuMuon = new JTable(modelPhieuMuon);
        // ẩn ID
        tblPhieuMuon.getColumnModel().getColumn(0).setMinWidth(0);
        tblPhieuMuon.getColumnModel().getColumn(0).setMaxWidth(0);
        tblPhieuMuon.getColumnModel().getColumn(0).setPreferredWidth(0);
        styleTable(tblPhieuMuon);

        tblPhieuMuon.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadLoanDetails();
            }
        });

        JScrollPane spLoan = new JScrollPane(tblPhieuMuon);
        spLoan.setBorder(BorderFactory.createTitledBorder("Danh sách phiếu mượn–trả"));
        spLoan.getViewport().setOpaque(true);
        spLoan.getViewport().setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));

        // Panel chi tiết + nút (dưới)
        JPanel detailAndActions = new JPanel(new BorderLayout(4, 4));
        detailAndActions.setOpaque(false);

        detailAndActions.add(buildLoanDetailPanel(), BorderLayout.CENTER);
        detailAndActions.add(buildAdminActionBar(), BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, spLoan, detailAndActions);
        split.setResizeWeight(0.55);
        split.setBorder(BorderFactory.createEmptyBorder());

        root.add(split, BorderLayout.CENTER);

        return root;
    }

    private JComponent buildLoanDetailPanel() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel();
        root.setLayout(new BorderLayout(4, 4));
        root.setOpaque(false);

        // Khối A – thông tin chung
        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new GridBagLayout());
        infoPanel.setBorder(BorderFactory.createTitledBorder("Thông tin phiếu"));
        infoPanel.setOpaque(false);

        lblMaPhieu        = new JLabel("Mã phiếu: -");
        lblNgayMuon       = new JLabel("Ngày mượn: -");
        lblHanTra         = new JLabel("Hạn trả: -");
        lblTrangThaiPhieu = new JLabel("Trạng thái: -");
        lblDocGia         = new JLabel("Độc giả: -");
        lblNhanVien       = new JLabel("Nhân viên: -");
        lblTongSach       = new JLabel("Tổng sách: -");
        lblTongPhat       = new JLabel("Tổng phạt: -");

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(2, 4, 2, 4);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.gridx = 0;
        gbc.gridy = 0;
        infoPanel.add(lblMaPhieu, gbc);
        gbc.gridy++;
        infoPanel.add(lblNgayMuon, gbc);
        gbc.gridy++;
        infoPanel.add(lblHanTra, gbc);
        gbc.gridy++;
        infoPanel.add(lblTrangThaiPhieu, gbc);

        gbc.gridx = 1;
        gbc.gridy = 0;
        infoPanel.add(lblDocGia, gbc);
        gbc.gridy++;
        infoPanel.add(lblNhanVien, gbc);
        gbc.gridy++;
        infoPanel.add(lblTongSach, gbc);
        gbc.gridy++;
        infoPanel.add(lblTongPhat, gbc);

        // Khối B – chi tiết từng cuốn
        modelCTPhieu = new DefaultTableModel(
                new Object[]{
                        "CTID",
                        "Mã cuốn",
                        "Tên sách",
                        "Ngày trả",
                        "Số ngày trễ",
                        "Tiền phạt",
                        "Trạng thái sách"
                }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return switch (columnIndex) {
                    case 0 -> Integer.class;
                    case 3 -> LocalDate.class;
                    case 4 -> Integer.class;
                    case 5 -> BigDecimal.class;
                    default -> Object.class;
                };
            }
        };
        tblCTPhieu = new JTable(modelCTPhieu);
        // ẩn CTID nếu thích
        tblCTPhieu.getColumnModel().getColumn(0).setMinWidth(0);
        tblCTPhieu.getColumnModel().getColumn(0).setMaxWidth(0);
        tblCTPhieu.getColumnModel().getColumn(0).setPreferredWidth(0);
        styleTable(tblCTPhieu);

        JScrollPane spCT = new JScrollPane(tblCTPhieu);
        spCT.setBorder(BorderFactory.createTitledBorder("Chi tiết cuốn"));
        spCT.getViewport().setOpaque(true);
        spCT.getViewport().setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(infoPanel, BorderLayout.NORTH);
        top.add(spCT, BorderLayout.CENTER);

        root.add(top, BorderLayout.CENTER);

        return root;
    }

    private JComponent buildAdminActionBar() {
        Theme theme = ThemeManager.getTheme();

        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.setOpaque(false);

        lblMessageAdmin = new JLabel(" ");
        lblMessageAdmin.setFont(theme.typography().captionFont.deriveFont(11.5f));
        lblMessageAdmin.setForeground(Color.RED);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttonPanel.setOpaque(false);

        btnAdjustDueDate    = new SecondaryButton("Sửa hạn trả...");
        btnForceClose       = new PrimaryButton("Chốt phiếu (force close)");
        btnMarkLostDamaged  = new SecondaryButton("Đánh dấu mất/hỏng");
        btnCancelLoan       = new SecondaryButton("Huỷ phiếu mượn");
        btnViewHistory      = new SecondaryButton("Xem log (chưa dùng)");

        buttonPanel.add(btnAdjustDueDate);
        buttonPanel.add(btnForceClose);
        buttonPanel.add(btnMarkLostDamaged);
        buttonPanel.add(btnCancelLoan);
        buttonPanel.add(btnViewHistory);

        panel.add(lblMessageAdmin, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.EAST);

        // events
        btnAdjustDueDate.addActionListener(e -> handleAdjustDueDate());
        btnForceClose.addActionListener(e -> handleForceClose());
        btnMarkLostDamaged.addActionListener(e -> handleMarkLostDamaged());
        btnCancelLoan.addActionListener(e -> handleCancelLoan());
        btnViewHistory.addActionListener(e ->
                JOptionPane.showMessageDialog(this,
                        "Chức năng log thao tác chưa có bảng LogPhieuMuon.\n" +
                                "Bạn có thể thêm sau (tạo bảng log, trigger, v.v.).",
                        "Thông tin", JOptionPane.INFORMATION_MESSAGE)
        );

        return panel;
    }

    // ========================== TAB 2 =========================

    private JComponent buildTabPolicy() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(BorderFactory.createTitledBorder("Tham số mượn–trả hiện tại"));

        txtSoNgayMuonToiDa = new JTextField(10);
        txtSoSachMuonToiDa = new JTextField(10);
        txtTienPhatMoiNgay = new JTextField(10);
        txtGhiChuPolicy     = new JTextArea(4, 30);
        txtGhiChuPolicy.setLineWrap(true);
        txtGhiChuPolicy.setWrapStyleWord(true);

        btnSavePolicy = new PrimaryButton("Lưu tham số");
        lblPolicyMessage = new JLabel(" ");
        lblPolicyMessage.setFont(theme.typography().captionFont.deriveFont(11.5f));
        lblPolicyMessage.setForeground(Color.RED);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        form.add(new JLabel("Số ngày mượn tối đa:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        form.add(txtSoNgayMuonToiDa, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        form.add(new JLabel("Số sách mượn tối đa:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        form.add(txtSoSachMuonToiDa, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        form.add(new JLabel("Tiền phạt mỗi ngày (đ/cuốn):"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        form.add(txtTienPhatMoiNgay, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        form.add(new JLabel("Ghi chú:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        gbc.fill = GridBagConstraints.BOTH;
        JScrollPane spNote = new JScrollPane(txtGhiChuPolicy);
        spNote.setBorder(BorderFactory.createEmptyBorder());
        form.add(spNote, gbc);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.add(lblPolicyMessage, BorderLayout.CENTER);
        JPanel btnWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        btnWrap.setOpaque(false);
        btnWrap.add(btnSavePolicy);
        bottom.add(btnWrap, BorderLayout.EAST);

        root.add(form, BorderLayout.CENTER);
        root.add(bottom, BorderLayout.SOUTH);

        btnSavePolicy.addActionListener(e -> handleSavePolicy());

        loadPolicy();
        return root;
    }

    // ===========================================================
    // KEY BINDINGS
    // ===========================================================

    private void initKeyBindings() {
        InputMap im = getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        ActionMap am = getActionMap();

        // Enter trên panel -> lọc
        im.put(KeyStroke.getKeyStroke("ENTER"), "filter");
        am.put("filter", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (tabMain.getSelectedIndex() == 0) {
                    loadLoanList();
                }
            }
        });

        // Ctrl+P -> lưu policy khi ở tab 2
        im.put(KeyStroke.getKeyStroke("control P"), "savePolicy");
        am.put("savePolicy", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (tabMain.getSelectedIndex() == 1) {
                    handleSavePolicy();
                }
            }
        });
    }

    // ===========================================================
    // LOAD / FILTER LOANS
    // ===========================================================

    private void resetFilters() {
        cboTrangThai.setSelectedItem(TRANG_THAI_ALL);
        cboKieuNgay.setSelectedItem(NGAY_MUON);
        txtDateFrom.setText("");
        txtDateTo.setText("");
        txtSearchDocGia.setText("");
        txtSearchNhanVien.setText("");
        lblMessageAdmin.setText(" ");
        loadLoanList();
    }

    private LocalDate parseDateField(JTextField field, String label) {
        String text = field.getText().trim();
        if (text.isEmpty()) return null;
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(this,
                    label + " không đúng định dạng (yyyy-MM-dd).",
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
            field.requestFocusInWindow();
            return null;
        }
    }

    private void clearTable(DefaultTableModel m) {
        if (m != null) m.setRowCount(0);
    }

    private void loadLoanList() {
        lblMessageAdmin.setText(" ");
        clearTable(modelPhieuMuon);
        clearLoanDetailLabels();
        clearTable(modelCTPhieu);

        LocalDate from = parseDateField(txtDateFrom, "Từ ngày");
        LocalDate to   = parseDateField(txtDateTo,   "Đến ngày");
        if (from == null && !txtDateFrom.getText().trim().isEmpty()) return;
        if (to   == null && !txtDateTo.getText().trim().isEmpty())   return;

        String trangThai = (String) cboTrangThai.getSelectedItem();
        String kieuNgay  = (String) cboKieuNgay.getSelectedItem();
        String kwDocGia  = txtSearchDocGia.getText().trim();
        String kwNV      = txtSearchNhanVien.getText().trim();

        StringBuilder sql = new StringBuilder("""
                SELECT
                    pm.PhieuMuonID,
                    pm.MaPhieu,
                    dg.MaDocGia,
                    dg.HoTen      AS TenDocGia,
                    nv.MaNhanVien,
                    nv.HoTen      AS TenNhanVien,
                    pm.NgayMuon,
                    pm.HanTra,
                    (SELECT MAX(ct.NgayTra)
                     FROM CT_PhieuMuon ct
                     WHERE ct.PhieuMuonID = pm.PhieuMuonID) AS NgayTraCuoi,
                    (SELECT COUNT(*) 
                     FROM CT_PhieuMuon ct
                     WHERE ct.PhieuMuonID = pm.PhieuMuonID) AS TongCuon,
                    (SELECT COUNT(*) 
                     FROM CT_PhieuMuon ct
                     WHERE ct.PhieuMuonID = pm.PhieuMuonID
                       AND ct.NgayTra IS NULL) AS DangMuon,
                    pm.TongTienPhat,
                    pm.TrangThai
                FROM PhieuMuon pm
                JOIN DocGia   dg ON pm.DocGiaID   = dg.DocGiaID
                JOIN NhanVien nv ON pm.NhanVienID = nv.NhanVienID
                WHERE 1=1
                """);

        List<Object> params = new ArrayList<>();

        // Trạng thái
        if (TRANG_THAI_DANGMUON.equals(trangThai)) {
            sql.append(" AND pm.TrangThai = N'DANG_MUON'");
        } else if (TRANG_THAI_DATRA.equals(trangThai)) {
            sql.append(" AND pm.TrangThai = N'DA_TRA'");
        } else if (TRANG_THAI_HUY.equals(trangThai)) {
            sql.append(" AND pm.TrangThai = N'HUY'");
        } else if (TRANG_THAI_QUAHAN.equals(trangThai)) {
            sql.append(" AND pm.TrangThai = N'DANG_MUON' ");
            sql.append(" AND pm.HanTra < CAST(GETDATE() AS DATE)");
        }

        // Ngày
        if (from != null || to != null) {
            if (NGAY_MUON.equals(kieuNgay)) {
                if (from != null) {
                    sql.append(" AND pm.NgayMuon >= ?");
                    params.add(Date.valueOf(from));
                }
                if (to != null) {
                    sql.append(" AND pm.NgayMuon <= ?");
                    params.add(Date.valueOf(to));
                }
            } else { // NGAY_TRA
                if (from != null) {
                    sql.append("""
                            AND EXISTS (SELECT 1 FROM CT_PhieuMuon ct
                                        WHERE ct.PhieuMuonID = pm.PhieuMuonID
                                          AND ct.NgayTra >= ?)
                            """);
                    params.add(Date.valueOf(from));
                }
                if (to != null) {
                    sql.append("""
                            AND EXISTS (SELECT 1 FROM CT_PhieuMuon ct
                                        WHERE ct.PhieuMuonID = pm.PhieuMuonID
                                          AND ct.NgayTra <= ?)
                            """);
                    params.add(Date.valueOf(to));
                }
            }
        }

        // Độc giả
        if (!kwDocGia.isEmpty()) {
            sql.append("""
                    AND (
                        dg.MaDocGia    LIKE ?
                        OR dg.HoTen    LIKE ?
                        OR dg.SoDienThoai LIKE ?
                    )
                    """);
            String pattern = "%" + kwDocGia + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }

        // Nhân viên
        if (!kwNV.isEmpty()) {
            sql.append("""
                    AND (
                        nv.MaNhanVien LIKE ?
                        OR nv.HoTen   LIKE ?
                    )
                    """);
            String pattern = "%" + kwNV + "%";
            params.add(pattern);
            params.add(pattern);
        }

        sql.append(" ORDER BY pm.NgayMuon DESC, pm.PhieuMuonID DESC");

        Map<String, Integer> overdueByReader  = new HashMap<>();
        Map<String, Integer> loanCountByStaff = new HashMap<>();

        int countTotal   = 0;
        int countDang    = 0;
        int countDaTra   = 0;
        int countHuy     = 0;
        int countQuaHan  = 0;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int phieuId = rs.getInt("PhieuMuonID");
                    String maPhieu = rs.getString("MaPhieu");

                    String maDG   = rs.getString("MaDocGia");
                    String tenDG  = rs.getNString("TenDocGia");
                    String maNV   = rs.getString("MaNhanVien");
                    String tenNV  = rs.getNString("TenNhanVien");

                    Date nm  = rs.getDate("NgayMuon");
                    Date ht  = rs.getDate("HanTra");
                    Date ntc = rs.getDate("NgayTraCuoi");

                    int tongCuon   = rs.getInt("TongCuon");
                    int dangMuon   = rs.getInt("DangMuon");
                    BigDecimal phat = rs.getBigDecimal("TongTienPhat");
                    String trang   = rs.getNString("TrangThai");

                    LocalDate ngayMuon  = nm  != null ? nm.toLocalDate()  : null;
                    LocalDate hanTra    = ht  != null ? ht.toLocalDate()  : null;
                    LocalDate ngayTraCuoi = ntc != null ? ntc.toLocalDate() : null;

                    modelPhieuMuon.addRow(new Object[]{
                            phieuId,
                            maPhieu,
                            maDG + " – " + tenDG,
                            maNV + " – " + tenNV,
                            ngayMuon,
                            hanTra,
                            ngayTraCuoi,
                            dangMuon + "/" + tongCuon,
                            phat,
                            trang
                    });

                    countTotal++;
                    if ("DANG_MUON".equalsIgnoreCase(trang)) countDang++;
                    else if ("DA_TRA".equalsIgnoreCase(trang)) countDaTra++;
                    else if ("HUY".equalsIgnoreCase(trang))    countHuy++;

                    boolean overdue = false;
                    if ("DANG_MUON".equalsIgnoreCase(trang) && hanTra != null && hanTra.isBefore(today)) {
                        countQuaHan++;
                        overdue = true;
                    }

                    if (overdue) {
                        String keyDG = maDG + " – " + tenDG;
                        overdueByReader.merge(keyDG, 1, Integer::sum);
                    }

                    String keyNV = maNV + " – " + tenNV;
                    loanCountByStaff.merge(keyNV, 1, Integer::sum);
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc danh sách phiếu mượn: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }

        // Cập nhật dashboard
        lblTongPhieu.setText("Tổng phiếu: " + countTotal);
        lblDangMuon.setText("Đang mượn: " + countDang);
        lblDaTra.setText("Đã trả: " + countDaTra);
        lblHuy.setText("Huỷ: " + countHuy);
        lblQuaHan.setText("Quá hạn: " + countQuaHan);

        txtTopDocGia.setText(buildTopList(overdueByReader, "phiếu quá hạn"));
        txtTopNhanVien.setText(buildTopList(loanCountByStaff, "phiếu lập"));

        if (modelPhieuMuon.getRowCount() > 0) {
            tblPhieuMuon.setRowSelectionInterval(0, 0);
        }
    }

    private String buildTopList(Map<String, Integer> map, String suffix) {
        if (map.isEmpty()) return "(Không có dữ liệu trong phạm vi lọc)";
        return map.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(3)
                .map(e -> e.getKey() + " – " + e.getValue() + " " + suffix)
                .reduce((a, b) -> a + "\n" + b)
                .orElse("");
    }

    private void clearLoanDetailLabels() {
        lblMaPhieu.setText("Mã phiếu: -");
        lblNgayMuon.setText("Ngày mượn: -");
        lblHanTra.setText("Hạn trả: -");
        lblTrangThaiPhieu.setText("Trạng thái: -");
        lblDocGia.setText("Độc giả: -");
        lblNhanVien.setText("Nhân viên: -");
        lblTongSach.setText("Tổng sách: -");
        lblTongPhat.setText("Tổng phạt: -");
    }

    private void loadLoanDetails() {
        clearLoanDetailLabels();
        clearTable(modelCTPhieu);
        lblMessageAdmin.setText(" ");

        int row = tblPhieuMuon.getSelectedRow();
        if (row < 0) return;
        row = tblPhieuMuon.convertRowIndexToModel(row);

        Integer phieuId = (Integer) modelPhieuMuon.getValueAt(row, 0);
        if (phieuId == null) return;

        // Header
        String sqlHeader = """
                SELECT pm.PhieuMuonID, pm.MaPhieu, pm.NgayMuon, pm.HanTra,
                       pm.TongTienPhat, pm.TrangThai,
                       dg.MaDocGia, dg.HoTen AS TenDocGia, dg.SoDienThoai,
                       nv.MaNhanVien, nv.HoTen AS TenNhanVien,
                       (
                           SELECT COUNT(*)
                           FROM CT_PhieuMuon ct
                           WHERE ct.PhieuMuonID = pm.PhieuMuonID
                       ) AS TongCuon
                FROM PhieuMuon pm
                JOIN DocGia   dg ON pm.DocGiaID   = dg.DocGiaID
                JOIN NhanVien nv ON pm.NhanVienID = nv.NhanVienID
                WHERE pm.PhieuMuonID = ?
                """;

        // Detail
        String sqlDetail = """
                SELECT ct.CTPhieuMuonID,
                       cs.MaCuon,
                       s.TieuDe,
                       ct.NgayTra,
                       ct.TienPhat,
                       cs.TrangThai AS TrangThaiCuon,
                       pm.HanTra
                FROM CT_PhieuMuon ct
                JOIN CuonSach cs ON ct.CuonSachID = cs.CuonSachID
                JOIN Sach     s  ON cs.SachID     = s.SachID
                JOIN PhieuMuon pm ON pm.PhieuMuonID = ct.PhieuMuonID
                WHERE ct.PhieuMuonID = ?
                ORDER BY ct.CTPhieuMuonID
                """;

        try (Connection con = JdbcHelper.getConnection()) {

            // header
            try (PreparedStatement ps = con.prepareStatement(sqlHeader)) {
                ps.setInt(1, phieuId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String maPhieu   = rs.getString("MaPhieu");
                        Date nm          = rs.getDate("NgayMuon");
                        Date ht          = rs.getDate("HanTra");
                        BigDecimal phat  = rs.getBigDecimal("TongTienPhat");
                        String trangThai = rs.getNString("TrangThai");

                        String maDG      = rs.getString("MaDocGia");
                        String tenDG     = rs.getNString("TenDocGia");
                        String sdtDG     = rs.getString("SoDienThoai");

                        String maNV      = rs.getString("MaNhanVien");
                        String tenNV     = rs.getNString("TenNhanVien");

                        int tongCuon     = rs.getInt("TongCuon");

                        lblMaPhieu.setText("Mã phiếu: " + maPhieu);
                        lblNgayMuon.setText("Ngày mượn: " +
                                (nm != null ? nm.toLocalDate().toString() : "-"));
                        lblHanTra.setText("Hạn trả: " +
                                (ht != null ? ht.toLocalDate().toString() : "-"));
                        lblTrangThaiPhieu.setText("Trạng thái: " + trangThai);

                        lblDocGia.setText("Độc giả: " +
                                maDG + " – " + tenDG +
                                (sdtDG != null && !sdtDG.isEmpty() ? " (" + sdtDG + ")" : ""));

                        lblNhanVien.setText("Nhân viên: " + maNV + " – " + tenNV);
                        lblTongSach.setText("Tổng sách: " + tongCuon);
                        lblTongPhat.setText("Tổng phạt: " +
                                (phat != null ? phat.toPlainString() + " đ" : "0 đ"));
                    }
                }
            }

            // detail
            clearTable(modelCTPhieu);
            try (PreparedStatement ps = con.prepareStatement(sqlDetail)) {
                ps.setInt(1, phieuId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int ctId         = rs.getInt("CTPhieuMuonID");
                        String maCuon    = rs.getString("MaCuon");
                        String tieuDe    = rs.getNString("TieuDe");
                        Date ngayTraSql  = rs.getDate("NgayTra");
                        BigDecimal tienPhat = rs.getBigDecimal("TienPhat");
                        String trangThaiCuon = rs.getNString("TrangThaiCuon");
                        Date hanTraSql   = rs.getDate("HanTra");

                        LocalDate hanTra = hanTraSql != null ? hanTraSql.toLocalDate() : null;
                        LocalDate ngayTra = ngayTraSql != null ? ngayTraSql.toLocalDate() : null;

                        int soNgayTre = 0;
                        if (hanTra != null) {
                            LocalDate end = (ngayTra != null) ? ngayTra : today;
                            long d = ChronoUnit.DAYS.between(hanTra, end);
                            soNgayTre = (int) Math.max(d, 0);
                        }

                        String trangHienThi;
                        if (ngayTra != null && "SAN_SANG".equalsIgnoreCase(trangThaiCuon)) {
                            trangHienThi = "DA_TRA";
                        } else {
                            trangHienThi = trangThaiCuon;
                        }

                        modelCTPhieu.addRow(new Object[]{
                                ctId,
                                maCuon,
                                tieuDe,
                                ngayTra,
                                soNgayTre,
                                tienPhat,
                                trangHienThi
                        });
                    }
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc chi tiết phiếu: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    // ===========================================================
    // ADMIN ACTIONS
    // ===========================================================

    private Integer getSelectedPhieuId() {
        int row = tblPhieuMuon.getSelectedRow();
        if (row < 0) return null;
        row = tblPhieuMuon.convertRowIndexToModel(row);
        return (Integer) modelPhieuMuon.getValueAt(row, 0);
    }

    private String getSelectedPhieuMa() {
        int row = tblPhieuMuon.getSelectedRow();
        if (row < 0) return null;
        row = tblPhieuMuon.convertRowIndexToModel(row);
        return String.valueOf(modelPhieuMuon.getValueAt(row, 1));
    }

    private TaiKhoan requireCurrentAccount() {
        TaiKhoan acc = AuthContext.getCurrentAccount();
        if (acc == null) {
            JOptionPane.showMessageDialog(this,
                    "Chưa đăng nhập, không xác định được nhân viên.",
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
            return null;
        }
        return acc;
    }

    // --- 1. Sửa hạn trả ---

    private void handleAdjustDueDate() {
        lblMessageAdmin.setText(" ");

        Integer phieuId = getSelectedPhieuId();
        String maPhieu  = getSelectedPhieuMa();
        if (phieuId == null) {
            lblMessageAdmin.setText("Chọn 1 phiếu mượn trong bảng.");
            return;
        }

        String input = JOptionPane.showInputDialog(this,
                "Nhập hạn trả mới (yyyy-MM-dd) cho phiếu " + maPhieu + ":",
                today.toString());
        if (input == null) return;
        input = input.trim();
        if (input.isEmpty()) return;

        LocalDate newDue;
        try {
            newDue = LocalDate.parse(input);
        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(this,
                    "Ngày không đúng định dạng (yyyy-MM-dd).",
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String sql = "UPDATE PhieuMuon SET HanTra = ? WHERE PhieuMuonID = ?";

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(newDue));
            ps.setInt(2, phieuId);
            ps.executeUpdate();

            lblMessageAdmin.setForeground(new Color(0, 128, 0));
            lblMessageAdmin.setText("Đã cập nhật hạn trả mới cho phiếu " + maPhieu + " = " + newDue);

            loadLoanList(); // reload lại để cập nhật bảng + chi tiết

        } catch (SQLException e) {
            lblMessageAdmin.setForeground(Color.RED);
            lblMessageAdmin.setText("Lỗi sửa hạn trả: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // --- 2. Force close (chốt phiếu) ---

    private void handleForceClose() {
        lblMessageAdmin.setText(" ");

        Integer phieuId = getSelectedPhieuId();
        String maPhieu  = getSelectedPhieuMa();
        if (phieuId == null) {
            lblMessageAdmin.setText("Chọn 1 phiếu mượn trong bảng.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Chốt phiếu " + maPhieu + "?\n" +
                        "Hệ thống sẽ đánh dấu toàn bộ sách chưa trả là đã trả ngày hôm nay,\n" +
                        "tính lại tiền phạt cho những cuốn chưa trả, và đặt trạng thái phiếu = ĐÃ_TRẢ.",
                "Xác nhận", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        BigDecimal finePerDay = thamSoMuonTraService.getCurrentConfig().getTienPhatMoiNgay();

        String sqlSelect = """
                SELECT ct.CTPhieuMuonID, ct.NgayTra, ct.TienPhat,
                       ct.CuonSachID, pm.HanTra, cs.TrangThai
                FROM CT_PhieuMuon ct
                JOIN PhieuMuon pm ON pm.PhieuMuonID = ct.PhieuMuonID
                JOIN CuonSach  cs ON cs.CuonSachID  = ct.CuonSachID
                WHERE ct.PhieuMuonID = ?
                """;

        try (Connection con = JdbcHelper.getConnection()) {
            con.setAutoCommit(false);

            BigDecimal newTongPhat = BigDecimal.ZERO;

            try (PreparedStatement psSel = con.prepareStatement(sqlSelect,
                    ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_UPDATABLE)) {
                psSel.setInt(1, phieuId);

                try (ResultSet rs = psSel.executeQuery()) {
                    while (rs.next()) {
                        int ctId       = rs.getInt("CTPhieuMuonID");
                        Date ngayTraSql = rs.getDate("NgayTra");
                        BigDecimal tienPhat = rs.getBigDecimal("TienPhat");
                        int cuonSachId = rs.getInt("CuonSachID");
                        Date hanTraSql = rs.getDate("HanTra");
                        String trangThaiCuon = rs.getNString("TrangThai");

                        LocalDate hanTra = hanTraSql != null ? hanTraSql.toLocalDate() : null;

                        // Nếu chưa trả -> set NgayTra = hôm nay và tính lại phạt
                        if (ngayTraSql == null) {
                            LocalDate ngayTra = today;
                            rs.updateDate("NgayTra", Date.valueOf(ngayTra));

                            if (hanTra != null) {
                                long d = ChronoUnit.DAYS.between(hanTra, ngayTra);
                                long late = Math.max(d, 0);
                                BigDecimal phat = finePerDay.multiply(BigDecimal.valueOf(late));
                                rs.updateBigDecimal("TienPhat", phat);
                                tienPhat = phat;
                            } else {
                                rs.updateBigDecimal("TienPhat", BigDecimal.ZERO);
                                tienPhat = BigDecimal.ZERO;
                            }

                            rs.updateRow();

                            // Cập nhật CuonSach -> SAN_SANG nếu đang mượn
                            if ("DANG_MUON".equalsIgnoreCase(trangThaiCuon)) {
                                try (PreparedStatement psUpdCuon = con.prepareStatement(
                                        "UPDATE CuonSach SET TrangThai = N'SAN_SANG' WHERE CuonSachID = ?")) {
                                    psUpdCuon.setInt(1, cuonSachId);
                                    psUpdCuon.executeUpdate();
                                }
                            }
                        }

                        if (tienPhat != null) {
                            newTongPhat = newTongPhat.add(tienPhat);
                        }
                    }
                }
            }

            try (PreparedStatement psUpdateHeader = con.prepareStatement(
                    "UPDATE PhieuMuon SET TongTienPhat = ?, TrangThai = N'DA_TRA' WHERE PhieuMuonID = ?")) {
                psUpdateHeader.setBigDecimal(1, newTongPhat);
                psUpdateHeader.setInt(2, phieuId);
                psUpdateHeader.executeUpdate();
            }

            con.commit();

            lblMessageAdmin.setForeground(new Color(0, 128, 0));
            lblMessageAdmin.setText("Đã chốt phiếu " + maPhieu +
                    ". Tổng tiền phạt mới: " + newTongPhat.toPlainString() + " đ.");

            loadLoanList();

        } catch (SQLException e) {
            lblMessageAdmin.setForeground(Color.RED);
            lblMessageAdmin.setText("Lỗi chốt phiếu: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // --- 3. Đánh dấu mất / hỏng (theo dòng CT đang chọn) ---

    private void handleMarkLostDamaged() {
        lblMessageAdmin.setText(" ");

        Integer phieuId = getSelectedPhieuId();
        String maPhieu  = getSelectedPhieuMa();
        if (phieuId == null) {
            lblMessageAdmin.setText("Chọn 1 phiếu trong bảng.");
            return;
        }

        int row = tblCTPhieu.getSelectedRow();
        if (row < 0) {
            lblMessageAdmin.setText("Chọn 1 dòng chi tiết cuốn trong bảng dưới.");
            return;
        }
        row = tblCTPhieu.convertRowIndexToModel(row);

        Integer ctId  = (Integer) modelCTPhieu.getValueAt(row, 0);
        String maCuon = String.valueOf(modelCTPhieu.getValueAt(row, 1));

        Object[] options = {"Mất (MAT)", "Hư hỏng (HU_HONG)", "Huỷ"};
        int choice = JOptionPane.showOptionDialog(this,
                "Đánh dấu cuốn " + maCuon + " thuộc phiếu " + maPhieu + " là:",
                "Đánh dấu mất/hỏng",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.WARNING_MESSAGE,
                null,
                options,
                options[0]);

        if (choice == 2 || choice == JOptionPane.CLOSED_OPTION) return;

        String newStatus = (choice == 0) ? "MAT" : "HU_HONG";

        String sqlSelectCuon = "SELECT CuonSachID FROM CT_PhieuMuon WHERE CTPhieuMuonID = ?";
        String sqlUpdateCuon = "UPDATE CuonSach SET TrangThai = ? WHERE CuonSachID = ?";

        try (Connection con = JdbcHelper.getConnection()) {
            con.setAutoCommit(false);

            int cuonId;
            try (PreparedStatement ps = con.prepareStatement(sqlSelectCuon)) {
                ps.setInt(1, ctId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        con.rollback();
                        lblMessageAdmin.setText("Không tìm thấy cuốn sách tương ứng.");
                        return;
                    }
                    cuonId = rs.getInt("CuonSachID");
                }
            }

            try (PreparedStatement ps = con.prepareStatement(sqlUpdateCuon)) {
                ps.setNString(1, newStatus);
                ps.setInt(2, cuonId);
                ps.executeUpdate();
            }

            con.commit();

            lblMessageAdmin.setForeground(new Color(0, 128, 0));
            lblMessageAdmin.setText("Đã đánh dấu cuốn " + maCuon + " là " + newStatus + ".");

            loadLoanDetails(); // reload CT của phiếu
            loadLoanList();    // optional: để update trạng thái tổng nếu bạn có logic

        } catch (SQLException e) {
            lblMessageAdmin.setForeground(Color.RED);
            lblMessageAdmin.setText("Lỗi đánh dấu mất/hỏng: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // --- 4. Huỷ phiếu mượn ---

    private void handleCancelLoan() {
        lblMessageAdmin.setText(" ");

        Integer phieuId = getSelectedPhieuId();
        String maPhieu  = getSelectedPhieuMa();
        if (phieuId == null) {
            lblMessageAdmin.setText("Chọn 1 phiếu trong bảng.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Huỷ phiếu " + maPhieu + "?\n" +
                        "- Chỉ nên dùng khi phiếu nhập nhầm, chưa có cuốn nào trả.\n" +
                        "- Hệ thống sẽ trả trạng thái các cuốn về SAN_SANG và đặt phiếu = HUY.",
                "Xác nhận huỷ phiếu",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        String reason = JOptionPane.showInputDialog(this,
                "Lý do huỷ phiếu (ghi vào GhiChu của phiếu):", "");
        if (reason == null) return;

        String sqlCheckTra = "SELECT COUNT(*) AS SoTra FROM CT_PhieuMuon WHERE PhieuMuonID = ? AND NgayTra IS NOT NULL";
        String sqlCheckPhat = "SELECT TongTienPhat, TrangThai FROM PhieuMuon WHERE PhieuMuonID = ?";
        String sqlUpdateCuon = """
                UPDATE CuonSach
                SET TrangThai = N'SAN_SANG'
                WHERE CuonSachID IN (
                    SELECT CuonSachID FROM CT_PhieuMuon WHERE PhieuMuonID = ?
                )
                """;
        String sqlUpdatePhieu = """
                UPDATE PhieuMuon
                SET TrangThai = N'HUY',
                    GhiChu    = ?
                WHERE PhieuMuonID = ?
                """;

        try (Connection con = JdbcHelper.getConnection()) {
            con.setAutoCommit(false);

            int soTra = 0;
            try (PreparedStatement ps = con.prepareStatement(sqlCheckTra)) {
                ps.setInt(1, phieuId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        soTra = rs.getInt("SoTra");
                    }
                }
            }

            BigDecimal tongPhat = BigDecimal.ZERO;
            String trangThai = "";
            try (PreparedStatement ps = con.prepareStatement(sqlCheckPhat)) {
                ps.setInt(1, phieuId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        tongPhat = rs.getBigDecimal("TongTienPhat");
                        trangThai = rs.getNString("TrangThai");
                    }
                }
            }

            if (soTra > 0 || (tongPhat != null && tongPhat.compareTo(BigDecimal.ZERO) > 0)) {
                con.rollback();
                lblMessageAdmin.setForeground(Color.RED);
                lblMessageAdmin.setText("Không thể huỷ: phiếu đã có sách trả hoặc đã có tiền phạt.");
                return;
            }

            if (!"DANG_MUON".equalsIgnoreCase(trangThai)) {
                con.rollback();
                lblMessageAdmin.setForeground(Color.RED);
                lblMessageAdmin.setText("Chỉ huỷ phiếu đang ở trạng thái ĐANG_MƯỢN.");
                return;
            }

            try (PreparedStatement ps = con.prepareStatement(sqlUpdateCuon)) {
                ps.setInt(1, phieuId);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = con.prepareStatement(sqlUpdatePhieu)) {
                ps.setNString(1, reason);
                ps.setInt(2, phieuId);
                ps.executeUpdate();
            }

            con.commit();

            lblMessageAdmin.setForeground(new Color(0, 128, 0));
            lblMessageAdmin.setText("Đã huỷ phiếu " + maPhieu + ". Lý do: " + reason);

            loadLoanList();

        } catch (SQLException e) {
            lblMessageAdmin.setForeground(Color.RED);
            lblMessageAdmin.setText("Lỗi huỷ phiếu: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ===========================================================
    // POLICY (ThamSoMuonTra)
    // ===========================================================

    private void loadPolicy() {
        lblPolicyMessage.setText(" ");
        String sql = """
                SELECT TOP 1 Id, SoNgayMuonToiDa, SoSachMuonToiDa, TienPhatMoiNgay, GhiChu
                FROM ThamSoMuonTra
                ORDER BY ApDungTuNgay DESC, Id DESC
                """;
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                int soNgay  = rs.getInt("SoNgayMuonToiDa");
                int soSach  = rs.getInt("SoSachMuonToiDa");
                BigDecimal phat = rs.getBigDecimal("TienPhatMoiNgay");
                String ghiChu   = rs.getNString("GhiChu");

                txtSoNgayMuonToiDa.setText(String.valueOf(soNgay));
                txtSoSachMuonToiDa.setText(String.valueOf(soSach));
                txtTienPhatMoiNgay.setText(phat != null ? phat.toPlainString() : "");
                txtGhiChuPolicy.setText(ghiChu != null ? ghiChu : "");
            } else {
                txtSoNgayMuonToiDa.setText("14");
                txtSoSachMuonToiDa.setText("5");
                txtTienPhatMoiNgay.setText("2000");
                txtGhiChuPolicy.setText("Mặc định.");
            }

        } catch (SQLException e) {
            lblPolicyMessage.setForeground(Color.RED);
            lblPolicyMessage.setText("Lỗi đọc tham số: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void handleSavePolicy() {
        lblPolicyMessage.setText(" ");

        int soNgay, soSach;
        BigDecimal phat;

        try {
            soNgay = Integer.parseInt(txtSoNgayMuonToiDa.getText().trim());
            if (soNgay <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            lblPolicyMessage.setForeground(Color.RED);
            lblPolicyMessage.setText("Số ngày mượn tối đa phải là số nguyên > 0.");
            txtSoNgayMuonToiDa.requestFocusInWindow();
            return;
        }

        try {
            soSach = Integer.parseInt(txtSoSachMuonToiDa.getText().trim());
            if (soSach <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            lblPolicyMessage.setForeground(Color.RED);
            lblPolicyMessage.setText("Số sách mượn tối đa phải là số nguyên > 0.");
            txtSoSachMuonToiDa.requestFocusInWindow();
            return;
        }

        try {
            phat = new BigDecimal(txtTienPhatMoiNgay.getText().trim());
            if (phat.compareTo(BigDecimal.ZERO) < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            lblPolicyMessage.setForeground(Color.RED);
            lblPolicyMessage.setText("Tiền phạt mỗi ngày phải là số >= 0.");
            txtTienPhatMoiNgay.requestFocusInWindow();
            return;
        }

        String ghiChu = txtGhiChuPolicy.getText().trim();

        String sql = """
                UPDATE ThamSoMuonTra
                SET SoNgayMuonToiDa = ?,
                    SoSachMuonToiDa = ?,
                    TienPhatMoiNgay = ?,
                    GhiChu          = ?
                WHERE Id = (
                    SELECT TOP 1 Id FROM ThamSoMuonTra
                    ORDER BY ApDungTuNgay DESC, Id DESC
                )
                """;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, soNgay);
            ps.setInt(2, soSach);
            ps.setBigDecimal(3, phat);
            if (ghiChu.isEmpty()) {
                ps.setNull(4, Types.NVARCHAR);
            } else {
                ps.setNString(4, ghiChu);
            }

            int updated = ps.executeUpdate();
            if (updated > 0) {
                lblPolicyMessage.setForeground(new Color(0, 128, 0));
                lblPolicyMessage.setText("Đã lưu tham số mượn–trả. Module mượn–trả sẽ dùng giá trị mới.");
            } else {
                lblPolicyMessage.setForeground(Color.RED);
                lblPolicyMessage.setText("Không tìm thấy bản ghi ThamSoMuonTra để cập nhật.");
            }

        } catch (SQLException e) {
            lblPolicyMessage.setForeground(Color.RED);
            lblPolicyMessage.setText("Lỗi lưu tham số: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ===========================================================
    // UTILS
    // ===========================================================

    private void styleTable(JTable table) {
        Theme theme = ThemeManager.getTheme();
        table.setRowHeight(26);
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
