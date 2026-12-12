package com.example.highschool_management.service;

import com.example.highschool_management.dto.request.TiepNhanHangLoatRequest;
import com.example.highschool_management.dto.response.KetQuaTiepNhanHangLoat;
import org.springframework.web.multipart.MultipartFile;

public interface TiepNhanHangLoatService {
    KetQuaTiepNhanHangLoat tiepNhanHangLoat(long maNamHoc, TiepNhanHangLoatRequest request, String tenDangNhap);

    KetQuaTiepNhanHangLoat importExcel(long maNamHoc, MultipartFile file, String tenDangNhap);

    byte[] taiFileMau(String tenDangNhap);
}
