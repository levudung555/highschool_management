package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.HocKyDao;
import com.example.highschool_management.dao.LopHocDao;
import com.example.highschool_management.dto.request.TaoLopHocRequest;
import com.example.highschool_management.dto.response.KetQuaTao;
import com.example.highschool_management.dto.response.LopHocResponse;
import com.example.highschool_management.dto.response.TrangKetQua;
import com.example.highschool_management.exception.LoiNamHoc;
import com.example.highschool_management.model.LopHoc;
import com.example.highschool_management.service.LopHocService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LopHocServiceImpl implements LopHocService {
    private LopHocDao lopHocDao;
    private HocKyDao hocKyDao;

    public LopHocServiceImpl(LopHocDao lopHocDao, HocKyDao hocKyDao) {
        this.lopHocDao = lopHocDao;
        this.hocKyDao = hocKyDao;
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'OFFICE', 'TEACHER')")
    @Transactional(readOnly = true)
    public TrangKetQua<LopHocResponse> layTheoNam(int maNamHoc, Integer khoi, String tuKhoa, int page, int size){
        if (page < 0) {
            throw new LoiNamHoc(422, "INVALID_PAGE", "page",
                    "Số trang phải từ 0 trở lên");
        }
        if (size < 1 || size > 100) {
            throw new LoiNamHoc(422, "INVALID_SIZE", "size",
                    "Số dòng mỗi trang phải từ 1 đến 100");
        }
        if (khoi != null && (khoi < 10 || khoi > 12)) {
            throw new LoiNamHoc(422, "INVALID_GRADE", "grade",
                    "Khối lớp phải từ 10 đến 12");
        }
        kiemTraNamHoc(maNamHoc, false);
        String tenCanTim = tuKhoa == null ? null : tuKhoa.trim();
        long viTriBatDau = (long) page * size;
        var items = lopHocDao.layTheoNam(maNamHoc, khoi, tenCanTim, size, viTriBatDau).stream()
                .map(lop -> new LopHocResponse(
                        lop.getMa_dinh_danh(),
                        lop.getMa_nam_hoc(),
                        lop.getTen(),
                        lop.getKhoi_lop(),
                        lop.getPhien_ban()
                ))
                .toList();
        long total = lopHocDao.demTheoNam(maNamHoc, khoi, tenCanTim);
        return new TrangKetQua<>(items, total, page, size);

    }
    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public KetQuaTao tao(int maNamHoc, TaoLopHocRequest request){
        kiemTraNamHoc(maNamHoc, true);
        LopHoc lopHoc = new LopHoc();
        lopHoc.setMa_nam_hoc(maNamHoc);
        lopHoc.setTen(request.name().strip());
        lopHoc.setKhoi_lop(request.grade());
        try {
            int maLop = lopHocDao.them(lopHoc);
            return new KetQuaTao(maLop, 1);
        } catch (DuplicateKeyException e) {
            throw new LoiNamHoc(409, "CLASS_NAME_EXISTS", "name",
                    "Tên lớp đã tồn tại trong năm học này");
        }
    }
    private void kiemTraNamHoc(int maNamHoc, boolean khoaDeGhi) {
        if (hocKyDao.timKhoangNgayNamHoc(maNamHoc, khoaDeGhi).isEmpty()) {
            throw new LoiNamHoc(404, "YEAR_NOT_FOUND", "yearId",
                    "Không tìm thấy năm học");
        }
    }
}
