package poly.library.ui.main;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;

public class AvatarIcon implements Icon {
    private final int size;
    private final String initials;
    private final Image image; // có thể null

    public AvatarIcon(int size, String initials) { this(size, initials, null); }
    public AvatarIcon(int size, String initials, Image image) {
        this.size = size;
        this.initials = initials == null ? "" : initials.trim().toUpperCase();
        this.image = image;
    }

    @Override public int getIconWidth()  { return size; }
    @Override public int getIconHeight() { return size; }

    @Override public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Shape circle = new Ellipse2D.Float(x, y, size, size);
        g2.setClip(circle);

        if (image != null) {
            g2.drawImage(image, x, y, size, size, null);
        } else {
            // nền gradient nhẹ
            g2.setPaint(new GradientPaint(x, y, new Color(0x5B7CFF), x, y + size, new Color(0x9CCBFF)));
            g2.fill(circle);
            // chữ
            g2.setClip(null);
            g2.setColor(Color.WHITE);
            Font f = g2.getFont().deriveFont(Font.BOLD, size * 0.42f);
            g2.setFont(f);
            FontMetrics fm = g2.getFontMetrics();
            int tx = x + (size - fm.stringWidth(initials)) / 2;
            int ty = y + (size - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(initials, tx, ty);
        }

        g2.dispose();
    }
}
