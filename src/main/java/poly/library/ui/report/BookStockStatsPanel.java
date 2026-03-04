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
import java.util.ArrayList;
import java.util.List;

/**
 * Panel "Thống kê Sách & Kho" cho ADMIN.
 *
 * Bộ lọc chung:
 *  - Thể loại (TheLoai)
 *  - NXB (NhaXuatBan)
 *  - Ngôn ngữ (Sach.NgonNgu)
 *  - Năm xuất bản từ / đến (Sach.NamXuatBan) – 0 = không lọc
 *
 * Dashboard trái:
 *  - Tổng đầu sách theo filter
 *  - Tổng cuốn theo filter
 *  - Số cuốn theo trạng thái: SAN_SANG / DANG_MUON / MAT / HU_HONG
 *  - Giá trị kho ước tính (SUM GiaBia * số bản)
 *  - Top 3 thể loại có nhiều bản nhất (theo filter)
 *
 * Tab phải:
 *  - Tab 1: Tổng quan đầu sách (Sach-level)
 *      + Bảng tổng quan mỗi đầu sách + thống kê số cuốn theo trạng thái
 *      + Bảng "sách thiếu bản" (TongSoCuon <= 1 hoặc SanSang = 0 <=> hết sách sẵn sàng)
 *  - Tab 2: Tồn kho bản in (CuonSach-level)
 *      + Filter riêng: MaCuon, TrangThai, ViTri
 *      + Bảng chi tiết cuốn sách + summary nhỏ theo trạng thái
 *  - Tab 3: Mất / hư hỏng & giá trị thất thoát
 *      + Bảng các cuốn MAT / HU_HONG
 *      + Thống kê số cuốn mất/hỏng + giá trị ước tính thất thoát (dựa trên GiaBia)
 */
public class BookStockStatsPanel extends JPanel {

    // ====================== CONSTANTS =======================

    private static final String STATUS_SAN_SANG = "SAN_SANG";
    private static final String STATUS_DANG_MUON = "DANG_MUON";
    private static final String STATUS_MAT = "MAT";
    private static final String STATUS_HU_HONG = "HU_HONG";

    // ====================== FILTER STATE ====================

    private JComboBox<IdNameItem> cboTheLoai;
    private JComboBox<IdNameItem> cboNXB;
    private JComboBox<String> cboNgonNgu;
    private JSpinner spnNamFrom;
    private JSpinner spnNamTo;
    private JButton btnApplyFilter;
    private JButton btnResetFilter;

    private Integer filterTheLoaiId = null;
    private Integer filterNxbId = null;
    private String filterNgonNgu = null;
    private Integer filterNamFrom = null;
    private Integer filterNamTo = null;

    // ====================== DASHBOARD (LEFT) ================

    private JLabel lblTongDauSach;
    private JLabel lblTongCuon;
    private JLabel lblSanSang;
    private JLabel lblDangMuon;
    private JLabel lblMat;
    private JLabel lblHuHong;
    private JLabel lblTongGiaTri;
    private JTable tblTopTheLoai;
    private DefaultTableModel modelTopTheLoai;

    // ====================== TABS (RIGHT) ====================

    private JTabbedPane tabMain;

    // --- Tab 1: Tổng quan đầu sách ---
    private JTable tblSachSummary;
    private DefaultTableModel modelSachSummary;
    private JTable tblSachThieuBan;
    private DefaultTableModel modelSachThieuBan;

    // --- Tab 2: Tồn kho bản in ---
    private JTextField txtSearchMaCuon;
    private JComboBox<String> cboTrangThaiCuon;
    private JTextField txtViTri;
    private JTable tblCuonSach;
    private DefaultTableModel modelCuonSach;
    private JLabel lblSummaryCuon;

    // --- Tab 3: Mất / Hư hỏng ---
    private JTable tblLostDamaged;
    private DefaultTableModel modelLostDamaged;
    private JLabel lblLostCount;
    private JLabel lblDamagedCount;
    private JLabel lblLostValue;
    private JLabel lblDamagedValue;
    private JLabel lblTotalLoss;

    // ========================================================
    // INNER TYPES
    // ========================================================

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

    // ========================================================
    // CONSTRUCTOR
    // ========================================================

