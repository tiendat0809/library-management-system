package poly.library.ui.main;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

public class LibraryIcon implements Icon {
    private final int size;

    public LibraryIcon(int size) {
        this.size = size;
    }

    @Override public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Vòng tròn nền
            int r = size;
            g2.setPaint(new GradientPaint(x, y, new Color(0x7aa0ff),
                    x, y + r, new Color(0x9fe8ff)));
            g2.fillOval(x, y, r, r);

            // Quyển sách
            int pad = Math.round(r * 0.22f);
            int bw = r - pad*2;
            int bh = Math.round(r * 0.56f);
            int by = y + (r - bh)/2;

            Shape cover = new RoundRectangle2D.Float(x + pad, by, bw, bh, 10, 10);
            g2.setColor(new Color(0x1f2a44));
            g2.fill(cover);

            // gáy sách
            g2.setColor(new Color(0x2b3b63));
            g2.fillRoundRect(x + pad, by, Math.round(bw*0.18f), bh, 10,10);

            // bookmark
            int bx = x + pad + Math.round(bw*0.68f);
            int by2 = by + Math.round(bh*0.08f);
            int w = Math.round(bw*0.14f);
            int h = Math.round(bh*0.7f);
            Polygon mark = new Polygon(
                    new int[]{bx, bx + w, bx + w, bx + w/2, bx},
                    new int[]{by2, by2, by2 + h - w/2, by2 + h, by2 + h - w/2},
                    5);
            g2.setColor(new Color(0xffc857));
            g2.fill(mark);
        } finally {
            g2.dispose();
        }
    }

    @Override public int getIconWidth() { return size; }
    @Override public int getIconHeight() { return size; }
}
