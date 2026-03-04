package poly.library.ui.manager;

import poly.library.dao.core.JdbcHelper;
import poly.library.domain.entity.TaiKhoan;
import poly.library.ui.core.PrimaryButton;
import poly.library.ui.core.SecondaryButton;
import poly.library.ui.theme.ColorRole;
import poly.library.ui.theme.Theme;
import poly.library.ui.theme.ThemeManager;
import poly.library.common.exception.AuthContext;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/**
 * Panel "Quản lý độc giả & thẻ"
 * - Vùng A: tiêu đề + search + "Độc giả mới"
 * - Vùng B: bảng độc giả
 * - Vùng C: 3 tab (Thông tin & Thẻ, Lịch sử mượn, Lịch sử phí)
 */
public class ReaderCardPanel extends JPanel {

    private enum Mode {
        NEW, VIEW
    }

    private Mode mode = Mode.VIEW;

    /** Cấu hình phí từ ThamSoThuPhi. */
    private static class FeeConfig {
        BigDecimal donGia;
        boolean tinhTheoThang;

        FeeConfig(BigDecimal donGia, boolean tinhTheoThang) {
            this.donGia = donGia;
            this.tinhTheoThang = tinhTheoThang;
        }
    }

    /** Phí làm thẻ mới (LoaiThu = LE_PHI_THE). */
    private FeeConfig feeLePhiThe = new FeeConfig(new BigDecimal("50000"), true);

    /** Phí gia hạn thẻ (LoaiThu = GIA_HAN_THE). */
    private FeeConfig feeGiaHanThe = new FeeConfig(new BigDecimal("50000"), true);

    // ====== state ======
    private Integer currentDocGiaId = null;  // null ở mode NEW
    private final LocalDate today = LocalDate.now();
    private String currentTrangThaiThe = null;
    private LocalDate currentNgayDangKy = null;
    private LocalDate currentNgayHetHan = null;

    // ====== vùng A – search ======
    private JComboBox<String> cboSearchType;
    private JTextField txtSearch;
    private JButton btnSearch;
    private JButton btnNewReader;

    // ====== vùng B – bảng độc giả ======
    private JTable tblReaders;
    private DefaultTableModel modelReaders;

    // ====== vùng C – tab ======
    private JTabbedPane tabDetails;

    // --- Tab 1: Thông tin & Thẻ ---
    // C1 – thông tin cá nhân
    private JTextField txtMaDocGia;
    private JTextField txtHoTen;
    private JTextField txtNgaySinh;   // dạng yyyy-MM-dd
    private JTextField txtEmail;
    private JTextField txtSdt;
    private JTextField txtDiaChi;
    private JButton btnSaveInfo;      // NEW: Lưu & tạo thẻ + thu tiền, VIEW: Lưu chỉnh sửa

    // C2 – trạng thái thẻ + block gia hạn / tạo thẻ
    private JLabel lblNgayDangKy;
    private JLabel lblNgayHetHan;
    private JLabel lblTrangThaiThe;
    private JLabel lblConLaiNgay;

    private JLabel lblNgayBatDau;
    private JComboBox<Integer> cboSoThang;
    private JLabel lblNgayHetHanMoi;
    private JLabel lblDonGiaThang;
    private JLabel lblThanhTien;
    private JCheckBox chkThuTien;
    private JButton btnGiaHanThe;     // VIEW: Gia hạn + thu tiền, NEW: không dùng

    private JLabel lblMessageTab1;

    // --- Tab 2: Lịch sử mượn ---
    private JTable tblHistoryBorrow;
    private DefaultTableModel modelHistoryBorrow;

    // --- Tab 3: Lịch sử phí ---
    private JTable tblPhieuThu;
    private DefaultTableModel modelPhieuThu;
    private JTable tblCtPhieuThu;
    private DefaultTableModel modelCtPhieuThu;
    private JLabel lblTotalFee;

    public ReaderCardPanel() {
        // đọc cấu hình phí từ ThamSoThuPhi (nếu có)
        loadFeeConfig("LE_PHI_THE", true);
        loadFeeConfig("GIA_HAN_THE", false);

        initUI();
        initKeyBindings();
    }

