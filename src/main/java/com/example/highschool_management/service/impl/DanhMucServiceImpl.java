package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.DanhMucDao;
import com.example.highschool_management.dto.response.CanBoResponse;
import com.example.highschool_management.dto.response.MonHocResponse;
import com.example.highschool_management.dto.response.TrangKetQua;
import com.example.highschool_management.exception.LoiNamHoc;
import com.example.highschool_management.service.DanhMucService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@PreAuthorize("hasRole('ADMIN')")
public class DanhMucServiceImpl implements DanhMucService {

    private final DanhMucDao danhMucDao;

    public DanhMucServiceImpl(DanhMucDao danhMucDao) {
        this.danhMucDao = danhMucDao;
    }

    @Override
    public TrangKetQua<MonHocResponse> layMonHoc(String q, int page, int size) {
        long offset = tinhViTriBatDau(page, size);
        String tuKhoa = q.strip();

        return new TrangKetQua<>(
                danhMucDao.layMonHoc(tuKhoa, size, offset),
                danhMucDao.demMonHoc(tuKhoa),
                page,
                size
        );
    }

    @Override
    public TrangKetQua<CanBoResponse> layCanBo(String q, int page, int size) {
        long offset = tinhViTriBatDau(page, size);
        String tuKhoa = q.strip();

        return new TrangKetQua<>(
                danhMucDao.layCanBo(tuKhoa, size, offset),
                danhMucDao.demCanBo(tuKhoa),
                page,
                size
        );
    }

    private long tinhViTriBatDau(int page, int size) {
        if (page < 0) {
            throw new LoiNamHoc(422, "INVALID_PAGE", "page",
                    "Số trang phải từ 0 trở lên");
        }
        if (size < 1 || size > 100) {
            throw new LoiNamHoc(422, "INVALID_SIZE", "size",
                    "Số dòng mỗi trang phải từ 1 đến 100");
        }
        return (long) page * size;
    }
}