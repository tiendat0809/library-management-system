package poly.library.dto;

import poly.library.domain.entity.ThamSoMuonTra;

import java.time.LocalDate;

/**
 * Thông tin bối cảnh mượn cho 1 độc giả.
 */
public class BorrowContext {

    private final ThamSoMuonTra config;
    private final int soDangMuon;
    private final int soConDuocMuon;
    private final LocalDate ngayMuon;
    private final LocalDate hanTra;

    public BorrowContext(ThamSoMuonTra config,
                         int soDangMuon,
                         int soConDuocMuon,
                         LocalDate ngayMuon,
                         LocalDate hanTra) {
        this.config = config;
        this.soDangMuon = soDangMuon;
        this.soConDuocMuon = soConDuocMuon;
        this.ngayMuon = ngayMuon;
        this.hanTra = hanTra;
    }

    public ThamSoMuonTra getConfig() {
        return config;
    }

    public int getSoDangMuon() {
        return soDangMuon;
    }

    public int getSoConDuocMuon() {
        return soConDuocMuon;
    }

    public LocalDate getNgayMuon() {
        return ngayMuon;
    }

    public LocalDate getHanTra() {
        return hanTra;
    }
}
