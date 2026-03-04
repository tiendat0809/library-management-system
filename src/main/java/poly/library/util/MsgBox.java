package poly.library.util;
import javax.swing.*;
public final class MsgBox {
    private MsgBox(){}
    public static void info(java.awt.Component p, String m){ JOptionPane.showMessageDialog(p, m, "Thông báo", JOptionPane.INFORMATION_MESSAGE); }
    public static void warn(java.awt.Component p, String m){ JOptionPane.showMessageDialog(p, m, "Cảnh báo", JOptionPane.WARNING_MESSAGE); }
    public static void error(java.awt.Component p, String m, Throwable t){ JOptionPane.showMessageDialog(p, m+" "+t.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE); }
    public static boolean confirm(java.awt.Component p, String m){ return JOptionPane.showConfirmDialog(p, m, "Xác nhận", JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION; }
}