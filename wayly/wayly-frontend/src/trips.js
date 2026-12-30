import { api, getToken, ApiError, logout } from './session.js';
import { el, icon, money } from './dom.js';
import { coverFor } from './category.js';

const STORE_KEY = 'wayly.session.v1'; // cùng khoá với main.js để trang chủ hiển thị lại lịch trình
const $ = (s) => document.querySelector(s);
const list = $('#list');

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

function card(t) {
  const li = el('li', { className: 'trip card' });
  const cover = el('img', { attrs: { src: coverFor(t.destination || t.title), alt: '', width: '600', height: '300', loading: 'lazy' } });
  const people = t.people > 0 ? ' · ' + t.people + ' người' : '';
  const open = el('button', { className: 'btn primary tr-open', text: 'Mở lịch trình', attrs: { type: 'button' } });
  const del = el('button', { className: 'btn ghost tr-del', text: 'Xoá', attrs: { type: 'button' } });

  open.addEventListener('click', async () => {
    open.disabled = true;
    try {
      const d = await api('/api/trips/' + t.id);
      sessionStorage.setItem(STORE_KEY, JSON.stringify({ result: d.result, budget: d.result.budgetVnd || 0, people: d.people || 0 }));
      location.href = '/#lich-trinh';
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

  li.append(cover, el('div', { className: 'trip-body' }, [
    el('h2', { text: t.title }),
    el('p', { className: 'hint' }, [icon('clock'), el('span', { text: t.days + ' ngày' + people + ' · Lưu ' + new Date(t.createdAt).toLocaleDateString('vi-VN') })]),
    el('p', { className: 'money big', text: money(t.totalCostVnd) }),
    el('p', { className: 'hint', text: 'Chi phí ước tính' }),
    el('div', { className: 'btn-row' }, [open, del]),
  ]));
  return li;
}

if (getToken()) {
  api('/api/trips')
    .then((trips) => { list.replaceChildren(...trips.map(card)); updateCount(); })
    .catch((e) => { $('#count').textContent = ''; fail(e); });
}
