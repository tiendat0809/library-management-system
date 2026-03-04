package poly.library.service.impl;

import poly.library.dao.core.JdbcHelper;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Service cho module Admin – Quản lý thẻ độc giả.
 * Toàn bộ truy vấn DB nằm ở đây.
 */
public class AdminCardService {

    // ================ ENUM ================

    public enum CardStatusFilter {
        ALL,
        HOAT_DONG,
        HET_HAN,
        KHOA
    }

    public enum CardDateRange {
        NONE,
        LAST_7_DAYS,
        LAST_30_DAYS,
        THIS_YEAR
    }

    public enum ReportRange {
        LAST_30_DAYS,
        THIS_YEAR,
        ALL
    }

    // ================ DTO ================

    /** Thống kê dashboard. */
    public static class CardStats {
        private final int total;
        private final int active;
        private final int expired;
        private final int locked;

        public CardStats(int total, int active, int expired, int locked) {
            this.total = total;
            this.active = active;
            this.expired = expired;
            this.locked = locked;
        }

        public int getTotal()   { return total; }
        public int getActive()  { return active; }
        public int getExpired() { return expired; }
        public int getLocked()  { return locked; }
    }

    /** 1 dòng trong bảng danh sách thẻ (DocGia). */
    public static class CardItem {
        private final int docGiaId;
        private final String maDocGia;
        private final String hoTen;
        private final String soDienThoai;
        private final LocalDate ngayDangKy;
        private final LocalDate ngayHetHan;
        private final String trangThai;
        private final Integer daysLeft;

        public CardItem(int docGiaId,
                        String maDocGia,
                        String hoTen,
                        String soDienThoai,
                        LocalDate ngayDangKy,
                        LocalDate ngayHetHan,
                        String trangThai,
                        Integer daysLeft) {
            this.docGiaId = docGiaId;
            this.maDocGia = maDocGia;
            this.hoTen = hoTen;
            this.soDienThoai = soDienThoai;
            this.ngayDangKy = ngayDangKy;
            this.ngayHetHan = ngayHetHan;
            this.trangThai = trangThai;
            this.daysLeft = daysLeft;
        }

        public int getDocGiaId()         { return docGiaId; }
        public String getMaDocGia()      { return maDocGia; }
        public String getHoTen()         { return hoTen; }
        public String getSoDienThoai()   { return soDienThoai; }
        public LocalDate getNgayDangKy() { return ngayDangKy; }
        public LocalDate getNgayHetHan() { return ngayHetHan; }
        public String getTrangThai()     { return trangThai; }
        public Integer getDaysLeft()     { return daysLeft; }
    }

    /** 1 dòng cấu hình phí thẻ (ThamSoThuPhi). */
    public static class FeeConfigItem {
        private final int id;
        private final String loaiThu;
        private final BigDecimal donGia;
        private final boolean tinhTheoThang;
        private final LocalDate apDungTuNgay;
        private final String trangThai;
        private final String ghiChu;

        public FeeConfigItem(int id,
                             String loaiThu,
                             BigDecimal donGia,
                             boolean tinhTheoThang,
                             LocalDate apDungTuNgay,
                             String trangThai,
                             String ghiChu) {
            this.id = id;
            this.loaiThu = loaiThu;
            this.donGia = donGia;
            this.tinhTheoThang = tinhTheoThang;
            this.apDungTuNgay = apDungTuNgay;
            this.trangThai = trangThai;
            this.ghiChu = ghiChu;
        }

        public int getId()                 { return id; }
        public String getLoaiThu()         { return loaiThu; }
        public BigDecimal getDonGia()      { return donGia; }
        public boolean isTinhTheoThang()   { return tinhTheoThang; }
        public LocalDate getApDungTuNgay() { return apDungTuNgay; }
        public String getTrangThai()       { return trangThai; }
        public String getGhiChu()          { return ghiChu; }
    }

