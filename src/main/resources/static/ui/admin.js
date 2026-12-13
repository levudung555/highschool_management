// UC01 — năm học, học kỳ, lớp và mẫu cột dùng chung theo môn.
const rangeFields = (start, end) =>
  field("Ngày bắt đầu", "starts", "date", start) +
  field("Ngày kết thúc", "ends", "date", end);
views.setup = () => {
  const path = "years/" + currentYear;
  function yearForm() {
    dialog(
      "Tạo năm học",
      field("Mã năm học", "code") + rangeFields(),
      "Tạo năm học",
      async (v) => {
        await api("years", "POST", v);
        years = await list("years");
        setYears(years);
        await chooseYear(
          years.find((x) => x.code === v.code.trim())?.id || years[0].id,
        );
      },
    );
  }
  function termForm() {
    dialog(
      "Thêm học kỳ",
      select(
        "Học kỳ",
        "num",
        [1, 2]
          .filter((n) => !terms.some((x) => x.num === n))
          .map((n) => [n, "Học kỳ " + n]),
      ) + rangeFields(),
      "Lưu",
      async (v) => {
        await api(path + "/terms", "POST", { ...v, num: +v.num });
        await chooseYear(currentYear);
      },
    );
  }
  function classForm(c) {
    dialog(
      c ? "Sĩ số lớp " + c.name : "Tạo lớp",
      (c
        ? ""
        : field("Tên lớp", "name") +
          select(
            "Khối",
            "grade",
            [10, 11, 12].map((n) => [n, n]),
          )) +
        field(
          "Sĩ số tối đa",
          "capacity",
          "number",
          c?.siSoToiDa || 45,
          "required min=1",
        ),
      "Lưu",
      async (v) => {
        const siSoToiDa = +v.capacity;
        if (c)
          await api(path + "/classes/" + c.id + "/capacity", "PATCH", {
            siSoToiDa,
            version: c.version,
          });
        else
          await api(path + "/classes", "POST", {
            name: v.name,
            grade: +v.grade,
            siSoToiDa,
          });
        classes = await list(path + "/classes");
        classId ??= classes[0]?.id;
        await renderPage();
      },
    );
  }
  return (
    panel(
      "Năm học",
      grid(
        ["Mã năm", "Bắt đầu", "Kết thúc", ""],
        years.map((y) => [
          e(y.code),
          date(y.starts),
          date(y.ends),
          y.id == currentYear
            ? pill("Đang chọn")
            : action("Chọn", () => chooseYear(y.id)),
        ]),
      ),
      primary("Tạo năm học", yearForm, "Plus"),
    ) +
    (currentYear
      ? panel(
          "Học kỳ",
          grid(
            ["Kỳ", "Bắt đầu", "Kết thúc"],
            terms.map((t) => [t.num, date(t.starts), date(t.ends)]),
          ),
          terms.length < 2 ? action("Thêm học kỳ", termForm) : "",
        ) +
        panel(
          "Danh sách lớp",
          grid(
            ["Tên lớp", "Khối", "Sĩ số tối đa", ""],
            classes.map((c) => [
              e(c.name),
              c.grade,
              c.siSoToiDa,
              action("Sửa sĩ số", () => classForm(c)),
            ]),
          ),
          action("Tạo lớp", () => classForm(), "light", "Plus"),
        )
      : "")
  );
};
const kinds = [
  ["TX", "Thường xuyên"],
  ["GK", "Giữa kỳ"],
  ["CK", "Cuối kỳ"],
];
async function subjectSlots() {
  const subjects = await list("subjects");
  return Promise.all(
    subjects.map(async (s) => {
      const path = "terms/" + termId + "/subjects/" + s.id + "/slots";
      return { ...s, path, slots: await api(path) };
    }),
  );
}
views.subjects = async () => {
  const subjects = await subjectSlots();
  function slotForm(s, slot) {
    dialog(
      "Mẫu cột · " + s.name,
      "<p>Áp dụng cho mọi lớp học môn này trong kỳ đang chọn.</p>" +
        field(
          "Mã cột",
          "code",
          "text",
          slot?.code,
          slot ? "readonly" : "required",
        ) +
        select("Loại cột", "kind", kinds, slot?.kind),
      "Lưu",
      (v) =>
        save(s.path + "/" + encodeURIComponent(v.code.trim()), "PUT", {
          kind: v.kind,
        }),
    );
  }
  const templates = panel(
    "Mẫu đánh giá theo môn",
    grid(
      ["Môn", "Đánh giá", "Cột điểm", ""],
      subjects.map((s) => [
        e(s.name),
        s.mode === "NUMBER" ? "Điểm số" : "Nhận xét",
        bar(...s.slots.map((x) => action(x.code, () => slotForm(s, x)))),
        action("Thêm cột", () => slotForm(s), "light", "Plus"),
      ]),
    ),
  );
  if (!classes.length) return templates + empty("Tạo lớp để gán môn.");
  const path = "classes/" + classId + "/offerings";
  const data = await api(path + "?termId=" + termId);
  return (
    templates +
    panel(
      "Môn học của lớp",
      bar(
        roomPick(),
        ...subjects.map((s) =>
          check(
            "subjects",
            s.id,
            s.name,
            data.items.some((x) => x.subjectId === s.id),
          ),
        ),
      ),
      primary("Lưu môn", () =>
        save(path, "PUT", {
          termId,
          version: data.version,
          items: checked("subjects").map((subjectId) => ({ subjectId })),
        }),
      ),
    )
  );
};
// UC02
views.assign = async () => {
  const base = "classes/" + classId;
  const [data, staff] = await Promise.all([
    api(base + "/assignments?termId=" + termId),
    api("accounts"),
  ]);
  // Vẫn hiển thị cán bộ đã được phân công để không vô ý gỡ họ khi lưu.
  const teachers = staff
    .filter(
      (s) =>
        s.role === "TEACHER" ||
        !s.login ||
        data.homeroom?.staffId === s.staffId ||
        data.subjects.some((subject) =>
          subject.teachers.some((t) => t.staffId === s.staffId),
        ),
    )
    .map((s) => [
      s.staffId,
      s.name +
        " · " +
        s.code +
        (s.role === "TEACHER" && s.active ? "" : " · Chưa có quyền dạy"),
    ]);
  function homeroom() {
    dialog(
      "Phân công chủ nhiệm",
      select(
        "Giáo viên",
        "staffId",
        [["", "Chọn giáo viên"], ...teachers],
        data.homeroom?.staffId,
      ) + reasonField(),
      "Xác nhận",
      (v) =>
        save(base + "/homeroom", "PUT", {
          termId,
          staffId: +v.staffId,
          version: data.homeroom?.version || 0,
          confirm: true,
          reason: v.reason,
        }),
    );
  }
  function teaching(s) {
    dialog(
      "Giảng dạy · " + s.subjectName,
      teachers
        .map(([id, name]) =>
          check(
            "teacher",
            id,
            name,
            s.teachers.some((x) => x.staffId === id),
          ),
        )
        .join("") + reasonField(),
      "Lưu",
      (v) =>
        save("offerings/" + s.offeringId + "/teachers", "PUT", {
          staffIds: checked("teacher"),
          version: s.version,
          reason: v.reason,
        }),
    );
  }
  return (
    bar(roomPick()) +
    panel(
      "Giáo viên chủ nhiệm",
      '<div class="p-3">' +
        e(data.homeroom?.staffName || "Chưa phân công") +
        "</div>",
      action("Phân công", homeroom),
    ) +
    panel(
      "Giảng dạy",
      grid(
        ["Môn học", "Giáo viên", ""],
        data.subjects.map((s) => [
          e(s.subjectName),
          e(s.teachers.map((t) => t.staffName).join(", ") || "Chưa phân công"),
          action("Phân công", () => teaching(s)),
        ]),
      ),
    )
  );
};
views.accounts = async () => {
  const users = await api("accounts");
  function grant(u) {
    dialog(
      "Phân quyền · " + u.name,
      field(
        "Tên đăng nhập",
        "login",
        "text",
        u.login,
        u.login ? "readonly" : "required minlength=3 maxlength=80",
      ) +
        (u.login
          ? ""
          : field(
              "Mật khẩu từ 10 ký tự",
              "password",
              "password",
              "",
              'required minlength=10 maxlength=72 autocomplete="new-password"',
            )) +
        select(
          "Vai trò",
          "role",
          [
            ["TEACHER", "Giáo viên"],
            ["OFFICE", "Giáo vụ"],
          ],
          u.role,
        ) +
        check("active", 1, "Cho phép đăng nhập", !u.login || u.active),
      "Lưu quyền",
      (v) =>
        save("accounts/" + u.staffId, "PUT", {
          ...v,
          active: !!v.active,
          version: u.version,
        }),
    );
  }
  function addStaff() {
    dialog(
      "Thêm cán bộ",
      field("Mã cán bộ", "code") + field("Họ và tên", "name"),
      "Tạo hồ sơ",
      (v) => save("staff", "POST", v),
    );
  }
  return panel(
    "Tài khoản cán bộ",
    grid(
      ["Mã", "Họ tên", "Đăng nhập", "Vai trò", "Trạng thái", ""],
      users.map((u) => [
        e(u.code),
        e(u.name),
        e(u.login || "—"),
        roles[u.role] || "—",
        pill(
          !u.login ? "Chưa cấp" : u.active ? "Hoạt động" : "Đã khóa",
          u.active,
        ),
        u.role === "ADMIN"
          ? ""
          : action(u.login ? "Sửa quyền" : "Cấp tài khoản", () => grant(u)),
      ]),
    ),
    primary("Thêm cán bộ", addStaff, "Plus"),
  );
};
// UC12
views.periods = async () => {
  const path = "dot-nhap-diem";
  const periods = [];
  for (let page = 0; ; page++) {
    const data = await api(
      path + "?ma_hoc_ky=" + termId + "&kich_thuoc=100&trang=" + page,
    );
    periods.push(...data.items);
    if (page + 1 >= data.tongSoTrang) break;
  }
  async function editPeriod(item) {
    const subjects = await subjectSlots();
    const detail = item ? await api(path + "/" + item.maDinhDanh) : null;
    const ids =
      detail?.danhSachMonHoc.flatMap((s) =>
        s.danhSachCotDiem.map((x) => x.maDinhDanh),
      ) || [];
    const choices = subjects
      .map(
        (s) =>
          "<b>" +
          e(s.name) +
          "</b>" +
          bar(
            ...s.slots.map((x) =>
              check("slots", x.slotId, x.code, ids.includes(x.slotId)),
            ),
          ),
      )
      .join("");
    dialog(
      item ? "Sửa đợt nhập điểm" : "Tạo đợt nhập điểm",
      field("Tên đợt", "ten", "text", item?.ten) +
        rangeFields(item?.ngayBatDau, item?.ngayKetThuc) +
        check("late", 1, "Cho phép nhập sau hạn", item?.choPhepNhapSauHan) +
        choices,
      "Lưu",
      (v) => {
        const data = {
          ten: v.ten,
          ngay_bat_dau: v.starts,
          ngay_ket_thuc: v.ends,
          cho_phep_nhap_sau_han: !!v.late,
          danh_sach_cot_diem: checked("slots"),
        };
        return item
          ? save(path + "/" + item.maDinhDanh, "PATCH", {
              ...data,
              phien_ban: item.phienBan,
            })
          : save(path, "POST", { ...data, ma_hoc_ky: termId });
      },
    );
  }
  function toggle(p) {
    dialog("Đổi trạng thái · " + p.ten, reasonField(), "Xác nhận", (v) =>
      save(path + "/" + p.maDinhDanh + "/khoa", "PATCH", {
        dang_khoa: !p.dangKhoa,
        phien_ban: p.phienBan,
        ly_do: v.reason,
      }),
    );
  }
  return panel(
    "Lịch nhập điểm",
    grid(
      ["Tên đợt", "Bắt đầu", "Kết thúc", "Trạng thái", ""],
      periods.map((p) => [
        e(p.ten),
        date(p.ngayBatDau),
        date(p.ngayKetThuc),
        pill(
          p.dangKhoa
            ? "Đã khóa"
            : {
                DANG_MO: "Đang mở",
                CHUA_MO: "Chưa mở",
                DA_DONG: "Đã đóng",
                HET_HAN: "Hết hạn",
              }[p.trangThai] || "Chưa khóa",
          !p.dangKhoa,
        ),
        bar(
          action("Sửa", () => editPeriod(p)),
          action(p.dangKhoa ? "Mở khóa" : "Khóa", () => toggle(p)),
        ),
      ]),
    ),
    primary("Tạo đợt", () => editPeriod(), "Plus"),
  );
};
// UC13
views.locks = async () => {
  const scope = { ma_lop: classId, ma_hoc_ky: termId };
  const data = await api("khoa-du-lieu?" + new URLSearchParams(scope));
  const lock = data.khoaRenLuyen;
  const subjects = data.danhSachMonHoc;
  function change(type) {
    const body = { ...scope };
    if (type === "ren-luyen") {
      Object.assign(body, {
        khoa_nhan_xet: !!checked("commentLock").length,
        khoa_muc_ren_luyen: !!checked("ratingLock").length,
        phien_ban: lock.phienBan,
      });
    } else {
      const ids = new Set(checked("gradeLock"));
      body.danh_sach_cot_diem = subjects
        .flatMap((s) => s.danhSachCotDiem)
        .filter((x) => ids.has(x.maCotDiemApDungChoLop) !== x.dangKhoa)
        .map((x) => ({
          ma_cot_diem_ap_dung_cho_lop: x.maCotDiemApDungChoLop,
          dang_khoa: !x.dangKhoa,
          phien_ban: x.phienBan,
        }));
      if (!body.danh_sach_cot_diem.length) return notify("Chưa có thay đổi.");
    }
    const affected = [];
    if (type === "ren-luyen") {
      if (body.khoa_nhan_xet !== lock.khoaNhanXet)
        affected.push(["Nhận xét", body.khoa_nhan_xet]);
      if (body.khoa_muc_ren_luyen !== lock.khoaMucRenLuyen)
        affected.push(["Mức rèn luyện", body.khoa_muc_ren_luyen]);
    } else {
      for (const s of subjects) {
        for (const x of s.danhSachCotDiem) {
          const update = body.danh_sach_cot_diem.find(
            (row) =>
              row.ma_cot_diem_ap_dung_cho_lop === x.maCotDiemApDungChoLop,
          );
          if (update)
            affected.push([
              s.tenMonHoc + " · " + x.maNghiepVu,
              update.dang_khoa,
            ]);
        }
      }
    }
    if (!affected.length) return notify("Chưa có thay đổi.");
    const preview = grid(
      ["Nội dung", "Thao tác"],
      affected.map(([name, locked]) => [e(name), locked ? "Khóa" : "Mở khóa"]),
    );
    dialog(
      "Xác nhận · " +
        classes.find((c) => c.id === classId).name +
        " · HK" +
        data.soThuTuHocKy,
      preview + reasonField(),
      "Lưu",
      (v) => save("khoa-du-lieu/" + type, "PUT", { ...body, ly_do: v.reason }),
    );
  }
  return (
    bar(roomPick(), "<p>Tích chọn để khóa, bỏ chọn để mở.</p>") +
    panel(
      "Rèn luyện",
      bar(
        check("commentLock", 1, "Nhận xét", lock.khoaNhanXet),
        check("ratingLock", 1, "Mức rèn luyện", lock.khoaMucRenLuyen),
      ),
      action("Lưu khóa", () => change("ren-luyen")),
    ) +
    panel(
      "Cột điểm",
      grid(
        ["Môn", "Các cột khóa"],
        subjects.map((s) => [
          e(s.tenMonHoc),
          bar(
            ...s.danhSachCotDiem.map((x) =>
              check(
                "gradeLock",
                x.maCotDiemApDungChoLop,
                x.maNghiepVu,
                x.dangKhoa,
              ),
            ),
          ),
        ]),
      ),
      action("Lưu cột", () => change("cot-diem")),
    )
  );
};
