/* =========================================================================
   Fin · trend.js —— 收支趋势页
   后端没有 /api/stats/trend，这里用明细（/api/bills）在前端按自然月聚合。
   缺月补 0，保证折线不断——这也是接口文档第 8 节对后端的要求。
   ========================================================================= */
(function () {
  'use strict';
  const { $, esc, api, fmtMoney, fmtNum, toast, busy, empty } = window.Fin;

  Fin.mount('trend');

  let back = 0;           // 0 = 全部（按数据实际跨度）
  let rows = [];
  let truncated = false;

  const pad = (n) => String(n).padStart(2, '0');

  /** 生成窗口内的月份序列（yyyy-MM），最多 36 个 */
  function monthsWindow(backMonths, data) {
    const now = new Date();
    let startY, startM, endY, endM;

    if (backMonths > 0) {
      const d = new Date(now.getFullYear(), now.getMonth() - (backMonths - 1), 1);
      startY = d.getFullYear(); startM = d.getMonth();
      endY = now.getFullYear(); endM = now.getMonth();
    } else {
      const keys = data.map((r) => String(r.txnTime || '').slice(0, 7)).filter(Boolean).sort();
      if (!keys.length) return [];
      const [sy, sm] = keys[0].split('-').map(Number);
      const [ey, em] = keys[keys.length - 1].split('-').map(Number);
      startY = sy; startM = sm - 1; endY = ey; endM = em - 1;
    }

    const out = [];
    let y = startY, m = startM;
    while ((y < endY || (y === endY && m <= endM)) && out.length < 36) {
      out.push(`${y}-${pad(m + 1)}`);
      m++; if (m > 11) { m = 0; y++; }
    }
    return out;
  }

  function aggregate(data) {
    const map = new Map();
    data.forEach((r) => {
      const key = String(r.txnTime || '').slice(0, 7);
      if (!key) return;
      const cur = map.get(key) || { income: 0, expense: 0, count: 0 };
      cur.count += 1;
      if (r.type === 'INCOME') cur.income += Number(r.amount) || 0;
      else if (r.type === 'EXPENSE') cur.expense += Number(r.amount) || 0;
      map.set(key, cur);
    });
    return map;
  }

  function render() {
    const months = monthsWindow(back, rows);
    const map = aggregate(rows);

    if (!months.length) {
      $('#t1').textContent = fmtMoney(0);
      $('#t2').textContent = fmtMoney(0);
      $('#t3').textContent = fmtMoney(0);
      $('#t4').textContent = '—';
      window.Charts.line($('#chart-slot'), { labels: [], series: [] });
      $('#tbody').innerHTML = `<tr><td colspan="5"><div class="empty">
        <div class="empty-art"><svg viewBox="0 0 24 24"><path d="M3 17.5 9 11l4 4 8-8"/><path d="M15 7h6v6"/></svg></div>
        <div class="empty-title">还没有账单</div>
        <div class="empty-sub">导入账单后这里会出现月度收支走势</div>
        <a class="btn btn-sm btn-primary" href="import.html">去导入账单</a>
      </div></td></tr>`;
      $('#tfoot').innerHTML = '';
      $('#insight-slot').innerHTML = '';
      return;
    }

    const inWindow = months.map((k) => map.get(k) || { income: 0, expense: 0, count: 0 });
    const totalIncome = inWindow.reduce((a, m) => a + m.income, 0);
    const totalExpense = inWindow.reduce((a, m) => a + m.expense, 0);
    const totalCount = inWindow.reduce((a, m) => a + m.count, 0);

    $('#t1').textContent = fmtMoney(totalIncome);
    $('#t2').textContent = fmtMoney(totalExpense);
    $('#t3').textContent = fmtMoney(totalIncome - totalExpense);
    $('#t4').textContent = fmtMoney(totalExpense / months.length);

    const first = months[0], last = months[months.length - 1];
    $('#chart-sub').textContent = `${first} ~ ${last} · 共 ${totalCount} 笔（转账计入笔数，不参与金额）`;
    $('#table-sub').textContent = truncated
      ? `仅统计最近 ${rows.length} 条明细（数据量超过单页上限，已截断）`
      : `按月汇总 · 合计 ${totalCount} 笔`;

    /* 折线 */
    window.Charts.line($('#chart-slot'), {
      labels: months.map((m) => `${Number(m.slice(5))} 月`),
      series: [
        { name: '收入', color: '#1B7F5B', values: inWindow.map((m) => m.income) },
        { name: '支出', color: '#C0452D', values: inWindow.map((m) => m.expense) }
      ]
    });

    /* 表格（新月份在上） */
    const order = months.map((k, i) => ({ key: k, ...inWindow[i] })).reverse();
    $('#tbody').innerHTML = order.map((m) => {
      const balance = m.income - m.expense;
      const balCls = balance >= 0 ? 'is-income' : 'is-expense';
      return `<tr>
        <td><span class="cell-main">${m.key}</span></td>
        <td class="td-right"><span class="amount is-income">${fmtMoney(m.income)}</span></td>
        <td class="td-right"><span class="amount is-expense">${fmtMoney(m.expense)}</span></td>
        <td class="td-right"><span class="amount ${balCls}">${balance < 0 ? '−' : ''}${fmtMoney(Math.abs(balance))}</span></td>
        <td class="td-right num" style="color:var(--ink-2)">${m.count}</td>
      </tr>`;
    }).join('');

    $('#tfoot').innerHTML = `<tr>
      <td style="font-weight:650">合计</td>
      <td class="td-right"><span class="amount is-income">${fmtMoney(totalIncome)}</span></td>
      <td class="td-right"><span class="amount is-expense">${fmtMoney(totalExpense)}</span></td>
      <td class="td-right"><span class="amount" style="color:var(--pine)">${fmtMoney(totalIncome - totalExpense)}</span></td>
      <td class="td-right num" style="color:var(--ink-2)">${totalCount}</td>
    </tr>`;

    /* 洞察：支出最高的月份 */
    const peak = inWindow
      .map((m, i) => ({ key: months[i], ...m }))
      .sort((a, b) => b.expense - a.expense)[0];
    $('#insight-slot').innerHTML = `<div class="insight">
      <svg viewBox="0 0 24 24"><path d="M3 17.5 9 11l4 4 8-8"/><path d="M15 7h6v6"/></svg>
      <div>
        跨 <b>${months.length}</b> 个月共 <b>${totalCount}</b> 笔交易，
        支出最高的是 <b>${esc(peak.key)}</b>（${fmtMoney(peak.expense)}），
        月均支出 <b>${fmtMoney(totalExpense / months.length)}</b>；
        这段时间净结余 <b>${fmtMoney(totalIncome - totalExpense)}</b>。
      </div>
    </div>`;
  }

  async function load() {
    busy(true);
    try {
      const res = await window.Fin.fetchAllBills({ maxPages: 6 });
      rows = res.rows;
      truncated = res.truncated;
      render();
    } catch (err) {
      const box = $('#chart-slot');
      empty(box, { title: '加载失败', sub: err.message });
      $('#tbody').innerHTML = `<tr><td colspan="5"><div class="empty">
        <div class="empty-title">加载失败</div>
        <div class="empty-sub">${esc(err.message)}</div>
        <button class="btn btn-sm" onclick="location.reload()">重新加载</button>
      </div></td></tr>`;
      console.error(err);
    } finally {
      busy(false);
    }
  }

  document.querySelectorAll('#span-switch button').forEach((b) => {
    b.addEventListener('click', () => {
      if (b.classList.contains('is-active')) return;
      document.querySelectorAll('#span-switch button').forEach((x) => x.classList.remove('is-active'));
      b.classList.add('is-active');
      back = Number(b.dataset.value);
      if (rows.length) render(); else load();
    });
  });

  Fin.refresh = () => { load(); toast('已刷新', 'ok', 1200); };

  load();
})();
