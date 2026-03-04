package poly.library.dao.impl;

import poly.library.dao.CTPhieuMuonDao;
import poly.library.dao.core.JdbcHelper;
import poly.library.dao.core.RowMapper;
import poly.library.domain.entity.CT_PhieuMuon;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CTPhieuMuonDaoImpl extends CTPhieuMuonDao {

    private final RowMapper<CT_PhieuMuon> mapper = rs -> {
        CT_PhieuMuon ct = new CT_PhieuMuon();
        ct.setCtPhieuMuonId(rs.getInt("CTPhieuMuonID"));
        ct.setPhieuMuonId(rs.getInt("PhieuMuonID"));
        ct.setCuonSachId(rs.getInt("CuonSachID"));
        ct.setNgayTra(toLocal(rs.getDate("NgayTra")));
        ct.setTienPhat(rs.getBigDecimal("TienPhat"));
        ct.setGhiChu(rs.getNString("GhiChu"));
        return ct;
    };

    private LocalDate toLocal(Date d) { return d == null ? null : d.toLocalDate(); }
    private Date toSql(LocalDate d) { return d == null ? null : Date.valueOf(d); }

    @Override
    public Integer insert(CT_PhieuMuon ct) {
        String sql = """
            INSERT INTO CT_PhieuMuon
              (PhieuMuonID, CuonSachID, NgayTra, TienPhat, GhiChu)
            VALUES (?, ?, ?, ?, ?)
            """;
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, ct.getPhieuMuonId());
            ps.setInt(2, ct.getCuonSachId());
            if (ct.getNgayTra() == null) ps.setNull(3, Types.DATE);
            else ps.setDate(3, toSql(ct.getNgayTra()));
            ps.setBigDecimal(4, ct.getTienPhat());
            ps.setNString(5, ct.getGhiChu());

            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
            return null;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi insert CT_PhieuMuon", e);
        }
    }

    @Override
    public boolean update(CT_PhieuMuon ct) {
        String sql = """
            UPDATE CT_PhieuMuon
               SET PhieuMuonID = ?, CuonSachID = ?, NgayTra = ?, TienPhat = ?, GhiChu = ?
             WHERE CTPhieuMuonID = ?
            """;
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, ct.getPhieuMuonId());
            ps.setInt(2, ct.getCuonSachId());
            if (ct.getNgayTra() == null) ps.setNull(3, Types.DATE);
            else ps.setDate(3, toSql(ct.getNgayTra()));
            ps.setBigDecimal(4, ct.getTienPhat());
            ps.setNString(5, ct.getGhiChu());
            ps.setInt(6, ct.getCtPhieuMuonId());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi update CT_PhieuMuon", e);
        }
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM CT_PhieuMuon WHERE CTPhieuMuonID = ?";
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi delete CT_PhieuMuon", e);
        }
    }

    @Override
    public Optional<CT_PhieuMuon> findById(Integer id) {
        String sql = "SELECT * FROM CT_PhieuMuon WHERE CTPhieuMuonID = ?";
        List<CT_PhieuMuon> list = selectMany(sql, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<CT_PhieuMuon> findAll() {
        String sql = "SELECT * FROM CT_PhieuMuon ORDER BY CTPhieuMuonID DESC";
        return selectMany(sql);
    }

    @Override
    public int countDangMuonByDocGia(Integer docGiaId) {
        String sql = """
            SELECT COUNT(*)
            FROM CT_PhieuMuon ct
            JOIN PhieuMuon pm ON ct.PhieuMuonID = pm.PhieuMuonID
            WHERE pm.DocGiaID = ? AND ct.NgayTra IS NULL
            """;
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, docGiaId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
                return 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi countDangMuonByDocGia", e);
        }
    }

    @Override
    public List<CT_PhieuMuon> findDangMuonByPhieu(Integer phieuMuonId) {
        String sql = """
            SELECT * FROM CT_PhieuMuon
             WHERE PhieuMuonID = ? AND NgayTra IS NULL
            """;
        return selectMany(sql, phieuMuonId);
    }

    @Override
    public boolean checkAllReturned(Integer phieuMuonId) {
        String sql = """
            SELECT COUNT(*)
            FROM CT_PhieuMuon
            WHERE PhieuMuonID = ? AND NgayTra IS NULL
            """;
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, phieuMuonId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) == 0;
                return true;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi checkAllReturned", e);
        }
    }

    private List<CT_PhieuMuon> selectMany(String sql, Object... args) {
        List<CT_PhieuMuon> list = new ArrayList<>();
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapper.map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi truy vấn CT_PhieuMuon", e);
        }
        return list;
    }
}
