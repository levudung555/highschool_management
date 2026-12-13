package com.example.highschool_management.service;

import com.example.highschool_management.dto.request.DiemDanhRequest;
import com.example.highschool_management.dto.request.KhoaDiemDanhRequest;
import com.example.highschool_management.dto.response.KhoaDiemDanhResponse;
import com.example.highschool_management.dto.response.PhieuDiemDanhResponse;

import java.time.LocalDate;

public interface DiemDanhService {
    PhieuDiemDanhResponse xem(long classId, LocalDate day, String shift, String user);
    PhieuDiemDanhResponse luu(DiemDanhRequest request, String user);
    KhoaDiemDanhResponse xemKhoa(long classId, LocalDate day, String shift, String user);
    KhoaDiemDanhResponse capNhatKhoa(KhoaDiemDanhRequest request, String user);
}
