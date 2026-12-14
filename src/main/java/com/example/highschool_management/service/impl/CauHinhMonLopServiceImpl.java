package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.CauHinhMonLopDao;
import com.example.highschool_management.dto.request.CauHinhMonLopRequest;
import com.example.highschool_management.dto.request.LuuCotMauRequest;
import com.example.highschool_management.dto.response.CauHinhMonLopResponse;
import com.example.highschool_management.dto.response.CotMauResponse;
import com.example.highschool_management.dto.response.KetQuaLuuCotMau;
import com.example.highschool_management.exception.LoiNamHoc;
import com.example.highschool_management.service.CauHinhMonLopService;
import com.example.highschool_management.service.NamHocWriteGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('ROLE_ADMIN')")
public class CauHinhMonLopServiceImpl implements CauHinhMonLopService {
    private final CauHinhMonLopDao dao;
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
    public KetQuaLuuCotMau luuCotMau(long termId, long subjectId, String code, LuuCotMauRequest request){
        namHocWriteGuard.kiemTraHocKy(termId);
        String maCot = code.strip();
        if(maCot.isEmpty() || maCot.length() > 255){
            throw new LoiNamHoc(422, "INVALID_SLOT_CODE", "code",
                    "Mã cột phải từ 1 đến 255 ký tự");
        }

        layNamCuaKy(termId, true);
        kiemTraMon(subjectId);
        CotMauResponse cotMau = dao.layHoacTaoCot(termId, subjectId, maCot, request.kind());
        if (!cotMau.kind().equals(request.kind())) {
            throw new LoiNamHoc(409, "SLOT_KIND_CONFLICT", "kind",
                    "Cột " + maCot + " đã tồn tại với loại " + cotMau.kind());
        }

        int soLopDaCapNhat = 0;
        for(var lop : dao.layLopDangHoc(termId, subjectId)){
            int soLienKetMoi = dao.boSungCotConThieu(lop.offeringId());
            if(soLienKetMoi > 0){
                dao.tangPhienBanLop(lop.lopId());
                soLopDaCapNhat++;
            }
        }
        return new KetQuaLuuCotMau(cotMau.slotId(), cotMau.code(), cotMau.kind(), soLopDaCapNhat);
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

