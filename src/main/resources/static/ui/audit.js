// UC14 — bộ lọc theo thời gian ghi nhật ký, độc lập với năm học.
const auditNames = {
  PHAN_CONG_CHU_NGHIEM: "Phân công chủ nhiệm",
  PHAN_CONG_GIANG_DAY: "Phân công giảng dạy",
  CAN_BO: "Cán bộ",
  TAI_KHOAN: "Tài khoản",
  HOC_SINH: "Học sinh",
  HO_SO_HOC_SINH_THEO_NAM: "Hồ sơ năm học",
  LICH_SU_XEP_LOP: "Xếp và chuyển lớp",
  BUOI_DIEM_DANH: "Điểm danh",
  DIEM_HOC_SINH: "Điểm học sinh",
  DANH_GIA_REN_LUYEN: "Rèn luyện",
  KET_QUA_TONG_HOP: "Tổng hợp kết quả",
  KET_CHUYEN_NAM_HOC: "Kết chuyển",
  HO_SO_DANH_GIA_LAI: "Đánh giá lại",
  DOT_NHAP_DIEM: "Đợt nhập điểm",
  KHOA_COT_DIEM: "Khóa cột điểm",
  KHOA_DANH_GIA_REN_LUYEN: "Khóa rèn luyện",
  CREATE: "Tạo mới",
  TAO: "Tạo mới",
  UPDATE: "Cập nhật",
  ACCOUNT: "Cấp hoặc đổi quyền",
  CANCEL: "Hủy",
  LOCK: "Khóa",
  UNLOCK: "Mở khóa",
  CHOT: "Chốt kết quả",
  NHAP_DIEM: "Nhập điểm",
  CAP_NHAT_DIEM: "Sửa điểm",
  TAO_MOI: "Tạo mới",
  CAP_NHAT: "Cập nhật",
  TAO_KE_HOACH: "Tạo kế hoạch điểm danh",
  TAO_DOT_NHAP_DIEM: "Tạo đợt nhập điểm",
  CAP_NHAT_DOT_NHAP_DIEM: "Cập nhật đợt nhập điểm",
  KHOA_DOT_NHAP_DIEM: "Khóa đợt nhập điểm",
  MO_KHOA_DOT_NHAP_DIEM: "Mở khóa đợt nhập điểm",
  MO_KHOA_COT_DIEM: "Mở khóa cột điểm",
  KHOA_NHAN_XET_REN_LUYEN: "Khóa nhận xét",
  MO_KHOA_NHAN_XET_REN_LUYEN: "Mở khóa nhận xét",
  KHOA_MUC_REN_LUYEN: "Khóa mức rèn luyện",
  MO_KHOA_MUC_REN_LUYEN: "Mở khóa mức rèn luyện",
  diemSoNhan_10: "Điểm số",
  diemSoNhan10: "Điểm số",
  ketQuaDatHoacChuaDat: "Kết quả đánh giá",
  ghiChu: "Ghi chú",
  phienBan: "Phiên bản",
  maDotNhapDiem: "Mã đợt nhập điểm",
  maMonLopHocKy: "Mã môn theo lớp và học kỳ",
  maCotDiemApDungChoLop: "Mã cột điểm của lớp",
  maLop: "Mã lớp",
  maHocKy: "Mã học kỳ",
  maDinhDanh: "Mã định danh",
  ten: "Tên",
  ngayBatDau: "Ngày bắt đầu",
  ngayKetThuc: "Ngày kết thúc",
  choPhepNhapSauHan: "Cho phép nhập sau hạn",
  danhSachCotDiem: "Các mã cột điểm",
  dangKhoa: "Trạng thái khóa",
  khoaNhanXet: "Khóa nhận xét",
  khoaMucRenLuyen: "Khóa mức rèn luyện",
  rating: "Mức rèn luyện",
  comment: "Nhận xét",
  objectKey: "Mã đối tượng",
  staffId: "Mã giáo viên",
  studentId: "Mã học sinh",
  birth: "Ngày sinh",
  contact: "Địa chỉ liên hệ",
  className: "Lớp",
  grade: "Khối",
  subjectId: "Mã môn học",
  subjectName: "Môn học",
  basis: "Căn cứ",
  needsReview: "Cần đối chiếu",
  previous: "Lớp cũ",
  current: "Lớp mới",
  sessionId: "Mã buổi điểm danh",
  day: "Ngày",
  shift: "Buổi học",
  locked: "Trạng thái khóa",
  unlockedOn: "Ngày mở khóa",
  classIds: "Các mã lớp",
  weekdays: "Ngày trong tuần",
  shifts: "Buổi học",
  excludedDays: "Ngày nghỉ",
  createdCount: "Số buổi đã tạo",
  existingCount: "Số buổi đã có",
  attendance: "Điểm danh",
  subjects: "Đăng ký môn học",
  value: "Giá trị",
  name: "Họ tên",
  login: "Tài khoản",
  active: "Hoạt động",
  role: "Vai trò",
  code: "Mã",
  status: "Trạng thái",
  version: "Phiên bản",
  studentCode: "Mã học sinh",
  termId: "Mã học kỳ",
  classId: "Mã lớp",
  studentYearId: "Mã hồ sơ năm học",
  maHoSoHocSinhTheoNam: "Mã hồ sơ năm học",
  lanTongHop: "Lần tổng hợp",
  giaiDoanTongHop: "Giai đoạn",
  diemTuyenSinh: "Điểm tuyển sinh",
  phienBanCu: "Phiên bản cũ",
  starts: "Từ ngày",
  ends: "Đến ngày",
  reason: "Lý do",
  targetClassId: "Mã lớp đích",
  sourceStudentYearId: "Hồ sơ nguồn",
  targetStudentYearId: "Hồ sơ đích",
  summaryId: "Mã tổng hợp",
  decision: "Quyết định",
  membershipId: "Mã lịch sử lớp",
  maCotDiem: "Mã cột điểm",
  ...roles,
  ...decisions,
  YEAR: "Cả năm",
  HK1: "Học kỳ I",
  HK2: "Học kỳ II",
};
const auditName = (key) =>
  Object.hasOwn(auditNames, key) ? auditNames[key] : key;
