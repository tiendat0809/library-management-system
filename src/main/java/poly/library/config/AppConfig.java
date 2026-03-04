package poly.library.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class AppConfig {

    private static final Properties PROPS = new Properties();

    static {
        try (InputStream is = AppConfig.class.getResourceAsStream("/application.properties")) {
            if (is == null) {
                throw new IllegalStateException("Không tìm thấy file application.properties trong classpath");
            }
            PROPS.load(is);
        } catch (IOException e) {
            throw new RuntimeException("Lỗi khi tải application.properties", e);
        }
    }

    private AppConfig() {
    }

    public static String get(String key) {
        return PROPS.getProperty(key);
    }

    public static String get(String key, String defaultValue) {
        return PROPS.getProperty(key, defaultValue);
    }
}
