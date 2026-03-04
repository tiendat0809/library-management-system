package poly.library.ui.manager;

import poly.library.domain.entity.CuonSach;
import poly.library.domain.entity.NhaXuatBan;
import poly.library.domain.entity.Sach;
import poly.library.domain.entity.TheLoai;
import poly.library.dto.SachInput;
import poly.library.service.impl.NhaXuatBanService;
import poly.library.service.impl.SachService;
import poly.library.service.impl.TheLoaiService;
import poly.library.ui.core.PrimaryButton;
import poly.library.ui.core.SecondaryButton;
import poly.library.ui.theme.ColorRole;
import poly.library.ui.theme.Theme;
import poly.library.ui.theme.ThemeManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Panel "Quản lý sách"
 * - Trên cùng: thanh tiêu đề + tìm kiếm + nút Đầu sách mới, Tải lại
 * - Trái: danh sách đầu sách
 * - Phải: Tab Thông tin / Cuốn sách / Thống kê
 * - Hỗ trợ multi-select thể loại với ô tìm kiếm
 *
 * Tầng UI – không chứa JDBC/SQL (làm việc qua service).
 */
public class BookManagerPanel extends JPanel {

    // ==================== SERVICES ====================
    private final SachService sachService       = new SachService();
    private final TheLoaiService theLoaiService = new TheLoaiService();
    private final NhaXuatBanService nxbService  = new NhaXuatBanService();

    // ==================== MODE ====================
    private enum Mode { NEW, VIEW }

    private Mode mode = Mode.VIEW;
    private Integer currentSachId = null;

    // ==================== TOP SEARCH ====================
    private JComboBox<String> cboSearchType;
    private JTextField txtSearch;
    private JButton btnSearch;
    private JButton btnNewTitle;
    private JButton btnReload;

    // ==================== LEFT TABLE (TITLES) ====================
    private JTable tblTitles;
    private DefaultTableModel titlesModel;

    // ==================== TABS ====================
    private JTabbedPane tabDetail;

    // ---- Tab 1: Thông tin đầu sách ----
    private JTextField txtMaSach;
    private JTextField txtTieuDe;
    private JTextField txtTacGia;
    private JTextField txtISBN;
    private JTextField txtNamXuatBan;
    private JTextField txtNgonNgu;
    private JTextField txtSoTrang;
    private JTextField txtGiaBia;
    private JTextArea txtMoTa;

    // NXB
    private JComboBox<PublisherItem> cboNhaXuatBan;
    private final List<PublisherItem> allPublishers = new ArrayList<>();

    // Thể loại (multi-select + filter)
    private JTextField txtGenreFilter;
    private JList<GenreItem> lstGenres;
    private DefaultListModel<GenreItem> genreListModel;
    private final List<GenreItem> allGenres = new ArrayList<>();
    private final List<Integer> selectedGenreIds = new ArrayList<>();
    private List<Integer> lastSelectedGenreIdsForNew = new ArrayList<>();

    // Số lượng ban đầu (chỉ dùng khi NEW)
    private JSpinner spnSoLuongBanDau;
    private JTextField txtViTriKeDefault;

    private JButton btnSaveSach;
    private JButton btnDeleteSach;

    // ---- Tab 2: Cuốn sách ----
    private JTable tblCopies;
    private DefaultTableModel copiesModel;
    private JTextField txtFilterMaCuon;
    private JButton btnAddCopies;
    private JButton btnMarkLost;
    private JButton btnMarkDamaged;
    private JButton btnChangeLocation;

    private TableRowSorter<DefaultTableModel> copiesSorter;

    // ---- Tab 3: Thống kê ----
    private JLabel lblTotalCopies;
    private JLabel lblAvailableCopies;
    private JLabel lblBorrowedCopies;
    private JLabel lblLostDamaged;

    // Status bar
    private JLabel lblStatus;

    // ==================== HELPER TYPES ====================

    private static class GenreItem {
        private final int id;
        private final String name;

        GenreItem(int id, String name) {
            this.id   = id;
            this.name = name;
        }

        int getId() {
            return id;
        }