const auditDate = new Intl.DateTimeFormat("vi-VN", {
  timeZone: "Asia/Ho_Chi_Minh",
  day: "2-digit",
  month: "2-digit",
  year: "numeric",
  hour: "2-digit",
  minute: "2-digit",
  second: "2-digit",
});
function auditHeading() {
  const scope = me.role === "ADMIN" ? "Toàn trường" : "Thao tác của tôi";
  return `<div class="heading mb-4"><div><h1>Nhật ký hoạt động</h1><p>${scope} · Tất cả năm học · Giờ Việt Nam</p></div>${action("Tải lại", renderPage)}</div>`;
}
const auditFilter = { page: 0, size: 20 };
function auditPage(page) {
  auditFilter.page = page;
  return renderPage();
}
$("screen").addEventListener("submit", (ev) => {
  if (ev.target.id !== "auditFilter") return;
  ev.preventDefault();
  const values = Object.fromEntries(new FormData(ev.target));
  if (values.from && values.to && values.from > values.to)
    return notify("Ngày kết thúc phải từ ngày bắt đầu trở đi.");
  Object.assign(auditFilter, values);
  auditPage(0);
});
views.audit = async () => {
  const params = new URLSearchParams(
    Object.entries(auditFilter).filter(([, v]) => v !== ""),
  );
  const { items, total, page, size, entities, actions } = await api(
    "audit-logs?" + params,
  );
  const choices = (keys) => [
    ["", "Tất cả"],
    ...keys.map((k) => [k, auditName(k)]),
  ];
  const f = auditFilter;
  const filters = `<form id="auditFilter">
 ${field("Từ ngày", "from", "date", f.from, "")}
 ${field("Đến ngày", "to", "date", f.to, "")}
 ${me.role === "ADMIN" ? field("Người thực hiện", "actor", "search", f.actor, 'maxlength="120" placeholder="Tên hoặc tài khoản"') : ""}
 ${select("Nghiệp vụ", "entity", choices(entities), f.entity, "")}
 ${select("Thao tác", "action", choices(actions), f.action, "")}
 ${field("Tìm mã", "q", "search", f.q, 'maxlength="150" placeholder="Mã nhật ký hoặc đối tượng"')}
 ${select(
   "Số dòng",
   "size",
   [
     [10, 10],
     [20, 20],
     [50, 50],
     [100, 100],
   ],
   size,
 )}
 <div class="d-flex gap-2"><button class="btn btn-primary">${icon("Search")}Tìm kiếm</button>${action(
   "Đặt lại",
   () => {
     for (const k of Object.keys(f)) delete f[k];
     f.size = 20;
     return auditPage(0);
   },
 )}</div></form>`;
  const table = grid(
    ["Thời gian", "Người thực hiện", "Nghiệp vụ", "Thao tác", ""],
    items.map((x) => [
      `${e(auditDate.format(new Date(x.time)))}<p>#${x.id}</p>`,
      `<b>${e(x.name)}</b><p>${e(x.login)}</p>`,
      `${e(auditName(x.entity))}<p>Mã ${e(x.objectKey)}</p>`,
      pill(auditName(x.action), !["LOCK", "CANCEL"].includes(x.action)),
      action("Chi tiết", () => openAudit(x.id), "light", "Eye"),
    ]),
  );
  const pages = Math.ceil(total / size);
  const pager =
    pages > 1
      ? bar(
          page ? action("Trước", () => auditPage(page - 1)) : "",
          `<span>Trang ${page + 1} / ${pages}</span>`,
          page + 1 < pages ? action("Sau", () => auditPage(page + 1)) : "",
        )
      : "";
  return filters + panel(number(total) + " hoạt động", table, pager);
};
const auditOptions = {
  rating: Object.fromEntries(ratings),
  ketQuaDatHoacChuaDat: { D: "Đạt", CD: "Chưa đạt" },
  attendance: { PRESENT: "Có mặt", P: "Nghỉ có phép", K: "Nghỉ không phép" },
  status: {
    ACTIVE: "Đang học", MG: "Miễn học", KH: "Không học",
    APPLIED: "Đã kết chuyển", CANCELLED: "Đã hủy",
  },
  shift: { AM: "Sáng", PM: "Chiều" },
  role: roles,
  decision: decisions,
  giaiDoanTongHop: Object.fromEntries(stages),
};
const auditEmpty = (v) => v == null || v === "";
const auditDateKeys = new Set([
  "starts", "ends", "birth", "day", "unlockedOn", "excludedDays", "ngayBatDau", "ngayKetThuc",
]);

