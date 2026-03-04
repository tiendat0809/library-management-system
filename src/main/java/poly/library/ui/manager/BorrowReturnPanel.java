package poly.library.ui.manager;

import poly.library.common.exception.AuthContext;
import poly.library.dao.core.JdbcHelper;
import poly.library.domain.entity.CuonSach;
import poly.library.domain.entity.DocGia;
import poly.library.domain.entity.Sach;
import poly.library.domain.entity.TaiKhoan;
import poly.library.dto.*;
import poly.library.dto.ReceiptResult;
import poly.library.service.impl.*;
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
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.List;


/**
 * Màn hình “Quản lý mượn – trả” layout 2.0
 * Cột trái: Độc giả
 * Cột phải: Tab Đang mượn/Trả – Mượn thêm – Lịch sử & Phạt
 */
public class BorrowReturnPanel extends JPanel {

    // ===== service layer =====
    private final DocGiaService docGiaService = new DocGiaService();
    private final MuonTraService muonTraService = new MuonTraService();
    private final SachService sachService = new SachService();
    private final PhieuThuService phieuThuService = new PhieuThuService();
    private final ThamSoMuonTraService thamSoService = new ThamSoMuonTraService();

    // ===== state =====
    private Integer currentDocGiaId = null;
    private ReaderSummary currentSummary = null;
    private BorrowContext currentBorrowContext = null;

    // ===== UI – left (Độc giả) =====
    private JComboBox<String> cboSearchType;
    private JTextField txtSearchReader;
    private JButton btnSearchReader;
    private JTable tblReaders;
    private JLabel lblSelectedReader;
    private JLabel lblReaderStatus;
    private JLabel lblReaderStats;

    // ===== UI – right tabs =====
    private JTabbedPane tabRight;

    // Tab 1 – Đang mượn / Trả
    private JTable tblDangMuon;
    private JTextField txtScanReturn;
    private JLabel lblReturnSummary;
    private JLabel lblReturnMessage;
    private JCheckBox chkAutoReceipt;
    private JButton btnConfirmReturn;
    private JButton btnSelectAllReturn;

    // Tab 2 – Mượn thêm
    private JLabel lblBorrowInfo;
    private JTable tblDauSach;
    private JTable tblCuonSanSang;
    private JTable tblGioMuon;
    private JTextField txtSearchBook;
    private JButton btnSearchBook;
    private JButton btnAddToCart;
    private JButton btnRemoveFromCart;
    private JButton btnCreateBorrow;
    private JLabel lblBorrowMessage;

    // nút chọn/bỏ chọn cho “Cuốn sẵn sàng” và “Giỏ mượn”
    private JButton btnSelectAllCuon;
    private JButton btnUnselectAllCuon;
    private JButton btnSelectAllCart;
    private JButton btnUnselectAllCart;

    // Tab 3 – Lịch sử & Phạt
    private JTable tblHistory;
    private JTable tblDebts;
    private JTextField txtThuSoTien;
    private JButton btnThuTien;
    private JLabel lblDebtSummary;

    public BorrowReturnPanel() {
        initUI();
        initKeyBindings();
    }

    // =========================================================
    // INIT UI
    // =========================================================

