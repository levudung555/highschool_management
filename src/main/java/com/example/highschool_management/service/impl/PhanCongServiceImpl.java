package com.example.highschool_management.service.impl;


import com.example.highschool_management.dao.CauHinhMonLopDao;
import com.example.highschool_management.dao.PhanCongDao;
import com.example.highschool_management.dto.request.PhanCongChuNhiemRequest;
import com.example.highschool_management.dto.request.PhanCongGiangDayRequest;
import com.example.highschool_management.dto.response.KetQuaPhanCong;
import com.example.highschool_management.dto.response.PhanCongResponse;
import com.example.highschool_management.exception.LoiNamHoc;
import com.example.highschool_management.service.PhanCongService;
import com.example.highschool_management.service.NamHocWriteGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class PhanCongServiceImpl implements PhanCongService {
    private final PhanCongDao phanCongDao;
    private final CauHinhMonLopDao cauHinhMonLopDao;
    private final ObjectMapper objectMapper;
    private final NamHocWriteGuard namHocWriteGuard;

    @Override
    @Transactional(readOnly = true)
    public PhanCongResponse layPhanCong(long classId, long termId){
        kiemTraLopVaKy(classId, termId, false);
        var chuNghiem = phanCongDao.layChuNhiem(classId, termId).orElse(new PhanCongResponse.ChuNhiem(
                null,
                null,
                0
        ));
        var danhSachMon = phanCongDao.layDanhSachGiangDay(classId, termId);
        return new PhanCongResponse(classId, termId, chuNghiem, danhSachMon);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public KetQuaPhanCong phanCongChuNhiem(
            long classId,
            PhanCongChuNhiemRequest request,
            String tenDangNhap){
        long actorId = layNguoiThucHien(tenDangNhap);

        namHocWriteGuard.kiemTraHocKy(request.termId());
        kiemTraLopVaKy(classId, request.termId(), true);

        kiemTraCanBo(request.staffId(), "staffId");

        var phanCongCu = phanCongDao.layChuNhiem(classId, request.termId());

        String khoa = classId + "-" + request.termId();

        //TH1: Lớp chưa có giáo viên chủ nhiệm.
        if(phanCongCu.isEmpty()){
            if (request.version() != 0){
                throw loiPhienBan();
            }
            phanCongDao. themChuNhiem(classId, request.termId(), request.staffId());
            ghiNhatKy(actorId, "PHAN_CONG_CHU_NGHIEM", khoa, "CREATE", null, request.staffId(), request.reason());
            return new KetQuaPhanCong(
                    "Phân công giáo viên chủ nhiệm thành công",
                    1
            );
        }
        //TH2: Lớp đã có giáo viên chủ nhiệm
        var cu = phanCongCu.get();
        if(cu.version() != request.version()){
            throw loiPhienBan();
        }

        //Giáo viên được chọn vẫn là người đang chủ nghiệm
        if(Objects.equals(cu.staffId(), request.staffId())){
            return new KetQuaPhanCong(
                    "Giáo viên chủ nhiệm không thay đổi",
                    cu.version()
            );
        }
        if(!request.confirm()){
            throw new LoiNamHoc(
                    409,
                    "CONFIRM_REQUIRED",
                    "confirm",
                    "Giáo viên chủ nhiệm đã thay đổi, vui lòng xác nhận để tiếp tục"
            );
        }
        int soDong = phanCongDao.suaChuNhiem(classId, request.termId(), request.staffId(), request.version());
        if(soDong == 0){
            throw loiPhienBan();
        }
        ghiNhatKy(
                actorId,
                "PHAN_CONG_CHU_NGHIEM",
                khoa,
                "UPDATE",
                cu.staffId(),
                request.staffId(),
                request.reason()
        );
        return new KetQuaPhanCong(
                "Cập nhật giáo viên chủ nhiệm thành công",
                cu.version() + 1
        );
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public KetQuaPhanCong phanCongGiangDay(long offeringId, PhanCongGiangDayRequest request, String tenDangNhap){
        long actorId = layNguoiThucHien(tenDangNhap);

        var monLop = phanCongDao.khoaMonLop(offeringId).orElseThrow(()->
                new LoiNamHoc(
                404,
                "OFFERING_NOT_FOUND",
                "offeringId",
                "Không tìm thấy môn học với mã định danh: " + offeringId
        ));
        if(monLop.yearId() != monLop.termYearId()){
            throw new LoiNamHoc(
                    422,
                    "OFFERING_TERM_MISMATCH",
                    "offeringId",
                    "Môn học không thuộc học kỳ với mã định danh: " + monLop.termId()
            );
        }
        namHocWriteGuard.kiemTraHocKy(monLop.termId());
        if(monLop.version() != request.version()){
            throw loiPhienBan();
        }
        var giaoVienMoi = new LinkedHashSet<Long>();
        for(int i = 0; i< request.staffIds().size(); i++){
            Long staffId = request.staffIds().get(i);
            String field = "staffIds[" + i + "]";
            if(!giaoVienMoi.add(staffId)){
                throw new LoiNamHoc(
                        422,
                        "DUPLICATE_STAFF",
                        field,
                        "Danh sách giáo viên không được trùng lặp"
                );
            }
            kiemTraCanBo(staffId, field);
        }
        var giaoVienCu = new LinkedHashSet<Long>(phanCongDao.layMaGiaoVien(offeringId));
        if(giaoVienCu.equals(giaoVienMoi)){
            return new KetQuaPhanCong(
                    "Danh sách giáo viên giảng dạy không thay đổi",
                    monLop.version()
            );
        }
        // Gỡ những giáo viên đã bỏ chọn.
        for (Long staffId : giaoVienCu) {
            if (!giaoVienMoi.contains(staffId)) {
                phanCongDao.goGiaoVien(offeringId, staffId);
            }
        }

        // Thêm những giáo viên mới được chọn.
        for (Long staffId : giaoVienMoi) {
            if (!giaoVienCu.contains(staffId)) {
                phanCongDao.themGiaoVien(offeringId, staffId);
            }
        }

        phanCongDao.tangPhienBanMonLop(offeringId);

        ghiNhatKy(
                actorId,
                "PHAN_CONG_GIANG_DAY",
                String.valueOf(offeringId),
                "UPDATE",
                giaoVienCu,
                giaoVienMoi,
                request.reason()
        );

        return new KetQuaPhanCong(
                "Cập nhật phân công giảng dạy thành công",
                monLop.version() + 1
        );

    }

    private void kiemTraLopVaKy(long classId, long termId, boolean khoa){
        long namHocKy = cauHinhMonLopDao.timNamCuaKy(termId, khoa).orElseThrow(() -> new LoiNamHoc(
                404, "TERM_NOT_FOUND", "termId",
                "Không tìm thấy học kỳ với mã định danh: " + termId
        ));
        var lop = cauHinhMonLopDao.timLop(classId, khoa).orElseThrow(()-> new LoiNamHoc(
                404, "CLASS_NOT_FOUND", "classId",
                "Không tìm thấy lớp học với mã định danh: " + classId
        ));
        if(lop.namId() != namHocKy){
            throw  new LoiNamHoc(
                    422, "CLASS_TERM_MISMATCH", "classId",
                    "Lớp học không thuộc học kỳ với mã định danh: " + termId
            );
        }

    }
    private void kiemTraCanBo(long staffId, String field){
        if(!phanCongDao.tonTaiCanBo(staffId)){
            throw new LoiNamHoc(
                    404, "STAFF_NOT_FOUND", field,
                    "Không tìm thấy cán bộ với mã định danh: " + staffId
            );
        }
    }
    private long layNguoiThucHien(String tenDangNhap){
        return phanCongDao.timMaTaiKhoanAdmin(tenDangNhap)
                .orElseThrow(() -> new LoiNamHoc(
                        403,
                        "FORBIDDEN",
                        "account",
                        "Tài khoản không có quyền quản trị đang hoạt động"
                ));
    }
    private LoiNamHoc loiPhienBan(){
        return new LoiNamHoc(
                409,
                "VERSION_CONFLICT",
                "version",
                "Phiên bản đã thay đổi, vui lòng tải lại trang và thử lại"
        );
    }
    private void ghiNhatKy(
            long actorId,
            String loaiDoiTuong,
            String khoaDoiTuong,
            String thaoTac,
            Object truoc,
            Object sau,
            String lyDo
    ){
        var noiDung = new LinkedHashMap<String, Object>();
        noiDung.put("before", truoc);
        noiDung.put("after", sau);
        noiDung.put("reason", lyDo);
        String json = objectMapper.writeValueAsString(noiDung);
        //check
        phanCongDao.ghiNhatKy(
                actorId,
                loaiDoiTuong,
                khoaDoiTuong,
                thaoTac,
                json
        );
    }
}
