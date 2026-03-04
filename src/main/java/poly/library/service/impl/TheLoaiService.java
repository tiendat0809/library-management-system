package poly.library.service.impl;

import poly.library.dao.TheLoaiDao;
import poly.library.dao.impl.TheLoaiDaoImpl;
import poly.library.domain.entity.TheLoai;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Service cho module “Quản lý thể loại”.
 * - Không dùng JDBC/SQL trực tiếp.
 * - Toàn bộ truy vấn nằm ở TheLoaiDaoImpl.
 */
public class TheLoaiService {

    private final TheLoaiDao theLoaiDao = new TheLoaiDaoImpl();

    /**
     * Lấy toàn bộ thể loại (dùng cho combobox / dialog chọn thể loại, panel Quản lý thể loại)
     */
    public List<TheLoai> findAll() {
        try {
            return theLoaiDao.findAll();
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi đọc danh sách thể loại.", e);
        }
    }

    /**
     * Lấy danh sách thể loại gắn với 1 đầu sách (SachID)
     * -> dùng cho:
     *  - summary thể loại trong bảng
     *  - pre-select trong dialog multi-select
     */
    public List<TheLoai> findBySachId(int sachId) {
        try {
            return theLoaiDao.findBySachId(sachId);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi đọc thể loại của đầu sách.", e);
        }
    }

    /**
     * Cập nhật quan hệ Sách - Thể loại trong bảng Sach_TheLoai
     * - Xóa hết các dòng cũ của SachID
     * - Insert lại theo danh sách theLoaiIds hiện tại
     */
    public void updateGenresForBook(int sachId, List<Integer> theLoaiIds) {
        List<Integer> ids = (theLoaiIds != null) ? theLoaiIds : new ArrayList<>();
        try {
            theLoaiDao.updateGenresForBook(sachId, ids);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi cập nhật thể loại cho sách.", e);
        }
    }

    // =========================================================
    // CRUD cơ bản cho màn “Quản lý thể loại”
    // (bảng chỉ có TheLoaiID + TenTheLoai)
    // =========================================================

    public TheLoai insert(String tenTheLoai) {
        if (tenTheLoai == null || tenTheLoai.trim().isEmpty()) {
            throw new IllegalArgumentException("Tên thể loại không được để trống.");
        }
        try {
            return theLoaiDao.insert(tenTheLoai);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi thêm thể loại.", e);
        }
    }

    public void update(int id, String tenTheLoai) {
        if (tenTheLoai == null || tenTheLoai.trim().isEmpty()) {
            throw new IllegalArgumentException("Tên thể loại không được để trống.");
        }
        try {
            theLoaiDao.update(id, tenTheLoai);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi cập nhật thể loại.", e);
        }
    }

    public void delete(int id) {
        try {
            theLoaiDao.delete(id);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi xóa thể loại.", e);
        }
    }
}
