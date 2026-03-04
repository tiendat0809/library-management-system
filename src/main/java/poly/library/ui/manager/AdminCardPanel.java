package poly.library.ui.manager;

import poly.library.service.impl.AdminCardService;
import poly.library.service.impl.AdminCardService.CardDateRange;
import poly.library.service.impl.AdminCardService.CardItem;
import poly.library.service.impl.AdminCardService.CardReportResult;
import poly.library.service.impl.AdminCardService.CardReportRow;
import poly.library.service.impl.AdminCardService.CardStats;
import poly.library.service.impl.AdminCardService.CardStatusFilter;
import poly.library.service.impl.AdminCardService.DeleteResult;
import poly.library.service.impl.AdminCardService.FeeConfigItem;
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
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Module Admin – Quản lý thẻ độc giả (UI):
 * - Chỉ xử lý giao diện + gọi AdminCardService.
 * - KHÔNG chứa JDBC / SQL.
 */
public class AdminCardPanel extends JPanel {

    // ========= SERVICE =========
    private final AdminCardService adminService = new AdminCardService();

    // ========= FILTER (TOP) =========
    private JComboBox<String> cboStatusFilter;
    private JComboBox<String> cboRangeFilter;
    private JButton btnApplyFilter;
    private JButton btnResetFilter;

    // ========= LEFT DASHBOARD =========
    private JLabel lblTotalCards;
    private JLabel lblActiveCards;
    private JLabel lblExpiredCards;
    private JLabel lblLockedCards;

    // ========= RIGHT TABS =========
    private JTabbedPane tabRight;

    // Tab 1 – Danh sách thẻ
    private JTable tblCards;
    private JLabel lblCardInfo;
    private JLabel lblCardDetail;
    private JButton btnLock;
    private JButton btnUnlock;
    private JButton btnBatchLock;
    private JButton btnBatchUnlock;
    private JButton btnDeleteSelected;

    // Tab 2 – Cấu hình phí
    private JTable tblFeeConfig;
    private JLabel lblFeeStatus;

    // Tab 3 – Báo cáo lệ phí thẻ
    private JTable tblCardReport;
    private JComboBox<String> cboReportRange;
    private JButton btnReloadReport;
    private JLabel lblReportSummary;
    private JLabel lblReportStatus;

    public AdminCardPanel() {
        initUI();
        initActions();
        reloadAllSafe();
    }

    // =========================================================
    // INIT UI
    // =========================================================