        String getName() {
            return name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private static class PublisherItem {
        private final Integer id; // null = "(Không rõ NXB)"
        private final String name;

        PublisherItem(Integer id, String name) {
            this.id   = id;
            this.name = name;
        }

        Integer getId() {
            return id;
        }

        String getName() {
            return name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    // ==================== CTOR ====================

    public BookManagerPanel() {
        initUI();
        initKeyBindings();
        loadPublishers();
        loadAllGenres();
        reloadTitles(null, null);
    }

    // ==================== INIT UI ====================

    private void initUI() {
        Theme theme = ThemeManager.getTheme();

        setLayout(new BorderLayout(8, 8));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        setOpaque(true);
        // Nền giống ReaderCardStatsPanel
        setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));

        add(buildTopBar(), BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                buildLeftTitlesPanel(),
                buildRightDetailPanel()
        );
        split.setResizeWeight(0.35);
        split.setDividerSize(6);
        split.setBorder(BorderFactory.createEmptyBorder());
        add(split, BorderLayout.CENTER);

        lblStatus = new JLabel(" ");
        lblStatus.setFont(theme.typography().captionFont.deriveFont(11.5f));
        lblStatus.setForeground(theme.colors().get(ColorRole.ON_SURFACE_VARIANT));
        add(lblStatus, BorderLayout.SOUTH);
    }

    private JComponent buildTopBar() {
        Theme theme = ThemeManager.getTheme();

        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setOpaque(false);

        JLabel lblTitle = new JLabel("Quản lý sách");
        lblTitle.setFont(theme.typography().titleFont.deriveFont(Font.BOLD, 18f));
        lblTitle.setForeground(theme.colors().get(ColorRole.ON_SURFACE));
        top.add(lblTitle, BorderLayout.WEST);

        JPanel searchPanel = new JPanel(new BorderLayout(4, 0));
        searchPanel.setOpaque(false);

        cboSearchType = new JComboBox<>(new String[]{
                "Tiêu đề",
                "Tác giả",
                "Thể loại",
                "Mã sách"
        });
        cboSearchType.setFont(theme.typography().bodyFont.deriveFont(13f));

        txtSearch = new JTextField();
        txtSearch.putClientProperty("JTextField.placeholderText", "Nhập từ khóa tìm kiếm...");
        btnSearch    = new SecondaryButton("Tìm (Enter)");
        btnNewTitle  = new PrimaryButton("Đầu sách mới (F2)");
        btnReload    = new SecondaryButton("Tải lại (F5)");

        JPanel rightButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        rightButtons.setOpaque(false);
        rightButtons.add(btnNewTitle);
        rightButtons.add(btnReload);

        searchPanel.add(cboSearchType, BorderLayout.WEST);
        searchPanel.add(txtSearch, BorderLayout.CENTER);
        searchPanel.add(btnSearch, BorderLayout.EAST);

        JPanel right = new JPanel(new BorderLayout(4, 0));
        right.setOpaque(false);
        right.add(searchPanel, BorderLayout.CENTER);
        right.add(rightButtons, BorderLayout.EAST);

        top.add(right, BorderLayout.CENTER);

        // Events
        btnSearch.addActionListener(e -> handleSearchTitles());
        txtSearch.addActionListener(e -> handleSearchTitles());
        btnNewTitle.addActionListener(e -> switchToNewMode());
        btnReload.addActionListener(e -> {
            txtSearch.setText("");
            reloadTitles(null, null);
        });

        return top;
    }

    private JComponent buildLeftTitlesPanel() {
        Theme theme = ThemeManager.getTheme();

        JPanel left = new JPanel(new BorderLayout(4, 4));
        left.setOpaque(true);
        left.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        left.setBorder(new EmptyBorder(4, 0, 4, 8));

        titlesModel = new DefaultTableModel(
                new Object[]{"ID", "Mã sách", "Tiêu đề", "Tác giả", "Thể loại", "Bản (Sẵn/Đang mượn)"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblTitles = new JTable(titlesModel);
        styleTable(tblTitles);

        // Ẩn cột ID
        tblTitles.getColumnModel().getColumn(0).setMinWidth(0);
        tblTitles.getColumnModel().getColumn(0).setMaxWidth(0);
        tblTitles.getColumnModel().getColumn(0).setPreferredWidth(0);

        JScrollPane scroll = new JScrollPane(tblTitles);
        scroll.setBorder(BorderFactory.createTitledBorder("Đầu sách"));
        scroll.getViewport().setBackground(theme.colors().get(ColorRole.SURFACE));

        left.add(scroll, BorderLayout.CENTER);

        tblTitles.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                handleSelectTitleFromTable();
            }
        });

        return left;
    }

    private JComponent buildRightDetailPanel() {
        Theme theme = ThemeManager.getTheme();

        tabDetail = new JTabbedPane();
        tabDetail.setFont(theme.typography().bodyFont.deriveFont(13f));
        tabDetail.setOpaque(true);
        tabDetail.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        tabDetail.setBorder(BorderFactory.createEmptyBorder());

        tabDetail.addTab("Thông tin đầu sách", buildTabThongTin());
        tabDetail.addTab("Cuốn sách", buildTabCopies());
        tabDetail.addTab("Thống kê", buildTabStats());

        return tabDetail;
    }

    // ==================== TAB 1 – THÔNG TIN ====================

    private JComponent buildTabThongTin() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        JPanel formCard = new JPanel(new GridBagLayout());
        formCard.setOpaque(true);
        formCard.setBackground(theme.colors().get(ColorRole.SURFACE));
        formCard.setBorder(BorderFactory.createTitledBorder("Thông tin chi tiết đầu sách"));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets    = new Insets(3, 3, 3, 3);
        gbc.fill      = GridBagConstraints.HORIZONTAL;
        gbc.anchor    = GridBagConstraints.WEST;
        gbc.weightx   = 0;
        gbc.weighty   = 0;

        int row = 0;

        // Mã sách
        gbc.gridx = 0; gbc.gridy = row;
        formCard.add(new JLabel("Mã sách:"), gbc);

        gbc.gridx = 1; gbc.gridy = row;
        gbc.gridwidth = 3;
        gbc.weightx   = 1.0;
        txtMaSach = new JTextField();
        txtMaSach.setEditable(false);
        formCard.add(txtMaSach, gbc);

        // Tiêu đề
        row++;
        gbc.gridx = 0; gbc.gridy = row;
        gbc.gridwidth = 1;
        gbc.weightx   = 0;
        formCard.add(new JLabel("Tiêu đề:"), gbc);

        gbc.gridx = 1; gbc.gridy = row;
        gbc.gridwidth = 3;
        gbc.weightx   = 1.0;
        txtTieuDe = new JTextField();
        formCard.add(txtTieuDe, gbc);

        // Tác giả + ISBN
        row++;
        gbc.gridx = 0; gbc.gridy = row;
        gbc.gridwidth = 1;
        gbc.weightx   = 0;
        formCard.add(new JLabel("Tác giả:"), gbc);

