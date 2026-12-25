// Hiệu ứng giao diện dùng chung cho mọi trang. Không đụng tới logic nghiệp vụ.
const root = document.documentElement;
const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

if (!reduce) root.classList.add('js-anim');

// 1) Thanh header đổ bóng khi cuộn
const header = document.querySelector('.site-header, .tr-head');
if (header) {
  const onScroll = () => header.classList.toggle('scrolled', window.scrollY > 8);
  onScroll();
  window.addEventListener('scroll', onScroll, { passive: true });
}

// 2) Hiện dần các khối khi cuộn tới (data-reveal)
const revealEls = Array.from(document.querySelectorAll('[data-reveal]'));
if (reduce || !('IntersectionObserver' in window)) {
  revealEls.forEach((e) => e.classList.add('in'));
} else {
  const io = new IntersectionObserver((entries) => {
    entries.forEach((en) => {
      if (en.isIntersecting) {
        en.target.classList.add('in');
        io.unobserve(en.target);
      }
    });
  }, { threshold: 0.12, rootMargin: '0px 0px -40px 0px' });
  revealEls.forEach((e, i) => {
    e.style.transitionDelay = (i % 4) * 70 + 'ms';
    io.observe(e);
  });
}

// 3) Hiệu ứng gợn sóng khi bấm nút
if (!reduce) {
  document.addEventListener('pointerdown', (ev) => {
    const btn = ev.target.closest && ev.target.closest('.btn, .au-btn, .tr-open');
    if (!btn || btn.disabled) return;
    const r = btn.getBoundingClientRect();
    const size = Math.max(r.width, r.height);
    const dot = document.createElement('span');
    dot.className = 'ripple';
    dot.style.width = dot.style.height = size + 'px';
    dot.style.left = ev.clientX - r.left - size / 2 + 'px';
    dot.style.top = ev.clientY - r.top - size / 2 + 'px';
    btn.append(dot);
    setTimeout(() => dot.remove(), 650);
  });
}

// 4) Số thống kê của trang quản trị đếm từ 0 lên giá trị thật khi dữ liệu tải xong
const stats = document.querySelectorAll('.ad-stat strong');
if (stats.length && !reduce) {
  const parse = (s) => (/^[\d.]+$/.test(s.trim()) ? parseInt(s.replace(/\./g, ''), 10) : NaN);
  const fmt = new Intl.NumberFormat('vi-VN');
  stats.forEach((node) => {
    let busy = false;
    const mo = new MutationObserver(() => {
      if (busy) return;
      const target = parse(node.textContent);
      if (Number.isNaN(target) || target === 0) return;
      busy = true;
      const t0 = performance.now();
      const dur = 900;
      const step = (now) => {
        const p = Math.min(1, (now - t0) / dur);
        const eased = 1 - Math.pow(1 - p, 3);
        node.textContent = fmt.format(Math.round(target * eased));
        if (p < 1) requestAnimationFrame(step);
        else { node.textContent = fmt.format(target); setTimeout(() => { busy = false; }, 50); }
      };
      requestAnimationFrame(step);
    });
    mo.observe(node, { childList: true, characterData: true, subtree: true });
  });
}