    /** 1 dòng báo cáo lệ phí thẻ. */
    public static class CardReportRow {
        private final LocalDateTime ngayThu;
        private final String maPhieuThu;
        private final String maDocGia;
        private final String hoTen;
        private final String loaiThu;
        private final Integer soThang;
        private final BigDecimal soTien;

        public CardReportRow(LocalDateTime ngayThu,
                             String maPhieuThu,
                             String maDocGia,
                             String hoTen,
                             String loaiThu,
                             Integer soThang,
                             BigDecimal soTien) {
            this.ngayThu = ngayThu;
            this.maPhieuThu = maPhieuThu;
            this.maDocGia = maDocGia;
            this.hoTen = hoTen;
            this.loaiThu = loaiThu;
            this.soThang = soThang;
            this.soTien = soTien;
        }

        public LocalDateTime getNgayThu() { return ngayThu; }
        public String getMaPhieuThu()     { return maPhieuThu; }
        public String getMaDocGia()       { return maDocGia; }
        public String getHoTen()          { return hoTen; }
        public String getLoaiThu()        { return loaiThu; }
        public Integer getSoThang()       { return soThang; }
        public BigDecimal getSoTien()     { return soTien; }
    }

    /** Kết quả delete nhiều độc giả. */
    public static class DeleteResult {
        private final int successCount;
        private final int failCount;

        public DeleteResult(int successCount, int failCount) {
            this.successCount = successCount;
            this.failCount = failCount;
        }

        public int getSuccessCount() { return successCount; }
        public int getFailCount()    { return failCount; }
    }

    /** Kết quả load báo cáo: danh sách + tổng tiền. */
    public static class CardReportResult {
        private final List<CardReportRow> rows;
        private final BigDecimal total;

        public CardReportResult(List<CardReportRow> rows, BigDecimal total) {
            this.rows = rows;
            this.total = total;
        }

        public List<CardReportRow> getRows() { return rows; }
        public BigDecimal getTotal()         { return total; }
    }

    // =========================================================
    // DASHBOARD
    // =========================================================

    public CardStats getCardStats() throws SQLException {
        int total = 0;
        int active = 0;
        int expired = 0;
        int locked = 0;

        String sql = """
                SELECT TrangThai, COUNT(*) AS SoLuong
                FROM DocGia
                GROUP BY TrangThai
                """;

        try (Connection con = JdbcHelper.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                String status = rs.getNString("TrangThai");
                int count = rs.getInt("SoLuong");
                total += count;

                if ("HOAT_DONG".equalsIgnoreCase(status))      active  += count;
                else if ("HET_HAN".equalsIgnoreCase(status))   expired += count;
                else if ("KHOA".equalsIgnoreCase(status))      locked  += count;
            }
        }

