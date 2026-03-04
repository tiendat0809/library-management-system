package poly.library.ui.manager;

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

/**
 * Panel "Quản lý nhân viên & tài khoản"
 *
 * - Trái: Bảng nhân viên + thanh search trên cùng
 * - Phải: Tab chi tiết
 *   + Tab 1: Thông tin nhân viên (bám bảng NhanVien)
 *   + Tab 2: Tài khoản đăng nhập (bám bảng TaiKhoan)
 *
 * Ràng buộc nghiệp vụ:
 * - 1 nhân viên = tối đa 1 tài khoản (NhanVienID UNIQUE trong TaiKhoan).
 * - Nhân viên nghỉ (TrangThai = 0) -> tài khoản phải LOCKED (nếu có).
 * - Chỉ Role: ADMIN / THUTHU.
 */
public class EmployeeAccountPanel extends JPanel {

    // ====================== MODE =======================

    private enum Mode {
        NEW, VIEW
    }

    private Mode mode = Mode.VIEW;

    // ====================== STATE ======================

    private Integer currentNhanVienId = null;
    private boolean currentNhanVienDangLam = true; // TrangThai=1
    private Integer currentTaiKhoanId = null;
    private String currentTaiKhoanStatus = null;    // ACTIVE / LOCKED

    private final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private final DateTimeFormatter DT_FMT   = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // =================== FILTER / SEARCH ===============

    private JComboBox<String> cboSearchType;
    private JTextField txtSearch;
    private JButton btnSearch;
    private JButton btnNewEmployee;

    // =================== TABLE NHÂN VIÊN ===============

    private JTable tblNhanVien;
    private DefaultTableModel modelNhanVien;

    // =================== TAB DETAIL ====================

    private JTabbedPane tabDetail;

    // --- Tab 1: Thông tin nhân viên ---

    private JTextField txtMaNhanVien;
    private JTextField txtHoTen;
    private JTextField txtEmail;
    private JTextField txtSoDienThoai;
    private JTextField txtChucVu;
    private JCheckBox chkTrangThai;
    private JLabel lblNgayTao;

    private JButton btnSaveEmployee;
    private JButton btnMarkInactive;
    private JCheckBox chkCreateAccountAfterSave;
    private JLabel lblEmployeeMessage;

    // --- Tab 2: Tài khoản đăng nhập ---

    private JLabel lblAccountEmployee;      // "Nhân viên: NV001 – Nguyễn Văn A"
    private JLabel lblAccountInfoMessage;   // message chung (chưa có account / chưa chọn NV)
    private JTextField txtUsername;
    private JComboBox<String> cboRole;
    private JLabel lblAccPassword;
    private JLabel lblAccStatus;
    private JLabel lblAccCreatedAt;
    private JLabel lblAccLastLoginAt;

    private JButton btnCreateAccount;
    private JButton btnUpdateRole;
    private JButton btnLockUnlock;
    private JButton btnResetPassword;

    // ===================================================
    // CONSTRUCTOR
    // ===================================================

    public EmployeeAccountPanel() {
        initUI();
        initKeyBindings();
        loadEmployeeList(); // load lần đầu không filter
    }

    // ===================================================
    // INIT UI
    // ===================================================

