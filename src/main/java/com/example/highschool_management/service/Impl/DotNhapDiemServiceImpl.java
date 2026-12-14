package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.DotNhapDiemDao;
import com.example.highschool_management.dao.NhatKyThayDoiDao;
import com.example.highschool_management.dto.request.CreateDotNhapDiemRequest;
import com.example.highschool_management.dto.request.KhoaDotNhapDiemRequest;
import com.example.highschool_management.dto.request.LocDotNhapDiemRequest;
import com.example.highschool_management.dto.request.UpdateDotNhapDiemRequest;
import com.example.highschool_management.dto.response.*;
import com.example.highschool_management.enums.TrangThaiDotNhapDiem;
import com.example.highschool_management.exception.AppException;
import com.example.highschool_management.exception.ErrorCode;
import com.example.highschool_management.mapper.DotNhapDiemMapper;
import com.example.highschool_management.model.DotNhapDiem;
import com.example.highschool_management.service.DieuKienNhapDiemService;
import com.example.highschool_management.service.DotNhapDiemService;
import com.example.highschool_management.service.NamHocWriteGuard;
import com.example.highschool_management.validator.DotNhapDiemValidator;
import java.time.*;
import java.util.*;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
@Transactional
public class DotNhapDiemServiceImpl implements DotNhapDiemService, DieuKienNhapDiemService {
    private final DotNhapDiemDao dotNhapDiemDao;
    private final NhatKyThayDoiDao nhatKyThayDoiDao;
    private final DotNhapDiemMapper mapper;
    private final DotNhapDiemValidator validator;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final NamHocWriteGuard namHocWriteGuard;

    @Override
    public DotNhapDiemResponse taoDotNhapDiem(CreateDotNhapDiemRequest request) {
        long maHocKy = request.getMaHocKy();
        namHocWriteGuard.kiemTraHocKy(maHocKy);
        if (!dotNhapDiemDao.hocKyTonTai(maHocKy))
            throw new AppException(ErrorCode.HOC_KY_NOT_FOUND);
        String ten = validator.ten(request.getTen());
        if (dotNhapDiemDao.tenDaTonTai(maHocKy, ten, null))
            throw new AppException(ErrorCode.DOT_NHAP_DIEM_TRUNG_TEN);
        LocalDate batDau =
                request.getNgayBatDau() == null ? LocalDate.now(clock) : request.getNgayBatDau();
        validator.thoiGian(batDau, request.getNgayKetThuc());
        validator.danhSachCotDiem(request.getDanhSachCotDiem(), maHocKy);
        DotNhapDiem d = new DotNhapDiem();
        d.setPhien_ban(1);
        d.setMa_hoc_ky(Math.toIntExact(maHocKy));
        d.setTen(ten);
        d.setNgay_bat_dau(batDau);
        d.setNgay_ket_thuc(request.getNgayKetThuc());
        d.setDang_khoa(false);
        d.setCho_phep_nhap_sau_han(Boolean.TRUE.equals(request.getChoPhepNhapSauHan()));
        d = dotNhapDiemDao.tao(d);
        dotNhapDiemDao.themCotDiem(d.getMa_dinh_danh(), request.getDanhSachCotDiem());
        ghiNhatKy(
                d.getMa_dinh_danh(),
                "TAO_DOT_NHAP_DIEM",
                Map.of("sau", snapshot(d, request.getDanhSachCotDiem())));
        return mapper.toResponse(d, request.getDanhSachCotDiem(), xacDinhTrangThai(d));
    }

