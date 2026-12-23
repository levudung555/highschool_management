package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.CauHinhMonLopDao;
import com.example.highschool_management.dao.DanhMucDao;
import com.example.highschool_management.dto.request.ApDungCotMauRequest;
import com.example.highschool_management.dto.request.CauHinhMonLopRequest;
import com.example.highschool_management.dto.request.LuuCotMauRequest;
import com.example.highschool_management.dto.response.CauHinhMonLopResponse;
import com.example.highschool_management.dto.response.CotMauResponse;
import com.example.highschool_management.dto.response.KetQuaApDungCotMau;
import com.example.highschool_management.dto.response.KetQuaLuuCotMau;
import com.example.highschool_management.exception.LoiNamHoc;
import com.example.highschool_management.service.CauHinhMonLopService;
import com.example.highschool_management.service.NamHocWriteGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('ROLE_ADMIN')")
public class CauHinhMonLopServiceImpl implements CauHinhMonLopService {
    private final CauHinhMonLopDao dao;
    private final DanhMucDao danhMucDao;
    private final NamHocWriteGuard namHocWriteGuard;

    @Override
    @Transactional(readOnly = true)
    public List<CotMauResponse> layMauCot(long termId, long subjectId){
        layNamCuaKy(termId, false);
        kiemTraMon(subjectId);
        return dao.layMauCot(termId, subjectId);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public KetQuaApDungCotMau apDungCotMau(long termId, ApDungCotMauRequest request) {
        namHocWriteGuard.kiemTraHocKy(termId);
        layNamCuaKy(termId, true);
        int soCotMoi = 0;
        int soMonCapNhat = 0;
        Set<Long> lopCapNhat = new LinkedHashSet<>();
        for (var mon : danhMucDao.layMonHoc("", Integer.MAX_VALUE, 0)) {
            var cotHienCo = dao.layMauCot(termId, mon.id());
            int soCotThem = 0;
            for (String mau : List.of("TX1", "TX2", "GK", "CK")) {
                if (!request.codes().contains(mau) || daCoCot(cotHienCo, mau)) continue;

                String loai = mau.startsWith("TX") ? "TX" : mau;
                String maCot = mau + "_" + mon.code() + "_" + termId;
                luuCot(termId, mon.id(), maCot, loai);
                soCotThem++;
            }
            if (soCotThem > 0) {
                soCotMoi += soCotThem;
                soMonCapNhat++;
                boSungCotChoLop(termId, mon.id(), lopCapNhat);
            }
        }
        lopCapNhat.forEach(dao::tangPhienBanLop);
        return new KetQuaApDungCotMau(soCotMoi, soMonCapNhat);
    }

    private boolean daCoCot(List<CotMauResponse> cacCot, String mau) {
        // Mỗi môn chỉ cần một GK và một CK, kể cả cột có mã tự đặt.
        if (!mau.startsWith("TX")) {
            return cacCot.stream().anyMatch(cot -> mau.equals(cot.kind()));
        }
        for (var cot : cacCot) {
            if (!"TX".equals(cot.kind())) continue;
            // Nhận cả TX1, TX1_MH01_19 và TX 1, tránh nhầm TX10 với TX1.
            String ma = cot.code().strip().toUpperCase(Locale.ROOT).replaceFirst("^TX[ _-]*0*", "TX");
            if (ma.split("[ _-]", 2)[0].equals(mau)) return true;
        }
        return false;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public KetQuaLuuCotMau luuCotMau(long termId, long subjectId, String code, LuuCotMauRequest request){
        namHocWriteGuard.kiemTraHocKy(termId);
        String maCot = code.strip();
        if(maCot.isEmpty() || maCot.length() > 255){
            throw new LoiNamHoc(422, "INVALID_SLOT_CODE", "code",
                    "Mã cột phải từ 1 đến 255 ký tự");
        }

        layNamCuaKy(termId, true);
        kiemTraMon(subjectId);
        CotMauResponse cotMau = luuCot(termId, subjectId, maCot, request.kind());
        Set<Long> lopCapNhat = new LinkedHashSet<>();
        boSungCotChoLop(termId, subjectId, lopCapNhat);
        lopCapNhat.forEach(dao::tangPhienBanLop);
        return new KetQuaLuuCotMau(cotMau.slotId(), cotMau.code(), cotMau.kind(), lopCapNhat.size());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void xoaCotMau(long termId, long subjectId, long slotId) {
        namHocWriteGuard.kiemTraHocKy(termId);
        layNamCuaKy(termId, true);
        kiemTraMon(subjectId);
        var lopBiAnhHuong = dao.xoaCotMau(termId, subjectId, slotId);
        lopBiAnhHuong.forEach(dao::tangPhienBanLop);
    }

    private CotMauResponse luuCot(long termId, long subjectId, String maCot, String loai) {
        var cotMau = dao.layHoacTaoCot(termId, subjectId, maCot, loai);
        if (!cotMau.kind().equals(loai)) {
            throw new LoiNamHoc(409, "SLOT_KIND_CONFLICT", "kind",
                    "Cột " + maCot + " đã tồn tại với loại " + cotMau.kind());
        }
        return cotMau;
    }

    private void boSungCotChoLop(long termId, long subjectId, Set<Long> lopCapNhat) {
        for (var lop : dao.layLopDangHoc(termId, subjectId)) {
            if (dao.boSungCotConThieu(lop.offeringId()) > 0) {
                lopCapNhat.add(lop.lopId());
            }
        }
    }
    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public CauHinhMonLopResponse layCauHinhLop(long classId, long termId){
        var lop = kiemTraLopVaKy(classId, termId, false);
        return new CauHinhMonLopResponse(
                classId, termId, lop.version(), dao.docCauHinh(classId, termId)
        );
    }
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CauHinhMonLopResponse luuCauHinhLop(long classId, CauHinhMonLopRequest request){
        long termId = request.termId();
        namHocWriteGuard.kiemTraHocKy(termId);
        var lop = kiemTraLopVaKy(classId, termId, true);

        if(lop.version() != request.version()){
            throw new LoiNamHoc(409, "VERSION_MISMATCH", "version",
                    "Cấu hình lớp đã thay đổi. Hãy tải lại trước khi lưu");
        }
        Set<Long> monCanGan = kiemTraDanhSachMon(request);
        var cacMonCu = dao.docCauHinh(classId, termId);
        boolean thayDoi = false;
        for(var monCu : cacMonCu){
            if(monCanGan.remove(monCu.subjectId())){
                if(dao.boSungCotConThieu(monCu.offeringId()) > 0){
                    thayDoi = true;
                }
            }else {
                //môn có trong DB nhưng không có trong danh sách gửi lên
                dao.goMonKhoiLop(monCu.offeringId());
                thayDoi = true;
            }
        }
        //chỉ còn các môn lớp chưa từng được gán trong kỳ này
        for (long monId:monCanGan){
            long offeringId = dao.themMonVaoLop(classId, termId, monId);
            dao.boSungCotConThieu(offeringId);
            thayDoi = true;
        }
        int version = lop.version();
        if (thayDoi){
            dao.tangPhienBanLop(classId);
            version++;
        }
        return new CauHinhMonLopResponse(classId, termId, version, dao.docCauHinh(classId, termId));
    }
    private Set<Long> kiemTraDanhSachMon(CauHinhMonLopRequest request){
        var cacMon = new LinkedHashSet<Long>();
        for(int i = 0; i<request.items().size(); i++){
            long monId = request.items().get(i).subjectId();
            String field = "items[" + i + "].subjectId";
            if(!cacMon.add(monId)){
                throw new LoiNamHoc(422, "DUPLICATE_SUBJECT", field,
                        "Danh sách môn học có môn bị trùng");
            }
            if(!dao.tonTaiMon(monId)){
                throw new LoiNamHoc(404, "SUBJECT_NOT_FOUND", field,
                        "Không tìm thấy môn học");
            }

        }
        return cacMon;
    }
    private CauHinhMonLopDao.Lop kiemTraLopVaKy(long classId, long termId, boolean khoa){
        long namCuaKy = layNamCuaKy(termId, khoa);
        var lop = dao.timLop(classId, khoa).orElseThrow(() -> new LoiNamHoc(
                404, "CLASS_NOT_FOUND", "classId", "Không tìm thấy lớp học"
        ));
        if(lop.namId() != namCuaKy){
            throw new LoiNamHoc(
                    422, "CLASS_TERM_MISMATCH", "classId",
                    "Lớp học không thuộc năm học của học kỳ"
            );
        }
        return lop;

    }
    private long layNamCuaKy(long termId, boolean khoa) {
        return dao.timNamCuaKy(termId, khoa)
                .orElseThrow(() -> new LoiNamHoc(
                        404, "TERM_NOT_FOUND", "termId", "Không tìm thấy học kỳ"
                ));
    }
    private void kiemTraMon(long subjectId) {
        if (!dao.tonTaiMon(subjectId)) {
            throw new LoiNamHoc(
                    404, "SUBJECT_NOT_FOUND", "subjectId", "Không tìm thấy môn học"
            );
        }
    }

}

