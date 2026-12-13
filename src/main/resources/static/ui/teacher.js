function homerooms() {
  const rooms = classes.filter((c) =>
    assignments().some((x) => !x.subject && x.classId === c.id),
  );
  if (!rooms.some((c) => c.id === classId)) classId = rooms[0]?.id;
  return roomPick(rooms);
}
function saveRows(path, method, scope, items) {
  if (!items.length) return notify("Không có thay đổi để lưu.");
  return save(path, method, { ...scope, items });
}
// UC06 — chỉ gửi học sinh có thay đổi. Máy chủ kiểm tra ngày và khóa lần nữa khi ghi.
views.attendanceLock = () => attendance(true);
views.attendance = () => attendance(false);
async function attendance(office) {
  const room = office ? roomPick() : homerooms();
  const shifts = remember(
    "shift",
    [
      ["AM", "Buổi sáng"],
      ["PM", "Buổi chiều"],
    ],
    "Buổi",
  );
  const day = state.day || dateWithinYear();
  const controls = bar(
    room,
    field("Ngày", "day", "date", day, "data-memory"),
    shifts,
  );
  const scope = { classId, day, shift: state.shift };
  const path = office ? "attendance/lock" : "attendance";
  let data;
  try {
    data = await api(path + "?" + new URLSearchParams(scope));
  } catch (err) {
    return controls + empty(err.message);
  }
  if (office) {
    const title = data.locked ? "Mở khóa" : "Khóa buổi";
    const change = () =>
      dialog(title, reasonField(), "Xác nhận", (v) =>
        save(path, "PUT", {
          ...scope,
          reason: v.reason,
          locked: !data.locked,
          version: data.version,
        }),
      );
    return (
      controls +
      panel(
        "Trạng thái điểm danh",
        bar(
          pill(data.locked ? "Đã khóa" : "Chưa khóa", !data.locked),
          data.unlockedOn ? "Ngày mở " + date(data.unlockedOn) : "",
        ),
        day < today() ? primary(title, change) : "",
      )
    );
  }
  const statuses = [
    ["", "Chưa ghi"],
    ["PRESENT", "Có mặt"],
    ["P", "Nghỉ có phép"],
    ["K", "Nghỉ không phép"],
  ];
  function submit() {
    const items = data.items
      .map(({ studentYearId, version, status }, i) => {
        const value = $("att" + i).value;
        if (!value && status)
          throw Error("Vui lòng chọn trạng thái điểm danh.");
        return value && value !== status
          ? { studentYearId, version, status: value }
          : null;
      })
      .filter(Boolean);
    return saveRows(path, "PUT", scope, items);
  }
  function mark() {
    data.items.forEach((x, i) => {
      if (!$("att" + i).value) $("att" + i).value = "PRESENT";
    });
  }
  return (
    controls +
    panel(
      "Điểm danh · " + data.items.length + " học sinh",
      grid(
        ["Mã", "Học sinh", "Trạng thái"],
        data.items.map((s, i) => [
          e(s.code),
          e(s.name),
          `<select class="form-select" aria-label="${e(s.name)}" id="att${i}" ${data.readOnly ? "disabled" : ""}>${options(statuses, s.status)}</select>`,
        ]),
      ),
      data.readOnly
        ? pill("Chỉ xem", false)
        : bar(
            action("Có mặt cho dòng trống", mark),
            primary("Lưu điểm danh", submit),
          ),
    )
  );
}
// UC07
views.grades = async () => {
  const courses = await api("so-diem/phan-cong?maHocKy=" + termId);
  const courseSelect = remember(
    "course",
    courses.map((x) => [x.maMonLopHocKy, x.tenLop + " · " + x.tenMonHoc]),
    "Lớp và môn",
  );
  if (!courses.length) return empty("Chưa có phân công giảng dạy.");
  const course = courses.find((x) => x.maMonLopHocKy == state.course);
  const numeric = course.hinhThucDanhGia === "NUMBER";
  const periods = await api(
    "so-diem/dot-nhap-diem?maMonLopHocKy=" + state.course,
  );
  const controls = bar(
    courseSelect,
    remember(
      "period",
      periods.map((x) => [x.maDinhDanh, x.ten]),
      "Đợt nhập điểm",
    ),
  );
  if (!periods.length)
    return controls + empty("Chưa có đợt nhập điểm phù hợp cho môn này.");
  const data = await api(
    "so-diem?maMonLopHocKy=" + state.course + "&maDotNhapDiem=" + state.period,
  );
  const editable = [];
  function gradeCell(s, c) {
    const mark = s.danhSachDiem.find((x) => x.maCotDiem === c.maCotDiem);
    const value = mark?.diemSo ?? mark?.ketQuaDatHoacChuaDat ?? "";
    if (!mark?.duocPhepSua || !c.duocPhepSua)
      return `<span title="${e(mark?.lyDoKhongDuocSua || c.lyDoKhongDuocSua)}">${e(value || value === 0 ? value : "—")} ${icon("LockKeyhole")}</span>`;
    const i = editable.length;
    editable.push({ mark, value });
    const attrs = `id="mark${i}" aria-label="${e(s.hoTen + " " + c.maNghiepVu)}"`;
    const input = numeric
      ? `<input class="form-control" ${attrs} type="number" min="0" max="10" step=".1" value="${e(value)}">`
      : `<select class="form-select" ${attrs}>${options(
          [
            ["", "—"],
            ["D", "Đạt"],
            ["CD", "Chưa đạt"],
          ],
          value,
        )}</select>`;
    return (
      input +
      `<input id="note${i}" class="form-control mt-1" placeholder="Ghi chú" aria-label="Ghi chú ${e(s.hoTen)}" value="${e(mark.ghiChu)}">`
    );
  }
  function submit() {
    const changes = [];
    editable.forEach(({ mark, value }, i) => {
      const input = $("mark" + i),
        note = $("note" + i).value;
      if (!input.reportValidity())
        throw Error("Điểm từ 0 đến 10, tối đa một chữ số thập phân.");
      if (input.value === String(value) && note === (mark.ghiChu || "")) return;
      const row = {
        ma_ho_so_hoc_sinh_theo_nam: mark.maHoSoHocSinhTheoNam,
        ma_cot_diem: mark.maCotDiem,
        phien_ban: mark.phienBan,
        ghi_chu: note,
      };
      if (numeric) row.diem_so = input.value === "" ? null : +input.value;
      else row.ket_qua_dat_hoac_chua_dat = input.value || null;
      changes.push(row);
    });
    if (!changes.length) return notify("Chưa thay đổi điểm.");
    return save("so-diem/diem", "PUT", {
      ma_mon_lop_hoc_ky: +state.course,
      ma_dot_nhap_diem: +state.period,
      danh_sach_diem: changes,
    });
  }
  const columns = data.danhSachCotDiem;
  const table = grid(
    ["Học sinh", ...columns.map((x) => e(x.maNghiepVu))],
    data.danhSachHocSinh.map((s) => [
      e(s.hoTen) + "<p>" + e(s.maNghiepVuHocSinh || s.maNghiepVu) + "</p>",
      ...columns.map((c) => gradeCell(s, c)),
    ]),
  );
  return (
    controls +
    panel(
      course.tenMonHoc + " · " + course.tenLop,
      table,
      editable.length ? primary("Lưu điểm", submit) : pill("Chỉ xem", false),
    )
  );
};
// UC08
const ratings = [
  ["T", "Tốt"],
  ["K", "Khá"],
  ["D", "Đạt"],
  ["CD", "Chưa đạt"],
];
views.conduct = async () => {
  const controls = bar(homerooms());
  const scope = { classId, termId };
  const { items, locks } = await api("conduct?" + new URLSearchParams(scope));
  function submit() {
    const updates = [];
    items.forEach((s, i) => {
      const rating = $("rating" + i).value,
        comment = $("comment" + i).value;
      const change = { studentYearId: s.studentYearId, version: s.version };
      if (!locks.rating && rating && rating !== s.rating)
        change.rating = rating;
      if (!locks.comment && comment !== (s.comment || ""))
        change.comment = comment;
      if ("rating" in change || "comment" in change) updates.push(change);
    });
    return saveRows("conduct", "PATCH", scope, updates);
  }
  return (
    controls +
    panel(
      "Đánh giá của giáo viên chủ nhiệm",
      grid(
        ["Học sinh", "Buổi nghỉ", "Điểm đã ghi", "Mức rèn luyện", "Nhận xét"],
        items.map((s, i) => [
          e(s.name) + "<p>" + e(s.code) + "</p>",
          s.absences,
          e(s.results || "—"),
          `<select class="form-select" aria-label="Mức ${e(s.name)}" id="rating${i}" ${locks.rating ? "disabled" : ""}>${options(s.rating ? ratings : [["", "Chọn mức"], ...ratings], s.rating)}</select>`,
          `<textarea class="form-control" aria-label="Nhận xét ${e(s.name)}" id="comment${i}" maxlength="2000" ${locks.comment ? "disabled" : ""}>${e(s.comment)}</textarea>`,
        ]),
      ),
      locks.rating && locks.comment
        ? pill("Đã khóa", false)
        : primary("Lưu đánh giá", submit),
    )
  );
};
