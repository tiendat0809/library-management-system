package poly.library.dao;

import poly.library.domain.entity.ThamSoMuonTra;

import java.sql.SQLException;

/**
 * DAO đặc thù cho cấu hình mượn–trả.
 * Toàn bộ truy vấn DB nằm ở implementation.
 */
public interface ThamSoMuonTraDao {

    /**
     * Lấy bản ghi ThamSoMuonTra mới nhất (áp dụng hiện tại).
     *
     * @return cấu hình hiện tại
     */
    ThamSoMuonTra getCurrentConfig() throws SQLException;
}
