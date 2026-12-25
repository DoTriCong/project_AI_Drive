// Dùng chung: đọc phiên đăng nhập (sessionStorage, mất khi đóng tab) và gọi API kèm token.
const API_BASE = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/$/, '');

export class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

export function getToken() {
  try { return sessionStorage.getItem('wayly_token'); } catch (e) { return null; }
}

export function getUser() {
  try {
    const u = JSON.parse(sessionStorage.getItem('wayly_user') || 'null');
    return u && u.email ? u : null;
  } catch (e) { return null; }
}

export function logout(to = '/') {
  try {
    sessionStorage.removeItem('wayly_token');
    sessionStorage.removeItem('wayly_user');
  } catch (e) { /* bỏ qua */ }
  location.href = to;
}

export async function api(path, { method = 'GET', body } = {}) {
  const headers = {};
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const token = getToken();
  if (token) headers.Authorization = 'Bearer ' + token;
  let res;
  try {
    res = await fetch(API_BASE + path, { method, headers, body: body !== undefined ? JSON.stringify(body) : undefined });
  } catch (e) {
    throw new ApiError(0, 'Không kết nối được máy chủ. Kiểm tra backend đang chạy rồi thử lại.');
  }
  if (res.status === 204) return null;
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    const detail = Array.isArray(data.details) && data.details.length ? ' ' + data.details.join(' ') : '';
    throw new ApiError(res.status, (data.error || 'Có lỗi xảy ra. Vui lòng thử lại.') + detail);
  }
  return data;
}

/** Vẽ khu vực đăng nhập trên thanh điều hướng (chỉ dùng textContent). */
export function renderAuthNav(host) {
  if (!host) return;
  const u = getUser();
  const ico = (name) => {
    const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
    svg.setAttribute('class', 'ic sm');
    svg.setAttribute('aria-hidden', 'true');
    const use = document.createElementNS('http://www.w3.org/2000/svg', 'use');
    use.setAttribute('href', '/icons.svg#i-' + name);
    svg.append(use);
    return svg;
  };
  const link = (href, text, cls, icon) => {
    const a = document.createElement('a');
    a.href = href;
    if (icon) a.append(ico(icon));
    a.append(document.createTextNode(text));
    if (cls) a.className = cls;
    return a;
  };
  host.replaceChildren();
  if (!u) { host.append(link('/login.html', 'Đăng nhập', 'nav-cta', 'login')); return; }
  host.append(link('/my-trips.html', 'Lịch trình của tôi', '', 'folder'));
  if (u.role === 'ADMIN') host.append(link('/admin.html', 'Quản trị', '', 'chart'));
  const out = document.createElement('button');
  out.type = 'button'; out.className = 'nav-out'; out.append(ico('logout'), document.createTextNode('Đăng xuất')); out.title = u.email;
  out.addEventListener('click', () => logout('/'));
  host.append(out);
}
