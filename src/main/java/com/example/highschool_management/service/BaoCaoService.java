package com.example.highschool_management.service;

import com.example.highschool_management.exception.LoiNamHoc;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.io.*;
import java.security.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('OFFICE')")
@Transactional(readOnly=true)
public class BaoCaoService {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final Clock clock;

    public record Bang(String title, List<String> columns, List<List<String>> items,
                       String reportToken, String note) {}
    private record PhamVi(String tenLop, String namHoc, LocalDate cuoiNam, LocalDate ngayChot) {}
    private record BanChot(String ma, String ten, Long id, int version, JsonNode data,
                           String hocLuc, String quyetDinh) {
        boolean chiTiet() {
            return data != null && data.path("danh_sach_mon_hoc").isArray();
        }

        boolean rutGon() {
            return !chiTiet() && data != null && data.hasNonNull("diem_tb");
        }
    }

    public Bang xem(long classId, String stage) {
        String giaiDoan = switch (stage) {
            case "HK1" -> "Học kỳ 1";
            case "HK2" -> "Học kỳ 2";
            case "YEAR" -> "Cả năm";
            default -> throw new LoiNamHoc(422, "INVALID_STAGE", "stage", "Chọn HK1, HK2 hoặc cả năm");
        };
        PhamVi lop = phamVi(classId, stage);
        String title = "Lớp " + lop.tenLop() + " · " + lop.namHoc() + " · " + giaiDoan;
        boolean daKetThuc = LocalDate.now(clock).isAfter(lop.cuoiNam());
        if (!daKetThuc && lop.ngayChot() == null) {
            throw new LoiNamHoc(422, "INVALID_TERM", "stage", "Chưa có học kỳ");
        }

        List<BanChot> ds = daKetThuc
                ? lichSu(classId, stage)
                : danhSachTrongNam(classId, stage, lop.ngayChot());
        if (ds.isEmpty()) {
            return new Bang(title, List.of(), List.of(), null,
                    daKetThuc ? "Chưa có kết quả đã chốt cho lớp và giai đoạn này."
                              : "Không có học sinh trong lớp tại ngày chốt.");
        }
        if (ds.stream().anyMatch(d -> !d.chiTiet() && !d.rutGon())) {
            var rows = ds.stream().map(d -> List.of(d.ma(), d.ten(),
                    d.chiTiet() || d.rutGon() ? "Đã chốt" :
                            daKetThuc ? "Bản lưu thiếu dữ liệu" : "Cần tổng hợp lại")).toList();
            return new Bang(title, List.of("Mã học sinh", "Họ tên", "Tình trạng"), rows, null,
                    daKetThuc ? "Có bản lưu thiếu dữ liệu để xuất báo cáo." : "Lớp chưa đủ kết quả đã chốt.");
        }
        return lapBang(classId, stage, title, ds);
    }

    private PhamVi phamVi(long classId, String stage) {
        return jdbc.query("""
                SELECT l.ten, n.ma_nghiep_vu, n.ngay_ket_thuc,
                       IF(? = 'YEAR', n.ngay_ket_thuc, k.ngay_ket_thuc)
                FROM lop_hoc l
                JOIN nam_hoc n ON n.ma_dinh_danh = l.ma_nam_hoc
                LEFT JOIN hoc_ky k ON k.ma_nam_hoc = n.ma_dinh_danh
                    AND CONCAT('HK', k.so_thu_tu_hoc_ky) = ?
                WHERE l.ma_dinh_danh = ?
                """, (rs, i) -> new PhamVi(rs.getString(1), rs.getString(2),
                rs.getObject(3, LocalDate.class), rs.getObject(4, LocalDate.class)),
                stage, stage, classId).stream().findFirst()
                .orElseThrow(() -> new LoiNamHoc(404, "CLASS_NOT_FOUND", "classId", "Không tìm thấy lớp"));
    }

