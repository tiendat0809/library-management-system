package poly.library.dao;

import poly.library.domain.entity.CuonSach;
import poly.library.domain.entity.Sach;
import poly.library.domain.entity.TheLoai;
import poly.library.dto.SachInput;

import java.sql.SQLException;
import java.util.List;

/**
 * DAO đặc thù cho module quản lý đầu sách + cuốn + thể loại.
 * Toàn bộ JDBC/SQL nằm ở implementation.
 */
public interface SachCatalogDao {

    // ---- SEARCH / READ ----

    /**
     * Tìm đầu sách cho BorrowReturnPanel (mượn thêm).
     */
    List<Sach> searchDauSach(String keyword) throws SQLException;

    /**
     * Lấy các cuốn SAN_SANG theo SachID.
     */
    List<CuonSach> findAvailableCopies(int sachId) throws SQLException;

    /**
     * Lấy toàn bộ thể loại.
     */
    List<TheLoai> getAllTheLoai() throws SQLException;

    /**
     * Lấy danh sách ID thể loại của 1 đầu sách.
     */
    List<Integer> getTheLoaiIdsBySach(int sachId) throws SQLException;

    // ---- CRUD ĐẦU SÁCH + THỂ LOẠI + CUỐN ----

    /**
     * Thêm mới đầu sách + N cuốn ban đầu + quan hệ thể loại (1 transaction).
     *
     * @return SachID vừa tạo
     */
    int createSachWithCopies(SachInput input,
                             List<Integer> theLoaiIds) throws SQLException;

    /**
     * Cập nhật đầu sách + update lại thể loại (không đụng tới cuốn).
     */
    void updateSachWithGenres(SachInput input,
                              List<Integer> theLoaiIds) throws SQLException;

    /**
     * Xoá đầu sách (chỉ xoá khi không còn cuốn, kiểm tra trong DAO).
     */
    void deleteSach(int sachId) throws SQLException;

    /**
     * Thêm X cuốn mới cho 1 đầu sách.
     */
    void addCopies(int sachId, int soLuong, String viTriKe) throws SQLException;

    // ---- QUẢN LÝ TRẠNG THÁI CUỐN ----

    void markLost(int cuonSachId, String ghiChu) throws SQLException;

    void markDamaged(int cuonSachId, String ghiChu) throws SQLException;

    void moveShelf(int cuonSachId, String viTriKeMoi) throws SQLException;
}
