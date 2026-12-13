package com.example.highschool_management.validator;

import com.example.highschool_management.dto.request.DiemHocSinhRequest;
import com.example.highschool_management.dto.request.LuuDiemRequest;
import com.example.highschool_management.exception.AppException;
import com.example.highschool_management.exception.ErrorCode;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class SoDiemValidator {
    public void kiemTraYeuCau(LuuDiemRequest request) {
        if (request == null
                || request.getDanhSachDiem() == null
                || request.getDanhSachDiem().isEmpty()) {
            throw new AppException(ErrorCode.DANH_SACH_DIEM_RONG);
        }
        if (request.getDanhSachDiem().size() > 500) throw new AppException(ErrorCode.INVALID_KEY);
        Set<String> cells = new HashSet<>();
        for (DiemHocSinhRequest item : request.getDanhSachDiem()) {
            if (item == null
                    || item.getMaHoSoHocSinhTheoNam() == null
                    || item.getMaHoSoHocSinhTheoNam() <= 0
                    || item.getMaCotDiem() == null
                    || item.getMaCotDiem() <= 0
                    || item.getPhienBan() == null
                    || item.getPhienBan() < 0) {
                throw new AppException(ErrorCode.INVALID_KEY);
            }
            if (!cells.add(item.getMaHoSoHocSinhTheoNam() + ":" + item.getMaCotDiem())) {
                throw new AppException(ErrorCode.TRUNG_O_DIEM);
            }
        }
    }

    public Integer diemSoNhan10(DiemHocSinhRequest request, String hinhThucDanhGia) {
        if ("NUMBER".equals(hinhThucDanhGia)) {
            BigDecimal score = request.getDiemSo();
            if (score == null || request.getKetQuaDatHoacChuaDat() != null) {
                throw new AppException(ErrorCode.SAI_HINH_THUC_DANH_GIA);
            }
            try {
                if (score.compareTo(BigDecimal.ZERO) < 0 || score.compareTo(BigDecimal.TEN) > 0) {
                    throw new ArithmeticException();
                }
                return score.movePointRight(1).intValueExact();
            } catch (ArithmeticException exception) {
                throw new AppException(ErrorCode.DIEM_SO_KHONG_HOP_LE);
            }
        }
        if (!"LEVEL".equals(hinhThucDanhGia)
                || request.getDiemSo() != null
                || request.getKetQuaDatHoacChuaDat() == null) {
            throw new AppException(ErrorCode.SAI_HINH_THUC_DANH_GIA);
        }
        return null;
    }
}