    private void initUI() {
        Theme theme = ThemeManager.getTheme();

        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(12, 12, 12, 12));
        // nền xám chung
        setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        setOpaque(true);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                buildLeftPanel(), buildRightTabs());
        split.setResizeWeight(0.30);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setDividerSize(6);
        add(split, BorderLayout.CENTER);
    }

    private JComponent buildLeftPanel() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setOpaque(false);

        // --- header title ---
        JLabel header = new JLabel("Độc giả");
        header.setFont(theme.typography().titleFont.deriveFont(Font.BOLD, 16f));
        header.setForeground(theme.colors().get(ColorRole.ON_SURFACE));
        header.setBorder(new EmptyBorder(0, 0, 4, 0));
        root.add(header, BorderLayout.NORTH);

        // --- search bar ---
        JPanel searchPanel = new JPanel(new BorderLayout(6, 0));
        searchPanel.setOpaque(false);

        cboSearchType = new JComboBox<>(new String[]{"Mã độc giả", "Số điện thoại", "Họ tên"});
        cboSearchType.setFont(theme.typography().bodyFont.deriveFont(13f));

        txtSearchReader = new JTextField();

        btnSearchReader = new SecondaryButton("Tìm (Enter)");

        searchPanel.add(cboSearchType, BorderLayout.WEST);
        searchPanel.add(txtSearchReader, BorderLayout.CENTER);
        searchPanel.add(btnSearchReader, BorderLayout.EAST);

        // --- result table ---
        DefaultTableModel m = new DefaultTableModel(
                new Object[]{"ID", "Mã ĐG", "Họ tên", "SĐT", "Trạng thái"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblReaders = new JTable(m);
        // Ẩn cột ID
        tblReaders.getColumnModel().getColumn(0).setMinWidth(0);
        tblReaders.getColumnModel().getColumn(0).setMaxWidth(0);
        tblReaders.getColumnModel().getColumn(0).setPreferredWidth(0);
        styleTable(tblReaders);

        JScrollPane scrollReaders = new JScrollPane(tblReaders);
        scrollReaders.setBorder(BorderFactory.createEmptyBorder());
        scrollReaders.getViewport().setOpaque(true);
        scrollReaders.getViewport().setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));

        // --- selected card ---
        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setOpaque(false);
        infoPanel.setBorder(new EmptyBorder(8, 4, 4, 4));

        lblSelectedReader = new JLabel("Chưa chọn độc giả.");
        lblReaderStatus = new JLabel("Trạng thái: -");
        lblReaderStats = new JLabel("Sách đang mượn: 0  |  Nợ phạt: 0 đ");

        lblSelectedReader.setFont(theme.typography().bodyFont.deriveFont(Font.BOLD, 13f));
        lblReaderStatus.setFont(theme.typography().bodyFont.deriveFont(12f));
        lblReaderStats.setFont(theme.typography().captionFont.deriveFont(11f));

        lblSelectedReader.setForeground(theme.colors().get(ColorRole.ON_SURFACE));
        lblReaderStatus.setForeground(theme.colors().get(ColorRole.ON_SURFACE_VARIANT));
        lblReaderStats.setForeground(theme.colors().get(ColorRole.ON_SURFACE_VARIANT));

        infoPanel.add(lblSelectedReader);
        infoPanel.add(Box.createVerticalStrut(4));
        infoPanel.add(lblReaderStatus);
        infoPanel.add(Box.createVerticalStrut(4));
        infoPanel.add(lblReaderStats);

        JPanel bottomWrapper = new JPanel(new BorderLayout());
        bottomWrapper.setOpaque(false);
        bottomWrapper.setBorder(BorderFactory.createTitledBorder("Thông tin độc giả"));
        bottomWrapper.add(infoPanel, BorderLayout.CENTER);

        // stack search + table + info
        JPanel centerWrap = new JPanel(new BorderLayout(0, 8));
        centerWrap.setOpaque(false);
        centerWrap.add(searchPanel, BorderLayout.NORTH);
        centerWrap.add(scrollReaders, BorderLayout.CENTER);
        centerWrap.add(bottomWrapper, BorderLayout.SOUTH);

        root.add(centerWrap, BorderLayout.CENTER);

        // --- events ---
        btnSearchReader.addActionListener(e -> handleSearchReader());
        txtSearchReader.addActionListener(e -> handleSearchReader());
        tblReaders.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                handleSelectReaderFromTable();
            }
        });

        return root;
    }

    private JComponent buildRightTabs() {
        Theme theme = ThemeManager.getTheme();

        tabRight = new JTabbedPane();
        tabRight.setFont(theme.typography().bodyFont.deriveFont(13f));
        tabRight.setOpaque(true);
        tabRight.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));

        tabRight.addTab("Đang mượn / Trả", buildTabDangMuon());
        tabRight.addTab("Mượn thêm", buildTabBorrowMore());
        tabRight.addTab("Lịch sử & Phạt", buildTabHistory());
        tabRight.setEnabledAt(0, false);
        tabRight.setEnabledAt(1, false);
        tabRight.setEnabledAt(2, false);
        return tabRight;
    }

    // -------- Tab 1: Đang mượn / Trả --------------------------------

    private JComponent buildTabDangMuon() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 8));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        // top: scan
        JPanel top = new JPanel(new BorderLayout(4, 0));
        top.setOpaque(false);
        JLabel lblScan = new JLabel("Quét mã cuốn:");
        lblScan.setFont(theme.typography().bodyFont.deriveFont(13f));
        txtScanReturn = new JTextField();
        top.add(lblScan, BorderLayout.WEST);
        top.add(txtScanReturn, BorderLayout.CENTER);

        // center: table
        DefaultTableModel m = new DefaultTableModel(
                new Object[]{"Trả", "Mã cuốn", "Tên sách",
                        "Hạn trả", "Ngày trả", "Số ngày trễ", "Tiền phạt"}, 0) {
            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return switch (columnIndex) {
                    case 0 -> Boolean.class;
                    case 5 -> Integer.class;
                    case 6 -> BigDecimal.class;
                    default -> Object.class;
                };
            }

            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 0; // chỉ tick cột "Trả"
            }
        };
        tblDangMuon = new JTable(m);
        styleTable(tblDangMuon);
        JScrollPane scroll = new JScrollPane(tblDangMuon);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setOpaque(true);
        scroll.getViewport().setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));

        // bottom: summary + buttons
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);

        lblReturnSummary = new JLabel("Chưa chọn cuốn trả.");
        lblReturnMessage = new JLabel(" ");
        lblReturnMessage.setForeground(Color.RED);
        lblReturnSummary.setFont(theme.typography().bodyFont.deriveFont(12.5f));
        lblReturnMessage.setFont(theme.typography().captionFont.deriveFont(11.5f));

        JPanel bottomLeft = new JPanel();
        bottomLeft.setOpaque(false);
        bottomLeft.setLayout(new BoxLayout(bottomLeft, BoxLayout.Y_AXIS));
        bottomLeft.add(lblReturnSummary);
        bottomLeft.add(Box.createVerticalStrut(2));
        bottomLeft.add(lblReturnMessage);

        JPanel bottomRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        bottomRight.setOpaque(false);
        chkAutoReceipt = new JCheckBox("Tạo phiếu thu luôn");
        chkAutoReceipt.setOpaque(false);
        chkAutoReceipt.setFont(theme.typography().captionFont.deriveFont(11.5f));

        btnSelectAllReturn = new SecondaryButton("Chọn tất cả");
        btnConfirmReturn = new PrimaryButton("Xác nhận trả (F9)");

        bottomRight.add(chkAutoReceipt);
        bottomRight.add(btnSelectAllReturn);
        bottomRight.add(btnConfirmReturn);

        bottom.add(bottomLeft, BorderLayout.CENTER);
        bottom.add(bottomRight, BorderLayout.EAST);

        root.add(top, BorderLayout.NORTH);
        root.add(scroll, BorderLayout.CENTER);
        root.add(bottom, BorderLayout.SOUTH);

        // events
        txtScanReturn.addActionListener(e -> handleScanReturnCode());
        btnConfirmReturn.addActionListener(e -> handleConfirmReturn());
        btnSelectAllReturn.addActionListener(e -> selectAllReturn());
        tblDangMuon.getModel().addTableModelListener(e -> updateReturnSummary());

        return root;
    }

    // -------- Tab 2: Mượn thêm --------------------------------------

    private JComponent buildTabBorrowMore() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 8));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        // top info
        lblBorrowInfo = new JLabel("Chưa chọn độc giả.");
        lblBorrowInfo.setFont(theme.typography().bodyFont.deriveFont(12.5f));
        root.add(lblBorrowInfo, BorderLayout.NORTH);

        // center: split – left (đầu sách) – right (cuốn & giỏ)
        JSplitPane splitCenter = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitCenter.setResizeWeight(0.5);
        splitCenter.setBorder(BorderFactory.createEmptyBorder());

        // left – search + table đầu sách
        JPanel left = new JPanel(new BorderLayout(4, 4));
        left.setOpaque(false);
        JPanel searchBookPanel = new JPanel(new BorderLayout(4, 0));
        searchBookPanel.setOpaque(false);
        txtSearchBook = new JTextField();
        btnSearchBook = new SecondaryButton("Tìm sách");
        JLabel lblSearchBook = new JLabel("Tìm sách:");
        lblSearchBook.setFont(theme.typography().bodyFont.deriveFont(13f));

        searchBookPanel.add(lblSearchBook, BorderLayout.WEST);
        searchBookPanel.add(txtSearchBook, BorderLayout.CENTER);
        searchBookPanel.add(btnSearchBook, BorderLayout.EAST);
        left.add(searchBookPanel, BorderLayout.NORTH);

        DefaultTableModel mDauSach = new DefaultTableModel(
                new Object[]{"ID", "Mã sách", "Nhan đề", "Tác giả", "NXB"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblDauSach = new JTable(mDauSach);
        tblDauSach.getColumnModel().getColumn(0).setMinWidth(0);
        tblDauSach.getColumnModel().getColumn(0).setMaxWidth(0);
        tblDauSach.getColumnModel().getColumn(0).setPreferredWidth(0);
        styleTable(tblDauSach);

        JScrollPane scrollDauSach = new JScrollPane(tblDauSach);
        scrollDauSach.setBorder(BorderFactory.createEmptyBorder());
        scrollDauSach.getViewport().setOpaque(true);
        scrollDauSach.getViewport().setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));

        left.add(scrollDauSach, BorderLayout.CENTER);

        // right – trên: cuốn sẵn sàng, dưới: giỏ mượn
        JPanel right = new JPanel(new BorderLayout(4, 4));
        right.setOpaque(false);

        // bảng cuốn sẵn sàng
        DefaultTableModel mCuon = new DefaultTableModel(
                new Object[]{"Chọn", "ID", "Mã cuốn", "Vị trí"}, 0) {
            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return columnIndex == 0 ? Boolean.class : Object.class;
            }

            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 0;
            }
        };
        tblCuonSanSang = new JTable(mCuon);
        tblCuonSanSang.getColumnModel().getColumn(1).setMinWidth(0);
        tblCuonSanSang.getColumnModel().getColumn(1).setMaxWidth(0);
        tblCuonSanSang.getColumnModel().getColumn(1).setPreferredWidth(0);
        styleTable(tblCuonSanSang);

        JScrollPane scrollCuon = new JScrollPane(tblCuonSanSang);
        scrollCuon.setBorder(BorderFactory.createEmptyBorder());
        scrollCuon.getViewport().setOpaque(true);
        scrollCuon.getViewport().setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));

        JPanel cuonButtonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        cuonButtonPanel.setOpaque(false);
        btnSelectAllCuon = new SecondaryButton("Chọn tất cả");
        btnUnselectAllCuon = new SecondaryButton("Bỏ chọn");
        cuonButtonPanel.add(btnSelectAllCuon);
        cuonButtonPanel.add(btnUnselectAllCuon);

        JPanel topRight = new JPanel(new BorderLayout());
        topRight.setOpaque(false);
        topRight.setBorder(BorderFactory.createTitledBorder("Cuốn sẵn sàng"));
        topRight.add(cuonButtonPanel, BorderLayout.NORTH);
        topRight.add(scrollCuon, BorderLayout.CENTER);

        // Giỏ mượn
        DefaultTableModel mGio = new DefaultTableModel(
                new Object[]{"Chọn", "Mã cuốn", "Tên sách"}, 0) {
            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return columnIndex == 0 ? Boolean.class : Object.class;
            }

            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 0;
            }
        };
        tblGioMuon = new JTable(mGio);
        styleTable(tblGioMuon);

        JScrollPane scrollGio = new JScrollPane(tblGioMuon);
        scrollGio.setBorder(BorderFactory.createEmptyBorder());
        scrollGio.getViewport().setOpaque(true);
        scrollGio.getViewport().setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));

        JPanel btnCartPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        btnCartPanel.setOpaque(false);
        btnAddToCart = new PrimaryButton(">> Thêm vào giỏ");
        btnSelectAllCart = new SecondaryButton("Chọn tất cả");
        btnUnselectAllCart = new SecondaryButton("Bỏ chọn");
        btnRemoveFromCart = new SecondaryButton("Xóa mục chọn");

        btnCartPanel.add(btnAddToCart);
        btnCartPanel.add(btnSelectAllCart);
        btnCartPanel.add(btnUnselectAllCart);
        btnCartPanel.add(btnRemoveFromCart);

        JPanel bottomRight = new JPanel(new BorderLayout());
        bottomRight.setOpaque(false);
        bottomRight.setBorder(BorderFactory.createTitledBorder("Giỏ mượn"));
        bottomRight.add(scrollGio, BorderLayout.CENTER);
        bottomRight.add(btnCartPanel, BorderLayout.SOUTH);

        JSplitPane splitRight = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                topRight, bottomRight);
        splitRight.setResizeWeight(0.5);
        splitRight.setBorder(BorderFactory.createEmptyBorder());
        right.add(splitRight, BorderLayout.CENTER);

        splitCenter.setLeftComponent(left);
        splitCenter.setRightComponent(right);
        root.add(splitCenter, BorderLayout.CENTER);

        // bottom – create borrow
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        lblBorrowMessage = new JLabel(" ");
        lblBorrowMessage.setForeground(Color.RED);
        lblBorrowMessage.setFont(theme.typography().captionFont.deriveFont(11.5f));
        btnCreateBorrow = new PrimaryButton("Tạo phiếu mượn (F8)");

        bottom.add(lblBorrowMessage, BorderLayout.CENTER);
        JPanel btnWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        btnWrap.setOpaque(false);
        btnWrap.add(btnCreateBorrow);
        bottom.add(btnWrap, BorderLayout.EAST);

        root.add(bottom, BorderLayout.SOUTH);

        // events
        btnSearchBook.addActionListener(e -> handleSearchBook());
        txtSearchBook.addActionListener(e -> handleSearchBook());
        tblDauSach.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                handleSelectDauSach();
            }
        });
        btnAddToCart.addActionListener(e -> handleAddToCart());
        btnRemoveFromCart.addActionListener(e -> handleRemoveFromCart());
        btnCreateBorrow.addActionListener(e -> handleCreateBorrow());

        btnSelectAllCuon.addActionListener(e -> selectAllCuon(true));
        btnUnselectAllCuon.addActionListener(e -> selectAllCuon(false));
        btnSelectAllCart.addActionListener(e -> selectAllCart(true));
        btnUnselectAllCart.addActionListener(e -> selectAllCart(false));

        return root;
    }

    // -------- Tab 3: Lịch sử & Phạt ---------------------------------

    private JComponent buildTabHistory() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 8));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        // history table
        DefaultTableModel mHis = new DefaultTableModel(
                new Object[]{"ID", "Mã phiếu", "Ngày mượn",
                        "Ngày trả cuối", "Tổng phạt", "Trạng thái"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblHistory = new JTable(mHis);
        tblHistory.getColumnModel().getColumn(0).setMinWidth(0);
        tblHistory.getColumnModel().getColumn(0).setMaxWidth(0);
        tblHistory.getColumnModel().getColumn(0).setPreferredWidth(0);
        styleTable(tblHistory);

        JScrollPane scrollHis = new JScrollPane(tblHistory);
        scrollHis.setBorder(BorderFactory.createEmptyBorder());
        scrollHis.getViewport().setOpaque(true);
        scrollHis.getViewport().setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));

        root.add(scrollHis, BorderLayout.CENTER);

        // debts + thu tiền
        JPanel bottom = new JPanel(new BorderLayout(4, 4));
        bottom.setOpaque(false);

        DefaultTableModel mDebt = new DefaultTableModel(
                new Object[]{"PhieuMuonID", "Mã phiếu", "Còn nợ"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return columnIndex == 2 ? BigDecimal.class : Object.class;
            }
        };
        tblDebts = new JTable(mDebt);
        tblDebts.getColumnModel().getColumn(0).setMinWidth(0);
        tblDebts.getColumnModel().getColumn(0).setMaxWidth(0);
        tblDebts.getColumnModel().getColumn(0).setPreferredWidth(0);
        styleTable(tblDebts);

        JScrollPane scrollDebt = new JScrollPane(tblDebts);
        scrollDebt.setBorder(BorderFactory.createEmptyBorder());
        scrollDebt.getViewport().setOpaque(true);
        scrollDebt.getViewport().setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));

        bottom.add(scrollDebt, BorderLayout.CENTER);

        JPanel payPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        payPanel.setOpaque(false);
        lblDebtSummary = new JLabel("Tổng nợ: 0 đ");
        lblDebtSummary.setFont(theme.typography().bodyFont.deriveFont(12.5f));

        txtThuSoTien = new JTextField(10);
        btnThuTien = new PrimaryButton("Tạo phiếu thu (F10)");

        payPanel.add(lblDebtSummary);
        payPanel.add(new JLabel("Thu số tiền (bỏ trống = đủ):"));
        payPanel.add(txtThuSoTien);
        payPanel.add(btnThuTien);

        bottom.add(payPanel, BorderLayout.SOUTH);

        root.add(bottom, BorderLayout.SOUTH);

        btnThuTien.addActionListener(e -> handleThuTienPhat());

        return root;
    }

    // =========================================================
    // KEY BINDINGS
    // =========================================================

    private void initKeyBindings() {
        InputMap im = getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        ActionMap am = getActionMap();

        im.put(KeyStroke.getKeyStroke("F3"), "focusSearchReader");
        am.put("focusSearchReader", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                txtSearchReader.requestFocusInWindow();
                txtSearchReader.selectAll();
            }
        });

        im.put(KeyStroke.getKeyStroke("F4"), "focusScanBook");
        am.put("focusScanBook", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                txtScanReturn.requestFocusInWindow();
                txtScanReturn.selectAll();
            }
        });

        im.put(KeyStroke.getKeyStroke("F8"), "createBorrow");
        am.put("createBorrow", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (tabRight.getSelectedIndex() == 1) {
                    handleCreateBorrow();
                }
            }
        });

        im.put(KeyStroke.getKeyStroke("F9"), "confirmReturn");
        am.put("confirmReturn", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (tabRight.getSelectedIndex() == 0) {
                    handleConfirmReturn();
                }
            }
        });

        im.put(KeyStroke.getKeyStroke("F10"), "thuTienPhat");
        am.put("thuTienPhat", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (tabRight.getSelectedIndex() == 2) {
                    handleThuTienPhat();
                }
            }
        });
    }

    // =========================================================
    // HANDLERS – LEFT
    // =========================================================

    private void handleSearchReader() {
        String keyword = txtSearchReader.getText().trim();
        if (keyword.isEmpty()) {
            clearTable((DefaultTableModel) tblReaders.getModel());
            return;
        }

        ReaderService.SearchType type = switch (cboSearchType.getSelectedIndex()) {
            case 0 -> ReaderService.SearchType.MA_DOC_GIA;
            case 1 -> ReaderService.SearchType.SO_DIEN_THOAI;
            default -> ReaderService.SearchType.HO_TEN;
        };

        List<ReaderSearchResult> list =
                docGiaService.search(type, keyword);

        DefaultTableModel m = (DefaultTableModel) tblReaders.getModel();
        clearTable(m);
        for (ReaderSearchResult r : list) {
            m.addRow(new Object[]{
                    r.getId(),
                    r.getMaDocGia(),
                    r.getHoTen(),
                    r.getSoDienThoai(),
                    r.getTrangThai()
            });
        }

        if (list.size() == 1) {
            tblReaders.setRowSelectionInterval(0, 0);
            handleSelectReaderFromTable();
        }
    }

    private void handleSelectReaderFromTable() {
        int row = tblReaders.getSelectedRow();
        if (row < 0) return;
        row = tblReaders.convertRowIndexToModel(row);
        DefaultTableModel m = (DefaultTableModel) tblReaders.getModel();
        currentDocGiaId = (Integer) m.getValueAt(row, 0);

        loadReaderSummary();
        loadDangMuonForReader();
        loadBorrowContext();
        loadHistoryForReader();
        loadDebtsForReader();

        tabRight.setEnabledAt(0, true);
        tabRight.setEnabledAt(1, true);
        tabRight.setEnabledAt(2, true);
    }

    private void loadReaderSummary() {
        if (currentDocGiaId == null) return;
        currentSummary = docGiaService.getSummary(currentDocGiaId);

        DocGia d = currentSummary.getDocGia();
        lblSelectedReader.setText("Đang chọn: " + d.getMaDocGia() + " – " + d.getHoTen());
        lblReaderStatus.setText("Trạng thái thẻ: " + d.getTrangThai());

        String noPhat = currentSummary.getTongPhatChuaThu().toPlainString();
        lblReaderStats.setText(
                "Sách đang mượn: " + currentSummary.getSoSachDangMuon()
                        + "   |   Nợ phạt: " + noPhat + " đ");

        boolean allowed = "HOAT_DONG".equalsIgnoreCase(d.getTrangThai())
                && (d.getNgayHetHan() == null || !d.getNgayHetHan().isBefore(LocalDate.now()));
        tabRight.setEnabledAt(1, allowed);
    }

    // =========================================================
    // HANDLERS – TAB ĐANG MƯỢN / TRẢ
    // =========================================================

    private void loadDangMuonForReader() {
        DefaultTableModel m = (DefaultTableModel) tblDangMuon.getModel();
        clearTable(m);
        lblReturnMessage.setText(" ");

        if (currentDocGiaId == null) return;

        List<DangMuonItem> list =
                muonTraService.getDangMuonByDocGia(currentDocGiaId);
        var cfg = thamSoService.getCurrentConfig();
        LocalDate today = LocalDate.now();

        for (DangMuonItem it : list) {
            long late = Math.max(0, ChronoUnit.DAYS.between(it.getHanTra(), today));
            BigDecimal fine =
                    cfg.getTienPhatMoiNgay().multiply(BigDecimal.valueOf(late));
            m.addRow(new Object[]{
                    Boolean.FALSE,
                    it.getMaCuon(),
                    it.getTieuDe(),
                    it.getHanTra(),
                    today,
                    (int) late,
                    fine
            });
        }
        updateReturnSummary();
    }

    private void selectAllReturn() {
        DefaultTableModel m = (DefaultTableModel) tblDangMuon.getModel();
        for (int i = 0; i < m.getRowCount(); i++) {
            m.setValueAt(Boolean.TRUE, i, 0);
        }
        updateReturnSummary();
    }

    private void handleScanReturnCode() {
        String code = txtScanReturn.getText().trim();
        if (code.isEmpty()) return;

        DefaultTableModel m = (DefaultTableModel) tblDangMuon.getModel();
        boolean found = false;
        for (int i = 0; i < m.getRowCount(); i++) {
            String maCuon = String.valueOf(m.getValueAt(i, 1));
            if (code.equalsIgnoreCase(maCuon)) {
                m.setValueAt(Boolean.TRUE, i, 0);
                found = true;
                break;
            }
        }
        if (!found) {
            lblReturnMessage.setText("Không tìm thấy cuốn " + code + " trong danh sách đang mượn.");
        } else {
            lblReturnMessage.setText("Đã đánh dấu trả cho cuốn " + code + ".");
        }
        updateReturnSummary();
        txtScanReturn.selectAll();
    }

    private void updateReturnSummary() {
        DefaultTableModel m = (DefaultTableModel) tblDangMuon.getModel();
        int count = 0;
        BigDecimal total = BigDecimal.ZERO;

        for (int i = 0; i < m.getRowCount(); i++) {
            Boolean selected = (Boolean) m.getValueAt(i, 0);
            if (selected != null && selected) {
                count++;
                BigDecimal fine = (BigDecimal) m.getValueAt(i, 6);
                if (fine != null) total = total.add(fine);
            }
        }
        lblReturnSummary.setText(
                "Đã chọn " + count + " cuốn trả – Tổng phạt tạm tính: " + total + " đ");
    }

    private void handleConfirmReturn() {
        if (currentDocGiaId == null) return;

        DefaultTableModel m = (DefaultTableModel) tblDangMuon.getModel();
        List<String> maCuonList = new ArrayList<>();
        for (int i = 0; i < m.getRowCount(); i++) {
            Boolean selected = (Boolean) m.getValueAt(i, 0);
            if (selected != null && selected) {
                maCuonList.add(String.valueOf(m.getValueAt(i, 1)));
            }
        }

        if (maCuonList.isEmpty()) {
            lblReturnMessage.setText("Chưa chọn cuốn nào để trả.");
            return;
        }

        try {
            ReturnSummary rs =
                    muonTraService.returnByReader(currentDocGiaId,
                            maCuonList, LocalDate.now());

            lblReturnMessage.setText("Đã trả " + rs.getSoCuon()
                    + " cuốn. Tổng phạt " + rs.getTongPhat() + " đ.");
            loadReaderSummary();
            loadDangMuonForReader();
            loadDebtsForReader();
            loadHistoryForReader();
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Lỗi khi trả sách: " + ex.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // =========================================================
    // HANDLERS – TAB MƯỢN THÊM
    // =========================================================

    private void loadBorrowContext() {
        if (currentDocGiaId == null) return;
        currentBorrowContext = muonTraService.getBorrowContext(currentDocGiaId);

        lblBorrowInfo.setText(String.format(
                "Ngày mượn: %s   |   Hạn trả: %s   |   Đang mượn: %d   |   Còn được mượn thêm: %d",
                currentBorrowContext.getNgayMuon(),
                currentBorrowContext.getHanTra(),
                currentBorrowContext.getSoDangMuon(),
                currentBorrowContext.getSoConDuocMuon()
        ));
    }

    private void handleSearchBook() {
        String kw = txtSearchBook.getText().trim();
        DefaultTableModel m = (DefaultTableModel) tblDauSach.getModel();
        clearTable(m);
        clearTable((DefaultTableModel) tblCuonSanSang.getModel());

        if (kw.isEmpty()) return;

        List<Sach> list = sachService.searchDauSach(kw);
        for (Sach s : list) {
            m.addRow(new Object[]{
                    s.getSachId(),
                    s.getMaSach(),
                    s.getTieuDe(),
                    s.getTacGia(),
                    s.getNxbId()
            });
        }
    }

    private void handleSelectDauSach() {
        int row = tblDauSach.getSelectedRow();
        if (row < 0) return;
        row = tblDauSach.convertRowIndexToModel(row);
        DefaultTableModel m = (DefaultTableModel) tblDauSach.getModel();
        Integer sachId = (Integer) m.getValueAt(row, 0);

        List<CuonSach> copies = sachService.findAvailableCopies(sachId);
        DefaultTableModel mCuon = (DefaultTableModel) tblCuonSanSang.getModel();
        clearTable(mCuon);

        for (CuonSach c : copies) {
            mCuon.addRow(new Object[]{
                    Boolean.FALSE,
                    c.getCuonSachId(),
                    c.getMaCuon(),
                    c.getViTri()
            });
        }
    }

    private void selectAllCuon(boolean value) {
        DefaultTableModel mCuon = (DefaultTableModel) tblCuonSanSang.getModel();
        for (int i = 0; i < mCuon.getRowCount(); i++) {
            mCuon.setValueAt(value, i, 0);
        }
    }

    private void selectAllCart(boolean value) {
        DefaultTableModel mGio = (DefaultTableModel) tblGioMuon.getModel();
        for (int i = 0; i < mGio.getRowCount(); i++) {
            mGio.setValueAt(value, i, 0);
        }
    }

    private void handleAddToCart() {
        DefaultTableModel mCuon = (DefaultTableModel) tblCuonSanSang.getModel();
        DefaultTableModel mGio = (DefaultTableModel) tblGioMuon.getModel();

        int rowSach = tblDauSach.getSelectedRow();
        String tenSach = rowSach >= 0
                ? String.valueOf(tblDauSach.getValueAt(rowSach, 2))
                : "";

        Set<String> existing = new HashSet<>();
        for (int i = 0; i < mGio.getRowCount(); i++) {
            existing.add(String.valueOf(mGio.getValueAt(i, 1)));
        }

        int addedCount = 0;
        for (int i = 0; i < mCuon.getRowCount(); i++) {
            Boolean chosen = (Boolean) mCuon.getValueAt(i, 0);
            if (chosen != null && chosen) {
                String maCuon = String.valueOf(mCuon.getValueAt(i, 2));
                if (!existing.contains(maCuon)) {
                    mGio.addRow(new Object[]{Boolean.FALSE, maCuon, tenSach});
                    existing.add(maCuon);
                    addedCount++;
                }
                mCuon.setValueAt(Boolean.FALSE, i, 0);
            }
        }

        if (addedCount == 0) {
            lblBorrowMessage.setText("Chưa tick cuốn nào để thêm vào giỏ.");
        } else {
            lblBorrowMessage.setText("Đã thêm " + addedCount + " cuốn vào giỏ.");
        }

        updateBorrowCartInfo();
    }

    private void handleRemoveFromCart() {
        DefaultTableModel mGio = (DefaultTableModel) tblGioMuon.getModel();
        boolean any = false;
        for (int i = mGio.getRowCount() - 1; i >= 0; i--) {
            Boolean chosen = (Boolean) mGio.getValueAt(i, 0);
            if (chosen != null && chosen) {
                mGio.removeRow(i);
                any = true;
            }
        }

        if (!any) {
            lblBorrowMessage.setText("Chưa tick mục nào để xóa khỏi giỏ.");
        } else {
            lblBorrowMessage.setText("Đã xóa các mục được chọn khỏi giỏ.");
        }
        updateBorrowCartInfo();
    }

    private void updateBorrowCartInfo() {
        DefaultTableModel mGio = (DefaultTableModel) tblGioMuon.getModel();
        int cartSize = mGio.getRowCount();
        if (currentBorrowContext != null) {
            int total = currentBorrowContext.getSoDangMuon() + cartSize;
            int max = currentBorrowContext.getConfig().getSoSachMuonToiDa();
            if (total > max) {
                lblBorrowMessage.setText(
                        "Đã vượt quá số sách tối đa (" + max + "). Giảm bớt số cuốn trong giỏ.");
            } else {
                lblBorrowMessage.setText("Giỏ hiện có " + cartSize + " cuốn.");
            }
        }
    }

    private void handleCreateBorrow() {
        if (currentDocGiaId == null) {
            lblBorrowMessage.setText("Chưa chọn độc giả.");
            return;
        }

        DefaultTableModel mGio = (DefaultTableModel) tblGioMuon.getModel();
        if (mGio.getRowCount() == 0) {
            lblBorrowMessage.setText("Giỏ mượn đang trống.");
            return;
        }

        List<String> maCuonList = new ArrayList<>();
        for (int i = 0; i < mGio.getRowCount(); i++) {
            maCuonList.add(String.valueOf(mGio.getValueAt(i, 1)));
        }

        if (currentBorrowContext == null) {
            currentBorrowContext = muonTraService.getBorrowContext(currentDocGiaId);
        }
        int max = currentBorrowContext.getConfig().getSoSachMuonToiDa();
        int total = currentBorrowContext.getSoDangMuon() + maCuonList.size();
        if (total > max) {
            lblBorrowMessage.setText("Không thể mượn. Tổng số cuốn (đang mượn + giỏ) vượt quá " + max);
            return;
        }

        TaiKhoan account = AuthContext.getCurrentAccount();
        if (account == null) {
            JOptionPane.showMessageDialog(this,
                    "Chưa đăng nhập, không xác định được nhân viên lập phiếu.",
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int nhanVienId = account.getNhanVien().getNhanVienId();

        try {
            BorrowResult br =
                    muonTraService.borrowByMaCuon(currentDocGiaId, nhanVienId, maCuonList);

            lblBorrowMessage.setText("Đã tạo phiếu " + br.getMaPhieu()
                    + " với " + br.getSoCuon() + " cuốn.");
            clearTable(mGio);

            loadReaderSummary();
            loadBorrowContext();
            loadDangMuonForReader();
            loadHistoryForReader();
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Lỗi tạo phiếu mượn: " + ex.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // =========================================================
    // HANDLERS – TAB LỊCH SỬ & PHẠT
    // =========================================================

    private void loadHistoryForReader() {
        if (currentDocGiaId == null) return;
        DefaultTableModel m = (DefaultTableModel) tblHistory.getModel();
        clearTable(m);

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
                    Integer id = rs.getInt("PhieuMuonID");
                    Date ngayMuon = rs.getDate("NgayMuon");
                    Date ngayTraCuoi = rs.getDate("NgayTraCuoi");
                    BigDecimal tongPhat = rs.getBigDecimal("TongTienPhat");
                    String ma = rs.getString("MaPhieu");
                    String trangThai = rs.getNString("TrangThai");

                    m.addRow(new Object[]{
                            id,
                            ma,
                            ngayMuon != null ? ngayMuon.toLocalDate() : null,
                            ngayTraCuoi != null ? ngayTraCuoi.toLocalDate() : null,
                            tongPhat,
                            trangThai
                    });
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi đọc lịch sử phiếu mượn.", e);
        }
    }

    private void loadDebtsForReader() {
        if (currentDocGiaId == null) return;

        List<DebtItem> list =
                phieuThuService.getDebtsByReader(currentDocGiaId);

        DefaultTableModel m = (DefaultTableModel) tblDebts.getModel();
        clearTable(m);
        BigDecimal total = BigDecimal.ZERO;
        for (DebtItem d : list) {
            m.addRow(new Object[]{
                    d.getPhieuMuonId(),
                    d.getMaPhieu(),
                    d.getConNo()
            });
            total = total.add(d.getConNo());
        }
        lblDebtSummary.setText("Tổng nợ: " + total + " đ");
    }

    private void handleThuTienPhat() {
        if (currentDocGiaId == null) return;

        int row = tblDebts.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this,
                    "Chọn 1 phiếu mượn trong bảng nợ phạt.",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        row = tblDebts.convertRowIndexToModel(row);
        DefaultTableModel m = (DefaultTableModel) tblDebts.getModel();
        int phieuMuonId = (Integer) m.getValueAt(row, 0);
        BigDecimal conNo = (BigDecimal) m.getValueAt(row, 2);

        BigDecimal soTien;
        String text = txtThuSoTien.getText().trim();
        if (text.isEmpty()) {
            soTien = conNo;
        } else {
            try {
                soTien = new BigDecimal(text);
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this,
                        "Số tiền không hợp lệ.",
                        "Lỗi", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (soTien.compareTo(BigDecimal.ZERO) <= 0) {
                JOptionPane.showMessageDialog(this,
                        "Số tiền phải > 0.",
                        "Lỗi", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (soTien.compareTo(conNo) > 0) {
                JOptionPane.showMessageDialog(this,
                        "Số tiền lớn hơn số nợ. Vui lòng nhập lại.",
                        "Lỗi", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }

        TaiKhoan account = AuthContext.getCurrentAccount();
        if (account == null) {
            JOptionPane.showMessageDialog(this,
                    "Chưa đăng nhập, không xác định được nhân viên thu tiền.",
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }
        int nhanVienId = account.getNhanVien().getNhanVienId();

        try {
            ReceiptResult rs =
                    phieuThuService.thuPhatChoPhieu(
                            currentDocGiaId,
                            phieuMuonId,
                            nhanVienId,
                            soTien,
                            null);

            JOptionPane.showMessageDialog(this,
                    "Đã tạo phiếu thu " + rs.getMaPhieuThu()
                            + " – số tiền " + rs.getSoTien() + " đ.",
                    "Thành công",
                    JOptionPane.INFORMATION_MESSAGE);

            txtThuSoTien.setText("");
            loadReaderSummary();
            loadDebtsForReader();
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Lỗi tạo phiếu thu: " + ex.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // =========================================================
    // UTILS
    // =========================================================

    private void clearTable(DefaultTableModel m) {
        m.setRowCount(0);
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
