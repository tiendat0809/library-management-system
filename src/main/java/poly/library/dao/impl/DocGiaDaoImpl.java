package poly.library.dao.impl;

import poly.library.dao.DocGiaDao;
import poly.library.dao.core.JdbcHelper;
import poly.library.domain.entity.DocGia;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DocGiaDaoImpl extends DocGiaDao {

    // Map 1 dòng ResultSet -> entity DocGia
    private DocGia map(ResultSet rs) throws SQLException {
        DocGia d = new DocGia();
        d.setDocGiaId(rs.getInt("DocGiaID"));
        d.setMaDocGia(rs.getString("MaDocGia"));
        d.setHoTen(rs.getNString("HoTen"));
        d.setEmail(rs.getString("Email"));
        d.setSoDienThoai(rs.getString("SoDienThoai"));
        d.setDiaChi(rs.getNString("DiaChi"));

        Date ns = rs.getDate("NgaySinh");
        if (ns != null) d.setNgaySinh(ns.toLocalDate());

        Date ndk = rs.getDate("NgayDangKy");
        if (ndk != null) d.setNgayDangKy(ndk.toLocalDate());

        Date nhh = rs.getDate("NgayHetHan");
        if (nhh != null) d.setNgayHetHan(nhh.toLocalDate());

        d.setTrangThai(rs.getNString("TrangThai"));
        d.setGhiChu(rs.getNString("GhiChu"));

        return d;
    }

    // ========== CRUD cơ bản (tuỳ bạn đã có thì giữ nguyên) ==========

    @Override
    public Integer insert(DocGia d) {
        String sql = """
                INSERT INTO DocGia(MaDocGia, HoTen, Email, SoDienThoai, DiaChi,
                                   NgaySinh, NgayDangKy, NgayHetHan, TrangThai, GhiChu)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?);
                """;
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, d.getMaDocGia());
            ps.setNString(2, d.getHoTen());
            ps.setString(3, d.getEmail());
            ps.setString(4, d.getSoDienThoai());
            ps.setNString(5, d.getDiaChi());
            ps.setDate(6, d.getNgaySinh() == null ? null : Date.valueOf(d.getNgaySinh()));
            ps.setDate(7, d.getNgayDangKy() == null ? null : Date.valueOf(d.getNgayDangKy()));
            ps.setDate(8, d.getNgayHetHan() == null ? null : Date.valueOf(d.getNgayHetHan()));
            ps.setNString(9, d.getTrangThai());
            ps.setNString(10, d.getGhiChu());

            int affected = ps.executeUpdate();
            if (affected == 0) return null;

            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi thêm độc giả", e);
        }
    }

    @Override
    public boolean update(DocGia d) {
        String sql = """
                UPDATE DocGia
                SET MaDocGia = ?, HoTen = ?, Email = ?, SoDienThoai = ?, DiaChi = ?,
                    NgaySinh = ?, NgayDangKy = ?, NgayHetHan = ?, TrangThai = ?, GhiChu = ?
                WHERE DocGiaID = ?
                """;
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, d.getMaDocGia());
            ps.setNString(2, d.getHoTen());
            ps.setString(3, d.getEmail());
            ps.setString(4, d.getSoDienThoai());
            ps.setNString(5, d.getDiaChi());
            ps.setDate(6, d.getNgaySinh() == null ? null : Date.valueOf(d.getNgaySinh()));
            ps.setDate(7, d.getNgayDangKy() == null ? null : Date.valueOf(d.getNgayDangKy()));
            ps.setDate(8, d.getNgayHetHan() == null ? null : Date.valueOf(d.getNgayHetHan()));
            ps.setNString(9, d.getTrangThai());
            ps.setNString(10, d.getGhiChu());
            ps.setInt(11, d.getDocGiaId());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi cập nhật độc giả", e);
        }
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM DocGia WHERE DocGiaID = ?";
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi xóa độc giả", e);
        }
    }

    @Override
    public Optional<DocGia> findById(Integer id) {
        String sql = "SELECT * FROM DocGia WHERE DocGiaID = ?";

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi đọc độc giả", e);
        }
    }

    @Override
    public List<DocGia> findAll() {
        String sql = "SELECT * FROM DocGia ORDER BY NgayDangKy DESC, DocGiaID DESC";

        List<DocGia> list = new ArrayList<>();
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi đọc danh sách độc giả", e);
        }
    }

    // ========== Các hàm search đặc thù ==========

    @Override
    public List<DocGia> findByMaDocGiaLike(String keyword) {
        return searchByColumn("MaDocGia", keyword);
    }

    @Override
    public List<DocGia> findBySoDienThoaiLike(String keyword) {
        return searchByColumn("SoDienThoai", keyword);
    }

    @Override
    public List<DocGia> findByHoTenLike(String keyword) {
        return searchByColumn("HoTen", keyword);
    }

    private List<DocGia> searchByColumn(String column, String keyword) {
        String sql = """
                SELECT *
                FROM DocGia
                WHERE %s LIKE ?
                ORDER BY NgayDangKy DESC, DocGiaID DESC
                """.formatted(column);

        List<DocGia> result = new ArrayList<>();

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, "%" + keyword + "%");

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi tìm kiếm độc giả", e);
        }

        return result;
    }
}
