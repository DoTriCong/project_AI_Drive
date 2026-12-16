import { api, getToken, renderAuthNav, ApiError, logout } from './session.js';

const STORE_KEY = 'wayly.session.v1'; // cùng khoá với main.js để trang chủ hiển thị lại lịch trình
const nf = new Intl.NumberFormat('vi-VN');
const $ = (s) => document.querySelector(s);
const list = $('#list');

renderAuthNav($('#auth-nav'));
if (!getToken()) location.replace('/login.html');

function fail(e) {
  if (e instanceof ApiError && e.status === 401) { logout('/login.html'); return; }
  const m = $('#msg');
  m.hidden = false;
  m.textContent = e.message;
}

function updateCount() {
  const n = list.children.length;
  $('#count').textContent = n ? n + ' lịch trình đã lưu' : '';
  $('#empty').hidden = n > 0;
}

function el(tag, cls, text) {
  const e = document.createElement(tag);
  if (cls) e.className = cls;
  if (text !== undefined) e.textContent = text;
  return e;
}

function card(t) {
  const li = el('li', 'tr-card');
  const head = el('div');
  head.append(el('h2', '', t.title));
  const people = t.people > 0 ? ' · ' + t.people + ' người' : '';
  head.append(el('p', 'tr-meta', t.days + ' ngày' + people + ' · Lưu ' + new Date(t.createdAt).toLocaleDateString('vi-VN')));
  const cost = el('p', 'tr-cost', nf.format(t.totalCostVnd) + ' đ ');
  cost.append(el('small', '', 'chi phí ước tính'));
  const open = el('button', 'tr-open', 'Mở');
  const del = el('button', 'tr-del', 'Xoá');
  open.type = del.type = 'button';
  const act = el('div', 'tr-act');
  act.append(open, del);

  open.addEventListener('click', async () => {
    open.disabled = true;
    try {
      const d = await api('/api/trips/' + t.id);
      sessionStorage.setItem(STORE_KEY, JSON.stringify({ result: d.result, budget: d.result.budgetVnd || 0, people: d.people || 0 }));
      location.href = '/';
    } catch (e) { open.disabled = false; fail(e); }
  });

  let armTimer = null;
  del.addEventListener('click', async () => {
    if (!del.classList.contains('arm')) {
      del.classList.add('arm');
      del.textContent = 'Xác nhận xoá?';
      armTimer = setTimeout(() => { del.classList.remove('arm'); del.textContent = 'Xoá'; }, 4000);
      return;
    }
    clearTimeout(armTimer);
    del.disabled = true;
    try {
      await api('/api/trips/' + t.id, { method: 'DELETE' });
      li.remove();
      updateCount();
    } catch (e) { del.disabled = false; fail(e); }
  });

  li.append(head, cost, act);
  return li;
}

if (getToken()) {
  api('/api/trips')
    .then((trips) => { list.replaceChildren(...trips.map(card)); updateCount(); })
    .catch((e) => { $('#count').textContent = ''; fail(e); });
}
