package poly.library.service.impl;

import poly.library.dao.PhieuThuDao;
import poly.library.dao.impl.PhieuThuDaoImpl;
import poly.library.dto.DebtItem;
import poly.library.dto.ReceiptResult;

import java.math.BigDecimal;
import java.util.List;

public class PhieuThuService {

    private final PhieuThuDao phieuThuDao = new PhieuThuDaoImpl();

    /** Danh sách nợ phạt theo phiếu mượn của 1 độc giả. */
    public List<DebtItem> getDebtsByReader(int docGiaId) {
        return phieuThuDao.getDebtsByReader(docGiaId);
    }

    /** Thu phạt cho 1 phiếu mượn. */
    public ReceiptResult thuPhatChoPhieu(int docGiaId,
                                         int phieuMuonId,
                                         int nhanVienId,
                                         BigDecimal soTien,
                                         String ghiChuThem) {
        if (soTien == null || soTien.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Số tiền thu phải > 0.");
        }

        String ghiChu = (ghiChuThem == null || ghiChuThem.isBlank())
                ? "Thu tiền phạt phiếu mượn " + phieuMuonId
                : ghiChuThem;

        return phieuThuDao.thuPhatChoPhieu(
                docGiaId,
                phieuMuonId,
                nhanVienId,
                soTien,
                ghiChu
        );
    }

    /** Dùng cho ReaderSummary (nếu cần): tổng tiền phạt đã thu của độc giả. */
    public BigDecimal sumTienThuPhatByDocGia(int docGiaId) {
        return phieuThuDao.sumTienThuPhatByDocGia(docGiaId);
    }
}