    public BookStockStatsPanel() {
        initUI();
        initKeyBindings();
        loadFilterOptions();
        resetCommonFilter(); // sẽ gọi applyCommonFilter()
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
        Theme theme = ThemeManager.getTheme();

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createTitledBorder("Bộ lọc chung (Đầu sách & Kho)"));

        cboTheLoai = new JComboBox<>();
        cboNXB = new JComboBox<>();
        cboNgonNgu = new JComboBox<>();

        spnNamFrom = new JSpinner(new SpinnerNumberModel(0, 0, 2100, 1));
        spnNamTo = new JSpinner(new SpinnerNumberModel(0, 0, 2100, 1));

        btnApplyFilter = new PrimaryButton("Áp dụng lọc");
        btnResetFilter = new SecondaryButton("Xóa lọc");

        JLabel lblTheLoai = new JLabel("Thể loại:");
        JLabel lblNXB = new JLabel("NXB:");
        JLabel lblNgonNgu = new JLabel("Ngôn ngữ:");
        JLabel lblNamFrom = new JLabel("Năm XB từ (0 = bất kỳ):");
        JLabel lblNamTo = new JLabel("Đến:");

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        int col = 0;

        // Thể loại
        gbc.gridx = col++; gbc.gridy = 0; gbc.weightx = 0;
        panel.add(lblTheLoai, gbc);
        gbc.gridx = col++; gbc.gridy = 0; gbc.weightx = 0.3;
        panel.add(cboTheLoai, gbc);

        // NXB
        gbc.gridx = col++; gbc.gridy = 0; gbc.weightx = 0;
        panel.add(lblNXB, gbc);
        gbc.gridx = col++; gbc.gridy = 0; gbc.weightx = 0.3;
        panel.add(cboNXB, gbc);

        // Ngôn ngữ
        gbc.gridx = col++; gbc.gridy = 0; gbc.weightx = 0;
        panel.add(lblNgonNgu, gbc);
        gbc.gridx = col++; gbc.gridy = 0; gbc.weightx = 0.3;
        panel.add(cboNgonNgu, gbc);

        // Năm from/to
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        panel.add(lblNamFrom, gbc);
        gbc.gridx = 1; gbc.gridy = 1; gbc.weightx = 0.3;
        panel.add(spnNamFrom, gbc);

        gbc.gridx = 2; gbc.gridy = 1; gbc.weightx = 0;
        panel.add(lblNamTo, gbc);
        gbc.gridx = 3; gbc.gridy = 1; gbc.weightx = 0.3;
        panel.add(spnNamTo, gbc);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        btnPanel.setOpaque(false);
        btnPanel.add(btnResetFilter);
        btnPanel.add(btnApplyFilter);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = col; gbc.weightx = 1;
        panel.add(btnPanel, gbc);

        btnApplyFilter.addActionListener(e -> applyCommonFilter());
        btnResetFilter.addActionListener(e -> resetCommonFilter());

        return panel;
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

        // Box 1: Tổng quan số lượng
        JPanel boxGeneral = createDashboardBox("Tổng quan số lượng");
        lblTongDauSach = createDashboardValueLabel();
        lblTongCuon = createDashboardValueLabel();
        boxGeneral.add(new JLabel("Tổng đầu sách:"));
        boxGeneral.add(lblTongDauSach);
        boxGeneral.add(new JLabel("Tổng cuốn:"));
        boxGeneral.add(lblTongCuon);

        // Box 2: Theo trạng thái cuốn
        JPanel boxStatus = createDashboardBox("Theo trạng thái cuốn");
        lblSanSang = createDashboardValueLabel();
        lblDangMuon = createDashboardValueLabel();
        lblMat = createDashboardValueLabel();
        lblHuHong = createDashboardValueLabel();
        boxStatus.add(new JLabel("SAN_SANG:"));
        boxStatus.add(lblSanSang);
        boxStatus.add(new JLabel("DANG_MUON:"));
        boxStatus.add(lblDangMuon);
        boxStatus.add(new JLabel("MAT:"));
        boxStatus.add(lblMat);
        boxStatus.add(new JLabel("HU_HONG:"));
        boxStatus.add(lblHuHong);

