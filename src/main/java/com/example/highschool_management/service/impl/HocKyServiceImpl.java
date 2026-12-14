package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.HocKyDao;
import com.example.highschool_management.dto.request.TaoHocKyRequest;
import com.example.highschool_management.dto.response.HocKyResponse;
import com.example.highschool_management.dto.response.KetQuaTao;
import com.example.highschool_management.dto.response.TrangKetQua;
import com.example.highschool_management.exception.LoiNamHoc;
import com.example.highschool_management.model.HocKy;
import com.example.highschool_management.service.HocKyService;
import com.example.highschool_management.service.NamHocWriteGuard;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


@Service
public class HocKyServiceImpl implements HocKyService {
    private final HocKyDao hocKyDao;
    private final NamHocWriteGuard namHocWriteGuard;

    public HocKyServiceImpl(HocKyDao hocKyDao, NamHocWriteGuard namHocWriteGuard) {
        this.hocKyDao = hocKyDao;
        this.namHocWriteGuard = namHocWriteGuard;
    }


    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'OFFICE', 'TEACHER')")
    @Transactional(readOnly = true)
    public TrangKetQua<HocKyResponse> layTheoNam(int maNamHoc, int page, int size){
        if(page<0){
            throw new LoiNamHoc(422, "INVALID_PAGE", "page",
                    "Số trang phải từ 0 trở lên");
        }
        if (size < 1 || size > 100) {
            throw new LoiNamHoc(422, "INVALID_SIZE", "size",
                    "Số dòng mỗi trang phải từ 1 đến 100");
        }
        layNamHoc(maNamHoc, false);
        List<HocKy> cacKy = hocKyDao.layTheoNam(maNamHoc);
        //Một năm có tối đa 2 kì phân trang trên danh sách 2 kì
        var items = cacKy.stream()
                .skip((long) page * size)
                .limit(size)
                .map(ky -> new HocKyResponse(
                        ky.getMa_dinh_danh(),
                        ky.getMa_nam_hoc(),
                        ky.getSo_thu_tu_hoc_ky(),
                        ky.getNgay_bat_dau(),
                        ky.getNgay_ket_thuc(),
                        ky.getPhien_ban()
                ))
                .toList();

        return new TrangKetQua<>(items, cacKy.size(), page, size);

    }
    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public KetQuaTao tao(int maNamHoc, TaoHocKyRequest request) {
        var nam = layNamHoc(maNamHoc, true);
        namHocWriteGuard.kiemTraNamHoc(maNamHoc);

        if (!request.starts().isBefore(request.ends())) {
            throw new LoiNamHoc(422, "INVALID_DATE_RANGE", "ends",
                    "Ngày kết thúc học kỳ phải sau ngày bắt đầu");
        }
        if (request.starts().isBefore(nam.batDau())) {
            throw new LoiNamHoc(422, "TERM_OUTSIDE_YEAR", "starts",
                    "Học kỳ bắt đầu trước ngày bắt đầu năm học");
        }
        if (request.ends().isAfter(nam.ketThuc())) {
            throw new LoiNamHoc(422, "TERM_OUTSIDE_YEAR", "ends",
                    "Học kỳ kết thúc sau ngày kết thúc năm học");
        }

        List<HocKy> cacKy = hocKyDao.layTheoNam(maNamHoc);

        if (cacKy.stream().anyMatch(ky ->
                request.num().equals(ky.getSo_thu_tu_hoc_ky()))) {
            throw trungHocKy();
        }

        if (request.num() == 2) {
            var hocKyMot = cacKy.stream()
                    .filter(ky -> ky.getSo_thu_tu_hoc_ky() == 1)
                    .findFirst()
                    .orElseThrow(() -> new LoiNamHoc(409, "FIRST_TERM_REQUIRED", "num",
                            "Hãy khai báo học kỳ I trước học kỳ II"));

            if (!request.starts().isAfter(hocKyMot.getNgay_ket_thuc())) {
                throw new LoiNamHoc(422, "INVALID_TERM_ORDER", "starts",
                        "Học kỳ II phải bắt đầu sau ngày kết thúc học kỳ I");
            }
        } else {
            // Xử lý cả trường hợp dữ liệu nhập từ trước đã có riêng học kỳ II.
            for (HocKy ky : cacKy) {
                if (ky.getSo_thu_tu_hoc_ky() == 2
                        && !request.ends().isBefore(ky.getNgay_bat_dau())) {
                    throw new LoiNamHoc(422, "INVALID_TERM_ORDER", "ends",
                            "Học kỳ I phải kết thúc trước ngày bắt đầu học kỳ II");
                }
            }
        }

        HocKy hocKy = new HocKy();
        hocKy.setMa_nam_hoc(maNamHoc);
        hocKy.setSo_thu_tu_hoc_ky(request.num());
        hocKy.setNgay_bat_dau(request.starts());
        hocKy.setNgay_ket_thuc(request.ends());

        try {
            return new KetQuaTao(hocKyDao.them(hocKy), 1);
        } catch (DuplicateKeyException ex) {
            throw trungHocKy();
        }
    }
    private HocKyDao.KhoangNgayNamHoc layNamHoc(int maNamHoc, boolean khoaDeGhi) {
        return hocKyDao.timKhoangNgayNamHoc(maNamHoc, khoaDeGhi)
                .orElseThrow(() -> new LoiNamHoc(404, "YEAR_NOT_FOUND", "yearId",
                        "Không tìm thấy năm học"));
    }
    private LoiNamHoc trungHocKy() {
        return new LoiNamHoc(409, "TERM_ALREADY_EXISTS", "num",
                "Học kỳ này đã tồn tại trong năm học");
    }
}
