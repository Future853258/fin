/* =========================================================================
   Fin · bills.js —— 账单明细页
   分页 + 7 个筛选条件 + 详情抽屉（改分类 / 备注 / 软删除）
   ========================================================================= */
(function () {
  'use strict';
  const { $, esc, api, fmtMoney, dateOnly, TYPE_LABEL, CATEGORIES, toast, busy, debounce, empty } = window.Fin;

  Fin.mount('bills');

  /* ---------------- 状态 ---------------- */
  const META = { TRANSFER: '转账', EXPENSE: '支出', INCOME: '收入' };
  const state = { page: 1, size: 20, type: '', start: '', end: '', merchant: '', categoryId: '', min: '', max: '' };
  let totalPages = 1;
  let currentBill = null;

  const rememberInput = $('#d-remember');
  const rememberBox = $('#d-remember-box');
  const rememberHint = $('#d-remember-hint');
  const rememberModal = $('#remember-modal');

  const qs = new URLSearchParams(location.search);
  if (qs.get('type')) state.type = qs.get('type');
  if (qs.get('startDate')) state.start = qs.get('startDate');
  if (qs.get('endDate')) state.end = qs.get('endDate');
  if (qs.get('merchant')) state.merchant = qs.get('merchant');
  if (qs.get('categoryId') !== null && qs.get('categoryId') !== '') state.categoryId = qs.get('categoryId');
  const openId = qs.get('id');

  /* ---------------- 分类配色 ---------------- */
  const catColor = (id) => {
    const n = Number(id);
    if (!n) return '#B9B5AA';
    return window.Charts.PALETTE[(n - 1) % window.Charts.PALETTE.length];
  };

  /* ---------------- 渲染 ---------------- */
  function params() {
    return {
      page: state.page,
      size: state.size,
      type: state.type,
      startDate: state.start,
      endDate: state.end,
      merchant: state.merchant,
      categoryId: state.categoryId,
      minAmount: state.min,
      maxAmount: state.max
    };
  }

  function renderRows(rows) {
    const tbody = $('#tbody');
    tbody.innerHTML = rows.map((r) => {
      const cls = 'is-' + String(r.type || '').toLowerCase();
      const sign = r.type === 'EXPENSE' ? '−' : r.type === 'INCOME' ? '+' : '';
      const isNone = !Number(r.categoryId);
      const time = String(r.txnTime || '');
      return `<tr class="is-clickable" data-id="${esc(r.id)}" tabindex="0">
        <td>
          <div class="num">${esc(dateOnly(time))}</div>
          <div class="cell-sub">${esc(time.slice(11, 19))}</div>
        </td>
        <td><span class="tag tag-${esc(r.type)}">${META[r.type] || esc(r.type)}</span></td>
        <td>
          <div class="cell-main">${esc(r.merchant || '—')}</div>
          <div class="cell-sub" title="${esc(r.product || '')}">${esc(r.product || '')}</div>
        </td>
        <td>
          <span class="cat-chip ${isNone ? 'is-none' : ''}">
            <span class="dot" style="background:${catColor(r.categoryId)}"></span>${esc(r.categoryName || '未分类')}
          </span>
        </td>
        <td class="td-right"><span class="amount ${cls}">${sign}${fmtMoney(r.amount)}</span></td>
        <td><span class="cell-sub">${esc(r.status || '—')}</span></td>
        <td style="color:var(--ink-3);text-align:right">›</td>
      </tr>`;
    }).join('');
  }

  function renderEmpty(filtered) {
    $('#tbody').innerHTML = `<tr><td colspan="7">${filtered
      ? `<div class="empty">
           <div class="empty-art"><svg viewBox="0 0 24 24"><circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/></svg></div>
           <div class="empty-title">没有符合条件的账单</div>
           <div class="empty-sub">试试放宽日期区间或清空关键词</div>
           <button class="btn btn-sm" id="empty-reset">重置筛选</button>
         </div>`
      : `<div class="empty">
           <div class="empty-art"><svg viewBox="0 0 24 24"><path d="M5 3.5h14v17l-2.8-1.8L13.4 20.5 11 18.7 8.6 20.5 5.8 18.7 5 19.4z"/><path d="M9 8h6M9 12h6"/></svg></div>
           <div class="empty-title">还没有账单</div>
           <div class="empty-sub">先导入一份微信账单，这里就会出现流水</div>
           <a class="btn btn-sm btn-primary" href="import.html">去导入账单</a>
         </div>`}</td></tr>`;
  }

  function syncControls() {
    document.querySelectorAll('#f-type button').forEach((b) => {
      b.classList.toggle('is-active', b.dataset.value === state.type);
    });
    $('#f-start').value = state.start;
    $('#f-end').value = state.end;
    $('#f-merchant').value = state.merchant;
    $('#f-cat').value = state.categoryId;
    $('#f-min').value = state.min;
    $('#f-max').value = state.max;
    $('#f-size').value = String(state.size);
  }

  async function load() {
    busy(true);
    try {
      const data = await api.get('/api/bills', params());
      const rows = data.rows || [];
      totalPages = Math.max(1, Math.ceil(data.total / state.size));
      if (state.page > totalPages) { state.page = totalPages; return load(); }

      $('#list-summary').textContent = `共 ${data.total} 条`;
      $('#page-info').textContent = `第 ${state.page} / ${totalPages} 页 · 共 ${data.total} 条`;
      $('#table-sub').textContent = `按交易时间倒序 · 点击任意一行查看详情`;
      $('#prev').disabled = state.page <= 1;
      $('#next').disabled = state.page >= totalPages;

      const filtered = !!(state.type || state.start || state.end || state.merchant || state.categoryId || state.min || state.max);
      if (!rows.length) renderEmpty(filtered);
      else renderRows(rows);
    } catch (err) {
      $('#tbody').innerHTML = `<tr><td colspan="7"><div class="empty">
        <div class="empty-art"><svg viewBox="0 0 24 24"><path d="M12 8v5"/><path d="M12 16h.01"/><path d="M10.3 3.9 2.7 17a2 2 0 0 0 1.7 3h15.2a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0Z"/></svg></div>
        <div class="empty-title">加载失败</div>
        <div class="empty-sub">${esc(err.message)}</div>
        <button class="btn btn-sm" onclick="location.reload()">重新加载</button>
      </div></td></tr>`;
      console.error(err);
    } finally {
      busy(false);
    }
  }

  /* ---------------- 抽屉 ---------------- */
  const drawer = $('#drawer');
  const overlay = $('#ov');

  function openDrawer() {
    drawer.classList.add('is-on');
    overlay.classList.add('is-on');
    drawer.setAttribute('aria-hidden', 'false');
  }
  function closeDrawer() {
    closeRememberModal();
    drawer.classList.remove('is-on');
    overlay.classList.remove('is-on');
    drawer.setAttribute('aria-hidden', 'true');
    currentBill = null;
    if (location.search.includes('id=')) {
      const q = new URLSearchParams(location.search);
      q.delete('id');
      history.replaceState(null, '', location.pathname + (q.toString() ? '?' + q : ''));
    }
  }

  function fillCategorySelect(bill) {
    const sel = $('#d-cat');
    const hint = $('#d-cat-hint');
    if (bill.type === 'TRANSFER') {
      sel.innerHTML = '<option value="0">未分类</option>';
      sel.disabled = true;
      hint.textContent = '转账是中性交易，不参与收支统计，因此不需要分类。';
      return;
    }
    const list = CATEGORIES.filter((c) => c.type === bill.type);
    sel.disabled = false;
    sel.innerHTML = '<option value="0">未分类</option>' +
      list.map((c) => `<option value="${c.id}">${esc(c.name)}</option>`).join('');
    sel.value = String(Number(bill.categoryId) || 0);
    hint.textContent = `${TYPE_LABEL[bill.type]}可选 ${list.length} 个分类；保存后会标记为人工分类（MANUAL）。`;
  }

  const categoryName = (id) => {
    const c = CATEGORIES.find((x) => x.id === Number(id));
    return c ? c.name : '未分类';
  };

  /** 和后端 normalizeKeyword 保持一致：去括号、trim、挡掉空/太短/纯数字 */
  function normalizeMerchant(merchant) {
    if (!merchant) return null;
    const s = String(merchant).replace(/[（(].*?[）)]/g, '').trim();
    if (s.length < 2 || s.length > 64) return null;
    if (s === '/' || s === '-' || /^\d+$/.test(s)) return null;
    return s;
  }

  function updateRememberHint() {
    if (!currentBill) return;

    const catId = Number($('#d-cat').value);
    const keyword = normalizeMerchant(currentBill.merchant);

    let disabled = false;
    let hint = '勾选后，同一商户以后的账单会自动分到当前分类。';

    if (currentBill.type === 'TRANSFER') {
      disabled = true;
      hint = '转账是中性交易，不参与分类，不能记住商户。';
    } else if (!catId) {
      disabled = true;
      hint = '先选择一个分类，才能记住商户。';
    } else if (!keyword) {
      disabled = true;
      hint = '该商户名不适合作为关键词（为空、太短或纯数字）。';
    } else if (rememberInput.checked) {
      hint = `将记住：${keyword} → ${categoryName(catId)}`;
    }

    rememberInput.disabled = disabled;
    rememberBox.classList.toggle('is-disabled', disabled);
    if (disabled) rememberInput.checked = false;
    rememberHint.textContent = hint;
  }

  function openRememberModal() {
    if (!currentBill) return;
    const catId = Number($('#d-cat').value);
    const keyword = normalizeMerchant(currentBill.merchant);

    $('#m-merchant').textContent = keyword || currentBill.merchant || '—';
    $('#m-category').textContent = catId > 0 ? categoryName(catId) : '未选择';
    rememberModal.hidden = false;
    document.body.classList.add('modal-open');
  }

  function closeRememberModal() {
    if (rememberModal.hidden) return;
    rememberModal.hidden = true;
    document.body.classList.remove('modal-open');
  }

  async function showBill(id) {
    openDrawer();
    $('#d-amount').textContent = '加载中…';
    try {
      const bill = await api.get('/api/bills/' + encodeURIComponent(id));
      currentBill = bill;
      const sign = bill.type === 'EXPENSE' ? '−' : bill.type === 'INCOME' ? '+' : '';
      const cls = 'is-' + String(bill.type || '').toLowerCase();
      $('#d-amount').innerHTML = `<span class="amount ${cls}">${sign}${fmtMoney(bill.amount)}</span>`;
      $('#d-merchant').textContent = bill.merchant || '—';
      $('#d-time').textContent = bill.txnTime || '—';
      $('#d-type').innerHTML = `<span class="tag tag-${esc(bill.type)}">${META[bill.type] || esc(bill.type)}</span>`;
      $('#d-pay').textContent = bill.paymentMethod || '—';
      $('#d-status').textContent = bill.status || '—';
      $('#d-product').textContent = bill.product || '—';
      $('#d-no').textContent = bill.txnNo || '—';
      $('#d-remark').value = bill.remark || '';
      rememberInput.checked = false;
      fillCategorySelect(bill);
      updateRememberHint();
    } catch (err) {
      toast(err.message, 'err');
      closeDrawer();
    }
  }

  async function saveBill() {
    if (!currentBill) return;
    const btn = $('#d-save');
    btn.disabled = true;
    try {
      const catId = Number($('#d-cat').value);
      const remember = !rememberInput.disabled && rememberInput.checked && catId > 0;
      const body = {};
      if (currentBill.type !== 'TRANSFER') body.categoryId = catId;
      body.remark = $('#d-remark').value;
      body.remember = remember;
      await api.put('/api/bills/' + currentBill.id, body);
      const merchant = normalizeMerchant(currentBill.merchant) || currentBill.merchant;
      toast(remember ? `已保存，并记住商户：${merchant}` : '已保存', 'ok', remember ? 2600 : 1600);
      closeDrawer();
      load();
    } catch (err) {
      toast(err.message, 'err');
    } finally {
      btn.disabled = false;
    }
  }

  async function deleteBill() {
    if (!currentBill) return;
    const ok = confirm(`删除这笔账单？\n\n${currentBill.merchant || ''} ${fmtMoney(currentBill.amount)}\n\n软删除，统计会同步减少。`);
    if (!ok) return;
    try {
      await api.del('/api/bills/' + currentBill.id);
      toast('已删除（软删除）', 'ok', 1800);
      closeDrawer();
      load();
    } catch (err) {
      toast(err.message, 'err');
    }
  }

  /* ---------------- 事件 ---------------- */
  $('#tbody').addEventListener('click', (e) => {
    if (e.target.closest('#empty-reset')) { resetFilters(); return; }
    const tr = e.target.closest('tr[data-id]');
    if (tr) showBill(tr.dataset.id);
  });

  document.querySelectorAll('#f-type button').forEach((b) => {
    b.addEventListener('click', () => {
      state.type = b.dataset.value;
      state.page = 1;
      syncControls();
      load();
    });
  });

  $('#f-start').addEventListener('change', () => { state.start = $('#f-start').value; state.page = 1; load(); });
  $('#f-end').addEventListener('change', () => { state.end = $('#f-end').value; state.page = 1; load(); });
  $('#f-cat').addEventListener('change', () => { state.categoryId = $('#f-cat').value; state.page = 1; load(); });
  $('#f-merchant').addEventListener('input', debounce(() => {
    state.merchant = $('#f-merchant').value.trim();
    state.page = 1;
    load();
  }, 320));
  ['#f-min', '#f-max'].forEach((sel) => {
    $(sel).addEventListener('change', () => {
      state.min = $('#f-min').value.trim();
      state.max = $('#f-max').value.trim();
      state.page = 1;
      load();
    });
  });

  $('#f-size').addEventListener('change', () => { state.size = Number($('#f-size').value); state.page = 1; load(); });

  $('#prev').addEventListener('click', () => { if (state.page > 1) { state.page--; load(); } });
  $('#next').addEventListener('click', () => { if (state.page < totalPages) { state.page++; load(); } });

  $('#f-reset').addEventListener('click', resetFilters);

  function resetFilters() {
    Object.assign(state, { page: 1, type: '', start: '', end: '', merchant: '', categoryId: '', min: '', max: '' });
    syncControls();
    load();
  }

  $('#d-close').addEventListener('click', closeDrawer);
  overlay.addEventListener('click', closeDrawer);
  $('#d-save').addEventListener('click', saveBill);
  $('#d-del').addEventListener('click', deleteBill);

  rememberInput.addEventListener('change', updateRememberHint);
  $('#d-cat').addEventListener('change', updateRememberHint);
  $('#d-remember-help').addEventListener('click', openRememberModal);
  $('#remember-modal-close').addEventListener('click', closeRememberModal);
  $('#remember-modal-ok').addEventListener('click', closeRememberModal);
  rememberModal.addEventListener('click', (e) => {
    if (e.target === rememberModal) closeRememberModal();
  });

  document.addEventListener('keydown', (e) => {
    if (e.key !== 'Escape') return;
    if (!rememberModal.hidden) {
      closeRememberModal();
      return;
    }
    if (drawer.classList.contains('is-on')) closeDrawer();
  });

  Fin.refresh = () => { load(); toast('已刷新', 'ok', 1200); };

  /* ---------------- 启动 ---------------- */
  syncControls();
  load().then(() => {
    if (openId) showBill(openId);
  });
})();
