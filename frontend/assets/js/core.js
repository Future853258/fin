/* =========================================================================
   Fin · core.js
   公共能力：API 封装 / 金额与日期格式化 / 侧栏注入 / 日期区间控件 / Toast
   —— 所有页面共用，避免复制粘贴
   ========================================================================= */
window.Fin = (function () {
  'use strict';

  /* ---------------- 选择器 & 转义 ---------------- */
  const $ = (sel, root = document) => root.querySelector(sel);
  const $$ = (sel, root = document) => Array.from(root.querySelectorAll(sel));

  const ESC_MAP = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' };
  /** 所有来自接口的字符串进 DOM 前都过一遍，防注入（商户名是外部数据） */
  const esc = (v) => String(v ?? '').replace(/[&<>"']/g, (c) => ESC_MAP[c]);

  /* ---------------- 格式化 ---------------- */
  const TYPE_LABEL = { EXPENSE: '支出', INCOME: '收入', TRANSFER: '转账' };

  /** 金额：接口给的是字符串（"20.00"），这里只做展示格式化，不参与运算 */
  function fmtNum(v, digits = 2) {
    const n = Number(v ?? 0);
    if (!Number.isFinite(n)) return (0).toFixed(digits);
    return n.toLocaleString('zh-CN', { minimumFractionDigits: digits, maximumFractionDigits: digits });
  }
  const fmtMoney = (v, digits = 2) => '¥' + fmtNum(v, digits);

  /** 图表轴上的紧凑写法：1.2k / 1.5万 */
  function fmtCompact(v) {
    const n = Number(v ?? 0);
    const a = Math.abs(n);
    if (a >= 10000) return (n / 10000).toFixed(1).replace(/\.0$/, '') + '万';
    if (a >= 1000) return (n / 1000).toFixed(1).replace(/\.0$/, '') + 'k';
    return String(Math.round(n));
  }

  const pad = (n) => String(n).padStart(2, '0');
  const toISO = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
  const dateOnly = (s) => (s || '').slice(0, 10);
  const dateShort = (s) => (s || '').slice(5, 10);              // 11-17
  const dateTimeShort = (s) => (s || '').replace('T', ' ').slice(5, 16); // 11-17 18:06
  const monthLabel = (ym) => `${Number(ym.slice(5, 7))} 月`;     // 2026-11 -> 11 月

  /* ---------------- 分类（W2 尚无分类接口，先与 t_category 种子数据一致） ---------------- */
  const CATEGORIES = [
    { id: 1, name: '餐饮', type: 'EXPENSE' },
    { id: 2, name: '交通', type: 'EXPENSE' },
    { id: 3, name: '购物', type: 'EXPENSE' },
    { id: 4, name: '居住', type: 'EXPENSE' },
    { id: 5, name: '娱乐', type: 'EXPENSE' },
    { id: 6, name: '医疗', type: 'EXPENSE' },
    { id: 7, name: '教育', type: 'EXPENSE' },
    { id: 8, name: '人情', type: 'EXPENSE' },
    { id: 9, name: '其他', type: 'EXPENSE' },
    { id: 10, name: '工资', type: 'INCOME' },
    { id: 11, name: '红包', type: 'INCOME' },
    { id: 12, name: '转账收款', type: 'INCOME' },
    { id: 13, name: '其他收入', type: 'INCOME' }
  ];
  const categoryById = (id) => CATEGORIES.find((c) => c.id === Number(id)) || null;

  /* ---------------- API ---------------- */
  class ApiError extends Error {
    constructor(code, msg) { super(msg || '请求失败'); this.code = code; }
  }

  function buildUrl(path, params) {
    const url = new URL(path, location.origin);
    if (params) {
      Object.entries(params).forEach(([k, v]) => {
        if (v !== undefined && v !== null && v !== '') url.searchParams.set(k, v);
      });
    }
    return url.toString();
  }

  async function request(method, path, { params, body } = {}) {
    let res;
    try {
      res = await fetch(buildUrl(path, params), {
        method,
        headers: body ? { 'Content-Type': 'application/json' } : undefined,
        body: body ? JSON.stringify(body) : undefined
      });
    } catch (e) {
      throw new ApiError(-1, '无法连接后端服务（8080），请确认 Spring Boot 已启动');
    }
    let json;
    try { json = await res.json(); }
    catch { throw new ApiError(-2, `服务返回了非 JSON 内容（HTTP ${res.status}）`); }
    if (json.code !== 0) throw new ApiError(json.code, json.msg || '请求失败');
    return json.data;
  }

  const api = {
    get: (path, params) => request('GET', path, { params }),
    put: (path, body) => request('PUT', path, { body }),
    post: (path, body) => request('POST', path, { body }),
    del: (path) => request('DELETE', path)
  };

  /**
   * 上传账单（用 XHR 而不是 fetch：fetch 拿不到上传进度）
   * 键名必须是 file，和后端 @RequestParam("file") 对齐
   */
  function uploadBill(file, onProgress) {
    return new Promise((resolve, reject) => {
      const xhr = new XMLHttpRequest();
      xhr.open('POST', '/api/bills/import');
      xhr.upload.onprogress = (e) => {
        if (e.lengthComputable && onProgress) onProgress(Math.round((e.loaded / e.total) * 100));
      };
      xhr.onload = () => {
        let json;
        try { json = JSON.parse(xhr.responseText); }
        catch { return reject(new ApiError(-2, `服务返回了非 JSON 内容（HTTP ${xhr.status}）`)); }
        if (json.code !== 0) return reject(new ApiError(json.code, json.msg || '导入失败'));
        resolve(json.data);
      };
      xhr.onerror = () => reject(new ApiError(-1, '上传中断，请检查后端是否在运行'));
      const fd = new FormData();
      fd.append('file', file);
      xhr.send(fd);
    });
  }

  /**
   * 拉全量明细（趋势/商户榜这类需要客户端聚合）
   * 后端 size 上限 100，按页拉；maxPages 兜底防止未来数据量大时打爆浏览器
   */
  async function fetchAllBills({ maxPages = 6, pageSize = 100 } = {}) {
    const rows = [];
    let total = 0;
    for (let page = 1; page <= maxPages; page++) {
      const data = await api.get('/api/bills', { page, size: pageSize });
      total = data.total;
      rows.push(...data.rows);
      if (rows.length >= total) break;
    }
    return { rows, total, truncated: rows.length < total };
  }

  /* ---------------- Toast ---------------- */
  const TOAST_ICON = {
    ok: '<svg viewBox="0 0 24 24"><path d="M20 6 9 17l-5-5"/></svg>',
    err: '<svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><path d="M12 8v4M12 16h.01"/></svg>',
    info: '<svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><path d="M12 16v-4M12 8h.01"/></svg>'
  };

  function toast(msg, type = 'info', ms = 3200) {
    let box = $('.toasts');
    if (!box) {
      box = document.createElement('div');
      box.className = 'toasts';
      document.body.appendChild(box);
    }
    const el = document.createElement('div');
    el.className = `toast is-${type}`;
    el.innerHTML = `${TOAST_ICON[type] || TOAST_ICON.info}<div>${esc(msg)}</div>`;
    box.appendChild(el);
    setTimeout(() => {
      el.classList.add('is-out');
      setTimeout(() => el.remove(), 200);
    }, ms);
  }

  /* ---------------- 顶部加载条 ---------------- */
  function busy(on) {
    let bar = $('.page-loading');
    if (!bar) {
      bar = document.createElement('div');
      bar.className = 'page-loading';
      document.body.appendChild(bar);
    }
    bar.classList.toggle('is-on', !!on);
  }

  /* ---------------- 侧栏 ---------------- */
  const ICON = {
    overview: '<svg viewBox="0 0 24 24"><rect x="3" y="3" width="7" height="9" rx="1.6"/><rect x="14" y="3" width="7" height="5" rx="1.6"/><rect x="14" y="12" width="7" height="9" rx="1.6"/><rect x="3" y="16" width="7" height="5" rx="1.6"/></svg>',
    bills: '<svg viewBox="0 0 24 24"><path d="M5 3.5h14v17l-2.8-1.8L13.4 20.5 11 18.7 8.6 20.5 5.8 18.7 5 19.4z"/><path d="M9 8h6M9 12h6"/></svg>',
    stats: '<svg viewBox="0 0 24 24"><path d="M4 20V10M10 20V4M16 20v-7M22 20H2"/></svg>',
    trend: '<svg viewBox="0 0 24 24"><path d="M3 17.5 9 11l4 4 8-8"/><path d="M15 7h6v6"/></svg>',
    import: '<svg viewBox="0 0 24 24"><path d="M12 3v11"/><path d="m7.5 9.5 4.5 4.5 4.5-4.5"/><path d="M4 17v2.5A1.5 1.5 0 0 0 5.5 21h13a1.5 1.5 0 0 0 1.5-1.5V17"/></svg>',
    agent: '<svg viewBox="0 0 24 24"><path d="M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8z"/><path d="M19 16l.8 2.2L22 19l-2.2.8L19 22l-.8-2.2L16 19l2.2-.8z"/></svg>'
  };

  const NAV = [
    { label: '概览', items: [{ id: 'index', label: '总览', href: 'index.html', icon: 'overview' }] },
    {
      label: '数据', items: [
        { id: 'bills', label: '账单明细', href: 'bills.html', icon: 'bills' },
        { id: 'import', label: '导入账单', href: 'import.html', icon: 'import' }
      ]
    },
    {
      label: '分析', items: [
        { id: 'stats', label: '分类分析', href: 'stats.html', icon: 'stats' },
        { id: 'trend', label: '收支趋势', href: 'trend.html', icon: 'trend' }
      ]
    },
    {
      label: 'AI',
      items: [
        { id: 'agent', label: 'AI 助手', href: 'agent.html', icon: 'agent' }
      ]
    }
  ];

  function renderSidebar(active) {
    const host = $('#sidebar');
    if (!host) return;

    const groups = NAV.map((g) => `
      <div class="nav-group">
        <div class="nav-label">${g.label}</div>
        ${g.items.map((it) => `
          <a class="nav-item ${it.id === active ? 'is-active' : ''}" href="${it.href}"
             ${it.id === active ? 'aria-current="page"' : ''}>
            ${ICON[it.icon]}<span>${it.label}</span>
          </a>`).join('')}
      </div>`).join('');

    host.innerHTML = `
      <a class="brand" href="index.html" aria-label="Fin 个人财务数据平台">
        <span class="brand-mark">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <path d="M5 19V9M12 19V5M19 19v-6"/>
          </svg>
        </span>
        <span class="brand-text">
          <span class="brand-name">Fin</span>
          <span class="brand-sub">个人财务数据平台</span>
        </span>
      </a>
      <nav class="nav" aria-label="主导航">${groups}</nav>
      <div class="sidebar-foot">
        <div class="status" id="svc-status" title="正在检测后端…">
          <span class="status-dot"></span>
          <span class="status-text">正在检测后端…</span>
        </div>
        <div class="user-chip">
          <span class="avatar">U1</span>
          <span class="user-meta">
            <span class="user-name">本地账户</span>
            <span class="user-sub">user_id = 1</span>
          </span>
        </div>
      </div>`;
  }

  /** 后端健康检查：顺手把总笔数显示在侧栏 */
  async function pingService() {
    const el = $('#svc-status');
    if (!el) return;
    try {
      const s = await api.get('/api/stats/monthly');
      const n = s.incomeCount + s.expenseCount + s.transferCount;
      el.classList.remove('is-err');
      el.classList.add('is-ok');
      el.title = `后端正常 · 共 ${n} 笔在库`;
      $('.status-text', el).textContent = `已连接 · ${n} 笔`;
    } catch (e) {
      el.classList.remove('is-ok');
      el.classList.add('is-err');
      el.title = e.message;
      $('.status-text', el).textContent = e.code === -1 ? '后端未连接' : '接口异常';
    }
  }

  /* ---------------- 日期区间控件 ---------------- */
  const DAY = 86400000;
  function presetRange(key) {
    const now = new Date();
    const firstThis = new Date(now.getFullYear(), now.getMonth(), 1);
    if (key === 'thisMonth') {
      return { start: toISO(firstThis), end: toISO(new Date(now.getFullYear(), now.getMonth() + 1, 0)) };
    }
    if (key === 'lastMonth') {
      const s = new Date(now.getFullYear(), now.getMonth() - 1, 1);
      const e = new Date(now.getFullYear(), now.getMonth(), 0);
      return { start: toISO(s), end: toISO(e) };
    }
    if (key === 'd90') {
      return { start: toISO(new Date(now.getTime() - 89 * DAY)), end: toISO(now) };
    }
    return { start: null, end: null }; // all
  }

  /**
   * 把一段 HTML（含 .rangebar 结构）挂上交互
   * @param {HTMLElement} root
   * @param {(range:{start:string|null,end:string|null}) => void} onChange
   * @param {{start:string|null,end:string|null}} [initial] 支持 URL 深链：?startDate=&endDate=
   */
  function initRange(root, onChange, initial) {
    if (!root) return;
    const pills = $$('.pill', root);
    const startEl = $('[data-start]', root);
    const endEl = $('[data-end]', root);
    let timer = null;

    function syncInputs(range) {
      if (startEl) startEl.value = range.start || '';
      if (endEl) endEl.value = range.end || '';
    }
    function emit() {
      let start = startEl && startEl.value ? startEl.value : null;
      let end = endEl && endEl.value ? endEl.value : null;
      if (start && end && start > end) [start, end] = [end, start];
      onChange({ start, end });
    }
    function activate(preset) {
      pills.forEach((p) => p.classList.toggle('is-active', p.dataset.preset === preset));
    }
    /** 自定义日期默认收起，点「自定义」才展开——顶栏少两个原生控件，干净很多 */
    function setCustom(on) {
      root.classList.toggle('is-custom', on);
      const cp = pills.find((p) => p.dataset.preset === 'custom');
      if (cp) cp.classList.toggle('is-active', on);
    }

    pills.forEach((p) => {
      p.addEventListener('click', () => {
        const key = p.dataset.preset;
        if (key === 'custom') {
          setCustom(true);
          activate('custom');
          if (startEl) startEl.focus();
          return;
        }
        setCustom(false);
        const range = presetRange(key);
        activate(key);
        syncInputs(range);
        onChange({ ...range });
      });
    });

    [startEl, endEl].forEach((el) => {
      if (!el) return;
      el.addEventListener('change', () => {
        setCustom(true);
        activate('custom');
        clearTimeout(timer);
        timer = setTimeout(emit, 220);
      });
    });

    // 默认「全部」；
    // 带 ?startDate=&endDate= 进来时用深链区间
    if (initial && (initial.start || initial.end)) {
      syncInputs(initial);
      setCustom(true);
      activate('custom');
    } else {
      activate('all');
      syncInputs(presetRange('all'));
      setCustom(false);
    }

    return {
      get() {
        const start = startEl && startEl.value ? startEl.value : null;
        const end = endEl && endEl.value ? endEl.value : null;
        return { start, end };
      }
    };
  }

  /* ---------------- 小工具 ---------------- */
  function empty(el, { title, sub, actionLabel, actionHref }) {
    el.innerHTML = `
      <div class="empty">
        <div class="empty-art">
          <svg viewBox="0 0 24 24"><path d="M4 7.5A1.5 1.5 0 0 1 5.5 6h13A1.5 1.5 0 0 1 20 7.5v9A1.5 1.5 0 0 1 18.5 18h-13A1.5 1.5 0 0 1 4 16.5z"/><path d="M8 12h8"/></svg>
        </div>
        <div class="empty-title">${esc(title)}</div>
        ${sub ? `<div class="empty-sub">${esc(sub)}</div>` : ''}
        ${actionLabel ? `<a class="btn btn-sm" href="${esc(actionHref)}">${esc(actionLabel)}</a>` : ''}
      </div>`;
  }

  const debounce = (fn, ms = 260) => {
    let t;
    return (...args) => { clearTimeout(t); t = setTimeout(() => fn(...args), ms); };
  };

  function mount(activeId) {
    renderSidebar(activeId);
    pingService();
    const btn = $('[data-refresh]');
    if (btn) btn.addEventListener('click', () => window.Fin.refresh && window.Fin.refresh());
  }

  return {
    $, $$, esc, fmtNum, fmtMoney, fmtCompact, dateOnly, dateShort, dateTimeShort, monthLabel,
    TYPE_LABEL, CATEGORIES, categoryById,
    api, uploadBill, fetchAllBills, ApiError,
    toast, busy, initRange, presetRange, empty, debounce, mount, pingService, toISO
  };
})();
