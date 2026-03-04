package poly.library.service.impl;

import poly.library.common.exception.AppException;
import poly.library.dao.impl.TaiKhoanDao;
import poly.library.domain.entity.TaiKhoan;

public class AuthService {

    private final TaiKhoanDao taiKhoanDao = new TaiKhoanDao();

    public TaiKhoan login(String username, String password) {
        if (username == null || username.isBlank()
                || password == null || password.isBlank()) {
            throw new AppException("Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu.");
        }

        TaiKhoan tk = taiKhoanDao.findByUsernameAndPassword(username, password);

        if (tk == null) {
            throw new AppException("Sai tên đăng nhập hoặc mật khẩu.");
        }

        if (!"ACTIVE".equalsIgnoreCase(tk.getStatus())) {
            throw new AppException("Tài khoản đã bị khóa, vui lòng liên hệ quản trị.");
        }

        // Cập nhật thời gian đăng nhập
        taiKhoanDao.updateLastLogin(tk.getTaiKhoanId());

        return tk;
    }
}
