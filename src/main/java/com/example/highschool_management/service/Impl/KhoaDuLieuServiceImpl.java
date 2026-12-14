package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.KhoaDuLieuDao;
import com.example.highschool_management.dao.NhatKyThayDoiDao;
import com.example.highschool_management.dto.request.KhoaCotDiemRequest;
import com.example.highschool_management.dto.request.KhoaRenLuyenRequest;
import com.example.highschool_management.dto.request.TrangThaiKhoaCotDiemRequest;
import com.example.highschool_management.dto.response.CapNhatKhoaCotDiemResponse;
import com.example.highschool_management.dto.response.KhoaCotDiemResponse;
import com.example.highschool_management.dto.response.KhoaDuLieuResponse;
import com.example.highschool_management.dto.response.KhoaRenLuyenResponse;
import com.example.highschool_management.exception.AppException;
import com.example.highschool_management.exception.ErrorCode;
import com.example.highschool_management.mapper.KhoaDuLieuMapper;
import com.example.highschool_management.service.KhoaDuLieuService;
import com.example.highschool_management.service.NamHocWriteGuard;
import com.example.highschool_management.validator.KhoaDuLieuValidator;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class KhoaDuLieuServiceImpl implements KhoaDuLieuService {
    private final KhoaDuLieuDao dao;
    private final NhatKyThayDoiDao auditDao;
    private final KhoaDuLieuValidator validator;
    private final KhoaDuLieuMapper mapper;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final NamHocWriteGuard namHocWriteGuard;

    @Override
    @Transactional(readOnly = true)
    public KhoaDuLieuResponse layCauHinh(Long maLop, Long maHocKy) {
        validateIds(maLop, maHocKy);
        KhoaDuLieuDao.ThongTinLopHocKy info = validator.lopHocKy(maLop, maHocKy);
        return mapper.toResponse(
                info,
                dao.layCotDiemTrongLopVaHocKy(maLop, maHocKy),
                dao.layTrangThaiKhoaRenLuyen(maLop, maHocKy).orElse(null));
    }

    @Override
    @Transactional
    public CapNhatKhoaCotDiemResponse capNhatKhoaCotDiem(KhoaCotDiemRequest request) {
        if (request == null) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        validateIds(request.getMaLop(), request.getMaHocKy());
        validator.lopHocKy(request.getMaLop(), request.getMaHocKy());
        namHocWriteGuard.kiemTraHocKy(request.getMaHocKy());
        List<TrangThaiKhoaCotDiemRequest> items = validator.cotDiem(request);
        List<Long> ids =
                items.stream().map(TrangThaiKhoaCotDiemRequest::getMaCotDiemApDungChoLop).toList();

        if (dao.demCotDiemApDungTonTai(ids) != ids.size()) {
            throw new AppException(ErrorCode.COT_DIEM_KHONG_HOP_LE);
        }
        Map<Long, KhoaDuLieuDao.CotDiemKhoaData> inScope = new LinkedHashMap<>();
        dao.layCotDiemKhoaTheoPhamVi(request.getMaLop(), request.getMaHocKy(), ids)
                .forEach(row -> inScope.put(row.maCotDiemApDungChoLop(), row));
        if (inScope.size() != ids.size()) {
            throw new AppException(ErrorCode.COT_DIEM_SAI_PHAM_VI);
        }

        Map<Long, KhoaDuLieuDao.TrangThaiKhoaCotDiemData> current =
                dao.layTrangThaiKhoaCotDiem(ids);
        List<KhoaCotDiemResponse> results = new ArrayList<>();
        int changed = 0;

        for (TrangThaiKhoaCotDiemRequest item : items) {
            long id = item.getMaCotDiemApDungChoLop();
            KhoaDuLieuDao.TrangThaiKhoaCotDiemData stored = current.get(id);
            boolean oldLocked = stored != null && Boolean.TRUE.equals(stored.dangKhoa());
            int version = stored == null || stored.phienBan() == null ? 0 : stored.phienBan();
            checkVersion(item.getPhienBan(), version);

            boolean newLocked = item.getDangKhoa();
            if (oldLocked != newLocked) {
                int nextVersion = stored == null ? 1 : version + 1;
                persistColumnLock(id, stored, version, newLocked);
                audit(
                        "KHOA_COT_DIEM",
                        Long.toString(id),
                        newLocked ? "KHOA_COT_DIEM" : "MO_KHOA_COT_DIEM",
                        Map.of(
                                "ma_lop",
                                request.getMaLop(),
                                "ma_hoc_ky",
                                request.getMaHocKy(),
                                "ma_cot_diem_ap_dung_cho_lop",
                                id,
                                "phien_ban_truoc",
                                version,
                                "dang_khoa_truoc",
                                oldLocked,
                                "phien_ban_sau",
                                nextVersion,
                                "dang_khoa_sau",
                                newLocked,
                                "ly_do",
                                validator.lyDo(request.getLyDo())));
                stored = new KhoaDuLieuDao.TrangThaiKhoaCotDiemData(newLocked, nextVersion);
                current.put(id, stored);
                changed++;
            }

            KhoaDuLieuDao.CotDiemKhoaData column = inScope.get(id);
            results.add(
                    mapper.toCotDiem(
                            new KhoaDuLieuDao.CotDiemKhoaData(
                                    column.maMonHoc(),
                                    column.tenMonHoc(),
                                    column.maCotDiemApDungChoLop(),
                                    column.maCotDiem(),
                                    column.maNghiepVu(),
                                    column.loai(),
                                    stored == null ? oldLocked : stored.dangKhoa(),
                                    stored == null ? version : stored.phienBan())));
        }

        return CapNhatKhoaCotDiemResponse.builder()
                .maLop(request.getMaLop())
                .maHocKy(request.getMaHocKy())
                .soLuongYeuCau(items.size())
                .soLuongCapNhat(changed)
                .soLuongKhongThayDoi(items.size() - changed)
                .danhSachCotDiem(results)
                .build();
    }

    @Override
    @Transactional
    public KhoaRenLuyenResponse capNhatKhoaRenLuyen(KhoaRenLuyenRequest request) {
        if (request == null) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        validateIds(request.getMaLop(), request.getMaHocKy());
        validator.lopHocKy(request.getMaLop(), request.getMaHocKy());
        namHocWriteGuard.kiemTraHocKy(request.getMaHocKy());
        validator.renLuyen(request);

        KhoaDuLieuDao.TrangThaiKhoaRenLuyenData stored =
                dao.layTrangThaiKhoaRenLuyen(request.getMaLop(), request.getMaHocKy()).orElse(null);
        int version = stored == null || stored.phienBan() == null ? 0 : stored.phienBan();
        checkVersion(request.getPhienBan(), version);

        boolean oldComment = stored != null && Boolean.TRUE.equals(stored.khoaNhanXet());
        boolean oldRating = stored != null && Boolean.TRUE.equals(stored.khoaMucRenLuyen());
        boolean newComment =
                request.getKhoaNhanXet() == null ? oldComment : request.getKhoaNhanXet();
        boolean newRating =
                request.getKhoaMucRenLuyen() == null ? oldRating : request.getKhoaMucRenLuyen();

        if (oldComment != newComment || oldRating != newRating) {
            int nextVersion = stored == null ? 1 : version + 1;
            persistConductLock(request, stored, version, newComment, newRating);
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("ma_lop", request.getMaLop());
            detail.put("ma_hoc_ky", request.getMaHocKy());
            detail.put("phien_ban_truoc", version);
            detail.put("khoa_nhan_xet_truoc", oldComment);
            detail.put("khoa_muc_ren_luyen_truoc", oldRating);
            detail.put("phien_ban_sau", nextVersion);
            detail.put("khoa_nhan_xet_sau", newComment);
            detail.put("khoa_muc_ren_luyen_sau", newRating);
            detail.put("ly_do", validator.lyDo(request.getLyDo()));

            if (oldComment != newComment) {
                audit(
                        "KHOA_DANH_GIA_REN_LUYEN",
                        request.getMaLop() + ":" + request.getMaHocKy(),
                        newComment ? "KHOA_NHAN_XET_REN_LUYEN" : "MO_KHOA_NHAN_XET_REN_LUYEN",
                        detail);
            }
            if (oldRating != newRating) {
                audit(
                        "KHOA_DANH_GIA_REN_LUYEN",
                        request.getMaLop() + ":" + request.getMaHocKy(),
                        newRating ? "KHOA_MUC_REN_LUYEN" : "MO_KHOA_MUC_REN_LUYEN",
                        detail);
            }
            stored =
                    new KhoaDuLieuDao.TrangThaiKhoaRenLuyenData(newComment, newRating, nextVersion);
        }

        return mapper.toRenLuyen(request.getMaLop(), request.getMaHocKy(), stored);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean dangKhoaCotDiem(Long maCotDiemApDungChoLop) {
        if (maCotDiemApDungChoLop == null || maCotDiemApDungChoLop <= 0) {
            return false;
        }
        KhoaDuLieuDao.TrangThaiKhoaCotDiemData state =
                dao.layTrangThaiKhoaCotDiem(List.of(maCotDiemApDungChoLop))
                        .get(maCotDiemApDungChoLop);
        return state != null && Boolean.TRUE.equals(state.dangKhoa());
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, Boolean> trangThaiKhoaCotDiem(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return Map.of();
        Map<Long, KhoaDuLieuDao.TrangThaiKhoaCotDiemData> stored = dao.layTrangThaiKhoaCotDiem(ids);
        Map<Long, Boolean> result = new LinkedHashMap<>();
        for (Long id : ids) {
            KhoaDuLieuDao.TrangThaiKhoaCotDiemData state = stored.get(id);
            result.put(id, state != null && Boolean.TRUE.equals(state.dangKhoa()));
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public void kiemTraKhoaCotDiem(Long maCotDiemApDungChoLop) {
        if (dangKhoaCotDiem(maCotDiemApDungChoLop)) {
            throw new AppException(ErrorCode.COT_DIEM_DA_KHOA);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean dangKhoaNhanXet(Long maLop, Long maHocKy) {
        return Boolean.TRUE.equals(layTrangThaiRenLuyen(maLop, maHocKy).getKhoaNhanXet());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean dangKhoaMucRenLuyen(Long maLop, Long maHocKy) {
        return Boolean.TRUE.equals(layTrangThaiRenLuyen(maLop, maHocKy).getKhoaMucRenLuyen());
    }

    @Override
    @Transactional(readOnly = true)
    public void kiemTraKhoaRenLuyen(
            Long maLop, Long maHocKy, boolean thayDoiNhanXet, boolean thayDoiMucRenLuyen) {
        KhoaRenLuyenResponse state = layTrangThaiRenLuyen(maLop, maHocKy);
        if (thayDoiNhanXet && Boolean.TRUE.equals(state.getKhoaNhanXet())) {
            throw new AppException(ErrorCode.NHAN_XET_DA_KHOA);
        }
        if (thayDoiMucRenLuyen && Boolean.TRUE.equals(state.getKhoaMucRenLuyen())) {
            throw new AppException(ErrorCode.MUC_REN_LUYEN_DA_KHOA);
        }
    }

    private KhoaRenLuyenResponse layTrangThaiRenLuyen(Long maLop, Long maHocKy) {
        if (maLop == null || maLop <= 0 || maHocKy == null || maHocKy <= 0) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        validator.lopHocKy(maLop, maHocKy);
        return mapper.toRenLuyen(
                maLop, maHocKy, dao.layTrangThaiKhoaRenLuyen(maLop, maHocKy).orElse(null));
    }

    private void persistColumnLock(
            long id, KhoaDuLieuDao.TrangThaiKhoaCotDiemData stored, int version, boolean locked) {
        try {
            if (stored == null) {
                dao.taoKhoaCotDiem(id, locked);
            } else if (!dao.capNhatKhoaCotDiem(id, version, locked)) {
                throw new AppException(ErrorCode.PHIEN_BAN_KHOA_XUNG_DOT);
            }
        } catch (DuplicateKeyException exception) {
            throw new AppException(ErrorCode.PHIEN_BAN_KHOA_XUNG_DOT);
        }
    }

    private void persistConductLock(
            KhoaRenLuyenRequest request,
            KhoaDuLieuDao.TrangThaiKhoaRenLuyenData stored,
            int version,
            boolean comment,
            boolean rating) {
        try {
            if (stored == null) {
                dao.taoKhoaRenLuyen(request.getMaLop(), request.getMaHocKy(), comment, rating);
            } else if (!dao.capNhatKhoaRenLuyen(
                    request.getMaLop(), request.getMaHocKy(), version, comment, rating)) {
                throw new AppException(ErrorCode.PHIEN_BAN_KHOA_XUNG_DOT);
            }
        } catch (DuplicateKeyException exception) {
            throw new AppException(ErrorCode.PHIEN_BAN_KHOA_XUNG_DOT);
        }
    }

    private void audit(String type, String id, String action, Map<String, Object> payload) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || authentication.getName() == null
                || authentication.getName().isBlank()) {
            throw new AppException(ErrorCode.AUTHENTICATION_FAILED);
        }
        auditDao.ghiTaiKhoanTheoTenDangNhap(
                authentication.getName(),
                Instant.now(clock),
                type,
                id,
                action,
                objectMapper.writeValueAsString(payload));
    }

    private void checkVersion(Integer expected, int actual) {
        if (expected == null || expected != actual) {
            throw new AppException(ErrorCode.PHIEN_BAN_KHOA_XUNG_DOT);
        }
    }

    private void validateIds(Long maLop, Long maHocKy) {
        if (maLop == null || maLop <= 0 || maHocKy == null || maHocKy <= 0) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
    }
}
