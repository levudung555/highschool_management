package com.example.highschool_management.utils;

import com.example.highschool_management.service.RenLuyenService.*;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

public final class RenLuyenExcel {
    private static final Map<String, String> MUC = Map.of(
            "T", "Tốt", "K", "Khá", "D", "Đạt", "CD", "Chưa đạt");

    private final Workbook file;
    private final Phieu phieu;
    private final CellStyle tieuDe, dauCot, noiDung, diemSo, diemThap, mienHoc;

    private RenLuyenExcel(Workbook file, Phieu phieu) {
        this.file = file;
        this.phieu = phieu;
        tieuDe = kieu(IndexedColors.WHITE, true);
        dauCot = kieu(IndexedColors.WHITE, true);
        dauCot.setBorderBottom(BorderStyle.MEDIUM);
        noiDung = kieu(IndexedColors.WHITE, false);
        noiDung.setBorderBottom(BorderStyle.THIN);
        noiDung.setBottomBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        diemSo = file.createCellStyle();
        diemSo.cloneStyleFrom(noiDung);
        diemSo.setAlignment(HorizontalAlignment.CENTER);
        diemSo.setDataFormat(file.createDataFormat().getFormat("0.0"));
        diemThap = file.createCellStyle();
        diemThap.cloneStyleFrom(diemSo);
        diemThap.setFillForegroundColor(IndexedColors.RED.getIndex());
        mienHoc = kieu(IndexedColors.YELLOW, false);
        mienHoc.setAlignment(HorizontalAlignment.CENTER);
    }

    public static byte[] xuat(Phieu phieu) throws IOException {
        try (var file = new XSSFWorkbook(); var out = new ByteArrayOutputStream()) {
            var baoCao = new RenLuyenExcel(file, phieu);
            baoCao.bangLop();
            baoCao.bangDiem();
            file.write(out);
            return out.toByteArray();
        }
    }

    private void bangLop() {
        Map<Long, String> monHoc = new LinkedHashMap<>();
        for (var hs : phieu.items()) {
            for (var mon : hs.results()) monHoc.put(mon.monId(), mon.tenMon());
        }
        var cot = new ArrayList<>(List.of("STT", "Mã HS", "Họ và tên", "Buổi nghỉ", "Rèn luyện", "Nhận xét"));
        cot.addAll(monHoc.values());
        Sheet trang = taoTrang("Rèn luyện", "RÈN LUYỆN VÀ TRUNG BÌNH MÔN", cot);
        doRong(trang, 7, 14, 27, 11, 16, 36);
        int stt = 0;
        for (var hs : phieu.items()) {
            List<Object> dong = hocSinh(++stt, hs);
            dong.add(hs.absences());
            dong.add(hs.rating() == null ? "Chưa đánh giá" : MUC.getOrDefault(hs.rating(), hs.rating()));
            dong.add(hs.comment());
            int batDauDiem = dong.size();
            Map<Long, Object> theoMon = new HashMap<>();
            for (var mon : hs.results()) theoMon.put(mon.monId(), ketQua(mon));
            for (long id : monHoc.keySet()) dong.add(theoMon.getOrDefault(id, "—"));
            ghiDong(trang, dong, batDauDiem, dong.size());
        }
    }

    private void bangDiem() {
        // Gom cột của mọi môn để cả lớp dùng cùng thứ tự TX1, TX2, ..., GK, CK.
        Set<String> nhan = new TreeSet<>(Comparator
                .comparingInt((String ma) -> ma.startsWith("TX") ? 1 : ma.startsWith("GK") ? 2 : 3)
                .thenComparingInt(String::length).thenComparing(Comparator.naturalOrder()));
        for (var hs : phieu.items()) {
            for (var mon : hs.results()) {
                for (var cot : mon.chiTiet()) nhan.add(cot.cot());
            }
        }
        var cot = new ArrayList<>(List.of("STT", "Mã HS", "Họ và tên", "Môn học"));
        cot.addAll(nhan);
        cot.addAll(List.of("TB / Kết quả", "Còn thiếu", "Ghi chú"));
        Sheet trang = taoTrang("Điểm chi tiết", "BẢNG ĐIỂM THEO HỌC SINH", cot);
        doRong(trang, 7, 14, 27, 23);
        trang.setColumnWidth(cot.size() - 1, 32 * 256);
        int stt = 0;
        for (var hs : phieu.items()) {
            stt++;
            for (var mon : hs.results()) {
                List<Object> dong = hocSinh(stt, hs);
                dong.add(mon.tenMon());
                int batDauDiem = dong.size();
                Map<String, Object> diem = new HashMap<>();
                List<String> ghiChu = new ArrayList<>();
                for (var c : mon.chiTiet()) {
                    if (c.giaTri() != null) {
                        if ("NUMBER".equals(mon.hinhThuc())) diem.put(c.cot(), Double.valueOf(c.giaTri()));
                        else diem.put(c.cot(), MUC.getOrDefault(c.giaTri(), c.giaTri()));
                    }
                    if (c.ghiChu() != null && !c.ghiChu().isBlank()) ghiChu.add(c.cot() + " · " + c.ghiChu());
                }
                for (String ma : nhan) dong.add(diem.getOrDefault(ma, "—"));
                dong.add(ketQua(mon));
                int hetDiem = dong.size();
                dong.add("ACTIVE".equals(mon.trangThai()) ? String.join(", ", mon.thieu()) : "");
                dong.add(String.join("\n", ghiChu));
                ghiDong(trang, dong, batDauDiem, hetDiem);
            }
        }
    }

