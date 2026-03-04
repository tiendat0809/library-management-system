package poly.library.domain.entity;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PhieuThu {

    private Integer phieuThuId;   // PhieuThuID (PK)
    private String  maPhieuThu;   // MaPhieuThu (computed: PT000001...)

    private Integer docGiaId;     // FK -> DocGia
    private Integer nhanVienId;   // FK -> NhanVien

    private LocalDateTime ngayThu;
    private BigDecimal    tongTien;

    private String  ghiChu;
}
