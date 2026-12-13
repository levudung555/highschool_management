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
  studentYearId: "Mã hồ sơ năm",
  maHoSoHocSinhTheoNam: "Mã hồ sơ năm",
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
// Chỉ hiển thị các trường thực sự có trong bản ghi, kể cả số 0 và false.
function auditValue(value) {
  if (value == null || value === "") return "—";
  if (typeof value === "boolean") return value ? "Có" : "Không";
  if (Array.isArray(value))
    return value.length ? value.map(auditValue).join("<br>") : "—";
  if (typeof value !== "object") return e(value);
  return (
    Object.entries(value)
      .map(
        ([k, v]) =>
          `<div><span class="text-secondary">${e(auditName(k))}</span> · ${auditValue(v)}</div>`,
      )
      .join("") || "—"
  );
}
async function openAudit(id) {
  const stamp = epoch;
  const { entry: x, changes } = await api("audit-logs/" + id);
  if (stamp !== epoch) return;
  const { before, after, duLieuCu, duLieuMoi, reason, lyDo, ...rest } =
    changes ?? {};
  const old = before ?? duLieuCu,
    next = after ?? duLieuMoi;
  const info = `<b>${e(auditName(x.entity))} · ${e(auditName(x.action))}</b><p>${e(x.name)} (${e(x.login)}) · ${e(auditDate.format(new Date(x.time)))}</p><p>Mã đối tượng ${e(x.objectKey)}</p>`;
  const why = reason ?? lyDo;
  const reasonText = why
    ? `<div class="alert alert-light mt-3"><b>Lý do</b> · ${auditValue(why)}</div>`
    : "";
  const comparison =
    old != null || next != null
      ? grid(
          ["Trước thay đổi", "Sau thay đổi"],
          [[auditValue(old), auditValue(next)]],
        )
      : '<p class="mt-3">Bản ghi này không lưu cặp giá trị trước và sau.</p>';
  const data =
    changes && typeof changes === "object" && !Array.isArray(changes)
      ? rest
      : changes;
  dialog(
    "Nhật ký #" + id,
    `<div class="audit-detail">${info}${reasonText}${comparison}<div class="mt-3">${auditValue(data)}</div></div>`,
  );
}
