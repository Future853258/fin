/* =========================================================================
   Fin · stats.js —— 分类分析页
   一个接口（/api/stats/category）撑起四块：指标、环形、排行、明细表
   ========================================================================= */
(function () {
  'use strict';
  const { $, esc, api, fmtMoney, fmtNum, toast, busy, initRange } = window.Fin;

  Fin.mount('stats');

  let type = 'EXPENSE';
  let current = { start: null, end: null };

  const rangeText = (r) => (r.start || r.end ? `${r.start || '…'} ~ ${r.end || '…'}` : '全部时间');
  const catColor = (id) => {
    const n = Number(id);
    if (!n) return '#B9B5AA';
    return window.Charts.PALETTE[(n - 1) % window.Charts.PALETTE.length];
  };

  function renderTiles(items, total, count) {
    $('#t1-label').textContent = type === 'EXPENSE' ? '合计支出' : '合计收入';
    $('#t1').textContent = fmtMoney(total);
    $('#t2').textContent = fmtNum(count, 0) + ' 笔';
    $('#t3').textContent = items.filter((d) => d.value > 0).length + ' 个';
    $('#t4').textContent = count > 0 ? fmtMoney(total / count) : '—';
  }

  function renderInsight(items, total) {
    const slot = $('#insight-slot');
    if (!items.length || total <= 0) {
      slot.innerHTML = '';
      return;
    }
    const label = type === 'EXPENSE' ? '支出' : '收入';
    const top = items[0];
    const pct = (top.value / total * 100).toFixed(1);
    const second = items[1];
    const none = items.find((d) => d.categoryId === 0);

    let text;
    if (Number(top.categoryId) === 0) {
      text = `这段时间的${label}全部落在「<b>未分类</b>」里，共 <b>${top.count} 笔</b>、<b>${fmtMoney(top.value)}</b>。
              先去账单页逐笔归类，分类占比才有意义。`;
    } else {
      text = `${label}集中在「<b>${esc(top.name)}</b>」，占 <b>${pct}%</b>（${fmtMoney(top.value)} · ${top.count} 笔）`;
      if (second) text += `；其次是「${esc(second.name)}」，占 ${(second.value / total * 100).toFixed(1)}%`;
      text += '。';
      if (none && none.count > 0) {
        text += `另有 <b>${none.count} 笔未分类</b>，占 ${(none.value / total * 100).toFixed(1)}%。`;
      }
    }
    slot.innerHTML = `<div class="insight">
      <svg viewBox="0 0 24 24"><path d="M12 9v4"/><path d="M12 17h.01"/><circle cx="12" cy="12" r="9"/></svg>
      <div>${text}　<a class="link" href="bills.html?type=${type}&categoryId=0">去归类 →</a></div>
    </div>`;
  }

  function renderTable(items, total) {
    const tbody = $('#detail-body');
    if (!items.length) {
      tbody.innerHTML = `<tr><td colspan="4"><div class="empty">
        <div class="empty-title">这个区间没有${type === 'EXPENSE' ? '支出' : '收入'}数据</div>
        <div class="empty-sub">换一个日期区间，或先去导入账单</div>
        <a class="btn btn-sm" href="import.html">去导入账单</a>
      </div></td></tr>`;
      return;
    }
    const tone = type === 'EXPENSE' ? 'is-expense' : 'is-income';
    tbody.innerHTML = items.map((d) => {
      const pct = total > 0 ? (d.value / total) * 100 : 0;
      return `<tr>
        <td>
          <span class="cat-chip ${Number(d.categoryId) === 0 ? 'is-none' : ''}">
            <span class="dot" style="background:${catColor(d.categoryId)}"></span>${esc(d.name)}
          </span>
        </td>
        <td class="td-right"><span class="amount ${tone}">${fmtMoney(d.value)}</span></td>
        <td class="td-right num" style="color:var(--ink-2)">${d.count}</td>
        <td>
          <div class="pct-cell">
            <span class="num">${pct.toFixed(1)}%</span>
            <span class="bar-track"><span class="bar-fill ${tone}" style="width:${Math.max(pct, 0.6).toFixed(1)}%"></span></span>
          </div>
        </td>
      </tr>`;
    }).join('');
  }

  async function load(range) {
    current = range || current;
    busy(true);
    try {
      const data = await api.get('/api/stats/category', {
        startDate: current.start, endDate: current.end, type
      });
      const items = (data || []).map((d) => ({
        categoryId: Number(d.categoryId),
        name: d.categoryName,
        value: Number(d.amount),
        count: Number(d.count)
      })).sort((a, b) => b.value - a.value);

      const total = items.reduce((a, d) => a + d.value, 0);
      const count = items.reduce((a, d) => a + d.count, 0);

      $('#donut-sub').textContent = `${rangeText(current)} · 共 ${count} 笔`;
      $('#detail-sub').textContent = `${rangeText(current)} · ${items.length} 个分类 · 占比由金额计算`;

      renderTiles(items, total, count);
      renderInsight(items, total);
      renderTable(items, total);

      window.Charts.donut($('#donut-slot'), items.map((d) => ({
        name: d.name, value: d.value, categoryId: d.categoryId
      })), { centerLabel: type === 'EXPENSE' ? '总支出' : '总收入', emptyText: '这个区间没有数据' });

      window.Charts.bars($('#bars-slot'), items.map((d) => ({
        name: d.name, value: d.value, count: d.count
      })), { tone: type === 'EXPENSE' ? 'is-expense' : 'is-income', limit: 8 });

      const hint = $('#bars-hint');
      if (hint) {
        hint.textContent = items.length === 0
          ? ''
          : items.length < 4
            ? '分类还很少 —— W3 的关键词规则上线后，这里会按商户自动归类，条数会多起来。'
            : `共 ${items.length} 个分类，仅展示金额最高的 8 个。`;
      }
    } catch (err) {
      $('#detail-body').innerHTML = `<tr><td colspan="4"><div class="empty">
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

  document.querySelectorAll('#type-switch button').forEach((b) => {
    b.addEventListener('click', () => {
      if (b.classList.contains('is-active')) return;
      document.querySelectorAll('#type-switch button').forEach((x) => x.classList.remove('is-active'));
      b.classList.add('is-active');
      type = b.dataset.value;
      // 「处理未分类」链接跟着类型走（页面上可能不止一个）
      document.querySelectorAll('a[href*="categoryId=0"]').forEach((a) => {
        a.href = `bills.html?type=${type}&categoryId=0`;
      });
      load(current);
    });
  });

  Fin.refresh = () => { load(current); toast('已刷新', 'ok', 1200); };

  const qs = new URLSearchParams(location.search);
  const initial = { start: qs.get('startDate') || null, end: qs.get('endDate') || null };
  initRange($('[data-range]'), (range) => load(range), initial);
  load(initial);
})();
