package poly.library.dto;

/**
 * Dòng kết quả tìm kiếm độc giả cho màn tra cứu.
 */
public class ReaderSearchResult {

    private final int id;
    private final String maDocGia;
    private final String hoTen;
    private final String soDienThoai;
    private final String trangThai;

    public ReaderSearchResult(int id,
                              String maDocGia,
                              String hoTen,
                              String soDienThoai,
                              String trangThai) {
        this.id = id;
        this.maDocGia = maDocGia;
        this.hoTen = hoTen;
        this.soDienThoai = soDienThoai;
        this.trangThai = trangThai;
    }

    public int getId() {
        return id;
    }

    public String getMaDocGia() {
        return maDocGia;
    }

    public String getHoTen() {
        return hoTen;
    }

    public String getSoDienThoai() {
        return soDienThoai;
    }

    public String getTrangThai() {
        return trangThai;
    }
}
