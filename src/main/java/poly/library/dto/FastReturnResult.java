package poly.library.dto;

import java.math.BigDecimal;

/**
 * Kết quả trả nhanh theo mã cuốn.
 */
public class FastReturnResult {

    private boolean success;
    private String maCuon;
    private String maDocGia;
    private String tenDocGia;
    private String tieuDe;
    private BigDecimal tienPhat = BigDecimal.ZERO;
    private String message;

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMaCuon() {
        return maCuon;
    }

    public void setMaCuon(String maCuon) {
        this.maCuon = maCuon;
    }

    public String getMaDocGia() {
        return maDocGia;
    }

    public void setMaDocGia(String maDocGia) {
        this.maDocGia = maDocGia;
    }

    public String getTenDocGia() {
        return tenDocGia;
    }

    public void setTenDocGia(String tenDocGia) {
        this.tenDocGia = tenDocGia;
    }

    public String getTieuDe() {
        return tieuDe;
    }

    public void setTieuDe(String tieuDe) {
        this.tieuDe = tieuDe;
    }

    public BigDecimal getTienPhat() {
        return tienPhat;
    }

    public void setTienPhat(BigDecimal tienPhat) {
        this.tienPhat = tienPhat;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
