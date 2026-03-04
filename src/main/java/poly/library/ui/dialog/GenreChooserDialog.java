package poly.library.ui.dialog;

import poly.library.domain.entity.TheLoai;
import poly.library.ui.core.PrimaryButton;
import poly.library.ui.core.SecondaryButton;
import poly.library.ui.theme.ColorRole;
import poly.library.ui.theme.Theme;
import poly.library.ui.theme.ThemeManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class GenreChooserDialog extends JDialog {

    private final JList<TheLoai> listGenres;
    private boolean ok = false;

    public GenreChooserDialog(Window owner,
                              List<TheLoai> allGenres,
                              List<TheLoai> selectedGenres) {
        super(owner, "Chọn thể loại", ModalityType.APPLICATION_MODAL);

        Theme theme = ThemeManager.getTheme();

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(360, 420);
        setLocationRelativeTo(owner);

        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.setBorder(new EmptyBorder(8, 8, 8, 8));
        content.setBackground(theme.colors().get(ColorRole.SURFACE_VARIANT));
        setContentPane(content);

        // JList
        DefaultListModel<TheLoai> model = new DefaultListModel<>();
        for (TheLoai tl : allGenres) {
            model.addElement(tl);
        }
        listGenres = new JList<>(model);
        listGenres.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        listGenres.setVisibleRowCount(12);
        listGenres.setBackground(theme.colors().get(ColorRole.SURFACE));
        listGenres.setForeground(theme.colors().get(ColorRole.ON_SURFACE));

        // pre-select
        if (selectedGenres != null && !selectedGenres.isEmpty()) {
            List<Integer> ids = selectedGenres.stream()
                    .map(TheLoai::getTheLoaiId)
                    .toList();
            List<Integer> indices = new ArrayList<>();
            for (int i = 0; i < model.size(); i++) {
                TheLoai tl = model.get(i);
                if (ids.contains(tl.getTheLoaiId())) {
                    indices.add(i);
                }
            }
            int[] idxArr = indices.stream().mapToInt(Integer::intValue).toArray();
            listGenres.setSelectedIndices(idxArr);
        }

        JScrollPane scroll = new JScrollPane(listGenres);
        scroll.setBorder(BorderFactory.createTitledBorder("Danh sách thể loại"));
        content.add(scroll, BorderLayout.CENTER);

        // Buttons
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.setOpaque(false);
        JButton btnOk = new PrimaryButton("OK");
        JButton btnCancel = new SecondaryButton("Hủy");
        buttons.add(btnCancel);
        buttons.add(btnOk);

        content.add(buttons, BorderLayout.SOUTH);

        // Events
        btnOk.addActionListener(e -> {
            ok = true;
            dispose();
        });
        btnCancel.addActionListener(e -> {
            ok = false;
            dispose();
        });
    }

    public boolean isOk() {
        return ok;
    }

    public List<TheLoai> getSelectedGenres() {
        return listGenres.getSelectedValuesList();
    }
}