        // Box 3: Giá trị kho
        JPanel boxValue = createDashboardBox("Giá trị kho ước tính");
        lblTongGiaTri = createDashboardValueLabel();
        boxValue.add(lblTongGiaTri);

        // Box 4: Top 3 thể loại
        JPanel boxTopTheLoai = createDashboardBox("Top 3 thể loại (theo số cuốn)");
        modelTopTheLoai = new DefaultTableModel(
                new Object[]{"Thể loại", "Số cuốn"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblTopTheLoai = new JTable(modelTopTheLoai);
        styleTable(tblTopTheLoai);
        JScrollPane spTop = new JScrollPane(tblTopTheLoai);
        spTop.setPreferredSize(new Dimension(200, 90));
        boxTopTheLoai.setLayout(new BorderLayout());
        boxTopTheLoai.add(spTop, BorderLayout.CENTER);

        root.add(boxGeneral);
        root.add(Box.createVerticalStrut(6));
        root.add(boxStatus);
        root.add(Box.createVerticalStrut(6));
        root.add(boxValue);
        root.add(Box.createVerticalStrut(6));
        root.add(boxTopTheLoai);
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

        tabMain.addTab("Tổng quan đầu sách", buildTabOverview());
        tabMain.addTab("Tồn kho bản in", buildTabCuonSach());
        tabMain.addTab("Mất / Hư hỏng & thất thoát", buildTabLostDamaged());

        return tabMain;
    }

    // ========================================================
    // TAB 1 – TỔNG QUAN ĐẦU SÁCH
    // ========================================================

    private JComponent buildTabOverview() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        // Bảng tổng quan đầu sách
        modelSachSummary = new DefaultTableModel(
                new Object[]{
                        "Mã sách",
                        "Tiêu đề",
                        "Tác giả",
                        "Thể loại",
                        "NXB",
                        "Năm XB",
                        "Ngôn ngữ",
                        "Tổng cuốn",
                        "Sẵn sàng",
                        "Đang mượn",
                        "Mất/Hỏng"
                }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblSachSummary = new JTable(modelSachSummary);
        styleTable(tblSachSummary);

        JScrollPane spSummary = new JScrollPane(tblSachSummary);
        spSummary.setBorder(BorderFactory.createTitledBorder("Tổng quan đầu sách"));

        // Bảng sách "thiếu bản"
        modelSachThieuBan = new DefaultTableModel(
                new Object[]{
                        "Mã sách",
                        "Tiêu đề",
                        "Tổng cuốn",
                        "Sẵn sàng",
                        "Đang mượn",
                        "Mất/Hỏng"
                }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblSachThieuBan = new JTable(modelSachThieuBan);
        styleTable(tblSachThieuBan);

        JScrollPane spThieu = new JScrollPane(tblSachThieuBan);
        spThieu.setBorder(BorderFactory.createTitledBorder("Đầu sách 'thiếu bản' (ít cuốn / hết SAN_SANG)"));

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, spSummary, spThieu);
        split.setResizeWeight(0.7);
        split.setBorder(BorderFactory.createEmptyBorder());

        root.add(split, BorderLayout.CENTER);

        return root;
    }

    // ========================================================
    // TAB 2 – TỒN KHO BẢN IN
    // ========================================================

    private JComponent buildTabCuonSach() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        filter.setOpaque(false);
        filter.setBorder(BorderFactory.createTitledBorder("Bộ lọc cuốn sách"));

        txtSearchMaCuon = new JTextField(10);
        cboTrangThaiCuon = new JComboBox<>(new String[]{
                "Tất cả",
                STATUS_SAN_SANG,
                STATUS_DANG_MUON,
                STATUS_MAT,
                STATUS_HU_HONG
        });
        txtViTri = new JTextField(10);

        JButton btnFilterCuon = new PrimaryButton("Lọc cuốn");
        JButton btnResetCuon = new SecondaryButton("Xóa lọc cuốn");

        btnFilterCuon.addActionListener(e -> loadCuonSach());
        btnResetCuon.addActionListener(e -> resetCuonFilter());

        filter.add(new JLabel("Mã cuốn (contains):"));
        filter.add(txtSearchMaCuon);
        filter.add(new JLabel("Trạng thái:"));
        filter.add(cboTrangThaiCuon);
        filter.add(new JLabel("Vị trí (contains):"));
        filter.add(txtViTri);
        filter.add(btnResetCuon);
        filter.add(btnFilterCuon);

        modelCuonSach = new DefaultTableModel(
                new Object[]{
                        "Mã cuốn",
                        "Mã sách",
                        "Tiêu đề",
                        "Trạng thái",
                        "Vị trí",
                        "Ghi chú"
                }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblCuonSach = new JTable(modelCuonSach);
        styleTable(tblCuonSach);

        JScrollPane spCuon = new JScrollPane(tblCuonSach);
        spCuon.setBorder(BorderFactory.createTitledBorder("Danh sách cuốn sách"));

        lblSummaryCuon = new JLabel("Hiển thị: 0 cuốn");
        lblSummaryCuon.setFont(theme.typography().bodyFont.deriveFont(12.5f));
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        bottom.setOpaque(false);
        bottom.add(lblSummaryCuon);

        root.add(filter, BorderLayout.NORTH);
        root.add(spCuon, BorderLayout.CENTER);
        root.add(bottom, BorderLayout.SOUTH);

        return root;
    }

    // ========================================================
    // TAB 3 – MẤT / HƯ HỎNG & THẤT THOÁT
    // ========================================================

    private JComponent buildTabLostDamaged() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        modelLostDamaged = new DefaultTableModel(
                new Object[]{
                        "Mã cuốn",
                        "Mã sách",
                        "Tiêu đề",
                        "Trạng thái",
                        "Giá bìa",
                        "Vị trí",
                        "Ghi chú"
                }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblLostDamaged = new JTable(modelLostDamaged);
        styleTable(tblLostDamaged);

        JScrollPane spLost = new JScrollPane(tblLostDamaged);
        spLost.setBorder(BorderFactory.createTitledBorder("Danh sách cuốn mất / hư hỏng"));

        JPanel summary = new JPanel();
        summary.setLayout(new BoxLayout(summary, BoxLayout.Y_AXIS));
        summary.setOpaque(false);
        summary.setBorder(BorderFactory.createTitledBorder("Thống kê tổn thất"));

        lblLostCount = new JLabel("Số cuốn mất: 0");
        lblDamagedCount = new JLabel("Số cuốn hư hỏng: 0");
        lblLostValue = new JLabel("Giá trị ước tính mất: 0 đ");
        lblDamagedValue = new JLabel("Giá trị ước tính hư hỏng: 0 đ");
        lblTotalLoss = new JLabel("Tổng giá trị thất thoát: 0 đ");

        lblLostCount.setFont(theme.typography().bodyFont.deriveFont(Font.BOLD, 12.5f));
        lblDamagedCount.setFont(theme.typography().bodyFont.deriveFont(Font.BOLD, 12.5f));
        lblLostValue.setFont(theme.typography().bodyFont.deriveFont(12.5f));
        lblDamagedValue.setFont(theme.typography().bodyFont.deriveFont(12.5f));
        lblTotalLoss.setFont(theme.typography().bodyFont.deriveFont(Font.BOLD, 13f));

        summary.add(lblLostCount);
        summary.add(lblLostValue);
        summary.add(Box.createVerticalStrut(4));
        summary.add(lblDamagedCount);
        summary.add(lblDamagedValue);
        summary.add(Box.createVerticalStrut(6));
        summary.add(lblTotalLoss);

        root.add(spLost, BorderLayout.CENTER);
        root.add(summary, BorderLayout.SOUTH);

        return root;
    }

    // ========================================================
    // KEY BINDINGS
    // ========================================================

    private void initKeyBindings() {
        InputMap im = getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        ActionMap am = getActionMap();

        // Ctrl+R: apply common filter
        im.put(KeyStroke.getKeyStroke("control R"), "applyFilter");
        am.put("applyFilter", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                applyCommonFilter();
            }
        });

