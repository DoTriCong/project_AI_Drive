// Trang quản trị: toàn bộ số liệu lấy từ API /api/admin/* (cần tài khoản ADMIN).
import { api, getToken, getUser, ApiError, logout } from './session.js';
import { el } from './dom.js';

const $ = (s) => document.querySelector(s);
const nf = new Intl.NumberFormat('vi-VN');
const day = (iso) => new Date(iso + 'T00:00:00').toLocaleDateString('vi-VN', { day: '2-digit', month: '2-digit', year: 'numeric' });

function fail(e) {
  if (e instanceof ApiError && e.status === 401) { logout('/login.html'); return; }
  const m = $('#msg');
  m.hidden = false;
  m.textContent = e instanceof ApiError && e.status === 403
    ? 'Tài khoản này không có quyền quản trị. Hãy đăng nhập bằng tài khoản ADMIN.'
    : e.message;
}

const user = getUser();
if (!getToken() || !user) {
  location.replace('/login.html');
} else {
  $('#me').textContent = user.email;
  $('#updated').textContent = 'Cập nhật lúc ' + new Date().toLocaleString('vi-VN');
  $('#logout').addEventListener('click', () => logout('/login.html'));
  document.querySelectorAll('[data-tab]').forEach((b) => b.addEventListener('click', () => {
    document.querySelectorAll('[data-tab]').forEach((x) => x.removeAttribute('aria-current'));
    b.setAttribute('aria-current', 'page');
    document.querySelectorAll('[data-panel]').forEach((p) => { p.hidden = p.dataset.panel !== b.dataset.tab; });
  }));
  init();
}

function renderOverview(o) {
  $('#s-ai').textContent = nf.format(o.aiCallsToday);
  $('#s-ai-sub').textContent = 'Trần mỗi ngày: ' + nf.format(o.dailyLimit);
  $('#s-users').textContent = nf.format(o.users);
  $('#s-users-sub').textContent = nf.format(o.newUsers7d) + ' mới trong 7 ngày qua';
  $('#s-trips').textContent = nf.format(o.savedTrips);
  setUnread(o.unreadFeedback);

  const limit = o.dailyLimit;
  const pct = (n) => (limit > 0 ? Math.round((n / limit) * 100) : 0);
  $('#limit').textContent = 'Trần: ' + nf.format(limit) + ' lượt/ngày';
  if (limit > 0 && pct(o.aiCallsToday) >= 80) {
    $('#quota').hidden = false;
    $('#quota-title').textContent = 'Lượt gọi AI đã đạt ' + pct(o.aiCallsToday) + '% trần ngày';
    $('#quota-text').textContent = 'Hôm nay ' + nf.format(o.aiCallsToday) + ' / ' + nf.format(limit) + ' lượt. Vui lòng theo dõi lưu lượng.';
  }

  const newestFirst = [...o.usage7d].reverse();
  const max = Math.max(1, ...newestFirst.map((d) => d.count));
  $('#chart').replaceChildren(...newestFirst.map((d) => {
    const fill = el('span');
    fill.style.width = Math.round((d.count / max) * 100) + '%';
    return el('li', null, [
      el('span', { text: day(d.date) }),
      el('span', { className: 'bar-track' }, [fill]),
      el('strong', { text: nf.format(d.count) + ' lượt' }),
    ]);
  }));
  $('#usage-rows').replaceChildren(...newestFirst.map((d) => el('tr', null, [
    el('td', { text: day(d.date) }),
    el('td', { className: 'n', text: nf.format(d.count) }),
    el('td', { className: 'n', text: pct(d.count) + '%' }),
  ])));
}

function setUnread(n) {
  $('#s-fb').textContent = nf.format(n);
  $('#nav-fb').textContent = nf.format(n);
  $('#nav-fb').hidden = !n;
}

function renderFeedback(items) {
  const ul = $('#fb');
  if (!items.length) { ul.replaceChildren(el('li', { className: 'none', text: 'Chưa có phản hồi nào.' })); return; }
  ul.replaceChildren(...items.slice(0, 10).map((f) => {
    const li = el('li', { className: f.read ? '' : 'unread' }, [
      el('p', { className: 'who' }, [
        el('strong', { text: f.email || 'Ẩn danh' }),
        el('small', { text: new Date(f.createdAt).toLocaleString('vi-VN') }),
      ]),
      el('p', { text: f.message }),
    ]);
    if (!f.read) {
      const btn = el('button', { className: 'btn ghost sm', text: 'Đánh dấu đã đọc', attrs: { type: 'button' } });
      btn.addEventListener('click', async () => {
        btn.disabled = true;
        try {
          await api('/api/admin/feedback/' + f.id + '/read', { method: 'POST' });
          renderFeedback(await api('/api/admin/feedback'));
          const cur = parseInt($('#s-fb').textContent.replace(/\D/g, ''), 10);
          if (!Number.isNaN(cur)) setUnread(Math.max(0, cur - 1));
        } catch (e) { btn.disabled = false; fail(e); }
      });
      li.append(btn);
    }
    return li;
  }));
}

async function loadUsers(q) {
  const rows = await api('/api/admin/users?q=' + encodeURIComponent(q));
  const body = $('#rows');
  if (!rows.length) {
    const text = q ? 'Không tìm thấy người dùng phù hợp.' : 'Chưa có người dùng nào.';
    body.replaceChildren(el('tr', null, [el('td', { className: 'none', text, attrs: { colspan: '4' } })]));
    return;
  }
  body.replaceChildren(...rows.map((u) => el('tr', null, [
    el('td', { text: u.email }),
    el('td', { text: new Date(u.createdAt).toLocaleDateString('vi-VN') }),
    el('td', null, [el('span', { className: 'pill ' + (u.role === 'ADMIN' ? 'pill-sun' : 'pill-sky'), text: u.role })]),
    el('td', { className: 'n', text: String(u.trips) }),
  ])));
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
