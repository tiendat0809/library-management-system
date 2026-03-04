package poly.library.dao;

import poly.library.dao.core.BaseCrudDao;
import poly.library.domain.entity.DocGia;

import java.util.List;

public abstract class DocGiaDao extends BaseCrudDao<DocGia, Integer> {

    // Tìm theo mã thẻ (LIKE)
    public abstract List<DocGia> findByMaDocGiaLike(String keyword);

    // Tìm theo số điện thoại (LIKE)
    public abstract List<DocGia> findBySoDienThoaiLike(String keyword);

    // Tìm theo họ tên (LIKE)
    public abstract List<DocGia> findByHoTenLike(String keyword);
}