    // Bản chốt đã ghi nhận lớp nguồn, kể cả khi lịch sử xếp lớp đã kết thúc.
    private List<BanChot> lichSu(long lop, String giaiDoan) {
        return jdbc.query("""
                SELECT s.ma_nghiep_vu, s.ho_ten, g.ma_dinh_danh, g.phien_ban,
                       g.du_lieu_tai_lan_tong_hop, g.xep_loai_hoc_luc, g.quyet_dinh_cuoi_nam
                FROM ket_qua_tong_hop g
                JOIN ho_so_hoc_sinh_theo_nam h ON h.ma_dinh_danh = g.ma_ho_so_hoc_sinh_theo_nam
                JOIN hoc_sinh s ON s.ma_dinh_danh = h.ma_hoc_sinh
                WHERE g.ma_lop = ? AND g.giai_doan_tong_hop = ? AND g.trang_thai = 'FINAL'
                ORDER BY s.ho_ten, h.ma_dinh_danh
                """, this::docBanChot, lop, giaiDoan);
    }

    private List<BanChot> danhSachTrongNam(long lop, String giaiDoan, LocalDate ngay) {
        return jdbc.query("""
                SELECT s.ma_nghiep_vu, s.ho_ten, g.ma_dinh_danh, g.phien_ban,
                       g.du_lieu_tai_lan_tong_hop, g.xep_loai_hoc_luc, g.quyet_dinh_cuoi_nam
                FROM lich_su_xep_lop x
                JOIN ho_so_hoc_sinh_theo_nam h ON x.ma_ho_so_hoc_sinh_theo_nam = h.ma_dinh_danh
                JOIN hoc_sinh s ON s.ma_dinh_danh = h.ma_hoc_sinh
                LEFT JOIN ket_qua_tong_hop g ON g.ma_ho_so_hoc_sinh_theo_nam = h.ma_dinh_danh
                    AND g.ma_lop = x.ma_lop AND g.trang_thai = 'FINAL' AND g.giai_doan_tong_hop = ?
                WHERE x.ma_lop = ? AND x.ngay_bat_dau <= ?
                    AND (x.ngay_ket_thuc IS NULL OR x.ngay_ket_thuc > ?)
                ORDER BY s.ho_ten, h.ma_dinh_danh
                """, this::docBanChot, giaiDoan, lop, ngay, ngay);
    }

    private BanChot docBanChot(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        String duLieu = rs.getString("du_lieu_tai_lan_tong_hop");
        return new BanChot(rs.getString("ma_nghiep_vu"), rs.getString("ho_ten"),
                rs.getObject("ma_dinh_danh", Long.class), rs.getInt("phien_ban"),
                duLieu == null ? null : json.readTree(duLieu),
                rs.getString("xep_loai_hoc_luc"), rs.getString("quyet_dinh_cuoi_nam"));
    }

