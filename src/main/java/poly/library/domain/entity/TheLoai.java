package poly.library.domain.entity;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TheLoai {

    private Integer theLoaiId;  // TheLoaiID (PK)
    private String  tenTheLoai;
}
