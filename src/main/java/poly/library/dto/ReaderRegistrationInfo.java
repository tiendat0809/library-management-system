package poly.library.dto;

import java.time.LocalDate;

/**
 * Thông tin đăng ký độc giả mới.
 * Dùng chung cho UI / service / DAO.
 */
public class ReaderRegistrationInfo {

    public String hoTen;
    public LocalDate ngaySinh;
    public String email;
    public String soDienThoai;
    public String diaChi;

    public String ghiChu; // nếu cần

    public ReaderRegistrationInfo() {
    }

    public ReaderRegistrationInfo(String hoTen,
                                  LocalDate ngaySinh,
                                  String email,
                                  String soDienThoai,
                                  String diaChi,
                                  String ghiChu) {
        this.hoTen = hoTen;
        this.ngaySinh = ngaySinh;
        this.email = email;
        this.soDienThoai = soDienThoai;
        this.diaChi = diaChi;
        this.ghiChu = ghiChu;
    }
}
