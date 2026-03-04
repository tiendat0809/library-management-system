package poly.library.ui.main;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;

public class ArrowIcon implements Icon {
    public enum Dir { RIGHT, DOWN }
    private final Dir dir;
    private final int size;
    private final Color color;

    public ArrowIcon(Dir dir) { this(dir, 14, Color.WHITE); }
    public ArrowIcon(Dir dir, int size, Color color){
        this.dir = dir; this.size = size; this.color = color;
    }

    @Override public int getIconWidth(){ return size; }
    @Override public int getIconHeight(){ return size; }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2=(Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(color);
        Path2D p = new Path2D.Double();
        if(dir==Dir.RIGHT){
            p.moveTo(x+3, y+2); p.lineTo(x+size-3, y+size/2.0); p.lineTo(x+3, y+size-2);
        }else{
            p.moveTo(x+2, y+3); p.lineTo(x+size/2.0, y+size-3); p.lineTo(x+size-2, y+3);
        }
        p.closePath(); g2.fill(p); g2.dispose();
    }
}
