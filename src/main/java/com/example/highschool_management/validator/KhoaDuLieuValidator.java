package com.example.highschool_management.validator;

import com.example.highschool_management.dao.KhoaDuLieuDao;
import com.example.highschool_management.dto.request.KhoaCotDiemRequest;
import com.example.highschool_management.dto.request.KhoaRenLuyenRequest;
import com.example.highschool_management.dto.request.TrangThaiKhoaCotDiemRequest;
import com.example.highschool_management.exception.AppException;
import com.example.highschool_management.exception.ErrorCode;
import java.util.HashSet;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class KhoaDuLieuValidator {
    private final KhoaDuLieuDao dao;

    public KhoaDuLieuValidator(KhoaDuLieuDao dao) {
        this.dao = dao;
    }

    public KhoaDuLieuDao.ThongTinLopHocKy lopHocKy(long maLop, long maHocKy) {
        if (!dao.lopTonTai(maLop)) {
            throw new AppException(ErrorCode.KHONG_TIM_THAY_LOP);
        }
        if (!dao.hocKyTonTai(maHocKy)) {
            throw new AppException(ErrorCode.HOC_KY_KHONG_TIM_THAY);
        }
        return dao.layThongTinLopHocKy(maLop, maHocKy)
                .orElseThrow(() -> new AppException(ErrorCode.LOP_HOC_KY_KHONG_HOP_LE));
    }

    public List<TrangThaiKhoaCotDiemRequest> cotDiem(KhoaCotDiemRequest request) {
        if (request == null
                || request.getDanhSachCotDiem() == null
                || request.getDanhSachCotDiem().isEmpty()) {
            throw new AppException(ErrorCode.DANH_SACH_COT_DIEM_KHOA_RONG);
        }
        if (request.getDanhSachCotDiem().size() > 500) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        if (request.getDanhSachCotDiem().stream()
                .anyMatch(
                        item ->
                                item == null
                                        || item.getMaCotDiemApDungChoLop() == null
                                        || item.getMaCotDiemApDungChoLop() <= 0
                                        || item.getPhienBan() == null
                                        || item.getPhienBan() < 0
                                        || item.getDangKhoa() == null)) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        List<Long> ids =
                request.getDanhSachCotDiem().stream()
                        .map(TrangThaiKhoaCotDiemRequest::getMaCotDiemApDungChoLop)
                        .toList();
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new AppException(ErrorCode.COT_DIEM_TRUNG_TRONG_YEU_CAU);
        }
        lyDo(request.getLyDo());
        return request.getDanhSachCotDiem();
    }

    public void renLuyen(KhoaRenLuyenRequest request) {
        if (request == null
                || (request.getKhoaNhanXet() == null && request.getKhoaMucRenLuyen() == null)) {
            throw new AppException(ErrorCode.TRANG_THAI_KHOA_KHONG_DUOC_TRUYEN);
        }
        if (request.getPhienBan() == null || request.getPhienBan() < 0) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        lyDo(request.getLyDo());
    }

    public String lyDo(String lyDo) {
        if (lyDo == null || lyDo.trim().isEmpty() || lyDo.trim().length() > 500) {
            throw new AppException(ErrorCode.LY_DO_KHONG_HOP_LE);
        }
        return lyDo.trim();
    }
}
