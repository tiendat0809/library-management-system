package poly.library.service.impl;

import poly.library.dao.DocGiaDao;
import poly.library.dao.PhieuMuonDao;
import poly.library.dao.PhieuThuDao;
import poly.library.dao.impl.DocGiaDaoImpl;
import poly.library.dao.impl.PhieuMuonDaoImpl;
import poly.library.dao.impl.PhieuThuDaoImpl;
import poly.library.domain.entity.DocGia;
import poly.library.dto.ReaderSearchResult;
import poly.library.dto.ReaderSummary;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Service xử lý nghiệp vụ liên quan đến Độc giả.
 * Không chứa code JDBC / SQL, chỉ gọi DAO.
 */
public class DocGiaService {

    private final DocGiaDao docGiaDao = new DocGiaDaoImpl();
    private final PhieuMuonDao phieuMuonDao = new PhieuMuonDaoImpl();
    private final PhieuThuDao phieuThuDao = new PhieuThuDaoImpl();

    /** Tìm kiếm độc giả theo trường được chọn. */
    public List<ReaderSearchResult> search(ReaderService.SearchType type, String keyword) {
        List<DocGia> readers;

        keyword = keyword == null ? "" : keyword.trim();

        switch (type) {
            case MA_DOC_GIA ->
                    readers = docGiaDao.findByMaDocGiaLike(keyword);
            case SO_DIEN_THOAI ->
                    readers = docGiaDao.findBySoDienThoaiLike(keyword);
            case HO_TEN ->
                    readers = docGiaDao.findByHoTenLike(keyword);
            default ->
                    throw new IllegalArgumentException("Unknown search type: " + type);
        }

        return readers.stream()
                .map(d -> new ReaderSearchResult(
                        d.getDocGiaId(),
                        d.getMaDocGia(),
                        d.getHoTen(),
                        d.getSoDienThoai(),
                        d.getTrangThai()
                ))
                .toList();
    }

    /** Lấy tóm tắt thông tin độc giả + số sách đang mượn + tổng nợ phạt. */
    public ReaderSummary getSummary(int docGiaId) {
        DocGia docGia = findById(docGiaId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Không tìm thấy độc giả id = " + docGiaId));

        int soSachDangMuon = phieuMuonDao.countSachDangMuonByDocGia(docGiaId);

        BigDecimal tongPhat = phieuMuonDao.sumTongTienPhatByDocGia(docGiaId);
        BigDecimal daThu = phieuThuDao.sumTienThuPhatByDocGia(docGiaId);

        if (tongPhat == null) tongPhat = BigDecimal.ZERO;
        if (daThu == null) daThu = BigDecimal.ZERO;

        BigDecimal noPhat = tongPhat.subtract(daThu);

        return new ReaderSummary(docGia, soSachDangMuon, noPhat);
    }

    /** Lấy độc giả theo id (ủy quyền cho DAO). */
    public Optional<DocGia> findById(int id) {
        return docGiaDao.findById(id);
    }

    /** Giữ wrapper cho code cũ nếu đang dùng tên này. */
    public int countSachDangMuon(int docGiaId) {
        return phieuMuonDao.countSachDangMuonByDocGia(docGiaId);
    }
}
