package poly.library.domain.entity;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NhaXuatBan {

    private Integer nxbId;     // NXBID (PK)
    private String  tenNXB;
    private String  diaChi;
    private String  dienThoai;
}
