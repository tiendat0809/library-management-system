package poly.library.dao.impl;

import poly.library.dao.PhieuMuonDao;
import poly.library.dao.core.JdbcHelper;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Hiện thực PhieuMuonDao bằng JDBC thuần.
 */
public class PhieuMuonDaoImpl implements PhieuMuonDao {

    @Override
    public int countSachDangMuonByDocGia(int docGiaId) {
        String sql = """
                SELECT COUNT(*)
                FROM CT_PhieuMuon ct
                JOIN PhieuMuon pm ON pm.PhieuMuonID = ct.PhieuMuonID
                WHERE pm.DocGiaID = ? AND ct.NgayTra IS NULL
                """;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, docGiaId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi đếm sách đang mượn theo độc giả.", e);
        }
    }

    @Override
    public BigDecimal sumTongTienPhatByDocGia(int docGiaId) {
        String sql = """
                SELECT ISNULL(SUM(TongTienPhat), 0)
                FROM PhieuMuon
                WHERE DocGiaID = ?
                """;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, docGiaId);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return BigDecimal.ZERO;
                }
                BigDecimal val = rs.getBigDecimal(1);
                return val != null ? val : BigDecimal.ZERO;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi tính tổng tiền phạt theo độc giả.", e);
        }
    }
}
