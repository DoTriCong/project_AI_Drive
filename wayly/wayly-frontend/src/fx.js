// Hiệu ứng giao diện. Chỉ trang trí, không đụng tới logic nghiệp vụ.
import { el } from './dom.js';

export function initFx() {
  const root = document.documentElement;
  const KEY = 'wayly.motion';
  const system = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  let saved = null;
  try { saved = localStorage.getItem(KEY); } catch (e) { /* bỏ qua */ }
  let moving = saved ? saved === 'on' : !system;
  const apply = () => { root.classList.toggle('motion', moving); root.classList.toggle('still', !moving); };
  apply();

  // Nút bật / tắt hiệu ứng
  const toggle = el('button', { className: 'fx-toggle', attrs: { type: 'button' } });
  const label = () => { toggle.textContent = moving ? '⏸ Tắt hiệu ứng' : '▶ Bật hiệu ứng'; };
  label();
  toggle.addEventListener('click', () => {
    moving = !moving;
    try { localStorage.setItem(KEY, moving ? 'on' : 'off'); } catch (e) { /* bỏ qua */ }
    apply();
    label();
    if (!moving) document.querySelectorAll('.reveal').forEach((n) => n.classList.add('in'));
  });

  // Nền cực quang và thanh tiến độ cuộn
  const aurora = el('div', { className: 'aurora', attrs: { 'aria-hidden': 'true' } }, [el('i'), el('i'), el('i'), el('i')]);
  const progress = el('div', { className: 'scroll-bar', attrs: { 'aria-hidden': 'true' } });
  document.body.prepend(aurora, progress);
  const onScroll = () => {
    const max = root.scrollHeight - innerHeight;
    progress.style.transform = 'scaleX(' + (max > 0 ? Math.min(1, scrollY / max) : 0) + ')';
    root.classList.toggle('scrolled', scrollY > 8);
  };
  addEventListener('scroll', onScroll, { passive: true });
  onScroll();
  document.getElementById('site-footer').querySelector('.foot-row').append(toggle);

  // Trình chiếu ảnh chuyển cảnh
  document.querySelectorAll('.slides').forEach((box) => {
    const imgs = [...box.children];
    const host = box.parentElement;
    const cap = host.querySelector('.slide-cap');
    const dots = host.querySelector('.slide-dots');
    let i = 0;
    let timer = null;
    const buttons = dots ? imgs.map((img, k) => {
      const b = el('button', { attrs: { type: 'button', 'aria-label': 'Ảnh: ' + img.dataset.cap } });
      b.addEventListener('click', () => { go(k); restart(); });
      dots.append(b);
      return b;
    }) : [];
    function go(k) {
      i = k;
      imgs.forEach((img, n) => img.classList.toggle('on', n === k));
      buttons.forEach((b, n) => b.setAttribute('aria-current', n === k ? 'true' : 'false'));
      if (cap) cap.textContent = imgs[k].dataset.cap;
    }
    function restart() {
      clearInterval(timer);
      timer = setInterval(() => { if (moving && !document.hidden) go((i + 1) % imgs.length); }, 5500);
    }
    go(0);
    restart();
  });

  // Hiện dần khi cuộn tới
  const seen = new IntersectionObserver((entries) => entries.forEach((en) => {
    if (!en.isIntersecting) return;
    en.target.classList.add('in');
    seen.unobserve(en.target);
  }), { threshold: 0.08 });
  document.querySelectorAll('.block-head, .grid3 > *, .grid4 > *, .marquee, .legal section, .fb, .auth, .page-head, .stat, .admin-nav').forEach((node) => {
    const index = [...node.parentElement.children].indexOf(node);
    node.style.setProperty('--delay', (index % 4) * 90 + 'ms');
    node.classList.add('reveal');
    if (moving) seen.observe(node); else node.classList.add('in');
  });

  // Nghiêng 3D và đốm sáng theo con trỏ
  if (window.matchMedia('(pointer: fine)').matches) {
    const SELECT = '.photo-card, .sample-card, .grid3 > li, .trip, .stat';
    document.addEventListener('pointermove', (ev) => {
      const card = moving && ev.target.closest ? ev.target.closest(SELECT) : null;
      if (!card) return;
      const r = card.getBoundingClientRect();
      const x = (ev.clientX - r.left) / r.width;
      const y = (ev.clientY - r.top) / r.height;
      card.style.setProperty('--rx', ((0.5 - y) * 7).toFixed(2) + 'deg');
      card.style.setProperty('--ry', ((x - 0.5) * 9).toFixed(2) + 'deg');
      card.style.setProperty('--mx', (x * 100).toFixed(1) + '%');
      card.style.setProperty('--my', (y * 100).toFixed(1) + '%');
      card.classList.add('tilt');
    });
    document.addEventListener('pointerout', (ev) => {
      const card = ev.target.closest && ev.target.closest('.tilt');
      if (card && !card.contains(ev.relatedTarget)) card.classList.remove('tilt');
    });
  }

  // Gợn sóng khi bấm nút
  document.addEventListener('pointerdown', (ev) => {
    const btn = moving && ev.target.closest && ev.target.closest('.btn, .chip, .tab');
    if (!btn || btn.disabled) return;
    const r = btn.getBoundingClientRect();
    const size = Math.max(r.width, r.height);
    const dot = el('span', { className: 'ripple', attrs: { 'aria-hidden': 'true' } });
    Object.assign(dot.style, { width: size + 'px', height: size + 'px', left: ev.clientX - r.left - size / 2 + 'px', top: ev.clientY - r.top - size / 2 + 'px' });
    btn.append(dot);
    setTimeout(() => dot.remove(), 600);
  });

  // Số tiền và số thống kê chạy tăng dần
  const nf = new Intl.NumberFormat('vi-VN');
  function countUp(node) {
    let frame = 0;
    let written = null; // chữ do chính hiệu ứng ghi, để phân biệt với giá trị mới từ ứng dụng
    const write = (text) => { written = text; node.textContent = text; };
    const run = () => {
      if (node.textContent === written) return;
      cancelAnimationFrame(frame);
      written = null;
      const final = node.textContent;
      const match = /^([\d.]+)( ₫)?$/.exec(final.trim());
      if (!moving || document.hidden || !match) return;
      const target = Number(match[1].replace(/\./g, ''));
      if (!target) return;
      let start = null;
      const step = (now) => {
        if (start === null) start = now;
        const p = Math.min(1, (now - start) / 800);
        write(p < 1 ? nf.format(Math.round(target * (1 - (1 - p) ** 3))) + (match[2] || '') : final);
        if (p < 1) frame = requestAnimationFrame(step);
      };
      frame = requestAnimationFrame(step);
    };
    new MutationObserver(run).observe(node, { childList: true });
    run();
  }
  document.querySelectorAll('#r-total, #s-ai, #s-users, #s-trips').forEach(countUp);
  const list = document.getElementById('list');
  if (list) new MutationObserver(() => list.querySelectorAll('.money.big').forEach(countUp)).observe(list, { childList: true });

  // Pháo giấy khi tạo hoặc lưu lịch trình
  addEventListener('wayly:celebrate', () => {
    if (!moving) return;
    const canvas = el('canvas', { className: 'confetti', attrs: { 'aria-hidden': 'true' } });
    canvas.width = innerWidth;
    canvas.height = innerHeight;
    document.body.append(canvas);
    const ctx = canvas.getContext('2d');
    const colors = ['#ff6b4a', '#ffc233', '#17b8a6', '#3b82f6', '#a855f7', '#ec4899'];
    const bits = Array.from({ length: 170 }, (_, n) => {
      const left = n % 2 === 0;
      return {
        x: left ? 0 : canvas.width, y: canvas.height * 0.65,
        vx: (left ? 1 : -1) * (3 + Math.random() * canvas.width / 130), vy: -7 - Math.random() * 12,
        s: 6 + Math.random() * 7, a: Math.random() * 6, c: colors[n % colors.length],
      };
    });
    const start = performance.now();
    const frame = (now) => {
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      bits.forEach((b) => {
        b.x += b.vx; b.y += b.vy; b.vx *= 0.985; b.vy += 0.32; b.a += 0.15;
        ctx.save();
        ctx.translate(b.x, b.y);
        ctx.rotate(b.a);
        ctx.fillStyle = b.c;
        ctx.fillRect(-b.s / 2, -b.s / 4, b.s, b.s / 2);
        ctx.restore();
      });
      if (now - start < 2600) requestAnimationFrame(frame); else canvas.remove();
    };
    requestAnimationFrame(frame);
  });
}
