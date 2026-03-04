package poly.library.domain.entity;

import java.time.LocalDateTime;

/**
 * Entity TaiKhoan – ánh xạ chuẩn với bảng dbo.TaiKhoan.
 *
 * Cột DB:
 *  - TaiKhoanID      INT IDENTITY PK
 *  - Username        VARCHAR(50)
 *  - MatKhau         NVARCHAR(255)
 *  - NhanVienID      INT (FK, UNIQUE)
 *  - Role            NVARCHAR(20)   (ADMIN / THUTHU)
 *  - Status          NVARCHAR(20)   (ACTIVE / LOCKED, hoặc HOAT_DONG / KHOA tùy anh map)
 *  - PhaiDoiMatKhau  BIT
 *  - CreatedAt       DATETIME
 *  - LastLoginAt     DATETIME
 *  - GhiChu          NVARCHAR(255)
 */
public class TaiKhoan {

    private Integer taiKhoanId;       // TaiKhoanID
    private String username;
    private String matKhau;

    private Integer nhanVienId;       // FK thô
    private NhanVien nhanVien;        // object NhanVien (join khi cần)

    private String role;              // ADMIN / THUTHU
    private String status;            // ACTIVE / LOCKED / HOAT_DONG / KHOA...

    private boolean phaiDoiMatKhau;

    private LocalDateTime createdAt;
    private LocalDateTime lastLoginAt;

    private String ghiChu;

    // ===================== GETTER / SETTER =====================

    public Integer getTaiKhoanId() {
        return taiKhoanId;
    }

    public void setTaiKhoanId(Integer taiKhoanId) {
        this.taiKhoanId = taiKhoanId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getMatKhau() {
        return matKhau;
    }

    public void setMatKhau(String matKhau) {
        this.matKhau = matKhau;
    }

    public Integer getNhanVienId() {
        return nhanVienId;
    }

    public void setNhanVienId(Integer nhanVienId) {
        this.nhanVienId = nhanVienId;
    }

    public NhanVien getNhanVien() {
        return nhanVien;
    }

    public void setNhanVien(NhanVien nhanVien) {
        this.nhanVien = nhanVien;
        if (nhanVien != null) {
            this.nhanVienId = nhanVien.getNhanVienId();
        }
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isPhaiDoiMatKhau() {
        return phaiDoiMatKhau;
    }

    public void setPhaiDoiMatKhau(boolean phaiDoiMatKhau) {
        this.phaiDoiMatKhau = phaiDoiMatKhau;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getLastLoginAt() {
        return lastLoginAt;
    }

    public void setLastLoginAt(LocalDateTime lastLoginAt) {
        this.lastLoginAt = lastLoginAt;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }

    // ===================== tiện ích =====================

    @Override
    public String toString() {
        return "TaiKhoan{" +
                "id=" + taiKhoanId +
                ", username='" + username + '\'' +
                ", role='" + role + '\'' +
                ", status='" + status + '\'' +
                '}';
    }
}
