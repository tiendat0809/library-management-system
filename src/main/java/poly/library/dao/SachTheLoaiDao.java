package poly.library.dao;

import poly.library.dao.core.BaseCrudDao;
import poly.library.domain.entity.SachTheLoai;

import java.util.List;

/**
 * Bảng quan hệ N-N, khóa chính là (SachID, TheLoaiID)
 * nên K để Integer chỉ nhằm thỏa BaseCrudDao, khi impl có thể
 * không dùng tới delete/findById theo K, mà dùng các hàm riêng bên dưới.
 */
public abstract class SachTheLoaiDao extends BaseCrudDao<SachTheLoai, Integer> {

    public abstract List<SachTheLoai> findBySachId(Integer sachId);

    public abstract void deleteBySachId(Integer sachId);
}
