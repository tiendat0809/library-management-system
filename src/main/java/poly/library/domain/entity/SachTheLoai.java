package poly.library.domain.entity;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SachTheLoai {

    private Integer sachId;    // PK part, FK -> Sach
    private Integer theLoaiId; // PK part, FK -> TheLoai
}
