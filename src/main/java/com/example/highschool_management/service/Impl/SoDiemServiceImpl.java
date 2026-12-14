package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.NhatKyThayDoiDao;
import com.example.highschool_management.dao.SoDiemDao;
import com.example.highschool_management.dto.request.*;
import com.example.highschool_management.dto.response.*;
import com.example.highschool_management.enums.*;
import com.example.highschool_management.exception.AppException;
import com.example.highschool_management.exception.ErrorCode;
import com.example.highschool_management.mapper.SoDiemMapper;
import com.example.highschool_management.model.DotNhapDiem;
import com.example.highschool_management.service.*;
import com.example.highschool_management.validator.SoDiemValidator;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class SoDiemServiceImpl implements SoDiemService {
    private final SoDiemDao dao;
    private final QuyenNhapDiemService quyen;
    private final DieuKienNhapDiemService dieuKienNhapDiem;
    private final KhoaDuLieuService khoaDuLieu;
    private final NhatKyThayDoiDao nhatKy;
    private final SoDiemMapper mapper;
    private final SoDiemValidator validator;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final NamHocWriteGuard namHocWriteGuard;
    @Transactional(readOnly = true)
    @Override
    public SoDiemResponse laySoDiem(LocSoDiemRequest request) {
        if (request == null
                || request.getMaMonLopHocKy() == null
                || request.getMaMonLopHocKy() <= 0) throw new AppException(ErrorCode.INVALID_KEY);
        SoDiemDao.PhamVi scope = scope(request.getMaMonLopHocKy());
        quyen.kiemTraQuyenXemSoDiem(request.getMaMonLopHocKy());
        SoDiemDao.Dot dot =
                request.getMaDotNhapDiem() == null
                        ? null
                        : dao.layDotNhapDiem(scope.maHocKy()).stream()
                                .filter(item -> item.maDinhDanh() == request.getMaDotNhapDiem())
                                .findFirst()
                                .orElseThrow(
                                        () -> new AppException(ErrorCode.DOT_NHAP_DIEM_SAI_HOC_KY));
        List<SoDiemDao.Cot> columns = dao.layCotDiem(scope.maMonLopHocKy());
        Map<Long, Boolean> lockStates =
                khoaDuLieu.trangThaiKhoaCotDiem(
                        columns.stream().map(SoDiemDao.Cot::maCotDiemApDungChoLop).toList());
        Map<LoaiCotDiem, Boolean> roleByType = new EnumMap<>(LoaiCotDiem.class);
        for (LoaiCotDiem type : LoaiCotDiem.values()) {
            roleByType.put(type, quyen.duocPhepNhapDiem(scope.maMonLopHocKy(), type));
        }
        LocalDate rosterDate = ngayChot(scope);
        List<SoDiemDao.HocSinhDong> students =
                dao.layHocSinh(
                        scope.maLop(),
                        scope.maNamHoc(),
                        scope.maHocKy(),
                        scope.maMonHoc(),
                        rosterDate);
        List<Long> studentIds = students.stream().map(SoDiemDao.HocSinhDong::maHoSo).toList();
        List<Long> columnIds = columns.stream().map(SoDiemDao.Cot::maCotDiem).toList();
        Map<SoDiemDao.KhoaDiem, SoDiemDao.Diem> grades = dao.layDiem(studentIds, columnIds);
        List<Long> openInDot = dot == null ? List.of() : dao.layCotMoTrongDot(dot.maDinhDanh());
        TrangThaiDotNhapDiem dotStatus = dot == null ? null : status(dot);
        List<CotDiemSoDiemResponse> columnResponses =
                columns.stream()
                        .map(
                                column -> {
                                    boolean included =
                                            dot != null && openInDot.contains(column.maCotDiem());
                                    boolean role =
                                            Boolean.TRUE.equals(
                                                    roleByType.get(
                                                            LoaiCotDiem.valueOf(column.loai())));
                                    String reason =
                                            editReason(
                                                    column,
                                                    lockStates.getOrDefault(
                                                            column.maCotDiemApDungChoLop(), false),
                                                    dot,
                                                    included,
                                                    role,
                                                    dotStatus);
                                    return mapper.toCot(column, included, reason == null, reason);
                                })
                        .toList();

        List<HocSinhSoDiemResponse> studentResponses = new ArrayList<>();
        for (SoDiemDao.HocSinhDong student : students) {
            TrangThaiHocMon enrollment =
                    student.trangThaiHocMon() == null
                            ? null
                            : TrangThaiHocMon.valueOf(student.trangThaiHocMon());
            List<DiemHocSinhResponse> row = new ArrayList<>();
            for (SoDiemDao.Cot column : columns) {
                SoDiemDao.Diem grade =
                        grades.get(new SoDiemDao.KhoaDiem(student.maHoSo(), column.maCotDiem()));
                boolean eligible = enrollment == TrangThaiHocMon.ACTIVE;
                boolean editable =
                        eligible
                                && gradeIsCurrent(grade, scope.maMonLopHocKy())
                                && columnResponses.stream()
                                        .anyMatch(
                                                c ->
                                                        Objects.equals(
                                                                        c.getMaCotDiem(),
                                                                        column.maCotDiem())
                                                                && Boolean.TRUE.equals(
                                                                        c.getDuocPhepSua()));
                String reason =
                        editable ? null : studentReason(enrollment, grade, scope.maMonLopHocKy());
                if (reason == null && !editable)
                    reason =
                            columnResponses.stream()
                                    .filter(
                                            c ->
                                                    Objects.equals(
                                                            c.getMaCotDiem(), column.maCotDiem()))
                                    .map(CotDiemSoDiemResponse::getLyDoKhongDuocSua)
                                    .filter(Objects::nonNull)
                                    .findFirst()
                                    .orElse("KHONG_CO_QUYEN_NHAP_DIEM");
                row.add(
                        mapper.toDiem(
                                grade,
                                student.maHoSo(),
                                column.maCotDiem(),
                                scope.maMonLopHocKy(),
                                request.getMaDotNhapDiem(),
                                editable,
                                reason));
            }
            studentResponses.add(
                    HocSinhSoDiemResponse.builder()
                            .maHoSoHocSinhTheoNam(student.maHoSo())
                            .maHocSinh(student.maHocSinh())
                            .maNghiepVuHocSinh(student.maNghiepVuHocSinh())
                            .hoTen(student.hoTen())
                            .trangThaiHocMon(enrollment)
                            .canCu(student.canCu())
                            .danhSachDiem(row)
                            .build());
        }
        return SoDiemResponse.builder()
                .maNamHoc(scope.maNamHoc())
                .namHoc(scope.namHoc())
                .maHocKy(scope.maHocKy())
                .soThuTuHocKy(scope.soThuTuHocKy())
                .maLop(scope.maLop())
                .tenLop(scope.tenLop())
                .maMonHoc(scope.maMonHoc())
                .tenMonHoc(scope.tenMonHoc())
                .maMonLopHocKy(scope.maMonLopHocKy())
                .hinhThucDanhGia(HinhThucDanhGia.valueOf(scope.hinhThucDanhGia()))
                .maDotNhapDiem(dot == null ? null : dot.maDinhDanh())
                .tenDotNhapDiem(dot == null ? null : dot.ten())
                .trangThaiDotNhapDiem(dotStatus)
                .ngayChotDanhSach(rosterDate)
                .soLuongHocSinh(studentResponses.size())
                .danhSachCotDiem(columnResponses)
                .danhSachHocSinh(studentResponses)
                .build();
    }

    @Transactional(readOnly = true)
    @Override
    public List<PhanCongNhapDiemResponse> layPhanCongNhapDiem(LocPhanCongNhapDiemRequest request) {
        if (request == null || request.getMaHocKy() == null || request.getMaHocKy() <= 0) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        var account = quyen.taiKhoanHienTai();
        boolean office = account.getVaiTro().equals("OFFICE");
        if (!office && !account.getVaiTro().equals("TEACHER")) {
            throw new AppException(ErrorCode.KHONG_CO_QUYEN_NHAP_DIEM);
        }
        return dao
                .layPhanCong(
                        request.getMaHocKy(),
                        request.getMaLop(),
                        request.getMaMonHoc(),
                        office ? null : account.getMaCanBo().longValue(),
                        office)
                .stream()
                .map(
                        p ->
                                mapper.toPhanCong(
                                        p,
                                        office
                                                        ? List.of()
                                                        : List.of(
                                                                LoaiCotDiem.TX,
                                                                LoaiCotDiem.GK,
                                                                LoaiCotDiem.CK)))
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public List<DotNhapDiemPhuHopResponse> layDotNhapDiemPhuHop(
            LocDotNhapDiemPhuHopRequest request) {
        if (request == null
                || request.getMaMonLopHocKy() == null
                || request.getMaMonLopHocKy() <= 0) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }

        SoDiemDao.PhamVi scope = scope(request.getMaMonLopHocKy());
        quyen.kiemTraQuyenXemSoDiem(scope.maMonLopHocKy());

        List<SoDiemDao.Cot> columns = dao.layCotDiem(scope.maMonLopHocKy());
        List<SoDiemDao.Dot> batches = dao.layDotNhapDiem(scope.maHocKy());
        List<Long> batchIds = batches.stream().map(SoDiemDao.Dot::maDinhDanh).toList();
        Map<Long, List<Long>> openedColumns = dao.layCotMoTrongCacDot(batchIds);
        Map<Long, Boolean> lockStates =
                khoaDuLieu.trangThaiKhoaCotDiem(
                        columns.stream().map(SoDiemDao.Cot::maCotDiemApDungChoLop).toList());
        Map<LoaiCotDiem, Boolean> roleByType = new EnumMap<>(LoaiCotDiem.class);
        for (LoaiCotDiem type : LoaiCotDiem.values()) {
            roleByType.put(type, quyen.duocPhepNhapDiem(scope.maMonLopHocKy(), type));
        }

        List<DotNhapDiemPhuHopResponse> result = new ArrayList<>();
        for (SoDiemDao.Dot batch : batches) {
            TrangThaiDotNhapDiem batchStatus = status(batch);
            Set<Long> opened =
                    new HashSet<>(openedColumns.getOrDefault(batch.maDinhDanh(), List.of()));
            List<Long> eligibleColumns =
                    columns.stream()
                            .filter(column -> opened.contains(column.maCotDiem()))
                            .filter(
                                    column ->
                                            Boolean.TRUE.equals(
                                                    roleByType.get(
                                                            LoaiCotDiem.valueOf(column.loai()))))
                            .filter(
                                    column ->
                                            !column.dangKhoa()
                                                    && !lockStates.getOrDefault(
                                                            column.maCotDiemApDungChoLop(), false))
                            .map(SoDiemDao.Cot::maCotDiem)
                            .toList();
            if (!eligibleColumns.isEmpty()) {
                result.add(mapper.toDot(batch, batchStatus, eligibleColumns));
            }
        }
        return result;
    }

    private SoDiemDao.PhamVi scope(Long id) {
        return dao.layPhamVi(id)
                .orElseThrow(() -> new AppException(ErrorCode.MON_LOP_HOC_KY_KHONG_TIM_THAY));
    }

    private LocalDate ngayChot(SoDiemDao.PhamVi scope) {
        LocalDate today = LocalDate.now(clock);
        if (today.isBefore(scope.ngayBatDauHocKy())) return scope.ngayBatDauHocKy();
        if (today.isAfter(scope.ngayKetThucHocKy())) return scope.ngayKetThucHocKy();
        return today;
    }

    private TrangThaiDotNhapDiem status(SoDiemDao.Dot dot) {
        DotNhapDiem model = new DotNhapDiem();
        model.setNgay_bat_dau(dot.ngayBatDau());
        model.setNgay_ket_thuc(dot.ngayKetThuc());
        model.setDang_khoa(dot.dangKhoa());
        model.setCho_phep_nhap_sau_han(dot.choPhepNhapSauHan());
        return dieuKienNhapDiem.xacDinhTrangThai(model);
    }

    private String editReason(
            SoDiemDao.Cot column,
            boolean isLocked,
            SoDiemDao.Dot dot,
            boolean included,
            boolean role,
            TrangThaiDotNhapDiem status) {
        if (!role) return "KHONG_CO_QUYEN_NHAP_DIEM";
        if (dot == null) return "CHUA_CHON_DOT_NHAP_DIEM";
        if (!included) return "COT_DIEM_KHONG_THUOC_DOT";
        if (dot.dangKhoa()) return "DOT_NHAP_DIEM_DA_KHOA";
        if (status == TrangThaiDotNhapDiem.CHUA_BAT_DAU) return "DOT_NHAP_DIEM_CHUA_BAT_DAU";
        if (status == TrangThaiDotNhapDiem.HET_HAN) return "DOT_NHAP_DIEM_HET_HAN";
        if (column.dangKhoa() || isLocked) return "COT_DIEM_DA_KHOA";
        return null;
    }

    private String studentReason(TrangThaiHocMon enrollment, SoDiemDao.Diem grade, long currentMl) {
        if (enrollment == null) return "CHUA_DANG_KY_HOC_MON";
        if (enrollment == TrangThaiHocMon.MG || enrollment == TrangThaiHocMon.KH) {
            return "HOC_SINH_KHONG_DUOC_NHAP_DIEM";
        }
        if (grade != null && grade.maMonLopHocKy() != currentMl) return "DIEM_THUOC_LOP_CU";
        return null;
    }

    private boolean gradeIsCurrent(SoDiemDao.Diem grade, long maMonLopHocKy) {
        return grade == null || grade.maMonLopHocKy() == maMonLopHocKy;
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public LuuDiemResponse luuDiem(LuuDiemRequest request) {
        if (request == null
                || request.getMaMonLopHocKy() == null
                || request.getMaDotNhapDiem() == null) {
            throw new AppException(ErrorCode.DANH_SACH_DIEM_RONG);
        }
        validator.kiemTraYeuCau(request);
        SoDiemDao.PhamVi scope = scope(request.getMaMonLopHocKy());
        namHocWriteGuard.kiemTraHocKy(scope.maHocKy());
        if (!dao.dotThuocHocKy(request.getMaDotNhapDiem(), scope.maHocKy())) {
            throw new AppException(ErrorCode.DOT_NHAP_DIEM_SAI_HOC_KY);
        }
        LocalDate today = LocalDate.now(clock);
        List<SoDiemDao.Cot> columns = dao.layCotDiem(scope.maMonLopHocKy());
        Map<Long, SoDiemDao.Cot> columnsById = new HashMap<>();
        columns.forEach(c -> columnsById.put(c.maCotDiem(), c));
        Map<Long, Boolean> lockStates =
                khoaDuLieu.trangThaiKhoaCotDiem(
                        columns.stream().map(SoDiemDao.Cot::maCotDiemApDungChoLop).toList());
        Map<LoaiCotDiem, Boolean> roleByType = new EnumMap<>(LoaiCotDiem.class);
        for (LoaiCotDiem type : LoaiCotDiem.values()) {
            roleByType.put(type, quyen.duocPhepNhapDiem(scope.maMonLopHocKy(), type));
        }
        LocalDate snapshotDate = ngayChot(scope);
        List<SoDiemDao.HocSinhDong> roster =
                dao.layHocSinh(
                        scope.maLop(),
                        scope.maNamHoc(),
                        scope.maHocKy(),
                        scope.maMonHoc(),
                        snapshotDate);
        Map<Long, SoDiemDao.HocSinhDong> rosterById = new HashMap<>();
        roster.forEach(student -> rosterById.put(student.maHoSo(), student));
        List<Long> requestedStudents =
                request.getDanhSachDiem().stream()
                        .filter(Objects::nonNull)
                        .map(DiemHocSinhRequest::getMaHoSoHocSinhTheoNam)
                        .filter(Objects::nonNull)
                        .distinct()
                        .toList();
        List<Long> requestedColumns =
                request.getDanhSachDiem().stream()
                        .filter(Objects::nonNull)
                        .map(DiemHocSinhRequest::getMaCotDiem)
                        .filter(Objects::nonNull)
                        .distinct()
                        .toList();
        Map<SoDiemDao.KhoaDiem, SoDiemDao.Diem> existingGrades =
                dao.layDiem(requestedStudents, requestedColumns);
        dieuKienNhapDiem.kiemTraDieuKienNhapDiem(request.getMaDotNhapDiem(), requestedColumns);
        List<ValidatedCell> validCells = new ArrayList<>();

        for (DiemHocSinhRequest item : request.getDanhSachDiem()) {
            if (item == null
                    || item.getMaHoSoHocSinhTheoNam() == null
                    || item.getMaCotDiem() == null
                    || item.getPhienBan() == null
                    || item.getPhienBan() < 0) {
                throw new AppException(ErrorCode.INVALID_KEY);
            }
            SoDiemDao.Cot column = columnsById.get(item.getMaCotDiem());
            if (column == null) throw new AppException(ErrorCode.COT_DIEM_SAI_PHAM_VI);
            LoaiCotDiem type = LoaiCotDiem.valueOf(column.loai());
            if (!Boolean.TRUE.equals(roleByType.get(type))) {
                throw new AppException(ErrorCode.KHONG_CO_QUYEN_NHAP_DIEM);
            }
            if (Boolean.TRUE.equals(lockStates.get(column.maCotDiemApDungChoLop()))) {
                throw new AppException(ErrorCode.COT_DIEM_DA_KHOA);
            }
            SoDiemDao.HocSinhDong student = rosterById.get(item.getMaHoSoHocSinhTheoNam());
            if (student == null) {
                throw new AppException(ErrorCode.HOC_SINH_KHONG_THUOC_LOP);
            }
            String enrollment = student.trangThaiHocMon();
            if (enrollment == null) throw new AppException(ErrorCode.CHUA_DANG_KY_HOC_MON);
            if (!enrollment.equals("ACTIVE"))
                throw new AppException(ErrorCode.HOC_SINH_KHONG_DUOC_NHAP_DIEM);
            Integer score = validator.diemSoNhan10(item, scope.hinhThucDanhGia());
            SoDiemDao.Diem old =
                    existingGrades.get(
                            new SoDiemDao.KhoaDiem(
                                    item.getMaHoSoHocSinhTheoNam(), item.getMaCotDiem()));
            if (old != null && old.maMonLopHocKy() != scope.maMonLopHocKy()) {
                throw new AppException(ErrorCode.DIEM_THUOC_LOP_CU);
            }
            int actualVersion = old == null ? 0 : old.phienBan();
            if (actualVersion != item.getPhienBan())
                throw new AppException(ErrorCode.XUNG_DOT_PHIEN_BAN_DIEM);
            String note =
                    item.isGhiChuDuocTruyen()
                            ? item.getGhiChu()
                            : old == null ? null : old.ghiChu();
            SoDiemDao.Diem next =
                    new SoDiemDao.Diem(
                            old == null ? null : old.maDinhDanh(),
                            item.getMaHoSoHocSinhTheoNam(),
                            item.getMaCotDiem(),
                            scope.maMonLopHocKy(),
                            request.getMaDotNhapDiem(),
                            score,
                            item.getKetQuaDatHoacChuaDat() == null
                                    ? null
                                    : item.getKetQuaDatHoacChuaDat().name(),
                            note,
                            old == null ? 1 : old.phienBan() + 1);
            boolean changed = old == null || !sameValue(old, next);
            if (changed && dao.ketChuyenDaApDung(item.getMaHoSoHocSinhTheoNam())) {
                throw new AppException(ErrorCode.NAM_HOC_DA_KET_CHUYEN);
            }
            validCells.add(new ValidatedCell(old, next, changed, column));
        }

        int inserted = 0, updated = 0, unchanged = 0;
        List<DiemHocSinhResponse> responses = new ArrayList<>();
        var account = quyen.taiKhoanHienTai();
        for (ValidatedCell cell : validCells) {
            if (!cell.changed()) {
                unchanged++;
                responses.add(
                        mapper.toDiem(
                                cell.old(),
                                cell.next().maHoSo(),
                                cell.next().maCot(),
                                cell.next().maMonLopHocKy(),
                                cell.next().maDotNhapDiem(),
                                true,
                                null));
                continue;
            }
            try {
                if (cell.old() == null) {
                    dao.taoDiem(cell.next());
                    inserted++;
                } else {
                    if (!dao.capNhatDiem(cell.next(), cell.old().phienBan())) {
                        throw new AppException(ErrorCode.XUNG_DOT_PHIEN_BAN_DIEM);
                    }
                    updated++;
                }
            } catch (DuplicateKeyException exception) {
                throw new AppException(ErrorCode.XUNG_DOT_PHIEN_BAN_DIEM);
            }
            SoDiemDao.Diem saved =
                    dao.layDiem(cell.next().maHoSo(), cell.next().maCot())
                            .orElseThrow(() -> new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION));
            ghiNhatKy(account.getTenDangNhap(), cell.old(), saved);
            dao.danhDauTongHopStale(
                    saved.maHoSo(), scope.maLop(), scope.soThuTuHocKy() == 1 ? "HK1" : "HK2");
            dao.danhDauTongHopStale(saved.maHoSo(), scope.maLop(), "YEAR");
            responses.add(
                    mapper.toDiem(
                            saved,
                            saved.maHoSo(),
                            saved.maCot(),
                            saved.maMonLopHocKy(),
                            saved.maDotNhapDiem(),
                            true,
                            null));
        }
        return LuuDiemResponse.builder()
                .maMonLopHocKy(scope.maMonLopHocKy())
                .maDotNhapDiem(request.getMaDotNhapDiem())
                .soLuongYeuCau(validCells.size())
                .soLuongTaoMoi(inserted)
                .soLuongCapNhat(updated)
                .soLuongKhongThayDoi(unchanged)
                .danhSachDiem(responses)
                .build();
    }

    private boolean sameValue(SoDiemDao.Diem old, SoDiemDao.Diem next) {
        return Objects.equals(old.diemSoNhan10(), next.diemSoNhan10())
                && Objects.equals(old.ketQua(), next.ketQua())
                && Objects.equals(old.ghiChu(), next.ghiChu())
                && old.maMonLopHocKy() == next.maMonLopHocKy()
                && old.maDotNhapDiem() == next.maDotNhapDiem();
    }

    private void ghiNhatKy(String username, SoDiemDao.Diem old, SoDiemDao.Diem next) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("ma_ho_so_hoc_sinh_theo_nam", next.maHoSo());
        payload.put("ma_cot_diem", next.maCot());
        payload.put(
                "du_lieu_cu",
                old == null
                        ? null
                        : Map.of(
                                "diem_so_nhan_10",
                                old.diemSoNhan10() == null ? "" : old.diemSoNhan10(),
                                "ket_qua_dat_hoac_chua_dat",
                                old.ketQua() == null ? "" : old.ketQua(),
                                "ghi_chu",
                                old.ghiChu() == null ? "" : old.ghiChu(),
                                "ma_mon_lop_hoc_ky",
                                old.maMonLopHocKy(),
                                "ma_dot_nhap_diem",
                                old.maDotNhapDiem(),
                                "phien_ban",
                                old.phienBan()));
        payload.put(
                "du_lieu_moi",
                Map.of(
                        "diem_so_nhan_10",
                        next.diemSoNhan10() == null ? "" : next.diemSoNhan10(),
                        "ket_qua_dat_hoac_chua_dat",
                        next.ketQua() == null ? "" : next.ketQua(),
                        "ghi_chu",
                        next.ghiChu() == null ? "" : next.ghiChu(),
                        "ma_mon_lop_hoc_ky",
                        next.maMonLopHocKy(),
                        "ma_dot_nhap_diem",
                        next.maDotNhapDiem(),
                        "phien_ban",
                        next.phienBan()));
        nhatKy.ghiTaiKhoanTheoTenDangNhap(
                username,
                Instant.now(clock),
                "DIEM_HOC_SINH",
                next.maHoSo() + ":" + next.maCot(),
                old == null ? "NHAP_DIEM" : "CAP_NHAT_DIEM",
                objectMapper.writeValueAsString(payload));
    }

    private record ValidatedCell(
            SoDiemDao.Diem old, SoDiemDao.Diem next, boolean changed, SoDiemDao.Cot column) {}
}
