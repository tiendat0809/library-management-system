package poly.library.domain.entity;

import lombok.*;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CT_PhieuThu {

    private Integer ctPhieuThuId; // CTPhieuThuID (PK)
    private Integer phieuThuId;   // FK -> PhieuThu

    private String  loaiThu;      // PHAT_TRE_HAN / LAM_MAT_SACH / HU_HONG_SACH / LE_PHI_THE / KHAC
    private BigDecimal soTien;

    private Integer phieuMuonId;  // FK -> PhieuMuon (nullable)
    private Integer cuonSachId;   // FK -> CuonSach (nullable)

    private String  ghiChu;
}