function auditValue(key, value) {
  if (auditEmpty(value)) return "—";
  if (Array.isArray(value)) {
    const separator = value.some((item) => typeof item === "object") ? "<hr>" : ", ";
    return value.map((item) => auditValue(key, item)).join(separator) || "—";
  }
  if (typeof value === "object")
    return Object.entries(value).map(([k, v]) =>
      `<div><b>${e(auditName(k))}</b> · ${auditValue(k, v)}</div>`
    ).join("") || "—";
  if (typeof value === "boolean") {
    if (key === "dangKhoa" || key === "locked") return value ? "Đã khóa" : "Đang mở";
    return value ? "Có" : "Không";
  }
  // normalizeKeys giữ dấu gạch dưới trước chữ số trong diem_so_nhan_10.
  if (["diemSoNhan_10", "diemSoNhan10"].includes(key) && /^\d+$/.test(value))
    return number(Number(value) / 10);
  if (auditDateKeys.has(key) && /^\d{4}-\d{2}-\d{2}$/.test(value)) return date(value);
  const options = key === "shifts" ? auditOptions.shift : auditOptions[key];
  return e(options && Object.hasOwn(options, value) ? options[value] : value);
}

function auditFields(entity, value) {
  if (value == null) return {};
  if (Array.isArray(value) && entity === "DANH_GIA_REN_LUYEN")
    return { rating: value[0], comment: value[1] };
  if (typeof value === "object" && !Array.isArray(value)) return { ...value };
  if (entity === "BUOI_DIEM_DANH") return { attendance: value };
  if (entity?.startsWith("PHAN_CONG_")) return { staffId: value };
  if (entity === "HO_SO_HOC_SINH_THEO_NAM") return { subjects: value };
  return { value };
}

function auditFacts(fields) {
  return Object.entries(fields).map(([key, value]) =>
    `<div><dt>${e(auditName(key))}</dt><dd>${auditValue(key, value)}</dd></div>`
  ).join("");
}

