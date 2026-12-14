let token = sessionStorage.getItem("school.token");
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
async function request(path, method = "GET", body, headers = {}) {
  const multipart = body instanceof FormData;
  const session = token;
  const response = await fetch(apiUrl(path), {
    method,
    headers: {
      ...headers,
      ...(session ? { Authorization: "Bearer " + session } : {}),
      ...(body && !multipart ? { "Content-Type": "application/json" } : {}),
    },
    body: multipart ? body : JSON.stringify(body),
  });
  if (session !== token) throw Error("Phiên đăng nhập đã thay đổi.");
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
  if (response.status === 401 && session) {
    endSession();
    throw Error("Phiên đã hết hạn. Vui lòng đăng nhập lại.");
  }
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