    private void initUI() {
        Theme theme = ThemeManager.getTheme();

        setLayout(new BorderLayout(8, 8));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        setBackground(theme.colors().get(ColorRole.SURFACE));

        // top filter
        add(buildTopFilterPanel(), BorderLayout.NORTH);

        // center split
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                buildLeftDashboard(), buildRightTabs());
        split.setResizeWeight(0.25);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setDividerSize(6);
        add(split, BorderLayout.CENTER);
    }

    private JComponent buildTopFilterPanel() {
        Theme theme = ThemeManager.getTheme();

        JPanel p = new JPanel(new BorderLayout(6, 0));
        p.setOpaque(false);

        JLabel title = new JLabel("Admin – Quản lý thẻ độc giả");
        title.setFont(theme.typography().titleFont.deriveFont(Font.BOLD, 16f));
        title.setForeground(theme.colors().get(ColorRole.ON_SURFACE));
        p.add(title, BorderLayout.WEST);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        controls.setOpaque(false);

        cboStatusFilter = new JComboBox<>(new String[]{
                "Tất cả trạng thái",
                "Hoạt động",
                "Hết hạn",
                "Khóa"
        });
        cboRangeFilter = new JComboBox<>(new String[]{
                "Không lọc ngày",
                "Đăng ký 7 ngày gần đây",
                "Đăng ký 30 ngày gần đây",
                "Đăng ký năm nay"
        });

        btnApplyFilter = new SecondaryButton("Áp dụng lọc");
        btnResetFilter = new SecondaryButton("Reset");

        controls.add(new JLabel("Trạng thái:"));
        controls.add(cboStatusFilter);
        controls.add(new JLabel("Khoảng thời gian:"));
        controls.add(cboRangeFilter);
        controls.add(btnApplyFilter);
        controls.add(btnResetFilter);

        p.add(controls, BorderLayout.EAST);
        return p;
    }

    private JComponent buildLeftDashboard() {
        Theme theme = ThemeManager.getTheme();

        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(4, 0, 4, 8));

        lblTotalCards   = buildStatsLabel("Tổng thẻ: 0");
        lblActiveCards  = buildStatsLabel("Hoạt động: 0");
        lblExpiredCards = buildStatsLabel("Hết hạn: 0");
        lblLockedCards  = buildStatsLabel("Khóa: 0");

        p.add(makeStatsCard("Tổng quan thẻ",
                lblTotalCards, lblActiveCards, lblExpiredCards, lblLockedCards));

        return p;
    }

    private JLabel buildStatsLabel(String text) {
        Theme theme = ThemeManager.getTheme();
        JLabel lbl = new JLabel(text);
        lbl.setFont(theme.typography().bodyFont.deriveFont(13f));
        lbl.setForeground(theme.colors().get(ColorRole.ON_SURFACE));
        return lbl;
    }

    private JComponent makeStatsCard(String title, JLabel... labels) {
        Theme theme = ThemeManager.getTheme();

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setOpaque(true);
        card.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        card.setBorder(new EmptyBorder(8, 8, 8, 8));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(theme.typography().bodyFont.deriveFont(Font.BOLD, 14f));
        lblTitle.setForeground(theme.colors().get(ColorRole.ON_SURFACE));

        card.add(lblTitle);
        card.add(Box.createVerticalStrut(4));
        for (JLabel l : labels) {
            card.add(l);
            card.add(Box.createVerticalStrut(2));
        }

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(card, BorderLayout.NORTH);
        return wrap;
    }

    private JComponent buildRightTabs() {
        Theme theme = ThemeManager.getTheme();

        tabRight = new JTabbedPane();
        tabRight.setFont(theme.typography().bodyFont.deriveFont(13f));

        tabRight.addTab("Danh sách thẻ", buildTabCards());
        tabRight.addTab("Cấu hình phí thẻ", buildTabFeeConfig());
        tabRight.addTab("Báo cáo lệ phí thẻ", buildTabCardReport());

        return tabRight;
    }

    // ---------------- Tab 1: Danh sách thẻ -------------------

    private JComponent buildTabCards() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 8));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        DefaultTableModel m = new DefaultTableModel(
                new Object[]{
                        "Chọn",        // 0 – checkbox
                        "DocGiaID",    // 1 – ẩn
                        "Mã ĐG",       // 2
                        "Họ tên",      // 3
                        "SĐT",         // 4
                        "Ngày DK",     // 5
                        "Ngày hết hạn",// 6
                        "Trạng thái",  // 7
                        "Ngày còn lại" // 8
                }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 0;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return switch (columnIndex) {
                    case 0 -> Boolean.class;
                    case 1 -> Integer.class;
                    case 5, 6 -> LocalDate.class;
                    case 8 -> Integer.class;
                    default -> String.class;
                };
            }
        };

        tblCards = new JTable(m);
        styleTable(tblCards);
        tblCards.getColumnModel().getColumn(0).setMaxWidth(50);
        tblCards.getColumnModel().getColumn(0).setMinWidth(40);

        // ẩn cột DocGiaID
        tblCards.getColumnModel().getColumn(1).setMinWidth(0);
        tblCards.getColumnModel().getColumn(1).setMaxWidth(0);
        tblCards.getColumnModel().getColumn(1).setPreferredWidth(0);

        JScrollPane scroll = new JScrollPane(tblCards);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        root.add(scroll, BorderLayout.CENTER);

        // bottom detail + buttons
        JPanel bottom = new JPanel(new BorderLayout(4, 4));
        bottom.setOpaque(false);

        lblCardInfo = new JLabel("Chưa chọn thẻ.");
        lblCardDetail = new JLabel(" ");
        lblCardInfo.setFont(theme.typography().bodyFont.deriveFont(12.5f));
        lblCardDetail.setFont(theme.typography().captionFont.deriveFont(11.5f));
        lblCardDetail.setForeground(theme.colors().get(ColorRole.ON_SURFACE_VARIANT));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(lblCardInfo);
        left.add(Box.createVerticalStrut(2));
        left.add(lblCardDetail);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        right.setOpaque(false);

        btnLock           = new SecondaryButton("Khóa thẻ");
        btnUnlock         = new SecondaryButton("Mở khóa thẻ");
        btnBatchLock      = new SecondaryButton("Khóa các thẻ chọn");
        btnBatchUnlock    = new SecondaryButton("Mở khóa các thẻ chọn");
        btnDeleteSelected = new PrimaryButton("Xóa độc giả đã chọn");

        right.add(btnLock);
        right.add(btnUnlock);
        right.add(btnBatchLock);
        right.add(btnBatchUnlock);
        right.add(btnDeleteSelected);

        bottom.add(left, BorderLayout.CENTER);
        bottom.add(right, BorderLayout.EAST);

        root.add(bottom, BorderLayout.SOUTH);
        return root;
    }

    // ---------------- Tab 2: Cấu hình phí thẻ ---------------

    private JComponent buildTabFeeConfig() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 8));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        DefaultTableModel m = new DefaultTableModel(
                new Object[]{"ID", "Loại thu", "Đơn giá", "Theo tháng", "Áp dụng từ", "Trạng thái", "Ghi chú"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return switch (columnIndex) {
                    case 0 -> Integer.class;
                    case 2 -> BigDecimal.class;
                    case 3 -> Boolean.class;
                    case 4 -> LocalDate.class;
                    default -> String.class;
                };
            }
        };

        tblFeeConfig = new JTable(m);
        styleTable(tblFeeConfig);
        tblFeeConfig.getColumnModel().getColumn(0).setMinWidth(0);
        tblFeeConfig.getColumnModel().getColumn(0).setMaxWidth(0);
        tblFeeConfig.getColumnModel().getColumn(0).setPreferredWidth(0);

        JScrollPane scroll = new JScrollPane(tblFeeConfig);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        root.add(scroll, BorderLayout.CENTER);

        lblFeeStatus = new JLabel(" ");
        lblFeeStatus.setFont(theme.typography().captionFont.deriveFont(11.5f));
        lblFeeStatus.setForeground(theme.colors().get(ColorRole.ON_SURFACE_VARIANT));

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.add(lblFeeStatus, BorderLayout.CENTER);

        root.add(bottom, BorderLayout.SOUTH);
        return root;
    }

    // ---------------- Tab 3: Báo cáo lệ phí thẻ -------------

    private JComponent buildTabCardReport() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 8));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        // top filter
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        top.setOpaque(false);

        cboReportRange = new JComboBox<>(new String[]{
                "30 ngày gần đây",
                "Năm nay",
                "Tất cả"
        });
        btnReloadReport = new SecondaryButton("Lọc");

        top.add(new JLabel("Khoảng thời gian:"));
        top.add(cboReportRange);
        top.add(btnReloadReport);

        root.add(top, BorderLayout.NORTH);

        // table
        DefaultTableModel m = new DefaultTableModel(
                new Object[]{"Ngày thu", "Mã phiếu thu", "Mã ĐG", "Họ tên", "Loại thu", "Số tháng", "Số tiền"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return switch (columnIndex) {
                    case 0 -> LocalDateTime.class;
                    case 5 -> Integer.class;
                    case 6 -> BigDecimal.class;
                    default -> String.class;
                };
            }
        };
        tblCardReport = new JTable(m);
        styleTable(tblCardReport);

        JScrollPane scroll = new JScrollPane(tblCardReport);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        root.add(scroll, BorderLayout.CENTER);

        // bottom summary
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);

        lblReportSummary = new JLabel("Tổng thu: 0 đ");
        lblReportSummary.setFont(theme.typography().bodyFont.deriveFont(12.5f));

        lblReportStatus = new JLabel(" ");
        lblReportStatus.setFont(theme.typography().captionFont.deriveFont(11.5f));
        lblReportStatus.setForeground(theme.colors().get(ColorRole.ON_SURFACE_VARIANT));

        bottom.add(lblReportSummary, BorderLayout.WEST);
        bottom.add(lblReportStatus, BorderLayout.EAST);

        root.add(bottom, BorderLayout.SOUTH);
        return root;
    }

    // =========================================================
    // ACTIONS
    // =========================================================

    private void initActions() {
        btnApplyFilter.addActionListener(e -> reloadCardListSafe());
        btnResetFilter.addActionListener(e -> {
            cboStatusFilter.setSelectedIndex(0);
            cboRangeFilter.setSelectedIndex(0);
            reloadCardListSafe();
        });

        tblCards.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateCardDetailFromSelection();
            }
        });

        btnLock.addActionListener(e -> lockSelectedSingleCard());
        btnUnlock.addActionListener(e -> unlockSelectedSingleCard());
        btnBatchLock.addActionListener(e -> lockBatchCards());
        btnBatchUnlock.addActionListener(e -> unlockBatchCards());

        btnDeleteSelected.addActionListener(e -> deleteSelectedReaders());

        btnReloadReport.addActionListener(e -> reloadReportSafe());
    }

    private void reloadAllSafe() {
        reloadDashboardSafe();
        reloadCardListSafe();
        loadFeeConfigSafe();
        reloadReportSafe();
    }

    private void reloadDashboardSafe() {
        try {
            loadDashboardStats();
        } catch (Exception ex) {
            ex.printStackTrace();
            lblTotalCards.setText("Tổng thẻ: lỗi DB");
        }
    }

    private void reloadCardListSafe() {
        try {
            loadCardList();
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Lỗi tải danh sách thẻ: " + ex.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadFeeConfigSafe() {
        try {
            loadFeeConfig();
            lblFeeStatus.setText("Đã tải cấu hình phí thẻ.");
        } catch (Exception ex) {
            ex.printStackTrace();
            lblFeeStatus.setText("Không đọc được cấu hình phí (có thể bảng ThamSoThuPhi chưa tồn tại).");
        }
    }

    private void reloadReportSafe() {
        try {
            loadReport();
        } catch (Exception ex) {
            ex.printStackTrace();
            lblReportStatus.setText("Không đọc được báo cáo lệ phí (có thể cột SoThang chưa có).");
        }
    }

    // =========================================================
    // DASHBOARD & CARD LIST (gọi service)
    // =========================================================

    private void loadDashboardStats() throws Exception {
        CardStats s = adminService.getCardStats();
        lblTotalCards.setText("Tổng thẻ: " + s.getTotal());
        lblActiveCards.setText("Hoạt động: " + s.getActive());
        lblExpiredCards.setText("Hết hạn: " + s.getExpired());
        lblLockedCards.setText("Khóa: " + s.getLocked());
    }

    private CardStatusFilter getStatusFilterFromUI() {
        int idx = cboStatusFilter.getSelectedIndex();
        return switch (idx) {
            case 1 -> CardStatusFilter.HOAT_DONG;
            case 2 -> CardStatusFilter.HET_HAN;
            case 3 -> CardStatusFilter.KHOA;
            default -> CardStatusFilter.ALL;
        };
    }

    private CardDateRange getDateRangeFromUI() {
        int idx = cboRangeFilter.getSelectedIndex();
        return switch (idx) {
            case 1 -> CardDateRange.LAST_7_DAYS;
            case 2 -> CardDateRange.LAST_30_DAYS;
            case 3 -> CardDateRange.THIS_YEAR;
            default -> CardDateRange.NONE;
        };
    }

    private void loadCardList() throws Exception {
        DefaultTableModel m = (DefaultTableModel) tblCards.getModel();
        m.setRowCount(0);

        CardStatusFilter statusFilter = getStatusFilterFromUI();
        CardDateRange dateRange = getDateRangeFromUI();

        List<CardItem> items = adminService.findCards(statusFilter, dateRange);

        for (CardItem item : items) {
            m.addRow(new Object[]{
                    Boolean.FALSE,
                    item.getDocGiaId(),
                    item.getMaDocGia(),
                    item.getHoTen(),
                    item.getSoDienThoai(),
                    item.getNgayDangKy(),
                    item.getNgayHetHan(),
                    item.getTrangThai(),
                    item.getDaysLeft()
            });
        }
    }

    private void updateCardDetailFromSelection() {
        int row = tblCards.getSelectedRow();
        if (row < 0) {
            lblCardInfo.setText("Chưa chọn thẻ.");
            lblCardDetail.setText(" ");
            return;
        }
        row = tblCards.convertRowIndexToModel(row);
        DefaultTableModel m = (DefaultTableModel) tblCards.getModel();

        String ma = String.valueOf(m.getValueAt(row, 2));
        String hoTen = String.valueOf(m.getValueAt(row, 3));
        String trangThai = String.valueOf(m.getValueAt(row, 7));
        Object dHHObj = m.getValueAt(row, 6);
        Object daysLeftObj = m.getValueAt(row, 8);

        lblCardInfo.setText("Đang chọn: " + ma + " – " + hoTen);
        lblCardDetail.setText("Trạng thái: " + trangThai
                + " | Hết hạn: " + (dHHObj != null ? dHHObj : "–")
                + " | Số ngày còn lại: " + (daysLeftObj != null ? daysLeftObj : "–"));
    }

    private Integer getSelectedSingleDocGiaId() {
        int row = tblCards.getSelectedRow();
        if (row < 0) return null;
        row = tblCards.convertRowIndexToModel(row);
        DefaultTableModel m = (DefaultTableModel) tblCards.getModel();
        return (Integer) m.getValueAt(row, 1);
    }

    private int[] getSelectedDocGiaIds() {
        DefaultTableModel m = (DefaultTableModel) tblCards.getModel();
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < m.getRowCount(); i++) {
            Object val = m.getValueAt(i, 0);
            if (val instanceof Boolean && (Boolean) val) {
                Integer id = (Integer) m.getValueAt(i, 1);
                if (id != null) ids.add(id);
            }
        }
        int[] arr = new int[ids.size()];
        for (int i = 0; i < ids.size(); i++) {
            arr[i] = ids.get(i);
        }
        return arr;
    }

    private void lockSelectedSingleCard() {
        Integer id = getSelectedSingleDocGiaId();
        if (id == null) {
            JOptionPane.showMessageDialog(this,
                    "Chọn 1 thẻ (dòng) để khóa.",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (JOptionPane.showConfirmDialog(this,
                "Khóa thẻ độc giả này?",
                "Xác nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            adminService.lockCard(id);
            reloadDashboardSafe();
            reloadCardListSafe();
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Lỗi khóa thẻ: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void unlockSelectedSingleCard() {
        Integer id = getSelectedSingleDocGiaId();
        if (id == null) {
            JOptionPane.showMessageDialog(this,
                    "Chọn 1 thẻ (dòng) để mở khóa.",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (JOptionPane.showConfirmDialog(this,
                "Mở khóa thẻ độc giả này?",
                "Xác nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            adminService.unlockCard(id);
            reloadDashboardSafe();
            reloadCardListSafe();
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Lỗi mở khóa thẻ: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void lockBatchCards() {
        int[] ids = getSelectedDocGiaIds();
        if (ids.length == 0) {
            JOptionPane.showMessageDialog(this,
                    "Tick vào cột 'Chọn' các thẻ cần khóa.",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (JOptionPane.showConfirmDialog(this,
                "Khóa " + ids.length + " thẻ đã chọn?",
                "Xác nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            adminService.lockCards(ids);
            reloadDashboardSafe();
            reloadCardListSafe();
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Lỗi khóa thẻ hàng loạt: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void unlockBatchCards() {
        int[] ids = getSelectedDocGiaIds();
        if (ids.length == 0) {
            JOptionPane.showMessageDialog(this,
                    "Tick vào cột 'Chọn' các thẻ cần mở khóa.",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (JOptionPane.showConfirmDialog(this,
                "Mở khóa " + ids.length + " thẻ đã chọn?",
                "Xác nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            adminService.unlockCards(ids);
            reloadDashboardSafe();
            reloadCardListSafe();
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Lỗi mở khóa thẻ hàng loạt: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteSelectedReaders() {
        int[] ids = getSelectedDocGiaIds();
        if (ids.length == 0) {
            JOptionPane.showMessageDialog(this,
                    "Tick vào cột 'Chọn' các độc giả cần xóa.",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Xóa " + ids.length + " độc giả đã chọn?\n" +
                        "Lưu ý: những độc giả đã có dữ liệu mượn sách / phiếu thu có thể không xóa được.",
                "Xác nhận xóa", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            DeleteResult result = adminService.deleteReaders(ids);
            reloadDashboardSafe();
            reloadCardListSafe();

            StringBuilder msg = new StringBuilder();
            msg.append("Đã xóa thành công: ").append(result.getSuccessCount()).append(" độc giả.");
            if (result.getFailCount() > 0) {
                msg.append(" Không xóa được: ").append(result.getFailCount())
                        .append(" (có thể do ràng buộc dữ liệu).");
            }

            JOptionPane.showMessageDialog(this,
                    msg.toString(),
                    "Kết quả xóa", JOptionPane.INFORMATION_MESSAGE);

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Lỗi xóa độc giả: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // =========================================================
    // FEE CONFIG
    // =========================================================

    private void loadFeeConfig() throws Exception {
        DefaultTableModel m = (DefaultTableModel) tblFeeConfig.getModel();
        m.setRowCount(0);

        List<FeeConfigItem> items = adminService.getFeeConfigs();
        for (FeeConfigItem item : items) {
            m.addRow(new Object[]{
                    item.getId(),
                    item.getLoaiThu(),
                    item.getDonGia(),
                    item.isTinhTheoThang(),
                    item.getApDungTuNgay(),
                    item.getTrangThai(),
                    item.getGhiChu()
            });
        }
    }

    // =========================================================
    // CARD FEE REPORT
    // =========================================================

    private AdminCardService.ReportRange getReportRangeFromUI() {
        int idx = cboReportRange.getSelectedIndex();
        return switch (idx) {
            case 1 -> AdminCardService.ReportRange.THIS_YEAR;
            case 2 -> AdminCardService.ReportRange.ALL;
            default -> AdminCardService.ReportRange.LAST_30_DAYS;
        };
    }

    private void loadReport() throws Exception {
        DefaultTableModel m = (DefaultTableModel) tblCardReport.getModel();
        m.setRowCount(0);

        AdminCardService.ReportRange range = getReportRangeFromUI();
        CardReportResult result = adminService.getCardFeeReport(range);

        for (CardReportRow row : result.getRows()) {
            m.addRow(new Object[]{
                    row.getNgayThu(),
                    row.getMaPhieuThu(),
                    row.getMaDocGia(),
                    row.getHoTen(),
                    row.getLoaiThu(),
                    row.getSoThang(),
                    row.getSoTien()
            });
        }

        lblReportSummary.setText("Tổng thu: " + result.getTotal() + " đ");
        lblReportStatus.setText("Đã tải " + m.getRowCount() + " dòng dữ liệu.");
    }

    // =========================================================
    // UTILS
    // =========================================================

    private void styleTable(JTable table) {
        Theme theme = ThemeManager.getTheme();
        table.setRowHeight(26);
        table.setFillsViewportHeight(true);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JTableHeader h = table.getTableHeader();
        h.setReorderingAllowed(false);
        h.setFont(theme.typography().bodyFont.deriveFont(Font.BOLD, 12f));
        h.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        h.setForeground(theme.colors().get(ColorRole.ON_SURFACE));
    }
}
