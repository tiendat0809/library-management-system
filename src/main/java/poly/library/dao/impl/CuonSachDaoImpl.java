package poly.library.dao.impl;

import poly.library.dao.CuonSachDao;
import poly.library.dao.core.JdbcHelper;
import poly.library.dao.core.RowMapper;
import poly.library.domain.entity.CuonSach;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CuonSachDaoImpl extends CuonSachDao {

    private final RowMapper<CuonSach> mapper = rs -> {
        CuonSach cs = new CuonSach();
        cs.setCuonSachId(rs.getInt("CuonSachID"));
        cs.setMaCuon(rs.getString("MaCuon"));
        cs.setSachId(rs.getInt("SachID"));
        cs.setTrangThai(rs.getNString("TrangThai"));
        cs.setViTri(rs.getNString("ViTri"));
        cs.setGhiChu(rs.getNString("GhiChu"));
        return cs;
    };

    @Override
    public Integer insert(CuonSach cs) {
        String sql = """
            INSERT INTO CuonSach (SachID, TrangThai, ViTri, GhiChu)
            VALUES (?, ?, ?, ?)
            """;
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, cs.getSachId());
            ps.setNString(2, cs.getTrangThai());
            ps.setNString(3, cs.getViTri());
            ps.setNString(4, cs.getGhiChu());

            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
            return null;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi insert CuonSach", e);
        }
    }

    @Override
    public boolean update(CuonSach cs) {
        String sql = """
            UPDATE CuonSach
               SET SachID = ?, TrangThai = ?, ViTri = ?, GhiChu = ?
             WHERE CuonSachID = ?
            """;
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, cs.getSachId());
            ps.setNString(2, cs.getTrangThai());
            ps.setNString(3, cs.getViTri());
            ps.setNString(4, cs.getGhiChu());
            ps.setInt(5, cs.getCuonSachId());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi update CuonSach", e);
        }
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM CuonSach WHERE CuonSachID = ?";
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi delete CuonSach", e);
        }
    }

    @Override
    public Optional<CuonSach> findById(Integer id) {
        String sql = "SELECT * FROM CuonSach WHERE CuonSachID = ?";
        List<CuonSach> list = selectMany(sql, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<CuonSach> findAll() {
        String sql = "SELECT * FROM CuonSach ORDER BY CuonSachID DESC";
        return selectMany(sql);
    }

    @Override
    public Optional<CuonSach> findByMaCuon(String maCuon) {
        String sql = "SELECT * FROM CuonSach WHERE MaCuon = ?";
        List<CuonSach> list = selectMany(sql, maCuon);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<CuonSach> findBySach(Integer sachId) {
        String sql = "SELECT * FROM CuonSach WHERE SachID = ? ORDER BY CuonSachID";
        return selectMany(sql, sachId);
    }

    @Override
    public List<CuonSach> findBySachAndStatus(Integer sachId, String trangThai) {
        String sql = """
            SELECT * FROM CuonSach
             WHERE SachID = ? AND TrangThai = ?
             ORDER BY CuonSachID
            """;
        return selectMany(sql, sachId, trangThai);
    }

    private List<CuonSach> selectMany(String sql, Object... args) {
        List<CuonSach> list = new ArrayList<>();
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapper.map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi truy vấn CuonSach", e);
        }
        return list;
    }
}
