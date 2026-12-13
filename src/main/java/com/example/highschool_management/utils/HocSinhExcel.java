package com.example.highschool_management.utils;

import com.example.highschool_management.dto.request.TiepNhanHocSinhRequest;
import com.example.highschool_management.exception.LoiNamHoc;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class HocSinhExcel {
    private static final List<String> COT = List.of(
            "maNghiepVu", "hoTen", "ngaySinh", "thamChieuHoSoNguon", "diemTuyenSinh");
    private final Validator validator;

    public record DongExcel(int soDong, String maNghiepVu, TiepNhanHocSinhRequest request, String loi) {}

    public byte[] taoFileMau() {
        try (var workbook = new XSSFWorkbook(); var output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("HocSinh");
            Row header = sheet.createRow(0);
            var text = workbook.createCellStyle();
            text.setDataFormat(workbook.createDataFormat().getFormat("@"));
            var style = workbook.createCellStyle();
            var font = workbook.createFont();
            font.setBold(true);
            style.setFont(font);
            for (int i = 0; i < COT.size(); i++) {
                sheet.setDefaultColumnStyle(i, text);
                sheet.setColumnWidth(i, (i == 1 ? 36 : 26) * 256);
                Cell cell = header.createCell(i);
                cell.setCellValue(COT.get(i));
                cell.setCellStyle(style);
            }
            sheet.createFreezePane(0, 1);
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException("Không tạo được file mẫu", ex);
        }
    }

    public List<DongExcel> docFile(MultipartFile file) {
        String ten = file.getOriginalFilename();
        if (file.isEmpty() || ten == null || !ten.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            throw loiFile("Vui lòng chọn file .xlsx có dữ liệu");
        }
        try (var input = file.getInputStream(); var workbook = new XSSFWorkbook(input)) {
            if (workbook.getNumberOfSheets() != 1 || workbook.isMacroEnabled()) {
                throw loiFile("Dùng file mẫu có một trang tính và không chứa macro");
            }
            Sheet sheet = workbook.getSheetAt(0);
            Row header = sheet.getRow(0);
            var formatter = new DataFormatter(Locale.ROOT);
            // Mẫu UC03 cũ có 4 cột. Cột điểm mới luôn nằm cuối.
            if (header == null || (header.getLastCellNum() != 4 && header.getLastCellNum() != COT.size())) {
                throw loiFile("Dùng mẫu 4 cột cũ hoặc 5 cột có điểm tuyển sinh");
            }
            for (int i = 0; i < header.getLastCellNum(); i++) {
                if (!COT.get(i).equals(formatter.formatCellValue(header.getCell(i)).strip())) {
                    throw loiFile("Cột " + (i + 1) + " phải là " + COT.get(i));
                }
            }
            var ketQua = new ArrayList<DongExcel>();
            for (Row row : sheet) {
                if (row.getRowNum() == 0 || dongTrong(row)) {
                    continue;
                }
                if (ketQua.size() >= 1000) {
                    throw loiFile("Mỗi file tối đa 1.000 dòng dữ liệu");
                }
                ketQua.add(docDong(row, formatter));
            }
            if (ketQua.isEmpty()) {
                throw loiFile("Chưa có dữ liệu học sinh");
            }
            return ketQua;
        } catch (LoiNamHoc ex) {
            throw ex;
        } catch (IOException | RuntimeException ex) {
            throw loiFile("Không đọc được file. Hãy dùng file .xlsx theo mẫu, không đặt mật khẩu.");
        }
    }

    private boolean dongTrong(Row row) {
        for (Cell cell : row) {
            if (cell.getCellType() != CellType.BLANK &&
                    (cell.getCellType() != CellType.STRING || !cell.getStringCellValue().isBlank())) {
                return false;
            }
        }
        return true;
    }

    private DongExcel docDong(Row row, DataFormatter formatter) {
        int soDong = row.getRowNum() + 1;
        for (Cell cell : row) {
            if (cell.getCellType() == CellType.FORMULA || cell.getCellType() == CellType.ERROR) {
                return new DongExcel(soDong, null, null, "Ô " + cell.getAddress() + " chứa công thức hoặc lỗi");
            }
            if (cell.getColumnIndex() >= row.getSheet().getRow(0).getLastCellNum()
                    && cell.getCellType() != CellType.BLANK) {
                return new DongExcel(soDong, null, null, "Dữ liệu nằm ngoài tiêu đề mẫu");
            }
        }
        String ma = formatter.formatCellValue(row.getCell(0)).strip();
        String ten = formatter.formatCellValue(row.getCell(1)).strip();
        String nguon = formatter.formatCellValue(row.getCell(3)).strip();
        LocalDate ngaySinh;
        try {
            ngaySinh = docNgay(row.getCell(2));
        } catch (DateTimeParseException ex) {
            return new DongExcel(soDong, ma, null, "Ngày sinh phải là ngày Excel hoặc yyyy-MM-dd");
        }
        if (ngaySinh != null && (ngaySinh.getYear() < 1000 || ngaySinh.getYear() > 9999)) {
            return new DongExcel(soDong, ma, null, "Ngày sinh ngoài phạm vi lưu trữ");
        }
        BigDecimal diem = null;
        Cell cotDiem = row.getCell(4);
        String giaTri = formatter.formatCellValue(cotDiem).strip();
        try {
            if (cotDiem != null && cotDiem.getCellType() == CellType.NUMERIC) {
                diem = BigDecimal.valueOf(cotDiem.getNumericCellValue());
            } else if (!giaTri.isEmpty()) {
                diem = new BigDecimal(giaTri.replace(',', '.'));
            }
        } catch (NumberFormatException ex) {
            return new DongExcel(soDong, ma, null, "Điểm tuyển sinh phải là số");
        }
        var request = new TiepNhanHocSinhRequest(ma, ten, ngaySinh, nguon.isEmpty() ? null : nguon, diem);
        String loi = validator.validate(request).stream()
                .map(v -> v.getMessage()).sorted().collect(Collectors.joining(", "));
        return new DongExcel(soDong, ma, request, loi.isEmpty() ? null : loi);
    }

    private LocalDate docNgay(Cell cell) {
        if (cell == null || cell.getCellType() == CellType.BLANK) {
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)
                && DateUtil.isValidExcelDate(cell.getNumericCellValue())) {
            return cell.getLocalDateTimeCellValue().toLocalDate();
        }
        if (cell.getCellType() == CellType.STRING) {
            return LocalDate.parse(cell.getStringCellValue().strip());
        }
        throw new DateTimeParseException("Sai kiểu ngày", "", 0);
    }

    private LoiNamHoc loiFile(String message) {
        return new LoiNamHoc(422, "INVALID_EXCEL", "file", message);
    }
}