    private Bang lapBang(long classId, String stage, String title, List<BanChot> ds) {
        boolean coDiemChung = ds.stream().anyMatch(BanChot::rutGon);
        boolean coChiTiet = ds.stream().anyMatch(BanChot::chiTiet);
        var mon = new LinkedHashMap<String, String>();
        for (var d : ds) {
            for (var m : d.data().path("danh_sach_mon_hoc")) {
                mon.put(m.path("ma_mon_hoc").asString(), m.path("ten_mon_hoc").asString());
            }
        }
        var cot = new ArrayList<>(List.of("Mã học sinh", "Họ tên"));
        cot.addAll(mon.values());
        if (coDiemChung) cot.add("Điểm TB chung");
        cot.addAll(List.of("Học tập", "Rèn luyện"));
        if (coChiTiet) cot.add("Buổi nghỉ");
        if ("YEAR".equals(stage)) cot.add("Quyết định");

        var rows = new ArrayList<List<String>>();
        for (var d : ds) {
            var data = d.data();
            var row = new ArrayList<>(List.of(data.path("ma_nghiep_vu_hoc_sinh").asString(d.ma()),
                    data.path("ho_ten").asString(d.ten())));
            Map<String, String> diem = new HashMap<>();
            for (var m : data.path("danh_sach_mon_hoc")) {
                diem.put(m.path("ma_mon_hoc").asString(), nhan(giaTri(m, stage)));
            }
            for (var id : mon.keySet()) row.add(diem.getOrDefault(id, "—"));
            if (coDiemChung) row.add(data.path("diem_tb").asString("—"));
            row.add(nhan(data.path("muc_hoc_tap").asString(d.hocLuc())));
            row.add(nhan(data.path("muc_ren_luyen").asString(data.path("hanh_kiem").asString("—"))));
            if (coChiTiet) row.add(data.path("tong_so_buoi_nghi").asString("—"));
            if ("YEAR".equals(stage)) row.add(nhan(data.path("quyet_dinh_cuoi_nam").asString(d.quyetDinh())));
            rows.add(row);
        }
        String note = coDiemChung
                ? "Các bản chốt cũ chỉ lưu điểm TB chung, không lưu điểm từng môn hoặc số buổi nghỉ." : "";
        try {
            var hash = MessageDigest.getInstance("SHA-256").digest(json.writeValueAsBytes(List.of(classId, stage, title, ds)));
            return new Bang(title, cot, rows, HexFormat.of().formatHex(hash), note);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private String nhan(String giaTri) {
        if (giaTri == null || giaTri.isBlank()) return "—";
        return switch (giaTri) {
            case "T" -> "Tốt";
            case "K" -> "Khá";
            case "D" -> "Đạt";
            case "CD" -> "Chưa đạt";
            case "MG" -> "Miễn học";
            case "KH" -> "Không học";
            case "PROMOTE" -> "Lên lớp";
            case "REPEAT" -> "Lưu ban";
            case "COMPLETE" -> "Hoàn thành";
            case "PENDING" -> "Chờ xét";
            default -> giaTri;
        };
    }

    private String giaTri(JsonNode mon,String stage) {
        String ky = stage.equals("YEAR") ? "ca_nam" : stage.toLowerCase(Locale.ROOT);
        if (stage.equals("YEAR")) {
            for (var key:List.of("diem_sau_danh_gia_lai","ket_qua_sau_danh_gia_lai")) {
                if (mon.hasNonNull(key)) return mon.get(key).asString();
            }
        }
        return mon.path("diem_trung_binh_"+ky).asString(mon.path("ket_qua_"+ky)
                .asString(mon.path("trang_thai_hoc_mon").asString("—")));
    }

    public byte[] xuat(long classId,String stage,String token) throws IOException {
        Bang bang = xem(classId,stage);
        if (bang.reportToken()==null || !bang.reportToken().equals(token)) {
            throw new LoiNamHoc(409,"STALE_REPORT","reportToken","Hãy mở lại báo cáo và kiểm tra bản chốt");
        }
        try (var file = new XSSFWorkbook(); var out = new ByteArrayOutputStream()) {
            var sheet = file.createSheet("Bảng điểm");
            var header = file.createCellStyle();
            header.setBorderBottom(BorderStyle.THIN);
            header.setAlignment(HorizontalAlignment.CENTER);
            var font = file.createFont();
            font.setBold(true);
            header.setFont(font);
            int cuoi = bang.columns().size() - 1;
            var title = sheet.createRow(0).createCell(0);
            title.setCellValue(bang.title() + " · " + bang.items().size() + " học sinh · Xuất ngày " +
                    LocalDateTime.now(clock).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
            title.setCellStyle(header);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, cuoi));
            int dongCot = 1;
            if (!bang.note().isBlank()) {
                sheet.createRow(1).createCell(0).setCellValue(bang.note());
                sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, cuoi));
                dongCot++;
            }
            var titles = sheet.createRow(dongCot);
            for (int i=0;i<bang.columns().size();i++) {
                var c=titles.createCell(i);
                c.setCellValue(bang.columns().get(i));
                c.setCellStyle(header);
                sheet.setColumnWidth(i,(i==1?32:20)*256);
            }
            for (var cells:bang.items()) {
                var row=sheet.createRow(sheet.getLastRowNum()+1);
                for (int i=0;i<cells.size();i++) row.createCell(i).setCellValue(cells.get(i));
            }
            sheet.createFreezePane(2, dongCot + 1);
            sheet.setRepeatingRows(new CellRangeAddress(0, dongCot, -1, -1));
            file.write(out);
            return out.toByteArray();
        }
    }
}
