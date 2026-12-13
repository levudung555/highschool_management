package com.example.highschool_management.service;

import com.example.highschool_management.exception.LoiNamHoc;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.FillPatternType;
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

    public record Bang(String title, List<String> columns, List<List<String>> items, String reportToken) {}
    private record BanChot(String ma, String ten, Long id, int version, JsonNode data) {}

    // UC10 chỉ đọc snapshot đã chốt. Không chạy lại công thức tổng hợp khi xuất.
    public Bang xem(long classId, String stage) {
        if (!List.of("YEAR","HK1","HK2").contains(stage)) {
            throw new LoiNamHoc(422,"INVALID_STAGE","stage","Chọn HK1, HK2 hoặc cả năm");
        }
        var phamVi = jdbc.query("""
                SELECT l.ten, n.ma_nghiep_vu, IF(?='YEAR',n.ngay_ket_thuc,k.ngay_ket_thuc)
                FROM lop_hoc l JOIN nam_hoc n ON n.ma_dinh_danh=l.ma_nam_hoc
                LEFT JOIN hoc_ky k ON k.ma_nam_hoc=n.ma_dinh_danh AND CONCAT('HK',k.so_thu_tu_hoc_ky)=?
                WHERE l.ma_dinh_danh=?
                """,(rs,i)->new Object[]{rs.getString(1)+" · "+rs.getString(2)+" · "+stage,
                rs.getObject(3, LocalDate.class)},stage,stage,classId).stream().findFirst()
                .orElseThrow(()->new LoiNamHoc(404,"CLASS_NOT_FOUND","classId","Không tìm thấy lớp"));
        if (phamVi[1]==null) throw new LoiNamHoc(422,"INVALID_TERM","stage","Chưa có học kỳ");
        var ds = jdbc.query("""
                SELECT s.ma_nghiep_vu,s.ho_ten,g.ma_dinh_danh,g.phien_ban,g.du_lieu_tai_lan_tong_hop
                FROM lich_su_xep_lop x JOIN ho_so_hoc_sinh_theo_nam h ON x.ma_ho_so_hoc_sinh_theo_nam=h.ma_dinh_danh
                JOIN hoc_sinh s ON s.ma_dinh_danh=h.ma_hoc_sinh
                LEFT JOIN ket_qua_tong_hop g ON g.ma_ho_so_hoc_sinh_theo_nam=h.ma_dinh_danh
                  AND g.ma_lop=x.ma_lop AND g.trang_thai='FINAL' AND g.giai_doan_tong_hop=?
                WHERE x.ma_lop=? AND x.ngay_bat_dau<=? AND (x.ngay_ket_thuc IS NULL OR x.ngay_ket_thuc>?)
                ORDER BY s.ho_ten,h.ma_dinh_danh
                """,(rs,i)->new BanChot(rs.getString(1),rs.getString(2),rs.getObject(3,Long.class),
                rs.getInt(4),rs.getString(5)==null?null:json.readTree(rs.getString(5))),
                stage,classId,phamVi[1],phamVi[1]);
        String title = (String) phamVi[0];
        if (ds.isEmpty() || ds.stream().anyMatch(d -> d.data()==null || !d.data().path("danh_sach_mon_hoc").isArray())) {
            return new Bang(title,List.of("Mã học sinh","Họ tên","Tình trạng"),ds.stream().map(d ->
                    List.of(d.ma(),d.ten(),d.data()!=null && d.data().path("danh_sach_mon_hoc").isArray()
                            ? "Đã chốt" : "Cần tổng hợp lại")).toList(),null);
        }
        var mon = new LinkedHashMap<String,String>();
        for (var d:ds) for (var m:d.data().path("danh_sach_mon_hoc")) {
            mon.put(m.path("ma_mon_hoc").asString(),m.path("ten_mon_hoc").asString());
        }
        var cot = new ArrayList<>(List.of("Mã học sinh","Họ tên"));
        cot.addAll(mon.values());
        cot.addAll(List.of("Học tập","Rèn luyện","Buổi nghỉ","Quyết định"));
        var rows = new ArrayList<List<String>>();
        for (var d:ds) {
            var data = d.data();
            var row = new ArrayList<>(List.of(data.path("ma_nghiep_vu_hoc_sinh").asString(d.ma()),data.path("ho_ten").asString(d.ten())));
            Map<String,String> diem = new HashMap<>();
            for (var m:data.path("danh_sach_mon_hoc")) diem.put(m.path("ma_mon_hoc").asString(),giaTri(m,stage));
            for (var id:mon.keySet()) row.add(diem.getOrDefault(id,"—"));
            for (String key:List.of("muc_hoc_tap","muc_ren_luyen","tong_so_buoi_nghi","quyet_dinh_cuoi_nam")) {
                row.add(data.path(key).asString("—"));
            }
            rows.add(row);
        }
        try {
            var hash = MessageDigest.getInstance("SHA-256").digest(json.writeValueAsBytes(List.of(classId,title,ds)));
            return new Bang(title,cot,rows,HexFormat.of().formatHex(hash));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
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
            header.setFillForegroundColor(IndexedColors.LIGHT_CORNFLOWER_BLUE.getIndex());
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            var font = file.createFont();
            font.setBold(true);
            header.setFont(font);
            sheet.createRow(0).createCell(0).setCellValue(bang.title()+" · "+
                    LocalDateTime.now(clock).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
            var titles = sheet.createRow(1);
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
            sheet.createFreezePane(2,2);
            file.write(out);
            return out.toByteArray();
        }
    }
}
