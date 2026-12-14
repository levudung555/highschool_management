package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.HocKyDao;
import com.example.highschool_management.dao.LopHocDao;
import com.example.highschool_management.dao.PhanLopDao;
import java.util.List;
import com.example.highschool_management.dto.request.TaoLopHocRequest;
import com.example.highschool_management.dto.response.KetQuaTao;
import com.example.highschool_management.dto.response.LopHocResponse;
import com.example.highschool_management.dto.response.TrangKetQua;
import com.example.highschool_management.exception.LoiNamHoc;
import com.example.highschool_management.model.LopHoc;
import com.example.highschool_management.service.LopHocService;
import com.example.highschool_management.service.NamHocWriteGuard;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LopHocServiceImpl implements LopHocService {
    private final LopHocDao lopHocDao;
    private final HocKyDao hocKyDao;
    private final PhanLopDao phanLopDao;
    private final NamHocWriteGuard namHocWriteGuard;

    public LopHocServiceImpl(LopHocDao lopHocDao, HocKyDao hocKyDao, PhanLopDao phanLopDao,
                             NamHocWriteGuard namHocWriteGuard) {
        this.lopHocDao = lopHocDao;
        this.hocKyDao = hocKyDao;
        this.phanLopDao = phanLopDao;
        this.namHocWriteGuard = namHocWriteGuard;
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void suaSiSo(int maNamHoc, int maLop, int siSo, int version) {
        namHocWriteGuard.kiemTraNamHoc(maNamHoc);
        var nam = hocKyDao.timKhoangNgayNamHoc(maNamHoc, true)
                .orElseThrow(() -> new LoiNamHoc(404, "YEAR_NOT_FOUND", "yearId", "Không tìm thấy năm học"));
        long id = maLop;
        var ids = List.of(id);
        var lop = phanLopDao.lop(ids, true).get(id);
        if (lop == null || lop.nam() != maNamHoc) {
            throw new LoiNamHoc(404, "CLASS_NOT_FOUND", "classId", "Không tìm thấy lớp trong năm học");
        }
        int daXep = phanLopDao.siSoCaoNhat(ids, nam.batDau(), nam.ketThuc()).getOrDefault(id, 0);
        if (siSo < daXep) {
            throw new LoiNamHoc(409, "CAPACITY_TOO_SMALL", "siSoToiDa", "Sĩ số đã xếp lên đến " + daXep);
        }
        if (lopHocDao.suaSiSo(maLop, siSo, version) == 0) {
            throw new LoiNamHoc(409, "STALE_VERSION", "version", "Tải lại thông tin lớp trước khi sửa");
        }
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
                        lop.getPhien_ban(),
                        lop.getSi_so_toi_da()
                ))
                .toList();
        long total = lopHocDao.demTheoNam(maNamHoc, khoi, tenCanTim);
        return new TrangKetQua<>(items, total, page, size);

    }
    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public KetQuaTao tao(int maNamHoc, TaoLopHocRequest request){
        namHocWriteGuard.kiemTraNamHoc(maNamHoc);
        kiemTraNamHoc(maNamHoc, true);
        LopHoc lopHoc = new LopHoc();
        lopHoc.setMa_nam_hoc(maNamHoc);
        lopHoc.setTen(request.name().strip());
        lopHoc.setKhoi_lop(request.grade());
        lopHoc.setSi_so_toi_da(request.siSoToiDa() == null ? 45 : request.siSoToiDa());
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
