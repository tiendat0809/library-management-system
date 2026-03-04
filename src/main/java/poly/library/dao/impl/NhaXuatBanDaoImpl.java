package poly.library.dao.impl;

import poly.library.dao.NhaXuatBanDao;
import poly.library.dao.core.JdbcHelper;
import poly.library.dao.core.RowMapper;
import poly.library.domain.entity.NhaXuatBan;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class NhaXuatBanDaoImpl extends NhaXuatBanDao {

    private final RowMapper<NhaXuatBan> mapper = rs -> {
        NhaXuatBan nxb = new NhaXuatBan();
        nxb.setNxbId(rs.getInt("NXBID"));
        nxb.setTenNXB(rs.getNString("TenNXB"));
        nxb.setDiaChi(rs.getNString("DiaChi"));
        nxb.setDienThoai(rs.getString("DienThoai"));
        return nxb;
    };

    @Override
    public Integer insert(NhaXuatBan nxb) {
        String sql = "INSERT INTO NhaXuatBan (TenNXB, DiaChi, DienThoai) VALUES (?, ?, ?)";
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setNString(1, nxb.getTenNXB());
            ps.setNString(2, nxb.getDiaChi());
            ps.setString(3, nxb.getDienThoai());

            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
            return null;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi insert NhaXuatBan", e);
        }
    }

    @Override
    public boolean update(NhaXuatBan nxb) {
        String sql = """
            UPDATE NhaXuatBan
               SET TenNXB = ?, DiaChi = ?, DienThoai = ?
             WHERE NXBID = ?
            """;
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setNString(1, nxb.getTenNXB());
            ps.setNString(2, nxb.getDiaChi());
            ps.setString(3, nxb.getDienThoai());
            ps.setInt(4, nxb.getNxbId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi update NhaXuatBan", e);
        }
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM NhaXuatBan WHERE NXBID = ?";
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi delete NhaXuatBan", e);
        }
    }

    @Override
    public Optional<NhaXuatBan> findById(Integer id) {
        String sql = "SELECT * FROM NhaXuatBan WHERE NXBID = ?";
        List<NhaXuatBan> list = selectMany(sql, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<NhaXuatBan> findAll() {
        String sql = "SELECT * FROM NhaXuatBan ORDER BY NXBID";
        return selectMany(sql);
    }

    private List<NhaXuatBan> selectMany(String sql, Object... args) {
        List<NhaXuatBan> list = new ArrayList<>();
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapper.map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi truy vấn NhaXuatBan", e);
        }
        return list;
    }
}
