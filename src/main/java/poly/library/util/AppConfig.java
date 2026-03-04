package poly.library.util;


import java.io.InputStream;
import java.util.Objects;
import java.util.Properties;


public final class AppConfig {
    private static final Properties P = new Properties();
    static {
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream("app.properties")) {
            if (in == null) throw new IllegalStateException("Thiếu app.properties trong resources/");
            P.load(in);
        } catch (Exception e) {
            throw new RuntimeException("Lỗi nạp cấu hình", e);
        }
    }
    private AppConfig(){}
    public static String get(String key){ return Objects.toString(P.getProperty(key), ""); }
    public static int getInt(String key, int def){ try{ return Integer.parseInt(P.getProperty(key)); }catch(Exception e){return def;} }
    public static boolean getBool(String key, boolean def){ String v=P.getProperty(key); return v==null?def:Boolean.parseBoolean(v); }
}