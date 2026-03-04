package poly.library.ui.main;

import com.formdev.flatlaf.FlatLaf;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

public final class UiZoom {
    private UiZoom(){}
    private static float scale = 1f;
    private static Font baseFont;

    public static void install(JFrame frame) {
        if (baseFont == null) baseFont = UIManager.getFont("defaultFont");

        JRootPane root = frame.getRootPane();
        InputMap im = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = root.getActionMap();

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_PLUS,  InputEvent.CTRL_DOWN_MASK), "zoomIn");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS,InputEvent.CTRL_DOWN_MASK), "zoomIn"); // layout có phím =
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_MINUS, InputEvent.CTRL_DOWN_MASK), "zoomOut");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_0,     InputEvent.CTRL_DOWN_MASK), "zoomReset");

        am.put("zoomIn",   new AbstractAction(){ public void actionPerformed(ActionEvent e){ setScale(scale + 0.1f); }});
        am.put("zoomOut",  new AbstractAction(){ public void actionPerformed(ActionEvent e){ setScale(Math.max(0.6f, scale - 0.1f)); }});
        am.put("zoomReset",new AbstractAction(){ public void actionPerformed(ActionEvent e){ setScale(1f); }});
    }

    private static void setScale(float s) {
        scale = s;

        Font newFont = baseFont.deriveFont(baseFont.getSize2D() * scale);
        UIManager.put("defaultFont", newFont);

        FlatLaf.updateUI();

        // Điều chỉnh rowHeight cho tất cả JTree
        for (Window w : Window.getWindows()) {
            SwingUtilities.invokeLater(() -> updateTreeRowHeights(w));
        }
    }

    private static void updateTreeRowHeights(Container c) {
        for (Component comp : c.getComponents()) {
            if (comp instanceof JTree tree) {
                tree.setRowHeight(Math.round(24 * scale));
            }
            if (comp instanceof Container child) updateTreeRowHeights(child);
        }
    }
}
