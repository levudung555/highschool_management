// Menu phụ thuộc quyền máy chủ. Không nhận vai trò từ trình duyệt.
function menu() {
  const items = [["home", "Tổng quan", "LayoutDashboard"]];
  if (me.role === "ADMIN")
    items.push(
      ["setup", "Năm học và lớp", "School"],
      ["subjects", "Môn và cột điểm", "BookOpen"],
      ["assign", "Phân công", "UsersRound"],
      ["periods", "Đợt nhập điểm", "CalendarDays"],
      ["locks", "Khóa dữ liệu", "LockKeyhole"],
      ["accounts", "Phân quyền", "ShieldCheck"],
    );
  if (me.role === "OFFICE")
    items.push(
      ["directory", "Hồ sơ học sinh", "Users"],
      ["intake", "Tiếp nhận", "UserPlus"],
      ["placement", "Phân lớp", "School"],
      ["roster", "Danh sách lớp", "ClipboardList"],
      ["attendancePlan", "Kế hoạch điểm danh", "CalendarDays"],
      ["attendanceLock", "Khóa điểm danh", "LockKeyhole"],
      ["summaryView", "Tổng hợp kết quả", "ListChecks"],
      ["reports", "Báo cáo", "ChartColumn"],
      ["rollover", "Kết chuyển", "ArrowLeftRight"],
    );
  if (me.role === "TEACHER") {
    if (assignments().some((a) => !a.subject))
      items.push(
        ["attendance", "Điểm danh", "ClipboardCheck"],
        ["conduct", "Rèn luyện", "NotebookPen"],
      );
    if (assignments().some((a) => a.subject))
      items.push(["grades", "Sổ điểm", "BookOpenCheck"]);
  }
  items.push(["audit", "Nhật ký hoạt động", "FileText"]);
  return items;
}
async function renderPage() {
  if (!me) return;
  const stamp = ++epoch;
  const pages = menu();
  const [key, title] =
    pages.find((x) => x[0] === location.hash.slice(1)) || pages[0];
  if (activePage !== key) {
    activePage = key;
    window.scrollTo(0, 0);
  }
  document.title = title + " | EduFlow";
  action.handlers.clear();
  $("nav").innerHTML =
    "<h2>" +
    roles[me.role] +
    "</h2>" +
    pages
      .map(
        ([id, text, symbol]) =>
          `<button data-view="${id}" ${key === id ? 'aria-current="page"' : ""}>${icon(symbol)}${text}</button>`,
      )
      .join("");
  $("directory").hidden = true;
  const screen = $("screen");
  screen.innerHTML =
    '<div class="blank" role="status"><span class="spinner-border spinner-border-sm"></span>Đang tải…</div>';
  const selectedYear = years.find((year) => year.id == currentYear);
  const selectedTerm = terms.find((term) => term.id == termId);
  const selectedYearClosed = selectedYear && today() > selectedYear.ends;
  const timeContext = [
    selectedYear && `Năm học: ${date(selectedYear.starts)} – ${date(selectedYear.ends)}`,
    selectedTerm && `Học kỳ ${selectedTerm.num}: ${date(selectedTerm.starts)} – ${date(selectedTerm.ends)}`,
  ]
    .filter(Boolean)
    .join(" · ");
  const heading =
    key === "audit"
      ? auditHeading()
      : `<div class="heading mb-4"><div><h1>${key === "home" ? "Xin chào, " + e(me.name) : title}</h1><p>${key === "home" ? roles[me.role] + " · " : ""}${e($("year").selectedOptions[0]?.text || "Chưa có năm học")} ${selectedTerm ? " · Học kỳ " + selectedTerm.num : ""}${timeContext ? " · " + e(timeContext) : ""}</p>${selectedYearClosed ? `<p class="text-danger mb-0">Năm học đã kết thúc ngày ${date(selectedYear.ends)}. Dữ liệu đang ở chế độ chỉ xem.</p>` : ""}</div></div>`;
  try {
    const noYear =
      !currentYear && !["setup", "home", "accounts", "audit"].includes(key);
    const noTerm =
      !termId && ["subjects", "assign", "periods", "locks"].includes(key);
    const noClass =
      !classes.length &&
      [
        "assign",
        "locks",
        "roster",
        "attendancePlan",
        "attendanceLock",
        "summaryView",
        "reports",
        "rollover",
      ].includes(key);
    if (noYear || noTerm || noClass) {
      screen.innerHTML =
        heading +
        empty(
          "Quản trị trường cần tạo " +
            (noYear ? "năm học" : noTerm ? "học kỳ" : "lớp học") +
            " trước khi sử dụng.",
        );
      return;
    }
    if (key === "directory") {
      const pupils = await loadStudents(currentYear);
      if (stamp !== epoch) return;
      rows = pupils;
      screen.innerHTML = "";
      $("directory").hidden = false;
      reset();
    } else {
      const content = await views[key]();
      if (stamp === epoch) screen.innerHTML = heading + content;
    }
  } catch (err) {
    if (stamp === epoch)
      screen.innerHTML =
        heading + empty(err.message) + action("Thử lại", renderPage);
  }
}
async function chooseYear(year) {
  $("main").inert = true;
  $("year").disabled = $("term").disabled = true;
  try {
    const [ts, cs] = year
      ? await Promise.all([
          list("years/" + year + "/terms"),
          list("years/" + year + "/classes"),
        ])
      : [[], []];
    if (currentYear != year) {
      delete state.day;
      delete state.asOf;
      delete state.sourcePage;
      delete state.search;
      delete state.attendanceExcludedDays;
    }
    terms = ts;
    classes = cs;
    currentYear = year;
    $("year").value = year;
    classId = classes[0]?.id;
    termId = (terms.find(inSession) || terms[0])?.id;
    $("term").innerHTML =
      options(
        terms.map((t) => [t.id, "Học kỳ " + t.num]),
        termId,
      ) || "<option>Chưa có kỳ</option>";
    await renderPage();
  } finally {
    $("year").disabled = $("term").disabled = false;
    $("main").inert = false;
  }
}
async function start(session) {
  me = await api("me");
  years = await list("years");
  setYears(years);
  $("username").textContent = me.name;
  $("role").textContent = roles[me.role];
  $("avatar").textContent = initials(me.name);
  await chooseYear((years.find(inSession) || years[0])?.id || "");
  assertSession(session);
  sessionStorage.setItem("school.token", session.token);
  $("login").hidden = true;
  $("portal").hidden = false;
}
function endSession() {
  clearSession();
  me = null;
  epoch++;
  location.replace(location.pathname + "?login");
}
async function logout() {
  const session = currentSession;
  if (!session || session.signingOut) return;
  session.signingOut = true;
  clearTimeout(session.timer);
  sessionStorage.removeItem("school.token");
  try {
    // Nếu BE vừa cấp token mới, cần thu hồi đúng token đó.
    await session.refreshing?.catch(() => {});
    await request("auth/logout", "POST", { token: session.token });
  } finally {
    if (currentSession === session) endSession();
  }
}
$("account").onclick = () =>
  dialog(
    "Tài khoản",
    `<b>${e(me.name)}</b><p>${e(me.login)} · ${roles[me.role]}</p>`,
    "Đăng xuất",
    logout,
  );
