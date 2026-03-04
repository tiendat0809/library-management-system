package poly.library.dto;

import java.time.LocalDate;

/**
 * Dòng “đang mượn” – dùng cho bảng ở tab Đang mượn/Trả.
 */
public class DangMuonItem {

    private final String maCuon;
    private final String tieuDe;
    private final LocalDate ngayMuon;
    private final LocalDate hanTra;

    public DangMuonItem(String maCuon,
                        String tieuDe,
                        LocalDate ngayMuon,
                        LocalDate hanTra) {
        this.maCuon = maCuon;
        this.tieuDe = tieuDe;
        this.ngayMuon = ngayMuon;
        this.hanTra = hanTra;
    }

    public String getMaCuon() {
        return maCuon;
    }

    public String getTieuDe() {
        return tieuDe;
    }

    public LocalDate getNgayMuon() {
        return ngayMuon;
    }

    public LocalDate getHanTra() {
        return hanTra;
    }
}