    private void initUI() {
        Theme theme = ThemeManager.getTheme();

        setLayout(new BorderLayout(8, 8));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        setOpaque(true);
        setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));

        add(buildTopSearchBar(), BorderLayout.NORTH);
        add(buildMainArea(), BorderLayout.CENTER);
    }

    private JComponent buildTopSearchBar() {
        Theme theme = ThemeManager.getTheme();

        JPanel panel = new JPanel(new BorderLayout(4, 0));
        panel.setOpaque(false);

        cboSearchType = new JComboBox<>(new String[]{"Mã NV", "Họ tên", "Email", "SĐT"});
        cboSearchType.setFont(theme.typography().bodyFont.deriveFont(13f));

        txtSearch = new JTextField();
        btnSearch = new JButton("Tìm");
        btnNewEmployee = new JButton("Nhân viên mới...");

        JPanel left = new JPanel(new BorderLayout(4, 0));
        left.setOpaque(false);
        left.add(cboSearchType, BorderLayout.WEST);
        left.add(txtSearch, BorderLayout.CENTER);
        left.add(btnSearch, BorderLayout.EAST);

        panel.add(left, BorderLayout.CENTER);
        panel.add(btnNewEmployee, BorderLayout.EAST);

        // events
        btnSearch.addActionListener(e -> loadEmployeeList());
        txtSearch.addActionListener(e -> loadEmployeeList());
        btnNewEmployee.addActionListener(e -> enterNewMode());

        return panel;
    }

    private JComponent buildMainArea() {
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setResizeWeight(0.34);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setLeftComponent(buildEmployeeTable());
        split.setRightComponent(buildDetailTabs());
        return split;
    }

    private JComponent buildEmployeeTable() {
        Theme theme = ThemeManager.getTheme();

        modelNhanVien = new DefaultTableModel(
                new Object[]{
                        "ID",
                        "Mã NV",
                        "Họ tên",
                        "Email",
                        "SĐT",
                        "Chức vụ",
                        "Trạng thái",
                        "Ngày tạo"
                }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblNhanVien = new JTable(modelNhanVien);
        // Ẩn ID
        tblNhanVien.getColumnModel().getColumn(0).setMinWidth(0);
        tblNhanVien.getColumnModel().getColumn(0).setMaxWidth(0);
        tblNhanVien.getColumnModel().getColumn(0).setPreferredWidth(0);
        styleTable(tblNhanVien);

        tblNhanVien.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                handleSelectEmployee();
            }
        });

        JScrollPane scroll = new JScrollPane(tblNhanVien);
        scroll.setBorder(BorderFactory.createTitledBorder("Danh sách nhân viên"));
        scroll.getViewport().setOpaque(true);
        scroll.getViewport().setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));

        return scroll;
    }

    private JComponent buildDetailTabs() {
        Theme theme = ThemeManager.getTheme();

        tabDetail = new JTabbedPane();
        tabDetail.setFont(theme.typography().bodyFont.deriveFont(13f));
        tabDetail.setOpaque(true);
        tabDetail.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));

        tabDetail.addTab("Thông tin nhân viên", buildTabEmployeeInfo());
        tabDetail.addTab("Tài khoản đăng nhập", buildTabAccount());

        // ban đầu khi chưa chọn NV
        setTabAccountEnabled(false);

        return tabDetail;
    }

    private void setTabAccountEnabled(boolean enabled) {
        tabDetail.setEnabledAt(1, enabled);
    }

    // ======================= TAB 1 ======================

    private JComponent buildTabEmployeeInfo() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Thông tin nhân viên"));
        form.setOpaque(false);

        txtMaNhanVien = new JTextField();
        txtMaNhanVien.setEditable(false);

        txtHoTen = new JTextField();
        txtEmail = new JTextField();
        txtSoDienThoai = new JTextField();
        txtChucVu = new JTextField();
        chkTrangThai = new JCheckBox("Đang làm");
        chkTrangThai.setOpaque(false);

        lblNgayTao = new JLabel("Ngày tạo: -");

        btnSaveEmployee = new PrimaryButton("Lưu nhân viên");
        btnMarkInactive = new SecondaryButton("Đặt nghỉ việc");
        chkCreateAccountAfterSave = new JCheckBox("Tạo tài khoản luôn sau khi lưu");
        chkCreateAccountAfterSave.setOpaque(false);

        lblEmployeeMessage = new JLabel(" ");
        lblEmployeeMessage.setFont(theme.typography().captionFont.deriveFont(11.5f));
        lblEmployeeMessage.setForeground(Color.RED);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;

        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        form.add(new JLabel("Mã nhân viên:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        form.add(txtMaNhanVien, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        form.add(new JLabel("Họ tên:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        form.add(txtHoTen, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        form.add(new JLabel("Email:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        form.add(txtEmail, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        form.add(new JLabel("SĐT:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        form.add(txtSoDienThoai, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        form.add(new JLabel("Chức vụ:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        form.add(txtChucVu, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        form.add(new JLabel("Trạng thái:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        form.add(chkTrangThai, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        form.add(new JLabel("Ngày tạo:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        form.add(lblNgayTao, gbc);

        // Row nút
        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        form.add(new JLabel(" "), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttonRow.setOpaque(false);
        buttonRow.add(chkCreateAccountAfterSave);
        buttonRow.add(btnMarkInactive);
        buttonRow.add(btnSaveEmployee);
        form.add(buttonRow, gbc);

        root.add(form);
        root.add(Box.createVerticalStrut(6));
        root.add(lblEmployeeMessage);

        // events
        btnSaveEmployee.addActionListener(e -> handleSaveEmployee());
        btnMarkInactive.addActionListener(e -> handleMarkInactiveEmployee());

        updateEmployeeButtonsByMode();

        return root;
    }

    private void updateEmployeeButtonsByMode() {
        if (mode == Mode.NEW) {
            btnSaveEmployee.setText("Lưu nhân viên mới");
            chkCreateAccountAfterSave.setVisible(true);
            chkCreateAccountAfterSave.setSelected(false);
            btnMarkInactive.setVisible(false);
            chkTrangThai.setSelected(true);
            chkTrangThai.setEnabled(false); // nhân viên mới mặc định đang làm
            lblNgayTao.setText("Ngày tạo: -");
        } else {
            btnSaveEmployee.setText("Lưu thay đổi");
            chkCreateAccountAfterSave.setVisible(false);
            btnMarkInactive.setVisible(true);
            chkTrangThai.setEnabled(true);
        }
    }

    // ======================= TAB 2 ======================

    private JComponent buildTabAccount() {
        Theme theme = ThemeManager.getTheme();

        JPanel root = new JPanel();
        root.setLayout(new BorderLayout(4, 4));
        root.setOpaque(true);
        root.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        root.setBorder(new EmptyBorder(4, 4, 4, 4));

        JPanel topInfo = new JPanel();
        topInfo.setLayout(new BoxLayout(topInfo, BoxLayout.Y_AXIS));
        topInfo.setOpaque(false);
        topInfo.setBorder(BorderFactory.createTitledBorder("Nhân viên"));

        lblAccountEmployee = new JLabel("Nhân viên: (chưa chọn)");
        lblAccountInfoMessage = new JLabel("Chọn 1 nhân viên ở bảng bên trái.");
        lblAccountInfoMessage.setFont(theme.typography().captionFont.deriveFont(11.5f));
        lblAccountInfoMessage.setForeground(Color.RED);

        topInfo.add(lblAccountEmployee);
        topInfo.add(Box.createVerticalStrut(4));
        topInfo.add(lblAccountInfoMessage);

        // Form account
        JPanel accountForm = new JPanel(new GridBagLayout());
        accountForm.setOpaque(false);
        accountForm.setBorder(BorderFactory.createTitledBorder("Tài khoản đăng nhập"));

        txtUsername = new JTextField(18);
        cboRole = new JComboBox<>(new String[]{"ADMIN", "THUTHU"});
        lblAccPassword = new JLabel("Mật khẩu: ******** (không hiển thị)");
        lblAccStatus = new JLabel("Trạng thái: -");
        lblAccCreatedAt = new JLabel("Ngày tạo: -");
        lblAccLastLoginAt = new JLabel("Lần đăng nhập gần nhất: -");

        btnCreateAccount = new PrimaryButton("Tạo tài khoản...");
        btnUpdateRole = new SecondaryButton("Lưu quyền");
        btnLockUnlock = new SecondaryButton("Khóa/Mở khóa");
        btnResetPassword = new SecondaryButton("Đặt lại mật khẩu...");

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        accountForm.add(new JLabel("Username:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        accountForm.add(txtUsername, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        accountForm.add(new JLabel("Role:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        accountForm.add(cboRole, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        accountForm.add(new JLabel("Mật khẩu:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        accountForm.add(lblAccPassword, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        accountForm.add(new JLabel("Trạng thái:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        accountForm.add(lblAccStatus, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        accountForm.add(new JLabel("Ngày tạo:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        accountForm.add(lblAccCreatedAt, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        accountForm.add(new JLabel("Lần đăng nhập gần nhất:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        accountForm.add(lblAccLastLoginAt, gbc);

        // Row nút
        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        accountForm.add(new JLabel(" "), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttonRow.setOpaque(false);
        buttonRow.add(btnCreateAccount);
        buttonRow.add(btnUpdateRole);
        buttonRow.add(btnLockUnlock);
        buttonRow.add(btnResetPassword);
        accountForm.add(buttonRow, gbc);

        root.add(topInfo, BorderLayout.NORTH);
        root.add(accountForm, BorderLayout.CENTER);

        // events
        btnCreateAccount.addActionListener(e -> handleCreateAccount());
        btnUpdateRole.addActionListener(e -> handleUpdateRole());
        btnLockUnlock.addActionListener(e -> handleLockUnlockAccount());
        btnResetPassword.addActionListener(e -> handleResetPassword());

        // Khởi tạo trạng thái UI
        updateAccountUIForNoEmployee();

        return root;
    }

    // ===================================================
    // KEY BINDINGS
    // ===================================================

    private void initKeyBindings() {
        InputMap im = getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        ActionMap am = getActionMap();

        // Ctrl+N: nhân viên mới
        im.put(KeyStroke.getKeyStroke("control N"), "newEmployee");
        am.put("newEmployee", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                enterNewMode();
            }
        });

        // Ctrl+S: lưu nhân viên (tab 1)
        im.put(KeyStroke.getKeyStroke("control S"), "saveEmployee");
        am.put("saveEmployee", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (tabDetail.getSelectedIndex() == 0) {
                    handleSaveEmployee();
                }
            }
        });

        // Ctrl+L: load lại danh sách nhân viên
        im.put(KeyStroke.getKeyStroke("control L"), "reloadEmployee");
        am.put("reloadEmployee", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadEmployeeList();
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
    }

    // ===================================================
    // LOAD / SEARCH NHÂN VIÊN
    // ===================================================

    private void clearTable(DefaultTableModel m) {
        if (m != null) m.setRowCount(0);
    }

    private void loadEmployeeList() {
        clearTable(modelNhanVien);
        currentNhanVienId = null;
        currentTaiKhoanId = null;
        mode = Mode.VIEW;
        clearEmployeeForm();
        updateEmployeeButtonsByMode();
        updateAccountUIForNoEmployee();
        setTabAccountEnabled(false);

        String kw = txtSearch.getText().trim();
        String where;
        switch (cboSearchType.getSelectedIndex()) {
            case 0 -> where = "MaNhanVien LIKE ?";
            case 1 -> where = "HoTen LIKE ?";
            case 2 -> where = "Email LIKE ?";
            default -> where = "SoDienThoai LIKE ?";
        }

        String sql = """
                SELECT NhanVienID, MaNhanVien, HoTen, Email, SoDienThoai,
                       ChucVu, TrangThai, NgayTao
                FROM NhanVien
                WHERE 1=1
                """;

        boolean hasKw = !kw.isEmpty();
        if (hasKw) {
            sql += " AND " + where;
        }
        sql += " ORDER BY NhanVienID DESC";

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            if (hasKw) {
                ps.setString(1, "%" + kw + "%");
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("NhanVienID");
                    String ma = rs.getString("MaNhanVien");
                    String ten = rs.getNString("HoTen");
                    String email = rs.getString("Email");
                    String sdt = rs.getString("SoDienThoai");
                    String chucVu = rs.getNString("ChucVu");
                    boolean dangLam = rs.getBoolean("TrangThai");
                    Timestamp ngayTao = rs.getTimestamp("NgayTao");

                    String trangThaiStr = dangLam ? "Đang làm" : "Nghỉ";
                    String ngayTaoStr = ngayTao != null
                            ? ngayTao.toLocalDateTime().format(DT_FMT)
                            : "-";

                    modelNhanVien.addRow(new Object[]{
                            id,
                            ma,
                            ten,
                            email,
                            sdt,
                            chucVu,
                            trangThaiStr,
                            ngayTaoStr
                    });
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi tải danh sách nhân viên: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }

        if (modelNhanVien.getRowCount() == 1) {
            tblNhanVien.setRowSelectionInterval(0, 0);
            handleSelectEmployee();
        }
    }

    private void handleSelectEmployee() {
        int row = tblNhanVien.getSelectedRow();
        if (row < 0) return;
        row = tblNhanVien.convertRowIndexToModel(row);

        currentNhanVienId = (Integer) modelNhanVien.getValueAt(row, 0);
        mode = Mode.VIEW;
        updateEmployeeButtonsByMode();
        lblEmployeeMessage.setText(" ");

        loadEmployeeDetail();
        setTabAccountEnabled(true);
        loadAccountInfo();
    }

    // ===================================================
    // MODE NEW / VIEW
    // ===================================================

    private void enterNewMode() {
        mode = Mode.NEW;
        currentNhanVienId = null;
        currentTaiKhoanId = null;
        tblNhanVien.clearSelection();

        clearEmployeeForm();
        clearAccountFields();
        updateEmployeeButtonsByMode();
        updateAccountUIForNoEmployee();
        setTabAccountEnabled(false);

        lblEmployeeMessage.setForeground(Color.RED);
        lblEmployeeMessage.setText("Đang ở chế độ TẠO MỚI nhân viên.");
        txtHoTen.requestFocusInWindow();
    }

    private void clearEmployeeForm() {
        txtMaNhanVien.setText("");
        txtHoTen.setText("");
        txtEmail.setText("");
        txtSoDienThoai.setText("");
        txtChucVu.setText("");
        chkTrangThai.setSelected(true);
        lblNgayTao.setText("Ngày tạo: -");
        lblEmployeeMessage.setText(" ");
    }

    // ===================================================
    // LOAD DETAIL NHÂN VIÊN
    // ===================================================

    private void loadEmployeeDetail() {
        if (currentNhanVienId == null) return;

        String sql = """
                SELECT NhanVienID, MaNhanVien, HoTen, Email, SoDienThoai,
                       ChucVu, TrangThai, NgayTao
                FROM NhanVien
                WHERE NhanVienID = ?
                """;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, currentNhanVienId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String ma = rs.getString("MaNhanVien");
                    String ten = rs.getNString("HoTen");
                    String email = rs.getString("Email");
                    String sdt = rs.getString("SoDienThoai");
                    String chucVu = rs.getNString("ChucVu");
                    boolean dangLam = rs.getBoolean("TrangThai");
                    Timestamp ngayTao = rs.getTimestamp("NgayTao");

                    currentNhanVienDangLam = dangLam;

                    txtMaNhanVien.setText(ma != null ? ma : "");
                    txtHoTen.setText(ten != null ? ten : "");
                    txtEmail.setText(email != null ? email : "");
                    txtSoDienThoai.setText(sdt != null ? sdt : "");
                    txtChucVu.setText(chucVu != null ? chucVu : "");
                    chkTrangThai.setSelected(dangLam);

                    String ngayTaoStr = ngayTao != null
                            ? ngayTao.toLocalDateTime().format(DT_FMT)
                            : "-";
                    lblNgayTao.setText(ngayTaoStr);

                    lblEmployeeMessage.setText(" ");
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi tải thông tin nhân viên: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ===================================================
    // SAVE / UPDATE / MARK INACTIVE
    // ===================================================

    private void handleSaveEmployee() {
        lblEmployeeMessage.setText(" ");

        String hoTen = txtHoTen.getText().trim();
        if (hoTen.isEmpty()) {
            lblEmployeeMessage.setForeground(Color.RED);
            lblEmployeeMessage.setText("Họ tên không được để trống.");
            txtHoTen.requestFocusInWindow();
            return;
        }

        String email = txtEmail.getText().trim();
        if (email.isEmpty()) {
            lblEmployeeMessage.setForeground(Color.RED);
            lblEmployeeMessage.setText("Email không được để trống.");
            txtEmail.requestFocusInWindow();
            return;
        }

        String sdt = txtSoDienThoai.getText().trim();
        String chucVu = txtChucVu.getText().trim();
        boolean dangLamNew = chkTrangThai.isSelected();

        if (mode == Mode.NEW) {
            insertNewEmployee(hoTen, email, sdt, chucVu, dangLamNew);
        } else {
            if (currentNhanVienId == null) return;
            updateEmployee(hoTen, email, sdt, chucVu, dangLamNew);
        }
    }

    private void insertNewEmployee(String hoTen,
                                   String email,
                                   String sdt,
                                   String chucVu,
                                   boolean dangLam) {
        String sql = """
                INSERT INTO NhanVien (HoTen, Email, SoDienThoai, ChucVu, TrangThai)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setNString(1, hoTen);
            ps.setNString(2, email);
            if (sdt.isEmpty()) ps.setNull(3, Types.VARCHAR);
            else ps.setString(3, sdt);

            if (chucVu.isEmpty()) ps.setNull(4, Types.NVARCHAR);
            else ps.setNString(4, chucVu);

            ps.setBoolean(5, dangLam);

            ps.executeUpdate();

            Integer newId = null;
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    newId = rs.getInt(1);
                }
            }

            lblEmployeeMessage.setForeground(new Color(0, 128, 0));
            lblEmployeeMessage.setText("Đã lưu nhân viên mới.");

            loadEmployeeList();

            if (newId != null) {
                for (int i = 0; i < modelNhanVien.getRowCount(); i++) {
                    Integer id = (Integer) modelNhanVien.getValueAt(i, 0);
                    if (id != null && id.equals(newId)) {
                        tblNhanVien.setRowSelectionInterval(i, i);
                        break;
                    }
                }
            }

            mode = Mode.VIEW;
            updateEmployeeButtonsByMode();

            if (chkCreateAccountAfterSave.isSelected() && newId != null) {
                currentNhanVienId = newId;
                setTabAccountEnabled(true);
                tabDetail.setSelectedIndex(1);
                loadEmployeeDetail();
                loadAccountInfo();
                handleCreateAccount();
            }

        } catch (SQLException e) {
            lblEmployeeMessage.setForeground(Color.RED);
            String msg = e.getMessage();
            if (msg != null && msg.contains("IX_NhanVien_Email")) {
                lblEmployeeMessage.setText("Email đã tồn tại, không được trùng.");
            } else {
                lblEmployeeMessage.setText("Lỗi lưu nhân viên mới: " + e.getMessage());
            }
        }
    }

    private void updateEmployee(String hoTen,
                                String email,
                                String sdt,
                                String chucVu,
                                boolean dangLamNew) {
        if (currentNhanVienId == null) return;

        String sqlUpdateNV = """
                UPDATE NhanVien
                SET HoTen = ?, Email = ?, SoDienThoai = ?, ChucVu = ?, TrangThai = ?
                WHERE NhanVienID = ?
                """;

        String sqlLockAccount = """
                UPDATE TaiKhoan
                SET Status = N'LOCKED'
                WHERE NhanVienID = ?
                """;

        try (Connection con = JdbcHelper.getConnection()) {
            con.setAutoCommit(false);

            try (PreparedStatement ps = con.prepareStatement(sqlUpdateNV)) {
                ps.setNString(1, hoTen);
                ps.setNString(2, email);

                if (sdt.isEmpty()) ps.setNull(3, Types.VARCHAR);
                else ps.setString(3, sdt);

                if (chucVu.isEmpty()) ps.setNull(4, Types.NVARCHAR);
                else ps.setNString(4, chucVu);

                ps.setBoolean(5, dangLamNew);
                ps.setInt(6, currentNhanVienId);

                ps.executeUpdate();
            }

            // Nếu chuyển từ ĐANG LÀM -> NGHỈ thì tự động LOCKED account (nếu có)
            if (currentNhanVienDangLam && !dangLamNew) {
                try (PreparedStatement ps = con.prepareStatement(sqlLockAccount)) {
                    ps.setInt(1, currentNhanVienId);
                    ps.executeUpdate();
                }
            }

            con.commit();

            currentNhanVienDangLam = dangLamNew;

            lblEmployeeMessage.setForeground(new Color(0, 128, 0));
            lblEmployeeMessage.setText("Đã lưu thay đổi thông tin nhân viên.");

            loadEmployeeList();
            // chọn lại nhân viên
            if (currentNhanVienId != null) {
                for (int i = 0; i < modelNhanVien.getRowCount(); i++) {
                    Integer id = (Integer) modelNhanVien.getValueAt(i, 0);
                    if (id != null && id.equals(currentNhanVienId)) {
                        tblNhanVien.setRowSelectionInterval(i, i);
                        break;
                    }
                }
            }
            loadAccountInfo();

        } catch (SQLException e) {
            lblEmployeeMessage.setForeground(Color.RED);
            String msg = e.getMessage();
            if (msg != null && msg.contains("IX_NhanVien_Email")) {
                lblEmployeeMessage.setText("Email đã tồn tại, không được trùng.");
            } else {
                lblEmployeeMessage.setText("Lỗi cập nhật nhân viên: " + e.getMessage());
            }
        }
    }

    private void handleMarkInactiveEmployee() {
        lblEmployeeMessage.setText(" ");

        if (currentNhanVienId == null) {
            lblEmployeeMessage.setForeground(Color.RED);
            lblEmployeeMessage.setText("Chọn 1 nhân viên trong bảng bên trái.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Đặt nhân viên này thành NGHỈ việc?\n" +
                        "- TrangThai = 0.\n" +
                        "- Tài khoản (nếu có) sẽ bị khóa (Status = LOCKED).",
                "Xác nhận", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        String sqlUpdateNV = """
                UPDATE NhanVien
                SET TrangThai = 0
                WHERE NhanVienID = ?
                """;

        String sqlLockAccount = """
                UPDATE TaiKhoan
                SET Status = N'LOCKED'
                WHERE NhanVienID = ?
                """;

        try (Connection con = JdbcHelper.getConnection()) {
            con.setAutoCommit(false);

            try (PreparedStatement ps = con.prepareStatement(sqlUpdateNV)) {
                ps.setInt(1, currentNhanVienId);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = con.prepareStatement(sqlLockAccount)) {
                ps.setInt(1, currentNhanVienId);
                ps.executeUpdate();
            }

            con.commit();

            currentNhanVienDangLam = false;
            chkTrangThai.setSelected(false);

            lblEmployeeMessage.setForeground(new Color(0, 128, 0));
            lblEmployeeMessage.setText("Đã đặt nhân viên nghỉ việc và khóa tài khoản (nếu có).");

            loadEmployeeList();
            if (currentNhanVienId != null) {
                for (int i = 0; i < modelNhanVien.getRowCount(); i++) {
                    Integer id = (Integer) modelNhanVien.getValueAt(i, 0);
                    if (id != null && id.equals(currentNhanVienId)) {
                        tblNhanVien.setRowSelectionInterval(i, i);
                        break;
                    }
                }
            }
            loadEmployeeDetail();
            loadAccountInfo();

        } catch (SQLException e) {
            lblEmployeeMessage.setForeground(Color.RED);
            lblEmployeeMessage.setText("Lỗi đặt nghỉ việc: " + e.getMessage());
        }
    }

    // ===================================================
    // ACCOUNT – LOAD / UI
    // ===================================================

    private void clearAccountFields() {
        currentTaiKhoanId = null;
        currentTaiKhoanStatus = null;
        txtUsername.setText("");
        cboRole.setSelectedIndex(1); // mặc định THUTHU
        lblAccPassword.setText("Mật khẩu: ******** (không hiển thị)");
        lblAccStatus.setText("Trạng thái: -");
        lblAccCreatedAt.setText("Ngày tạo: -");
        lblAccLastLoginAt.setText("Lần đăng nhập gần nhất: -");
    }

    private void updateAccountUIForNoEmployee() {
        lblAccountEmployee.setText("Nhân viên: (chưa chọn)");
        lblAccountInfoMessage.setForeground(Color.RED);
        lblAccountInfoMessage.setText("Chọn 1 nhân viên ở bảng bên trái.");

        clearAccountFields();

        btnCreateAccount.setEnabled(false);
        txtUsername.setEnabled(false);
        cboRole.setEnabled(false);
        btnUpdateRole.setEnabled(false);
        btnLockUnlock.setEnabled(false);
        btnResetPassword.setEnabled(false);
    }

    private void updateAccountUIForNoAccount(String nvLabel) {
        lblAccountEmployee.setText("Nhân viên: " + nvLabel);
        lblAccountInfoMessage.setForeground(Color.RED);
        lblAccountInfoMessage.setText("Nhân viên này chưa có tài khoản đăng nhập.");

        clearAccountFields();

        txtUsername.setEnabled(false);
        cboRole.setEnabled(false);
        btnUpdateRole.setEnabled(false);
        btnLockUnlock.setEnabled(false);
        btnResetPassword.setEnabled(false);

        btnCreateAccount.setEnabled(true);
    }

    private void updateAccountUIForAccount(String nvLabel) {
        lblAccountEmployee.setText("Nhân viên: " + nvLabel);
        lblAccountInfoMessage.setForeground(new Color(0, 128, 0));
        lblAccountInfoMessage.setText("Nhân viên đã có tài khoản.");

        txtUsername.setEnabled(true);
        cboRole.setEnabled(true);
        btnUpdateRole.setEnabled(true);
        btnResetPassword.setEnabled(true);
        btnCreateAccount.setEnabled(false);

        boolean isActive = "ACTIVE".equalsIgnoreCase(currentTaiKhoanStatus);
        lblAccStatus.setText("Trạng thái: " + currentTaiKhoanStatus);

        if (isActive) {
            btnLockUnlock.setText("Khóa tài khoản");
        } else {
            btnLockUnlock.setText("Mở khóa tài khoản");
        }
        btnLockUnlock.setEnabled(true);
    }

    private void loadAccountInfo() {
        clearAccountFields();
        if (currentNhanVienId == null) {
            updateAccountUIForNoEmployee();
            return;
        }

        String nvLabel = txtMaNhanVien.getText().trim() + " – " + txtHoTen.getText().trim();

        String sql = """
                SELECT TaiKhoanID, Username, MatKhau, Role, Status, CreatedAt, LastLoginAt
                FROM TaiKhoan
                WHERE NhanVienID = ?
                """;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, currentNhanVienId);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    updateAccountUIForNoAccount(nvLabel);
                    return;
                }

                currentTaiKhoanId = rs.getInt("TaiKhoanID");
                String username = rs.getString("Username");
                String role = rs.getNString("Role");
                String status = rs.getNString("Status");
                Timestamp createdAt = rs.getTimestamp("CreatedAt");
                Timestamp lastLogin = rs.getTimestamp("LastLoginAt");

                currentTaiKhoanStatus = status;

                txtUsername.setText(username != null ? username : "");
                cboRole.setSelectedItem(role != null ? role : "THUTHU");

                lblAccPassword.setText("Mật khẩu: ******** (không hiển thị)");

                lblAccStatus.setText("Trạng thái: " + status);
                String createdStr = createdAt != null
                        ? createdAt.toLocalDateTime().format(DT_FMT)
                        : "-";
                lblAccCreatedAt.setText("Ngày tạo: " + createdStr);

                String loginStr = (lastLogin != null)
                        ? lastLogin.toLocalDateTime().format(DT_FMT)
                        : "Chưa đăng nhập lần nào";
                lblAccLastLoginAt.setText("Lần đăng nhập gần nhất: " + loginStr);

                updateAccountUIForAccount(nvLabel);

                // Nếu nhân viên đã nghỉ việc thì không cho mở khóa
                if (!currentNhanVienDangLam && "LOCKED".equalsIgnoreCase(status)) {
                    btnLockUnlock.setEnabled(false);
                    lblAccountInfoMessage.setForeground(Color.RED);
                    lblAccountInfoMessage.setText("Tài khoản bị khóa do nhân viên đã nghỉ việc. Không thể mở khóa.");
                }

            }
        } catch (SQLException e) {
            lblAccountInfoMessage.setForeground(Color.RED);
            lblAccountInfoMessage.setText("Lỗi tải tài khoản: " + e.getMessage());
        }
    }

    // ===================================================
    // ACCOUNT – CREATE
    // ===================================================

    private void handleCreateAccount() {
        lblAccountInfoMessage.setText(" ");

        if (currentNhanVienId == null) {
            lblAccountInfoMessage.setForeground(Color.RED);
            lblAccountInfoMessage.setText("Chưa chọn nhân viên.");
            return;
        }

        // Check đã có account chưa
        if (currentTaiKhoanId != null) {
            lblAccountInfoMessage.setForeground(Color.RED);
            lblAccountInfoMessage.setText("Nhân viên này đã có tài khoản.");
            return;
        }

        // Dialog tạo tài khoản
        JTextField txtUser = new JTextField(18);
        JTextField txtPass = new JTextField(18);
        JCheckBox chkDefaultPass = new JCheckBox("Dùng mật khẩu mặc định 123@abc");
        chkDefaultPass.setSelected(true);

        JComboBox<String> cboRoleCreate = new JComboBox<>(new String[]{"THUTHU", "ADMIN"});

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(new JLabel("Username:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        panel.add(txtUser, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(new JLabel("Mật khẩu:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        panel.add(txtPass, gbc);

        row++;
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        panel.add(chkDefaultPass, gbc);

        row++;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(new JLabel("Role:"), gbc);
        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1;
        panel.add(cboRoleCreate, gbc);

        int result = JOptionPane.showConfirmDialog(this, panel,
                "Tạo tài khoản cho nhân viên", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        String username = txtUser.getText().trim();
        if (username.isEmpty()) {
            lblAccountInfoMessage.setForeground(Color.RED);
            lblAccountInfoMessage.setText("Username không được để trống.");
            return;
        }

        String password;
        if (chkDefaultPass.isSelected()) {
            password = "123@abc";
        } else {
            password = txtPass.getText();
            if (password.isEmpty()) {
                lblAccountInfoMessage.setForeground(Color.RED);
                lblAccountInfoMessage.setText("Mật khẩu không được để trống.");
                return;
            }
        }

        String role = (String) cboRoleCreate.getSelectedItem();
        if (role == null || role.isEmpty()) role = "THUTHU";

        String sql = """
                INSERT INTO TaiKhoan (Username, MatKhau, NhanVienID, Role, Status)
                VALUES (?, ?, ?, ?, N'ACTIVE')
                """;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, username);
            ps.setNString(2, password);
            ps.setInt(3, currentNhanVienId);
            ps.setNString(4, role);

            ps.executeUpdate();

            lblAccountInfoMessage.setForeground(new Color(0, 128, 0));
            lblAccountInfoMessage.setText("Đã tạo tài khoản cho nhân viên.");

            loadAccountInfo();

        } catch (SQLException e) {
            lblAccountInfoMessage.setForeground(Color.RED);
            String msg = e.getMessage();
            if (msg != null && msg.contains("UQ__TaiKhoan__536C85E4")) { // hoặc tên index Username
                lblAccountInfoMessage.setText("Username đã tồn tại, không được trùng.");
            } else if (msg != null && msg.contains("UQ__TaiKhoan__5FB337D6")) { // hoặc NhanVienID unique
                lblAccountInfoMessage.setText("Nhân viên này đã có tài khoản.");
            } else {
                lblAccountInfoMessage.setText("Lỗi tạo tài khoản: " + e.getMessage());
            }
        }
    }

    // ===================================================
    // ACCOUNT – ROLE / LOCK / RESET
    // ===================================================

    private void handleUpdateRole() {
        lblAccountInfoMessage.setText(" ");

        if (currentTaiKhoanId == null) {
            lblAccountInfoMessage.setForeground(Color.RED);
            lblAccountInfoMessage.setText("Nhân viên này chưa có tài khoản.");
            return;
        }

        String newRole = (String) cboRole.getSelectedItem();
        if (newRole == null || newRole.isEmpty()) newRole = "THUTHU";

        String sql = "UPDATE TaiKhoan SET Role = ? WHERE TaiKhoanID = ?";

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setNString(1, newRole);
            ps.setInt(2, currentTaiKhoanId);
            ps.executeUpdate();

            lblAccountInfoMessage.setForeground(new Color(0, 128, 0));
            lblAccountInfoMessage.setText("Đã cập nhật Role cho tài khoản.");

        } catch (SQLException e) {
            lblAccountInfoMessage.setForeground(Color.RED);
            lblAccountInfoMessage.setText("Lỗi cập nhật Role: " + e.getMessage());
        }
    }

    private void handleLockUnlockAccount() {
        lblAccountInfoMessage.setText(" ");

        if (currentTaiKhoanId == null) {
            lblAccountInfoMessage.setForeground(Color.RED);
            lblAccountInfoMessage.setText("Nhân viên này chưa có tài khoản.");
            return;
        }

        if (currentTaiKhoanStatus == null) {
            loadAccountInfo();
            if (currentTaiKhoanStatus == null) {
                lblAccountInfoMessage.setForeground(Color.RED);
                lblAccountInfoMessage.setText("Không xác định được trạng thái tài khoản.");
                return;
            }
        }

        boolean isActive = "ACTIVE".equalsIgnoreCase(currentTaiKhoanStatus);

        if (!isActive) {
            // đang LOCKED -> muốn mở khóa
            if (!currentNhanVienDangLam) {
                lblAccountInfoMessage.setForeground(Color.RED);
                lblAccountInfoMessage.setText("Không thể mở khóa vì nhân viên đã nghỉ việc.");
                return;
            }
        }

        String newStatus = isActive ? "LOCKED" : "ACTIVE";
        String sql = "UPDATE TaiKhoan SET Status = ? WHERE TaiKhoanID = ?";

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setNString(1, newStatus);
            ps.setInt(2, currentTaiKhoanId);
            ps.executeUpdate();

            currentTaiKhoanStatus = newStatus;

            lblAccountInfoMessage.setForeground(new Color(0, 128, 0));
            lblAccountInfoMessage.setText("Đã cập nhật trạng thái tài khoản: " + newStatus);

            loadAccountInfo();

        } catch (SQLException e) {
            lblAccountInfoMessage.setForeground(Color.RED);
            lblAccountInfoMessage.setText("Lỗi cập nhật trạng thái: " + e.getMessage());
        }
    }

    private void handleResetPassword() {
        lblAccountInfoMessage.setText(" ");

        if (currentTaiKhoanId == null) {
            lblAccountInfoMessage.setForeground(Color.RED);
            lblAccountInfoMessage.setText("Nhân viên này chưa có tài khoản.");
            return;
        }

        String username = txtUsername.getText().trim();

        String msg = "Đặt lại mật khẩu cho tài khoản " + username + "?\n" +
                "- Nhập mật khẩu mới (để trống = dùng mặc định 123@abc).";
        String input = JOptionPane.showInputDialog(this, msg, "123@abc");
        if (input == null) return;
        String password = input.trim();
        if (password.isEmpty()) password = "123@abc";

        String sql = "UPDATE TaiKhoan SET MatKhau = ? WHERE TaiKhoanID = ?";

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setNString(1, password);
            ps.setInt(2, currentTaiKhoanId);
            ps.executeUpdate();

            lblAccountInfoMessage.setForeground(new Color(0, 128, 0));
            lblAccountInfoMessage.setText("Đã đặt lại mật khẩu cho tài khoản " + username + ".");

        } catch (SQLException e) {
            lblAccountInfoMessage.setForeground(Color.RED);
            lblAccountInfoMessage.setText("Lỗi đặt lại mật khẩu: " + e.getMessage());
        }
    }

    // ===================================================
    // UTILS
    // ===================================================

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
