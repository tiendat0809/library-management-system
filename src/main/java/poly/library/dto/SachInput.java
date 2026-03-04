package poly.library.dto;

import java.math.BigDecimal;

/**
 * DTO dùng cho thêm/sửa đầu sách.
 * - Khi thêm mới: sachId = null
 * - Khi sửa: sachId != null
 */
public class SachInput {

    private Integer sachId;          // null = new
    private String tieuDe;
    private String isbn;
    private String tacGia;
    private Integer nxbId;          // có thể null
    private Integer namXuatBan;
    private BigDecimal giaBia;
    private String ngonNgu;
    private Integer soTrang;
    private String moTa;

    // cho case tạo mới: số lượng cuốn ban đầu + vị trí kệ default
    private Integer soLuongBanDau;
    private String viTriKeDefault;

    public Integer getSachId() { return sachId; }
    public void setSachId(Integer sachId) { this.sachId = sachId; }

    public String getTieuDe() { return tieuDe; }
    public void setTieuDe(String tieuDe) { this.tieuDe = tieuDe; }

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }

    public String getTacGia() { return tacGia; }
    public void setTacGia(String tacGia) { this.tacGia = tacGia; }

    public Integer getNxbId() { return nxbId; }
    public void setNxbId(Integer nxbId) { this.nxbId = nxbId; }

    public Integer getNamXuatBan() { return namXuatBan; }
    public void setNamXuatBan(Integer namXuatBan) { this.namXuatBan = namXuatBan; }

    public BigDecimal getGiaBia() { return giaBia; }
    public void setGiaBia(BigDecimal giaBia) { this.giaBia = giaBia; }

    public String getNgonNgu() { return ngonNgu; }
    public void setNgonNgu(String ngonNgu) { this.ngonNgu = ngonNgu; }

    public Integer getSoTrang() { return soTrang; }
    public void setSoTrang(Integer soTrang) { this.soTrang = soTrang; }

    public String getMoTa() { return moTa; }
    public void setMoTa(String moTa) { this.moTa = moTa; }

    public Integer getSoLuongBanDau() { return soLuongBanDau; }
    public void setSoLuongBanDau(Integer soLuongBanDau) { this.soLuongBanDau = soLuongBanDau; }

    public String getViTriKeDefault() { return viTriKeDefault; }
    public void setViTriKeDefault(String viTriKeDefault) { this.viTriKeDefault = viTriKeDefault; }
}
