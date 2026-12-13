package com.example.highschool_management.service;

import com.example.highschool_management.dto.request.LocNhatKy;
import com.example.highschool_management.dto.response.NhatKyResponse;

public interface TraCuuNhatKyService {
    NhatKyResponse tim(String user, LocNhatKy filter);
    NhatKyResponse.ChiTiet chiTiet(String user, long id);
}
