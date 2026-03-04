package poly.library.dao.impl;

import poly.library.dao.ReaderRegistrationDao;
import poly.library.dao.core.JdbcHelper;
import poly.library.dto.ReaderRegistrationInfo;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;

/**
 * Hiện thực use case đăng ký độc giả bằng JDBC thuần.
 * Gồm: INSERT DocGia + (tuỳ chọn) PhieuThu + CT_PhieuThu.
 */
public class ReaderRegistrationDaoImpl implements ReaderRegistrationDao {

    @Override
    public int createReaderWithoutFee(ReaderRegistrationInfo info,
                                      LocalDate ngayBatDau,
                                      LocalDate ngayHetHan) throws SQLException {

        try (Connection con = JdbcHelper.getConnection()) {
            con.setAutoCommit(false);
            try {
                int docGiaId = insertDocGia(con, info, ngayBatDau, ngayHetHan);
                con.commit();
                return docGiaId;
            } catch (Exception ex) {
                con.rollback();
                if (ex instanceof SQLException se) {
                    throw se;
                }
                throw new SQLException("Lỗi tạo độc giả (không thu phí).", ex);
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    @Override
    public int createReaderWithCardAndFee(ReaderRegistrationInfo info,
                                          LocalDate ngayBatDau,
                                          LocalDate ngayHetHan,
                                          int soThang,
                                          BigDecimal soTien,
                                          int nhanVienId) throws SQLException {

        try (Connection con = JdbcHelper.getConnection()) {
            con.setAutoCommit(false);
            try {
                // 1. DocGia
                int docGiaId = insertDocGia(con, info, ngayBatDau, ngayHetHan);

                // 2. PhieuThu
                int phieuThuId = insertPhieuThuForCardFee(
                        con,
                        docGiaId,
                        nhanVienId,
                        soTien,
                        soThang
                );

                // 3. CT_PhieuThu (LE_PHI_THE, có SoThang)
                insertCtPhieuThuForCardFee(con, phieuThuId, soTien, soThang);

                con.commit();
                return docGiaId;
            } catch (Exception ex) {
                con.rollback();
                if (ex instanceof SQLException se) {
                    throw se;
                }
                throw new SQLException("Lỗi tạo độc giả + thu lệ phí thẻ.", ex);
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    // ====================== PRIVATE HELPERS ======================

    private int insertDocGia(Connection con,
                             ReaderRegistrationInfo info,
                             LocalDate ngayBatDau,
                             LocalDate ngayHetHan) throws SQLException {

        String sql = """
                INSERT INTO DocGia (
                    HoTen, Email, SoDienThoai, DiaChi,
                    NgaySinh, NgayDangKy, NgayHetHan,
                    TrangThai, GhiChu
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, N'HOAT_DONG', ?)
                """;

        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            // HoTen, DiaChi, GhiChu thường là NVARCHAR
            ps.setNString(1, info.hoTen);
            ps.setString(2, nullable(info.email));
            ps.setString(3, nullable(info.soDienThoai));
            ps.setNString(4, nullable(info.diaChi));

            if (info.ngaySinh != null) {
                ps.setDate(5, Date.valueOf(info.ngaySinh));
            } else {
                ps.setNull(5, Types.DATE);
            }

            ps.setDate(6, Date.valueOf(ngayBatDau));
            ps.setDate(7, Date.valueOf(ngayHetHan));
            ps.setNString(8, nullable(info.ghiChu));

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1); // DocGiaID
                }
            }
        }

        throw new SQLException("Không lấy được DocGiaID sau khi INSERT.");
    }

    private int insertPhieuThuForCardFee(Connection con,
                                         int docGiaId,
                                         int nhanVienId,
                                         BigDecimal soTien,
                                         int soThang) throws SQLException {

        String ghiChu = "Thu lệ phí làm thẻ mới, gói " + soThang + " tháng";

        String sql = """
                INSERT INTO PhieuThu (
                    DocGiaID, NhanVienID, NgayThu, TongTien, GhiChu
                )
                VALUES (?, ?, GETDATE(), ?, ?)
                """;

        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, docGiaId);
            ps.setInt(2, nhanVienId);
            ps.setBigDecimal(3, soTien);
            ps.setNString(4, ghiChu);

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1); // PhieuThuID
                }
            }
        }

        throw new SQLException("Không lấy được PhieuThuID sau khi INSERT.");
    }

    private void insertCtPhieuThuForCardFee(Connection con,
                                            int phieuThuId,
                                            BigDecimal soTien,
                                            int soThang) throws SQLException {

        String ghiChu = "Lệ phí thẻ mới, gói " + soThang + " tháng";

        // BẢNG CT_PhieuThu đã có cột SoThang:
        // với LE_PHI_THE phải lưu số tháng.
        String sql = """
                INSERT INTO CT_PhieuThu (
                    PhieuThuID, LoaiThu, SoTien, SoThang, PhieuMuonID, CuonSachID, GhiChu
                )
                VALUES (?, N'LE_PHI_THE', ?, ?, NULL, NULL, ?)
                """;

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, phieuThuId);
            ps.setBigDecimal(2, soTien);
            ps.setInt(3, soThang);
            ps.setNString(4, ghiChu);
            ps.executeUpdate();
        }
    }

    private String nullable(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
