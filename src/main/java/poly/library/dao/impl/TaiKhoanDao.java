package poly.library.dao.impl;

import poly.library.dao.core.JdbcHelper;
import poly.library.domain.entity.NhanVien;
import poly.library.domain.entity.TaiKhoan;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;

public class TaiKhoanDao {

    private static final String SQL_LOGIN = """
        SELECT
            tk.TaiKhoanID,
            tk.Username,
            tk.MatKhau,
            tk.Role,
            tk.Status,
            tk.CreatedAt,
            tk.LastLoginAt,
            nv.NhanVienID,
            nv.MaNhanVien,
            nv.HoTen,
            nv.Email,
            nv.SoDienThoai,
            nv.ChucVu
        FROM TaiKhoan tk
        JOIN NhanVien nv ON tk.NhanVienID = nv.NhanVienID
        WHERE tk.Username = ? AND tk.MatKhau = ?
        """;

    private static final String SQL_UPDATE_LAST_LOGIN =
            "UPDATE TaiKhoan SET LastLoginAt = GETDATE() WHERE TaiKhoanID = ?";

    public TaiKhoan findByUsernameAndPassword(String username, String matKhau) {
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_LOGIN)) {

            ps.setString(1, username);
            ps.setString(2, matKhau);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    TaiKhoan tk = new TaiKhoan();
                    tk.setTaiKhoanId(rs.getInt("TaiKhoanID"));
                    tk.setUsername(rs.getString("Username"));
                    tk.setMatKhau(rs.getString("MatKhau"));
                    tk.setRole(rs.getString("Role"));
                    tk.setStatus(rs.getString("Status"));

                    Timestamp created = rs.getTimestamp("CreatedAt");
                    if (created != null) {
                        tk.setCreatedAt(created.toLocalDateTime());
                    }
                    Timestamp lastLogin = rs.getTimestamp("LastLoginAt");
                    if (lastLogin != null) {
                        tk.setLastLoginAt(lastLogin.toLocalDateTime());
                    }

                    // Map NhanVien
                    NhanVien nv = new NhanVien();
                    nv.setNhanVienId(rs.getInt("NhanVienID"));
                    nv.setMaNhanVien(rs.getString("MaNhanVien"));
                    nv.setHoTen(rs.getString("HoTen"));
                    nv.setEmail(rs.getString("Email"));
                    nv.setSoDienThoai(rs.getString("SoDienThoai"));
                    nv.setChucVu(rs.getString("ChucVu"));

                    tk.setNhanVien(nv);

                    return tk;
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return null; // không tìm thấy hoặc lỗi
    }

    public void updateLastLogin(int taiKhoanId) {
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_UPDATE_LAST_LOGIN)) {

            ps.setInt(1, taiKhoanId);
            ps.executeUpdate();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
