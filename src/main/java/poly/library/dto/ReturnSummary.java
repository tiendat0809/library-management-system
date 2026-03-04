package poly.library.dto;

import java.math.BigDecimal;

/**
 * Kết quả trả sách theo độc giả.
 */
public class ReturnSummary {

    private final int soCuon;
    private final BigDecimal tongPhat;

    public ReturnSummary(int soCuon, BigDecimal tongPhat) {
        this.soCuon = soCuon;
        this.tongPhat = tongPhat;
    }

    public int getSoCuon() {
        return soCuon;
    }

    public BigDecimal getTongPhat() {
        return tongPhat;
    }
}
