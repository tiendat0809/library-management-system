package poly.library.service.impl;

import poly.library.dao.ThamSoMuonTraDao;
import poly.library.dao.impl.ThamSoMuonTraDaoImpl;
import poly.library.domain.entity.ThamSoMuonTra;

import java.sql.SQLException;

/**
 * Service đọc cấu hình mượn–trả.
 * - Không dùng JDBC hay SQL.
 * - Toàn bộ truy vấn nằm trong ThamSoMuonTraDao.
 */
public class ThamSoMuonTraService {

    private final ThamSoMuonTraDao thamSoDao = new ThamSoMuonTraDaoImpl();

    /**
     * Lấy bản ghi ThamSoMuonTra mới nhất (áp dụng hiện tại).
     */
    public ThamSoMuonTra getCurrentConfig() {
        try {
            return thamSoDao.getCurrentConfig();
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi khi đọc ThamSoMuonTra.", e);
        }
    }
}
