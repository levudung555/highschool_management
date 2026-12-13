package com.example.highschool_management.service;

import com.example.highschool_management.dto.request.CreateDotNhapDiemRequest;
import com.example.highschool_management.dto.request.KhoaDotNhapDiemRequest;
import com.example.highschool_management.dto.request.LocDotNhapDiemRequest;
import com.example.highschool_management.dto.request.UpdateDotNhapDiemRequest;
import com.example.highschool_management.dto.response.*;
import com.example.highschool_management.enums.LoaiCotDiem;
import java.util.List;

public interface DotNhapDiemService {
    DotNhapDiemResponse taoDotNhapDiem(CreateDotNhapDiemRequest request);

    PhanTrangResponse<DanhSachDotNhapDiemResponse> layDanhSachDotNhapDiem(
            LocDotNhapDiemRequest request);

    ChiTietDotNhapDiemResponse layChiTietDotNhapDiem(Long id);

    DotNhapDiemResponse capNhatDotNhapDiem(Long id, UpdateDotNhapDiemRequest request);

    KhoaDotNhapDiemResponse khoaDotNhapDiem(Long id, KhoaDotNhapDiemRequest request);

    List<CotDiemResponse> layDanhSachCotDiem(Long maHocKy, LoaiCotDiem loai);
}
