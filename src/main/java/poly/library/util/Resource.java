package poly.library.util;
import javax.swing.*; import java.net.URL;
public final class Resource {
    private Resource(){}
    public static ImageIcon icon(String path){ URL u = Thread.currentThread().getContextClassLoader().getResource(path); if(u==null) throw new IllegalArgumentException("Không tìm thấy: "+path); return new ImageIcon(u); }
}