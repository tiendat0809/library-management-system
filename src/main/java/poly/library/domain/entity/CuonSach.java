package poly.library.domain.entity;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CuonSach {

    private Integer cuonSachId; // CuonSachID (PK)
    private String  maCuon;     // MaCuon (computed: CS000001...)
    private Integer sachId;     // FK -> Sach

    private String  trangThai;  // SAN_SANG / DANG_MUON / MAT / HU_HONG
    private String  viTri;
    private String  ghiChu;
}
