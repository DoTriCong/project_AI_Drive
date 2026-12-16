// Trang quản trị: toàn bộ số liệu lấy từ API /api/admin/* (cần tài khoản ADMIN).
import { api, getToken, getUser, ApiError, logout } from './session.js';

const $ = (s) => document.querySelector(s);
const nf = new Intl.NumberFormat('vi-VN');
const DAY = ['CN', 'T2', 'T3', 'T4', 'T5', 'T6', 'T7'];

function el(tag, cls, text) {
  const e = document.createElement(tag);
  if (cls) e.className = cls;
  if (text !== undefined) e.textContent = text;
  return e;
}
function fail(e) {
  if (e instanceof ApiError && e.status === 401) { logout('/login.html'); return; }
  const m = $('#msg');
  m.hidden = false;
  m.className = 'ad-note bad';
  m.textContent = e instanceof ApiError && e.status === 403
    ? 'Tài khoản này không có quyền quản trị. Hãy đăng nhập bằng tài khoản ADMIN.'
    : e.message;
}

const user = getUser();
if (!getToken() || !user) {
  location.replace('/login.html');
} else {
  $('#me').textContent = user.email;
  $('#av').textContent = user.email[0].toUpperCase();
  $('#updated').textContent = 'Cập nhật ' + new Date().toLocaleString('vi-VN');
  $('#logout').addEventListener('click', (ev) => { ev.preventDefault(); logout('/login.html'); });
  init();
}

function renderOverview(o) {
  $('#s-ai').textContent = nf.format(o.aiCallsToday);
  $('#s-ai-sub').textContent = 'Trần mỗi ngày: ' + nf.format(o.dailyLimit);
  $('#s-users').textContent = nf.format(o.users);
  $('#s-users-sub').textContent = nf.format(o.newUsers7d) + ' mới trong 7 ngày qua';
  $('#s-trips').textContent = nf.format(o.savedTrips);
  $('#s-fb').textContent = nf.format(o.unreadFeedback);
  const max = Math.max(1, ...o.usage7d.map((d) => d.count));
  const chart = $('#chart');
  chart.replaceChildren(...o.usage7d.map((d, i) => {
    const bar = el('div', 'ad-bar' + (i === o.usage7d.length - 1 ? ' today' : ''));
    const col = el('div');
    col.style.height = Math.max(2, Math.round((d.count / max) * 130)) + 'px';
    col.title = d.date + ': ' + d.count + ' lượt';
    bar.append(el('em', '', String(d.count)), col);
    return bar;
  }));
  $('#days').replaceChildren(...o.usage7d.map((d) => el('span', '', DAY[new Date(d.date + 'T00:00:00').getDay()])));
}

function renderFeedback(items) {
  const ul = $('#fb');
  if (!items.length) { ul.replaceChildren(el('li', 'ad-empty', 'Chưa có phản hồi nào.')); return; }
  ul.replaceChildren(...items.slice(0, 10).map((f) => {
    const li = el('li', f.read ? '' : 'unread');
    const b = el('b');
    b.append(f.email || 'Ẩn danh', ' ', el('small', '', new Date(f.createdAt).toLocaleString('vi-VN')));
    li.append(b, el('span', '', f.message));
    if (!f.read) {
      const btn = el('button', '', 'Đánh dấu đã đọc');
      btn.type = 'button';
      btn.addEventListener('click', async () => {
        btn.disabled = true;
        try {
          await api('/api/admin/feedback/' + f.id + '/read', { method: 'POST' });
          renderFeedback(await api('/api/admin/feedback'));
          const cur = parseInt($('#s-fb').textContent.replace(/\D/g, ''), 10);
          if (!Number.isNaN(cur)) $('#s-fb').textContent = nf.format(Math.max(0, cur - 1));
        } catch (e) { btn.disabled = false; fail(e); }
      });
      li.append(document.createElement('br'), btn);
    }
    return li;
  }));
}

async function loadUsers(q) {
  const rows = await api('/api/admin/users?q=' + encodeURIComponent(q));
  const body = $('#rows');
  if (!rows.length) {
    const td = el('td', 'ad-empty', q ? 'Không tìm thấy người dùng phù hợp.' : 'Chưa có người dùng nào.');
    td.colSpan = 4;
    const tr = el('tr');
    tr.append(td);
    body.replaceChildren(tr);
    return;
  }
  body.replaceChildren(...rows.map((u) => {
    const tr = el('tr');
    const pill = el('span', 'ad-pill ' + (u.role === 'ADMIN' ? 'a' : 'u'), u.role);
    const role = el('td');
    role.append(pill);
    tr.append(el('td', '', u.email), el('td', '', new Date(u.createdAt).toLocaleDateString('vi-VN')), role, el('td', 'n', String(u.trips)));
    return tr;
  }));
}

async function init() {
  try {
    const [overview, feedback] = await Promise.all([api('/api/admin/overview'), api('/api/admin/feedback')]);
    renderOverview(overview);
    renderFeedback(feedback);
    await loadUsers('');
  } catch (e) { fail(e); return; }
  let timer = null;
  $('#q').addEventListener('input', (ev) => {
    clearTimeout(timer);
    timer = setTimeout(() => loadUsers(ev.target.value).catch(fail), 300);
  });
}
