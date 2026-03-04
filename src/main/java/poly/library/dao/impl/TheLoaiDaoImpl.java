package poly.library.dao.impl;

import poly.library.dao.TheLoaiDao;
import poly.library.dao.core.JdbcHelper;
import poly.library.domain.entity.TheLoai;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TheLoaiDaoImpl implements TheLoaiDao {

    @Override
    public List<TheLoai> findAll() throws SQLException {
        String sql = "SELECT TheLoaiID, TenTheLoai FROM TheLoai ORDER BY TenTheLoai";
        List<TheLoai> list = new ArrayList<>();

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                TheLoai tl = new TheLoai();
                tl.setTheLoaiId(rs.getInt("TheLoaiID"));
                tl.setTenTheLoai(rs.getNString("TenTheLoai"));
                list.add(tl);
            }
        }

        return list;
    }

    @Override
    public List<TheLoai> findBySachId(int sachId) throws SQLException {
        String sql = """
                SELECT tl.TheLoaiID, tl.TenTheLoai
                FROM Sach_TheLoai st
                JOIN TheLoai tl ON tl.TheLoaiID = st.TheLoaiID
                WHERE st.SachID = ?
                ORDER BY tl.TenTheLoai
                """;

        List<TheLoai> list = new ArrayList<>();

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, sachId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TheLoai tl = new TheLoai();
                    tl.setTheLoaiId(rs.getInt("TheLoaiID"));
                    tl.setTenTheLoai(rs.getNString("TenTheLoai"));
                    list.add(tl);
                }
            }
        }

        return list;
    }

    @Override
    public void updateGenresForBook(int sachId, List<Integer> theLoaiIds) throws SQLException {
        String deleteSql = "DELETE FROM Sach_TheLoai WHERE SachID = ?";
        String insertSql = "INSERT INTO Sach_TheLoai(SachID, TheLoaiID) VALUES (?, ?)";

        try (Connection con = JdbcHelper.getConnection()) {
            con.setAutoCommit(false);
            try {
                // Xóa cũ
                try (PreparedStatement del = con.prepareStatement(deleteSql)) {
                    del.setInt(1, sachId);
                    del.executeUpdate();
                }

                // Thêm mới (nếu có)
                if (theLoaiIds != null && !theLoaiIds.isEmpty()) {
                    try (PreparedStatement ins = con.prepareStatement(insertSql)) {
                        for (Integer id : theLoaiIds) {
                            ins.setInt(1, sachId);
                            ins.setInt(2, id);
                            ins.addBatch();
                        }
                        ins.executeBatch();
                    }
                }

                con.commit();
            } catch (Exception ex) {
                con.rollback();
                if (ex instanceof SQLException se) throw se;
                throw new SQLException("Lỗi cập nhật thể loại cho sách.", ex);
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    @Override
    public TheLoai insert(String tenTheLoai) throws SQLException {
        String sql = "INSERT INTO TheLoai(TenTheLoai) VALUES (?)";

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setNString(1, tenTheLoai.trim());
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    TheLoai tl = new TheLoai();
                    tl.setTheLoaiId(rs.getInt(1));
                    tl.setTenTheLoai(tenTheLoai.trim());
                    return tl;
                }
            }
        }

        throw new SQLException("Không lấy được TheLoaiID sau khi insert.");
    }

    @Override
    public void update(int id, String tenTheLoai) throws SQLException {
        String sql = "UPDATE TheLoai SET TenTheLoai = ? WHERE TheLoaiID = ?";

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setNString(1, tenTheLoai.trim());
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    @Override
    public void delete(int id) throws SQLException {
        String checkSql = "SELECT TOP 1 1 FROM Sach_TheLoai WHERE TheLoaiID = ?";
        String deleteSql = "DELETE FROM TheLoai WHERE TheLoaiID = ?";

        try (Connection con = JdbcHelper.getConnection()) {
            con.setAutoCommit(false);
            try {
                // check đang được dùng
                try (PreparedStatement check = con.prepareStatement(checkSql)) {
                    check.setInt(1, id);
                    try (ResultSet rs = check.executeQuery()) {
                        if (rs.next()) {
                            throw new IllegalStateException(
                                    "Thể loại đang được sử dụng, không thể xóa."
                            );
                        }
                    }
                }

                // xoá
                try (PreparedStatement ps = con.prepareStatement(deleteSql)) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }

                con.commit();
            } catch (Exception ex) {
                con.rollback();
                if (ex instanceof SQLException se) throw se;
                throw new SQLException("Lỗi xóa thể loại.", ex);
            } finally {
                con.setAutoCommit(true);
            }
        }
    }
}
