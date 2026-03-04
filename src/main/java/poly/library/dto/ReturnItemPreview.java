package poly.library.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class ReturnItemPreview {

    private Integer ctPhieuMuonId;
    private Integer cuonSachId;
    private String  maCuon;

    private LocalDate hanTra;
    private LocalDate ngayTra;

    private long      soNgayTre;
    private BigDecimal tienPhat;
}
