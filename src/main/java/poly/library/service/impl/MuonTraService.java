package poly.library.service.impl;

import poly.library.dao.MuonTraDao;
import poly.library.dao.impl.MuonTraDaoImpl;
import poly.library.domain.entity.ThamSoMuonTra;
import poly.library.dto.BorrowContext;
import poly.library.dto.BorrowResult;
import poly.library.dto.DangMuonItem;
import poly.library.dto.FastReturnResult;
import poly.library.dto.ReturnSummary;

import java.time.LocalDate;
import java.util.List;

/**
 * Service nghiệp vụ mượn–trả:
 * - Lấy tham số cấu hình, kiểm tra điều kiện nghiệp vụ
 * - Gọi MuonTraDao để thao tác DB
 */
public class MuonTraService {

    private final ThamSoMuonTraService thamSoService = new ThamSoMuonTraService();
    private final DocGiaService docGiaService = new DocGiaService();
    private final MuonTraDao muonTraDao = new MuonTraDaoImpl();

    /** Bối cảnh mượn cho 1 độc giả (đang mượn bao nhiêu, còn được mượn bao nhiêu, hạn trả...). */
    public BorrowContext getBorrowContext(int docGiaId) {
        ThamSoMuonTra cfg = thamSoService.getCurrentConfig();
        int soDangMuon = docGiaService.countSachDangMuon(docGiaId);
        int soConDuoc = Math.max(0, cfg.getSoSachMuonToiDa() - soDangMuon);
        LocalDate today = LocalDate.now();
        LocalDate hanTra = today.plusDays(cfg.getSoNgayMuonToiDa());

        return new BorrowContext(cfg, soDangMuon, soConDuoc, today, hanTra);
    }

    /** Danh sách sách đang mượn của độc giả. */
    public List<DangMuonItem> getDangMuonByDocGia(int docGiaId) {
        return muonTraDao.getDangMuonByDocGia(docGiaId);
    }

    /** Mượn sách theo danh sách mã cuốn. */
    public BorrowResult borrowByMaCuon(int docGiaId,
                                       int nhanVienId,
                                       List<String> maCuonList) {
        if (maCuonList == null || maCuonList.isEmpty()) {
            throw new IllegalArgumentException("Giỏ mượn trống.");
        }

        ThamSoMuonTra cfg = thamSoService.getCurrentConfig();
        int soDangMuon = docGiaService.countSachDangMuon(docGiaId);
        if (soDangMuon + maCuonList.size() > cfg.getSoSachMuonToiDa()) {
            throw new IllegalStateException("Vượt quá số sách tối đa cho phép.");
        }

        LocalDate ngayMuon = LocalDate.now();
        LocalDate hanTra = ngayMuon.plusDays(cfg.getSoNgayMuonToiDa());

        return muonTraDao.borrowByMaCuon(docGiaId, nhanVienId, maCuonList, ngayMuon, hanTra);
    }

    /** Trả sách theo độc giả + danh sách mã cuốn. */
    public ReturnSummary returnByReader(int docGiaId,
                                        List<String> maCuonList,
                                        LocalDate ngayTra) {
        ThamSoMuonTra cfg = thamSoService.getCurrentConfig();
        return muonTraDao.returnByReader(docGiaId, maCuonList, ngayTra, cfg.getTienPhatMoiNgay());
    }

    /** Trả nhanh theo mã cuốn. */
    public FastReturnResult fastReturn(String maCuon, LocalDate ngayTra) {
        ThamSoMuonTra cfg = thamSoService.getCurrentConfig();
        return muonTraDao.fastReturn(maCuon, ngayTra, cfg.getTienPhatMoiNgay());
    }
}
