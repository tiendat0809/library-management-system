package poly.library.dto;

import java.math.BigDecimal;

/**
 * 1 dòng nợ phạt theo phiếu mượn.
 */
public class DebtItem {

    private final int phieuMuonId;
    private final String maPhieu;
    private final BigDecimal tongPhat;
    private final BigDecimal daThu;
    private final BigDecimal conNo;

    public DebtItem(int phieuMuonId,
                    String maPhieu,
                    BigDecimal tongPhat,
                    BigDecimal daThu,
                    BigDecimal conNo) {
        this.phieuMuonId = phieuMuonId;
        this.maPhieu = maPhieu;
        this.tongPhat = tongPhat;
        this.daThu = daThu;
        this.conNo = conNo;
    }

    public int getPhieuMuonId() {
        return phieuMuonId;
    }

    public String getMaPhieu() {
        return maPhieu;
    }

    public BigDecimal getTongPhat() {
        return tongPhat;
    }

    public BigDecimal getDaThu() {
        return daThu;
    }

    public BigDecimal getConNo() {
        return conNo;
    }
}
