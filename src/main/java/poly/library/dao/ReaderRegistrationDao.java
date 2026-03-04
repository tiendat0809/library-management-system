package poly.library.dao;

import poly.library.dto.ReaderRegistrationInfo;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;

/**
 * DAO đặc thù cho use case đăng ký độc giả + (tuỳ chọn) thu lệ phí thẻ.
 * Toàn bộ JDBC/transaction nằm ở đây.
 */
public interface ReaderRegistrationDao {

    /**
     * Tạo Độc giả mới + thẻ, KHÔNG tạo phiếu thu (cho phép nợ phí).
     *
     * @param info       thông tin độc giả
     * @param ngayBatDau ngày bắt đầu hiệu lực thẻ
     * @param ngayHetHan ngày hết hạn thẻ (đã tính ở service)
     * @return DocGiaID vừa tạo
     */
    int createReaderWithoutFee(ReaderRegistrationInfo info,
                               LocalDate ngayBatDau,
                               LocalDate ngayHetHan) throws SQLException;

    /**
     * Tạo Độc giả mới + thẻ + phiếu thu lệ phí.
     *
     * @param info       thông tin độc giả
     * @param ngayBatDau ngày bắt đầu hiệu lực thẻ
     * @param ngayHetHan ngày hết hạn thẻ
     * @param soThang    số tháng gói thẻ
     * @param soTien     tổng số tiền phải thu (đã tính ở service)
     * @param nhanVienId nhân viên hiện tại
     * @return DocGiaID vừa tạo
     */
    int createReaderWithCardAndFee(ReaderRegistrationInfo info,
                                   LocalDate ngayBatDau,
                                   LocalDate ngayHetHan,
                                   int soThang,
                                   BigDecimal soTien,
                                   int nhanVienId) throws SQLException;
}
