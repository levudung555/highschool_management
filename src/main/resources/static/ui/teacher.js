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
function attendanceSummaryHtml({ present, excused, unexcused, unmarked }) {
  function row(tone, label, count, students = []) {
    const names = students.map(({ name, code }) =>
      `<span>${e(name)}${code ? ` <small>(${e(code)})</small>` : ""}</span>`
    ).join("");
    return `<div class="attendance-row ${tone}">
      <strong>${label}</strong><b>${count} học sinh</b>
      ${names ? `<div class="attendance-names">${names}</div>` : ""}
    </div>`;
  }
  return `<div class="attendance-summary">
    ${row("present", "Có mặt", present)}
    ${row("excused", "Nghỉ có phép", excused.length, excused)}
    ${row("unexcused", "Nghỉ không phép", unexcused.length, unexcused)}
    ${unmarked ? row("unmarked", "Chưa ghi", unmarked) : ""}
  </div>`;
}

function summarizeAttendance(items) {
  const summary = { present: 0, excused: [], unexcused: [], unmarked: 0 };
  for (const student of items) {
    if (student.status === "PRESENT") summary.present++;
    else if (student.status === "P") summary.excused.push(student);
    else if (student.status === "K") summary.unexcused.push(student);
    else summary.unmarked++;
  }
  return attendanceSummaryHtml(summary);
}