    @Override
    public PhanTrangResponse<DanhSachDotNhapDiemResponse> layDanhSachDotNhapDiem(
            LocDotNhapDiemRequest request) {
        if (request.getTrang() == null
                || request.getTrang() < 0
                || request.getKichThuoc() == null
                || request.getKichThuoc() < 1
                || request.getKichThuoc() > 100)
            throw new AppException(ErrorCode.THAM_SO_PHAN_TRANG_KHONG_HOP_LE);
        if (request.getTuKhoa() != null && request.getTuKhoa().length() > 200)
            throw new AppException(ErrorCode.INVALID_KEY);
        LocalDate today = LocalDate.now(clock);
        long total = dotNhapDiemDao.demDotNhapDiem(request, today);
        int offset = Math.multiplyExact(request.getTrang(), request.getKichThuoc());
        List<DotNhapDiem> rows = dotNhapDiemDao.timDanhSach(request, today, offset);
        List<Long> ids = rows.stream().map(d -> d.getMa_dinh_danh().longValue()).toList();
        List<Integer> counts = dotNhapDiemDao.demCotDiemTheoDot(ids);
        List<DanhSachDotNhapDiemResponse> items =
                IntStream.range(0, rows.size())
                        .mapToObj(
                                i ->
                                        mapper.toDanhSach(
                                                rows.get(i),
                                                counts.get(i),
                                                xacDinhTrangThai(rows.get(i))))
                        .toList();
        long pages = (total + request.getKichThuoc() - 1) / request.getKichThuoc();
        return PhanTrangResponse.<DanhSachDotNhapDiemResponse>builder()
                .items(items)
                .trang(request.getTrang())
                .kichThuoc(request.getKichThuoc())
                .tongSoBanGhi(total)
                .tongSoTrang(Math.toIntExact(pages))
                .build();
    }

    @Override
    public ChiTietDotNhapDiemResponse layChiTietDotNhapDiem(Long id) {
        DotNhapDiemDao.DotNhapDiemChiTietData detail =
                dotNhapDiemDao
                        .timChiTiet(id)
                        .orElseThrow(() -> new AppException(ErrorCode.DOT_NHAP_DIEM_NOT_FOUND));
        ChiTietDotNhapDiemResponse response =
                mapper.toChiTiet(
                        detail.dotNhapDiem(),
                        detail.maNamHoc(),
                        detail.namHoc(),
                        detail.soThuTuHocKy(),
                        detail.cotDiemRows());
        response.setTrangThai(xacDinhTrangThai(detail.dotNhapDiem()));
        return response;
    }

    @Override
    public DotNhapDiemResponse capNhatDotNhapDiem(Long id, UpdateDotNhapDiemRequest request) {
        DotNhapDiem d =
                dotNhapDiemDao
                        .timTheoId(id, true)
                        .orElseThrow(() -> new AppException(ErrorCode.DOT_NHAP_DIEM_NOT_FOUND));
        namHocWriteGuard.kiemTraHocKy(d.getMa_hoc_ky());
        kiemTraPhienBan(d, request.getPhienBan());
        List<Long> cu = dotNhapDiemDao.layIdCotDiem(id);
        Map<String, Object> truoc = snapshot(d, cu);
        String ten = request.getTen() == null ? d.getTen() : validator.ten(request.getTen());
        LocalDate batDau =
                request.getNgayBatDau() == null ? d.getNgay_bat_dau() : request.getNgayBatDau();
        LocalDate ketThuc =
                request.getNgayKetThuc() == null ? d.getNgay_ket_thuc() : request.getNgayKetThuc();
        validator.thoiGian(batDau, ketThuc);
        if (!ten.equals(d.getTen()) && dotNhapDiemDao.tenDaTonTai(d.getMa_hoc_ky(), ten, id))
            throw new AppException(ErrorCode.DOT_NHAP_DIEM_TRUNG_TEN);
        List<Long> moi = request.getDanhSachCotDiem() == null ? cu : request.getDanhSachCotDiem();
        if (request.getDanhSachCotDiem() != null) validator.danhSachCotDiem(moi, d.getMa_hoc_ky());
        d.setTen(ten);
        d.setNgay_bat_dau(batDau);
        d.setNgay_ket_thuc(ketThuc);
        if (request.getChoPhepNhapSauHan() != null)
            d.setCho_phep_nhap_sau_han(request.getChoPhepNhapSauHan());
        if (!Objects.equals(cu, moi)) dotNhapDiemDao.xoaCotDiemKhongNamTrongDanhSach(id, moi);
        if (!Objects.equals(cu, moi)) {
            List<Long> add = moi.stream().filter(x -> !cu.contains(x)).toList();
            dotNhapDiemDao.themCotDiem(id, add);
        }
        if (!dotNhapDiemDao.capNhatNeuDungPhienBan(d, request.getPhienBan()))
            throw new AppException(ErrorCode.PHIEN_BAN_XUNG_DOT);
        d.setPhien_ban(request.getPhienBan() + 1);
        ghiNhatKy(id, "CAP_NHAT_DOT_NHAP_DIEM", Map.of("truoc", truoc, "sau", snapshot(d, moi)));
        return mapper.toResponse(d, moi, xacDinhTrangThai(d));
    }

