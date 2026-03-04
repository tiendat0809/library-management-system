package poly.library.dao;

import poly.library.dao.core.BaseCrudDao;
import poly.library.domain.entity.CT_PhieuMuon;

import java.util.List;

public abstract class CTPhieuMuonDao extends BaseCrudDao<CT_PhieuMuon, Integer> {

    /**
     * Tổng số cuốn đang mượn (NgayTra IS NULL) của 1 độc giả.
     */
    public abstract int countDangMuonByDocGia(Integer docGiaId);

    /**
     * Các dòng đang mượn của 1 phiếu mượn.
     */
    public abstract List<CT_PhieuMuon> findDangMuonByPhieu(Integer phieuMuonId);

    /**
     * Kiểm tra tất cả cuốn trong phiếu đã được trả hay chưa.
     */
    public abstract boolean checkAllReturned(Integer phieuMuonId);
}
