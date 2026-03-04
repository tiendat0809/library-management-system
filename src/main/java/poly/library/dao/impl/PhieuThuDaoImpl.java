package poly.library.dao.impl;

import poly.library.dao.PhieuThuDao;
import poly.library.dao.core.JdbcHelper;
import poly.library.dto.DebtItem;
import poly.library.dto.ReceiptResult;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PhieuThuDaoImpl implements PhieuThuDao {

    @Override
    public BigDecimal sumTienThuPhatByDocGia(int docGiaId) {
        String sql = """
                SELECT ISNULL(SUM(ctpt.SoTien), 0)
                FROM PhieuThu pt
                JOIN CT_PhieuThu ctpt ON pt.PhieuThuID = ctpt.PhieuThuID
                JOIN PhieuMuon pm ON pm.PhieuMuonID = ctpt.PhieuMuonID
                WHERE pt.DocGiaID = ? AND pm.DocGiaID = ?
                  AND ctpt.LoaiThu = N'PHAT_TRE_HAN'
                """;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, docGiaId);
            ps.setInt(2, docGiaId);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return BigDecimal.ZERO;
                }
                BigDecimal val = rs.getBigDecimal(1);
                return val != null ? val : BigDecimal.ZERO;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi tính tiền phạt đã thu của độc giả.", e);
        }
    }

    @Override
    public List<DebtItem> getDebtsByReader(int docGiaId) {
        String sql = """
                SELECT pm.PhieuMuonID, pm.MaPhieu, pm.TongTienPhat,
                       ISNULL(SUM(ct.SoTien),0) AS DaThu,
                       pm.TongTienPhat - ISNULL(SUM(ct.SoTien),0) AS ConNo
                FROM PhieuMuon pm
                LEFT JOIN CT_PhieuThu ct
                    ON ct.PhieuMuonID = pm.PhieuMuonID
                   AND ct.LoaiThu = N'PHAT_TRE_HAN'
                LEFT JOIN PhieuThu pt
                    ON pt.PhieuThuID = ct.PhieuThuID
                WHERE pm.DocGiaID = ?
                GROUP BY pm.PhieuMuonID, pm.MaPhieu, pm.TongTienPhat
                HAVING pm.TongTienPhat - ISNULL(SUM(ct.SoTien),0) > 0
                ORDER BY pm.PhieuMuonID
                """;

        List<DebtItem> list = new ArrayList<>();

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, docGiaId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new DebtItem(
                            rs.getInt("PhieuMuonID"),
                            rs.getString("MaPhieu"),
                            rs.getBigDecimal("TongTienPhat"),
                            rs.getBigDecimal("DaThu"),
                            rs.getBigDecimal("ConNo")
                    ));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi lấy nợ phạt độc giả.", e);
        }

        return list;
    }

    @Override
    public ReceiptResult thuPhatChoPhieu(int docGiaId,
                                         int phieuMuonId,
                                         int nhanVienId,
                                         BigDecimal soTien,
                                         String ghiChu) {
        String sqlInsertPhieuThu = """
                INSERT INTO PhieuThu (DocGiaID, NhanVienID, NgayThu, TongTien, GhiChu)
                VALUES (?, ?, GETDATE(), ?, ?)
                """;

        // SoThang = NULL vì đây là PHAT_TRE_HAN
        String sqlInsertCt = """
                INSERT INTO CT_PhieuThu
                    (PhieuThuID, LoaiThu, SoTien, SoThang, PhieuMuonID, CuonSachID, GhiChu)
                VALUES (?, N'PHAT_TRE_HAN', ?, NULL, ?, NULL, ?)
                """;

        String sqlGetMa = "SELECT MaPhieuThu FROM PhieuThu WHERE PhieuThuID = ?";

        try (Connection con = JdbcHelper.getConnection()) {
            con.setAutoCommit(false);
            try {
                int phieuThuId;

                // header phiếu thu
                try (PreparedStatement ps = con.prepareStatement(
                        sqlInsertPhieuThu, Statement.RETURN_GENERATED_KEYS)) {

                    ps.setInt(1, docGiaId);
                    ps.setInt(2, nhanVienId);
                    ps.setBigDecimal(3, soTien);
                    ps.setNString(4, ghiChu);
                    ps.executeUpdate();

                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        if (!rs.next()) {
                            throw new SQLException("Không lấy được PhieuThuID.");
                        }
                        phieuThuId = rs.getInt(1);
                    }
                }

                // chi tiết phiếu thu
                try (PreparedStatement ps = con.prepareStatement(sqlInsertCt)) {
                    ps.setInt(1, phieuThuId);
                    ps.setBigDecimal(2, soTien);
                    ps.setInt(3, phieuMuonId);
                    ps.setNString(4, ghiChu);
                    ps.executeUpdate();
                }

                // lấy mã phiếu thu
                String maPhieuThu = null;
                try (PreparedStatement ps = con.prepareStatement(sqlGetMa)) {
                    ps.setInt(1, phieuThuId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            maPhieuThu = rs.getString("MaPhieuThu");
                        }
                    }
                }

                con.commit();
                return new ReceiptResult(phieuThuId, maPhieuThu, soTien);

            } catch (Exception ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi tạo phiếu thu tiền phạt.", e);
        }
    }
}
