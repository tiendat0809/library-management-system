package poly.library.service.impl;

import poly.library.dao.DocGiaDao;
import poly.library.dao.ReaderRegistrationDao;
import poly.library.dao.impl.DocGiaDaoImpl;
import poly.library.dao.impl.ReaderRegistrationDaoImpl;
import poly.library.domain.entity.DocGia;
import poly.library.dto.ReaderRegistrationInfo;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Service chuyên cho module Quản lý độc giả.
 * - Không đụng JDBC, không SQL.
 * - Chỉ dùng DAO (DocGiaDao, ReaderRegistrationDao) + xử lý nghiệp vụ.
 */
public class ReaderService {

    // Có thể sau này đọc từ cấu hình / bảng ThamSo…
    private static final BigDecimal DEFAULT_MONTHLY_CARD_FEE = new BigDecimal("10000");

    private final DocGiaDao docGiaDao = new DocGiaDaoImpl();
    private final ReaderRegistrationDao registrationDao = new ReaderRegistrationDaoImpl();

    // ================== DTO & enum ==================

    public enum SearchType {
        MA_DOC_GIA,
        HO_TEN,
        SO_DIEN_THOAI
    }

    /** Dòng trong bảng danh sách độc giả. */
    public static class ReaderListItem {
        private final int docGiaId;
        private final String maDocGia;
        private final String hoTen;
        private final String soDienThoai;
        private final LocalDate ngayHetHan;
        private final String trangThai;

        public ReaderListItem(int docGiaId, String maDocGia, String hoTen,
                              String soDienThoai, LocalDate ngayHetHan, String trangThai) {
            this.docGiaId = docGiaId;
            this.maDocGia = maDocGia;
            this.hoTen = hoTen;
            this.soDienThoai = soDienThoai;
            this.ngayHetHan = ngayHetHan;
            this.trangThai = trangThai;
        }

        public int getDocGiaId() { return docGiaId; }
        public String getMaDocGia() { return maDocGia; }
        public String getHoTen() { return hoTen; }
        public String getSoDienThoai() { return soDienThoai; }
        public LocalDate getNgayHetHan() { return ngayHetHan; }
        public String getTrangThai() { return trangThai; }
    }

    /** Thông tin cá nhân để tạo/sửa độc giả (UI form). */
    public static class ReaderPersonalInfo {
        private String hoTen;
        private LocalDate ngaySinh;
        private String email;
        private String soDienThoai;
        private String diaChi;

        public String getHoTen() { return hoTen; }
        public void setHoTen(String hoTen) { this.hoTen = hoTen; }
        public LocalDate getNgaySinh() { return ngaySinh; }
        public void setNgaySinh(LocalDate ngaySinh) { this.ngaySinh = ngaySinh; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getSoDienThoai() { return soDienThoai; }
        public void setSoDienThoai(String soDienThoai) { this.soDienThoai = soDienThoai; }
        public String getDiaChi() { return diaChi; }
        public void setDiaChi(String diaChi) { this.diaChi = diaChi; }
    }

    /** Chi tiết độc giả cho panel bên phải. */
    public static class ReaderDetail {
        private final int docGiaId;
        private final String maDocGia;
        private final String hoTen;
        private final LocalDate ngaySinh;
        private final String soDienThoai;
        private final String email;
        private final String diaChi;
        private final LocalDate ngayDangKy;
        private final LocalDate ngayHetHan;
        private final String trangThai;
        private final String ghiChu;

        public ReaderDetail(int docGiaId, String maDocGia, String hoTen,
                            LocalDate ngaySinh, String soDienThoai, String email,
                            String diaChi, LocalDate ngayDangKy, LocalDate ngayHetHan,
                            String trangThai, String ghiChu) {
            this.docGiaId = docGiaId;
            this.maDocGia = maDocGia;
            this.hoTen = hoTen;
            this.ngaySinh = ngaySinh;
            this.soDienThoai = soDienThoai;
            this.email = email;
            this.diaChi = diaChi;
            this.ngayDangKy = ngayDangKy;
            this.ngayHetHan = ngayHetHan;
            this.trangThai = trangThai;
            this.ghiChu = ghiChu;
        }

        public int getDocGiaId() { return docGiaId; }
        public String getMaDocGia() { return maDocGia; }
        public String getHoTen() { return hoTen; }
        public LocalDate getNgaySinh() { return ngaySinh; }
        public String getSoDienThoai() { return soDienThoai; }
        public String getEmail() { return email; }
        public String getDiaChi() { return diaChi; }
        public LocalDate getNgayDangKy() { return ngayDangKy; }
        public LocalDate getNgayHetHan() { return ngayHetHan; }
        public String getTrangThai() { return trangThai; }
        public String getGhiChu() { return ghiChu; }
    }

