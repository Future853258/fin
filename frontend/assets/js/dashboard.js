/* =========================================================================
   Fin · dashboard.js —— 总览页
   只做三件事：拉一个月度总览、一个分类占比、一页最近交易，然后渲染
   ========================================================================= */
(function () {
  'use strict';
  const { $, esc, api, fmtNum, fmtMoney, TYPE_LABEL, toast, busy, initRange, empty } = window.Fin;

  Fin.mount('index');

  const rangeBar = $('[data-range]');
  let current = { start: null, end: null };
  let lastCategory = [];

  const rangeParams = (r) => ({ startDate: r.start, endDate: r.end });

  function setKpi(id, value) {
    const el = $('#' + id);
    if (!el) return;
    el.innerHTML = `<span class="cur">¥</span>${fmtNum(value)}`;
  }

  function renderRecent(rows) {
    const slot = $('#recent-slot');
    if (!rows.length) {
      empty(slot, {
        title: '还没有交易记录',
        sub: '导入一份微信账单，这里就会显示最近的收支',
        actionLabel: '去导入账单',
        actionHref: 'import.html'
      });
      return;
    }
    slot.innerHTML = `<div class="list">${rows.map((r) => {
      const cls = 'is-' + String(r.type || '').toLowerCase();
      const cat = r.categoryId ? esc(r.categoryName) : '未分类';
      const t = String(r.txnTime || '');
      return `<a class="list-row" href="bills.html?id=${encodeURIComponent(r.id)}" title="查看详情">
        <span class="list-date"><b>${esc(t.slice(5, 10))}</b>${esc(t.slice(11, 16))}</span>
        <span class="list-main">
          <span class="cell-main" style="display:block;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">${esc(r.merchant || '—')}</span>
          <span class="list-sub">
            <span class="tag tag-${esc(r.type)}" style="height:18px;font-size:10.5px;padding:0 6px">${TYPE_LABEL[r.type] || r.type}</span>
            <span>${cat}</span>
          </span>
        </span>
        <span class="list-amount amount ${cls}">${r.type === 'EXPENSE' ? '−' : r.type === 'INCOME' ? '+' : ''}${fmtMoney(r.amount)}</span>
      </a>`;
    }).join('')}</div>`;
  }

  function renderInsight(m, cat) {
    const slot = $('#insight-slot');
    const none = (cat || []).find((c) => Number(c.categoryId) === 0);
    const total = (cat || []).reduce((a, c) => a + Number(c.amount), 0);
    if (none && Number(none.count) > 0 && total > 0) {
      const pct = ((Number(none.amount) / total) * 100).toFixed(0);
      slot.innerHTML = `<div class="insight">
        <svg viewBox="0 0 24 24"><path d="M12 9v4"/><path d="M12 17h.01"/><circle cx="12" cy="12" r="9"/></svg>
        <div>
          有 <b>${Number(none.count)} 笔</b> 支出还没分类，合计 <b>${fmtMoney(none.amount)}</b>，
          占支出的 <b>${pct}%</b>。归好类之后，分类占比才真正有意义。
          <a class="link" href="bills.html?type=EXPENSE&categoryId=0">去逐笔归类 →</a>
        </div>
      </div>`;
    } else {
      slot.innerHTML = '';
    }
  }

  function renderError(err) {
    const grid = $('#content-grid');
    grid.style.display = 'none';
    $('#empty-slot').innerHTML = `<div class="card"><div class="empty">
      <div class="empty-art">
        <svg viewBox="0 0 24 24"><path d="M12 8v5"/><path d="M12 16h.01"/><path d="M10.3 3.9 2.7 17a2 2 0 0 0 1.7 3h15.2a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0Z"/></svg>
      </div>
      <div class="empty-title">数据加载失败</div>
      <div class="empty-sub">${esc(err.message)}</div>
      <button class="btn btn-sm" onclick="location.reload()">重新加载</button>
    </div></div>`;
  }

  async function load(range) {
    current = range;
    busy(true);
    try {
      const [m, cat, page] = await Promise.all([
        api.get('/api/stats/monthly', rangeParams(range)),
        api.get('/api/stats/category', { ...rangeParams(range), type: 'EXPENSE' }),
        api.get('/api/bills', { page: 1, size: 6, ...rangeParams(range) })
      ]);

      lastCategory = cat || [];
      setKpi('kpi-income', m.income);
      setKpi('kpi-expense', m.expense);
      setKpi('kpi-balance', m.balance);
      setKpi('kpi-transfer', m.transferAmount);

      $('#kpi-income-meta').textContent = `${m.incomeCount} 笔收入`;
      $('#kpi-expense-meta').textContent = `${m.expenseCount} 笔支出`;
      $('#kpi-transfer-meta').textContent = `${m.transferCount} 笔 · 不计入收支`;

      const totalCount = m.incomeCount + m.expenseCount + m.transferCount;
      const grid = $('#content-grid');
      const emptySlot = $('#empty-slot');

      if (totalCount === 0) {
        grid.style.display = 'none';
        emptySlot.innerHTML = `<div class="card"><div class="empty">
          <div class="empty-art">
            <svg viewBox="0 0 24 24"><path d="M12 3v11"/><path d="m7.5 9.5 4.5 4.5 4.5-4.5"/><path d="M4 17v2.5A1.5 1.5 0 0 0 5.5 21h13a1.5 1.5 0 0 0 1.5-1.5V17"/></svg>
          </div>
          <div class="empty-title">这个区间还没有账单</div>
          <div class="empty-sub">导入一份微信账单（.xlsx），或者把日期区间切换到「全部」</div>
          <a class="btn btn-sm btn-primary" href="import.html">去导入账单</a>
        </div></div>`;
        $('#insight-slot').innerHTML = '';
        const foot = $('#donut-foot');
        if (foot) foot.innerHTML = '';
        return;
      }

      grid.style.display = '';
      emptySlot.innerHTML = '';

      renderInsight(m, cat);
      renderRecent(page.rows || []);
      window.Charts.donut($('#donut-slot'), (cat || []).map((c) => ({
        name: c.categoryName,
        value: Number(c.amount),
        categoryId: Number(c.categoryId)
      })), { centerLabel: '总支出', emptyText: '这个区间没有支出' });

      // 环形图下方补两个小指标，避免卡片底部大片留白
      const catTotal = (cat || []).reduce((a, c) => a + Number(c.amount), 0);
      const catCount = (cat || []).reduce((a, c) => a + Number(c.count), 0);
      const top = (cat || [])[0];
      const foot = $('#donut-foot');
      if (foot) {
        foot.innerHTML = catTotal > 0 ? `<div style="display:flex;gap:36px">
          <div>
            <div class="kpi-label">支出笔数</div>
            <div style="font-size:17px;font-weight:650;margin-top:3px;font-variant-numeric:tabular-nums">${catCount} 笔</div>
          </div>
          <div>
            <div class="kpi-label">占比最高</div>
            <div style="font-size:17px;font-weight:650;margin-top:3px">
              ${esc(top.categoryName)}
              <span style="font-size:12.5px;color:var(--ink-3);font-weight:500">${(Number(top.amount) / catTotal * 100).toFixed(1)}%</span>
            </div>
          </div>
        </div>` : '';
      }
    } catch (err) {
      renderError(err);
      console.error(err);
    } finally {
      busy(false);
    }
  }

  Fin.refresh = () => { load(current); toast('已刷新', 'ok', 1400); };

  const qs = new URLSearchParams(location.search);
  const initial = { start: qs.get('startDate') || null, end: qs.get('endDate') || null };
  initRange(rangeBar, (range) => load(range), initial);
  load(initial);
})();
