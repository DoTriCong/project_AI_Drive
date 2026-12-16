import { api, getToken, getUser, renderAuthNav, ApiError } from './session.js';

(function () {
  'use strict';

  // Địa chỉ backend. Để trống khi dev (Vite proxy /api sang :8080); đặt VITE_API_BASE_URL khi deploy.
  const API_BASE = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/$/, '');

  const $ = (sel, root) => (root || document).querySelector(sel);
  const $$ = (sel, root) => Array.from((root || document).querySelectorAll(sel));
  const nf = new Intl.NumberFormat('vi-VN');
  const money = (n) => nf.format(Math.round(n || 0)) + ' đ';
  const STORE_KEY = 'wayly.session.v1';
  const SVG_NS = 'http://www.w3.org/2000/svg';
  const RING_LEN = 2 * Math.PI * 52;

  let current = null;     // kết quả mới nhất từ server
  let budget = 0;
  let people = 0;
  let activeDay = 'all';  // 'all' hoặc số ngày
  let viewBeforeLoading = 'empty';
  let aborter = null;
  let loadingTimers = [];

  // ---------- tiện ích DOM (chỉ dùng textContent: nội dung AI không bao giờ chạy như HTML) ----------
  function el(tag, opts, children) {
    const node = document.createElement(tag);
    if (opts) {
      if (opts.className) node.className = opts.className;
      if (opts.text != null) node.textContent = opts.text;
      if (opts.attrs) Object.keys(opts.attrs).forEach((k) => node.setAttribute(k, opts.attrs[k]));
    }
    (children || []).forEach((c) => c && node.append(c));
    return node;
  }

  function icon(name) {
    const svg = document.createElementNS(SVG_NS, 'svg');
    svg.setAttribute('class', 'ic');
    svg.setAttribute('aria-hidden', 'true');
    const use = document.createElementNS(SVG_NS, 'use');
    use.setAttribute('href', '#i-' + name);
    svg.append(use);
    return svg;
  }

  function show(which) {
    ['empty', 'loading', 'error', 'result'].forEach((id) => { $('#' + id).hidden = id !== which; });
  }

  let toastTimer = null;
  function toast(msg) {
    const t = $('#toast');
    t.textContent = msg;
    t.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { t.hidden = true; }, 2600);
  }

  const reduceMotion = () => window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  // ---------- lưu tạm trong tab (sessionStorage), tự xóa khi đóng tab ----------
  function saveSession() {
    try {
      if (current) sessionStorage.setItem(STORE_KEY, JSON.stringify({ result: current, budget: budget, people: people }));
    } catch (e) { /* bỏ qua: trình duyệt chặn lưu trữ */ }
  }
  function clearSession() {
    try { sessionStorage.removeItem(STORE_KEY); } catch (e) { /* bỏ qua */ }
  }
  function loadSession() {
    try {
      const raw = sessionStorage.getItem(STORE_KEY);
      if (!raw) return null;
      const s = JSON.parse(raw);
      if (s && s.result && s.result.itinerary && Array.isArray(s.result.itinerary.days) && Array.isArray(s.result.warnings)) return s;
    } catch (e) { /* dữ liệu hỏng: bỏ qua */ }
    clearSession();
    return null;
  }

  // ---------- gọi API ----------
  async function request(url, options) {
    let res;
    try {
      res = await fetch(API_BASE + url, options);
    } catch (e) {
      if (e && e.name === 'AbortError') throw { aborted: true };
      throw { message: 'Không kết nối được máy chủ. Kiểm tra mạng rồi thử lại.', details: [] };
    }
    let data = null;
    try { data = await res.json(); } catch (e) { /* không có JSON */ }
    if (!res.ok) {
      let message = (data && data.error) || 'Có lỗi xảy ra. Hãy thử lại sau.';
      if (res.status === 429) {
        const wait = parseInt(res.headers.get('Retry-After') || '0', 10);
        if (wait > 0) message += ' (khoảng ' + (wait >= 120 ? Math.ceil(wait / 60) + ' phút' : wait + ' giây') + ')';
      }
      throw { message: message, details: (data && data.details) || [] };
    }
    return data;
  }

  const post = (url, body, signal) => request(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
    signal: signal
  });

  // ---------- trạng thái chờ ----------
  function startLoading(title) {
    viewBeforeLoading = !$('#result').hidden ? 'result' : 'empty';
    $('#loading-title').textContent = title;
    show('loading');
    const steps = $$('#progress li');
    steps.forEach((li) => { li.className = ''; });
    let i = 0;
    const tick = () => {
      steps.forEach((li, idx) => { li.className = idx < i ? 'done' : (idx === i ? 'now' : ''); });
      if (i < steps.length - 1) i += 1;
    };
    tick();
    loadingTimers.push(setInterval(tick, 5500));
    const started = Date.now();
    const elapsed = $('#elapsed');
    elapsed.textContent = '';
    loadingTimers.push(setInterval(() => {
      const s = Math.round((Date.now() - started) / 1000);
      elapsed.textContent = s >= 5 ? 'Đã chờ ' + s + ' giây.' : '';
    }, 1000));
    $('#loading').scrollIntoView({ behavior: reduceMotion() ? 'auto' : 'smooth', block: 'nearest' });
  }
  function stopLoading() {
    loadingTimers.forEach(clearInterval);
    loadingTimers = [];
    aborter = null;
  }

  function setBusy(busy) {
    $('#submit-btn').disabled = busy;
    $('#edit-btn').disabled = busy;
  }

  // ---------- lỗi ----------
  function clearBackButton() {
    const old = $('#back-btn');
    if (old) old.remove();
  }
  function showError(err, canGoBack) {
    clearBackButton();
    $('#error-msg').textContent = err.message;
    $('#error-details').replaceChildren(...(err.details || []).map((d) => el('li', { text: d })));
    if (canGoBack && current) {
      const back = el('button', { className: 'btn secondary', text: 'Quay lại lịch trình hiện tại', attrs: { type: 'button', id: 'back-btn' } });
      back.addEventListener('click', () => render(current));
      $('.error-actions').prepend(back);
    }
    show('error');
    $('#error').scrollIntoView({ behavior: reduceMotion() ? 'auto' : 'smooth', block: 'nearest' });
  }

  // ---------- hiển thị kết quả ----------
  function stopItem(x) {
    const free = !(x.estimatedCostVnd > 0);
    return el('li', { className: 'stop' }, [
      el('span', { className: 't', text: x.time }),
      el('span', { className: 'rail' }),
      el('div', { className: 'body' }, [
        el('p', { className: 'place', text: x.place }),
        el('p', { className: 'act', text: x.activity })
      ]),
      el('span', { className: 'cost' + (free ? ' free' : ''), text: free ? 'Miễn phí' : money(x.estimatedCostVnd) })
    ]);
  }

  function dayCard(d) {
    const card = el('section', { className: 'day', attrs: { 'data-day': String(d.day), role: 'tabpanel' } }, [
      el('div', { className: 'day-head' }, [
        el('span', { className: 'day-num', text: String(d.day) }),
        el('div', null, [
          el('h3', { text: d.title || ('Ngày ' + d.day) }),
          el('p', { className: 'day-sub', text: 'Ngày ' + d.day + ' · ' + d.items.length + ' hoạt động' })
        ]),
        el('p', { className: 'day-cost', text: money(d.dayCostVnd) })
      ]),
      el('ol', { className: 'stops' }, d.items.map(stopItem))
    ]);
    return card;
  }

  function renderTabs(days) {
    const tabs = $('#day-tabs');
    const make = (key, label) => {
      const b = el('button', { className: 'tab', text: label, attrs: { type: 'button', role: 'tab', 'data-key': String(key) } });
      b.addEventListener('click', () => selectDay(key));
      b.addEventListener('keydown', (ev) => {
        const list = $$('.tab', tabs);
        const idx = list.indexOf(b);
        let next = -1;
        if (ev.key === 'ArrowRight') next = (idx + 1) % list.length;
        else if (ev.key === 'ArrowLeft') next = (idx - 1 + list.length) % list.length;
        else if (ev.key === 'Home') next = 0;
        else if (ev.key === 'End') next = list.length - 1;
        if (next >= 0) {
          ev.preventDefault();
          list[next].focus();
          selectDay(list[next].dataset.key === 'all' ? 'all' : Number(list[next].dataset.key));
        }
      });
      return b;
    };
    const buttons = [make('all', 'Tất cả')].concat(days.map((d) => make(d.day, 'Ngày ' + d.day)));
    tabs.replaceChildren(...buttons);
    tabs.hidden = days.length < 2;
  }

  function selectDay(key) {
    activeDay = key;
    $$('#day-tabs .tab').forEach((b) => {
      const on = b.dataset.key === String(key);
      b.setAttribute('aria-selected', on ? 'true' : 'false');
      b.tabIndex = on ? 0 : -1;
    });
    $$('#r-days .day').forEach((c) => { c.hidden = !(key === 'all' || c.dataset.day === String(key)); });
  }

  function renderBudget(result) {
    const days = result.itinerary.days;
    $('#budget-box').classList.toggle('over', result.overBudget);
    $('#r-total').textContent = money(result.totalCostVnd);

    const fg = $('#ring-fg');
    if (result.budgetVnd > 0) {
      const ratio = result.totalCostVnd / result.budgetVnd;
      const pct = Math.round(ratio * 100);
      const shown = Math.min(1, ratio) * RING_LEN;
      fg.style.strokeDasharray = shown.toFixed(1) + ' ' + RING_LEN.toFixed(1);
      $('#ring-pct').textContent = pct + '%';
      $('#ring').setAttribute('aria-label', 'Đã dùng ' + pct + '% ngân sách');
      $('#r-budget').textContent = 'Ngân sách ' + money(result.budgetVnd);
      $('#r-remaining').textContent = result.overBudget
        ? 'Vượt ' + money(result.overByVnd)
        : 'Còn ' + money(result.budgetVnd - result.totalCostVnd);
    } else {
      fg.style.strokeDasharray = '0 ' + RING_LEN.toFixed(1);
      $('#ring-pct').textContent = '–';
      $('#ring').setAttribute('aria-label', 'Không có ngân sách để so sánh');
      $('#r-budget').textContent = '';
      $('#r-remaining').textContent = '';
    }

    const max = Math.max(1, ...days.map((d) => d.dayCostVnd));
    const rows = days.map((d) => {
      const fill = el('span', { className: 'bar-fill' });
      fill.style.width = Math.round((d.dayCostVnd / max) * 100) + '%';
      return el('li', { className: 'bar-row' }, [
        el('span', { text: 'Ngày ' + d.day }),
        el('span', { className: 'bar-track' }, [fill]),
        el('span', { text: money(d.dayCostVnd) })
      ]);
    });
    $('#day-bars').replaceChildren(...rows);
    $('#day-bars').hidden = days.length < 2;
  }

  function render(result, opts) {
    clearBackButton();
    current = result;
    const it = result.itinerary;
    const stops = it.days.reduce((n, d) => n + d.items.length, 0);
    const keepTab = opts && opts.keepTab && (activeDay === 'all' || it.days.some((d) => d.day === activeDay));
    if (!keepTab) activeDay = 'all';

    const meta = [it.days.length + ' ngày', stops + ' hoạt động'];
    if (people > 0) meta.splice(1, 0, people + ' người');
    $('#r-meta').textContent = meta.join(' · ');
    $('#r-destination').textContent = it.destination;
    $('#r-summary').textContent = it.summary;

    $('#r-warnings').replaceChildren(...result.warnings.map((w) => el('li', { text: w, className: /vượt/i.test(w) ? 'bad' : '' })));
    $('#r-days').replaceChildren(...it.days.map(dayCard));
    renderTabs(it.days);
    selectDay(activeDay);
    renderBudget(result);

    const tips = it.tips || [];
    $('#r-tips-box').hidden = tips.length === 0;
    $('#r-tips').replaceChildren(...tips.map((t) => el('li', { text: t })));

    show('result');
    saveSession();
    if (!(opts && opts.silent)) {
      $('#result').scrollIntoView({ behavior: reduceMotion() ? 'auto' : 'smooth', block: 'start' });
      $('#r-destination').focus({ preventScroll: true });
    }
  }

  // ---------- kiểm tra form (F01) ----------
  function setError(inputId, msg) {
    const input = $('#' + inputId);
    const err = $('#err-' + inputId);
    if (msg) {
      err.textContent = msg;
      err.hidden = false;
      input.setAttribute('aria-invalid', 'true');
    } else {
      err.hidden = true;
      input.removeAttribute('aria-invalid');
    }
  }

  function validateTrip() {
    const dest = $('#destination').value.trim();
    const days = parseInt($('#days').value, 10);
    const ppl = parseInt($('#people').value, 10);
    const bud = parseInt($('#budget').value, 10);
    const errors = [
      ['destination', dest ? '' : 'Hãy nhập điểm đến.'],
      ['days', days >= 1 && days <= 10 ? '' : 'Số ngày từ 1 đến 10.'],
      ['people', ppl >= 1 && ppl <= 20 ? '' : 'Số người từ 1 đến 20.'],
      ['budget', bud > 0 ? (bud <= 1000000000 ? '' : 'Ngân sách quá lớn.') : 'Hãy nhập ngân sách lớn hơn 0.']
    ];
    errors.forEach(([id, msg]) => setError(id, msg));
    const firstBad = errors.find(([, msg]) => msg);
    if (firstBad) {
      $('#' + firstBad[0]).focus();
      return null;
    }
    // gộp chip sở thích đã chọn với phần người dùng tự gõ (không làm đổi ô nhập)
    const interests = interestsFromChips();
    const typed = $('#interests').value.trim();
    if (typed) interests.push(typed);
    return {
      destination: dest,
      days: days,
      people: ppl,
      budgetVnd: bud,
      interests: interests.join(', ').slice(0, 300)
    };
  }

  ['destination', 'days', 'people', 'budget'].forEach((id) => {
    $('#' + id).addEventListener('input', () => setError(id, ''));
  });

  // ---------- tạo lịch trình ----------
  $('#trip-form').addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const body = validateTrip();
    if (!body) return;
    budget = body.budgetVnd;
    people = body.people;
    aborter = new AbortController();
    setBusy(true);
    startLoading('Đang lập lịch trình cho ' + body.destination + '…');
    try {
      render(await post('/api/itinerary', body, aborter.signal));
    } catch (err) {
      if (err && err.aborted) { show(viewBeforeLoading); } else { showError(err, false); }
    } finally {
      stopLoading();
      setBusy(false);
    }
  });

  $('#cancel-btn').addEventListener('click', () => { if (aborter) aborter.abort(); });

  // ---------- chỉnh sửa bằng câu lệnh (F06) ----------
  $('#edit-form').addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const instruction = $('#instruction').value.trim();
    const errBox = $('#err-instruction');
    if (!instruction) {
      errBox.textContent = 'Hãy nhập yêu cầu chỉnh sửa.';
      errBox.hidden = false;
      $('#instruction').setAttribute('aria-invalid', 'true');
      $('#instruction').focus();
      return;
    }
    errBox.hidden = true;
    $('#instruction').removeAttribute('aria-invalid');
    if (!current) return;
    aborter = new AbortController();
    setBusy(true);
    startLoading('Đang chỉnh lịch trình…');
    try {
      const result = await post('/api/itinerary/edit', {
        itinerary: current.itinerary,
        instruction: instruction,
        budgetVnd: budget
      }, aborter.signal);
      $('#instruction').value = '';
      render(result, { keepTab: true });
      toast('Đã áp dụng chỉnh sửa');
    } catch (err) {
      if (err && err.aborted) { show(viewBeforeLoading); } else { showError(err, true); }   // giữ lịch trình cũ để thử lại
    } finally {
      stopLoading();
      setBusy(false);
    }
  });

  $$('#chips .chip').forEach((chip) => {
    chip.addEventListener('click', () => {
      const box = $('#instruction');
      box.value = chip.textContent;
      $('#err-instruction').hidden = true;
      box.removeAttribute('aria-invalid');
      box.focus();
    });
  });

  // ---------- gợi ý nhanh trong form ----------
  $$('#dest-chips .chip').forEach((chip) => {
    chip.addEventListener('click', () => {
      $('#destination').value = chip.textContent;
      setError('destination', '');
      $('#destination').focus();
    });
  });

  $$('.stepper').forEach((wrap) => {
    const input = $('#' + wrap.dataset.for);
    $$('.step', wrap).forEach((b) => b.addEventListener('click', () => {
      const min = parseInt(input.min, 10);
      const max = parseInt(input.max, 10);
      const v = (parseInt(input.value, 10) || min) + parseInt(b.dataset.dir, 10);
      input.value = Math.min(max, Math.max(min, v));
      input.dispatchEvent(new Event('input', { bubbles: true }));
    }));
  });

  const budgetInput = $('#budget');
  function updateBudgetUi() {
    const v = parseInt(budgetInput.value, 10);
    const d = parseInt($('#days').value, 10);
    const p = parseInt($('#people').value, 10);
    const hint = $('#budget-hint');
    if (v > 0) {
      let text = money(v);
      if (d > 0 && p > 0) text += ' · khoảng ' + money(v / p / d) + '/người/ngày';
      hint.textContent = text;
    } else {
      hint.textContent = '';
    }
    $$('#budget-presets .chip').forEach((c) => c.classList.toggle('active', Number(c.dataset.v) === v));
  }
  ['input', 'change'].forEach((evt) => {
    budgetInput.addEventListener(evt, updateBudgetUi);
    $('#days').addEventListener(evt, updateBudgetUi);
    $('#people').addEventListener(evt, updateBudgetUi);
  });
  $$('#budget-presets .chip').forEach((c) => c.addEventListener('click', () => {
    budgetInput.value = c.dataset.v;
    setError('budget', '');
    updateBudgetUi();
  }));
  updateBudgetUi();

  // Chip sở thích: bật/tắt và ghép vào ô sở thích khi gửi
  function interestsFromChips() {
    return $$('#interest-chips .chip[aria-pressed=true]').map((c) => c.textContent);
  }
  $$('#interest-chips .chip').forEach((c) => c.addEventListener('click', () => {
    c.setAttribute('aria-pressed', c.getAttribute('aria-pressed') === 'true' ? 'false' : 'true');
  }));
  // ---------- lịch trình mẫu (F09) ----------
  async function loadSample(key) {
    try {
      const sampleBudgets = { dalat: 5000000, danang: 8000000, hanoi: 4000000 };
      budget = sampleBudgets[key] || 5000000;
      people = 0;
      render(await request('/api/sample?name=' + encodeURIComponent(key)));
    } catch (err) {
      showError(err, false);
    }
  }
  $$('.sample-card').forEach((b) => b.addEventListener('click', () => loadSample(b.dataset.sample)));
  $('#error-sample-btn').addEventListener('click', () => loadSample('dalat'));

  // ---------- thao tác với kết quả (F07) ----------
  function slug(s) {
    return (s || 'wayly').toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/đ/g, 'd')
      .replace(/[^a-z0-9]+/g, '-').replace(/^-+|-+$/g, '') || 'wayly';
  }

  $('#download-btn').addEventListener('click', () => {
    if (!current) return;
    const blob = new Blob([JSON.stringify(current.itinerary, null, 2)], { type: 'application/json' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = 'lich-trinh-' + slug(current.itinerary.destination) + '.json';
    document.body.append(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(a.href), 1000);
  });

  function toPlainText(result) {
    const it = result.itinerary;
    const lines = [it.destination, it.summary, ''];
    it.days.forEach((d) => {
      lines.push('NGÀY ' + d.day + ': ' + d.title + ' (' + money(d.dayCostVnd) + ')');
      d.items.forEach((x) => {
        lines.push('  ' + x.time + '  ' + x.place + ' – ' + x.activity + ' – ' + (x.estimatedCostVnd > 0 ? money(x.estimatedCostVnd) : 'Miễn phí'));
      });
      lines.push('');
    });
    lines.push('Tổng chi phí ước tính: ' + money(result.totalCostVnd) + (result.budgetVnd > 0 ? ' / ngân sách ' + money(result.budgetVnd) : ''));
    if (it.tips && it.tips.length) {
      lines.push('', 'Lưu ý:');
      it.tips.forEach((t) => lines.push('- ' + t));
    }
    lines.push('', 'Nội dung do AI tạo (Wayly). Hãy kiểm tra lại giá, giờ mở cửa và địa điểm trước khi đi.');
    return lines.join('\n');
  }

  $('#copy-btn').addEventListener('click', async () => {
    if (!current) return;
    const text = toPlainText(current);
    try {
      await navigator.clipboard.writeText(text);
      toast('Đã sao chép lịch trình');
    } catch (e) {
      const ta = el('textarea', { attrs: { 'aria-hidden': 'true', tabindex: '-1' } });
      ta.value = text;
      ta.className = 'sr-only';
      document.body.append(ta);
      ta.select();
      let ok = false;
      try { ok = document.execCommand('copy'); } catch (e2) { ok = false; }
      ta.remove();
      toast(ok ? 'Đã sao chép lịch trình' : 'Không sao chép được. Hãy dùng nút Tải JSON.');
    }
  });

  $('#print-btn').addEventListener('click', () => window.print());

  $('#new-btn').addEventListener('click', () => {
    current = null;
    clearSession();
    clearBackButton();
    show('empty');
    $('#trip-form').scrollIntoView({ behavior: reduceMotion() ? 'auto' : 'smooth', block: 'start' });
    $('#destination').focus({ preventScroll: true });
  });

  // ---------- tài khoản: lưu lịch trình, góp ý ----------
  renderAuthNav($('#auth-nav'));

  $('#save-btn').addEventListener('click', async () => {
    if (!current) return;
    if (!getToken()) { location.href = '/login.html'; return; } // kết quả vẫn còn trong tab, đăng nhập xong sẽ thấy lại
    const btn = $('#save-btn');
    btn.disabled = true;
    try {
      await api('/api/trips', { method: 'POST', body: { result: current, people: people } });
      toast('Đã lưu vào "Lịch trình của tôi".');
    } catch (e) {
      if (e instanceof ApiError && e.status === 401) {
        toast('Phiên đăng nhập đã hết hạn. Hãy đăng nhập lại.');
        setTimeout(() => { location.href = '/login.html'; }, 1200);
      } else {
        toast(e.message);
      }
    } finally {
      btn.disabled = false;
    }
  });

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
      await api('/api/feedback', { method: 'POST', body: { message: message, email: $('#fb-email').value.trim() || null } });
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

  // ---------- khởi động ----------
  const saved = loadSession();
  if (saved) {
    budget = saved.budget || 0;
    people = saved.people || 0;
    render(saved.result, { silent: true });
  } else {
    show('empty');
  }
})();
