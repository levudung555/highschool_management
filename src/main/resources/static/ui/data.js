let currentSession = null;
const apiBaseUrl =
  window.API_BASE_URL ||
  (location.port === "63342"
    ? `${location.protocol}//${location.hostname}:8081/highschool_management/`
    : new URL("./", location.href).href);

function apiUrl(path) {
  return new URL(path, apiBaseUrl).href;
}

function normalizeKeys(value) {
  if (Array.isArray(value)) return value.map(normalizeKeys);
  if (!value || typeof value !== "object") return value;
  return Object.fromEntries(
    Object.entries(value).map(([key, v]) => [
      key.replace(/_([a-z])/g, (_, c) => c.toUpperCase()),
      normalizeKeys(v),
    ]),
  );
}

// Chỉ đọc thời gian để lên lịch. Máy chủ vẫn xác thực JWT và kiểm tra quyền.
function refreshAt(token) {
  try {
    const payload = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
    const { exp, iat } = JSON.parse(atob(payload));
    if (!Number.isFinite(exp)) return Infinity;
    // Làm mới trước hạn 60 giây, tối đa 20% thời lượng với token ngắn.
    const lifetimeMs = Number.isFinite(iat) ? (exp - iat) * 1000 : Infinity;
    return exp * 1000 - Math.min(60000, lifetimeMs * 0.2);
  } catch {
    return Infinity;
  }
}

function clearSession() {
  clearTimeout(currentSession?.timer);
  currentSession = null;
  sessionStorage.removeItem("school.token");
}

function assertSession(session) {
  if (!session || session !== currentSession || session.signingOut)
    throw Error("Phiên đăng nhập đã thay đổi.");
}

function expireSession(session) {
  assertSession(session);
  endSession();
  throw Error("Phiên đã hết hạn. Vui lòng đăng nhập lại.");
}

// Chỉ lên lịch lại khi có hoạt động, tránh tự gia hạn mãi một tab bỏ quên.
function scheduleRefresh() {
  const session = currentSession;
  if (!session || session.signingOut || session.timer || session.refreshing) return;
  if (!Number.isFinite(session.refreshAt) || document.hidden) return;
  session.timer = setTimeout(() => {
    session.timer = null;
    if (session !== currentSession || session.signingOut || document.hidden) return;
    refreshSession(session).catch((err) => {
      if (session === currentSession && !session.signingOut) notify(err.message);
    });
  }, Math.max(0, session.refreshAt - Date.now()));
}
document.addEventListener("visibilitychange", scheduleRefresh);
document.addEventListener("input", scheduleRefresh);

async function renewToken(session) {
  // BE nhận JWT cũ trong body. Không gửi Bearer cũ qua bộ lọc xác thực.
  const response = await fetch(apiUrl("auth/refresh"), {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ token: session.token }),
  });
  const data = await response.json().catch(() => null);
  if (session !== currentSession) throw Error("Phiên đăng nhập đã thay đổi.");
  if (response.status >= 500 || response.status === 429)
    throw Error("Chưa thể làm mới phiên đăng nhập. Vui lòng thử lại.");
  const result = data?.result;
  if (!response.ok || result?.authenticated !== true || typeof result.token !== "string" || !result.token)
    expireSession(session);
  session.token = result.token;
  session.refreshAt = refreshAt(session.token);
  if (!session.signingOut) sessionStorage.setItem("school.token", session.token);
}

function refreshSession(session) {
  assertSession(session);
  if (!session.refreshing) {
    clearTimeout(session.timer);
    session.timer = null;
    session.refreshing = renewToken(session).finally(() => {
      session.refreshing = null;
    });
  }
  return session.refreshing;
}

async function sendAuthenticated(url, options, session) {
  assertSession(session);
  const renewing = Boolean(session.refreshing) || Date.now() >= session.refreshAt;
  if (renewing) await refreshSession(session);
  assertSession(session);
  scheduleRefresh();
  const sentToken = session.token;
  options.headers.Authorization = "Bearer " + sentToken;
  const response = await fetch(url, options);
  assertSession(session);
  if (response.status !== 401) return response;

  // Phản hồi 401 có thể đến muộn khi một yêu cầu khác đã đổi token.
  if (session.refreshing) {
    await session.refreshing;
  } else if (sentToken === session.token) {
    if (renewing) expireSession(session);
    await refreshSession(session);
  }
  assertSession(session);
  options.headers.Authorization = "Bearer " + session.token;
  const retry = await fetch(url, options);
  assertSession(session);
  if (retry.status === 401) expireSession(session);
  return retry;
}

async function request(path, method = "GET", body, headers = {}) {
  const multipart = body instanceof FormData;
  const options = {
    method,
    headers: {
      ...headers,
      ...(body && !multipart ? { "Content-Type": "application/json" } : {}),
    },
    body: multipart ? body : JSON.stringify(body),
  };
  const url = apiUrl(path);
  const response = currentSession && !path.startsWith("auth/")
    ? await sendAuthenticated(url, options, currentSession)
    : await fetch(url, options);
  if (
    response.ok &&
    response.headers.get("content-type")?.includes("spreadsheet")
  )
    return response.blob();
  if (path === "auth/token" && !response.ok && response.status < 500)
    throw Error(
      "Tên đăng nhập hoặc mật khẩu không đúng, hoặc tài khoản đã bị khóa.",
    );
  if (response.status === 204) return null;
  const data = await response.json().catch(() => null);
  if (
    !response.ok ||
    (data?.code >= 400 && data.code !== 1000 && !data.result && data.message)
  ) {
    throw Error(
      data?.issues?.map((x) => x.message).join(" · ") ||
        data?.message ||
        (response.status === 403
          ? "Bạn không có quyền thực hiện thao tác này."
          : "Không thể xử lý yêu cầu (" + response.status + ")."),
    );
  }
  return normalizeKeys(data?.result ?? data);
}
const api = (path, ...args) => request("api/v1/" + path, ...args);
async function list(path) {
  const all = [];
  for (let page = 0; ; page++) {
    const data = await api(
      path + (path.includes("?") ? "&" : "?") + "size=100&page=" + page,
    );
    if (Array.isArray(data)) return data;
    all.push(...data.items);
    if (!data.items.length || all.length >= data.total || data.total == null)
      return all;
  }
}
async function download(path, name) {
  const file = await api(path);
  const a = document.createElement("a");
  a.href = URL.createObjectURL(file);
  a.download = name;
  a.click();
  setTimeout(() => URL.revokeObjectURL(a.href), 1000);
}
const loadStudents = (year) => list("students?yearId=" + year);
async function saveStudent(year, v, s) {
  if (s)
    return api("students/" + s.studentId + "?yearId=" + year, "PATCH", {
      name: v.name,
      birth: v.birth,
      contact: v.contact,
      version: s.version,
    });
  return api("nam-hoc/" + year + "/tiep-nhan", "POST", {
    maNghiepVu: v.code,
    hoTen: v.name,
    ngaySinh: v.birth,
    diemTuyenSinh: v.score ? +v.score : null,
    thamChieuHoSoNguon: v.source || null,
  });
}