function refreshAttendanceSummary() {
  const fields = $("screen").querySelectorAll("[data-attendance-status]");
  const items = Array.from(fields, (field) => ({
    status: field.value, name: field.getAttribute("aria-label"), code: field.dataset.code,
  }));
  $("attendanceSummary").innerHTML = summarizeAttendance(items);
}
$("screen").addEventListener("change", (ev) => {
  if (ev.target.matches("[data-attendance-status]")) refreshAttendanceSummary();
});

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
    refreshAttendanceSummary();
  }
  return (
    controls +
    panel(
      "Điểm danh · " + data.items.length + " học sinh" +
        (data.countsForYear
          ? " · Tính vào chuyên cần cả năm"
          : " · Không tính vào chuyên cần cả năm"),
      `<div id="attendanceSummary" aria-live="polite">${summarizeAttendance(data.items)}</div>` +
      grid(
        ["Mã", "Học sinh", "Trạng thái"],
        data.items.map((s, i) => [
          e(s.code),
          e(s.name),
          `<select class="form-select" aria-label="${e(s.name)}" id="att${i}" data-attendance-status
            data-code="${e(s.code)}" ${data.readOnly ? "disabled" : ""}>${options(statuses, s.status)}</select>`,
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
const gradeTypeNames = { TX: "Thường xuyên", GK: "Giữa kỳ", CK: "Cuối kỳ" };
const gradePeriodStatusNames = {
  CHUA_BAT_DAU: "Chưa đến thời gian nhập",
  DANG_MO: "Đang mở",
  HET_HAN: "Đã hết hạn",
  DA_KHOA: "Đã khóa",
  NHAP_SAU_HAN: "Được nhập sau hạn",
};
const gradeReasonNames = {
  KHONG_CO_QUYEN_NHAP_DIEM: "Bạn không được phân quyền nhập loại điểm này",
  CHUA_CHON_DOT_NHAP_DIEM: "Chọn một đợt nhập điểm để sửa",
  COT_DIEM_KHONG_THUOC_DOT: "Cột điểm không nằm trong đợt đang chọn",
  DOT_NHAP_DIEM_DA_KHOA: "Đợt nhập điểm đã bị khóa",
  DOT_NHAP_DIEM_CHUA_BAT_DAU: "Chưa đến thời gian nhập điểm",
  DOT_NHAP_DIEM_HET_HAN: "Đợt nhập điểm đã hết hạn",
  COT_DIEM_DA_KHOA: "Cột điểm đã bị khóa",
  CHUA_DANG_KY_HOC_MON: "Học sinh chưa đăng ký môn học này",
  HOC_SINH_KHONG_DUOC_NHAP_DIEM: "Học sinh được miễn hoặc không học môn này",
  DIEM_THUOC_LOP_CU: "Điểm thuộc lớp trước đó, chỉ xem",
};
const gradeReason = (code) => gradeReasonNames[code] || code || "Chỉ xem";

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
  const allGrades = "ALL";
  const controls = bar(
    courseSelect,
    remember(
      "period",
      [
        [allGrades, "Tất cả cột điểm · chỉ xem"],
        ...periods.map((period) => [
          period.maDinhDanh,
          `${period.ten} · ${gradePeriodStatusNames[period.trangThai] || period.trangThai} · ${date(period.ngayBatDau)}–${date(period.ngayKetThuc)}`,
        ]),
      ],
      "Đợt nhập điểm",
    ),
  );
  const selectedPeriod = periods.find((x) => x.maDinhDanh == state.period);
  const periodQuery =
    state.period === allGrades ? "" : "&maDotNhapDiem=" + state.period;
  const data = await api("so-diem?maMonLopHocKy=" + state.course + periodQuery);
  const allowedTypes = course.danhSachLoaiDiemDuocNhap || [];
  const allowedColumns = selectedPeriod
    ? data.danhSachCotDiem
        .filter((column) =>
          selectedPeriod.danhSachCotDiemDuocNhap.includes(column.maCotDiem),
        )
        .map((column) => column.maNghiepVu)
    : [];
  const statusText = selectedPeriod
    ? gradePeriodStatusNames[selectedPeriod.trangThai] || selectedPeriod.trangThai
    : "Chỉ xem toàn bộ điểm";
  const conditionPanel = panel(
    "Phân công và điều kiện nhập điểm",
    grid(
      ["Thông tin", "Chi tiết"],
      [
        ["Nhiệm vụ", "Giáo viên bộ môn · " + e(course.tenMonHoc)],
        ["Lớp / học kỳ", e(course.tenLop) + " · Học kỳ " + data.soThuTuHocKy],
        [
          "Loại điểm được nhập",
          allowedTypes.map((type) => gradeTypeNames[type] || type).join(", ") || "Chỉ xem",
        ],
        [
          "Đợt và thời gian",
          selectedPeriod
            ? `${e(selectedPeriod.ten)} · ${e(statusText)} · ${date(selectedPeriod.ngayBatDau)}–${date(selectedPeriod.ngayKetThuc)}${selectedPeriod.choPhepNhapSauHan ? " · Cho phép nhập sau hạn" : ""}`
            : "Đang xem tất cả cột điểm; chọn một đợt để xem điều kiện nhập và sửa điểm.",
        ],
        [
          "Cột thuộc đợt",
          selectedPeriod
            ? allowedColumns.map(e).join(", ") || "Không có cột được nhập"
            : "Tất cả cột của môn",
        ],
      ],
    ),
  );
  const editable = [];
  function gradeCell(s, c) {
    const mark = s.danhSachDiem.find((x) => x.maCotDiem === c.maCotDiem);
    const value = mark?.diemSo ?? mark?.ketQuaDatHoacChuaDat ?? "";
    if (!mark?.duocPhepSua || !c.duocPhepSua) {
      const reason = mark?.lyDoKhongDuocSua || c.lyDoKhongDuocSua;
      const showReason = reason && reason !== "CHUA_CHON_DOT_NHAP_DIEM";
      return `<span title="${e(gradeReason(reason))}">${e(value || value === 0 ? value : "—")} ${icon("LockKeyhole")}${showReason ? `<small class="d-block">${e(gradeReason(reason))}</small>` : ""}</span>`;
    }
    const i = editable.length;
    editable.push({ mark, value, column: c, inputId: "mark" + i });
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
    [
      "Học sinh",
      ...columns.map((column) => {
        const stateLabel = column.dangKhoa
          ? "Đã khóa"
          : selectedPeriod && column.duocPhepSua
            ? "Được phép nhập"
            : selectedPeriod && column.lyDoKhongDuocSua
              ? gradeReason(column.lyDoKhongDuocSua)
              : gradeTypeNames[column.loai] || column.loai;
        return `${e(column.maNghiepVu)}<small class="d-block">${e(stateLabel)}</small>`;
      }),
    ],
    data.danhSachHocSinh.map((s) => [
      e(s.hoTen) + "<p>" + e(s.maNghiepVuHocSinh || s.maNghiepVu) + "</p>",
      ...columns.map((c) => gradeCell(s, c)),
    ]),
  );
  const editableColumns = [
    ...new Map(
      editable.map(({ column }) => [
        column.maCotDiem,
        [column.maCotDiem, column.maNghiepVu],
      ]),
    ).values(),
  ];
  function applyCommonGrade() {
    const valueInput = $("bulkValue");
    if (!valueInput.reportValidity()) return;
    const columnId = $("bulkColumn").value;
    const targets = editable.filter((item) => item.column.maCotDiem == columnId);
    if (!targets.length) return notify("Không có ô nào được phép sửa trong cột này.");
    targets.forEach((item) => {
      $(item.inputId).value = valueInput.value;
    });
    const columnName =
      editableColumns.find(([id]) => id == columnId)?.[1] || "đã chọn";
    notify(
      `Đã áp dụng điểm ${valueInput.value} cho ${targets.length} học sinh ở cột ${columnName}. Các ô không được phép sửa được giữ nguyên.`,
    );
  }
  const commonGradeEntry = editableColumns.length
    ? panel(
        "Nhập nhanh điểm giống nhau",
        bar(
          select("Cột điểm", "bulkColumn", editableColumns, null, 'id="bulkColumn"'),
          numeric
            ? field(
                "Điểm chung",
                "bulkValue",
                "number",
                "",
                'id="bulkValue" required min="0" max="10" step="0.1"',
              )
            : select(
                "Kết quả chung",
                "bulkValue",
                [
                  ["", "Chọn kết quả"],
                  ["D", "Đạt"],
                  ["CD", "Chưa đạt"],
                ],
                "",
                'id="bulkValue" required',
              ),
          action("Áp dụng cho học sinh đủ điều kiện", applyCommonGrade),
        ) +
          '<p class="text-muted mb-0">Chỉ điền vào các ô giáo viên được phép sửa; ô bị khóa hoặc không đủ điều kiện sẽ không bị thay đổi.</p>',
      )
    : "";
  return (
    controls +
    conditionPanel +
    commonGradeEntry +
    panel(
      "Sổ điểm · " + course.tenLop + " · " + course.tenMonHoc,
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

function conductResult(subject) {
  if (!subject) return "—";
  if (subject.trangThai === "MG") return "Miễn học";
  if (subject.trangThai === "KH") return "Không học";
  if (subject.trangThai !== "ACTIVE") return "Chưa đăng ký";
  if (subject.trungBinh != null)
    return `<strong class="conduct-average">${Number(subject.trungBinh).toFixed(1).replace(".", ",")}</strong>`;
  if (subject.ketQua) return subject.ketQua === "D" ? "Đạt" : "Chưa đạt";
  const numeric = subject.hinhThuc === "NUMBER";
  const label = numeric ? "Chưa đủ điểm" : "Chưa đủ đánh giá";
  const reason = numeric ? "Chưa đủ điểm để tính trung bình" : label;
  const hint = subject.thieu.length
    ? reason + " · Thiếu " + subject.thieu.join(", ")
    : "Chưa có đủ dữ liệu đánh giá môn này";
  return `<span class="conduct-missing" title="${e(hint)}" aria-label="${e(hint)}">${label}</span>`;
}

function conductDetails(student) {
  const subjects = student.results || [];
  const labels = subjects.flatMap((m) => m.chiTiet.map((c) => c.cot));
  const columns = [...new Set(labels)].sort((a, b) => {
    const order = (key) => key.startsWith("TX") ? 1 : key.startsWith("GK") ? 2 : 3;
    return order(a) - order(b) || a.localeCompare(b, "vi", { numeric: true });
  });
  const rows = subjects.map((m) => {
    const marks = new Map(m.chiTiet.map((c) => [c.cot, c.giaTri]));
    const notes = m.chiTiet.filter((c) => c.ghiChu)
      .map((c) => e(c.cot + " · " + c.ghiChu));
    const missing = m.trangThai === "ACTIVE" && m.thieu.length
      ? `<small class="d-block">Thiếu ${e(m.thieu.join(", "))}</small>`
      : "";
    return [
      e(m.tenMon),
      ...columns.map((column) => {
        if (!marks.has(column)) return "—";
        const value = marks.get(column);
        if (value == null)
          return m.trangThai === "ACTIVE" ? '<span class="conduct-missing">Thiếu</span>' : "—";
        if (m.hinhThuc === "LEVEL") return value === "D" ? "Đạt" : "Chưa đạt";
        return e(value.replace(".", ","));
      }),
      conductResult(m) + missing,
      notes.join("<br>") || "—",
    ];
  });
  dialog(
    `${student.name} · ${student.code}`,
    '<div class="conduct-details">' +
      grid(["Môn học", ...columns.map(e), "TB / Kết quả", "Ghi chú"], rows) +
      "</div>",
  );
}

views.conduct = async () => {
  const room = homerooms();
  const scope = { classId, termId };
  const query = new URLSearchParams(scope);
  const { items, locks, hocKy } = await api("conduct?" + query);
  const closed = today() > yearData().ends;
  const subjects = items[0]?.results || [];
  function changes() {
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
    return updates;
  }
  function submit() {
    return saveRows("conduct", "PATCH", scope, changes());
  }
  function exportReport() {
    if (changes().length)
      return notify("Hãy lưu đánh giá vừa chỉnh sửa trước khi xuất Excel.");
    const name = `RenLuyen-${hocKy.tenLop}-HK${hocKy.thuTu}-${hocKy.namHoc}.xlsx`;
    return download("conduct/report.xlsx?" + query, name);
  }
  return (
    bar(room, items.length ? primary("Xuất Excel", exportReport, "Download") : "") +
    '<div class="conduct-class">' +
    panel(
      "Đánh giá của giáo viên chủ nhiệm",
      '<div class="conduct-guide"><strong>Trung bình môn = (Tổng điểm TX + 2 × GK + 3 × CK) / (Số cột TX + 5)</strong>' +
        '<span>Mỗi môn cần đủ các điểm TX, giữa kỳ và cuối kỳ. Chọn “Chi tiết” để xem điểm còn thiếu.</span></div>' +
      grid(
        [
          "Học sinh",
          "Buổi nghỉ",
          ...subjects.map((m) => e(m.tenMon)),
          "Mức rèn luyện",
          "Nhận xét",
        ],
        items.map((s, i) => [
          e(s.name) + "<small>" + e(s.code) + "</small>" +
            (subjects.length ? action("Chi tiết", () => conductDetails(s)) : ""),
          s.absences,
          ...subjects.map((subject) =>
            conductResult(s.results.find((m) => m.monId === subject.monId)),
          ),
          `<select class="form-select" aria-label="Mức ${e(s.name)}" id="rating${i}" ${closed || locks.rating ? "disabled" : ""}>${options(s.rating ? ratings : [["", "Chọn mức"], ...ratings], s.rating)}</select>`,
          `<textarea class="form-control" aria-label="Nhận xét ${e(s.name)}" id="comment${i}" maxlength="2000" ${closed || locks.comment ? "disabled" : ""}>${e(s.comment)}</textarea>`,
        ]),
      ),
      closed || (locks.rating && locks.comment)
        ? pill("Đã khóa", false)
        : primary("Lưu đánh giá", submit),
    ) +
    "</div>"
  );
};
