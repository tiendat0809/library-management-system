package poly.library.dao.core;

import java.sql.Connection;

public class TestConnection {
    public static void main(String[] args) {
        try (Connection con = JdbcHelper.getConnection()) {
            System.out.println("Kết nối OK, catalog: " + con.getCatalog());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
