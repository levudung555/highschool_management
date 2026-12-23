// Thành phần dùng chung. Mỗi màn hình trả về HTML, sự kiện chỉ gắn sau khi tải xong.
const e = escapeHtml;
const roles = {
  ADMIN: "Quản trị trường",
  OFFICE: "Giáo vụ",
  TEACHER: "Giáo viên",
};
let me,
  years = [],
  terms = [],
  classes = [],
  activePage,
  termId,
  classId,
  epoch = 0;
const state = {};
const views = {};
const today = () =>
  new Date().toLocaleDateString("sv-SE", { timeZone: "Asia/Ho_Chi_Minh" });
const inSession = (x) => x.starts <= today() && today() <= x.ends;
const assignments = () => me.assignments.filter((x) => x.termId == termId);
const options = (items, value) =>
  items
    .map(
      ([id, name]) =>
        `<option value="${e(id)}" ${id == value ? "selected" : ""}>${e(name)}</option>`,
    )
    .join("");
const select = (label, name, items, value, attrs = "required") =>
  `<label>${e(label)}<select class="form-select" name="${name}" ${attrs}>${options(items, value)}</select></label>`;
const classOptions = (items) => items.map((c) => [c.id, c.name]);
const roomPick = (items = classes) =>
  select("Lớp", "roomId", classOptions(items), classId, "data-room");
const check = (name, id, label, checked = false) =>
  `<label class="choice"><input class="form-check-input" type="checkbox" name="${name}" value="${id}" aria-label="${e(label || "Chọn hồ sơ " + id)}" ${checked ? "checked" : ""}>${e(label)}</label>`;
const checked = (name) =>
  Array.from(
    document.querySelectorAll('input[name="' + name + '"]:checked'),
    (x) => +x.value,
  );
const pill = (label, good = true) =>
  `<span class="tag ${good ? "" : "amber"}">${e(label)}</span>`;
const empty = (text) =>
  `<div class="blank">${icon("ClipboardList")}${e(text)}</div>`;
const panel = (title, html, action = "") =>
  `<section class="box"><div class="box-title"><h2>${e(title)}</h2>${action}</div>${html}</section>`;
const bar = (...items) => `<div class="bar">${items.join("")}</div>`;
const grid = (headers, data) =>
  data.length
    ? `<div class="grid-wrap"><table class="grid-list"><thead><tr>${headers.map((x) => "<th>" + x + "</th>").join("")}</tr></thead><tbody>${data.map((row) => "<tr>" + row.map((cell) => "<td>" + (cell ?? "—") + "</td>").join("") + "</tr>").join("")}</tbody></table></div>`
    : empty("Chưa có dữ liệu phù hợp.");
function action(label, fn, style = "light", symbol = "", description = "") {
  const id = ++action.index;
  action.handlers.set(id, fn);
  const hint = description ? ` title="${e(description)}" aria-label="${e(description)}"` : "";
  return `<button type="button" class="btn btn-${style}" data-task="${id}"${hint}>${symbol ? icon(symbol) : ""}${e(label)}</button>`;
}
action.index = 0;
action.handlers = new Map();
const primary = (label, fn, symbol = "") =>
  action(label, fn, "primary", symbol);
