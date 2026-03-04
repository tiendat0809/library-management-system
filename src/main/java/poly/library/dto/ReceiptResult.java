package poly.library.dto;

import java.math.BigDecimal;

/**
 * Kết quả tạo phiếu thu.
 */
public class ReceiptResult {

    private final int phieuThuId;
    private final String maPhieuThu;
    private final BigDecimal soTien;

    public ReceiptResult(int phieuThuId,
                         String maPhieuThu,
                         BigDecimal soTien) {
        this.phieuThuId = phieuThuId;
        this.maPhieuThu = maPhieuThu;
        this.soTien = soTien;
    }

    public int getPhieuThuId() {
        return phieuThuId;
    }

    public String getMaPhieuThu() {
        return maPhieuThu;
    }

    public BigDecimal getSoTien() {
        return soTien;
    }
}
