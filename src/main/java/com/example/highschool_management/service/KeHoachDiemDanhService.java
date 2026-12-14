package com.example.highschool_management.service;

import com.example.highschool_management.dao.DiemDanhDao;
import com.example.highschool_management.dao.DiemDanhDao.BuoiKeHoach;
import com.example.highschool_management.dao.PhanLopDao;
import com.example.highschool_management.dto.request.TaoKeHoachDiemDanhRequest;
import com.example.highschool_management.exception.LoiNamHoc;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('OFFICE')")
public class KeHoachDiemDanhService {
    private static final Set<String> CA_DIEM_DANH = Set.of("AM", "PM");

    private final DiemDanhDao dao;
    private final PhanLopDao phanLopDao;
    private final NamHocWriteGuard namHocWriteGuard;
    private final ObjectMapper json;

    private record NgayLop(long lopId, LocalDate ngay) {}
    private record KeHoach(List<BuoiKeHoach> buoiMoi, int daTonTai) {}

    public record KetQuaTao(
            long yearId,
            LocalDate starts,
            LocalDate ends,
            int classCount,
            int sessionCount,
            int createdCount,
            int existingCount) {}

    @Transactional
    public KetQuaTao tao(TaoKeHoachDiemDanhRequest request, String username) {
        // Khóa năm học trước khi đọc lịch để hai lần tạo đồng thời không thêm trùng buổi.
        var namHoc =
                dao.khoangNamHoc(request.yearId())
                        .orElseThrow(
                                () ->
                                        new LoiNamHoc(
                                                404,
                                                "YEAR_NOT_FOUND",
                                                "yearId",
                                                "Không tìm thấy năm học"));
        namHocWriteGuard.kiemTraNamHoc(request.yearId());
        kiemTraLuaChon(request);

        List<Long> classIds = request.classIds().stream().distinct().toList();
        List<Long> lopTrongNamHoc = dao.lopTheoNamHoc(request.yearId());
        if (!lopTrongNamHoc.containsAll(classIds)) {
            throw new LoiNamHoc(
                    422,
                    "CLASS_NOT_IN_YEAR",
                    "classIds",
                    "Có lớp không thuộc năm học đã chọn");
        }

        KeHoach keHoach =
                taoDanhSachBuoi(classIds, namHoc.ngayBatDau(), namHoc.ngayKetThuc(), request);
        dao.taoCacBuoi(keHoach.buoiMoi());
        int taoMoi = keHoach.buoiMoi().size();
        int daTonTai = keHoach.daTonTai();

        long actor = phanLopDao.giaoVu(username, false).orElseThrow();
        phanLopDao.ghiNhatKy(
                actor,
                "BUOI_DIEM_DANH",
                request.yearId(),
                "TAO_KE_HOACH",
                json.writeValueAsString(
                        Map.of(
                                "starts", namHoc.ngayBatDau(),
                                "ends", namHoc.ngayKetThuc(),
                                "classIds", classIds,
                                "weekdays", request.weekdays(),
                                "shifts", request.shifts(),
                                "excludedDays", request.excludedDays(),
                                "createdCount", taoMoi,
                                "existingCount", daTonTai)));

        return new KetQuaTao(
                request.yearId(),
                namHoc.ngayBatDau(),
                namHoc.ngayKetThuc(),
                classIds.size(),
                taoMoi + daTonTai,
                taoMoi,
                daTonTai);
    }

    private void kiemTraLuaChon(TaoKeHoachDiemDanhRequest request) {
        if (request.weekdays().stream().anyMatch(day -> day == null || day < 1 || day > 6)) {
            throw new LoiNamHoc(
                    422, "INVALID_WEEKDAY", "weekdays", "Chỉ chọn ngày từ Thứ 2 đến Thứ 7");
        }
        if (request.shifts().stream()
                .anyMatch(shift -> shift == null || !CA_DIEM_DANH.contains(shift))) {
            throw new LoiNamHoc(
                    422, "INVALID_SHIFT", "shifts", "Buổi điểm danh phải là AM hoặc PM");
        }
    }

    private KeHoach taoDanhSachBuoi(
            List<Long> classIds,
            LocalDate starts,
            LocalDate ends,
            TaoKeHoachDiemDanhRequest request) {
        Set<Integer> weekdays = new HashSet<>(request.weekdays());
        Set<LocalDate> excludedDays = new HashSet<>(request.excludedDays());
        if (excludedDays.stream().anyMatch(day -> day.isBefore(starts) || day.isAfter(ends))) {
            throw new LoiNamHoc(
                    422,
                    "EXCLUDED_DAY_OUTSIDE_YEAR",
                    "excludedDays",
                    "Ngày nghỉ phải nằm trong khoảng năm học");
        }
        Map<NgayLop, Set<String>> caDaCo = new HashMap<>();
        Set<NgayLop> daTinhChuyenCan = new HashSet<>();
        for (BuoiKeHoach buoi : dao.layKeHoach(request.yearId())) {
            NgayLop key = new NgayLop(buoi.lopId(), buoi.ngay());
            caDaCo.computeIfAbsent(key, k -> new HashSet<>()).add(buoi.buoiHoc());
            if (buoi.tinhChuyenCan()) daTinhChuyenCan.add(key);
        }

        // Giữ ca đã tính chuyên cần. Nếu tạo cả hai ca mới, xét sáng trước chiều.
        List<String> shifts = request.shifts().stream().distinct().sorted().toList();
        List<BuoiKeHoach> sessions = new ArrayList<>();
        int daTonTai = 0;

        for (LocalDate day = starts; !day.isAfter(ends); day = day.plusDays(1)) {
            if (!weekdays.contains(day.getDayOfWeek().getValue()) || excludedDays.contains(day)) continue;

            for (long classId : classIds) {
                NgayLop key = new NgayLop(classId, day);
                Set<String> caTrongNgay = caDaCo.getOrDefault(key, Set.of());
                for (String shift : shifts) {
                    if (caTrongNgay.contains(shift)) {
                        daTonTai++;
                        continue;
                    }
                    boolean tinhChuyenCan = daTinhChuyenCan.add(key);
                    sessions.add(new BuoiKeHoach(classId, day, shift, tinhChuyenCan));
                }
            }
        }
        return new KeHoach(sessions, daTonTai);
    }
}
