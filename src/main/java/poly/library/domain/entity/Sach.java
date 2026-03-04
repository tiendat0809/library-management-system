package poly.library.domain.entity;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Sach {

    private Integer sachId;      // SachID (PK)
    private String  maSach;      // MaSach (computed: MS0001...)

    private String  tieuDe;
    private String  isbn;
    private String  tacGia;

    private Integer nxbId;       // FK -> NhaXuatBan
    private Integer namXuatBan;
    private BigDecimal giaBia;
    private String  ngonNgu;
    private Integer soTrang;

    private String  moTa;
    private LocalDateTime ngayTao;
}