    private List<Object> hocSinh(int stt, Dong hs) {
        List<Object> dong = new ArrayList<>();
        dong.add(stt);
        dong.add(hs.code());
        dong.add(hs.name());
        return dong;
    }

    private Object ketQua(KetQuaMon mon) {
        if ("MG".equals(mon.trangThai())) return "Miễn học";
        if ("KH".equals(mon.trangThai())) return "Không học";
        if (!"ACTIVE".equals(mon.trangThai())) return "Chưa đăng ký";
        if (mon.trungBinh() != null) return mon.trungBinh();
        if (mon.ketQua() != null) return MUC.getOrDefault(mon.ketQua(), mon.ketQua());
        return "NUMBER".equals(mon.hinhThuc()) ? "Chưa đủ điểm" : "Chưa đủ đánh giá";
    }

    private Sheet taoTrang(String ten, String tenBang, List<String> cot) {
        Sheet trang = file.createSheet(ten);
        Ky ky = phieu.hocKy();
        String thongTin = "Năm học " + ky.namHoc() + "     •     Học kỳ " + ky.thuTu()
                + "     •     Sĩ số " + phieu.items().size() + " học sinh";
        int cuoi = cot.size() - 1;
        trang.setDefaultColumnWidth(15);
        dongTieuDe(trang, 0, cuoi, tenBang + "  –  LỚP " + ky.tenLop(), tieuDe);
        dongTieuDe(trang, 1, cuoi, thongTin, noiDung);
        Row dau = trang.createRow(2);
        dau.setHeightInPoints(36);
        for (int i = 0; i < cot.size(); i++) {
            Cell o = dau.createCell(i);
            o.setCellValue(cot.get(i));
            o.setCellStyle(dauCot);
        }
        trang.createFreezePane(3, 3);
        trang.setRepeatingRows(CellRangeAddress.valueOf("1:3"));
        trang.setFitToPage(true);
        PrintSetup in = trang.getPrintSetup();
        in.setPaperSize(PrintSetup.A4_PAPERSIZE);
        in.setLandscape(true);
        in.setFitWidth((short) 1);
        in.setFitHeight((short) 0);
        trang.getFooter().setRight("Trang &P / &N");
        return trang;
    }

    private void dongTieuDe(Sheet trang, int viTri, int cuoi, String ten, CellStyle kieu) {
        Row dong = trang.createRow(viTri);
        dong.setHeightInPoints(26);
        Cell o = dong.createCell(0);
        o.setCellValue(ten);
        o.setCellStyle(kieu);
        trang.addMergedRegion(new CellRangeAddress(viTri, viTri, 0, cuoi));
    }

    private void doRong(Sheet trang, int... rong) {
        for (int i = 0; i < rong.length; i++) trang.setColumnWidth(i, rong[i] * 256);
    }

    private void ghiDong(Sheet trang, List<Object> giaTri, int batDauDiem, int hetDiem) {
        Row dong = trang.createRow(trang.getLastRowNum() + 1);
        for (int i = 0; i < giaTri.size(); i++) {
            Cell o = dong.createCell(i);
            o.setCellStyle(noiDung);
            boolean laCotDiem = i >= batDauDiem && i < hetDiem;
            Object value = giaTri.get(i);
            if (value instanceof Number so) {
                o.setCellValue(so.doubleValue());
                if (laCotDiem) o.setCellStyle(so.doubleValue() < 5 ? diemThap : diemSo);
            } else if (value != null) {
                o.setCellValue(value.toString());
                if (laCotDiem && "Miễn học".equals(value)) o.setCellStyle(mienHoc);
            }
        }
    }

    private CellStyle kieu(IndexedColors nen, boolean dam) {
        Font font = file.createFont();
        font.setBold(dam);
        font.setColor(IndexedColors.BLACK.getIndex());
        if (dam) font.setFontHeightInPoints((short) 12);
        CellStyle style = file.createCellStyle();
        style.setFont(font);
        style.setFillForegroundColor(nen.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setWrapText(true);
        if (dam) style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }
}
