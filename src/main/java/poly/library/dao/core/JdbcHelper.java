package poly.library.dao.core;

import poly.library.common.constant.DbConstant;
import poly.library.config.AppConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class JdbcHelper {

    static {
        // Nạp driver 1 lần khi class được load
        String driver = AppConfig.get(DbConstant.JDBC_DRIVER);
        try {
            Class.forName(driver);
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("Không tìm thấy JDBC Driver: " + driver, e);
        }
    }

    private JdbcHelper() {
    }

    public static Connection getConnection() throws SQLException {
        String url  = AppConfig.get(DbConstant.JDBC_URL);
        String user = AppConfig.get(DbConstant.JDBC_USER);
        String pass = AppConfig.get(DbConstant.JDBC_PASSWORD);

        return DriverManager.getConnection(url, user, pass);
    }
}
