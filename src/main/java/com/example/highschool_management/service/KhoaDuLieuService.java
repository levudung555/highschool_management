package com.example.highschool_management.service;

import com.example.highschool_management.dto.request.KhoaCotDiemRequest;
import com.example.highschool_management.dto.request.KhoaRenLuyenRequest;
import com.example.highschool_management.dto.response.CapNhatKhoaCotDiemResponse;
import com.example.highschool_management.dto.response.KhoaDuLieuResponse;
import com.example.highschool_management.dto.response.KhoaRenLuyenResponse;
import java.util.List;
import java.util.Map;

public interface KhoaDuLieuService {
    KhoaDuLieuResponse layCauHinh(Long maLop, Long maHocKy);

    CapNhatKhoaCotDiemResponse capNhatKhoaCotDiem(KhoaCotDiemRequest request);

    KhoaRenLuyenResponse capNhatKhoaRenLuyen(KhoaRenLuyenRequest request);

    boolean dangKhoaCotDiem(Long maCotDiemApDungChoLop);

    Map<Long, Boolean> trangThaiKhoaCotDiem(List<Long> maCotDiemApDungChoLop);

    void kiemTraKhoaCotDiem(Long maCotDiemApDungChoLop);

    boolean dangKhoaNhanXet(Long maLop, Long maHocKy);

    boolean dangKhoaMucRenLuyen(Long maLop, Long maHocKy);

    void kiemTraKhoaRenLuyen(
            Long maLop, Long maHocKy, boolean thayDoiNhanXet, boolean thayDoiMucRenLuyen);
}
