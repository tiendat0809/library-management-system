package poly.library.domain.entity;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PhieuMuon {

    private Integer phieuMuonId;   // PhieuMuonID (PK)
    private String  maPhieu;       // MaPhieu (computed: PM000001...)

    private Integer docGiaId;      // FK -> DocGia
    private Integer nhanVienId;    // FK -> NhanVien

    private LocalDate ngayMuon;
    private LocalDate hanTra;

    private BigDecimal tongTienPhat; // SUM(TienPhat) từ CT_PhieuMuon
    private String  trangThai;       // DANG_MUON / DA_TRA / ...

    private String  ghiChu;
}