        gbc.gridx = 1; gbc.gridy = row;
        gbc.gridwidth = 1;
        gbc.weightx   = 0.5;
        txtTacGia = new JTextField();
        formCard.add(txtTacGia, gbc);

        gbc.gridx = 2; gbc.gridy = row;
        gbc.weightx = 0;
        formCard.add(new JLabel("ISBN:"), gbc);

        gbc.gridx = 3; gbc.gridy = row;
        gbc.weightx = 0.5;
        txtISBN = new JTextField();
        formCard.add(txtISBN, gbc);

        // NXB + Năm XB
        row++;
        gbc.gridx = 0; gbc.gridy = row;
        gbc.weightx = 0;
        formCard.add(new JLabel("Nhà xuất bản:"), gbc);

        gbc.gridx = 1; gbc.gridy = row;
        gbc.weightx = 0.5;
        cboNhaXuatBan = new JComboBox<>();
        formCard.add(cboNhaXuatBan, gbc);

        gbc.gridx = 2; gbc.gridy = row;
        gbc.weightx = 0;
        formCard.add(new JLabel("Năm XB:"), gbc);

        gbc.gridx = 3; gbc.gridy = row;
        gbc.weightx = 0.5;
        txtNamXuatBan = new JTextField();
        formCard.add(txtNamXuatBan, gbc);

        // Ngôn ngữ + Số trang
        row++;
        gbc.gridx = 0; gbc.gridy = row;
        gbc.weightx = 0;
        formCard.add(new JLabel("Ngôn ngữ:"), gbc);

        gbc.gridx = 1; gbc.gridy = row;
        gbc.weightx = 0.5;
        txtNgonNgu = new JTextField();
        formCard.add(txtNgonNgu, gbc);

        gbc.gridx = 2; gbc.gridy = row;
        gbc.weightx = 0;
        formCard.add(new JLabel("Số trang:"), gbc);

        gbc.gridx = 3; gbc.gridy = row;
        gbc.weightx = 0.5;
        txtSoTrang = new JTextField();
        formCard.add(txtSoTrang, gbc);

        // Giá bìa
        row++;
        gbc.gridx = 0; gbc.gridy = row;
        gbc.weightx = 0;
        formCard.add(new JLabel("Giá bìa:"), gbc);

        gbc.gridx = 1; gbc.gridy = row;
        gbc.weightx = 0.5;
        txtGiaBia = new JTextField();
        formCard.add(txtGiaBia, gbc);

        // Mô tả
        row++;
        gbc.gridx = 0; gbc.gridy = row;
        gbc.weightx = 0;
        gbc.anchor  = GridBagConstraints.NORTHWEST;
        formCard.add(new JLabel("Mô tả:"), gbc);

        gbc.gridx = 1; gbc.gridy = row;
        gbc.gridwidth = 3;
        gbc.weightx   = 1.0;
        gbc.weighty   = 0.3;
        gbc.fill      = GridBagConstraints.BOTH;
        txtMoTa = new JTextArea(3, 20);
        txtMoTa.setLineWrap(true);
        txtMoTa.setWrapStyleWord(true);
        JScrollPane scMoTa = new JScrollPane(txtMoTa);
        formCard.add(scMoTa, gbc);

        // Thể loại
        row++;
        gbc.gridx = 0; gbc.gridy = row;
        gbc.gridwidth = 1;
        gbc.weightx   = 0;
        gbc.weighty   = 0;
        gbc.fill      = GridBagConstraints.HORIZONTAL;
        gbc.anchor    = GridBagConstraints.WEST;
        formCard.add(new JLabel("Thể loại:"), gbc);

        gbc.gridx = 1; gbc.gridy = row;
        gbc.gridwidth = 3;
        gbc.weightx   = 1.0;
        gbc.weighty   = 0.4;
        gbc.fill      = GridBagConstraints.BOTH;

        JPanel genrePanel = new JPanel(new BorderLayout(2, 2));
        genrePanel.setOpaque(false);

        txtGenreFilter = new JTextField();
        txtGenreFilter.putClientProperty("JTextField.placeholderText", "Tìm thể loại...");
        genrePanel.add(txtGenreFilter, BorderLayout.NORTH);

        genreListModel = new DefaultListModel<>();
        lstGenres = new JList<>(genreListModel);
        lstGenres.setVisibleRowCount(6);
        lstGenres.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        JScrollPane scGenres = new JScrollPane(lstGenres);
        genrePanel.add(scGenres, BorderLayout.CENTER);

        JPanel genreButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        genreButtons.setOpaque(false);
        JButton btnSelectAllGenres = new SecondaryButton("Chọn tất cả");
        JButton btnClearGenres     = new SecondaryButton("Bỏ chọn");
        genreButtons.add(btnSelectAllGenres);
        genreButtons.add(btnClearGenres);
        genrePanel.add(genreButtons, BorderLayout.SOUTH);

        formCard.add(genrePanel, gbc);

        // Số lượng ban đầu + vị trí kệ (mode NEW)
        row++;
        gbc.gridx = 0; gbc.gridy = row;
        gbc.gridwidth = 1;
        gbc.weightx   = 0;
        gbc.weighty   = 0;
        gbc.fill      = GridBagConstraints.HORIZONTAL;
        formCard.add(new JLabel("Số lượng ban đầu:"), gbc);

        gbc.gridx = 1; gbc.gridy = row;
        gbc.weightx = 0.5;
        spnSoLuongBanDau = new JSpinner(new SpinnerNumberModel(1, 0, 1000, 1));
        formCard.add(spnSoLuongBanDau, gbc);

