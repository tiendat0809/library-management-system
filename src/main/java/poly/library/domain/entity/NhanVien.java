package poly.library.domain.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entity NhanVien – ánh xạ chuẩn với bảng dbo.NhanVien.
 *
 * Cột DB (hiện tại):
 *  - NhanVienID   INT IDENTITY PK
 *  - MaNhanVien   computed: NV + 3 số
 *  - HoTen        NVARCHAR(100)
 *  - GioiTinh     NVARCHAR(10)   (NAM / NU / KHAC / NULL)
 *  - NgaySinh     DATE
 *  - SoDienThoai  VARCHAR(20)
 *  - Email        NVARCHAR(100)
 *  - DiaChi       NVARCHAR(255)
 *  - ChucVu       NVARCHAR(100)
 *  - NgayVaoLam   DATE
 *  - NgayNghiViec DATE
 *  - TrangThaiNV  NVARCHAR(20)  (DANG_LAM / TAM_NGUNG / NGHI_VIEC)
 *  - TrangThai    BIT           (1 = đang làm, 0 = nghỉ/tạm ngưng)
 *  - GhiChu       NVARCHAR(255)
 *  - NgayTao      DATETIME
 */
public class NhanVien {

    private Integer nhanVienId;       // NhanVienID
    private String maNhanVien;        // MaNhanVien (computed)

    private String hoTen;
    private String gioiTinh;          // NAM / NU / KHAC / null
    private LocalDate ngaySinh;

    private String soDienThoai;
    private String email;
    private String diaChi;

    private String chucVu;

    private LocalDate ngayVaoLam;
    private LocalDate ngayNghiViec;

    private String trangThaiNV;       // DANG_LAM / TAM_NGUNG / NGHI_VIEC
    private boolean trangThai;        // bit: true = đang làm

    private String ghiChu;

    private LocalDateTime ngayTao;

    // ===================== GETTER / SETTER =====================

    public Integer getNhanVienId() {
        return nhanVienId;
    }

    public void setNhanVienId(Integer nhanVienId) {
        this.nhanVienId = nhanVienId;
    }

    public String getMaNhanVien() {
        return maNhanVien;
    }

    public void setMaNhanVien(String maNhanVien) {
        this.maNhanVien = maNhanVien;
    }

    public String getHoTen() {
        return hoTen;
    }

    public void setHoTen(String hoTen) {
        this.hoTen = hoTen;
    }

    public String getGioiTinh() {
        return gioiTinh;
    }

    public void setGioiTinh(String gioiTinh) {
        this.gioiTinh = gioiTinh;
    }

    public LocalDate getNgaySinh() {
        return ngaySinh;
    }

    public void setNgaySinh(LocalDate ngaySinh) {
        this.ngaySinh = ngaySinh;
    }

    public String getSoDienThoai() {
        return soDienThoai;
    }

    public void setSoDienThoai(String soDienThoai) {
        this.soDienThoai = soDienThoai;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDiaChi() {
        return diaChi;
    }

    public void setDiaChi(String diaChi) {
        this.diaChi = diaChi;
    }

    public String getChucVu() {
        return chucVu;
    }

    public void setChucVu(String chucVu) {
        this.chucVu = chucVu;
    }

    public LocalDate getNgayVaoLam() {
        return ngayVaoLam;
    }

    public void setNgayVaoLam(LocalDate ngayVaoLam) {
        this.ngayVaoLam = ngayVaoLam;
    }

    public LocalDate getNgayNghiViec() {
        return ngayNghiViec;
    }

    public void setNgayNghiViec(LocalDate ngayNghiViec) {
        this.ngayNghiViec = ngayNghiViec;
    }

    public String getTrangThaiNV() {
        return trangThaiNV;
    }

    public void setTrangThaiNV(String trangThaiNV) {
        this.trangThaiNV = trangThaiNV;
    }

    public boolean isTrangThai() {
        return trangThai;
    }

    public void setTrangThai(boolean trangThai) {
        this.trangThai = trangThai;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }

    public LocalDateTime getNgayTao() {
        return ngayTao;
    }

    public void setNgayTao(LocalDateTime ngayTao) {
        this.ngayTao = ngayTao;
    }

    // ===================== tiện ích =====================

    @Override
    public String toString() {
        return "NhanVien{" +
                "id=" + nhanVienId +
                ", ma='" + maNhanVien + '\'' +
                ", hoTen='" + hoTen + '\'' +
                ", trangThaiNV='" + trangThaiNV + '\'' +
                '}';
    }
}
