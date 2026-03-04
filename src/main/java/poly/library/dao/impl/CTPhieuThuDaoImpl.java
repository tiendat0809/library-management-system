package poly.library.dao.impl;

import poly.library.dao.CTPhieuThuDao;
import poly.library.dao.core.JdbcHelper;
import poly.library.dao.core.RowMapper;
import poly.library.domain.entity.CT_PhieuThu;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CTPhieuThuDaoImpl extends CTPhieuThuDao {

    private final RowMapper<CT_PhieuThu> mapper = rs -> {
        CT_PhieuThu ct = new CT_PhieuThu();
        ct.setCtPhieuThuId(rs.getInt("CTPhieuThuID"));
        ct.setPhieuThuId(rs.getInt("PhieuThuID"));
        ct.setLoaiThu(rs.getNString("LoaiThu"));
        ct.setSoTien(rs.getBigDecimal("SoTien"));

        int pmId = rs.getInt("PhieuMuonID");
        if (rs.wasNull()) ct.setPhieuMuonId(null);
        else ct.setPhieuMuonId(pmId);

        int csId = rs.getInt("CuonSachID");
        if (rs.wasNull()) ct.setCuonSachId(null);
        else ct.setCuonSachId(csId);

        ct.setGhiChu(rs.getNString("GhiChu"));
        return ct;
    };

    @Override
    public Integer insert(CT_PhieuThu ct) {
        String sql = """
            INSERT INTO CT_PhieuThu
              (PhieuThuID, LoaiThu, SoTien, PhieuMuonID, CuonSachID, GhiChu)
            VALUES (?, ?, ?, ?, ?, ?)
            """;
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, ct.getPhieuThuId());
            ps.setNString(2, ct.getLoaiThu());
            ps.setBigDecimal(3, ct.getSoTien());

            if (ct.getPhieuMuonId() == null) ps.setNull(4, Types.INTEGER);
            else ps.setInt(4, ct.getPhieuMuonId());

            if (ct.getCuonSachId() == null) ps.setNull(5, Types.INTEGER);
            else ps.setInt(5, ct.getCuonSachId());

            ps.setNString(6, ct.getGhiChu());

            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
            return null;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi insert CT_PhieuThu", e);
        }
    }

    @Override
    public boolean update(CT_PhieuThu ct) {
        String sql = """
            UPDATE CT_PhieuThu
               SET PhieuThuID = ?, LoaiThu = ?, SoTien = ?,
                   PhieuMuonID = ?, CuonSachID = ?, GhiChu = ?
             WHERE CTPhieuThuID = ?
            """;
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, ct.getPhieuThuId());
            ps.setNString(2, ct.getLoaiThu());
            ps.setBigDecimal(3, ct.getSoTien());

            if (ct.getPhieuMuonId() == null) ps.setNull(4, Types.INTEGER);
            else ps.setInt(4, ct.getPhieuMuonId());

            if (ct.getCuonSachId() == null) ps.setNull(5, Types.INTEGER);
            else ps.setInt(5, ct.getCuonSachId());

            ps.setNString(6, ct.getGhiChu());
            ps.setInt(7, ct.getCtPhieuThuId());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi update CT_PhieuThu", e);
        }
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM CT_PhieuThu WHERE CTPhieuThuID = ?";
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi delete CT_PhieuThu", e);
        }
    }

    @Override
    public Optional<CT_PhieuThu> findById(Integer id) {
        String sql = "SELECT * FROM CT_PhieuThu WHERE CTPhieuThuID = ?";
        List<CT_PhieuThu> list = selectMany(sql, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<CT_PhieuThu> findAll() {
        String sql = "SELECT * FROM CT_PhieuThu ORDER BY CTPhieuThuID DESC";
        return selectMany(sql);
    }

    private List<CT_PhieuThu> selectMany(String sql, Object... args) {
        List<CT_PhieuThu> list = new ArrayList<>();
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapper.map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi truy vấn CT_PhieuThu", e);
        }
        return list;
    }
}
