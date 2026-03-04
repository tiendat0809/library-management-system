package poly.library.dao.impl;

import poly.library.dao.ThamSoMuonTraDao;
import poly.library.dao.core.JdbcHelper;
import poly.library.domain.entity.ThamSoMuonTra;

import java.sql.*;
import java.time.LocalDate;

/**
 * Hiện thực ThamSoMuonTraDao bằng JDBC.
 */
public class ThamSoMuonTraDaoImpl implements ThamSoMuonTraDao {

    @Override
    public ThamSoMuonTra getCurrentConfig() throws SQLException {
        String sql = """
                SELECT TOP 1 Id, SoNgayMuonToiDa, SoSachMuonToiDa,
                       TienPhatMoiNgay, ApDungTuNgay, GhiChu
                FROM ThamSoMuonTra
                ORDER BY ApDungTuNgay DESC, Id DESC
                """;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (!rs.next()) {
                throw new IllegalStateException("Chưa cấu hình ThamSoMuonTra.");
            }

            ThamSoMuonTra ts = new ThamSoMuonTra();
            ts.setId(rs.getInt("Id"));
            ts.setSoNgayMuonToiDa(rs.getInt("SoNgayMuonToiDa"));
            ts.setSoSachMuonToiDa(rs.getInt("SoSachMuonToiDa"));
            ts.setTienPhatMoiNgay(rs.getBigDecimal("TienPhatMoiNgay"));

            Date d = rs.getDate("ApDungTuNgay");
            ts.setApDungTuNgay(d != null ? d.toLocalDate() : LocalDate.now());

            ts.setGhiChu(rs.getString("GhiChu"));

            return ts;
        }
    }
}
