package com.example.highschool_management.validator;

import com.example.highschool_management.dao.DotNhapDiemDao;
import com.example.highschool_management.exception.AppException;
import com.example.highschool_management.exception.ErrorCode;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DotNhapDiemValidator {
    private final DotNhapDiemDao dao;

    public DotNhapDiemValidator(DotNhapDiemDao dao) {
        this.dao = dao;
    }

    public String ten(String ten) {
        if (ten == null || ten.trim().isEmpty()) throw new AppException(ErrorCode.INVALID_KEY);
        String normalized = ten.trim();
        if (normalized.length() > 200) throw new AppException(ErrorCode.INVALID_KEY);
        return normalized;
    }

    public void thoiGian(LocalDate batDau, LocalDate ketThuc) {
        if (batDau == null || ketThuc == null || ketThuc.isBefore(batDau))
            throw new AppException(ErrorCode.KHOANG_THOI_GIAN_KHONG_HOP_LE);
    }

    public void danhSachCotDiem(List<Long> ids, long maHocKy) {
        if (ids == null || ids.isEmpty()) throw new AppException(ErrorCode.DANH_SACH_COT_DIEM_RONG);
        if (ids.size() > 500) throw new AppException(ErrorCode.INVALID_KEY);
        if (ids.stream().anyMatch(id -> id == null || id <= 0))
            throw new AppException(ErrorCode.INVALID_KEY);
        if (new HashSet<>(ids).size() != ids.size())
            throw new AppException(ErrorCode.COT_DIEM_TRUNG_LAP);
        if (dao.layIdCotDiemTheoDanhSach(ids).size() != ids.size())
            throw new AppException(ErrorCode.COT_DIEM_NOT_FOUND);
        if (!dao.layIdCotDiemKhongThuocHocKy(ids, maHocKy).isEmpty())
            throw new AppException(ErrorCode.COT_DIEM_KHAC_HOC_KY);
    }
}
