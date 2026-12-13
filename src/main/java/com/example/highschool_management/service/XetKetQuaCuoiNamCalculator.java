package com.example.highschool_management.service;

import com.example.highschool_management.enums.MucKetQuaHocTap;
import com.example.highschool_management.enums.QuyetDinhCuoiNam;
import org.springframework.stereotype.Component;

@Component
public class XetKetQuaCuoiNamCalculator {
    public QuyetDinhCuoiNam xet(
            int khoi,
            MucKetQuaHocTap hocTap,
            MucKetQuaHocTap renLuyen,
            Integer tongBuoiNghi,
            boolean duDuLieu,
            boolean choDanhGiaLai) {
        if (choDanhGiaLai
                || !duDuLieu
                || hocTap == null
                || renLuyen == null
                || tongBuoiNghi == null) return QuyetDinhCuoiNam.PENDING;
        boolean dat =
                hocTap != MucKetQuaHocTap.CD
                        && renLuyen != MucKetQuaHocTap.CD
                        && tongBuoiNghi <= 45;
        if (!dat) return QuyetDinhCuoiNam.REPEAT;
        return khoi == 12 ? QuyetDinhCuoiNam.COMPLETE : QuyetDinhCuoiNam.PROMOTE;
    }
}
