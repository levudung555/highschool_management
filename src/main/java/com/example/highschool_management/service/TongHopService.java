package com.example.highschool_management.service;

import com.example.highschool_management.dto.request.ChotTongHopRequest;
import com.example.highschool_management.dto.request.TaoDanhGiaLaiRequest;
import com.example.highschool_management.dto.request.XemTruocTongHopRequest;
import com.example.highschool_management.dto.response.TongHopResponses;

public interface TongHopService {
    TongHopResponses.XemTruoc xemTruoc(XemTruocTongHopRequest request);

    TongHopResponses.Chot chot(ChotTongHopRequest request, String idempotencyKey);

    TongHopResponses.DanhGiaLai taoDanhGiaLai(TaoDanhGiaLaiRequest request);
}
