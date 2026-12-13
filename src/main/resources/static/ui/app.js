const $ = (id) => document.getElementById(id);
const modal = new bootstrap.Modal($("dialog"));
const toast = new bootstrap.Toast($("notice"));
const pageSize = 10;
const selected = new Set();
let rows = [],
  filtered = [],
  page = 1,
  sort = 0,
  statusFilter = "",
  birthYear = "",
  currentYear;
const escapeHtml = (value) =>
  String(value ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;");
const normalize = (s) =>
  s.toLowerCase().normalize("NFD").replace(/\p{M}/gu, "").replaceAll("đ", "d");
const date = (value) => value?.split("-").reverse().join("/") || "—";
const number = (n) => n.toLocaleString("vi-VN");
const statusText = (s) => (s.className ? "Đã phân lớp" : "Chưa phân lớp");
const initials = (name) =>
  name
    .trim()
    .split(/\s+/)
    .slice(-2)
    .map((s) => s[0])
    .join("")
    .toUpperCase();
const icon = (name) =>
  '<svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.85" stroke-linecap="round" stroke-linejoin="round">' +
  icons[name] +
  "</svg>";
document
  .querySelectorAll("[data-icon]")
  .forEach((el) => (el.outerHTML = icon(el.dataset.icon)));

function notify(message) {
  $("notice").textContent = message;
  toast.show();
}

function setYears(years) {
  $("year").innerHTML = years
    .map(
      (y) =>
        `<option value="${Number(y.id)}">${matchMedia("(max-width:767px)").matches ? "" : "Năm học "}${escapeHtml(y.code)}</option>`,
    )
    .join("");
  currentYear = $("year").value;
}

function updateRooms() {
  const rooms = [
    ...new Set(
      rows
        .filter((s) => !$("grade").value || s.grade == $("grade").value)
        .map((s) => s.className)
        .filter(Boolean),
    ),
  ];
  $("room").innerHTML =
    '<option value="">Tất cả lớp</option>' +
    rooms
      .sort((a, b) => a.localeCompare(b, "vi", { numeric: true }))
      .map((r) => `<option>${escapeHtml(r)}</option>`)
      .join("");
}

function reset(grade = "", status = "", room = "") {
  $("query").value = "";
  $("grade").value = grade;
  statusFilter = status;
  birthYear = "";
  sort = 0;
  updateRooms();
  $("room").value = room;
  $("summary").innerHTML = ["", 10, 11, 12]
    .map(
      (g, i) => `
 <div class="col-6 col-md-3"><button class="stat" data-grade="${g}">
 ${g ? "Khối " + g : "Tổng học sinh"}<strong>${number(g ? rows.filter((s) => s.grade === g).length : rows.length)}</strong>
 <img alt="" src="ui/card${i}.svg"></button></div>`,
    )
    .join("");
  filter();
}

function filter() {
  $("activeFilters").hidden = !statusFilter && !birthYear;
  $("activeFilters").firstElementChild.textContent = [
    statusFilter,
    birthYear && "Sinh năm " + birthYear,
  ]
    .filter(Boolean)
    .join(" · ");
  const q = normalize($("query").value.trim());
  const grade = $("grade").value,
    room = $("room").value;
  filtered = rows.filter(
    (s) =>
      (!grade || s.grade == grade) &&
      (!room || s.className === room) &&
      (!statusFilter || statusText(s) === statusFilter) &&
      (!birthYear || s.birth?.startsWith(birthYear)) &&
      normalize(s.name + " " + s.code).includes(q),
  );
  if (sort) filtered.sort((a, b) => sort * a.name.localeCompare(b.name, "vi"));
  $("filterLabel").textContent =
    statusFilter || birthYear ? "Bộ lọc •" : "Bộ lọc";
  document
    .querySelectorAll("[data-grade]")
    .forEach((btn) =>
      btn.setAttribute(
        "aria-pressed",
        String(!!grade && btn.dataset.grade === grade),
      ),
    );
  document
    .querySelector('[data-action="sort"]')
    .parentElement.setAttribute(
      "aria-sort",
      sort === 1 ? "ascending" : sort ? "descending" : "none",
    );
  selected.clear();
  render(1);
}

function studentRow(s) {
  const id = Number(s.studentId),
    name = escapeHtml(s.name);
  return `<tr>
 <td><input class="form-check-input" type="checkbox" data-select="${id}" aria-label="Chọn ${name}" ${selected.has(id) ? "checked" : ""}></td>
 <td><button class="person plain" data-id="${id}"><span aria-hidden="true" class="avatar c${(id - 1) % 5}">${escapeHtml(initials(s.name))}</span>${name}</button></td>
 <td>${escapeHtml(s.code)}</td><td>${escapeHtml(s.className || "—")}</td><td>${escapeHtml(date(s.birth))}</td>
 <td><span class="status ${s.className ? "" : "waiting"}">${statusText(s)}</span></td>
 <td><button class="plain more" aria-label="Hồ sơ ${name}" data-id="${id}">${icon("Ellipsis")}</button></td></tr>`;
}

function render(next) {
  page = next;
  const start = (page - 1) * pageSize,
    total = filtered.length,
    last = Math.ceil(total / pageSize);
  $("students").innerHTML =
    filtered
      .slice(start, start + pageSize)
      .map(studentRow)
      .join("") ||
    '<tr><td colspan="7" class="text-center p-5">Không tìm thấy học sinh. <button class="text-primary" data-action="reset">Xóa bộ lọc</button></td></tr>';
  $("count").textContent = total
    ? `Hiển thị ${start + 1}–${Math.min(start + pageSize, total)} trong ${number(total)} học sinh`
    : "0 học sinh";
  const button = (n, label = n) =>
    `<button class="plain" data-page="${n}" aria-label="Trang ${n}" ${n === page ? 'aria-current="page"' : ""} ${n < 1 || n > last ? "disabled" : ""}>${label}</button>`;
  let html = button(page - 1, icon("ChevronLeft"));
  for (let n = 1; n <= last; n++) {
    if (
      n === 1 ||
      n === last ||
      Math.abs(page - n) <= 1 ||
      (page === 1 && n === 3)
    )
      html += button(n);
    else if (n === 2 || n === Math.max(4, page + 2)) html += "…";
  }
  $("pages").innerHTML =
    last > 1 ? html + button(page + 1, icon("ChevronRight")) : "";
  updateSelection();
}

function updateSelection() {
  const boxes = [...document.querySelectorAll("[data-select]")];
  const count = boxes.filter((b) => b.checked).length;
  $("all").disabled = !boxes.length;
  $("all").checked = !!count && count === boxes.length;
  $("all").indeterminate = count > 0 && count < boxes.length;
  document.querySelector('[data-action="export"]').innerHTML =
    icon("Download") +
    (selected.size ? "Xuất (" + selected.size + ")" : "Xuất file");
}

function exportCsv() {
  const list = selected.size
    ? filtered.filter((s) => selected.has(s.studentId))
    : filtered;
  if (!list.length) return notify("Không có học sinh để xuất.");
  const cell = (v) =>
    '"' +
    String(v ?? "")
      .replace(/^(?=\s*[=+@-])/, "'")
      .replaceAll('"', '""') +
    '"';
  const lines = list.map((s) =>
    [s.name, s.code, s.className, date(s.birth), statusText(s)]
      .map(cell)
      .join(","),
  );
  const link = document.createElement("a");
  link.href = URL.createObjectURL(
    new Blob(
      [
        "\uFEFFHọ và tên,Mã học sinh,Lớp,Ngày sinh,Trạng thái\r\n" +
          lines.join("\r\n"),
      ],
      { type: "text/csv;charset=utf-8" },
    ),
  );
  link.download = "hoc-sinh-" + currentYear + ".csv";
  link.click();
  setTimeout(() => URL.revokeObjectURL(link.href), 1000);
}

// Mỗi hộp thoại dùng lại phần tiêu đề, vùng báo lỗi và nút xác nhận.
function dialog(title, html, label, submit) {
  $("title").textContent = title;
  $("body").innerHTML = html;
  $("error").textContent = "";
  $("save").hidden = !label;
  $("save").textContent = label || "";
  $("form").onsubmit = async (event) => {
    event.preventDefault();
    if (!submit || $("save").disabled) return;
    $("save").disabled = true;
    try {
      const values = Object.fromEntries(new FormData($("form")));
      if ((await submit(values)) !== false) modal.hide();
    } catch (e) {
      $("error").textContent = e.message;
    } finally {
      $("save").disabled = false;
    }
  };
  modal.show();
}

function field(label, name, type = "text", value = "", attrs = "required") {
  return `<label>${label}<input class="form-control" type="${type}" name="${name}" value="${escapeHtml(value)}" ${attrs}></label>`;
}

function edit(student) {
  const yesterday = new Date();
  yesterday.setDate(yesterday.getDate() - 1);
  const max = yesterday.toLocaleDateString("sv-SE");
  dialog(
    student ? "Chỉnh sửa hồ sơ" : "Thêm học sinh",
    field(
      "Mã học sinh",
      "code",
      "text",
      student?.code,
      student ? "disabled" : 'required maxlength="255"',
    ) +
      field(
        "Họ và tên",
        "name",
        "text",
        student?.name,
        'required maxlength="255"',
      ) +
      field(
        "Ngày sinh",
        "birth",
        "date",
        student?.birth,
        'required max="' + max + '"',
      ) +
      (student
        ? field(
            "Thông tin liên hệ",
            "contact",
            "text",
            student.contact,
            'maxlength="1000"',
          )
        : field("Điểm tuyển sinh", "score", "number", "", "min=0 step=0.01") +
          field("Tham chiếu hồ sơ nguồn", "source", "text", "", "")),
    "Lưu hồ sơ",
    async (values) => {
      for (const k in values) values[k] = values[k].trim();
      if (!values.name || (!student && !values.code))
        throw Error("Vui lòng nhập đầy đủ mã và họ tên.");
      await saveStudent(currentYear, values, student);
      try {
        if (activePage === "intake") {
          await renderPage();
          notify("Đã thêm học sinh.");
          return;
        }
        rows = await loadStudents(currentYear);
        reset();
        notify("Đã lưu hồ sơ học sinh.");
      } catch {
        notify("Đã lưu. Vui lòng tải lại danh sách.");
      }
    },
  );
}

async function profile(id) {
  const row = rows.find((s) => s.studentId === id);
  const detail = await api("students/" + id);
  const s = detail.student;
  const details = [
    ["Mã học sinh", s.code],
    ["Ngày sinh", date(s.birth)],
    ["Lớp", row.className || "Chưa phân lớp"],
    ["Thông tin liên hệ", s.contact || "Chưa cập nhật"],
  ];
  dialog(
    s.name,
    details
      .map(
        ([key, value]) =>
          `<div class="border-bottom py-3"><p>${key}</p><b>${escapeHtml(value)}</b></div>`,
      )
      .join("") + historyPanel(detail, id),
    "Chỉnh sửa",
    () => {
      edit(s);
      return false;
    },
  );
}

function filters() {
  dialog(
    "Bộ lọc nâng cao",
    `<label>Trạng thái<select class="form-select" name="status"><option value="">Tất cả</option>${["Đã phân lớp", "Chưa phân lớp"].map((s) => `<option ${statusFilter === s ? "selected" : ""}>${s}</option>`).join("")}</select></label>` +
      field("Năm sinh", "birth", "number", birthYear, 'min="1900" max="2100"') +
      '<button type="button" class="text-primary" data-action="reset">Xóa tất cả bộ lọc</button>',
    "Áp dụng",
    (values) => {
      birthYear = values.birth;
      statusFilter = values.status;
      filter();
    },
  );
}

const actions = {
  reset: () => {
    modal.hide();
    reset();
  },
  add: () => edit(),
  export: exportCsv,
  sort: () => {
    sort = sort === 1 ? -1 : 1;
    filter();
  },
  filters,
};
document.addEventListener("click", async (event) => {
  const button = event.target.closest("button");
  if (!button?.closest("#directory,#dialog")) return;
  if (button.closest("aside"))
    bootstrap.Offcanvas.getInstance($("sidebar"))?.hide();
  const { action, grade, id, page: next } = button.dataset;
  try {
    if (action) await actions[action]();
    if (grade !== undefined) reset(grade);
    if (id) await profile(Number(id));
    if (next) {
      render(Number(next));
      document.querySelector(".panel").scrollIntoView({ block: "start" });
    }
  } catch (e) {
    notify(e.message);
  }
});

$("query").oninput = filter;
$("grade").onchange = () => {
  updateRooms();
  filter();
};
$("room").onchange = filter;
$("students").onchange = (event) => {
  const box = event.target,
    id = Number(box.dataset.select);
  if (box.checked) selected.add(id);
  else selected.delete(id);
  updateSelection();
};
$("all").onchange = () => {
  const checked = $("all").checked;
  document.querySelectorAll("[data-select]").forEach((box) => {
    box.checked = checked;
    box.dispatchEvent(new Event("change", { bubbles: true }));
  });
};
