package poly.library.dto;

/**
 * Kết quả mượn sách.
 */
public class BorrowResult {

    private final int phieuMuonId;
    private final String maPhieu;
    private final int soCuon;

    public BorrowResult(int phieuMuonId, String maPhieu, int soCuon) {
        this.phieuMuonId = phieuMuonId;
        this.maPhieu = maPhieu;
        this.soCuon = soCuon;
    }

    public int getPhieuMuonId() {
        return phieuMuonId;
    }

    public String getMaPhieu() {
        return maPhieu;
    }

    public int getSoCuon() {
        return soCuon;
    }
}