        return new CardStats(total, active, expired, locked);
    }

    // =========================================================
    // CARD LIST
    // =========================================================

    public List<CardItem> findCards(CardStatusFilter statusFilter,
                                    CardDateRange dateRange) throws SQLException {

        DefaultValues dv = buildDateRange(dateRange);

        StringBuilder sb = new StringBuilder();
        sb.append("""
                SELECT DocGiaID, MaDocGia, HoTen, SoDienThoai,
                       NgayDangKy, NgayHetHan, TrangThai
                FROM DocGia
                WHERE 1=1
                """);

        List<Object> params = new ArrayList<>();

        if (statusFilter != null && statusFilter != CardStatusFilter.ALL) {
            sb.append(" AND TrangThai = ? ");
            String dbStatus = switch (statusFilter) {
                case HOAT_DONG -> "HOAT_DONG";
                case HET_HAN   -> "HET_HAN";
                case KHOA      -> "KHOA";
                default        -> null;
            };
            params.add(dbStatus);
        }

        if (dv.fromDate != null && dv.toDate != null) {
            sb.append(" AND NgayDangKy >= ? AND NgayDangKy < ? ");
            params.add(Date.valueOf(dv.fromDate));
            params.add(Date.valueOf(dv.toDate));
        }

        sb.append(" ORDER BY DocGiaID DESC");

        List<CardItem> result = new ArrayList<>();
        LocalDate today = LocalDate.now();

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sb.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("DocGiaID");
                    String ma = rs.getString("MaDocGia");
                    String hoTen = rs.getNString("HoTen");
                    String sdt = rs.getString("SoDienThoai");
                    Date ngayDK = rs.getDate("NgayDangKy");
                    Date ngayHH = rs.getDate("NgayHetHan");
                    String trangThai = rs.getNString("TrangThai");

                    LocalDate dDK = ngayDK != null ? ngayDK.toLocalDate() : null;
                    LocalDate dHH = ngayHH != null ? ngayHH.toLocalDate() : null;

                    Integer daysLeft = null;
                    if (dHH != null) {
                        daysLeft = (int) (dHH.toEpochDay() - today.toEpochDay());
                    }

                    result.add(new CardItem(
                            id, ma, hoTen, sdt,
                            dDK, dHH, trangThai, daysLeft
                    ));
                }
            }
        }

        return result;
    }

    private static class DefaultValues {
        LocalDate fromDate;
        LocalDate toDate;
    }

    private DefaultValues buildDateRange(CardDateRange range) {
        DefaultValues dv = new DefaultValues();
        LocalDate today = LocalDate.now();

        if (range == null || range == CardDateRange.NONE) {
            return dv;
        }

        switch (range) {
            case LAST_7_DAYS -> {
                dv.fromDate = today.minusDays(7);
                dv.toDate = today.plusDays(1);
            }
            case LAST_30_DAYS -> {
                dv.fromDate = today.minusDays(30);
                dv.toDate = today.plusDays(1);
            }
            case THIS_YEAR -> {
                LocalDate first = Year.now().atDay(1);
                LocalDate firstNextYear = Year.now().plusYears(1).atDay(1);
                dv.fromDate = first;
                dv.toDate = firstNextYear;
            }
            default -> {
            }
        }
        return dv;
    }

    // =========================================================
    // LOCK / UNLOCK / DELETE DOCGIA
    // =========================================================

    public void lockCard(int docGiaId) throws SQLException {
        updateTrangThaiDocGia(docGiaId, "KHOA");
    }

    public void unlockCard(int docGiaId) throws SQLException {
        updateTrangThaiDocGia(docGiaId, "HOAT_DONG");
    }

    public void lockCards(int[] ids) throws SQLException {
        for (int id : ids) {
            lockCard(id);
        }
    }

    public void unlockCards(int[] ids) throws SQLException {
        for (int id : ids) {
            unlockCard(id);
        }
    }

    private void updateTrangThaiDocGia(int docGiaId, String newStatus) throws SQLException {
        String sql = "UPDATE DocGia SET TrangThai = ? WHERE DocGiaID = ?";
        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setNString(1, newStatus);
            ps.setInt(2, docGiaId);
            ps.executeUpdate();
        }
    }

    public DeleteResult deleteReaders(int[] ids) throws SQLException {
        if (ids == null || ids.length == 0) {
            return new DeleteResult(0, 0);
        }

        String sql = "DELETE FROM DocGia WHERE DocGiaID = ?";
        int success = 0;
        int fail = 0;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            for (int id : ids) {
                try {
                    ps.setInt(1, id);
                    int affected = ps.executeUpdate();
                    if (affected > 0) success++;
                    else fail++;
                } catch (SQLException exRow) {
                    fail++;
                }
            }
        }

        return new DeleteResult(success, fail);
    }

    // =========================================================
    // FEE CONFIG (ThamSoThuPhi)
    // =========================================================

    public List<FeeConfigItem> getFeeConfigs() throws SQLException {
        String sql = """
                SELECT Id, LoaiThu, DonGia, TinhTheoThang, ApDungTuNgay, TrangThai, GhiChu
                FROM ThamSoThuPhi
                ORDER BY LoaiThu, ApDungTuNgay DESC
                """;

        List<FeeConfigItem> list = new ArrayList<>();

        try (Connection con = JdbcHelper.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                int id = rs.getInt("Id");
                String loaiThu = rs.getNString("LoaiThu");
                BigDecimal donGia = rs.getBigDecimal("DonGia");
                boolean theoThang = rs.getBoolean("TinhTheoThang");
                Date apDung = rs.getDate("ApDungTuNgay");
                String trangThai = rs.getNString("TrangThai");
                String ghiChu = rs.getNString("GhiChu");

                LocalDate apDungDate = apDung != null ? apDung.toLocalDate() : null;

                list.add(new FeeConfigItem(
                        id, loaiThu, donGia, theoThang, apDungDate, trangThai, ghiChu
                ));
            }
        }

        return list;
    }

    // =========================================================
    // CARD FEE REPORT
    // =========================================================

    public CardReportResult getCardFeeReport(ReportRange range) throws SQLException {
        LocalDateTime from;
        LocalDateTime to;
        LocalDate today = LocalDate.now();

        if (range == null || range == ReportRange.LAST_30_DAYS) {
            from = today.minusDays(30).atStartOfDay();
            to = today.plusDays(1).atStartOfDay();
        } else if (range == ReportRange.THIS_YEAR) {
            LocalDate first = Year.now().atDay(1);
            LocalDate firstNextYear = Year.now().plusYears(1).atDay(1);
            from = first.atStartOfDay();
            to = firstNextYear.atStartOfDay();
        } else {
            from = LocalDate.of(2000, 1, 1).atStartOfDay();
            to = LocalDate.of(2100, 1, 1).atStartOfDay();
        }

        String sql = """
                SELECT pt.NgayThu,
                       pt.MaPhieuThu,
                       dg.MaDocGia,
                       dg.HoTen,
                       ct.LoaiThu,
                       ct.SoThang,
                       ct.SoTien
                FROM PhieuThu pt
                JOIN CT_PhieuThu ct ON pt.PhieuThuID = ct.PhieuThuID
                JOIN DocGia dg ON pt.DocGiaID = dg.DocGiaID
                WHERE pt.NgayThu >= ? AND pt.NgayThu < ?
                  AND ct.LoaiThu IN (N'LE_PHI_THE', N'GIA_HAN_THE', N'CAP_LAI_THE')
                ORDER BY pt.NgayThu DESC, pt.PhieuThuID DESC
                """;

        List<CardReportRow> rows = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        try (Connection con = JdbcHelper.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setTimestamp(1, Timestamp.valueOf(from));
            ps.setTimestamp(2, Timestamp.valueOf(to));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ngayThuTs = rs.getTimestamp("NgayThu");
                    LocalDateTime ngayThu = ngayThuTs != null
                            ? ngayThuTs.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime()
                            : null;

                    String maPT = rs.getString("MaPhieuThu");
                    String maDG = rs.getString("MaDocGia");
                    String hoTen = rs.getNString("HoTen");
                    String loaiThu = rs.getNString("LoaiThu");

                    Integer soThang = null;
                    try {
                        int v = rs.getInt("SoThang");
                        if (!rs.wasNull()) soThang = v;
                    } catch (SQLException ignore) {
                        // nếu cột SoThang không tồn tại: bỏ qua
                    }

                    BigDecimal soTien = rs.getBigDecimal("SoTien");
                    if (soTien == null) soTien = BigDecimal.ZERO;

                    total = total.add(soTien);

                    rows.add(new CardReportRow(
                            ngayThu, maPT, maDG, hoTen, loaiThu, soThang, soTien
                    ));
                }
            }
        }

        return new CardReportResult(rows, total);
    }
}
