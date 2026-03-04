package poly.library.dao.impl;

import poly.library.dao.SachCatalogDao;
import poly.library.dao.core.JdbcHelper;
import poly.library.domain.entity.CuonSach;
import poly.library.domain.entity.Sach;
import poly.library.domain.entity.TheLoai;
import poly.library.dto.SachInput;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SachCatalogDaoImpl implements SachCatalogDao {

    // ===================== MAP ROW -> ENTITY =====================

    private Sach mapSach(ResultSet rs) throws SQLException {
        Sach s = new Sach();
        s.setSachId(rs.getInt("SachID"));
        s.setMaSach(rs.getString("MaSach"));
        s.setTieuDe(rs.getNString("TieuDe"));
        s.setIsbn(rs.getString("ISBN"));
        s.setTacGia(rs.getNString("TacGia"));

        int nxbId = rs.getInt("NXBID");
        s.setNxbId(rs.wasNull() ? null : nxbId);

        int nam = rs.getInt("NamXuatBan");
        s.setNamXuatBan(rs.wasNull() ? null : nam);

        s.setGiaBia(rs.getBigDecimal("GiaBia"));
        s.setNgonNgu(rs.getNString("NgonNgu"));

        int soTrang = rs.getInt("SoTrang");
        s.setSoTrang(rs.wasNull() ? null : soTrang);

        s.setMoTa(rs.getNString("MoTa"));

        Timestamp ts = rs.getTimestamp("NgayTao");
        if (ts != null) {
            s.setNgayTao(ts.toLocalDateTime());
        }
        return s;
    }

    private CuonSach mapCuon(ResultSet rs) throws SQLException {
        CuonSach c = new CuonSach();
        c.setCuonSachId(rs.getInt("CuonSachID"));
        c.setMaCuon(rs.getString("MaCuon"));
        c.setSachId(rs.getInt("SachID"));
        c.setTrangThai(rs.getNString("TrangThai"));
        c.setViTri(rs.getNString("ViTri"));
        c.setGhiChu(rs.getNString("GhiChu"));
        return c;
    }

    private TheLoai mapTheLoai(ResultSet rs) throws SQLException {
        TheLoai t = new TheLoai();
        t.setTheLoaiId(rs.getInt("TheLoaiID"));
        t.setTenTheLoai(rs.getNString("TenTheLoai"));
        return t;
    }

    // ===================== SEARCH / READ =====================

    @Override
    public List<Sach> searchDauSach(String keyword) throws SQLException {
        String kw = "%" + keyword.trim() + "%";
        String sql = """
                SELECT s.*
                FROM Sach s
                WHERE s.TieuDe LIKE ? OR s.MaSach LIKE ? OR s.TacGia LIKE ?
                ORDER BY s.TieuDe
                """;

        List<Sach> list = new ArrayList<>();

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, kw);
            ps.setString(2, kw);
            ps.setString(3, kw);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapSach(rs));
                }
            }
        }

        return list;
    }

    @Override
    public List<CuonSach> findAvailableCopies(int sachId) throws SQLException {
        String sql = """
                SELECT *
                FROM CuonSach
                WHERE SachID = ? AND TrangThai = N'SAN_SANG'
                ORDER BY MaCuon
                """;

        List<CuonSach> list = new ArrayList<>();

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, sachId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapCuon(rs));
                }
            }
        }

        return list;
    }

    @Override
    public List<TheLoai> getAllTheLoai() throws SQLException {
        String sql = "SELECT TheLoaiID, TenTheLoai FROM TheLoai ORDER BY TenTheLoai";
        List<TheLoai> list = new ArrayList<>();

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapTheLoai(rs));
            }
        }

        return list;
    }

    @Override
    public List<Integer> getTheLoaiIdsBySach(int sachId) throws SQLException {
        String sql = "SELECT TheLoaiID FROM Sach_TheLoai WHERE SachID = ?";
        List<Integer> ids = new ArrayList<>();

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, sachId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt("TheLoaiID"));
                }
            }
        }

        return ids;
    }

    // ===================== PRIVATE: SACH_THELOAI =====================

    /**
     * Xoá + chèn lại quan hệ Sach_TheLoai trong cùng connection.
     */
    private void saveSachTheLoai(Connection con, int sachId, List<Integer> theLoaiIds) throws SQLException {
        try (PreparedStatement psDel = con.prepareStatement(
                "DELETE FROM Sach_TheLoai WHERE SachID = ?")) {
            psDel.setInt(1, sachId);
            psDel.executeUpdate();
        }

        if (theLoaiIds == null || theLoaiIds.isEmpty()) return;

        try (PreparedStatement psIns = con.prepareStatement(
                "INSERT INTO Sach_TheLoai (SachID, TheLoaiID) VALUES (?, ?)")) {
            for (Integer tlId : theLoaiIds) {
                psIns.setInt(1, sachId);
                psIns.setInt(2, tlId);
                psIns.addBatch();
            }
            psIns.executeBatch();
        }
    }

    // ===================== CRUD ĐẦU SÁCH ======================

    @Override
    public int createSachWithCopies(SachInput input,
                                    List<Integer> theLoaiIds) throws SQLException {

        String insertSachSql = """
                INSERT INTO Sach (TieuDe, ISBN, TacGia, NXBID, NamXuatBan,
                                  GiaBia, NgonNgu, SoTrang, MoTa)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection con = JdbcHelper.getConnection()) {
            con.setAutoCommit(false);
            int sachId;

            try {
                // 1. INSERT Sach
                try (PreparedStatement ps = con.prepareStatement(
                        insertSachSql, Statement.RETURN_GENERATED_KEYS)) {

                    ps.setNString(1, input.getTieuDe());
                    ps.setString(2, input.getIsbn());
                    ps.setNString(3, input.getTacGia());

                    if (input.getNxbId() != null) {
                        ps.setInt(4, input.getNxbId());
                    } else {
                        ps.setNull(4, Types.INTEGER);
                    }

                    if (input.getNamXuatBan() != null) {
                        ps.setInt(5, input.getNamXuatBan());
                    } else {
                        ps.setNull(5, Types.INTEGER);
                    }

                    if (input.getGiaBia() != null) {
                        ps.setBigDecimal(6, input.getGiaBia());
                    } else {
                        ps.setNull(6, Types.DECIMAL);
                    }

                    ps.setNString(7, input.getNgonNgu());

                    if (input.getSoTrang() != null) {
                        ps.setInt(8, input.getSoTrang());
                    } else {
                        ps.setNull(8, Types.INTEGER);
                    }

                    ps.setNString(9, input.getMoTa());

                    ps.executeUpdate();

                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        if (!rs.next()) {
                            throw new SQLException("Không lấy được SachID vừa insert.");
                        }
                        sachId = rs.getInt(1);
                    }
                }

                // 2. Lưu Sach_TheLoai
                saveSachTheLoai(con, sachId, theLoaiIds);

                // 3. Tạo cuốn ban đầu
                int soLuong = input.getSoLuongBanDau() != null ? input.getSoLuongBanDau() : 0;
                if (soLuong > 0) {
                    String insertCuonSql = """
                            INSERT INTO CuonSach (SachID, TrangThai, ViTri, GhiChu)
                            VALUES (?, N'SAN_SANG', ?, NULL)
                            """;
                    try (PreparedStatement ps = con.prepareStatement(insertCuonSql)) {
                        for (int i = 0; i < soLuong; i++) {
                            ps.setInt(1, sachId);
                            ps.setNString(2, input.getViTriKeDefault());
                            ps.addBatch();
                        }
                        ps.executeBatch();
                    }
                }

                con.commit();
                return sachId;

            } catch (Exception ex) {
                con.rollback();
                if (ex instanceof SQLException se) throw se;
                throw new SQLException("Lỗi tạo đầu sách mới.", ex);
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    @Override
    public void updateSachWithGenres(SachInput input,
                                     List<Integer> theLoaiIds) throws SQLException {

        String updateSql = """
                UPDATE Sach
                SET TieuDe = ?, ISBN = ?, TacGia = ?, NXBID = ?, NamXuatBan = ?,
                    GiaBia = ?, NgonNgu = ?, SoTrang = ?, MoTa = ?
                WHERE SachID = ?
                """;

        try (Connection con = JdbcHelper.getConnection()) {
            con.setAutoCommit(false);
            try {
                // 1. Update Sach
                try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                    ps.setNString(1, input.getTieuDe());
                    ps.setString(2, input.getIsbn());
                    ps.setNString(3, input.getTacGia());

                    if (input.getNxbId() != null) {
                        ps.setInt(4, input.getNxbId());
                    } else {
                        ps.setNull(4, Types.INTEGER);
                    }

                    if (input.getNamXuatBan() != null) {
                        ps.setInt(5, input.getNamXuatBan());
                    } else {
                        ps.setNull(5, Types.INTEGER);
                    }

                    if (input.getGiaBia() != null) {
                        ps.setBigDecimal(6, input.getGiaBia());
                    } else {
                        ps.setNull(6, Types.DECIMAL);
                    }

                    ps.setNString(7, input.getNgonNgu());

                    if (input.getSoTrang() != null) {
                        ps.setInt(8, input.getSoTrang());
                    } else {
                        ps.setNull(8, Types.INTEGER);
                    }

                    ps.setNString(9, input.getMoTa());
                    ps.setInt(10, input.getSachId());

                    ps.executeUpdate();
                }

                // 2. Cập nhật lại Sach_TheLoai
                saveSachTheLoai(con, input.getSachId(), theLoaiIds);

                con.commit();
            } catch (Exception ex) {
                con.rollback();
                if (ex instanceof SQLException se) throw se;
                throw new SQLException("Lỗi cập nhật đầu sách.", ex);
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    @Override
    public void deleteSach(int sachId) throws SQLException {
        String sqlCheck = "SELECT COUNT(*) FROM CuonSach WHERE SachID = ?";

        try (Connection con = JdbcHelper.getConnection()) {
            // 1. check còn cuốn không
            int count;
            try (PreparedStatement ps = con.prepareStatement(sqlCheck)) {
                ps.setInt(1, sachId);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    count = rs.getInt(1);
                }
            }
            if (count > 0) {
                throw new IllegalStateException(
                        "Không thể xoá đầu sách vì vẫn còn cuốn (CuonSach).");
            }

            con.setAutoCommit(false);
            try {
                // 2. xoá quan hệ Sach_TheLoai
                try (PreparedStatement ps = con.prepareStatement(
                        "DELETE FROM Sach_TheLoai WHERE SachID = ?")) {
                    ps.setInt(1, sachId);
                    ps.executeUpdate();
                }

                // 3. xoá đầu sách
                try (PreparedStatement ps = con.prepareStatement(
                        "DELETE FROM Sach WHERE SachID = ?")) {
                    ps.setInt(1, sachId);
                    ps.executeUpdate();
                }

                con.commit();
            } catch (Exception ex) {
                con.rollback();
                if (ex instanceof SQLException se) throw se;
                throw new SQLException("Lỗi xoá đầu sách.", ex);
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    // ===================== CUỐN SÁCH ======================

    @Override
    public void addCopies(int sachId, int soLuong, String viTriKe) throws SQLException {
        if (soLuong <= 0) return;

        String sql = """
                INSERT INTO CuonSach (SachID, TrangThai, ViTri, GhiChu)
                VALUES (?, N'SAN_SANG', ?, NULL)
                """;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            for (int i = 0; i < soLuong; i++) {
                ps.setInt(1, sachId);
                ps.setNString(2, viTriKe);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    @Override
    public void markLost(int cuonSachId, String ghiChu) throws SQLException {
        updateCuonStatus(cuonSachId, "MAT", ghiChu);
    }

    @Override
    public void markDamaged(int cuonSachId, String ghiChu) throws SQLException {
        updateCuonStatus(cuonSachId, "HU_HONG", ghiChu);
    }

    @Override
    public void moveShelf(int cuonSachId, String viTriKeMoi) throws SQLException {
        String sql = "UPDATE CuonSach SET ViTri = ? WHERE CuonSachID = ?";
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setNString(1, viTriKeMoi);
            ps.setInt(2, cuonSachId);
            ps.executeUpdate();
        }
    }

    private void updateCuonStatus(int cuonSachId, String newStatus, String ghiChu) throws SQLException {
        String sql = """
                UPDATE CuonSach
                SET TrangThai = ?, GhiChu = ?
                WHERE CuonSachID = ?
                  AND TrangThai = N'SAN_SANG'
                """;
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setNString(1, newStatus);
            ps.setNString(2, ghiChu);
            ps.setInt(3, cuonSachId);
            ps.executeUpdate();
        }
    }
}
