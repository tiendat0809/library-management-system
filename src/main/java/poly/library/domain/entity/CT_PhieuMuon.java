    package poly.library.domain.entity;

    import lombok.*;
    import java.math.BigDecimal;
    import java.time.LocalDate;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public class CT_PhieuMuon {

        private Integer ctPhieuMuonId; // CTPhieuMuonID (PK)
        private Integer phieuMuonId;   // FK -> PhieuMuon
        private Integer cuonSachId;    // FK -> CuonSach

        private LocalDate ngayTra;     // NULL = chưa trả
        private BigDecimal tienPhat;   // tiền phạt cuốn này
        private String  ghiChu;
    }
