package poly.library.dao;

import java.math.BigDecimal;

/**
 * DAO đặc thù cho PhieuMuon – chỉ những hàm mà service đang dùng.
 * Nếu sau này bạn muốn CRUD đầy đủ, có thể mở rộng thêm hoặc cho nó extends BaseCrudDao.
 */
public interface PhieuMuonDao {

    /**
     * Đếm số sách đang mượn (chưa trả) của 1 độc giả.
     */
    int countSachDangMuonByDocGia(int docGiaId);

    /**
     * Tổng tiền phạt (TongTienPhat) của tất cả phiếu mượn thuộc 1 độc giả.
     */
    BigDecimal sumTongTienPhatByDocGia(int docGiaId);
}