document.addEventListener("click", async (event) => {
  const b = event.target.closest("[data-task]");
  if (!b) return;
  b.disabled = true;
  try {
    await action.handlers.get(+b.dataset.task)?.();
  } catch (err) {
    if (b.closest("#dialog")) $("error").textContent = err.message;
    else notify(err.message);
  } finally {
    b.disabled = false;
  }
});
function remember(key, items, label) {
  if (!items.some(([id]) => id == state[key])) state[key] = items[0]?.[0];
  return select(label, key, items, state[key], "data-memory");
}
$("screen").onchange = (ev) => {
  const el = ev.target;
  if (el.hasAttribute("data-room")) classId = +el.value;
  else if (el.hasAttribute("data-memory")) state[el.name] = el.value;
  else return;
  renderPage();
};
async function save(path, method, body, headers) {
  const result = await api(path, method, body, headers);
  notify("Đã lưu thay đổi.");
  await renderPage();
  return result;
}
// Mỗi lần xác nhận lại cùng bản xem trước dùng chung khóa chống ghi trùng.
function confirmPreview(title, html, path, body, allowed = true) {
  const key = crypto.randomUUID();
  dialog(title, html, allowed ? "Xác nhận" : "", () =>
    save(path, "POST", body, { "Idempotency-Key": key }),
  );
}
const reasonField = () => field("Lý do", "reason");
function stats(data) {
  return (
    '<div class="stats-grid">' +
    data
      .map(
        ([label, count], i) =>
          `<div class="stat stat-tone-${i % 4}">${e(label)}<strong>${number(count)}</strong><img alt="" src="ui/card${i % 4}.svg"></div>`,
      )
      .join("") +
    "</div>"
  );
}
views.home = async () => {
  const tasks = menu().slice(1);
  const teacher = assignments();
  let counts, detail;
  if (me.role === "OFFICE") {
    const pupils = currentYear ? await loadStudents(currentYear) : [];
    const assigned = pupils.filter((x) => x.className).length;
    counts = [
      ["Tổng học sinh", pupils.length],
      ["Lớp học", classes.length],
      ["Đã phân lớp", assigned],
      ["Chưa phân lớp", pupils.length - assigned],
    ];
    detail = panel(
      "Sĩ số theo lớp",
      grid(
        ["Lớp", "Khối", "Sĩ số", "Sức chứa"],
        classes.map((c) => {
          const n = pupils.filter((x) => x.className === c.name).length;
          return [
            e(c.name),
            c.grade,
            n,
            `<progress max="${c.siSoToiDa}" value="${n}"></progress> ${n}/${c.siSoToiDa}`,
          ];
        }),
      ),
    );
  } else if (me.role === "ADMIN") {
    const users = await api("accounts");
    counts = [
      ["Lớp học", classes.length],
      ["Học kỳ", terms.length],
      ["Cán bộ", users.length],
      ["Tài khoản mở", users.filter((x) => x.active).length],
    ];
    detail = panel(
      "Kế hoạch năm học",
      grid(
        ["Học kỳ", "Bắt đầu", "Kết thúc", "Trạng thái"],
        terms.map((t) => [
          "Học kỳ " + t.num,
          date(t.starts),
          date(t.ends),
          pill(
            inSession(t)
              ? "Đang học"
              : today() < t.starts
                ? "Sắp tới"
                : "Đã kết thúc",
            inSession(t),
          ),
        ]),
      ),
    );
  } else {
    const term = terms.find((item) => item.id == termId);
    const termRange = term
      ? `${date(term.starts)} – ${date(term.ends)}`
      : "Chưa có thời gian học kỳ";
    counts = [
      ["Lớp phụ trách", new Set(teacher.map((x) => x.classId)).size],
      ["Chủ nhiệm", teacher.filter((x) => !x.subject).length],
      ["Phân công bộ môn", teacher.filter((x) => x.subject).length],
      ["Học kỳ", terms.length],
    ];
    detail = panel(
      "Phân công của tôi · Học kỳ " + (term?.num || "—"),
      grid(
        ["Lớp", "Vai trò / môn phụ trách", "Thời gian áp dụng"],
        teacher.map((x) => {
          const room = classes.find((item) => item.id == x.classId);
          return [
            e(x.name) + (room ? " · Khối " + room.grade : ""),
            e(
              x.subject
                ? "Giáo viên bộ môn · " + x.subject
                : "Giáo viên chủ nhiệm",
            ),
            termRange,
          ];
        }),
      ),
    );
  }
  return (
    stats(counts) +
    (tasks.length
      ? panel(
          "Truy cập nhanh",
          '<div class="shortcuts">' +
            tasks
              .map(([key, title, symbol]) =>
                action(title, () => (location.hash = key), "light", symbol),
              )
              .join("") +
            "</div>",
        )
      : empty("Chưa có phân công trong học kỳ này.")) +
    detail
  );
};
