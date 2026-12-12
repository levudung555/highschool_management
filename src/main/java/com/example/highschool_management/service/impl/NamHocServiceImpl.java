package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.NamHocDao;
import com.example.highschool_management.dto.request.TaoNamHocRequest;
import com.example.highschool_management.dto.response.KetQuaTao;
import com.example.highschool_management.dto.response.NamHocResponse;
import com.example.highschool_management.dto.response.TrangKetQua;
import com.example.highschool_management.exception.LoiNamHoc;
import com.example.highschool_management.model.NamHoc;
import com.example.highschool_management.service.NamHocService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NamHocServiceImpl implements NamHocService {

    private final NamHocDao namHocDao;

    public NamHocServiceImpl(NamHocDao namHocDao) {
        this.namHocDao = namHocDao;
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'OFFICE', 'TEACHER')")
    @Transactional(readOnly = true)
    public TrangKetQua<NamHocResponse> layDanhSach(int page, int size){
        if (page < 0) {
            throw new LoiNamHoc(
                    422, "INVALID_PAGE", "page",
                    "Số trang phải từ 0 trở lên"
            );
        }
        if (size < 1 || size > 100) {
            throw new LoiNamHoc(
                    422, "INVALID_SIZE", "size",
                    "Số dòng mỗi trang phải từ 1 đến 100"
            );
        }
        long viTriBatDau = (long) page * size;
        List<NamHocResponse> danhSach = namHocDao.layDanhSach(size, viTriBatDau).stream()
                .map(nam -> new NamHocResponse(
                        nam.getMa_dinh_danh(),
                        nam.getMa_nghiep_vu(),
                        nam.getNgay_bat_dau(),
                        nam.getNgay_ket_thuc(),
                        nam.getPhien_ban()
                ))
                .toList();
        return new TrangKetQua<>(danhSach, namHocDao.demTatCa(), page, size);
    }
    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public KetQuaTao tao(TaoNamHocRequest request) {
        if (!request.starts().isBefore(request.ends())) {
            throw new LoiNamHoc(
                    422, "INVALID_DATE_RANGE", "ends",
                    "Ngày kết thúc phải sau ngày bắt đầu"
            );
        }

        NamHoc namHoc = new NamHoc();
        namHoc.setMa_nghiep_vu(request.code().strip());
        namHoc.setNgay_bat_dau(request.starts());
        namHoc.setNgay_ket_thuc(request.ends());

        try {
            int maNamHoc = namHocDao.them(namHoc);
            return new KetQuaTao(maNamHoc, 1);
        } catch (DuplicateKeyException ex) {
            throw new LoiNamHoc(
                    409, "YEAR_CODE_EXISTS", "code",
                    "Mã năm học đã tồn tại"
            );
        }
    }
}
