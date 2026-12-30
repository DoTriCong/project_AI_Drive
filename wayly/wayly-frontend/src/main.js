import { api, getToken, ApiError } from './session.js';
import { el, icon, num, money } from './dom.js';
import { categorize, coverFor } from './category.js';

(function () {
  'use strict';

  // Địa chỉ backend. Để trống khi dev (Vite proxy /api sang :8080); đặt VITE_API_BASE_URL khi deploy.
  const API_BASE = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/$/, '');

  const $ = (sel, root) => (root || document).querySelector(sel);
  const $$ = (sel, root) => Array.from((root || document).querySelectorAll(sel));
  const STORE_KEY = 'wayly.session.v1';

  let current = null;     // kết quả mới nhất từ server
  let budget = 0;
  let people = 0;
  let tag = '';           // sở thích của chuyến đang xem
  let activeDay = 1;      // 'all' hoặc số ngày
  let isLoading = false;
  let viewBeforeLoading = 'empty';
  let aborter = null;
  let loadingTimers = [];

  // ---------- chuyển màn hình ----------

  function setView(view, push) {
    const plan = view === 'plan';
    $('#view-create').hidden = plan;
    $('#view-plan').hidden = !plan;
    document.querySelectorAll('.nav a').forEach((a) => {
      if (a.dataset.key === view) a.setAttribute('aria-current', 'page');
      else a.removeAttribute('aria-current');
    });
    const hash = plan ? '#lich-trinh' : '#tao';
    if (push && location.hash !== hash) history.pushState(null, '', hash);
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
      if (current) sessionStorage.setItem(STORE_KEY, JSON.stringify({ result: current, budget: budget, people: people, tag: tag }));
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
    viewBeforeLoading = $('#view-plan').hidden ? 'create' : 'plan';
    isLoading = true;
    setView('plan', true);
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
    window.scrollTo(0, 0);
  }
  function stopLoading() {
    loadingTimers.forEach(clearInterval);
    loadingTimers = [];
    aborter = null;
    isLoading = false;
  }

  // Người dùng bấm Hủy: quay về đúng màn hình trước đó
  function restoreAfterCancel() {
    show(current ? 'result' : 'empty');
    if (viewBeforeLoading === 'create') setView('create', true);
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
      const back = el('button', { className: 'btn ghost', text: 'Quay lại lịch trình hiện tại', attrs: { type: 'button', id: 'back-btn' } });
      back.addEventListener('click', () => render(current));
      $('.error-actions').prepend(back);
    }
    show('error');
    setView('plan', true);
    window.scrollTo(0, 0);
  }

  // ---------- hiển thị kết quả ----------
  function stopItem(x, day, index) {
    const cat = categorize(x);
    const free = !(x.estimatedCostVnd > 0);
    const thumb = cat.photo
      ? el('img', { className: 'thumb', attrs: { src: cat.photo, alt: '', width: '96', height: '96', loading: 'lazy' } })
      : el('span', { className: 'thumb thumb-ic' }, [icon(cat.key)]);
    const side = el('div', { className: 'stop-side' }, [
      el('span', { className: 'cost' + (free ? ' free' : ''), text: free ? 'Miễn phí' : money(x.estimatedCostVnd) })
    ]);
    const edit = el('button', { className: 'price-btn', attrs: { type: 'button', 'aria-label': 'Sửa giá: ' + x.activity } }, [icon('edit'), el('span', { text: 'Sửa giá' })]);
    edit.addEventListener('click', () => openPriceEditor(side, x, day, index));
    side.append(edit);
    return el('li', { className: 'stop c-' + cat.key }, [
      el('div', { className: 'stop-card' }, [
        thumb,
        el('div', { className: 'stop-body' }, [
          el('span', { className: 'time' }, [icon(cat.key), el('span', { text: x.time })]),
          el('h4', { text: x.activity }),
          el('p', { text: x.place })
        ]),
        side
      ])
    ]);
  }

  // Sửa giá một hoạt động ngay trên máy (không tốn lượt gọi AI)
  function openPriceEditor(side, x, day, index) {
    const input = el('input', { attrs: { type: 'text', inputmode: 'numeric', maxlength: '13', 'aria-label': 'Chi phí mới (₫)' } });
    input.value = num(x.estimatedCostVnd);
    input.addEventListener('input', () => formatMoneyInput(input));
    const form = el('form', { className: 'price-form' }, [
      input,
      el('button', { className: 'btn primary sm', text: 'Lưu', attrs: { type: 'submit' } }),
      el('button', { className: 'btn ghost sm', text: 'Hủy', attrs: { type: 'button' } })
    ]);
    const close = () => {
      $('#result').classList.add('quiet');
      render(current, { keepTab: true, silent: true });
      const again = $('.day[data-day="' + day + '"]').querySelectorAll('.price-btn')[index];
      if (again) again.focus({ preventScroll: true });
    };
    form.addEventListener('submit', (ev) => {
      ev.preventDefault();
      updatePrice(day, index, parseMoney(input.value));
      close();
      toast('Đã cập nhật giá');
    });
    form.lastChild.addEventListener('click', close);
    form.addEventListener('keydown', (ev) => { if (ev.key === 'Escape') close(); });
    side.replaceChildren(form);
    input.select();
  }

  function updatePrice(dayNo, index, value) {
    const days = current.itinerary.days;
    const day = days.find((d) => d.day === dayNo);
    day.items[index].estimatedCostVnd = Math.min(value, 1000000000);
    day.dayCostVnd = day.items.reduce((n, i) => n + (i.estimatedCostVnd || 0), 0);
    current.totalCostVnd = days.reduce((n, d) => n + d.dayCostVnd, 0);
    current.overBudget = current.budgetVnd > 0 && current.totalCostVnd > current.budgetVnd;
    current.overByVnd = current.overBudget ? current.totalCostVnd - current.budgetVnd : 0;
  }

  function dayCard(d) {
    return el('section', { className: 'day', attrs: { 'data-day': String(d.day), role: 'tabpanel' } }, [
      el('div', { className: 'day-head' }, [
        el('h3', { text: 'Ngày ' + d.day + (d.title ? ' · ' + d.title : '') }),
        el('p', { className: 'day-cost', text: money(d.dayCostVnd) })
      ]),
      el('ol', { className: 'stops' }, d.items.map((x, i) => stopItem(x, d.day, i)))
    ]);
  }

  function renderTabs(days) {
    const tabs = $('#day-tabs');
    const make = (key, label, cost) => {
      const b = el('button', { className: 'tab', attrs: { type: 'button', role: 'tab', 'data-key': String(key) } }, [
        el('span', { text: label }),
        cost == null ? null : el('small', { text: money(cost) })
      ]);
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
    const buttons = days.map((d) => make(d.day, 'Ngày ' + d.day, d.dayCostVnd));
    if (days.length > 1) buttons.push(make('all', 'Tất cả'));
    tabs.replaceChildren(...buttons);
  }

  function selectDay(key) {
    if (key !== activeDay) $('#result').classList.remove('quiet');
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
    const has = result.budgetVnd > 0;
    $('#budget-box').classList.toggle('over', result.overBudget);
    $('#r-total').textContent = money(result.totalCostVnd);
    $('#r-budget').textContent = has ? '/ ' + money(result.budgetVnd) : '';
    const badge = $('#r-remaining');
    badge.hidden = !has;
    badge.className = 'pill ' + (result.overBudget ? 'pill-bad' : 'pill-ok');
    badge.replaceChildren(icon(result.overBudget ? 'alert' : 'check'), el('span', {
      text: result.overBudget ? 'Vượt ' + money(result.overByVnd) : 'Còn dư ' + money(result.budgetVnd - result.totalCostVnd)
    }));
    const pct = has ? Math.round((result.totalCostVnd / result.budgetVnd) * 100) : 0;
    $('#meter').hidden = !has;
    $('#meter').setAttribute('aria-label', 'Đã dùng ' + pct + '% ngân sách');
    $('#meter-fill').style.width = Math.min(100, pct) + '%';
    $('#meter-text').textContent = has ? 'Đã dùng ' + pct + '% ngân sách' : '';

    const max = Math.max(1, ...days.map((d) => d.dayCostVnd));
    $('#day-bars').replaceChildren(...days.map((d) => {
      const fill = el('span');
      fill.style.width = Math.round((d.dayCostVnd / max) * 100) + '%';
      return el('li', null, [
        el('span', { text: 'Ngày ' + d.day }),
        el('span', { className: 'bar-track' }, [fill]),
        el('span', { text: money(d.dayCostVnd) })
      ]);
    }));
    $('#day-bars').hidden = days.length < 2;
  }

  function render(result, opts) {
    clearBackButton();
    current = result;
    const it = result.itinerary;
    const keepTab = opts && opts.keepTab && (activeDay === 'all' || it.days.some((d) => d.day === activeDay));
    if (!keepTab) activeDay = it.days[0].day;

    const stops = it.days.reduce((n, d) => n + d.items.length, 0);
    const title = [it.destination, it.days.length + ' ngày'];
    if (people > 0) title.push(people + ' người');
    $('#r-destination').textContent = title.join(' · ');
    $('#r-tag').textContent = tag || stops + ' hoạt động';
    $('#r-total-line').textContent = 'Tổng ước tính: ' + money(result.totalCostVnd) +
      (result.budgetVnd > 0 ? ' / Ngân sách: ' + money(result.budgetVnd) : '');
    $('#r-summary').textContent = it.summary;
    $('#r-cover').src = coverFor(it.destination);

    // Cảnh báo vượt ngân sách được viết lại theo số hiện tại (có thể đã sửa giá)
    const warnings = result.warnings.filter((w) => !/vượt ngân sách/i.test(w)).map((w) => el('li', { text: w }));
    if (result.overBudget) {
      warnings.push(el('li', { className: 'bad', text: 'Chi phí ước tính vượt ngân sách ' + money(result.overByVnd) + '. Bạn có thể nhờ AI giảm chi phí ở ô chỉnh sửa.' }));
    }
    $('#r-warnings').replaceChildren(...warnings);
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
      setView('plan', true);
      window.scrollTo(0, 0);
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
    const bud = parseMoney($('#budget').value);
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
    const trip = body;
    aborter = new AbortController();
    setBusy(true);
    startLoading('Đang lập lịch trình cho ' + body.destination + '…');
    try {
      const result = await post('/api/itinerary', trip, aborter.signal);
      // Chỉ đổi thông tin chuyến đang xem khi đã tạo thành công
      budget = trip.budgetVnd;
      people = trip.people;
      tag = trip.interests;
      render(result);
      window.dispatchEvent(new Event('wayly:celebrate'));
    } catch (err) {
      if (err && err.aborted) { restoreAfterCancel(); } else { showError(err, false); }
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
      $('#instruction').dispatchEvent(new Event('wayly:sync'));
      render(result, { keepTab: true });
      toast('Đã áp dụng chỉnh sửa');
    } catch (err) {
      if (err && err.aborted) { restoreAfterCancel(); } else { showError(err, true); }   // giữ lịch trình cũ để thử lại
    } finally {
      stopLoading();
      setBusy(false);
    }
  });

  $$('#chips .chip').forEach((chip) => {
    chip.addEventListener('click', () => {
      const box = $('#instruction');
      box.value = chip.textContent;
      box.dispatchEvent(new Event('wayly:sync'));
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
    const v = parseMoney(budgetInput.value);
    const d = parseInt($('#days').value, 10);
    const p = parseInt($('#people').value, 10);
    $('#budget-hint').textContent = v > 0 && d > 0 && p > 0 ? 'Khoảng ' + money(v / p / d) + ' / người / ngày' : '';
    $$('#budget-presets .chip').forEach((c) => c.classList.toggle('active', Number(c.dataset.v) === v));
  }

  // Thẻ "Tóm tắt chuyến đi" và trạng thái thẻ ảnh sở thích
  function updateSummary() {
    updateBudgetUi();
    const chosen = interestsFromChips();
    const typed = $('#interests').value.trim();
    if (typed) chosen.push(typed);
    const v = parseMoney(budgetInput.value);
    $('#sum-dest').textContent = $('#destination').value.trim() || 'Chưa chọn';
    $('#sum-time').textContent = ($('#days').value || '–') + ' ngày · ' + ($('#people').value || '–') + ' người';
    $('#sum-budget').textContent = v > 0 ? money(v) : 'Chưa nhập';
    $('#sum-interests').textContent = chosen.join(', ') || 'Chưa chọn';
    const on = interestsFromChips();
    $$('.photo-card').forEach((c) => c.setAttribute('aria-pressed', on.includes(c.dataset.add) ? 'true' : 'false'));
  }
  budgetInput.addEventListener('input', () => formatMoneyInput(budgetInput));
  ['input', 'change'].forEach((evt) => $('#trip-form').addEventListener(evt, updateSummary));
  $$('#budget-presets .chip').forEach((c) => c.addEventListener('click', () => {
    budgetInput.value = num(c.dataset.v);
    setError('budget', '');
    updateSummary();
  }));

  // Chip sở thích: bật/tắt và ghép vào ô sở thích khi gửi
  function interestsFromChips() {
    return $$('#interest-chips .chip[aria-pressed=true]').map((c) => c.textContent);
  }
  function toggleInterest(chip) {
    chip.setAttribute('aria-pressed', chip.getAttribute('aria-pressed') === 'true' ? 'false' : 'true');
    updateSummary();
  }
  $$('#interest-chips .chip').forEach((c) => c.addEventListener('click', () => toggleInterest(c)));
  $$('.photo-card').forEach((card) => card.addEventListener('click', () => {
    const chip = $$('#interest-chips .chip').find((c) => c.textContent === card.dataset.add);
    if (!chip) return;
    toggleInterest(chip);
    toast((chip.getAttribute('aria-pressed') === 'true' ? 'Đã thêm sở thích: ' : 'Đã bỏ sở thích: ') + card.dataset.add);
  }));
  $('#dest-chips').addEventListener('click', updateSummary);
  updateSummary();

  // ---------- lịch trình mẫu (F09) ----------
  async function loadSample(key) {
    try {
      const sampleBudgets = { dalat: 5000000, danang: 8000000, hanoi: 4000000 };
      const result = await request('/api/sample?name=' + encodeURIComponent(key));
      budget = sampleBudgets[key] || 5000000;
      people = 0;
      tag = 'Lịch trình mẫu';
      render(result);
    } catch (err) {
      showError(err, false);
    }
  }
  $$('[data-sample]').forEach((b) => b.addEventListener('click', () => loadSample(b.dataset.sample)));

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
    setView('create', true);
    $('#trip-form').scrollIntoView({ behavior: reduceMotion() ? 'auto' : 'smooth', block: 'start' });
    $('#destination').focus({ preventScroll: true });
  });

  // ---------- tài khoản: lưu lịch trình ----------
  $('#save-btn').addEventListener('click', async () => {
    if (!current) return;
    if (!getToken()) { location.href = '/login.html'; return; } // kết quả vẫn còn trong tab, đăng nhập xong sẽ thấy lại
    const btn = $('#save-btn');
    btn.disabled = true;
    try {
      await api('/api/trips', { method: 'POST', body: { result: current, people: people } });
      toast('Đã lưu vào "Lịch trình của tôi".');
      window.dispatchEvent(new Event('wayly:celebrate'));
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

  // ---------- khởi động ----------
  function route() {
    if (location.hash === '#lich-trinh') setView('plan');
    else if (location.hash === '#samples' || location.hash === '#how') { setView('create'); $(location.hash).scrollIntoView(); }
    else { setView('create'); if (location.hash === '#tao') window.scrollTo(0, 0); }
  }
  window.addEventListener('hashchange', route);
  window.addEventListener('popstate', route);

  const saved = loadSession();
  if (saved) {
    budget = saved.budget || 0;
    people = saved.people || 0;
    tag = saved.tag || '';
    render(saved.result, { silent: true });
  } else if (!isLoading) {
    show('empty');
  }
  route();
})();

// Ô tiền: chỉ giữ chữ số và chèn dấu chấm hàng nghìn
function parseMoney(text) {
  return parseInt(String(text).replace(/\D/g, ''), 10) || 0;
}
function formatMoneyInput(input) {
  const digits = input.value.replace(/\D/g, '').slice(0, 10);
  input.value = digits ? num(Number(digits)) : '';
}