function auditAttendance(summary, current) {
  const title = [
    summary.className && "Lớp " + summary.className,
    "Buổi " + auditOptions.shift[summary.shift].toLowerCase(),
    date(summary.day),
  ].filter(Boolean).join(" · ");
  const source = current
    ? "Phiếu hiện tại của buổi này. Nhật ký cũ chỉ lưu thay đổi của từng học sinh."
    : "Tình hình cả lớp ngay sau lần lưu này";
  return `<section class="audit-attendance">
    <h3>${e(title)}</h3><p>${source}</p>
    ${attendanceSummaryHtml(summary)}
  </section>`;
}

function auditDetails(entry, changes) {
  const { before, after, duLieuCu, duLieuMoi, truoc, sau, reason, lyDo, attendanceSummary, currentAttendance, ...rest } =
    auditFields(entry.entity, changes);
  let student = "";
  if (attendanceSummary && rest.studentName) {
    student = e(rest.studentName) + (rest.studentCode ? `<br><small>${e(rest.studentCode)}</small>` : "");
    delete rest.studentName;
    delete rest.studentCode;
  }
  const old = auditFields(entry.entity, before ?? duLieuCu ?? truoc);
  const next = auditFields(entry.entity, after ?? duLieuMoi ?? sau);
  // UC13 lưu trạng thái trước và sau thành các cặp trường riêng.
  for (const key of ["dangKhoa", "khoaNhanXet", "khoaMucRenLuyen", "phienBan"]) {
    if (!Object.hasOwn(rest, key + "Truoc") && !Object.hasOwn(rest, key + "Sau")) continue;
    old[key] = rest[key + "Truoc"];
    next[key] = rest[key + "Sau"];
    delete rest[key + "Truoc"];
    delete rest[key + "Sau"];
  }

  const keys = new Set([...Object.keys(old), ...Object.keys(next)]);
  const rows = [];
  const versions = [];
  for (const key of keys) {
    const a = old[key], b = next[key];
    if (auditEmpty(a) && auditEmpty(b)) continue;
    if (JSON.stringify(a) === JSON.stringify(b)) {
      rest[key] = a;
      continue;
    }
    const version = key === "phienBan" || key === "version";
    const tone = key === "attendance" ? ({ P: "excused", K: "unexcused" }[b] || "") : "";
    const row = `<tr class="${version ? "audit-version" : "audit-change"}">
      <th scope="row">${key === "attendance" && student ? student : e(auditName(key))}</th>
      <td>${auditValue(key, a)}</td><td class="${tone}">${auditValue(key, b)}</td></tr>`;
    if (version) versions.push(row);
    else rows.push(row);
  }
  rows.push(...versions);
  const why = reason ?? lyDo;
  const comparison = rows.length ? `
    <div class="audit-compare">
      <table aria-label="Nội dung thay đổi">
        <thead><tr><th scope="col">${student ? "Học sinh" : "Nội dung"}</th><th scope="col">Trước thay đổi</th><th scope="col">Sau thay đổi</th></tr></thead>
        <tbody>${rows.join("")}</tbody>
      </table>
    </div>` : "";
  return `<div class="audit-detail">
    <div class="audit-heading"><strong>${e(auditName(entry.entity))}</strong>
      <span>${e(auditName(entry.action))}</span></div>
    <dl class="audit-facts">
      <div><dt>Người thực hiện</dt><dd>${e(entry.name)} <span>(${e(entry.login)})</span></dd></div>
      <div><dt>Thời gian</dt><dd>${e(auditDate.format(new Date(entry.time)))}</dd></div>
    </dl>
    ${comparison}
    ${attendanceSummary ? auditAttendance(attendanceSummary, currentAttendance) : ""}
    ${why ? `<div class="audit-reason"><b>Lý do</b> ${auditValue("reason", why)}</div>` : ""}
    <section><h3>${rows.length ? "Thông tin liên quan" : "Thông tin đã ghi"}</h3>
      <dl class="audit-facts">${auditFacts({ ...rest, objectKey: entry.objectKey })}</dl>
    </section>
  </div>`;
}

async function openAudit(id) {
  const stamp = epoch;
  const { entry: x, changes } = await api("audit-logs/" + id);
  if (stamp !== epoch) return;
  dialog("Nhật ký #" + id, auditDetails(x, changes));
}
