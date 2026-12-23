package com.example.highschool_management.service;

import com.example.highschool_management.dto.request.ApDungCotMauRequest;
import com.example.highschool_management.dto.request.CauHinhMonLopRequest;
import com.example.highschool_management.dto.request.LuuCotMauRequest;
import com.example.highschool_management.dto.response.CauHinhMonLopResponse;
import com.example.highschool_management.dto.response.CotMauResponse;
import com.example.highschool_management.dto.response.KetQuaApDungCotMau;
import com.example.highschool_management.dto.response.KetQuaLuuCotMau;

import java.util.List;

public interface CauHinhMonLopService {

    List<CotMauResponse> layMauCot(long termId, long subjectId);

    KetQuaApDungCotMau apDungCotMau(long termId, ApDungCotMauRequest request);

    KetQuaLuuCotMau luuCotMau(
            long termId, long subjectId, String code, LuuCotMauRequest request
    );

    void xoaCotMau(long termId, long subjectId, long slotId);

    CauHinhMonLopResponse layCauHinhLop(long classId, long termId);

    CauHinhMonLopResponse luuCauHinhLop(
            long classId, CauHinhMonLopRequest request
    );
}
