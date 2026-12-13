package com.example.highschool_management.dao;

import com.example.highschool_management.dto.request.LocNhatKy;
import com.example.highschool_management.dto.response.NhatKyResponse;
import java.util.Optional;

public interface TraCuuNhatKyDao {
    record PhamVi(long accountId, boolean admin) {}
    record BanGhi(NhatKyResponse.Dong entry, String json) {}

    NhatKyResponse tim(PhamVi scope, LocNhatKy filter);
    Optional<BanGhi> chiTiet(PhamVi scope, long id);
}
