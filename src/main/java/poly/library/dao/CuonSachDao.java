package poly.library.dao;

import poly.library.dao.core.BaseCrudDao;
import poly.library.domain.entity.CuonSach;

import java.util.List;
import java.util.Optional;

public abstract class CuonSachDao extends BaseCrudDao<CuonSach, Integer> {

    public abstract Optional<CuonSach> findByMaCuon(String maCuon);

    public abstract List<CuonSach> findBySach(Integer sachId);

    public abstract List<CuonSach> findBySachAndStatus(Integer sachId, String trangThai);
}
