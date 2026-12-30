// Khung chung cho mọi trang: thanh điều hướng và chân trang.
import { getUser, logout } from './session.js';
import { el, icon } from './dom.js';
import { initFx } from './fx.js';

const user = getUser();
const page = document.body.dataset.nav;

// Mỗi mục có nhãn đầy đủ và nhãn ngắn cho điện thoại (CSS chọn nhãn hiển thị)
const link = (href, text, short, key) => el('a', { attrs: { href, 'data-key': key, ...(key === page ? { 'aria-current': 'page' } : {}) } }, [
  el('span', { className: 'long', text }),
  el('span', { className: 'short', text: short }),
]);

const nav = el('nav', { className: 'nav', attrs: { 'aria-label': 'Điều hướng chính' } }, [
  link('/#tao', 'Tạo lịch trình', 'Tạo mới', 'create'),
  link('/#lich-trinh', 'Lịch trình & Chi phí', 'Lịch trình', 'plan'),
  link('/my-trips.html', 'Lịch trình của tôi', 'Đã lưu', 'trips'),
  link('/legal.html', 'Điều khoản & Phản hồi', 'Phản hồi', 'legal'),
  user && user.role === 'ADMIN' ? link('/admin.html', 'Quản trị', 'Quản trị', 'admin') : null,
]);

let account;
if (user) {
  account = el('button', { className: 'account', attrs: { type: 'button', title: user.email } }, [
    icon('logout'), el('span', { text: 'Đăng xuất' }),
  ]);
  account.addEventListener('click', () => logout('/'));
} else {
  account = el('a', { className: 'account', attrs: { href: '/login.html' } }, [icon('user'), el('span', { text: 'Đăng nhập' })]);
}

document.getElementById('site-header').replaceChildren(el('div', { className: 'wrap bar' }, [
  el('a', { className: 'brand', attrs: { href: '/', 'aria-label': 'Wayly – trang chủ' } }, [
    el('img', { attrs: { src: '/logo.svg', width: '36', height: '36', alt: '' } }),
    el('span', { text: 'Wayly' }),
  ]),
  nav,
  account,
]));

document.getElementById('site-footer').replaceChildren(el('div', { className: 'wrap foot-row' }, [
  el('p', { text: 'Wayly · Nội dung do AI tạo, chi phí là ước tính.' }),
  el('a', { text: 'Điều khoản, quyền riêng tư & gửi phản hồi', attrs: { href: '/legal.html' } }),
]));

// Bộ đếm ký tự: <span data-count="id-ô-nhập">
document.querySelectorAll('[data-count]').forEach((out) => {
  const input = document.getElementById(out.dataset.count);
  const update = () => { out.textContent = input.value.length + '/' + input.maxLength; };
  input.addEventListener('input', update);
  if (input.form) input.form.addEventListener('reset', () => setTimeout(update));
  input.addEventListener('wayly:sync', update);
  update();
});

initFx();
