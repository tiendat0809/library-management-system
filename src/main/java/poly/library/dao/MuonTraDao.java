package poly.library.dao;

import poly.library.dto.BorrowResult;
import poly.library.dto.DangMuonItem;
import poly.library.dto.FastReturnResult;
import poly.library.dto.ReturnSummary;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * DAO đặc thù cho nghiệp vụ mượn–trả (chứa toàn bộ JDBC/SQL).
 */
public abstract class MuonTraDao {

    public abstract List<DangMuonItem> getDangMuonByDocGia(int docGiaId);

    public abstract BorrowResult borrowByMaCuon(
            int docGiaId,
            int nhanVienId,
            List<String> maCuonList,
            LocalDate ngayMuon,
            LocalDate hanTra
    );

    public abstract ReturnSummary returnByReader(
            int docGiaId,
            List<String> maCuonList,
            LocalDate ngayTra,
            BigDecimal tienPhatMoiNgay
    );

    public abstract FastReturnResult fastReturn(
            String maCuon,
            LocalDate ngayTra,
            BigDecimal tienPhatMoiNgay
    );
}
