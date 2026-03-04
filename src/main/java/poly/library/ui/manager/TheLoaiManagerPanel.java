package poly.library.ui.manager;

import poly.library.domain.entity.TheLoai;
import poly.library.service.impl.TheLoaiService;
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
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

public class TheLoaiManagerPanel extends JPanel {

    private final TheLoaiService theLoaiService = new TheLoaiService();

    private JTable tblGenres;
    private JTextField txtTen;
    private JLabel lblStatus;

    private Integer currentId = null;

    public TheLoaiManagerPanel() {
        initUI();
        loadData();
    }

    private void initUI() {
        Theme theme = ThemeManager.getTheme();

        setLayout(new BorderLayout(8, 8));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));

        // Title
        JLabel header = new JLabel("Quản lý thể loại");
        header.setFont(theme.typography().titleFont.deriveFont(Font.BOLD, 18f));
        header.setForeground(theme.colors().get(ColorRole.ON_SURFACE));
        add(header, BorderLayout.NORTH);

        // Center: table
        DefaultTableModel m = new DefaultTableModel(
                new Object[]{"ID", "Tên thể loại"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblGenres = new JTable(m);
        styleTable(tblGenres);
        tblGenres.getColumnModel().getColumn(0).setMinWidth(0);
        tblGenres.getColumnModel().getColumn(0).setMaxWidth(0);
        tblGenres.getColumnModel().getColumn(0).setPreferredWidth(0);

        JScrollPane scroll = new JScrollPane(tblGenres);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(theme.colors().get(ColorRole.SURFACE));
        add(scroll, BorderLayout.CENTER);

        // South: form + buttons
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setOpaque(false);
        formPanel.setBorder(new EmptyBorder(8, 0, 0, 0));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // row 0: Ten
        gbc.gridx = 0; gbc.gridy = 0;
        gbc.weightx = 0;
        formPanel.add(new JLabel("Tên thể loại:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        txtTen = new JTextField();
        formPanel.add(txtTen, gbc);

        // row 1: buttons
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        btnPanel.setOpaque(false);
        SecondaryButton btnNew = new SecondaryButton("Mới");
        PrimaryButton btnAdd = new PrimaryButton("Thêm");
        SecondaryButton btnUpdate = new SecondaryButton("Sửa");
        SecondaryButton btnDelete = new SecondaryButton("Xóa");

        btnPanel.add(btnNew);
        btnPanel.add(btnAdd);
        btnPanel.add(btnUpdate);
        btnPanel.add(btnDelete);

        gbc.gridx = 0; gbc.gridy = 1;
        gbc.weightx = 1;
        gbc.gridwidth = 2;
        formPanel.add(btnPanel, gbc);

        // row 2: status
        gbc.gridx = 0; gbc.gridy = 2;
        gbc.weightx = 1;
        gbc.gridwidth = 2;
        lblStatus = new JLabel(" ");
        lblStatus.setFont(theme.typography().captionFont.deriveFont(11.5f));
        lblStatus.setForeground(theme.colors().get(ColorRole.ON_SURFACE_VARIANT));
        formPanel.add(lblStatus, gbc);

        add(formPanel, BorderLayout.SOUTH);

        // events
        tblGenres.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                handleTableClick();
            }
        });

        btnNew.addActionListener(e -> clearForm());
        btnAdd.addActionListener(e -> handleAdd());
        btnUpdate.addActionListener(e -> handleUpdate());
        btnDelete.addActionListener(e -> handleDelete());
    }

    private void loadData() {
        DefaultTableModel m = (DefaultTableModel) tblGenres.getModel();
        m.setRowCount(0);

        List<TheLoai> list = theLoaiService.findAll();
        for (TheLoai tl : list) {
            m.addRow(new Object[]{
                    tl.getTheLoaiId(),
                    tl.getTenTheLoai()
            });
        }
        lblStatus.setText("Đã tải " + list.size() + " thể loại.");
    }

    private void handleTableClick() {
        int row = tblGenres.getSelectedRow();
        if (row < 0) return;
        row = tblGenres.convertRowIndexToModel(row);

        DefaultTableModel m = (DefaultTableModel) tblGenres.getModel();
        currentId = (Integer) m.getValueAt(row, 0);
        String ten = (String) m.getValueAt(row, 1);

        txtTen.setText(ten);
        lblStatus.setText("Đang chọn ID = " + currentId);
    }

    private void clearForm() {
        currentId = null;
        txtTen.setText("");
        tblGenres.clearSelection();
        lblStatus.setText("Form mới.");
    }

    private void handleAdd() {
        String ten = txtTen.getText().trim();

        if (ten.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Tên thể loại không được để trống.",
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }

        TheLoai tl = new TheLoai();
        tl.setTenTheLoai(ten);

        try {
            theLoaiService.insert(ten);
            loadData();
            clearForm();
            lblStatus.setText("Đã thêm thể loại mới.");
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Lỗi thêm thể loại: " + ex.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleUpdate() {
        if (currentId == null) {
            JOptionPane.showMessageDialog(this,
                    "Chưa chọn thể loại để sửa.",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String ten = txtTen.getText().trim();

        if (ten.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Tên thể loại không được để trống.",
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }

        TheLoai tl = new TheLoai();
        tl.setTheLoaiId(currentId);
        tl.setTenTheLoai(ten);

        try {
            //theLoaiService.update(tl);
            loadData();
            lblStatus.setText("Đã cập nhật thể loại.");
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Lỗi cập nhật thể loại: " + ex.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleDelete() {
        if (currentId == null) {
            JOptionPane.showMessageDialog(this,
                    "Chưa chọn thể loại để xóa.",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Xóa thể loại đang chọn? (cũng sẽ xóa liên kết với các đầu sách)",
                "Xác nhận",
                JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            theLoaiService.delete(currentId);
            loadData();
            clearForm();
            lblStatus.setText("Đã xóa thể loại.");
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Lỗi xóa thể loại: " + ex.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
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
