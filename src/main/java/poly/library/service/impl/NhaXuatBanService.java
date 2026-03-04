package poly.library.service.impl;

import poly.library.dao.core.JdbcHelper;
import poly.library.domain.entity.NhaXuatBan;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class NhaXuatBanService {

    /**
     * Lấy toàn bộ nhà xuất bản (dùng cho combobox).
     */
    public List<NhaXuatBan> findAll() {
        String sql = "SELECT NXBID, TenNXB FROM NhaXuatBan ORDER BY TenNXB";
        List<NhaXuatBan> list = new ArrayList<>();

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                NhaXuatBan nxb = new NhaXuatBan();
                nxb.setNxbId(rs.getInt("NXBID"));
                nxb.setTenNXB(rs.getNString("TenNXB"));
                list.add(nxb);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi đọc danh sách nhà xuất bản.", e);
        }

        return list;
    }
}