    /**
     * Đọc cấu hình phí từ ThamSoThuPhi:
     *  - loaiThu: 'LE_PHI_THE' hoặc 'GIA_HAN_THE'
     *  - forNewCard = true -> gán feeLePhiThe; false -> feeGiaHanThe
     */
    private void loadFeeConfig(String loaiThu, boolean forNewCard) {
        String sql = """
                SELECT TOP 1 DonGia, TinhTheoThang
                FROM ThamSoThuPhi
                WHERE LoaiThu = ? AND TrangThai = N'DANG_DUNG'
                ORDER BY ApDungTuNgay DESC, Id DESC
                """;
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setNString(1, loaiThu);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal donGia = rs.getBigDecimal("DonGia");
                    boolean tinhTheoThang = rs.getBoolean("TinhTheoThang");
                    if (donGia != null && donGia.compareTo(BigDecimal.ZERO) > 0) {
                        FeeConfig cfg = new FeeConfig(donGia, tinhTheoThang);
                        if (forNewCard) {
                            feeLePhiThe = cfg;
                        } else {
                            feeGiaHanThe = cfg;
                        }
                    }
                }
            }
        } catch (SQLException e) {
            // fallback: giữ default 50k/tháng, không quăng lỗi
            e.printStackTrace();
        }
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

        add(buildTopBar(), BorderLayout.NORTH);
        add(buildMainBody(), BorderLayout.CENTER);
    }

    private JComponent buildTopBar() {
        Theme theme = ThemeManager.getTheme();

        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setOpaque(false);

        JLabel lblTitle = new JLabel("Quản lý độc giả & thẻ");
        lblTitle.setFont(theme.typography().titleFont.deriveFont(Font.BOLD, 18f));
        lblTitle.setForeground(theme.colors().get(ColorRole.ON_SURFACE));
        top.add(lblTitle, BorderLayout.WEST);

        JPanel searchPanel = new JPanel(new BorderLayout(4, 0));
        searchPanel.setOpaque(false);

        cboSearchType = new JComboBox<>(new String[]{"Mã độc giả", "Họ tên", "SĐT"});
        cboSearchType.setFont(theme.typography().bodyFont.deriveFont(13f));

        txtSearch = new JTextField();
        txtSearch.putClientProperty("JTextField.placeholderText", "Nhập từ khóa tìm độc giả...");
        btnSearch = new SecondaryButton("Tìm (Enter)");
        btnNewReader = new PrimaryButton("Độc giả mới (Ctrl+N)");

        JPanel leftSearch = new JPanel(new BorderLayout(4, 0));
        leftSearch.setOpaque(false);
        leftSearch.add(cboSearchType, BorderLayout.WEST);
        leftSearch.add(txtSearch, BorderLayout.CENTER);
        leftSearch.add(btnSearch, BorderLayout.EAST);

        JPanel rightButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        rightButtons.setOpaque(false);
        rightButtons.add(btnNewReader);

        JPanel right = new JPanel(new BorderLayout(4, 0));
        right.setOpaque(false);
        right.add(leftSearch, BorderLayout.CENTER);
        right.add(rightButtons, BorderLayout.EAST);

        top.add(right, BorderLayout.CENTER);

        // events
        btnSearch.addActionListener(e -> handleSearch());
        txtSearch.addActionListener(e -> handleSearch());
        btnNewReader.addActionListener(e -> enterNewMode());

        return top;
    }

    private JComponent buildMainBody() {
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setResizeWeight(0.3);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setLeftComponent(buildReaderTable());
        split.setRightComponent(buildDetailsTabs());
        return split;
    }

    private JComponent buildReaderTable() {
        Theme theme = ThemeManager.getTheme();

        JPanel left = new JPanel(new BorderLayout(4, 4));
        left.setOpaque(true);
        left.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        left.setBorder(new EmptyBorder(4, 0, 4, 8));

        modelReaders = new DefaultTableModel(
                new Object[]{"ID", "Mã ĐG", "Họ tên", "SĐT", "Ngày hết hạn", "Trạng thái"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblReaders = new JTable(modelReaders);
        styleTable(tblReaders);

        // Ẩn ID
        tblReaders.getColumnModel().getColumn(0).setMinWidth(0);
        tblReaders.getColumnModel().getColumn(0).setMaxWidth(0);
        tblReaders.getColumnModel().getColumn(0).setPreferredWidth(0);

        JScrollPane scroll = new JScrollPane(tblReaders);
        scroll.setBorder(BorderFactory.createTitledBorder("Danh sách độc giả"));
        scroll.getViewport().setOpaque(true);
        scroll.getViewport().setBackground(theme.colors().get(ColorRole.SURFACE));

        tblReaders.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                handleSelectReader();
            }
        });

        left.add(scroll, BorderLayout.CENTER);
        return left;
    }

    private JComponent buildDetailsTabs() {
        Theme theme = ThemeManager.getTheme();

        tabDetails = new JTabbedPane();
        tabDetails.setFont(theme.typography().bodyFont.deriveFont(13f));
        tabDetails.setOpaque(true);
        tabDetails.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));

        tabDetails.addTab("Thông tin & Thẻ", buildTabInfoCard());
        tabDetails.addTab("Lịch sử mượn", buildTabHistoryBorrow());
        tabDetails.addTab("Lịch sử phí", buildTabHistoryFee());

        // ban đầu chưa chọn độc giả -> disable VIEW-only tab
        setTabsEnabled(false);
        return tabDetails;
    }

    private void setTabsEnabled(boolean enabled) {
        // Tab 1 vẫn dùng được (NEW mode), 2 & 3 phụ thuộc có chọn độc giả
        tabDetails.setEnabledAt(0, true);
        tabDetails.setEnabledAt(1, enabled);
        tabDetails.setEnabledAt(2, enabled);
    }

    // ============================ TAB 1 ======================

    private JComponent buildTabInfoCard() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));

        root.add(buildBlockReaderInfo());
        root.add(Box.createVerticalStrut(8));
        root.add(buildBlockCardInfo());

        lblMessageTab1 = new JLabel(" ");
        lblMessageTab1.setForeground(Color.RED);
        lblMessageTab1.setFont(theme.typography().captionFont.deriveFont(11.5f));
        root.add(Box.createVerticalStrut(4));
        root.add(lblMessageTab1);

        JScrollPane scroll = new JScrollPane(root);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setOpaque(true);
        scroll.getViewport().setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        return scroll;
    }

    private JComponent buildBlockReaderInfo() {
        Theme theme = ThemeManager.getTheme();

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Thông tin cá nhân"));
        panel.setOpaque(true);
        panel.setBackground(theme.colors().get(ColorRole.SURFACE));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(2, 2, 2, 2);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;

        txtMaDocGia = new JTextField();
        txtMaDocGia.setEditable(false);

        txtHoTen = new JTextField();
        txtHoTen.putClientProperty("JTextField.placeholderText", "Họ tên độc giả...");
        txtNgaySinh = new JTextField();  // yyyy-MM-dd
        txtNgaySinh.putClientProperty("JTextField.placeholderText", "yyyy-MM-dd");
        txtEmail = new JTextField();
        txtSdt = new JTextField();
        txtDiaChi = new JTextField();

        btnSaveInfo = new PrimaryButton("Lưu"); // text sẽ thay đổi theo mode

        // row 0: Mã độc giả
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(new JLabel("Mã độc giả:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        panel.add(txtMaDocGia, gbc);

        // row 1: Họ tên
        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(new JLabel("Họ tên:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        panel.add(txtHoTen, gbc);

        // row 2: Ngày sinh
        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(new JLabel("Ngày sinh (yyyy-MM-dd):"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        panel.add(txtNgaySinh, gbc);

        // row 3: Email
        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(new JLabel("Email:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        panel.add(txtEmail, gbc);

        // row 4: SĐT
        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(new JLabel("SĐT:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        panel.add(txtSdt, gbc);

        // row 5: Địa chỉ
        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(new JLabel("Địa chỉ:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        panel.add(txtDiaChi, gbc);

        // row 6: nút lưu
        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(new JLabel(" "), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        gbc.anchor = GridBagConstraints.EAST;
        panel.add(btnSaveInfo, gbc);

        btnSaveInfo.addActionListener(e -> handleSaveInfo());

        return panel;
    }

    private JComponent buildBlockCardInfo() {
        Theme theme = ThemeManager.getTheme();

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Thẻ & phí"));
        panel.setOpaque(true);
        panel.setBackground(theme.colors().get(ColorRole.SURFACE));

        JPanel topStatus = new JPanel();
        topStatus.setLayout(new BoxLayout(topStatus, BoxLayout.Y_AXIS));
        topStatus.setOpaque(false);

        lblNgayDangKy = new JLabel("Ngày đăng ký: -");
        lblNgayHetHan = new JLabel("Ngày hết hạn: -");
        lblTrangThaiThe = new JLabel("Trạng thái thẻ: -");
        lblConLaiNgay = new JLabel("Còn lại: -");

        topStatus.add(lblNgayDangKy);
        topStatus.add(lblNgayHetHan);
        topStatus.add(lblTrangThaiThe);
        topStatus.add(lblConLaiNgay);

        panel.add(topStatus, BorderLayout.NORTH);

        // block tạo/gia hạn
        JPanel block = new JPanel(new GridBagLayout());
        block.setBorder(BorderFactory.createTitledBorder("Tạo / Gia hạn thẻ"));
        block.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(2, 2, 2, 2);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        lblNgayBatDau = new JLabel(today.toString());
        cboSoThang = new JComboBox<>(new Integer[]{1, 3, 6, 12, 24});
        lblNgayHetHanMoi = new JLabel("-");
        lblDonGiaThang = new JLabel("-");
        lblThanhTien = new JLabel("0 đ");
        chkThuTien = new JCheckBox("Thu tiền & tạo phiếu thu", true);
        chkThuTien.setOpaque(false);
        btnGiaHanThe = new PrimaryButton("Gia hạn thẻ & thu tiền");

        int row = 0;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        block.add(new JLabel("Ngày bắt đầu:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        block.add(lblNgayBatDau, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        block.add(new JLabel("Số tháng:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        block.add(cboSoThang, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        block.add(new JLabel("Ngày hết hạn mới:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        block.add(lblNgayHetHanMoi, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        block.add(new JLabel("Đơn giá:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        block.add(lblDonGiaThang, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        block.add(new JLabel("Thành tiền:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        block.add(lblThanhTien, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        block.add(chkThuTien, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        block.add(new JLabel(" "), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1; gbc.anchor = GridBagConstraints.EAST;
        block.add(btnGiaHanThe, gbc);

        panel.add(block, BorderLayout.CENTER);

        cboSoThang.addActionListener(e -> recalcCardPricing());
        btnGiaHanThe.addActionListener(e -> handleGiaHanThe());

        recalcCardPricing();

        return panel;
    }

    // ============================ TAB 2 ======================

    private JComponent buildTabHistoryBorrow() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        modelHistoryBorrow = new DefaultTableModel(
                new Object[]{"ID", "Mã phiếu", "Ngày mượn", "Ngày trả cuối", "Tổng phạt", "Trạng thái"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblHistoryBorrow = new JTable(modelHistoryBorrow);
        tblHistoryBorrow.getColumnModel().getColumn(0).setMinWidth(0);
        tblHistoryBorrow.getColumnModel().getColumn(0).setMaxWidth(0);
        tblHistoryBorrow.getColumnModel().getColumn(0).setPreferredWidth(0);
        styleTable(tblHistoryBorrow);

        JScrollPane scroll = new JScrollPane(tblHistoryBorrow);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setOpaque(true);
        scroll.getViewport().setBackground(theme.colors().get(ColorRole.SURFACE));

        root.add(scroll, BorderLayout.CENTER);
        return root;
    }

    // ============================ TAB 3 ======================

    private JComponent buildTabHistoryFee() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        modelPhieuThu = new DefaultTableModel(
                new Object[]{"ID", "Mã phiếu thu", "Ngày thu", "Tổng tiền", "Ghi chú"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblPhieuThu = new JTable(modelPhieuThu);
        tblPhieuThu.getColumnModel().getColumn(0).setMinWidth(0);
        tblPhieuThu.getColumnModel().getColumn(0).setMaxWidth(0);
        tblPhieuThu.getColumnModel().getColumn(0).setPreferredWidth(0);
        styleTable(tblPhieuThu);

        tblPhieuThu.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadCtPhieuThu();
            }
        });

        modelCtPhieuThu = new DefaultTableModel(
                new Object[]{"Loại thu", "Số tiền", "Phiếu mượn", "Cuốn sách", "Ghi chú"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblCtPhieuThu = new JTable(modelCtPhieuThu);
        styleTable(tblCtPhieuThu);

        JScrollPane spTop = new JScrollPane(tblPhieuThu);
        JScrollPane spBottom = new JScrollPane(tblCtPhieuThu);
        spTop.getViewport().setOpaque(true);
        spTop.getViewport().setBackground(theme.colors().get(ColorRole.SURFACE));
        spBottom.getViewport().setOpaque(true);
        spBottom.getViewport().setBackground(theme.colors().get(ColorRole.SURFACE));

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, spTop, spBottom);
        split.setResizeWeight(0.5);
        split.setBorder(BorderFactory.createEmptyBorder());

        root.add(split, BorderLayout.CENTER);

        lblTotalFee = new JLabel("Tổng tiền: 0 đ");
        lblTotalFee.setFont(theme.typography().bodyFont.deriveFont(12.5f));
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setOpaque(false);
        bottom.add(lblTotalFee);
        root.add(bottom, BorderLayout.SOUTH);

        return root;
    }

    // ========================================================
    // KEY BINDINGS
    // ========================================================

    private void initKeyBindings() {
        InputMap im = getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        ActionMap am = getActionMap();

        // Ctrl+N: độc giả mới
        im.put(KeyStroke.getKeyStroke("control N"), "newReader");
        am.put("newReader", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                enterNewMode();
            }
        });

        // Ctrl+F: focus search
        im.put(KeyStroke.getKeyStroke("control F"), "focusSearch");
        am.put("focusSearch", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                txtSearch.requestFocusInWindow();
                txtSearch.selectAll();
            }
        });

        // Ctrl+S: lưu ở tab 1
        im.put(KeyStroke.getKeyStroke("control S"), "saveInfo");
        am.put("saveInfo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (tabDetails.getSelectedIndex() == 0) {
                    handleSaveInfo();
                }
            }
        });

        // Ctrl+R: gia hạn thẻ
        im.put(KeyStroke.getKeyStroke("control R"), "renewCard");
        am.put("renewCard", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (tabDetails.getSelectedIndex() == 0 && mode == Mode.VIEW) {
                    handleGiaHanThe();
                }
            }
        });
    }

    // ========================================================
    // HANDLERS – SEARCH & SELECT
    // ========================================================

    private void handleSearch() {
        String kw = txtSearch.getText().trim();
        clearTable(modelReaders);
        currentDocGiaId = null;
        mode = Mode.VIEW;
        clearReaderForm();
        clearCardStatus();
        clearHistoryBorrow();
        clearHistoryFee();
        setTabsEnabled(false);

        if (kw.isEmpty()) return;

        String where;
        switch (cboSearchType.getSelectedIndex()) {
            case 0 -> where = "MaDocGia LIKE ?";
            case 1 -> where = "HoTen LIKE ?";
            default -> where = "SoDienThoai LIKE ?";
        }

        String sql = "SELECT DocGiaID, MaDocGia, HoTen, SoDienThoai, NgayHetHan, TrangThai " +
                "FROM DocGia " +
                "WHERE " + where + " " +
                "ORDER BY DocGiaID DESC";

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, "%" + kw + "%");

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("DocGiaID");
                    String ma = rs.getString("MaDocGia");
                    String ten = rs.getNString("HoTen");
                    String sdt = rs.getString("SoDienThoai");
                    Date ngayHetHan = rs.getDate("NgayHetHan");
                    String tt = rs.getNString("TrangThai");

                    modelReaders.addRow(new Object[]{
                            id,
                            ma,
                            ten,
                            sdt,
                            ngayHetHan != null ? ngayHetHan.toLocalDate() : null,
                            tt
                    });
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi tìm kiếm độc giả: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }

        if (modelReaders.getRowCount() == 1) {
            tblReaders.setRowSelectionInterval(0, 0);
            handleSelectReader();
        }
    }

    private void handleSelectReader() {
        int row = tblReaders.getSelectedRow();
        if (row < 0) return;
        row = tblReaders.convertRowIndexToModel(row);

        currentDocGiaId = (Integer) modelReaders.getValueAt(row, 0);
        mode = Mode.VIEW;
        setTabsEnabled(true);

        loadReaderFullInfo();
        loadHistoryBorrow();
        loadHistoryFee();
    }

    // ========================================================
    // MODE NEW / VIEW
    // ========================================================

    private void enterNewMode() {
        mode = Mode.NEW;
        currentDocGiaId = null;
        tblReaders.clearSelection();
        clearReaderForm();
        clearCardStatus();
        clearHistoryBorrow();
        clearHistoryFee();
        setTabsEnabled(false); // Tab 2,3 VIEW-only, nên tắt

        lblNgayBatDau.setText(today.toString());
        recalcCardPricing();
        updateButtonText();
        lblMessageTab1.setForeground(Color.RED);
        lblMessageTab1.setText("Đang ở chế độ TẠO MỚI độc giả + thẻ.");
        txtHoTen.requestFocusInWindow();

        // tận dụng text đang search
        String kw = txtSearch.getText().trim();
        if (!kw.isEmpty()) {
            if (kw.matches("\\d+")) {
                txtSdt.setText(kw);
            } else {
                txtHoTen.setText(kw);
            }
        }
    }

    private void updateButtonText() {
        if (mode == Mode.NEW) {
            btnSaveInfo.setText("Lưu độc giả + tạo thẻ & thu tiền");
            btnGiaHanThe.setEnabled(false);
        } else {
            btnSaveInfo.setText("Lưu chỉnh sửa thông tin");
            btnGiaHanThe.setEnabled(true);
        }
    }

    // ========================================================
    // LOAD / CLEAR FORM
    // ========================================================

    private void clearReaderForm() {
        txtMaDocGia.setText("");
        txtHoTen.setText("");
        txtNgaySinh.setText("");
        txtEmail.setText("");
        txtSdt.setText("");
        txtDiaChi.setText("");
        lblMessageTab1.setText(" ");
        updateButtonText();
    }

    private void clearCardStatus() {
        currentNgayDangKy = null;
        currentNgayHetHan = null;
        currentTrangThaiThe = null;

        lblNgayDangKy.setText("Ngày đăng ký: -");
        lblNgayHetHan.setText("Ngày hết hạn: -");
        lblTrangThaiThe.setText("Trạng thái thẻ: -");
        lblConLaiNgay.setText("Còn lại: -");
    }

    private void loadReaderFullInfo() {
        if (currentDocGiaId == null) return;

        String sql = """
                SELECT DocGiaID, MaDocGia, HoTen, Email, SoDienThoai,
                       DiaChi, NgaySinh, NgayDangKy, NgayHetHan, TrangThai, GhiChu
                FROM DocGia
                WHERE DocGiaID = ?
                """;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, currentDocGiaId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String ma = rs.getString("MaDocGia");
                    String hoTen = rs.getNString("HoTen");
                    String email = rs.getString("Email");
                    String sdt = rs.getString("SoDienThoai");
                    String diaChi = rs.getNString("DiaChi");
                    Date ns = rs.getDate("NgaySinh");
                    Date ndk = rs.getDate("NgayDangKy");
                    Date nhh = rs.getDate("NgayHetHan");
                    String tt = rs.getNString("TrangThai");

                    txtMaDocGia.setText(ma != null ? ma : "");
                    txtHoTen.setText(hoTen != null ? hoTen : "");
                    txtEmail.setText(email != null ? email : "");
                    txtSdt.setText(sdt != null ? sdt : "");
                    txtDiaChi.setText(diaChi != null ? diaChi : "");
                    txtNgaySinh.setText(ns != null ? ns.toLocalDate().toString() : "");

                    currentNgayDangKy = ndk != null ? ndk.toLocalDate() : null;
                    currentNgayHetHan = nhh != null ? nhh.toLocalDate() : null;
                    currentTrangThaiThe = tt;

                    updateCardStatusLabels();
                    lblNgayBatDau.setText(today.toString());
                    recalcCardPricing();
                    updateButtonText();
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi tải thông tin độc giả: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateCardStatusLabels() {
        lblNgayDangKy.setText("Ngày đăng ký: " +
                (currentNgayDangKy != null ? currentNgayDangKy : "-"));
        lblNgayHetHan.setText("Ngày hết hạn: " +
                (currentNgayHetHan != null ? currentNgayHetHan : "-"));
        lblTrangThaiThe.setText("Trạng thái thẻ: " +
                (currentTrangThaiThe != null ? currentTrangThaiThe : "-"));

        if (currentNgayHetHan != null) {
            long days = ChronoUnit.DAYS.between(today, currentNgayHetHan);
            if (days >= 0) {
                lblConLaiNgay.setText("Còn lại: " + days + " ngày");
            } else {
                lblConLaiNgay.setText("Đã hết hạn " + (-days) + " ngày");
            }
        } else {
            lblConLaiNgay.setText("Còn lại: -");
        }
    }

    // ========================================================
    // CARD PRICING
    // ========================================================

    private void recalcCardPricing() {
        if (cboSoThang == null || cboSoThang.getSelectedItem() == null) {
            return;
        }

        int months = (Integer) cboSoThang.getSelectedItem();

        // NEW -> dùng cấu hình LE_PHI_THE, VIEW -> GIA_HAN_THE
        FeeConfig cfg = (mode == Mode.NEW ? feeLePhiThe : feeGiaHanThe);
        if (cfg == null) {
            cfg = new FeeConfig(new BigDecimal("50000"), true);
        }

        BigDecimal amount = cfg.tinhTheoThang
                ? cfg.donGia.multiply(BigDecimal.valueOf(months))
                : cfg.donGia;

        String unit = cfg.tinhTheoThang ? " đ / tháng" : " đ (cố định)";
        lblDonGiaThang.setText(cfg.donGia.toPlainString() + unit);
        lblThanhTien.setText(amount.toPlainString() + " đ");

        LocalDate base;
        if (mode == Mode.NEW) {
            base = today;
        } else {
            if (currentNgayHetHan != null && currentNgayHetHan.isAfter(today)) {
                base = currentNgayHetHan;
            } else {
                base = today;
            }
        }
        LocalDate newExpire = base.plusMonths(months);
        lblNgayHetHanMoi.setText(newExpire.toString());
    }

    // ========================================================
    // SAVE / UPDATE / GIA HẠN
    // ========================================================

    private void handleSaveInfo() {
        lblMessageTab1.setText(" ");

        String hoTen = txtHoTen.getText().trim();
        if (hoTen.isEmpty()) {
            lblMessageTab1.setForeground(Color.RED);
            lblMessageTab1.setText("Họ tên không được để trống.");
            txtHoTen.requestFocusInWindow();
            return;
        }

        LocalDate ngaySinh = null;
        String ngaySinhStr = txtNgaySinh.getText().trim();
        if (!ngaySinhStr.isEmpty()) {
            try {
                ngaySinh = LocalDate.parse(ngaySinhStr);
            } catch (DateTimeParseException e) {
                lblMessageTab1.setForeground(Color.RED);
                lblMessageTab1.setText("Ngày sinh không đúng định dạng (yyyy-MM-dd).");
                txtNgaySinh.requestFocusInWindow();
                return;
            }
        }

        String email = txtEmail.getText().trim();
        String sdt = txtSdt.getText().trim();
        String diaChi = txtDiaChi.getText().trim();

        TaiKhoan acc = AuthContext.getCurrentAccount();
        if (acc == null) {
            JOptionPane.showMessageDialog(this,
                    "Chưa đăng nhập, không xác định được nhân viên.",
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }
        int nhanVienId = acc.getNhanVien().getNhanVienId();

        if (mode == Mode.NEW) {
            // NEW: tạo độc giả + thẻ + (tuỳ chọn) phiếu thu
            createNewReaderWithCard(hoTen, ngaySinh, email, sdt, diaChi, nhanVienId);
        } else {
            // VIEW: chỉ lưu chỉnh sửa thông tin cá nhân
            if (currentDocGiaId == null) return;
            updateReaderInfo(hoTen, ngaySinh, email, sdt, diaChi);
        }
    }

    private void createNewReaderWithCard(String hoTen,
                                         LocalDate ngaySinh,
                                         String email,
                                         String sdt,
                                         String diaChi,
                                         int nhanVienId) {
        int months = (Integer) cboSoThang.getSelectedItem();
        FeeConfig cfg = feeLePhiThe != null ? feeLePhiThe : new FeeConfig(new BigDecimal("50000"), true);
        BigDecimal amount = cfg.tinhTheoThang
                ? cfg.donGia.multiply(BigDecimal.valueOf(months))
                : cfg.donGia;

        LocalDate ngayBatDau = today;
        LocalDate ngayHetHanMoi = ngayBatDau.plusMonths(months);

        boolean thuTien = chkThuTien.isSelected();

        String sqlInsertDocGia = """
                INSERT INTO DocGia
                    (HoTen, Email, SoDienThoai, DiaChi, NgaySinh,
                     NgayDangKy, NgayHetHan, TrangThai, GhiChu)
                VALUES (?, ?, ?, ?, ?, ?, ?, N'HOAT_DONG', NULL)
                """;

        try (Connection con = JdbcHelper.getConnection()) {
            con.setAutoCommit(false);

            int newId;
            try (PreparedStatement ps = con.prepareStatement(sqlInsertDocGia, Statement.RETURN_GENERATED_KEYS)) {
                ps.setNString(1, hoTen);
                if (email.isEmpty()) ps.setNull(2, Types.NVARCHAR);
                else ps.setString(2, email);

                if (sdt.isEmpty()) ps.setNull(3, Types.VARCHAR);
                else ps.setString(3, sdt);

                if (diaChi.isEmpty()) ps.setNull(4, Types.NVARCHAR);
                else ps.setNString(4, diaChi);

                if (ngaySinh != null) ps.setDate(5, Date.valueOf(ngaySinh));
                else ps.setNull(5, Types.DATE);

                ps.setDate(6, Date.valueOf(ngayBatDau));
                ps.setDate(7, Date.valueOf(ngayHetHanMoi));

                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        newId = rs.getInt(1);
                    } else {
                        con.rollback();
                        lblMessageTab1.setForeground(Color.RED);
                        lblMessageTab1.setText("Không lấy được ID độc giả mới.");
                        return;
                    }
                }
            }

            if (thuTien) {
                String ghiChu = "Thu lệ phí thẻ (" + months + " tháng) cho độc giả mới.";
                createCardFeeReceipt(con, newId, nhanVienId, amount,
                        "LE_PHI_THE", ghiChu);
            }

            con.commit();

            // reload search + chọn lại
            handleSearch();
            // tìm dòng có ID mới
            for (int i = 0; i < modelReaders.getRowCount(); i++) {
                Integer id = (Integer) modelReaders.getValueAt(i, 0);
                if (id != null && id == newId) {
                    tblReaders.setRowSelectionInterval(i, i);
                    break;
                }
            }
            mode = Mode.VIEW;
            currentDocGiaId = newId;
            setTabsEnabled(true);
            loadReaderFullInfo();
            loadHistoryFee();

            lblMessageTab1.setForeground(new Color(0, 128, 0));
            lblMessageTab1.setText("Đã tạo độc giả + thẻ, thu " + amount.toPlainString() + " đ.");
        } catch (SQLException e) {
            e.printStackTrace();
            lblMessageTab1.setForeground(Color.RED);
            lblMessageTab1.setText("Lỗi tạo độc giả/thẻ: " + e.getMessage());
        }
    }

    private void updateReaderInfo(String hoTen,
                                  LocalDate ngaySinh,
                                  String email,
                                  String sdt,
                                  String diaChi) {
        if (currentDocGiaId == null) return;

        String sql = """
                UPDATE DocGia
                SET HoTen = ?, Email = ?, SoDienThoai = ?, DiaChi = ?, NgaySinh = ?
                WHERE DocGiaID = ?
                """;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setNString(1, hoTen);

            if (email.isEmpty()) ps.setNull(2, Types.NVARCHAR);
            else ps.setString(2, email);

            if (sdt.isEmpty()) ps.setNull(3, Types.VARCHAR);
            else ps.setString(3, sdt);

            if (diaChi.isEmpty()) ps.setNull(4, Types.NVARCHAR);
            else ps.setNString(4, diaChi);

            if (ngaySinh != null) ps.setDate(5, Date.valueOf(ngaySinh));
            else ps.setNull(5, Types.DATE);

            ps.setInt(6, currentDocGiaId);

            ps.executeUpdate();

            // cập nhật lại bảng bên trái
            handleSearch();

            lblMessageTab1.setForeground(new Color(0, 128, 0));
            lblMessageTab1.setText("Đã lưu chỉnh sửa thông tin độc giả.");
        } catch (SQLException e) {
            e.printStackTrace();
            lblMessageTab1.setForeground(Color.RED);
            lblMessageTab1.setText("Lỗi cập nhật độc giả: " + e.getMessage());
        }
    }

    private void handleGiaHanThe() {
        if (mode != Mode.VIEW || currentDocGiaId == null) {
            lblMessageTab1.setForeground(Color.RED);
            lblMessageTab1.setText("Chỉ gia hạn ở chế độ xem độc giả.");
            return;
        }

        TaiKhoan acc = AuthContext.getCurrentAccount();
        if (acc == null) {
            JOptionPane.showMessageDialog(this,
                    "Chưa đăng nhập, không xác định được nhân viên.",
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }
        int nhanVienId = acc.getNhanVien().getNhanVienId();

        int months = (Integer) cboSoThang.getSelectedItem();
        FeeConfig cfg = feeGiaHanThe != null ? feeGiaHanThe : new FeeConfig(new BigDecimal("50000"), true);
        BigDecimal amount = cfg.tinhTheoThang
                ? cfg.donGia.multiply(BigDecimal.valueOf(months))
                : cfg.donGia;
        boolean thuTien = chkThuTien.isSelected();

        LocalDate base;
        if (currentNgayHetHan != null && currentNgayHetHan.isAfter(today)) {
            base = currentNgayHetHan;
        } else {
            base = today;
        }
        LocalDate newExpire = base.plusMonths(months);

        String sqlUpdateDocGia = """
                UPDATE DocGia
                SET NgayHetHan = ?, TrangThai = N'HOAT_DONG'
                WHERE DocGiaID = ?
                """;

        try (Connection con = JdbcHelper.getConnection()) {
            con.setAutoCommit(false);

            try (PreparedStatement ps = con.prepareStatement(sqlUpdateDocGia)) {
                ps.setDate(1, Date.valueOf(newExpire));
                ps.setInt(2, currentDocGiaId);
                ps.executeUpdate();
            }

            if (thuTien) {
                String ghiChu = "Gia hạn thẻ (" + months + " tháng).";
                createCardFeeReceipt(con, currentDocGiaId, nhanVienId, amount,
                        "GIA_HAN_THE", ghiChu);
            }

            con.commit();

            // reload lại thông tin
            loadReaderFullInfo();
            loadHistoryFee();
            handleSearch(); // cập nhật Ngày hết hạn, Trạng thái trong bảng

            lblMessageTab1.setForeground(new Color(0, 128, 0));
            lblMessageTab1.setText("Đã gia hạn thẻ đến " + newExpire + ", thu " + amount.toPlainString() + " đ.");
        } catch (SQLException e) {
            e.printStackTrace();
            lblMessageTab1.setForeground(Color.RED);
            lblMessageTab1.setText("Lỗi gia hạn thẻ: " + e.getMessage());
        }
    }

    private void createCardFeeReceipt(Connection con,
                                      int docGiaId,
                                      int nhanVienId,
                                      BigDecimal amount,
                                      String loaiThu,
                                      String ghiChu) throws SQLException {
        String sqlPhieuThu = """
                INSERT INTO PhieuThu (DocGiaID, NhanVienID, NgayThu, TongTien, GhiChu)
                VALUES (?, ?, GETDATE(), ?, ?)
                """;

        String sqlCt = """
                INSERT INTO CT_PhieuThu (PhieuThuID, LoaiThu, SoTien, PhieuMuonID, CuonSachID, GhiChu)
                VALUES (?, ?, ?, NULL, NULL, ?)
                """;

        int phieuThuId;
        try (PreparedStatement ps = con.prepareStatement(sqlPhieuThu, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, docGiaId);
            ps.setInt(2, nhanVienId);
            ps.setBigDecimal(3, amount);
            ps.setNString(4, ghiChu);

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    phieuThuId = rs.getInt(1);
                } else {
                    throw new SQLException("Không lấy được ID phiếu thu.");
                }
            }
        }

        try (PreparedStatement ps = con.prepareStatement(sqlCt)) {
            ps.setInt(1, phieuThuId);
            ps.setNString(2, loaiThu);
            ps.setBigDecimal(3, amount);
            ps.setNString(4, ghiChu);
            ps.executeUpdate();
        }
    }

    // ========================================================
    // LỊCH SỬ MƯỢN (TAB 2)
    // ========================================================

    private void clearHistoryBorrow() {
        clearTable(modelHistoryBorrow);
    }

    private void loadHistoryBorrow() {
        clearHistoryBorrow();
        if (currentDocGiaId == null) return;

        String sql = """
                SELECT pm.PhieuMuonID, pm.MaPhieu, pm.NgayMuon,
                       MAX(ct.NgayTra) AS NgayTraCuoi,
                       pm.TongTienPhat, pm.TrangThai
                FROM PhieuMuon pm
                LEFT JOIN CT_PhieuMuon ct
                    ON pm.PhieuMuonID = ct.PhieuMuonID
                WHERE pm.DocGiaID = ?
                GROUP BY pm.PhieuMuonID, pm.MaPhieu, pm.NgayMuon,
                         pm.TongTienPhat, pm.TrangThai
                ORDER BY pm.NgayMuon DESC, pm.PhieuMuonID DESC
                """;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, currentDocGiaId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("PhieuMuonID");
                    String ma = rs.getString("MaPhieu");
                    Date nm = rs.getDate("NgayMuon");
                    Date nt = rs.getDate("NgayTraCuoi");
                    BigDecimal tongPhat = rs.getBigDecimal("TongTienPhat");
                    String tt = rs.getNString("TrangThai");

                    modelHistoryBorrow.addRow(new Object[]{
                            id,
                            ma,
                            nm != null ? nm.toLocalDate() : null,
                            nt != null ? nt.toLocalDate() : null,
                            tongPhat,
                            tt
                    });
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc lịch sử mượn: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ========================================================
    // LỊCH SỬ PHÍ (TAB 3)
    // ========================================================

    private void clearHistoryFee() {
        clearTable(modelPhieuThu);
        clearTable(modelCtPhieuThu);
        lblTotalFee.setText("Tổng tiền: 0 đ");
    }

    private void loadHistoryFee() {
        clearHistoryFee();
        if (currentDocGiaId == null) return;

        String sql = """
                SELECT PhieuThuID, MaPhieuThu, NgayThu, TongTien, GhiChu
                FROM PhieuThu
                WHERE DocGiaID = ?
                ORDER BY NgayThu DESC, PhieuThuID DESC
                """;

        BigDecimal total = BigDecimal.ZERO;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, currentDocGiaId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("PhieuThuID");
                    String ma = rs.getString("MaPhieuThu");
                    Timestamp nt = rs.getTimestamp("NgayThu");
                    BigDecimal tong = rs.getBigDecimal("TongTien");
                    String ghiChu = rs.getNString("GhiChu");

                    LocalDateTime ntLocal = nt != null ? nt.toLocalDateTime() : null;

                    modelPhieuThu.addRow(new Object[]{
                            id,
                            ma,
                            ntLocal,
                            tong,
                            ghiChu
                    });
                    if (tong != null) {
                        total = total.add(tong);
                    }
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc lịch sử phí: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }

        lblTotalFee.setText("Tổng tiền: " + total.toPlainString() + " đ");
        if (modelPhieuThu.getRowCount() > 0) {
            tblPhieuThu.setRowSelectionInterval(0, 0);
            loadCtPhieuThu();
        }
    }

    private void loadCtPhieuThu() {
        clearTable(modelCtPhieuThu);
        int row = tblPhieuThu.getSelectedRow();
        if (row < 0) return;
        row = tblPhieuThu.convertRowIndexToModel(row);

        int phieuThuId = (Integer) modelPhieuThu.getValueAt(row, 0);

        String sql = """
                SELECT LoaiThu, SoTien, PhieuMuonID, CuonSachID, GhiChu
                FROM CT_PhieuThu
                WHERE PhieuThuID = ?
                """;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, phieuThuId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String loai = rs.getNString("LoaiThu");
                    BigDecimal soTien = rs.getBigDecimal("SoTien");
                    Integer phieuMuonId = rs.getObject("PhieuMuonID") != null ?
                            rs.getInt("PhieuMuonID") : null;
                    Integer cuonSachId = rs.getObject("CuonSachID") != null ?
                            rs.getInt("CuonSachID") : null;
                    String ghiChu = rs.getNString("GhiChu");

                    modelCtPhieuThu.addRow(new Object[]{
                            loai,
                            soTien,
                            phieuMuonId,
                            cuonSachId,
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
