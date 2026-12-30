// Form góp ý (trang Điều khoản & Phản hồi).
import { api, getUser } from './session.js';

const $ = (s) => document.querySelector(s);

if (getUser()) $('#fb-email-wrap').hidden = true;

$('#fb-form').addEventListener('submit', async (ev) => {
  ev.preventDefault();
  const status = $('#fb-status');
  const message = $('#fb-msg').value.trim();
  status.className = 'fb-status';
  if (message.length < 5) { status.classList.add('bad'); status.textContent = 'Góp ý cần ít nhất 5 ký tự.'; return; }
  const btn = ev.target.querySelector('button');
  btn.disabled = true;
  try {
    await api('/api/feedback', { method: 'POST', body: { message, email: $('#fb-email').value.trim() || null } });
    ev.target.reset();
    status.classList.add('ok');
    status.textContent = 'Cảm ơn bạn đã góp ý!';
  } catch (e) {
    status.classList.add('bad');
    status.textContent = e.message;
  } finally {
    btn.disabled = false;
  }
});
