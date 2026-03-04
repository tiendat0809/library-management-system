package poly.library.service.impl;

import poly.library.common.exception.AuthContext;   // hoặc package AuthContext bạn đang dùng
import poly.library.dao.ReaderRegistrationDao;
import poly.library.dao.impl.ReaderRegistrationDaoImpl;
import poly.library.dto.ReaderRegistrationInfo;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;

/**
 * Service xử lý use case đăng ký Độc giả mới + (tuỳ chọn) thu lệ phí thẻ.
 *
 * - KHÔNG dùng JDBC/SQL.
 * - Chỉ:
 *   + Tính toán nghiệp vụ (ngày hết hạn, số tiền).
 *   + Lấy NhanVienID hiện tại từ AuthContext.
 *   + Gọi ReaderRegistrationDao (DAO đảm nhiệm transaction + truy vấn).
 */
public class ReaderRegistrationService {

    private final ReaderRegistrationDao registrationDao = new ReaderRegistrationDaoImpl();

    /**
     * Tạo Độc giả mới + thẻ, KHÔNG tạo phiếu thu (cho phép nợ phí).
     *
     * @return DocGiaID vừa tạo
     */
    public int createReaderWithoutFee(ReaderRegistrationInfo info,
                                      LocalDate ngayBatDau,
                                      int soThang) throws SQLException {

        LocalDate ngayHetHan = ngayBatDau.plusMonths(soThang);
        return registrationDao.createReaderWithoutFee(info, ngayBatDau, ngayHetHan);
    }

    /**
     * Tạo Độc giả mới + thẻ + phiếu thu lệ phí.
     *
     * @return DocGiaID vừa tạo
     */
    public int createReaderWithCardAndFee(ReaderRegistrationInfo info,
                                          LocalDate ngayBatDau,
                                          int soThang,
                                          BigDecimal donGiaThang) throws SQLException {

        LocalDate ngayHetHan = ngayBatDau.plusMonths(soThang);
        BigDecimal soTien = donGiaThang.multiply(BigDecimal.valueOf(soThang));

        int nhanVienId = resolveCurrentNhanVienId();

        return registrationDao.createReaderWithCardAndFee(
                info,
                ngayBatDau,
                ngayHetHan,
                soThang,
                soTien,
                nhanVienId
        );
    }

    // ====================== PRIVATE HELPERS ======================

    private int resolveCurrentNhanVienId() {
        if (!AuthContext.isLoggedIn()
                || AuthContext.getCurrentAccount() == null
                || AuthContext.getCurrentAccount().getNhanVien() == null
                || AuthContext.getCurrentAccount().getNhanVien().getNhanVienId() == null) {
            throw new IllegalStateException(
                    "Chưa đăng nhập hoặc không có NhanVienID trong AuthContext."
            );
        }
        return AuthContext.getCurrentAccount().getNhanVien().getNhanVienId();
    }
}