    // ================== API public ==================

    public BigDecimal getCurrentCardFeePerMonth() {
        return DEFAULT_MONTHLY_CARD_FEE;
    }

    /** Lấy toàn bộ độc giả để fill bảng ban đầu. */
    public List<ReaderListItem> findAll() {
        List<DocGia> entities = docGiaDao.findAll();
        List<ReaderListItem> list = new ArrayList<>(entities.size());
        for (DocGia d : entities) {
            list.add(mapListItem(d));
        }
        return list;
    }

    /** Tìm kiếm theo kiểu + keyword. */
    public List<ReaderListItem> search(SearchType type, String keyword) {
        keyword = keyword == null ? "" : keyword.trim();
        if (keyword.isEmpty()) {
            return findAll();
        }

        List<DocGia> entities;
        switch (type) {
            case MA_DOC_GIA -> entities = docGiaDao.findByMaDocGiaLike(keyword);
            case SO_DIEN_THOAI -> entities = docGiaDao.findBySoDienThoaiLike(keyword);
            case HO_TEN -> entities = docGiaDao.findByHoTenLike(keyword);
            default -> entities = docGiaDao.findByHoTenLike(keyword);
        }

        List<ReaderListItem> list = new ArrayList<>(entities.size());
        for (DocGia d : entities) {
            list.add(mapListItem(d));
        }
        return list;
    }

    /** Chi tiết độc giả cho panel bên phải. */
    public ReaderDetail getDetail(int docGiaId) {
        DocGia d = docGiaDao.findById(docGiaId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy độc giả ID=" + docGiaId));
        return mapDetail(d);
    }

    /**
     * Tạo độc giả, tính hạn thẻ (NgayDangKy / NgayHetHan),
     * KHÔNG tạo phiếu thu phí làm thẻ.
     * @return DocGiaID mới
     */
    public int createReaderWithoutFee(ReaderPersonalInfo info,
                                      LocalDate ngayBatDau,
                                      int soThang) {
        LocalDate ngayHetHan = ngayBatDau.plusMonths(soThang);
        ReaderRegistrationInfo reg = toRegistrationInfo(info);
        try {
            return registrationDao.createReaderWithoutFee(reg, ngayBatDau, ngayHetHan);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi tạo độc giả (không thu phí).", e);
        }
    }

    /**
     * Tạo độc giả + tạo phiếu thu phí làm thẻ (LoaiThu = 'LE_PHI_THE').
     * @return DocGiaID mới
     */
    public int createReaderWithCardAndFee(ReaderPersonalInfo info,
                                          LocalDate ngayBatDau,
                                          int soThang,
                                          BigDecimal donGiaThang,
                                          int nhanVienId) {
        if (donGiaThang == null) {
            donGiaThang = DEFAULT_MONTHLY_CARD_FEE;
        }

        LocalDate ngayHetHan = ngayBatDau.plusMonths(soThang);
        BigDecimal soTien = donGiaThang.multiply(BigDecimal.valueOf(soThang));
        ReaderRegistrationInfo reg = toRegistrationInfo(info);

        try {
            return registrationDao.createReaderWithCardAndFee(
                    reg,
                    ngayBatDau,
                    ngayHetHan,
                    soThang,
                    soTien,
                    nhanVienId
            );
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi tạo độc giả & thu phí làm thẻ.", e);
        }
    }

    // ================== private helpers (mapping) ==================

    private ReaderListItem mapListItem(DocGia d) {
        return new ReaderListItem(
                d.getDocGiaId(),
                d.getMaDocGia(),
                d.getHoTen(),
                d.getSoDienThoai(),
                d.getNgayHetHan(),
                d.getTrangThai()
        );
    }

    private ReaderDetail mapDetail(DocGia d) {
        return new ReaderDetail(
                d.getDocGiaId(),
                d.getMaDocGia(),
                d.getHoTen(),
                d.getNgaySinh(),
                d.getSoDienThoai(),
                d.getEmail(),
                d.getDiaChi(),
                d.getNgayDangKy(),
                d.getNgayHetHan(),
                d.getTrangThai(),
                d.getGhiChu()
        );
    }

    private ReaderRegistrationInfo toRegistrationInfo(ReaderPersonalInfo info) {
        ReaderRegistrationInfo reg = new ReaderRegistrationInfo();
        reg.hoTen = info.getHoTen();
        reg.ngaySinh = info.getNgaySinh();
        reg.email = info.getEmail();
        reg.soDienThoai = info.getSoDienThoai();
        reg.diaChi = info.getDiaChi();
        reg.ghiChu = null; // hoặc set ghi chú mặc định nếu muốn
        return reg;
    }
}
