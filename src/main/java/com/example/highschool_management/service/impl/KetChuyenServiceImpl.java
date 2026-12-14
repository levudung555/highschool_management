package com.example.highschool_management.service.impl;

import com.example.highschool_management.dao.KetChuyenDao;
import com.example.highschool_management.dao.KetChuyenDao.*;
import com.example.highschool_management.dao.PhanLopDao;
import com.example.highschool_management.dao.PhanLopDao.*;
import com.example.highschool_management.dto.request.HuyKetChuyenRequest;
import com.example.highschool_management.dto.request.KetChuyenRequest;
import com.example.highschool_management.dto.response.KetChuyenResponse;
import com.example.highschool_management.dto.response.KetChuyenResponse.*;
import com.example.highschool_management.exception.LoiKetChuyen;
import com.example.highschool_management.exception.LoiNamHoc;
import com.example.highschool_management.service.KetChuyenService;
import com.example.highschool_management.service.NamHocWriteGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('OFFICE')")
public class KetChuyenServiceImpl implements KetChuyenService {
    private static final String ROUTE = "/api/v1/rollovers";
    private final KetChuyenDao dao;
    private final PhanLopDao lopDao;
    private final ObjectMapper json;
    private final Clock dongHo;
    private final NamHocWriteGuard namHocWriteGuard;

    @Value("${jwt.signer-key}")
    private String khoaKy;

    private record KeHoach(KetChuyenResponse banXem, Map<Long, Nguon> nguon, Map<Long, List<Mon>> monTheoLop) {}

