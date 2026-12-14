const stages = [
  ["HK1", "Học kỳ 1"],
  ["HK2", "Học kỳ 2"],
  ["YEAR", "Cả năm"],
];
const decisions = {
  PROMOTE: "Lên lớp",
  REPEAT: "Lưu ban",
  PENDING: "Chờ xét",
  COMPLETE: "Hoàn thành",
};
const level = (value) =>
  ratings.find(([key]) => key === value)?.[1] || e(value || "—");
function resultControls() {
  const stage = remember("stage", stages, "Giai đoạn");
  return bar(roomPick(), stage);
}
// UC09 — không chốt khi còn thiếu dữ liệu.
views.summaryView = async () => {
  const controls = resultControls();
  if (today() > yearData().ends) {
    state.previewRequested = false;
    return savedResults(controls, true);
  }
  const body = { ma_lop: classId, giai_doan_tong_hop: state.stage };
  // API xem trước ghi bản nháp. Chỉ gọi khi người dùng yêu cầu.
  if (!state.previewRequested)
    return (
      controls +
      panel(
        "Tổng hợp theo lớp",
        bar(
          "<p>Mỗi lần tính sẽ lưu một bản nháp để đối chiếu.</p>",
          primary("Tính và xem trước", () => {
            state.previewRequested = true;
            return renderPage();
          }),
          action("Xem kết quả đã chốt", () => (location.hash = "reports")),
        ),
      )
    );
  state.previewRequested = false;
  let preview;
  try {
    preview = await api("tong-hop/xem-truoc", "POST", body);
  } catch (err) {
    return controls + empty(err.message) + action("Quay lại", renderPage);
  }
  function finalize() {
    confirmPreview(
      "Chốt kết quả",
      `Xác nhận chốt ${preview.tongSoHocSinh} học sinh lớp ${e(preview.tenLop)} · ${e(state.stage)}?`,
      "tong-hop/chot",
      { ...body, preview_token: preview.previewToken },
    );
  }
  function details(p) {
    const subjects = grid(
      ["Môn", "HK1", "HK2", "Cả năm"],
      p.danhSachMonHoc.map((s) => [
        e(s.tenMonHoc),
        s.diemTrungBinhHk1 ?? e(s.ketQuaHk1),
        s.diemTrungBinhHk2 ?? e(s.ketQuaHk2),
        s.diemTrungBinhCaNam ?? e(s.ketQuaCaNam),
      ]),
    );
    dialog(
      p.hoTen,
      subjects +
        "<ul>" +
        [...new Set(p.danhSachLoi.map((x) => x.noiDung))]
          .map((msg) => "<li>" + e(msg) + "</li>")
          .join("") +
        "</ul>",
    );
  }
  function reassess(p) {
    const subjects = p.danhSachMonHoc.filter(
      (s) => s.trangThaiHocMon === "ACTIVE",
    );
    dialog(
      "Đánh giá lại · " + p.hoTen,
      select("Nội dung", "subject", [
        ["conduct", "Rèn luyện"],
        ...subjects.map((s) => [s.maMonHoc, s.tenMonHoc]),
      ]) +
        '<div id="reviewFields"></div>' +
        field("Căn cứ", "basis"),
      "Lưu",
      (v) =>
        save("danh-gia-lai", "POST", {
          ma_ho_so_hoc_sinh_theo_nam: p.maHoSoHocSinhTheoNam,
          loai: v.subject === "conduct" ? "CONDUCT" : "SUBJECT",
          ma_mon_hoc: v.subject === "conduct" ? null : +v.subject,
          gia_tri_danh_gia: v.value,
          can_cu: v.basis,
        }),
    );
    const picker = $("form").elements.subject;
    picker.onchange = () => {
      const subject = subjects.find((x) => x.maMonHoc == picker.value);
      $("reviewFields").innerHTML =
        subject?.hinhThucDanhGia === "NUMBER"
          ? field(
              "Điểm đánh giá lại",
              "value",
              "number",
              "",
              "required min=0 max=10 step=.1",
            )
          : select("Kết quả", "value", subject ? ratings.slice(2) : ratings);
    };
    picker.onchange();
  }
  return (
    controls +
    panel(
      "Đủ dữ liệu · " + preview.soHocSinhDuDuLieu + "/" + preview.tongSoHocSinh,
      grid(
        ["Học sinh", "Học tập", "Rèn luyện", "Buổi nghỉ", "Kết quả", ""],
        preview.danhSachHocSinh.map((s) => [
          e(s.hoTen),
          level(s.mucHocTap),
          level(s.mucRenLuyen),
          s.tongSoBuoiNghi,
          pill(
            s.duDuLieu
              ? decisions[s.quyetDinhCuoiNam] || "Đủ dữ liệu"
              : "Thiếu dữ liệu",
            s.duDuLieu,
          ),
          bar(
            action("Chi tiết", () => details(s)),
            state.stage === "YEAR"
              ? action("Đánh giá lại", () => reassess(s))
              : "",
          ),
        ]),
      ),
      preview.duocPhepChot
        ? primary("Chốt kết quả", finalize)
        : pill("Chưa thể chốt", false),
    )
  );
};
// UC09 và UC10 đọc cùng bản chốt, không tạo bản nháp khi xem lịch sử.
views.reports = () => savedResults(resultControls(), today() > yearData().ends);

