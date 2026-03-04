package poly.library.dto;

import poly.library.domain.entity.DocGia;

import java.math.BigDecimal;

/**
 * Thông tin tổng hợp về 1 độc giả cho màn mượn–trả.
 */
public class ReaderSummary {

    private final DocGia docGia;
    private final int soSachDangMuon;
    private final BigDecimal tongPhatChuaThu;

    public ReaderSummary(DocGia docGia,
                         int soSachDangMuon,
                         BigDecimal tongPhatChuaThu) {
        this.docGia = docGia;
        this.soSachDangMuon = soSachDangMuon;
        this.tongPhatChuaThu = tongPhatChuaThu;
    }

    public DocGia getDocGia() {
        return docGia;
    }

    public int getSoSachDangMuon() {
        return soSachDangMuon;
    }

    public BigDecimal getTongPhatChuaThu() {
        return tongPhatChuaThu;
    }
}
