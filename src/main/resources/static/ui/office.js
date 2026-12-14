const yearData = () => years.find((y) => y.id == currentYear);
const dateWithinYear = () =>
  inSession(yearData()) ? today() : yearData().starts;
function toggleAll(name) {
  return action("Chọn / bỏ tất cả", () => {
    const boxes = Array.from(document.getElementsByName(name));
    const value = boxes.some((x) => !x.checked);
    boxes.forEach((x) => (x.checked = value));
  });
}
views.attendancePlan = async () => {
  const year = years.find((item) => item.id == currentYear);
  if (!year) return empty("Chọn năm học để lập kế hoạch điểm danh.");
  if (!classes.length) return empty("Năm học chưa có lớp để lập kế hoạch điểm danh.");

  const weekdays = [
    [1, "Thứ 2"],
    [2, "Thứ 3"],
    [3, "Thứ 4"],
    [4, "Thứ 5"],
    [5, "Thứ 6"],
    [6, "Thứ 7"],
  ];
  const shifts = [
    ["AM", "Buổi sáng"],
    ["PM", "Buổi chiều"],
  ];

  async function createPlan() {
    const body = {
      yearId: +currentYear,
      classIds: checked("attendanceClass"),
      weekdays: checked("attendanceWeekday").map(Number),
      shifts: Array.from(
        document.querySelectorAll('input[name="attendanceShift"]:checked'),
        (input) => input.value,
      ),
      excludedDays: state.attendanceExcludedDays || [],
    };
    if (!body.classIds.length) throw Error("Chọn ít nhất một lớp.");
    if (!body.weekdays.length) throw Error("Chọn ít nhất một ngày trong tuần.");
    if (!body.shifts.length) throw Error("Chọn ít nhất một buổi.");

    const result = await api("attendance/schedule", "POST", body);
    await renderPage();
    notify(
      `Đã tạo ${number(result.createdCount)} buổi mới; ${number(result.existingCount)} buổi đã tồn tại được giữ nguyên.`,
    );
  }

  function addExcludedDay() {
    const day = $("attendanceExcludedDay").value;
    if (!day) throw Error("Chọn ngày nghỉ cần bỏ qua.");
    if (day < year.starts || day > year.ends)
      throw Error("Ngày nghỉ phải nằm trong khoảng năm học.");
    state.attendanceExcludedDays = [
      ...new Set([...(state.attendanceExcludedDays || []), day]),
    ].sort();
    return renderPage();
  }

  function removeExcludedDay(day) {
    state.attendanceExcludedDays = (state.attendanceExcludedDays || []).filter(
      (item) => item !== day,
    );
    return renderPage();
  }

  const excludedDays = state.attendanceExcludedDays || [];

  return (
    panel(
      "Khoảng thời gian",
      `<div class="attendance-plan-range"><span>Năm học ${e(year.code)}</span><strong>${date(year.starts)} – ${date(year.ends)}</strong></div><p class="attendance-plan-hint">Ngày bắt đầu và kết thúc được tính vào kế hoạch nếu trùng ngày học đã chọn.</p>`,
    ) +
    panel(
      "Ngày học và buổi học",
      `<div class="attendance-plan-options">${weekdays.map(([id, label]) => check("attendanceWeekday", id, label, true)).join("")}${shifts.map(([id, label]) => check("attendanceShift", id, label, true)).join("")}</div>
       <p class="attendance-plan-hint">Mỗi buổi có phiếu điểm danh riêng. Mỗi lớp chỉ tính chuyên cần một buổi mỗi ngày. Khi tạo mới cả hai buổi, hệ thống tính buổi sáng. Khi bổ sung lịch, hệ thống giữ buổi đang được tính.</p>`,
    ) +
    panel(
      "Ngày nghỉ cần bỏ qua",
      '<div class="attendance-plan-exclusions">' +
        bar(
          field("Ngày nghỉ", "excludedDay", "date", "", 'id="attendanceExcludedDay"'),
          action("Thêm ngày nghỉ", addExcludedDay),
          ...excludedDays.map(
            (day) =>
              `<span class="tag amber">${date(day)}</span>${action("Bỏ", () => removeExcludedDay(day), "light")}`,
          ),
        ) +
        '<p class="attendance-plan-hint">Ngày nghỉ trong danh sách sẽ không tạo buổi và không tính vào chuyên cần.</p>' +
        '</div>',
    ) +
    panel(
      "Lớp áp dụng",
      bar(toggleAll("attendanceClass")) +
        grid(
          ["Chọn", "Lớp", "Khối"],
          classes.map((room) => [
            check("attendanceClass", room.id, "", true),
            e(room.name),
            room.grade,
          ]),
        ),
      primary("Tạo kế hoạch điểm danh", () =>
        dialog(
          "Tạo kế hoạch điểm danh",
          `<p>Tạo buổi từ ${date(year.starts)} đến ${date(year.ends)} theo các ngày, buổi và lớp đã chọn. Buổi đã có sẽ được giữ nguyên.</p>`,
          "Tạo kế hoạch",
          createPlan,
        ),
      ),
    )
  );
};
// UC03
views.intake = async () => {
  const path = "nam-hoc/" + currentYear;
  const page = state.sourcePage || 0;
  const source = await api(
    path +
      "/hoc-sinh-nguon?size=50&page=" +
      page +
      "&tuKhoa=" +
      encodeURIComponent(state.search || ""),
  );
  async function processImport(file) {
    let result;
    if (file) {
      const data = new FormData();
      data.append("file", file);
      result = await api(path + "/tiep-nhan/import", "POST", data);
    } else {
      const ids = checked("sourceStudent");
      if (!ids.length) return notify("Chọn học sinh cần tiếp nhận.");
      const scores = {};
      for (const id of ids) {
        const input = $("score" + id);
        if (!input.reportValidity()) return;
        if (input.value) scores[id] = +input.value;
      }
      result = await api(path + "/tiep-nhan/hang-loat", "POST", {
        danhSachMaHocSinh: ids,
        diemTheoId: scores,
      });
    }
    state.sourcePage = 0;
    await renderPage();
    dialog(
      "Kết quả tiếp nhận",
      `<p>Mới tiếp nhận ${result.tiepNhanMoi} · Đã có ${result.daTiepNhan} · Lỗi ${result.thatBai}</p>` +
        grid(
          ["Dòng", "Mã", "Kết quả"],
          result.chiTiet.map((x) => [
            x.dong,
            e(x.maNghiepVu),
            e(x.thongBao || x.trangThai),
          ]),
        ),
    );
  }
  function upload() {
    const file = $("excel").files[0];
    if (!file) return notify("Chọn tệp Excel trước khi nhập.");
    return processImport(file);
  }
  function search(page) {
    state.sourcePage = page;
    state.search = $("sourceQuery").value.trim();
    return renderPage();
  }
  return (
    panel(
      "Tiếp nhận đầu cấp",
      bar(
        action(
          "Tải mẫu Excel",
          () => download("tiep-nhan/file-mau", "MauTiepNhan.xlsx"),
          "light",
          "Download",
        ),
        '<input type="file" aria-label="Danh sách Excel" id="excel" class="form-control" accept=".xlsx">',
        action("Nhập Excel", upload, "light", "FileSpreadsheet"),
      ),
      primary("Thêm học sinh", () => edit(), "Plus"),
    ) +
    panel(
      "Học sinh có sẵn",
      bar(
        `<input class="form-control" aria-label="Tên hoặc mã" placeholder="Tên hoặc mã học sinh" id="sourceQuery" value="${e(state.search)}">`,
        action("Tìm", () => search(0)),
        toggleAll("sourceStudent"),
        page ? action("Trang trước", () => search(page - 1)) : "",
        source.length === 50 ? action("Trang sau", () => search(page + 1)) : "",
      ) +
        grid(
          ["Chọn", "Mã", "Học sinh", "Ngày sinh", "Điểm tuyển sinh"],
          source.map((x) => [
            check("sourceStudent", x.maDinhDanh, ""),
            e(x.maNghiepVu),
            e(x.hoTen),
            date(x.ngaySinh),
            `<input class="form-control" aria-label="Điểm ${e(x.hoTen)}" type="number" min="0" step=".01" id="score${x.maDinhDanh}">`,
          ]),
        ),
      primary("Tiếp nhận đã chọn", () => processImport()),
    )
  );
};
// UC04
views.placement = async () => {
  const pupils = await api("intakes?yearId=" + currentYear + "&unplaced=true");
  const targets = classes.filter((c) => c.grade === 10);
  const mode = remember(
    "placementMode",
    [
      ["score", "Điểm cao xuống thấp"],
      ["manual", "Chọn một lớp"],
    ],
    "Cách xếp",
  );
  function score(p) {
    dialog(
      p.hoTen,
      field(
        "Điểm tuyển sinh",
        "score",
        "number",
        p.diemTuyenSinh,
        "required min=0 step=.01",
      ),
      "Cập nhật",
      (v) =>
        save("intakes/" + p.maHoSoTheoNam + "/score", "PUT", {
          phienBan: p.phienBan,
          diemTuyenSinh: +v.score,
        }),
    );
  }
  async function preview() {
    const studentYearIds = checked("intake");
    if (!studentYearIds.length) return notify("Chọn học sinh muốn phân lớp.");
    const body = {
      yearId: +currentYear,
      starts: $("startDate").value,
      studentYearIds,
    };
    if (state.placementMode === "score") {
      body.classIds = checked("target").sort(
        (a, b) => +$("priority" + a).value - +$("priority" + b).value,
      );
      if (!body.classIds.length) return notify("Chọn lớp đích.");
    } else body.classId = +$("manualClass").value;
    const result = await api("placements/preview", "POST", body);
    confirmPreview(
      "Xem trước phân lớp",
      grid(
        ["Học sinh", "Điểm", "Lớp", "Số môn theo kỳ"],
        result.items.map((x) => [
          e(x.hoTen),
          x.diemTuyenSinh,
          e(x.tenLop),
          x.soMonTheoKy,
        ]),
      ),
      "placements",
      { ...body, previewToken: result.previewToken },
    );
  }
  const order =
    state.placementMode === "score"
      ? grid(
          ["Lớp đích", "Sĩ số tối đa", "Thứ tự nhận học sinh"],
          targets.map((c, i) => [
            check("target", c.id, c.name, true),
            c.siSoToiDa,
            `<input class="form-control" type="number" min="1" id="priority${c.id}" aria-label="Thứ tự ${e(c.name)}" value="${i + 1}">`,
          ]),
        )
      : bar(
          select(
            "Lớp đích",
            "manualClass",
            classOptions(targets),
            null,
            'id="manualClass"',
          ),
        );
  return (
    (targets.length
      ? panel(
          "Phương án phân lớp",
          bar(
            mode,
            field(
              "Ngày vào lớp",
              "start",
              "date",
              dateWithinYear(),
              'id="startDate" required',
            ),
          ) + order,
          primary("Xem trước", preview),
        )
      : empty("Cần tạo lớp khối 10 trước khi phân lớp.")) +
    panel(
      "Chưa phân lớp · " + pupils.length,
      grid(
        ["Chọn", "Mã", "Học sinh", "Ngày sinh", "Điểm", ""],
        pupils.map((p) => [
          check("intake", p.maHoSoTheoNam, ""),
          e(p.maNghiepVu),
          e(p.hoTen),
          date(p.ngaySinh),
          p.diemTuyenSinh,
          action("Sửa điểm", () => score(p)),
        ]),
      ),
      toggleAll("intake"),
    )
  );
};
views.roster = async () => {
  const asOf = state.asOf || dateWithinYear();
  const controls = bar(
    roomPick(),
    field("Tại ngày", "asOf", "date", asOf, "data-memory"),
  );
  const members = await api("classes/" + classId + "/roster?asOf=" + asOf);
  return (
    controls +
    panel(
      "Sĩ số · " + members.length,
      grid(
        ["Mã", "Họ tên", "Ngày sinh", "Ngày vào lớp"],
        members.map((x) => [
          e(x.maNghiepVu),
          e(x.hoTen),
          date(x.ngaySinh),
          date(x.starts),
        ]),
      ),
    )
  );
};
// UC05 — mở từ tên học sinh trong danh sách hồ sơ.
function historyPanel(detail, id) {
  const current = detail.years.find((x) => x.yearId == currentYear);
  const membership = current?.memberships.find((x) => !x.ends);
  const targets = classes.filter(
    (c) => c.id !== membership?.classId && c.grade === membership?.grade,
  );
  function transfer() {
    const key = crypto.randomUUID();
    dialog(
      "Chuyển lớp · " + detail.student.name,
      select("Lớp mới", "to", classOptions(targets)) +
        field("Từ ngày", "starts", "date", today()) +
        reasonField(),
      "Chuyển lớp",
      async (v) => {
        const result = await save(
          "transfers",
          "POST",
          {
            studentYearId: current.studentYearId,
            fromClassId: membership.classId,
            toClassId: +v.to,
            starts: v.starts,
            reason: v.reason,
            version: membership.version,
          },
          { "Idempotency-Key": key },
        );
        if (result?.review?.length)
          notify("Đã chuyển lớp. Cần rà soát đăng ký môn học.");
      },
    );
  }
  async function registration() {
    const path = "students/" + id + "/registrations";
    const subjects = await api(path + "?termId=" + termId);
    const html = subjects
      .map(
        (x, i) =>
          select(
            x.subjectName + (x.needsReview ? " · Cần rà soát" : ""),
            "status" + i,
            [
              ["ACTIVE", "Đang học"],
              ["MG", "Miễn giảm"],
              ["KH", "Không học"],
            ],
            x.status,
          ) + field("Căn cứ", "basis" + i, "text", x.basis, "maxlength=1000"),
      )
      .join("");
    dialog(
      "Đăng ký môn · " + detail.student.name,
      html || empty("Chưa có môn học."),
      html ? "Lưu" : "",
      (v) =>
        save(path, "PUT", {
          termId,
          items: subjects.map((x, i) => ({
            subjectId: x.subjectId,
            version: x.version,
            status: v["status" + i],
            basis: v["basis" + i],
          })),
        }),
    );
  }
  return (
    bar(
      membership && targets.length ? action("Chuyển lớp", transfer) : "",
      current && termId ? action("Đăng ký môn", registration) : "",
    ) +
    grid(
      ["Năm học", "Lớp", "Từ", "Đến"],
      detail.years.flatMap((y) =>
        y.memberships.map((m) => [
          e(y.yearCode),
          e(m.className),
          date(m.starts),
          date(m.ends),
        ]),
      ),
    )
  );
}
