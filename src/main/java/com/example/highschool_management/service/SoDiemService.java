package com.example.highschool_management.service;

import com.example.highschool_management.dto.request.*;
import com.example.highschool_management.dto.response.*;
import java.util.List;

public interface SoDiemService {
    SoDiemResponse laySoDiem(LocSoDiemRequest request);

    LuuDiemResponse luuDiem(LuuDiemRequest request);

    List<PhanCongNhapDiemResponse> layPhanCongNhapDiem(LocPhanCongNhapDiemRequest request);

    List<DotNhapDiemPhuHopResponse> layDotNhapDiemPhuHop(LocDotNhapDiemPhuHopRequest request);
}
