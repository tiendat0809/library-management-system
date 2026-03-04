package poly.library.domain.entity;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ThamSoMuonTra {

    private Integer id;                 // Id (PK)
    private Integer soNgayMuonToiDa;    // SoNgayMuonToiDa
    private Integer soSachMuonToiDa;    // SoSachMuonToiDa
    private BigDecimal tienPhatMoiNgay;// TienPhatMoiNgay
    private LocalDate apDungTuNgay;     // ApDungTuNgay
    private String ghiChu;
}