    @Override
    public KhoaDotNhapDiemResponse khoaDotNhapDiem(Long id, KhoaDotNhapDiemRequest request) {
        DotNhapDiem d =
                dotNhapDiemDao
                        .timTheoId(id, true)
                        .orElseThrow(() -> new AppException(ErrorCode.DOT_NHAP_DIEM_NOT_FOUND));
        namHocWriteGuard.kiemTraHocKy(d.getMa_hoc_ky());
        kiemTraPhienBan(d, request.getPhienBan());
        if (request.getLyDo() == null || request.getLyDo().trim().isEmpty())
            throw new AppException(ErrorCode.LY_DO_KHONG_HOP_LE);
        Map<String, Object> truoc =
                Map.of("dang_khoa", d.getDang_khoa(), "phien_ban", d.getPhien_ban());
        if (!Objects.equals(d.getDang_khoa(), request.getDangKhoa())) {
            d.setDang_khoa(request.getDangKhoa());
            if (!dotNhapDiemDao.capNhatNeuDungPhienBan(d, request.getPhienBan()))
                throw new AppException(ErrorCode.PHIEN_BAN_XUNG_DOT);
            d.setPhien_ban(request.getPhienBan() + 1);
        }
        ghiNhatKy(
                id,
                Boolean.TRUE.equals(request.getDangKhoa())
                        ? "KHOA_DOT_NHAP_DIEM"
                        : "MO_KHOA_DOT_NHAP_DIEM",
                Map.of(
                        "truoc",
                        truoc,
                        "sau",
                        Map.of("dang_khoa", d.getDang_khoa(), "phien_ban", d.getPhien_ban()),
                        "ly_do",
                        request.getLyDo().trim()));
        return KhoaDotNhapDiemResponse.builder()
                .maDinhDanh((long) d.getMa_dinh_danh())
                .phienBan(d.getPhien_ban())
                .dangKhoa(d.getDang_khoa())
                .trangThai(xacDinhTrangThai(d))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CotDiemResponse> layDanhSachCotDiem(
            Long maHocKy, com.example.highschool_management.enums.LoaiCotDiem loai) {
        if (maHocKy == null || maHocKy <= 0) throw new AppException(ErrorCode.INVALID_KEY);
        if (!dotNhapDiemDao.hocKyTonTai(maHocKy))
            throw new AppException(ErrorCode.HOC_KY_NOT_FOUND);
        return dotNhapDiemDao.layDanhSachCotDiem(maHocKy, loai);
    }

    @Override
    @Transactional(readOnly = true)
    public TrangThaiDotNhapDiem xacDinhTrangThai(DotNhapDiem d) {
        if (Boolean.TRUE.equals(d.getDang_khoa())) return TrangThaiDotNhapDiem.DA_KHOA;
        LocalDate today = LocalDate.now(clock);
        if (today.isBefore(d.getNgay_bat_dau())) return TrangThaiDotNhapDiem.CHUA_BAT_DAU;
        if (!today.isAfter(d.getNgay_ket_thuc())) return TrangThaiDotNhapDiem.DANG_MO;
        return Boolean.TRUE.equals(d.getCho_phep_nhap_sau_han())
                ? TrangThaiDotNhapDiem.NHAP_SAU_HAN
                : TrangThaiDotNhapDiem.HET_HAN;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean duocPhepNhapDiem(Long dotId, Long cotId) {
        DotNhapDiem d = dotNhapDiemDao.timTheoId(dotId == null ? -1 : dotId, false).orElse(null);
        if (d == null
                || cotId == null
                || !dotNhapDiemDao.cotDiemTonTai(cotId)
                || !dotNhapDiemDao.cotDiemCungHocKy(cotId, d.getMa_hoc_ky())
                || !dotNhapDiemDao.cotDiemThuocDot(dotId, cotId)) return false;
        TrangThaiDotNhapDiem status = xacDinhTrangThai(d);
        return status == TrangThaiDotNhapDiem.DANG_MO
                || status == TrangThaiDotNhapDiem.NHAP_SAU_HAN;
    }

    @Override
    @Transactional(readOnly = true)
    public void kiemTraDieuKienNhapDiem(Long dotId, Long cotId) {
        if (dotId == null || dotId <= 0) throw new AppException(ErrorCode.INVALID_KEY);
        DotNhapDiem d =
                dotNhapDiemDao
                        .timTheoId(dotId, false)
                        .orElseThrow(() -> new AppException(ErrorCode.DOT_NHAP_DIEM_NOT_FOUND));
        if (cotId == null || !dotNhapDiemDao.cotDiemTonTai(cotId))
            throw new AppException(ErrorCode.COT_DIEM_NOT_FOUND);
        if (!dotNhapDiemDao.cotDiemCungHocKy(cotId, d.getMa_hoc_ky()))
            throw new AppException(ErrorCode.COT_DIEM_KHAC_HOC_KY);
        if (!dotNhapDiemDao.cotDiemThuocDot(dotId, cotId))
            throw new AppException(ErrorCode.COT_DIEM_KHONG_THUOC_DOT);
        switch (xacDinhTrangThai(d)) {
            case DA_KHOA -> throw new AppException(ErrorCode.NHAP_DIEM_DOT_DANG_KHOA);
            case CHUA_BAT_DAU -> throw new AppException(ErrorCode.NHAP_DIEM_CHUA_BAT_DAU);
            case HET_HAN -> throw new AppException(ErrorCode.NHAP_DIEM_DA_HET_HAN);
            default -> {}
        }
    }

    @Override
    @Transactional(readOnly = true)
    public void kiemTraDieuKienNhapDiem(Long dotId, List<Long> cotIds) {
        if (dotId == null || dotId <= 0) throw new AppException(ErrorCode.INVALID_KEY);
        if (cotIds == null || cotIds.isEmpty())
            throw new AppException(ErrorCode.DANH_SACH_COT_DIEM_RONG);
        DotNhapDiem dot =
                dotNhapDiemDao
                        .timTheoId(dotId, false)
                        .orElseThrow(() -> new AppException(ErrorCode.DOT_NHAP_DIEM_NOT_FOUND));
        if (dotNhapDiemDao.layIdCotDiemTheoDanhSach(cotIds).size() != cotIds.size())
            throw new AppException(ErrorCode.COT_DIEM_NOT_FOUND);
        if (!dotNhapDiemDao.layIdCotDiemKhongThuocHocKy(cotIds, dot.getMa_hoc_ky()).isEmpty())
            throw new AppException(ErrorCode.COT_DIEM_KHAC_HOC_KY);
        if (!dotNhapDiemDao.layCotDiemKhongThuocDot(dotId, cotIds).isEmpty())
            throw new AppException(ErrorCode.COT_DIEM_KHONG_THUOC_DOT);
        switch (xacDinhTrangThai(dot)) {
            case DA_KHOA -> throw new AppException(ErrorCode.NHAP_DIEM_DOT_DANG_KHOA);
            case CHUA_BAT_DAU -> throw new AppException(ErrorCode.NHAP_DIEM_CHUA_BAT_DAU);
            case HET_HAN -> throw new AppException(ErrorCode.NHAP_DIEM_DA_HET_HAN);
            default -> {}
        }
    }

    private void kiemTraPhienBan(DotNhapDiem d, Integer phienBan) {
        if (phienBan == null || phienBan < 1) throw new AppException(ErrorCode.INVALID_KEY);
        if (!Objects.equals(d.getPhien_ban(), phienBan))
            throw new AppException(ErrorCode.PHIEN_BAN_XUNG_DOT);
    }

    private Map<String, Object> snapshot(DotNhapDiem d, List<Long> cols) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ma_dinh_danh", d.getMa_dinh_danh());
        m.put("phien_ban", d.getPhien_ban());
        m.put("ma_hoc_ky", d.getMa_hoc_ky());
        m.put("ten", d.getTen());
        m.put("ngay_bat_dau", d.getNgay_bat_dau());
        m.put("ngay_ket_thuc", d.getNgay_ket_thuc());
        m.put("dang_khoa", d.getDang_khoa());
        m.put("cho_phep_nhap_sau_han", d.getCho_phep_nhap_sau_han());
        m.put("danh_sach_cot_diem", cols);
        return m;
    }

    private void ghiNhatKy(long id, String thaoTac, Map<String, Object> payload) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null || auth.getName().isBlank())
            throw new AppException(ErrorCode.AUTHENTICATION_FAILED);
        String json = objectMapper.writeValueAsString(payload);
        nhatKyThayDoiDao.ghiTaiKhoanTheoTenDangNhap(
                auth.getName(),
                Instant.now(clock),
                "DOT_NHAP_DIEM",
                Long.toString(id),
                thaoTac,
                json);
    }
}