        // Ctrl+0: reset common filter
        im.put(KeyStroke.getKeyStroke("control 0"), "resetFilter");
        am.put("resetFilter", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                resetCommonFilter();
            }
        });

        // Ctrl+K: reload cuốn sách tab
        im.put(KeyStroke.getKeyStroke("control K"), "reloadCuon");
        am.put("reloadCuon", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadCuonSach();
            }
        });

        // Ctrl+L: reload lost/damaged tab
        im.put(KeyStroke.getKeyStroke("control L"), "reloadLost");
        am.put("reloadLost", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadLostDamaged();
            }
        });
    }

    // ========================================================
    // FILTER OPTIONS
    // ========================================================

    private void loadFilterOptions() {
        loadTheLoaiOptions();
        loadNXBOptions();
        loadNgonNguOptions();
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

    private void loadNXBOptions() {
        cboNXB.removeAllItems();
        cboNXB.addItem(new IdNameItem(null, "Tất cả"));

        String sql = "SELECT NXBID, TenNXB FROM NhaXuatBan ORDER BY TenNXB";
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                int id = rs.getInt("NXBID");
                String ten = rs.getNString("TenNXB");
                cboNXB.addItem(new IdNameItem(id, ten));
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi tải danh sách NXB: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadNgonNguOptions() {
        cboNgonNgu.removeAllItems();
        cboNgonNgu.addItem("Tất cả");

        String sql = """
                SELECT DISTINCT NgonNgu
                FROM Sach
                WHERE NgonNgu IS NOT NULL AND LTRIM(RTRIM(NgonNgu)) <> ''
                ORDER BY NgonNgu
                """;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String nn = rs.getNString("NgonNgu");
                cboNgonNgu.addItem(nn);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi tải danh sách ngôn ngữ: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ========================================================
    // FILTER LOGIC
    // ========================================================

    private void resetCommonFilter() {
        if (cboTheLoai.getItemCount() > 0) {
            cboTheLoai.setSelectedIndex(0);
        }
        if (cboNXB.getItemCount() > 0) {
            cboNXB.setSelectedIndex(0);
        }
        if (cboNgonNgu.getItemCount() > 0) {
            cboNgonNgu.setSelectedIndex(0);
        }
        spnNamFrom.setValue(0);
        spnNamTo.setValue(0);

        filterTheLoaiId = null;
        filterNxbId = null;
        filterNgonNgu = null;
        filterNamFrom = null;
        filterNamTo = null;

        applyCommonFilter();
    }

    private void applyCommonFilter() {
        // Cập nhật trạng thái filter
        IdNameItem theLoaiItem = (IdNameItem) cboTheLoai.getSelectedItem();
        filterTheLoaiId = (theLoaiItem != null) ? theLoaiItem.id : null;

        IdNameItem nxbItem = (IdNameItem) cboNXB.getSelectedItem();
        filterNxbId = (nxbItem != null) ? nxbItem.id : null;

        String nn = (String) cboNgonNgu.getSelectedItem();
        if (nn != null && !"Tất cả".equals(nn.trim())) {
            filterNgonNgu = nn.trim();
        } else {
            filterNgonNgu = null;
        }

        int nf = (Integer) spnNamFrom.getValue();
        int nt = (Integer) spnNamTo.getValue();

        if (nf > 0 && nt > 0 && nf > nt) {
            int tmp = nf;
            nf = nt;
            nt = tmp;
            spnNamFrom.setValue(nf);
            spnNamTo.setValue(nt);
        }

        filterNamFrom = (nf > 0 ? nf : null);
        filterNamTo = (nt > 0 ? nt : null);

        // Reload tất cả các view phụ thuộc filter
        loadDashboard();
        loadSachSummaryAndThin();
        loadCuonSach();
        loadLostDamaged();
    }

    private void appendCommonBookFilters(StringBuilder sql, List<Object> params, String sachAlias) {
        if (filterTheLoaiId != null) {
            sql.append(" AND EXISTS (SELECT 1 FROM Sach_TheLoai st WHERE st.SachID = ")
                    .append(sachAlias).append(".SachID AND st.TheLoaiID = ?)");
            params.add(filterTheLoaiId);
        }
        if (filterNxbId != null) {
            sql.append(" AND ").append(sachAlias).append(".NXBID = ?");
            params.add(filterNxbId);
        }
        if (filterNgonNgu != null && !filterNgonNgu.isBlank()) {
            sql.append(" AND ").append(sachAlias).append(".NgonNgu = ?");
            params.add(filterNgonNgu);
        }
        if (filterNamFrom != null && filterNamFrom > 0) {
            sql.append(" AND ").append(sachAlias).append(".NamXuatBan >= ?");
            params.add(filterNamFrom);
        }
        if (filterNamTo != null && filterNamTo > 0) {
            sql.append(" AND ").append(sachAlias).append(".NamXuatBan <= ?");
            params.add(filterNamTo);
        }
    }

    // ========================================================
    // DASHBOARD
    // ========================================================

    private void loadDashboard() {
        loadDashboardGeneralAndStatus();
        loadDashboardTopTheLoai();
    }

    private void loadDashboardGeneralAndStatus() {
        // 1) Tổng đầu sách theo filter
        long tongDauSach = 0;

        StringBuilder sqlSach = new StringBuilder("SELECT COUNT(*) AS Cnt FROM Sach s WHERE 1=1");
        List<Object> paramsSach = new ArrayList<>();
        appendCommonBookFilters(sqlSach, paramsSach, "s");

        // 2) Tổng cuốn + trạng thái + giá trị kho
        long tongCuon = 0;
        long sanSang = 0;
        long dangMuon = 0;
        long mat = 0;
        long huHong = 0;
        java.math.BigDecimal tongGiaTri = java.math.BigDecimal.ZERO;

        StringBuilder sqlCuon = new StringBuilder("""
                SELECT
                    COUNT(*) AS TongCuon,
                    SUM(CASE WHEN c.TrangThai = N'SAN_SANG' THEN 1 ELSE 0 END) AS SanSang,
                    SUM(CASE WHEN c.TrangThai = N'DANG_MUON' THEN 1 ELSE 0 END) AS DangMuon,
                    SUM(CASE WHEN c.TrangThai = N'MAT' THEN 1 ELSE 0 END) AS Mat,
                    SUM(CASE WHEN c.TrangThai = N'HU_HONG' THEN 1 ELSE 0 END) AS HuHong,
                    SUM(ISNULL(s.GiaBia, 0)) AS TongGiaTri
                FROM CuonSach c
                JOIN Sach s ON c.SachID = s.SachID
                WHERE 1=1
                """);
        List<Object> paramsCuon = new ArrayList<>();
        appendCommonBookFilters(sqlCuon, paramsCuon, "s");

        try (Connection con = JdbcHelper.getConnection()) {
            // Tổng đầu sách
            try (PreparedStatement ps = con.prepareStatement(sqlSach.toString())) {
                for (int i = 0; i < paramsSach.size(); i++) {
                    ps.setObject(i + 1, paramsSach.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        tongDauSach = rs.getLong("Cnt");
                    }
                }
            }

            // Tổng cuốn + trạng thái + giá trị
            try (PreparedStatement ps = con.prepareStatement(sqlCuon.toString())) {
                for (int i = 0; i < paramsCuon.size(); i++) {
                    ps.setObject(i + 1, paramsCuon.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        tongCuon = rs.getLong("TongCuon");
                        sanSang = rs.getLong("SanSang");
                        dangMuon = rs.getLong("DangMuon");
                        mat = rs.getLong("Mat");
                        huHong = rs.getLong("HuHong");
                        java.math.BigDecimal val = rs.getBigDecimal("TongGiaTri");
                        if (val != null) {
                            tongGiaTri = val;
                        }
                    }
                }
            }

            lblTongDauSach.setText(String.valueOf(tongDauSach));
            lblTongCuon.setText(String.valueOf(tongCuon));
            lblSanSang.setText(String.valueOf(sanSang));
            lblDangMuon.setText(String.valueOf(dangMuon));
            lblMat.setText(String.valueOf(mat));
            lblHuHong.setText(String.valueOf(huHong));
            lblTongGiaTri.setText(tongGiaTri.toPlainString() + " đ");

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi dashboard Sách & Kho: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadDashboardTopTheLoai() {
        clearTable(modelTopTheLoai);

        StringBuilder sql = new StringBuilder("""
                SELECT TOP 3 t.TenTheLoai, COUNT(*) AS SoCuon
                FROM CuonSach c
                JOIN Sach s ON c.SachID = s.SachID
                JOIN Sach_TheLoai st ON st.SachID = s.SachID
                JOIN TheLoai t ON t.TheLoaiID = st.TheLoaiID
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        appendCommonBookFilters(sql, params, "s");
        sql.append(" GROUP BY t.TenTheLoai ORDER BY COUNT(*) DESC, t.TenTheLoai");

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String ten = rs.getNString("TenTheLoai");
                    long soCuon = rs.getLong("SoCuon");
                    modelTopTheLoai.addRow(new Object[]{ten, soCuon});
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi dashboard Top thể loại: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ========================================================
    // TAB 1 – DATA
    // ========================================================

    private void loadSachSummaryAndThin() {
        clearTable(modelSachSummary);
        clearTable(modelSachThieuBan);

        StringBuilder sql = new StringBuilder("""
                SELECT
                    s.SachID,
                    s.MaSach,
                    s.TieuDe,
                    s.TacGia,
                    nxb.TenNXB,
                    s.NamXuatBan,
                    s.NgonNgu,
                    COUNT(c.CuonSachID) AS TongSoCuon,
                    SUM(CASE WHEN c.TrangThai = N'SAN_SANG' THEN 1 ELSE 0 END) AS SanSang,
                    SUM(CASE WHEN c.TrangThai = N'DANG_MUON' THEN 1 ELSE 0 END) AS DangMuon,
                    SUM(CASE WHEN c.TrangThai IN (N'MAT', N'HU_HONG') THEN 1 ELSE 0 END) AS MatHong
                FROM Sach s
                LEFT JOIN CuonSach c ON c.SachID = s.SachID
                LEFT JOIN NhaXuatBan nxb ON s.NXBID = nxb.NXBID
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        appendCommonBookFilters(sql, params, "s");
        sql.append("""
                GROUP BY s.SachID, s.MaSach, s.TieuDe, s.TacGia,
                         nxb.TenNXB, s.NamXuatBan, s.NgonNgu
                ORDER BY s.SachID DESC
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
                    String tenNXB = rs.getNString("TenNXB");
                    Integer namXB = (Integer) rs.getObject("NamXuatBan");
                    String ngonNgu = rs.getNString("NgonNgu");

                    long tongCuon = rs.getLong("TongSoCuon");
                    long sanSang = rs.getLong("SanSang");
                    long dangMuon = rs.getLong("DangMuon");
                    long matHong = rs.getLong("MatHong");

                    // TenTheLoai: subquery riêng
                    String tenTheLoai = fetchTenTheLoaiForSach(con, sachId);

                    modelSachSummary.addRow(new Object[]{
                            maSach,
                            tieuDe,
                            tacGia,
                            tenTheLoai,
                            tenNXB,
                            namXB != null ? namXB : null,
                            ngonNgu,
                            tongCuon,
                            sanSang,
                            dangMuon,
                            matHong
                    });

                    // Sách "thiếu bản" – logic:
                    //  TongSoCuon <= 1 hoặc (SanSang = 0 và TongSoCuon > 0)
                    boolean thieu = (tongCuon <= 1) || (tongCuon > 0 && sanSang == 0);
                    if (thieu) {
                        modelSachThieuBan.addRow(new Object[]{
                                maSach,
                                tieuDe,
                                tongCuon,
                                sanSang,
                                dangMuon,
                                matHong
                        });
                    }
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc tổng quan đầu sách: " + e.getMessage(),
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

    // ========================================================
    // TAB 2 – DATA
    // ========================================================

    private void resetCuonFilter() {
        txtSearchMaCuon.setText("");
        cboTrangThaiCuon.setSelectedIndex(0);
        txtViTri.setText("");
        loadCuonSach();
    }

    private void loadCuonSach() {
        clearTable(modelCuonSach);

        String maCuonKw = txtSearchMaCuon.getText().trim();
        String viTriKw = txtViTri.getText().trim();
        String trangThaiSel = (String) cboTrangThaiCuon.getSelectedItem();

        StringBuilder sql = new StringBuilder("""
                SELECT
                    c.MaCuon,
                    s.MaSach,
                    s.TieuDe,
                    c.TrangThai,
                    c.ViTri,
                    c.GhiChu
                FROM CuonSach c
                JOIN Sach s ON c.SachID = s.SachID
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        appendCommonBookFilters(sql, params, "s");

        if (maCuonKw.length() > 0) {
            sql.append(" AND c.MaCuon LIKE ?");
            params.add("%" + maCuonKw + "%");
        }
        if (viTriKw.length() > 0) {
            sql.append(" AND c.ViTri LIKE ?");
            params.add("%" + viTriKw + "%");
        }
        if (trangThaiSel != null && !"Tất cả".equals(trangThaiSel)) {
            sql.append(" AND c.TrangThai = ?");
            params.add(trangThaiSel);
        }

        sql.append(" ORDER BY c.MaCuon");

        long total = 0;
        long sanSang = 0;
        long dangMuon = 0;
        long mat = 0;
        long huHong = 0;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String maCuon = rs.getString("MaCuon");
                    String maSach = rs.getString("MaSach");
                    String tieuDe = rs.getNString("TieuDe");
                    String tt = rs.getNString("TrangThai");
                    String viTri = rs.getNString("ViTri");
                    String ghiChu = rs.getNString("GhiChu");

                    modelCuonSach.addRow(new Object[]{
                            maCuon,
                            maSach,
                            tieuDe,
                            tt,
                            viTri,
                            ghiChu
                    });

                    total++;
                    if (STATUS_SAN_SANG.equals(tt)) sanSang++;
                    else if (STATUS_DANG_MUON.equals(tt)) dangMuon++;
                    else if (STATUS_MAT.equals(tt)) mat++;
                    else if (STATUS_HU_HONG.equals(tt)) huHong++;
                }
            }

            lblSummaryCuon.setText(String.format(
                    "Hiển thị: %d cuốn (SAN_SANG: %d, DANG_MUON: %d, MAT: %d, HU_HONG: %d)",
                    total, sanSang, dangMuon, mat, huHong
            ));

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc danh sách cuốn sách: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ========================================================
    // TAB 3 – DATA
    // ========================================================

    private void loadLostDamaged() {
        clearTable(modelLostDamaged);

        StringBuilder sql = new StringBuilder("""
                SELECT
                    c.MaCuon,
                    s.MaSach,
                    s.TieuDe,
                    c.TrangThai,
                    s.GiaBia,
                    c.ViTri,
                    c.GhiChu
                FROM CuonSach c
                JOIN Sach s ON c.SachID = s.SachID
                WHERE c.TrangThai IN (N'MAT', N'HU_HONG')
                """);
        List<Object> params = new ArrayList<>();
        appendCommonBookFilters(sql, params, "s");
        sql.append(" ORDER BY c.MaCuon");

        long lostCount = 0;
        long damagedCount = 0;
        java.math.BigDecimal lostValue = java.math.BigDecimal.ZERO;
        java.math.BigDecimal damagedValue = java.math.BigDecimal.ZERO;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String maCuon = rs.getString("MaCuon");
                    String maSach = rs.getString("MaSach");
                    String tieuDe = rs.getNString("TieuDe");
                    String tt = rs.getNString("TrangThai");
                    java.math.BigDecimal giaBia = rs.getBigDecimal("GiaBia");
                    String viTri = rs.getNString("ViTri");
                    String ghiChu = rs.getNString("GhiChu");

                    modelLostDamaged.addRow(new Object[]{
                            maCuon,
                            maSach,
                            tieuDe,
                            tt,
                            giaBia != null ? giaBia.toPlainString() : null,
                            viTri,
                            ghiChu
                    });

                    if (giaBia == null) giaBia = java.math.BigDecimal.ZERO;

                    if (STATUS_MAT.equals(tt)) {
                        lostCount++;
                        lostValue = lostValue.add(giaBia);
                    } else if (STATUS_HU_HONG.equals(tt)) {
                        damagedCount++;
                        damagedValue = damagedValue.add(giaBia);
                    }
                }
            }

            java.math.BigDecimal totalLoss = lostValue.add(damagedValue);

            lblLostCount.setText("Số cuốn mất: " + lostCount);
            lblDamagedCount.setText("Số cuốn hư hỏng: " + damagedCount);
            lblLostValue.setText("Giá trị ước tính mất: " + lostValue.toPlainString() + " đ");
            lblDamagedValue.setText("Giá trị ước tính hư hỏng: " + damagedValue.toPlainString() + " đ");
            lblTotalLoss.setText("Tổng giá trị thất thoát: " + totalLoss.toPlainString() + " đ");

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi đọc danh sách mất/hư hỏng: " + e.getMessage(),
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
}
