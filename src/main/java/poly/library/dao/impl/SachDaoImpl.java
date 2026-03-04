package poly.library.dao.impl;

import poly.library.dao.SachDao;
import poly.library.dao.core.JdbcHelper;
import poly.library.dao.core.RowMapper;
import poly.library.domain.entity.Sach;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SachDaoImpl extends SachDao {

    private final RowMapper<Sach> mapper = rs -> {
        Sach s = new Sach();
        s.setSachId(rs.getInt("SachID"));
        s.setMaSach(rs.getString("MaSach"));
        s.setTieuDe(rs.getNString("TieuDe"));
        s.setIsbn(rs.getString("ISBN"));
        s.setTacGia(rs.getNString("TacGia"));
        s.setNxbId(rs.getInt("NXBID"));
        if (rs.wasNull()) s.setNxbId(null);
        s.setNamXuatBan(rs.getInt("NamXuatBan"));
        if (rs.wasNull()) s.setNamXuatBan(null);
        s.setGiaBia(rs.getBigDecimal("GiaBia"));
        s.setNgonNgu(rs.getNString("NgonNgu"));
        s.setSoTrang(rs.getInt("SoTrang"));
        if (rs.wasNull()) s.setSoTrang(null);
        s.setMoTa(rs.getNString("MoTa"));
        Timestamp ts = rs.getTimestamp("NgayTao");
        s.setNgayTao(ts == null ? null : ts.toLocalDateTime());
        return s;
    };

    private Timestamp toSql(LocalDateTime dt) {
        return dt == null ? null : Timestamp.valueOf(dt);
    }

    @Override
    public Integer insert(Sach s) {
        String sql = """
            INSERT INTO Sach
              (TieuDe, ISBN, TacGia, NXBID, NamXuatBan, GiaBia, NgonNgu, SoTrang, MoTa, NgayTao)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setNString(1, s.getTieuDe());
            ps.setString(2, s.getIsbn());
            ps.setNString(3, s.getTacGia());

            if (s.getNxbId() == null) ps.setNull(4, Types.INTEGER);
            else ps.setInt(4, s.getNxbId());

            if (s.getNamXuatBan() == null) ps.setNull(5, Types.INTEGER);
            else ps.setInt(5, s.getNamXuatBan());

            ps.setBigDecimal(6, s.getGiaBia());
            ps.setNString(7, s.getNgonNgu());

            if (s.getSoTrang() == null) ps.setNull(8, Types.INTEGER);
            else ps.setInt(8, s.getSoTrang());

            ps.setNString(9, s.getMoTa());
            ps.setTimestamp(10, toSql(s.getNgayTao()));

            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
            return null;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi insert Sach", e);
        }
    }

    @Override
    public boolean update(Sach s) {
        String sql = """
            UPDATE Sach
               SET TieuDe = ?, ISBN = ?, TacGia = ?, NXBID = ?, NamXuatBan = ?,
                   GiaBia = ?, NgonNgu = ?, SoTrang = ?, MoTa = ?
             WHERE SachID = ?
            """;
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setNString(1, s.getTieuDe());
            ps.setString(2, s.getIsbn());
            ps.setNString(3, s.getTacGia());

            if (s.getNxbId() == null) ps.setNull(4, Types.INTEGER);
            else ps.setInt(4, s.getNxbId());

            if (s.getNamXuatBan() == null) ps.setNull(5, Types.INTEGER);
            else ps.setInt(5, s.getNamXuatBan());

            ps.setBigDecimal(6, s.getGiaBia());
            ps.setNString(7, s.getNgonNgu());

            if (s.getSoTrang() == null) ps.setNull(8, Types.INTEGER);
            else ps.setInt(8, s.getSoTrang());

            ps.setNString(9, s.getMoTa());
            ps.setInt(10, s.getSachId());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi update Sach", e);
        }
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM Sach WHERE SachID = ?";
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi delete Sach", e);
        }
    }

    @Override
    public Optional<Sach> findById(Integer id) {
        String sql = "SELECT * FROM Sach WHERE SachID = ?";
        List<Sach> list = selectMany(sql, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<Sach> findAll() {
        String sql = "SELECT * FROM Sach ORDER BY SachID DESC";
        return selectMany(sql);
    }

    @Override
    public List<Sach> search(String keyword) {
        String kw = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        String sql = """
            SELECT * FROM Sach
             WHERE MaSach  LIKE ?
                OR TieuDe  LIKE ?
                OR TacGia  LIKE ?
                OR ISBN    LIKE ?
            ORDER BY SachID DESC
            """;
        return selectMany(sql, kw, kw, kw, kw);
    }

    private List<Sach> selectMany(String sql, Object... args) {
        List<Sach> list = new ArrayList<>();
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapper.map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi truy vấn Sach", e);
        }
        return list;
    }
}
