package com.example.highschool_management.service;

import com.example.highschool_management.dto.request.CapNhatDiemRequest;
import com.example.highschool_management.dto.request.PhanLopRequest;
import com.example.highschool_management.dto.response.PhanLopResponse;
import java.time.LocalDate;
import java.util.List;

public interface PhanLopService {
    void capNhatDiem(long id, CapNhatDiemRequest request, String user);
    PhanLopResponse xemTruoc(PhanLopRequest request, String user);
    PhanLopResponse.KetQua xacNhan(PhanLopRequest request, String key, String user);
    List<PhanLopResponse.ThanhVien> danhSachLop(long classId, LocalDate asOf, String user);
}