    @Override
    @Transactional(readOnly = true)
    public List<HocSinh> danhSach(long sourceClassId, String user) {
        giaoVu(user, false);
        var lop = lopNguon(sourceClassId);
        var nam = namNguon(lop, false);
        if (LocalDate.now(dongHo).isAfter(nam.ketThuc())) {
            return dao.danhSachKetChuyenDaApDung(lop.id(), nam).stream()
                    .map(h -> new HocSinh(h.hoSo(), h.ma(), h.ten(), h.quyetDinh(), h.tongHop(),
                            h.trangThaiTongHop(), h.ketChuyen(), h.phienBanKetChuyen(),
                            h.lopDich(), h.canDoiChieu()))
                    .toList();
        }
        return dao.danhSachNguon(lop.id(), nam, null, false).stream()
                .map(h -> new HocSinh(h.hoSo(), h.ma(), h.ten(), h.quyetDinh(), h.tongHop(),
                        h.trangThaiTongHop(), h.ketChuyen(), h.phienBanKetChuyen(), h.lopDich(), h.canDoiChieu()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public KetChuyenResponse xemTruoc(KetChuyenRequest request, String user) {
        return lapKeHoach(request, giaoVu(user, false), false).banXem();
    }

    private KeHoach lapKeHoach(KetChuyenRequest req, long actor, boolean khoa) {
        var nguon = lopNguon(req.sourceClassId());
        var nam = namNguon(nguon, khoa);
        namHocWriteGuard.kiemTraNamHoc(nam.id());
        var dich = dao.namKeTiep(nam.ketThuc(), khoa).orElseThrow(() ->
                new LoiNamHoc(409, "NOT_NEXT_YEAR", "targetYearId", "Chưa khai báo năm học kế tiếp"));
        PhuongAnKetChuyen.kiemTraNam(nam, dich, req, LocalDate.now(dongHo));

        // Khóa theo thứ tự năm, lớp, hồ sơ. Đọc lại sĩ số sau khi đã giữ khóa lớp.
        var lopDich = req.items().stream().map(KetChuyenRequest.Dong::targetClassId).distinct().sorted().toList();
        var ids = new ArrayList<>(lopDich);
        ids.add(nguon.id());
        var cacLop = lopDao.lop(ids, khoa);
        if (!nguon.equals(cacLop.get(nguon.id()))) {
            throw new LoiNamHoc(409, "SOURCE_CHANGED", "sourceClassId", "Lớp nguồn đã thay đổi");
        }
        var hocSinh = dao.danhSachNguon(nguon.id(), nam, dich.id(), khoa).stream()
                .collect(Collectors.toMap(Nguon::hoSo, h -> h));
        var siSo = lopDao.siSoCaoNhat(lopDich, req.starts(), dich.ketThuc());
        var ds = PhuongAnKetChuyen.danhGia(req, nguon, hocSinh, cacLop, siSo);
        var mon = lopDao.monHoc(lopDich, req.starts());

        // Chỉ ký phương án hợp lệ, gắn đúng người, đúng bản FINAL và từng lớp đích.
        String token = null;
        if (ds.stream().allMatch(d -> d.issues().isEmpty())) {
            var daChon = ds.stream().map(d -> hocSinh.get(d.studentYearId())).toList();
            token = ky("preview", actor, nam, dich, req.starts(), nguon, daChon, ds,
                    lopDich.stream().map(cacLop::get).toList(), new TreeMap<>(siSo), mon);
        }
        var xem = new KetChuyenResponse(nguon.id(), dich.id(), req.starts(), ds, token);
        return new KeHoach(xem, hocSinh, mon.stream().collect(Collectors.groupingBy(Mon::lop)));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public KetQua xacNhan(KetChuyenRequest req, String key, String user) {
        namHocWriteGuard.kiemTraLop(req.sourceClassId());
        if (key == null || key.isBlank() || key.length() > 255) {
            throw new LoiNamHoc(422, "INVALID_KEY", "Idempotency-Key", "Cần khóa yêu cầu từ 1 đến 255 ký tự");
        }
        // Phải nhận diện lần gửi lại trước khi kiểm tra hồ sơ đã kết chuyển.
        long actor = giaoVu(user, true);
        String maBam = ky("confirm", req);
        var cu = lopDao.ketQuaCu(actor, ROUTE, key);
        if (cu.isPresent()) {
            if (!maBam.equals(cu.get().maBam())) {
                throw new LoiNamHoc(409, "KEY_REUSED", "Idempotency-Key", "Khóa đã dùng cho nội dung khác");
            }
            return json.readValue(cu.get().phanHoi(), KetQua.class);
        }

        var keHoach = lapKeHoach(req, actor, true);
        var loi = keHoach.banXem().items().stream().flatMap(d -> d.issues().stream()).toList();
        if (!loi.isEmpty()) throw new LoiKetChuyen(loi);
        if (!keHoach.banXem().previewToken().equals(req.previewToken())) {
            throw new LoiNamHoc(409, "STALE_PREVIEW", "previewToken", "Hãy xem trước lại phương án kết chuyển");
        }

        var ids = new ArrayList<Long>();
        for (var dong : keHoach.banXem().items()) {
            var hs = keHoach.nguon().get(dong.studentYearId());
            var mon = keHoach.monTheoLop().getOrDefault(dong.targetClassId(), List.of());
            ids.add(chuyenMotHocSinh(hs, dong.targetClassId(), req, mon, actor));
        }
        var ketQua = new KetQua(ids);
        lopDao.luuKetQua(actor, ROUTE, key, maBam, json.writeValueAsString(ketQua));
        return ketQua;
    }

    private long chuyenMotHocSinh(Nguon hs, long lop, KetChuyenRequest req, List<Mon> mon, long actor) {
        long dich;
        long id;
        try {
            dich = dao.taoHoSo(hs.hocSinh(), req.targetYearId(), hs.hoSo());
            id = dao.taoSuKien(hs.hoSo(), dich, hs.tongHop(), lop);
        } catch (DuplicateKeyException ex) {
            throw new LoiNamHoc(409, "ROLLOVER_CONFLICT", "items", hs.ten() + " đã có hồ sơ hoặc kết chuyển");
        }
        long lichSu = lopDao.xepLop(dich, lop, req.starts(), "Kết chuyển " + hs.quyetDinh());
        dao.dangKyMon(dich, id, mon);
        lopDao.ghiNhatKy(actor, "KET_CHUYEN_NAM_HOC", id, "CREATE", json.writeValueAsString(Map.of(
                "studentCode", hs.ma(), "sourceStudentYearId", hs.hoSo(), "targetStudentYearId", dich,
                "targetClassId", lop, "summaryId", hs.tongHop(), "decision", hs.quyetDinh(),
                "starts", req.starts(), "membershipId", lichSu, "status", "APPLIED")));
        return id;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public DaHuy huy(long id, HuyKetChuyenRequest req, String user) {
        long actor = giaoVu(user, true);
        var banDau = suKien(id, false);
        namHocWriteGuard.kiemTraHoSoNam(banDau.hoSoNguon());
        // Cùng khóa lớp đích với UC05 và UC06 trước khi kiểm tra dữ liệu phát sinh.
        lopDao.lop(List.of(banDau.lopDich()), true);
        var sk = suKien(id, true);
        if (!"APPLIED".equals(sk.trangThai()) || sk.hoSoDich() == null) {
            throw new LoiNamHoc(409, "NOT_APPLIED", "id", "Kết chuyển không còn hiệu lực");
        }
        if (sk.phienBan() != req.version() || !sk.equals(banDau)) {
            throw new LoiNamHoc(409, "VERSION_CONFLICT", "version", "Hãy tải lại kết chuyển");
        }
        if (!dao.hoSoConNguyen(sk)) {
            throw new LoiNamHoc(409, "TARGET_CHANGED", "id", "Hồ sơ, lớp hoặc đăng ký môn năm đích đã thay đổi");
        }
        var lyDo = dao.lyDoChanHuy(sk.hoSoDich());
        if (lyDo.isPresent()) {
            throw new LoiNamHoc(409, "TARGET_IN_USE", "id", "Năm đích đã có dữ liệu " + lyDo.get());
        }
        try {
            dao.huy(sk);
        } catch (DataIntegrityViolationException ex) {
            throw new LoiNamHoc(409, "TARGET_IN_USE", "id", "Hồ sơ năm đích đã có dữ liệu phụ thuộc");
        }
        var sau = new DaHuy(id, "CANCELLED", sk.phienBan() + 1);
        lopDao.ghiNhatKy(actor, "KET_CHUYEN_NAM_HOC", id, "CANCEL",
                json.writeValueAsString(Map.of("before", sk, "after", sau, "reason", req.reason().strip())));
        return sau;
    }

    private SuKien suKien(long id, boolean khoa) {
        return dao.timSuKien(id, khoa).orElseThrow(() ->
                new LoiNamHoc(404, "ROLLOVER_NOT_FOUND", "id", "Không tìm thấy kết chuyển"));
    }

    private long giaoVu(String user, boolean khoa) {
        return lopDao.giaoVu(user, khoa).orElseThrow(() ->
                new LoiNamHoc(403, "FORBIDDEN", "user", "Cần tài khoản giáo vụ đang hoạt động"));
    }

    private Lop lopNguon(long id) {
        var lop = lopDao.lop(List.of(id), false).get(id);
        if (lop == null) throw new LoiNamHoc(404, "CLASS_NOT_FOUND", "sourceClassId", "Không tìm thấy lớp nguồn");
        return lop;
    }

    private Nam namNguon(Lop lop, boolean khoa) {
        return dao.namHoc(lop.nam(), khoa).orElseThrow(() ->
                new LoiNamHoc(404, "YEAR_NOT_FOUND", "sourceClassId", "Không tìm thấy năm nguồn"));
    }

    private String ky(Object... data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(khoaKy.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(json.writeValueAsBytes(List.of(ROUTE, data))));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Không thể ký phương án kết chuyển", ex);
        }
    }
}