async function savedResults(controls, closed) {
  const path = "reports/class-results";
  const stage = state.stage;
  const room = classes.find((item) => item.id == classId);
  const filename = `KetQua-${room?.name || classId}-${stage}-${yearData().code}.xlsx`;
  const params = "?classId=" + classId + "&stage=" + stage;
  let r;
  try {
    r = await api(path + params);
  } catch (err) {
    return controls + empty(err.message);
  }
  const actions = r.reportToken
    ? primary("Xuất Excel", () =>
        download(path + ".xlsx" + params + "&reportToken=" + encodeURIComponent(r.reportToken), filename),
      "Download")
    : closed ? "" : action("Xem tổng hợp", () => (location.hash = "summaryView"));
  if (!r.items.length) {
    return controls + panel(r.title, empty(r.note || "Chưa có kết quả đã chốt."), actions);
  }
  const note = r.note ? bar(`<span>${e(r.note)}</span>`) : "";
  return controls + panel(
    r.title + " · " + r.items.length + (r.reportToken ? " học sinh đã chốt" : " học sinh"),
    note + grid(r.columns.map(e), r.items.map((row) => row.map(e))),
    actions,
  );
}
// UC11
views.rollover = async () => {
  const sourceYear = yearData();
  const closed = sourceYear && today() > sourceYear.ends;
  const later = years
    .filter(
      (y) =>
        Number(y.starts.slice(0, 4)) ===
        Number(sourceYear.starts.slice(0, 4)) + 1,
    )
    .sort((a, b) => a.starts.localeCompare(b.starts));
  const target = remember(
    "targetYear",
    later.map((x) => [x.id, x.code]),
    "Năm đích",
  );
  const year = later.find((y) => y.id == state.targetYear);
  const rooms = year ? await list("years/" + year.id + "/classes") : [];
  const source = classes.find((c) => c.id === classId);
  const pupils = await api("rollovers?sourceClassId=" + classId);
  function cancel(x) {
    dialog("Hủy kết chuyển · " + x.name, reasonField(), "Xác nhận hủy", (v) =>
      save("rollovers/" + x.rolloverId + "/cancel", "POST", {
        reason: v.reason,
        version: x.version,
      }),
    );
  }
  function destination(p) {
    if (p.rolloverId) {
      const targetClass = rooms.find((c) => c.id == p.targetClassId);
      return (
        bar(
          p.needsReview ? pill("Cần đối chiếu", false) : pill("Đã chuyển"),
          targetClass ? e(targetClass.name) : "",
        ) +
        (closed ? "" : action("Hủy", () => cancel(p)))
      );
    }
    if (
      !["PROMOTE", "REPEAT"].includes(p.decision) ||
      p.summaryStatus !== "FINAL" ||
      !year
    ) return "—";
    const choices = rooms.filter(
      (c) => c.grade === source.grade + (p.decision === "PROMOTE" ? 1 : 0),
    );
    return select(
      "",
      "destination",
      [["", "Bỏ qua"], ...classOptions(choices)],
      null,
      `data-pupil="${p.studentYearId}" aria-label="Lớp đích ${e(p.name)}"`,
    );
  }
  async function preview() {
    const items = Array.from(document.querySelectorAll("[data-pupil]"))
      .filter((x) => x.value)
      .map((x) => ({
        studentYearId: +x.dataset.pupil,
        targetClassId: +x.value,
      }));
    if (!items.length)
      return notify("Chọn lớp đích cho ít nhất một học sinh đủ điều kiện.");
    const body = {
      sourceClassId: classId,
      targetYearId: year.id,
      starts: $("rollDate").value,
      items,
    };
    const result = await api("rollovers/preview", "POST", body);
    confirmPreview(
      "Phương án kết chuyển",
      grid(
        ["Học sinh", "Lớp mới", "Kiểm tra"],
        result.items.map((p) => [
          e(p.name),
          e(p.targetClassName),
          e(p.issues.map((x) => x.message).join(" · ") || "Hợp lệ"),
        ]),
      ),
      "rollovers",
      { ...body, previewToken: result.previewToken },
      !!result.previewToken && !result.items.some((x) => x.issues.length),
    );
  }
  return (
    bar(
      roomPick(),
      target,
      year
        ? field("Ngày vào lớp", "starts", "date", year.starts, 'id="rollDate"')
        : "Chưa thiết lập năm tiếp theo",
    ) +
    panel(
      "Kết quả cuối năm",
      grid(
        ["Mã", "Học sinh", "Quyết định", "Lớp đích"],
        pupils.map((p) => [
          e(p.code),
          e(p.name),
          bar(
            decisions[p.decision] || "Chưa chốt",
            p.summaryStatus === "STALE"
              ? pill("Bản tổng hợp cũ", false)
              : p.summaryStatus === "FINAL"
                ? pill("Đã chốt")
                : "",
          ),
          destination(p),
        ]),
      ),
      !closed && rooms.length ? primary("Xem trước", preview) :
        closed ? pill("Năm học đã kết thúc · chỉ xem lịch sử", false) : "",
    )
  );
};
