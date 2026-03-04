package poly.library.domain.entity;

import lombok.*;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocGia {

    private Integer docGiaId;      // DocGiaID (PK, identity)
    private String  maDocGia;      // MaDocGia (computed: DG0001...)

    private String  hoTen;
    private String  email;
    private String  soDienThoai;
    private String  diaChi;
    private LocalDate ngaySinh;

    private LocalDate ngayDangKy;
    private LocalDate ngayHetHan;
    private String  trangThai;     // HOAT_DONG / KHOA / HET_HAN

    private String  ghiChu;
}
