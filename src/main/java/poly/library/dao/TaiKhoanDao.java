package poly.library.dao;

import poly.library.dao.core.BaseCrudDao;
import poly.library.domain.entity.TaiKhoan;

import java.util.Optional;

public abstract class TaiKhoanDao extends BaseCrudDao<TaiKhoan, Integer> {

    public abstract Optional<TaiKhoan> findByUsername(String username);
}