$("logout").onclick = logout;
$("year").onchange = () =>
  chooseYear(+$("year").value).catch((err) => {
    $("year").value = currentYear;
    notify(err.message);
  });
$("term").onchange = () => {
  termId = +$("term").value;
  renderPage();
};
$("nav").onclick = (ev) => {
  const next = ev.target.closest("[data-view]")?.dataset.view;
  if (!next) return;
  bootstrap.Offcanvas.getInstance($("sidebar"))?.hide();
  if (location.hash === "#" + next) renderPage();
  else location.hash = next;
};
window.onhashchange = () => {
  modal.hide();
  renderPage();
};
$("reveal").onclick = () => {
  const show = $("password").type === "password";
  $("password").type = show ? "text" : "password";
  $("reveal").innerHTML = icon(show ? "EyeOff" : "Eye");
  $("reveal").ariaLabel = show ? "Ẩn mật khẩu" : "Hiện mật khẩu";
};
$("forgot").onclick = () =>
  dialog(
    "Quên mật khẩu",
    "Liên hệ quản trị viên của trường để được hỗ trợ cấp lại mật khẩu.",
  );
async function authenticate(values) {
  $("enter").disabled = true;
  $("loginError").textContent = "";
  try {
    const token = values
      ? (await request("auth/token", "POST", values)).token
      : sessionStorage.getItem("school.token");
    if (!token) throw Error("Tên đăng nhập hoặc mật khẩu không đúng.");
    currentSession = { token, refreshAt: refreshAt(token) };
    $("password").value = "";
    await start(currentSession);
  } catch (err) {
    clearSession();
    me = null;
    $("loginError").textContent = err.message;
  } finally {
    $("enter").disabled = false;
  }
}
$("signIn").onsubmit = (ev) => {
  ev.preventDefault();
  authenticate(Object.fromEntries(new FormData(ev.target)));
};
if (sessionStorage.getItem("school.token")) authenticate();
