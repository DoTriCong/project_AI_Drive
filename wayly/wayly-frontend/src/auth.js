// Xử lý form đăng nhập / đăng ký: kiểm tra đầu vào, hiện/ẩn mật khẩu, độ mạnh mật khẩu, gọi API.
const API_BASE = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/$/, '');
const $ = (s) => document.querySelector(s);
const form = $('#form');
const mode = form.dataset.mode; // 'login' | 'register'
const alertBox = $('#alert');

const rules = {
  email: (v) => (/^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(v) ? '' : 'Email chưa đúng định dạng.'),
  password: (v) => (v.length >= 8 ? '' : 'Mật khẩu cần tối thiểu 8 ký tự.'),
  password2: (v) => (v === $('#password').value ? '' : 'Mật khẩu nhập lại chưa khớp.'),
  agree: () => ($('#agree').checked ? '' : 'Bạn cần đồng ý điều khoản để tiếp tục.'),
};

function setErr(name, msg) {
  const el = $('#' + name), out = $('#err-' + name);
  if (el && el.type !== 'checkbox') el.setAttribute('aria-invalid', msg ? 'true' : 'false');
  if (out) out.textContent = msg;
  return !msg;
}
function check(name) {
  const el = $('#' + name);
  if (!el) return true;
  return setErr(name, rules[name](el.type === 'checkbox' ? el.checked : el.value.trim()));
}
function show(type, text) {
  alertBox.className = 'alert show ' + type;
  alertBox.textContent = text;
}

document.querySelectorAll('[data-toggle]').forEach((b) =>
  b.addEventListener('click', () => {
    const i = $('#' + b.dataset.toggle);
    const hide = i.type === 'password';
    i.type = hide ? 'text' : 'password';
    b.textContent = hide ? 'Ẩn' : 'Hiện';
  }));

const meter = $('#meter');
if (meter) {
  $('#password').addEventListener('input', (e) => {
    const v = e.target.value;
    let s = 0;
    if (v.length >= 8) s++;
    if (/[a-z]/.test(v) && /[A-Z]/.test(v)) s++;
    if (/\d/.test(v)) s++;
    if (/[^A-Za-z0-9]/.test(v) || v.length >= 12) s++;
    meter.dataset.s = v ? Math.max(1, s) : 0;
  });
}

['email', 'password', 'password2'].forEach((n) => {
  const el = $('#' + n);
  if (el) el.addEventListener('blur', () => el.value && check(n));
});

form.addEventListener('submit', async (e) => {
  e.preventDefault();
  alertBox.className = 'alert';
  const names = mode === 'login' ? ['email', 'password'] : ['email', 'password', 'password2', 'agree'];
  if (!names.map(check).every(Boolean)) return;
  const btn = $('#submit');
  const label = btn.textContent;
  btn.disabled = true; btn.textContent = 'Đang xử lý…';
  try {
    const res = await fetch(API_BASE + '/api/auth/' + mode, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: $('#email').value.trim(), password: $('#password').value }),
    });
    if (res.status === 404) throw new Error('nobackend');
    const data = await res.json().catch(() => ({}));
    // Backend chưa chạy: proxy của Vite trả 500/502 không kèm JSON
    if (res.status >= 500 && !data.error) throw new Error('offline');
    if (!res.ok) {
      const detail = Array.isArray(data.details) && data.details.length ? ' ' + data.details.join(' ') : '';
      show('bad', (data.error || 'Không thực hiện được. Vui lòng thử lại.') + detail);
      return;
    }
    if (mode === 'login') {
      sessionStorage.setItem('wayly_token', data.token);
      sessionStorage.setItem('wayly_user', JSON.stringify({ email: data.email, role: data.role }));
      // Nếu đang xem dở một lịch trình thì quay lại đúng màn hình đó
      location.href = data.role === 'ADMIN' ? '/admin.html' : sessionStorage.getItem('wayly.session.v1') ? '/#lich-trinh' : '/';
    } else {
      location.href = '/login.html?registered=1';
    }
  } catch (err) {
    show('bad', err.message === 'nobackend'
      ? 'Backend chưa có API tài khoản. Giao diện đã sẵn sàng để nối vào.'
      : 'Không kết nối được máy chủ. Kiểm tra backend đang chạy rồi thử lại.');
  } finally {
    btn.disabled = false; btn.textContent = label;
  }
});

if (new URLSearchParams(location.search).get('registered')) show('ok', 'Tạo tài khoản thành công. Hãy đăng nhập.');
