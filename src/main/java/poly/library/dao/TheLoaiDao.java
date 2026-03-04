package poly.library.dao;

import poly.library.domain.entity.TheLoai;

import java.sql.SQLException;
import java.util.List;

/**
 * DAO cho bảng TheLoai và quan hệ Sach_TheLoai.
 * Toàn bộ JDBC/SQL nằm trong implementation.
 */
public interface TheLoaiDao {

    /** Lấy toàn bộ thể loại. */
    List<TheLoai> findAll() throws SQLException;

    /**
     * Lấy danh sách thể loại gắn với 1 đầu sách (SachID).
     */
    List<TheLoai> findBySachId(int sachId) throws SQLException;

    /**
     * Cập nhật quan hệ Sách - Thể loại trong bảng Sach_TheLoai
     * - Xóa hết các dòng cũ của SachID
     * - Insert lại theo danh sách theLoaiIds hiện tại
     */
    void updateGenresForBook(int sachId, List<Integer> theLoaiIds) throws SQLException;

    // CRUD cơ bản cho bảng TheLoai

    TheLoai insert(String tenTheLoai) throws SQLException;

    void update(int id, String tenTheLoai) throws SQLException;

    void delete(int id) throws SQLException;
}
