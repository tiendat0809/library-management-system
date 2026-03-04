package poly.library.ui.main;

import poly.library.ui.theme.ColorRole;
import poly.library.ui.theme.Theme;
import poly.library.ui.theme.ThemeManager;

import javax.swing.*;
import javax.swing.event.TreeSelectionEvent;
import javax.swing.event.TreeSelectionListener;
import javax.swing.tree.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.List;

public class SidebarTree extends JTree {

    // ==== Event API giữ nguyên ====
    public interface ActionListener {
        void actionPerformed(ActionEvent e);
    }
    private final List<ActionListener> listeners = new ArrayList<>();

    public SidebarTree(TreeModel model) {
        super(model);

        setRootVisible(false);
        setShowsRootHandles(true);
        putClientProperty("JTree.lineStyle", "None");
        setRowHeight(30);
        setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 8)); // top, left, bottom, right

        // Renderer dùng ThemeManager
        DefaultTreeCellRenderer r = new DefaultTreeCellRenderer() {
            @Override
            public Component getTreeCellRendererComponent(
                    JTree tree,
                    Object value,
                    boolean sel,
                    boolean expanded,
                    boolean leaf,
                    int row,
                    boolean hasFocus
            ) {
                Theme theme = ThemeManager.getTheme();

                Component c = super.getTreeCellRendererComponent(
                        tree, value, sel, expanded, leaf, row, hasFocus
                );

                // màu nền / chữ
                setBackgroundNonSelectionColor(
                        theme.colors().get(ColorRole.SIDEBAR_BG)
                );
                setTextNonSelectionColor(
                        theme.colors().get(ColorRole.SIDEBAR_TEXT)
                );
                setBackgroundSelectionColor(
                        theme.colors().get(ColorRole.TREE_SELECTION_BG)
                );
                setTextSelectionColor(
                        theme.colors().get(ColorRole.TREE_SELECTION_FG)
                );

                // bỏ icon mặc định
                setClosedIcon(null);
                setOpenIcon(null);
                setLeafIcon(null);

                setFont(getFont().deriveFont(Font.PLAIN, 15f));
                setBorder(BorderFactory.createEmptyBorder(6, 16, 6, 8));

                // Phân cấp: node nhóm (action == null) in đậm + màu mờ
                if (value instanceof NavNode n) {
                    if (n.action == null) {
                        setFont(getFont().deriveFont(Font.BOLD));
                        setForeground(
                                theme.colors().get(ColorRole.SIDEBAR_TEXT_INACTIVE)
                        );
                    } else {
                        setFont(getFont().deriveFont(Font.PLAIN));
                        setForeground(
                                theme.colors().get(ColorRole.SIDEBAR_TEXT)
                        );
                    }
                }

                return c;
            }
        };
        setCellRenderer(r);

        // apply theme ban đầu cho nền cây
        applyTheme();

        // khi theme đổi (Coffee <-> Dark), cập nhật màu
        ThemeManager.addChangeListener(() ->
                SwingUtilities.invokeLater(this::applyTheme)
        );

        // Logic click node -> fire action giữ nguyên
        addTreeSelectionListener(new TreeSelectionListener() {
            @Override
            public void valueChanged(TreeSelectionEvent e) {
                Object node = getLastSelectedPathComponent();
                if (node instanceof NavNode n && n.action != null) {
                    fireAction(n.action);
                }
            }
        });
    }

    private void applyTheme() {
        Theme theme = ThemeManager.getTheme();
        setBackground(theme.colors().get(ColorRole.SIDEBAR_BG));
        setForeground(theme.colors().get(ColorRole.SIDEBAR_TEXT));
        repaint();
    }

    public void addActionListener(ActionListener l) {
        listeners.add(l);
    }

    private void fireAction(String action) {
        ActionEvent ev = new ActionEvent(this, ActionEvent.ACTION_PERFORMED, action);
        for (ActionListener l : listeners) {
            l.actionPerformed(ev);
        }
    }
}
