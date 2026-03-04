package poly.library.dao;

import poly.library.dao.core.BaseCrudDao;
import poly.library.domain.entity.Sach;

import java.util.List;

public abstract class SachDao extends BaseCrudDao<Sach, Integer> {

    /**
     * Tìm sách theo tiêu đề / tác giả / ISBN...
     */
    public abstract List<Sach> search(String keyword);
}
