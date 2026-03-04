package poly.library.dao.impl;

import poly.library.dao.MuonTraDao;
import poly.library.dao.core.JdbcHelper;
import poly.library.dto.BorrowResult;
import poly.library.dto.DangMuonItem;
import poly.library.dto.FastReturnResult;
import poly.library.dto.ReturnSummary;

import java.math.BigDecimal;
import java.sql.*;
import java.sql.Date;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

public class MuonTraDaoImpl extends MuonTraDao {

    @Override
    public List<DangMuonItem> getDangMuonByDocGia(int docGiaId) {
        String sql = """
                SELECT cs.MaCuon, s.TieuDe, pm.NgayMuon, pm.HanTra
                FROM CT_PhieuMuon ct
                JOIN PhieuMuon pm ON ct.PhieuMuonID = pm.PhieuMuonID
                JOIN CuonSach cs ON ct.CuonSachID = cs.CuonSachID
                JOIN Sach s      ON cs.SachID = s.SachID
                WHERE pm.DocGiaID = ? AND ct.NgayTra IS NULL
                ORDER BY pm.NgayMuon, cs.MaCuon
                """;

        List<DangMuonItem> list = new ArrayList<>();

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, docGiaId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new DangMuonItem(
                            rs.getString("MaCuon"),
                            rs.getNString("TieuDe"),
                            rs.getDate("NgayMuon").toLocalDate(),
                            rs.getDate("HanTra").toLocalDate()
                    ));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi lấy danh sách đang mượn.", e);
        }

        return list;
    }

    @Override
    public BorrowResult borrowByMaCuon(
            int docGiaId,
            int nhanVienId,
            List<String> maCuonList,
            LocalDate ngayMuon,
            LocalDate hanTra
    ) {
        if (maCuonList == null || maCuonList.isEmpty()) {
            throw new IllegalArgumentException("Giỏ mượn trống.");
        }

        String sqlGetCuon = "SELECT CuonSachID, TrangThai FROM CuonSach WHERE MaCuon = ?";
        String sqlInsertPm = """
                INSERT INTO PhieuMuon (DocGiaID, NhanVienID, NgayMuon, HanTra,
                                       TongTienPhat, TrangThai, GhiChu)
                VALUES (?, ?, ?, ?, 0, N'DANG_MUON', NULL)
                """;
        String sqlInsertCt = """
                INSERT INTO CT_PhieuMuon (PhieuMuonID, CuonSachID, NgayTra, TienPhat, GhiChu)
                VALUES (?, ?, NULL, 0, NULL)
                """;
        String sqlUpdateCuon =
                "UPDATE CuonSach SET TrangThai = N'DANG_MUON' WHERE CuonSachID = ?";
        String sqlGetMaPhieu =
                "SELECT MaPhieu FROM PhieuMuon WHERE PhieuMuonID = ?";

        try (Connection con = JdbcHelper.getConnection()) {
            con.setAutoCommit(false);
            try {
                int phieuMuonId;
                // header phiếu mượn
                try (PreparedStatement ps = con.prepareStatement(
                        sqlInsertPm, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, docGiaId);
                    ps.setInt(2, nhanVienId);
                    ps.setDate(3, Date.valueOf(ngayMuon));
                    ps.setDate(4, Date.valueOf(hanTra));
                    ps.executeUpdate();

                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        if (!rs.next()) {
                            throw new SQLException("Không lấy được PhieuMuonID.");
                        }
                        phieuMuonId = rs.getInt(1);
                    }
                }

                // từng cuốn sách
                try (PreparedStatement psGetCuon = con.prepareStatement(sqlGetCuon);
                     PreparedStatement psCt = con.prepareStatement(sqlInsertCt);
                     PreparedStatement psUpdCuon = con.prepareStatement(sqlUpdateCuon)) {

                    for (String maCuon : maCuonList) {
                        psGetCuon.setString(1, maCuon);
                        try (ResultSet rs = psGetCuon.executeQuery()) {
                            if (!rs.next()) {
                                throw new SQLException("Không tìm thấy mã cuốn: " + maCuon);
                            }
                            int cuonId = rs.getInt("CuonSachID");
                            String trangThai = rs.getNString("TrangThai");
                            if (!"SAN_SANG".equalsIgnoreCase(trangThai)) {
                                throw new SQLException("Cuốn " + maCuon +
                                        " không ở trạng thái SAN_SANG.");
                            }

                            psCt.setInt(1, phieuMuonId);
                            psCt.setInt(2, cuonId);
                            psCt.executeUpdate();

                            psUpdCuon.setInt(1, cuonId);
                            psUpdCuon.executeUpdate();
                        }
                    }
                }

                con.commit();

                String maPhieu;
                try (PreparedStatement ps = con.prepareStatement(sqlGetMaPhieu)) {
                    ps.setInt(1, phieuMuonId);
                    try (ResultSet rs = ps.executeQuery()) {
                        maPhieu = rs.next() ? rs.getString("MaPhieu") : null;
                    }
                }

                return new BorrowResult(phieuMuonId, maPhieu, maCuonList.size());

            } catch (Exception ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi tạo phiếu mượn.", e);
        }
    }

    @Override
    public ReturnSummary returnByReader(
            int docGiaId,
            List<String> maCuonList,
            LocalDate ngayTra,
            BigDecimal tienPhatMoiNgay
    ) {
        if (maCuonList == null || maCuonList.isEmpty()) {
            return new ReturnSummary(0, BigDecimal.ZERO);
        }

        String sqlFind = """
                SELECT TOP 1 ct.CTPhieuMuonID, ct.PhieuMuonID,
                             cs.CuonSachID, pm.HanTra
                FROM CT_PhieuMuon ct
                JOIN PhieuMuon pm ON ct.PhieuMuonID = pm.PhieuMuonID
                JOIN CuonSach cs ON ct.CuonSachID = cs.CuonSachID
                WHERE cs.MaCuon = ? AND ct.NgayTra IS NULL AND pm.DocGiaID = ?
                """;

        String sqlUpdateCt = """
                UPDATE CT_PhieuMuon
                SET NgayTra = ?, TienPhat = ?
                WHERE CTPhieuMuonID = ?
                """;
        String sqlUpdateCuon =
                "UPDATE CuonSach SET TrangThai = N'SAN_SANG' WHERE CuonSachID = ?";
        String sqlUpdatePm = """
                UPDATE PhieuMuon
                SET TongTienPhat = (
                    SELECT ISNULL(SUM(TienPhat),0)
                    FROM CT_PhieuMuon WHERE PhieuMuonID = ?
                )
                WHERE PhieuMuonID = ?
                """;
        String sqlCheckAllReturned = """
                SELECT COUNT(*) FROM CT_PhieuMuon
                WHERE PhieuMuonID = ? AND NgayTra IS NULL
                """;
        String sqlSetDaTra =
                "UPDATE PhieuMuon SET TrangThai = N'DA_TRA' WHERE PhieuMuonID = ?";

        int count = 0;
        BigDecimal tongPhat = BigDecimal.ZERO;
        Set<Integer> affectedPmIds = new HashSet<>();

        try (Connection con = JdbcHelper.getConnection()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement psFind = con.prepareStatement(sqlFind);
                     PreparedStatement psCt = con.prepareStatement(sqlUpdateCt);
                     PreparedStatement psCuon = con.prepareStatement(sqlUpdateCuon);
                     PreparedStatement psPm = con.prepareStatement(sqlUpdatePm);
                     PreparedStatement psCheck = con.prepareStatement(sqlCheckAllReturned);
                     PreparedStatement psSetDaTra = con.prepareStatement(sqlSetDaTra)) {

                    for (String maCuon : maCuonList) {
                        psFind.setString(1, maCuon);
                        psFind.setInt(2, docGiaId);
                        try (ResultSet rs = psFind.executeQuery()) {
                            if (!rs.next()) {
                                continue; // cuốn không thuộc độc giả / đã trả
                            }
                            int ctId = rs.getInt("CTPhieuMuonID");
                            int pmId = rs.getInt("PhieuMuonID");
                            int cuonId = rs.getInt("CuonSachID");
                            LocalDate hanTra = rs.getDate("HanTra").toLocalDate();

                            long daysLate =
                                    Math.max(0, ChronoUnit.DAYS.between(hanTra, ngayTra));
                            BigDecimal fine =
                                    tienPhatMoiNgay.multiply(BigDecimal.valueOf(daysLate));

                            psCt.setDate(1, Date.valueOf(ngayTra));
                            psCt.setBigDecimal(2, fine);
                            psCt.setInt(3, ctId);
                            psCt.executeUpdate();

                            psCuon.setInt(1, cuonId);
                            psCuon.executeUpdate();

                            tongPhat = tongPhat.add(fine);
                            count++;
                            affectedPmIds.add(pmId);
                        }
                    }

                    for (Integer pmId : affectedPmIds) {
                        psPm.setInt(1, pmId);
                        psPm.setInt(2, pmId);
                        psPm.executeUpdate();

                        psCheck.setInt(1, pmId);
                        try (ResultSet rs = psCheck.executeQuery()) {
                            if (rs.next() && rs.getInt(1) == 0) {
                                psSetDaTra.setInt(1, pmId);
                                psSetDaTra.executeUpdate();
                            }
                        }
                    }
                }

                con.commit();
            } catch (Exception ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi trả sách.", e);
        }

        return new ReturnSummary(count, tongPhat);
    }

    @Override
    public FastReturnResult fastReturn(
            String maCuon,
            LocalDate ngayTra,
            BigDecimal tienPhatMoiNgay
    ) {
        FastReturnResult rr = new FastReturnResult();
        rr.setMaCuon(maCuon);

        String sqlFind = """
                SELECT TOP 1 ct.CTPhieuMuonID, ct.PhieuMuonID,
                             pm.DocGiaID, dg.MaDocGia, dg.HoTen,
                             cs.CuonSachID, s.TieuDe, pm.HanTra
                FROM CT_PhieuMuon ct
                JOIN PhieuMuon pm ON ct.PhieuMuonID = pm.PhieuMuonID
                JOIN DocGia dg    ON pm.DocGiaID = dg.DocGiaID
                JOIN CuonSach cs  ON ct.CuonSachID = cs.CuonSachID
                JOIN Sach s       ON cs.SachID = s.SachID
                WHERE cs.MaCuon = ? AND ct.NgayTra IS NULL
                """;

        String sqlUpdateCt = """
                UPDATE CT_PhieuMuon
                SET NgayTra = ?, TienPhat = ?
                WHERE CTPhieuMuonID = ?
                """;
        String sqlUpdateCuon =
                "UPDATE CuonSach SET TrangThai = N'SAN_SANG' WHERE CuonSachID = ?";
        String sqlUpdatePm = """
                UPDATE PhieuMuon
                SET TongTienPhat = (
                    SELECT ISNULL(SUM(TienPhat),0)
                    FROM CT_PhieuMuon WHERE PhieuMuonID = ?
                )
                WHERE PhieuMuonID = ?
                """;
        String sqlCheckAllReturned = """
                SELECT COUNT(*) FROM CT_PhieuMuon
                WHERE PhieuMuonID = ? AND NgayTra IS NULL
                """;
        String sqlSetDaTra =
                "UPDATE PhieuMuon SET TrangThai = N'DA_TRA' WHERE PhieuMuonID = ?";

        try (Connection con = JdbcHelper.getConnection()) {
            con.setAutoCommit(false);
            try {
                int ctId;
                int pmId;
                int cuonId;
                LocalDate hanTra;

                try (PreparedStatement psFind = con.prepareStatement(sqlFind)) {
                    psFind.setString(1, maCuon);
                    try (ResultSet rs = psFind.executeQuery()) {
                        if (!rs.next()) {
                            rr.setSuccess(false);
                            rr.setMessage("Không có phiếu mượn mở cho cuốn này.");
                            con.rollback();
                            return rr;
                        }
                        ctId = rs.getInt("CTPhieuMuonID");
                        pmId = rs.getInt("PhieuMuonID");
                        cuonId = rs.getInt("CuonSachID");
                        rr.setMaDocGia(rs.getString("MaDocGia"));
                        rr.setTenDocGia(rs.getNString("HoTen"));
                        rr.setTieuDe(rs.getNString("TieuDe"));
                        hanTra = rs.getDate("HanTra").toLocalDate();
                    }
                }

                long daysLate =
                        Math.max(0, ChronoUnit.DAYS.between(hanTra, ngayTra));
                BigDecimal fine =
                        tienPhatMoiNgay.multiply(BigDecimal.valueOf(daysLate));
                rr.setTienPhat(fine);

                try (PreparedStatement psCt = con.prepareStatement(sqlUpdateCt)) {
                    psCt.setDate(1, Date.valueOf(ngayTra));
                    psCt.setBigDecimal(2, fine);
                    psCt.setInt(3, ctId);
                    psCt.executeUpdate();
                }

                try (PreparedStatement psCuon = con.prepareStatement(sqlUpdateCuon)) {
                    psCuon.setInt(1, cuonId);
                    psCuon.executeUpdate();
                }

                try (PreparedStatement psPm = con.prepareStatement(sqlUpdatePm)) {
                    psPm.setInt(1, pmId);
                    psPm.setInt(2, pmId);
                    psPm.executeUpdate();
                }

                try (PreparedStatement psCheck = con.prepareStatement(sqlCheckAllReturned)) {
                    psCheck.setInt(1, pmId);
                    try (ResultSet rsCheck = psCheck.executeQuery()) {
                        if (rsCheck.next() && rsCheck.getInt(1) == 0) {
                            try (PreparedStatement psSet = con.prepareStatement(sqlSetDaTra)) {
                                psSet.setInt(1, pmId);
                                psSet.executeUpdate();
                            }
                        }
                    }
                }

                con.commit();
                rr.setSuccess(true);
                rr.setMessage("OK");
            } catch (Exception ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi trả nhanh.", e);
        }

        return rr;
    }
}
