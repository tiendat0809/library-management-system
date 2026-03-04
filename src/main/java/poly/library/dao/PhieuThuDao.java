package poly.library.dao;

import poly.library.dto.DebtItem;
import poly.library.dto.ReceiptResult;

import java.math.BigDecimal;
import java.util.List;

public interface PhieuThuDao {

    /**
     * Tổng tiền phạt đã thu cho 1 độc giả (dùng trong ReaderSummary).
     */
    BigDecimal sumTienThuPhatByDocGia(int docGiaId);

    /**
     * Danh sách nợ phạt theo từng phiếu mượn của 1 độc giả.
     */
    List<DebtItem> getDebtsByReader(int docGiaId);

    /**
     * Tạo phiếu thu tiền phạt cho 1 phiếu mượn.
     * @param ghiChu: đã xử lý default ở service, dao chỉ ghi đúng vào DB.
     */
    ReceiptResult thuPhatChoPhieu(int docGiaId,
                                  int phieuMuonId,
                                  int nhanVienId,
                                  BigDecimal soTien,
                                  String ghiChu);
}