        gbc.gridx = 2; gbc.gridy = row;
        gbc.weightx = 0;
        formCard.add(new JLabel("Vị trí kệ mặc định:"), gbc);

        gbc.gridx = 3; gbc.gridy = row;
        gbc.weightx = 0.5;
        txtViTriKeDefault = new JTextField();
        formCard.add(txtViTriKeDefault, gbc);

        root.add(formCard, BorderLayout.CENTER);

        // Buttons Save / Delete
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        buttons.setOpaque(false);
        btnDeleteSach = new SecondaryButton("Xóa đầu sách");
        btnSaveSach   = new PrimaryButton("Lưu (Ctrl+S)");
        buttons.add(btnDeleteSach);
        buttons.add(btnSaveSach);
        root.add(buttons, BorderLayout.SOUTH);

        // Events
        txtGenreFilter.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filterGenres(); }
            @Override public void removeUpdate(DocumentEvent e) { filterGenres(); }
            @Override public void changedUpdate(DocumentEvent e) { filterGenres(); }
        });

        lstGenres.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                readGenresFromUIToState();
            }
        });

        btnSelectAllGenres.addActionListener(e -> selectAllGenres(true));
        btnClearGenres.addActionListener(e -> selectAllGenres(false));
        btnSaveSach.addActionListener(e -> handleSaveSach());
        btnDeleteSach.addActionListener(e -> handleDeleteSach());

        return root;
    }

    // ==================== TAB 2 – CUỐN SÁCH ====================

    private JComponent buildTabCopies() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel(new BorderLayout(4, 4));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        JPanel top = new JPanel(new BorderLayout(4, 0));
        top.setOpaque(false);

        JLabel lbl = new JLabel("Lọc theo mã cuốn:");
        lbl.setFont(theme.typography().bodyFont.deriveFont(13f));
        txtFilterMaCuon = new JTextField();
        txtFilterMaCuon.putClientProperty("JTextField.placeholderText", "Nhập mã cuốn...");

        btnAddCopies     = new PrimaryButton("Thêm cuốn mới...");
        btnMarkLost      = new SecondaryButton("Đánh dấu MẤT");
        btnMarkDamaged   = new SecondaryButton("Đánh dấu HƯ HỎNG");
        btnChangeLocation= new SecondaryButton("Đổi vị trí kệ");

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        btnRow.setOpaque(false);
        btnRow.add(btnAddCopies);
        btnRow.add(btnChangeLocation);
        btnRow.add(btnMarkLost);
        btnRow.add(btnMarkDamaged);

        JPanel leftFilter = new JPanel(new BorderLayout(4, 0));
        leftFilter.setOpaque(false);
        leftFilter.add(lbl, BorderLayout.WEST);
        leftFilter.add(txtFilterMaCuon, BorderLayout.CENTER);

        top.add(leftFilter, BorderLayout.CENTER);
        top.add(btnRow, BorderLayout.EAST);

        root.add(top, BorderLayout.NORTH);

        copiesModel = new DefaultTableModel(
                new Object[]{"ID", "Mã cuốn", "Trạng thái", "Vị trí kệ", "Ghi chú"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblCopies = new JTable(copiesModel);
        styleTable(tblCopies);

        // Ẩn ID
        tblCopies.getColumnModel().getColumn(0).setMinWidth(0);
        tblCopies.getColumnModel().getColumn(0).setMaxWidth(0);
        tblCopies.getColumnModel().getColumn(0).setPreferredWidth(0);

        JScrollPane scroll = new JScrollPane(tblCopies);
        scroll.setBorder(BorderFactory.createTitledBorder("Các bản in (cuốn sách)"));
        scroll.getViewport().setBackground(theme.colors().get(ColorRole.SURFACE));
        root.add(scroll, BorderLayout.CENTER);

        copiesSorter = new TableRowSorter<>(copiesModel);
        tblCopies.setRowSorter(copiesSorter);

        txtFilterMaCuon.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filterCopies(); }
            @Override public void removeUpdate(DocumentEvent e) { filterCopies(); }
            @Override public void changedUpdate(DocumentEvent e) { filterCopies(); }
        });

        btnAddCopies.addActionListener(e -> handleAddCopies());
        btnMarkLost.addActionListener(e -> handleChangeCopyStatus("MAT"));
        btnMarkDamaged.addActionListener(e -> handleChangeCopyStatus("HU_HONG"));
        btnChangeLocation.addActionListener(e -> handleChangeCopyLocation());

        return root;
    }

    // ==================== TAB 3 – THỐNG KÊ ====================

    private JComponent buildTabStats() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel();
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(16, 16, 16, 16));
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));

        JPanel card = new JPanel();
        card.setOpaque(true);
        card.setBackground(theme.colors().get(ColorRole.SURFACE));
        card.setBorder(new EmptyBorder(12, 12, 12, 12));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        lblTotalCopies     = new JLabel("Tổng số cuốn: 0");
        lblAvailableCopies = new JLabel("Sẵn sàng: 0");
        lblBorrowedCopies  = new JLabel("Đang mượn: 0");
        lblLostDamaged     = new JLabel("Mất + Hư hỏng: 0");

        Font f = theme.typography().titleFont.deriveFont(Font.PLAIN, 14f);
        lblTotalCopies.setFont(f);
        lblAvailableCopies.setFont(f);
        lblBorrowedCopies.setFont(f);
        lblLostDamaged.setFont(f);

        card.add(lblTotalCopies);
        card.add(Box.createVerticalStrut(8));
        card.add(lblAvailableCopies);
        card.add(Box.createVerticalStrut(8));
        card.add(lblBorrowedCopies);
        card.add(Box.createVerticalStrut(8));
        card.add(lblLostDamaged);

        root.add(card);
        root.add(Box.createVerticalGlue());

        return root;
    }

    // ==================== KEY BINDINGS ====================

    private void initKeyBindings() {
        InputMap im = getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        ActionMap am = getActionMap();

        // F2 -> đầu sách mới
        im.put(KeyStroke.getKeyStroke("F2"), "newTitle");
        am.put("newTitle", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                switchToNewMode();
            }
        });

        // F5 -> reload toàn bộ danh sách
        im.put(KeyStroke.getKeyStroke("F5"), "reloadTitles");
        am.put("reloadTitles", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                txtSearch.setText("");
                reloadTitles(null, null);
            }
        });

        // Ctrl+S -> lưu đầu sách
        im.put(KeyStroke.getKeyStroke("control S"), "saveSach");
        am.put("saveSach", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                handleSaveSach();
            }
        });
    }

    // ==================== LEFT – TITLES ====================

    private void handleSearchTitles() {
        String kw = txtSearch.getText().trim();
        SachService.SearchType type = null;

        if (!kw.isEmpty()) {
            type = switch (cboSearchType.getSelectedIndex()) {
                case 0 -> SachService.SearchType.TIEU_DE;
                case 1 -> SachService.SearchType.TAC_GIA;
                case 2 -> SachService.SearchType.THE_LOAI;
                case 3 -> SachService.SearchType.MA_SACH;
                default -> SachService.SearchType.TIEU_DE;
            };
        }

        reloadTitles(type, kw.isEmpty() ? null : kw);
    }

    private void reloadTitles(SachService.SearchType searchType, String keyword) {
        clearTable(titlesModel);

        List<SachService.SachListItem> items;
        try {
            items = sachService.searchSach(searchType, keyword);
        } catch (RuntimeException ex) {
            ex.printStackTrace();
            showError("Lỗi tải danh sách đầu sách: " + ex.getMessage());
            return;
        }

        for (SachService.SachListItem item : items) {
            Sach s = item.getSach();
            String banSummary = item.getSoSanSang() + "/" + item.getTongSoCuon()
                    + " (Đang mượn: " + item.getSoDangMuon() + ")";

            titlesModel.addRow(new Object[]{
                    s.getSachId(),
                    s.getMaSach(),
                    s.getTieuDe(),
                    s.getTacGia(),
                    item.getTheLoaiSummary(),
                    banSummary
            });
        }

        lblStatus.setText("Đã tải " + titlesModel.getRowCount() + " đầu sách.");
    }

    private void handleSelectTitleFromTable() {
        int row = tblTitles.getSelectedRow();
        if (row < 0) return;
        row = tblTitles.convertRowIndexToModel(row);

        Integer sachId = (Integer) titlesModel.getValueAt(row, 0);
        currentSachId  = sachId;
        mode           = Mode.VIEW;

        loadSachToForm(sachId);
        loadGenresForSach(sachId);
        loadCopiesForSach(sachId);
        loadStatsForSach(sachId);

        lblStatus.setText("Đang xem đầu sách ID = " + sachId);
    }

    // ==================== LOAD / BIND – THÔNG TIN ====================

    private void loadSachToForm(int sachId) {
        Sach s;
        try {
            s = sachService.findById(sachId);
        } catch (RuntimeException ex) {
            ex.printStackTrace();
            showError("Lỗi load thông tin đầu sách: " + ex.getMessage());
            return;
        }

        if (s == null) {
            clearForm();
            showError("Không tìm thấy đầu sách (ID = " + sachId + ").");
            return;
        }

        txtMaSach.setText(s.getMaSach());
        txtTieuDe.setText(s.getTieuDe());
        txtISBN.setText(s.getIsbn());
        txtTacGia.setText(s.getTacGia());

        selectPublisherInCombo(s.getNxbId());

        Integer namXB = s.getNamXuatBan();
        txtNamXuatBan.setText(namXB != null ? String.valueOf(namXB) : "");

        BigDecimal giaBia = s.getGiaBia();
        txtGiaBia.setText(giaBia != null ? giaBia.toPlainString() : "");

        txtNgonNgu.setText(s.getNgonNgu());

        Integer soTrang = s.getSoTrang();
        txtSoTrang.setText(soTrang != null ? String.valueOf(soTrang) : "");

        txtMoTa.setText(s.getMoTa());

        spnSoLuongBanDau.setEnabled(false);
        txtViTriKeDefault.setEnabled(false);
    }

    private void clearForm() {
        txtMaSach.setText("");
        txtTieuDe.setText("");
        txtTacGia.setText("");
        txtISBN.setText("");
        txtNamXuatBan.setText("");
        txtNgonNgu.setText("");
        txtSoTrang.setText("");
        txtGiaBia.setText("");
        txtMoTa.setText("");
        if (cboNhaXuatBan.getItemCount() > 0) {
            cboNhaXuatBan.setSelectedIndex(0);
        }

        selectedGenreIds.clear();
        refreshGenreListModel();

        spnSoLuongBanDau.setValue(1);
        txtViTriKeDefault.setText("");

        clearTable(copiesModel);
        lblTotalCopies.setText("Tổng số cuốn: 0");
        lblAvailableCopies.setText("Sẵn sàng: 0");
        lblBorrowedCopies.setText("Đang mượn: 0");
        lblLostDamaged.setText("Mất + Hư hỏng: 0");
    }

    private void switchToNewMode() {
        mode         = Mode.NEW;
        currentSachId = null;
        tblTitles.clearSelection();

        clearForm();

        selectedGenreIds.clear();
        selectedGenreIds.addAll(lastSelectedGenreIdsForNew);
        refreshGenreListModel();

        spnSoLuongBanDau.setEnabled(true);
        txtViTriKeDefault.setEnabled(true);

        txtTieuDe.requestFocusInWindow();
        lblStatus.setText("Đang tạo đầu sách mới.");
    }

    // ==================== THỂ LOẠI – LOAD & STATE ====================

    private void loadAllGenres() {
        allGenres.clear();
        try {
            List<TheLoai> list = theLoaiService.findAll();
            for (TheLoai tl : list) {
                allGenres.add(new GenreItem(tl.getTheLoaiId(), tl.getTenTheLoai()));
            }
            refreshGenreListModel();
        } catch (RuntimeException ex) {
            ex.printStackTrace();
            showError("Lỗi load thể loại: " + ex.getMessage());
        }
    }

    private void refreshGenreListModel() {
        String kw = txtGenreFilter != null ? txtGenreFilter.getText().trim().toLowerCase() : "";
        genreListModel.clear();

        for (GenreItem g : allGenres) {
            if (kw.isEmpty() || g.getName().toLowerCase().contains(kw)) {
                genreListModel.addElement(g);
            }
        }

        updateGenreSelectionUIFromState();
    }

    private void filterGenres() {
        readGenresFromUIToState();
        refreshGenreListModel();
    }

    private void readGenresFromUIToState() {
        selectedGenreIds.clear();
        List<GenreItem> selected = lstGenres.getSelectedValuesList();
        for (GenreItem g : selected) {
            selectedGenreIds.add(g.getId());
        }
    }

    private void updateGenreSelectionUIFromState() {
        if (selectedGenreIds.isEmpty()) {
            lstGenres.clearSelection();
            return;
        }
        List<Integer> idxList = new ArrayList<>();
        for (int i = 0; i < genreListModel.size(); i++) {
            GenreItem g = genreListModel.getElementAt(i);
            if (selectedGenreIds.contains(g.getId())) {
                idxList.add(i);
            }
        }
        int[] indices = idxList.stream().mapToInt(Integer::intValue).toArray();
        lstGenres.setSelectedIndices(indices);
    }

    private void selectAllGenres(boolean value) {
        if (value) {
            int size = genreListModel.getSize();
            if (size == 0) return;
            int[] indices = new int[size];
            for (int i = 0; i < size; i++) indices[i] = i;
            lstGenres.setSelectedIndices(indices);
        } else {
            lstGenres.clearSelection();
        }
        readGenresFromUIToState();
    }

    private void loadGenresForSach(int sachId) {
        selectedGenreIds.clear();
        try {
            List<TheLoai> list = theLoaiService.findBySachId(sachId);
            for (TheLoai tl : list) {
                selectedGenreIds.add(tl.getTheLoaiId());
            }
        } catch (RuntimeException ex) {
            ex.printStackTrace();
            showError("Lỗi load thể loại của đầu sách: " + ex.getMessage());
        }
        refreshGenreListModel();
    }

    // ==================== NXB – LOAD ====================

    private void loadPublishers() {
        allPublishers.clear();
        cboNhaXuatBan.removeAllItems();

        PublisherItem none = new PublisherItem(null, "(Không rõ NXB)");
        allPublishers.add(none);
        cboNhaXuatBan.addItem(none);

        try {
            List<NhaXuatBan> list = nxbService.findAll();
            for (NhaXuatBan nxb : list) {
                PublisherItem item = new PublisherItem(nxb.getNxbId(), nxb.getTenNXB());
                allPublishers.add(item);
                cboNhaXuatBan.addItem(item);
            }
        } catch (RuntimeException ex) {
            ex.printStackTrace();
            showError("Lỗi load nhà xuất bản: " + ex.getMessage());
        }
    }

    private void selectPublisherInCombo(Integer nxbId) {
        if (nxbId == null) {
            if (cboNhaXuatBan.getItemCount() > 0) {
                cboNhaXuatBan.setSelectedIndex(0);
            }
            return;
        }

        for (int i = 0; i < cboNhaXuatBan.getItemCount(); i++) {
            PublisherItem item = cboNhaXuatBan.getItemAt(i);
            if (item.getId() != null && item.getId().equals(nxbId)) {
                cboNhaXuatBan.setSelectedIndex(i);
                return;
            }
        }
        if (cboNhaXuatBan.getItemCount() > 0) {
            cboNhaXuatBan.setSelectedIndex(0);
        }
    }

    // ==================== SAVE / DELETE SACH ====================

    private void handleSaveSach() {
        String tieuDe = txtTieuDe.getText().trim();
        if (tieuDe.isEmpty()) {
            showError("Tiêu đề không được để trống.");
            txtTieuDe.requestFocusInWindow();
            return;
        }

        readGenresFromUIToState();
        List<Integer> theLoaiIds = new ArrayList<>(selectedGenreIds);

        String tacGia  = txtTacGia.getText().trim();
        String isbn    = txtISBN.getText().trim();
        String ngonNgu = txtNgonNgu.getText().trim();
        String moTa    = txtMoTa.getText().trim();

        Integer namXB = null;
        if (!txtNamXuatBan.getText().trim().isEmpty()) {
            try {
                namXB = Integer.valueOf(txtNamXuatBan.getText().trim());
            } catch (NumberFormatException ex) {
                showError("Năm xuất bản không hợp lệ.");
                txtNamXuatBan.requestFocusInWindow();
                return;
            }
        }

        Integer soTrang = null;
        if (!txtSoTrang.getText().trim().isEmpty()) {
            try {
                soTrang = Integer.valueOf(txtSoTrang.getText().trim());
            } catch (NumberFormatException ex) {
                showError("Số trang không hợp lệ.");
                txtSoTrang.requestFocusInWindow();
                return;
            }
        }

        BigDecimal giaBia = null;
        if (!txtGiaBia.getText().trim().isEmpty()) {
            try {
                giaBia = new BigDecimal(txtGiaBia.getText().trim());
            } catch (NumberFormatException ex) {
                showError("Giá bìa không hợp lệ.");
                txtGiaBia.requestFocusInWindow();
                return;
            }
        }

        PublisherItem selectedNXB = (PublisherItem) cboNhaXuatBan.getSelectedItem();
        Integer nxbId = selectedNXB != null ? selectedNXB.getId() : null;

        int soLuongBanDau = 0;
        String viTriDefault = null;
        if (mode == Mode.NEW) {
            soLuongBanDau = (Integer) spnSoLuongBanDau.getValue();
            viTriDefault  = txtViTriKeDefault.getText().trim();
            if (soLuongBanDau < 0) {
                showError("Số lượng ban đầu không hợp lệ.");
                return;
            }
            if (soLuongBanDau > 0 && viTriDefault.isEmpty()) {
                viTriDefault = null;
            }
        }

        SachInput input = new SachInput();
        input.setSachId(mode == Mode.VIEW ? currentSachId : null);
        input.setTieuDe(tieuDe);
        input.setIsbn(isbn.isEmpty() ? null : isbn);
        input.setTacGia(tacGia.isEmpty() ? null : tacGia);
        input.setNxbId(nxbId);
        input.setNamXuatBan(namXB);
        input.setGiaBia(giaBia);
        input.setNgonNgu(ngonNgu.isEmpty() ? null : ngonNgu);
        input.setSoTrang(soTrang);
        input.setMoTa(moTa.isEmpty() ? null : moTa);

        try {
            if (mode == Mode.NEW) {
                input.setSoLuongBanDau(soLuongBanDau);
                input.setViTriKeDefault(viTriDefault);

                int newSachId = sachService.createSachWithCopies(input, theLoaiIds);

                currentSachId = newSachId;
                mode          = Mode.VIEW;
                lastSelectedGenreIdsForNew = new ArrayList<>(theLoaiIds);

                reloadTitles(null, null);
                selectTitleInTableById(newSachId);

                lblStatus.setText("Đã thêm đầu sách mới (ID = " + newSachId + ").");
            } else {
                if (currentSachId == null) {
                    showError("Không xác định được đầu sách hiện tại.");
                    return;
                }

                sachService.updateSachWithGenres(input, theLoaiIds);

                reloadTitles(null, null);
                selectTitleInTableById(currentSachId);
                lblStatus.setText("Đã cập nhật đầu sách (ID = " + currentSachId + ").");
            }
        } catch (RuntimeException e) {
            e.printStackTrace();
            showError("Lỗi lưu đầu sách: " + e.getMessage());
        }
    }

    private void handleDeleteSach() {
        if (mode == Mode.NEW || currentSachId == null) {
            showInfo("Đầu sách mới chưa lưu – không có gì để xóa.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Xóa đầu sách này? Chỉ cho phép xóa nếu không còn bản in nào.",
                "Xác nhận xóa",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            sachService.deleteSach(currentSachId);

            currentSachId = null;
            mode          = Mode.NEW;
            clearForm();
            reloadTitles(null, null);

            lblStatus.setText("Đã xóa đầu sách.");
        } catch (IllegalStateException ex) {
            showError(ex.getMessage());
        } catch (RuntimeException e) {
            e.printStackTrace();
            showError("Lỗi xóa đầu sách: " + e.getMessage());
        }
    }

    private void selectTitleInTableById(int sachId) {
        for (int i = 0; i < titlesModel.getRowCount(); i++) {
            Integer id = (Integer) titlesModel.getValueAt(i, 0);
            if (id != null && id == sachId) {
                int viewRow = tblTitles.convertRowIndexToView(i);
                tblTitles.setRowSelectionInterval(viewRow, viewRow);
                tblTitles.scrollRectToVisible(tblTitles.getCellRect(viewRow, 1, true));
                return;
            }
        }
    }

    // ==================== TAB 2 – COPIES ====================

    private void loadCopiesForSach(int sachId) {
        clearTable(copiesModel);

        try {
            List<CuonSach> list = sachService.findCopiesBySach(sachId);
            for (CuonSach c : list) {
                copiesModel.addRow(new Object[]{
                        c.getCuonSachId(),
                        c.getMaCuon(),
                        c.getTrangThai(),
                        c.getViTri(),
                        c.getGhiChu()
                });
            }
        } catch (RuntimeException e) {
            e.printStackTrace();
            showError("Lỗi load cuốn sách: " + e.getMessage());
        }
    }

    private void filterCopies() {
        String text = txtFilterMaCuon.getText().trim();
        if (text.isEmpty()) {
            copiesSorter.setRowFilter(null);
        } else {
            RowFilter<DefaultTableModel, Object> rf =
                    RowFilter.regexFilter("(?i)" + Pattern.quote(text), 1);
            copiesSorter.setRowFilter(rf);
        }
    }

    private void handleAddCopies() {
        if (currentSachId == null || mode == Mode.NEW) {
            showError("Hãy lưu đầu sách trước khi thêm cuốn.");
            return;
        }

        JSpinner spn = new JSpinner(new SpinnerNumberModel(1, 1, 1000, 1));
        JTextField txtViTri = new JTextField();

        JPanel panel = new JPanel(new GridLayout(0, 2, 4, 4));
        panel.add(new JLabel("Số lượng cuốn thêm:"));
        panel.add(spn);
        panel.add(new JLabel("Vị trí kệ (có thể bỏ trống):"));
        panel.add(txtViTri);

        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Thêm cuốn mới",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) return;

        int soLuong = (Integer) spn.getValue();
        String viTri = txtViTri.getText().trim();

        try {
            sachService.addCopies(currentSachId, soLuong, viTri.isEmpty() ? null : viTri);
            lblStatus.setText("Đã thêm " + soLuong + " cuốn mới.");
        } catch (RuntimeException e) {
            e.printStackTrace();
            showError("Lỗi thêm cuốn mới: " + e.getMessage());
        }

        loadCopiesForSach(currentSachId);
        loadStatsForSach(currentSachId);
        reloadTitles(null, null);
    }

    private void handleChangeCopyStatus(String newStatus) {
        if (currentSachId == null || mode == Mode.NEW) {
            showError("Hãy chọn đầu sách trước.");
            return;
        }
        int row = tblCopies.getSelectedRow();
        if (row < 0) {
            showInfo("Hãy chọn 1 cuốn trong bảng.");
            return;
        }
        row = tblCopies.convertRowIndexToModel(row);

        Integer cuonId = (Integer) copiesModel.getValueAt(row, 0);
        String maCuon  = String.valueOf(copiesModel.getValueAt(row, 1));
        String trangThai = String.valueOf(copiesModel.getValueAt(row, 2));

        if ("DANG_MUON".equalsIgnoreCase(trangThai)) {
            showError("Cuốn đang mượn. Hãy xử lý qua nghiệp vụ mượn–trả.");
            return;
        }

        if (newStatus.equalsIgnoreCase(trangThai)) {
            showInfo("Cuốn " + maCuon + " đã ở trạng thái " + newStatus + ".");
            return;
        }

        int cf = JOptionPane.showConfirmDialog(
                this,
                "Đổi trạng thái cuốn " + maCuon + " thành " + newStatus + "?",
                "Xác nhận",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (cf != JOptionPane.YES_OPTION) return;

        try {
            if ("MAT".equalsIgnoreCase(newStatus)) {
                sachService.markLost(cuonId, null);
            } else if ("HU_HONG".equalsIgnoreCase(newStatus)) {
                sachService.markDamaged(cuonId, null);
            } else {
                showError("Trạng thái không hỗ trợ: " + newStatus);
                return;
            }
            lblStatus.setText("Đã cập nhật trạng thái cuốn " + maCuon + " thành " + newStatus + ".");
        } catch (RuntimeException e) {
            e.printStackTrace();
            showError("Lỗi cập nhật trạng thái cuốn: " + e.getMessage());
        }

        loadCopiesForSach(currentSachId);
        loadStatsForSach(currentSachId);
        reloadTitles(null, null);
    }

    private void handleChangeCopyLocation() {
        if (currentSachId == null || mode == Mode.NEW) {
            showError("Hãy chọn đầu sách trước.");
            return;
        }
        int row = tblCopies.getSelectedRow();
        if (row < 0) {
            showInfo("Hãy chọn 1 cuốn trong bảng.");
            return;
        }
        row = tblCopies.convertRowIndexToModel(row);

        Integer cuonId = (Integer) copiesModel.getValueAt(row, 0);
        String maCuon  = String.valueOf(copiesModel.getValueAt(row, 1));
        String viTriOld = copiesModel.getValueAt(row, 3) != null
                ? String.valueOf(copiesModel.getValueAt(row, 3)) : "";

        JTextField txtViTri = new JTextField(viTriOld);
        int result = JOptionPane.showConfirmDialog(
                this,
                txtViTri,
                "Nhập vị trí kệ mới cho cuốn " + maCuon,
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) return;

        String viTriNew = txtViTri.getText().trim();
        try {
            sachService.moveShelf(cuonId, viTriNew.isEmpty() ? null : viTriNew);
            lblStatus.setText("Đã đổi vị trí cuốn " + maCuon + ".");
        } catch (RuntimeException e) {
            e.printStackTrace();
            showError("Lỗi đổi vị trí cuốn: " + e.getMessage());
        }

        loadCopiesForSach(currentSachId);
    }

    // ==================== TAB 3 – STATS ====================

    private void loadStatsForSach(int sachId) {
        try {
            SachService.CopyStats stats = sachService.getCopyStats(sachId);
            lblTotalCopies.setText("Tổng số cuốn: " + stats.getTong());
            lblAvailableCopies.setText("Sẵn sàng: " + stats.getSanSang());
            lblBorrowedCopies.setText("Đang mượn: " + stats.getDangMuon());
            lblLostDamaged.setText("Mất + Hư hỏng: " + stats.getMatHuHong());
        } catch (RuntimeException e) {
            e.printStackTrace();
            showError("Lỗi load thống kê cuốn: " + e.getMessage());
        }
    }

    // ==================== UTILS ====================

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

    private void showError(String msg) {
        lblStatus.setText(msg);
        JOptionPane.showMessageDialog(this, msg, "Lỗi", JOptionPane.ERROR_MESSAGE);
    }

    private void showInfo(String msg) {
        lblStatus.setText(msg);
        JOptionPane.showMessageDialog(this, msg, "Thông báo", JOptionPane.INFORMATION_MESSAGE);
    }
}
