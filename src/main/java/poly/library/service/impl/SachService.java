package poly.library.service.impl;

import poly.library.dao.SachCatalogDao;
import poly.library.dao.core.JdbcHelper;
import poly.library.dao.impl.SachCatalogDaoImpl;
import poly.library.domain.entity.CuonSach;
import poly.library.domain.entity.Sach;
import poly.library.domain.entity.TheLoai;
import poly.library.dto.SachInput;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SachService {

    // ===================== SEARCH TYPE =====================
    public enum SearchType {
        TIEU_DE,
        TAC_GIA,
        THE_LOAI,
        MA_SACH
    }

    private final SachCatalogDao sachDao = new SachCatalogDaoImpl();

    // ===================== SEARCH CHO MƯỢN – TRẢ =====================

    /**
     * Tìm đầu sách dùng cho BorrowReturnPanel (mượn thêm).
     * Tìm theo tiêu đề / mã / tác giả đơn giản.
     */
    public List<Sach> searchDauSach(String keyword) {
        try {
            return sachDao.searchDauSach(keyword == null ? "" : keyword);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi tìm đầu sách.", e);
        }
    }

    /**
     * Lấy các cuốn SAN_SANG theo SachID (dùng cho mượn thêm).
     */
    public List<CuonSach> findAvailableCopies(int sachId) {
        try {
            return sachDao.findAvailableCopies(sachId);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi tải cuốn sẵn sàng.", e);
        }
    }

    // ===================== THE LOAI ==========================

    /**
     * Lấy toàn bộ thể loại (dùng cho combobox / JList nhiều chọn).
     */
    public List<TheLoai> getAllTheLoai() {
        try {
            return sachDao.getAllTheLoai();
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi đọc danh sách thể loại.", e);
        }
    }

    /**
     * Lấy danh sách ID thể loại cho 1 đầu sách (Sach_TheLoai).
     */
    public List<Integer> getTheLoaiIdsBySach(int sachId) {
        try {
            return sachDao.getTheLoaiIdsBySach(sachId);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi đọc thể loại của đầu sách.", e);
        }
    }

    // ===================== CRUD ĐẦU SÁCH ======================

    /**
     * Thêm mới đầu sách + N cuốn ban đầu + quan hệ thể loại.
     *
     * @param input      metadata đầu sách + soLuongBanDau, viTriKeDefault
     * @param theLoaiIds danh sách TheLoaiID được chọn
     * @return SachID vừa tạo
     */
    public int createSachWithCopies(SachInput input, List<Integer> theLoaiIds) {
        if (input.getTieuDe() == null || input.getTieuDe().isBlank()) {
            throw new IllegalArgumentException("Tiêu đề sách không được để trống.");
        }
        int soLuong = input.getSoLuongBanDau() != null ? input.getSoLuongBanDau() : 0;
        if (soLuong < 0) {
            throw new IllegalArgumentException("Số lượng ban đầu không hợp lệ.");
        }

        // đảm bảo danh sách thể loại không null
        List<Integer> safeTheLoaiIds =
                theLoaiIds != null ? theLoaiIds : new ArrayList<>();

        try {
            return sachDao.createSachWithCopies(input, safeTheLoaiIds);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi tạo đầu sách mới.", e);
        }
    }

    /**
     * Sửa thông tin đầu sách + update lại thể loại (không đụng cuốn).
     */
    public void updateSachWithGenres(SachInput input, List<Integer> theLoaiIds) {
        if (input.getSachId() == null) {
            throw new IllegalArgumentException("SachID không được null khi cập nhật.");
        }
        if (input.getTieuDe() == null || input.getTieuDe().isBlank()) {
            throw new IllegalArgumentException("Tiêu đề sách không được để trống.");
        }

        List<Integer> safeTheLoaiIds =
                theLoaiIds != null ? theLoaiIds : new ArrayList<>();

        try {
            sachDao.updateSachWithGenres(input, safeTheLoaiIds);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi cập nhật đầu sách.", e);
        }
    }

    /**
     * Xoá đầu sách (chỉ cho xoá khi không còn cuốn).
     */
    public void deleteSach(int sachId) {
        try {
            sachDao.deleteSach(sachId);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi xoá đầu sách.", e);
        }
    }

    // ===================== THÊM CUỐN MỚI =====================

    /**
     * Thêm X cuốn mới cho 1 đầu sách (sử dụng ở Tab "Cuốn sách").
     */
    public void addCopies(int sachId, int soLuong, String viTriKe) {
        if (soLuong <= 0) return;
        try {
            sachDao.addCopies(sachId, soLuong, viTriKe);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi thêm cuốn mới.", e);
        }
    }

    // ===================== QUẢN LÝ CUỐN (MẤT/HỎNG/CHUYỂN KỆ) ==========

    public void markLost(int cuonSachId, String ghiChu) {
        try {
            sachDao.markLost(cuonSachId, ghiChu);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi cập nhật trạng thái mất sách.", e);
        }
    }

    public void markDamaged(int cuonSachId, String ghiChu) {
        try {
            sachDao.markDamaged(cuonSachId, ghiChu);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi cập nhật trạng thái hư hỏng.", e);
        }
    }

    public void moveShelf(int cuonSachId, String viTriKeMoi) {
        try {
            sachDao.moveShelf(cuonSachId, viTriKeMoi);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi chuyển kệ cuốn sách.", e);
        }
    }
    // ===================== DTO CHO QUẢN LÝ SÁCH =====================

    /** 1 dòng trong bảng quản lý sách (danh sách đầu sách). */
    public static class SachListItem {
        private final Sach sach;
        private final String theLoaiSummary;
        private final int tongSoCuon;
        private final int soSanSang;
        private final int soDangMuon;

        public SachListItem(Sach sach,
                            String theLoaiSummary,
                            int tongSoCuon,
                            int soSanSang,
                            int soDangMuon) {
            this.sach = sach;
            this.theLoaiSummary = theLoaiSummary;
            this.tongSoCuon = tongSoCuon;
            this.soSanSang = soSanSang;
            this.soDangMuon = soDangMuon;
        }

        public Sach getSach()              { return sach; }
        public String getTheLoaiSummary()  { return theLoaiSummary; }
        public int getTongSoCuon()         { return tongSoCuon; }
        public int getSoSanSang()          { return soSanSang; }
        public int getSoDangMuon()         { return soDangMuon; }
    }

    /** Thống kê số cuốn của 1 đầu sách. */
    public static class CopyStats {
        private final int tong;
        private final int sanSang;
        private final int dangMuon;
        private final int matHuHong;

        public CopyStats(int tong, int sanSang, int dangMuon, int matHuHong) {
            this.tong = tong;
            this.sanSang = sanSang;
            this.dangMuon = dangMuon;
            this.matHuHong = matHuHong;
        }

        public int getTong()      { return tong; }
        public int getSanSang()   { return sanSang; }
        public int getDangMuon()  { return dangMuon; }
        public int getMatHuHong() { return matHuHong; }
    }
    /**
     * Tìm danh sách đầu sách cho màn Quản lý sách.
     *
     * @param type    kiểu tìm (TIEU_DE, TAC_GIA, THE_LOAI, MA_SACH) – có thể null = không lọc theo keyword
     * @param keyword từ khóa – null hoặc rỗng = không lọc
     */
    public List<SachListItem> searchSach(SearchType type, String keyword) {
        String kw = (keyword == null) ? "" : keyword.trim();
        boolean hasKeyword = !kw.isBlank();

        StringBuilder base = new StringBuilder("""
                SELECT
                    s.*,
                    ISNULL((
                        SELECT STRING_AGG(tl.TenTheLoai, ', ')
                        FROM Sach_TheLoai st
                        JOIN TheLoai tl ON st.TheLoaiID = tl.TheLoaiID
                        WHERE st.SachID = s.SachID
                    ), '') AS TheLoaiSummary,
                    (SELECT COUNT(*) FROM CuonSach c WHERE c.SachID = s.SachID) AS TongSoCuon,
                    (SELECT COUNT(*) FROM CuonSach c WHERE c.SachID = s.SachID AND c.TrangThai = N'SAN_SANG') AS SoSanSang,
                    (SELECT COUNT(*) FROM CuonSach c WHERE c.SachID = s.SachID AND c.TrangThai = N'DANG_MUON') AS SoDangMuon
                FROM Sach s
                """);

        String where = "";
        if (hasKeyword && type != null) {
            switch (type) {
                case TIEU_DE -> where = "WHERE s.TieuDe LIKE ?";
                case TAC_GIA -> where = "WHERE s.TacGia LIKE ?";
                case MA_SACH -> where = "WHERE s.MaSach LIKE ?";
                case THE_LOAI -> {
                    base.append("""
                            JOIN Sach_TheLoai st2 ON st2.SachID = s.SachID
                            JOIN TheLoai tl2 ON tl2.TheLoaiID = st2.TheLoaiID
                            """);
                    where = "WHERE tl2.TenTheLoai LIKE ?";
                }
            }
        }

        String sql = base + (where.isEmpty() ? "" : " " + where) + " ORDER BY s.SachID DESC";

        List<SachListItem> list = new ArrayList<>();
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            if (hasKeyword && type != null) {
                ps.setString(1, "%" + kw + "%");
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Sach sach = mapSach(rs);
                    String theLoaiSummary = rs.getNString("TheLoaiSummary");
                    int tongSoCuon = rs.getInt("TongSoCuon");
                    int soSanSang = rs.getInt("SoSanSang");
                    int soDangMuon = rs.getInt("SoDangMuon");

                    list.add(new SachListItem(
                            sach, theLoaiSummary, tongSoCuon, soSanSang, soDangMuon
                    ));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi tìm danh sách sách.", e);
        }
        return list;
    }
    /** Đọc 1 đầu sách theo SachID. */
    public Sach findById(int sachId) {
        String sql = "SELECT * FROM Sach WHERE SachID = ?";
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sachId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapSach(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi đọc đầu sách.", e);
        }
        return null;
    }
    /** Lấy toàn bộ cuốn (bản in) của 1 đầu sách. */
    public List<CuonSach> findCopiesBySach(int sachId) {
        String sql = """
                SELECT CuonSachID, MaCuon, SachID, TrangThai, ViTri, GhiChu
                FROM CuonSach
                WHERE SachID = ?
                ORDER BY CuonSachID
                """;
        List<CuonSach> list = new ArrayList<>();
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sachId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapCuon(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi đọc danh sách cuốn sách.", e);
        }
        return list;
    }
    /** Thống kê số cuốn theo trạng thái cho 1 đầu sách. */
    public CopyStats getCopyStats(int sachId) {
        String sql = """
                SELECT
                    COUNT(*) AS Tong,
                    SUM(CASE WHEN TrangThai = N'SAN_SANG' THEN 1 ELSE 0 END) AS SanSang,
                    SUM(CASE WHEN TrangThai = N'DANG_MUON' THEN 1 ELSE 0 END) AS DangMuon,
                    SUM(CASE WHEN TrangThai IN (N'MAT', N'HU_HONG') THEN 1 ELSE 0 END) AS MatHuHong
                FROM CuonSach
                WHERE SachID = ?
                """;
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sachId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int tong = rs.getInt("Tong");
                    int sanSang = rs.getInt("SanSang");
                    int dangMuon = rs.getInt("DangMuon");
                    int matHuHong = rs.getInt("MatHuHong");
                    return new CopyStats(tong, sanSang, dangMuon, matHuHong);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi đọc thống kê cuốn sách.", e);
        }
        return new CopyStats(0, 0, 0, 0);
    }
    // ===================== MAPPING HELPERS =====================

    /** Map 1 dòng ResultSet -> entity Sach. */
    private Sach mapSach(ResultSet rs) throws SQLException {
        Sach s = new Sach();

        s.setSachId(rs.getInt("SachID"));
        s.setMaSach(rs.getString("MaSach"));
        s.setTieuDe(rs.getNString("TieuDe"));
        s.setIsbn(rs.getString("ISBN"));
        s.setTacGia(rs.getNString("TacGia"));

        // NXBID, NamXuatBan, SoTrang có thể null
        Object nxbObj = rs.getObject("NXBID");
        s.setNxbId(nxbObj != null ? rs.getInt("NXBID") : null);

        Object namObj = rs.getObject("NamXuatBan");
        s.setNamXuatBan(namObj != null ? rs.getInt("NamXuatBan") : null);

        s.setGiaBia(rs.getBigDecimal("GiaBia"));
        s.setNgonNgu(rs.getNString("NgonNgu"));

        Object soTrangObj = rs.getObject("SoTrang");
        s.setSoTrang(soTrangObj != null ? rs.getInt("SoTrang") : null);

        s.setMoTa(rs.getNString("MoTa"));

        return s;
    }

    /** Map 1 dòng ResultSet -> entity CuonSach. */
    private CuonSach mapCuon(ResultSet rs) throws SQLException {
        CuonSach c = new CuonSach();

        c.setCuonSachId(rs.getInt("CuonSachID"));
        c.setMaCuon(rs.getString("MaCuon"));
        c.setSachId(rs.getInt("SachID"));
        c.setTrangThai(rs.getNString("TrangThai"));
        c.setViTri(rs.getNString("ViTri"));
        c.setGhiChu(rs.getNString("GhiChu"));

        return c;
    }

}
