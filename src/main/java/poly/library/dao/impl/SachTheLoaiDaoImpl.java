package poly.library.dao.impl;

import poly.library.dao.SachTheLoaiDao;
import poly.library.dao.core.JdbcHelper;
import poly.library.dao.core.RowMapper;
import poly.library.domain.entity.SachTheLoai;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SachTheLoaiDaoImpl extends SachTheLoaiDao {

    private final RowMapper<SachTheLoai> mapper = rs -> {
        SachTheLoai st = new SachTheLoai();
        st.setSachId(rs.getInt("SachID"));
        st.setTheLoaiId(rs.getInt("TheLoaiID"));
        return st;
    };

    // Bảng này không có cột ID riêng, nên insert trả về null
    @Override
    public Integer insert(SachTheLoai st) {
        String sql = "INSERT INTO Sach_TheLoai (SachID, TheLoaiID) VALUES (?, ?)";
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, st.getSachId());
            ps.setInt(2, st.getTheLoaiId());
            ps.executeUpdate();
            return null;
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi insert Sach_TheLoai", e);
        }
    }

    @Override
    public boolean update(SachTheLoai st) {
        // Thường không dùng update cho bảng N-N, chỉ xóa và insert lại
        throw new UnsupportedOperationException("Không hỗ trợ update Sach_TheLoai, hãy dùng deleteBySachId + insert lại");
    }

    @Override
    public boolean delete(Integer id) {
        // Không dùng được id đơn, nên không hỗ trợ
        throw new UnsupportedOperationException("Không hỗ trợ delete theo ID cho Sach_TheLoai, dùng deleteBySachId");
    }

    @Override
    public Optional<SachTheLoai> findById(Integer id) {
        // Không có ID đơn nên không hỗ trợ
        throw new UnsupportedOperationException("Không hỗ trợ findById cho Sach_TheLoai");
    }

    @Override
    public List<SachTheLoai> findAll() {
        String sql = "SELECT * FROM Sach_TheLoai";
        return selectMany(sql);
    }

    @Override
    public List<SachTheLoai> findBySachId(Integer sachId) {
        String sql = "SELECT * FROM Sach_TheLoai WHERE SachID = ?";
        return selectMany(sql, sachId);
    }

    @Override
    public void deleteBySachId(Integer sachId) {
        String sql = "DELETE FROM Sach_TheLoai WHERE SachID = ?";
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sachId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi deleteBySachId Sach_TheLoai", e);
        }
    }

    private List<SachTheLoai> selectMany(String sql, Object... args) {
        List<SachTheLoai> list = new ArrayList<>();
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapper.map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi truy vấn Sach_TheLoai", e);
        }
        return list;
    }
}
