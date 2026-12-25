/* =========================================================================
   Fin · charts.js
   手写 SVG 图表：环形占比 / 排行条 / 折线面积图（带悬浮提示）
   不引 ECharts：项目要能离线跑，且这几张图用原生 SVG 更轻、每一行都能讲
   ========================================================================= */
window.Charts = (function () {
  'use strict';

  const { esc, fmtMoney, fmtCompact } = window.Fin;

  const PALETTE = [
    '#12433B', '#2E7D6B', '#B08947', '#C0452D', '#7A5A8C',
    '#3E6E9E', '#8A8F4F', '#A9603F', '#5E6672', '#4F7A8C',
    '#C9A227', '#8B5E5E', '#9AA39E'
  ];
  const NONE_COLOR = '#B9B5AA'; // 未分类统一用中性灰

  const colorFor = (item, index) =>
    (item.categoryId === 0 || item.isNone) ? NONE_COLOR : PALETTE[index % PALETTE.length];

  const svgEl = (html) => {
    const wrap = document.createElement('div');
    wrap.innerHTML = html.trim();
    return wrap.firstElementChild;
  };

  /* ============================ 环形占比 ============================ */
  function donut(el, items, { total, centerLabel = '合计', emptyText = '暂无数据' } = {}) {
    if (!el) return;
    const list = items.filter((d) => Number(d.value) > 0);
    const sum = Number(total ?? list.reduce((a, d) => a + Number(d.value), 0));

    if (!list.length || !Number.isFinite(sum) || sum <= 0) {
      el.innerHTML = `<div class="empty" style="padding:28px 8px">
        <div class="empty-title">${esc(emptyText)}</div>
        <div class="empty-sub">换个日期区间，或先去导入账单</div>
      </div>`;
      return;
    }

    const R = 84, C = 2 * Math.PI * R, GAP = 2.4;
    let acc = 0;
    let segs = '';

    list.forEach((d, i) => {
      const ratio = Number(d.value) / sum;
      const len = Math.max(ratio * C - GAP, 0.8);
      const color = colorFor(d, i);
      segs += `<circle class="donut-seg" cx="100" cy="100" r="${R}"
        fill="none" stroke="${color}" stroke-width="22" stroke-linecap="butt"
        stroke-dasharray="0 ${C}" data-len="${len.toFixed(2)}" style="stroke-dashoffset:${(-acc).toFixed(2)}">
        <title>${esc(d.name)} · ${fmtMoney(d.value)}</title>
      </circle>`;
      acc += ratio * C;
    });

    const legend = list.map((d, i) => {
      const pct = (Number(d.value) / sum * 100);
      return `<div class="legend-item">
        <span class="legend-dot" style="background:${colorFor(d, i)}"></span>
        <span class="legend-name" title="${esc(d.name)}">${esc(d.name)}</span>
        <span class="legend-val">${fmtMoney(d.value)}</span>
        <span class="legend-pct">${pct.toFixed(1)}%</span>
      </div>`;
    }).join('');

    el.innerHTML = `
      <div class="donut-wrap">
        <div class="donut">
          <svg viewBox="0 0 200 200" role="img" aria-label="${esc(centerLabel)}分类占比">
            <circle cx="100" cy="100" r="${R}" fill="none" stroke="#F1EFE9" stroke-width="22"/>
            ${segs}
          </svg>
          <div class="donut-center">
            <div class="donut-total">${fmtMoney(sum)}</div>
            <div class="donut-label">${esc(centerLabel)}</div>
          </div>
        </div>
        <div class="legend">${legend}</div>
      </div>`;

    // 进场动画：dasharray 从 0 过渡到目标长度
    requestAnimationFrame(() => {
      el.querySelectorAll('.donut-seg').forEach((c) => {
        const len = c.dataset.len;
        c.style.strokeDasharray = `${len} ${(C - Number(len)).toFixed(2)}`;
      });
    });
  }

  /* ============================ 排行条 ============================ */
  function bars(el, items, { tone = 'is-expense', limit = 8, emptyText = '暂无数据' } = {}) {
    if (!el) return;
    const list = items.filter((d) => Number(d.value) > 0).slice(0, limit);
    if (!list.length) {
      el.innerHTML = `<div class="empty" style="padding:26px 8px"><div class="empty-title">${esc(emptyText)}</div></div>`;
      return;
    }
    const max = Math.max(...list.map((d) => Number(d.value)));

    el.innerHTML = `<div class="bars">${list.map((d) => {
      const w = Math.max((Number(d.value) / max) * 100, 1.5);
      return `<div class="bar-row" title="${esc(d.name)}">
        <span class="bar-name">${esc(d.name)}</span>
        <span class="bar-track"><span class="bar-fill ${tone}" data-w="${w.toFixed(1)}"></span></span>
        <span class="bar-value">${fmtMoney(d.value)}${d.count != null ? `<small>${d.count} 笔</small>` : ''}</span>
      </div>`;
    }).join('')}</div>`;

    requestAnimationFrame(() => {
      el.querySelectorAll('.bar-fill').forEach((f) => { f.style.width = f.dataset.w + '%'; });
    });
  }

  /* ============================ 折线 / 面积图 ============================ */
  let chartSeq = 0;

  function niceMax(v) {
    if (!Number.isFinite(v) || v <= 0) return 100;
    const p = Math.pow(10, Math.floor(Math.log10(v)));
    const n = v / p;
    const step = n <= 1 ? 1 : n <= 2 ? 2 : n <= 5 ? 5 : 10;
    return step * p;
  }

  /**
   * @param {HTMLElement} el
   * @param {{labels:string[], series:{name:string,color:string,values:number[]}[], yFormatter?:Function}} cfg
   */
  function line(el, { labels, series, yFormatter = (v) => '¥' + fmtCompact(v) }) {
    if (!el) return;
    if (!labels || !labels.length || !series || !series.length) {
      el.innerHTML = `<div class="empty" style="padding:32px 8px">
        <div class="empty-title">这段时间还没有数据</div>
        <div class="empty-sub">换一个区间试试，或先导入一份账单</div>
      </div>`;
      return;
    }

    const W = 760, H = 280, padL = 52, padR = 16, padT = 18, padB = 30;
    const plotW = W - padL - padR, plotH = H - padT - padB;
    const maxRaw = Math.max(1, ...series.flatMap((s) => s.values.map((v) => Number(v) || 0)));
    const max = niceMax(maxRaw);
    const n = labels.length;
    const stepX = n === 1 ? 0 : plotW / (n - 1);
    const x = (i) => padL + (n === 1 ? plotW / 2 : i * stepX);
    const y = (v) => padT + plotH - (Math.max(0, Number(v) || 0) / max) * plotH;

    const uid = 'c' + (++chartSeq);
    const ticks = 4;
    let grid = '';
    for (let i = 0; i <= ticks; i++) {
      const val = (max / ticks) * i;
      const yy = y(val);
      grid += `<line x1="${padL}" y1="${yy.toFixed(1)}" x2="${W - padR}" y2="${yy.toFixed(1)}"
        stroke="#F1EFE9" stroke-width="1" ${i === 0 ? 'stroke-opacity="0"' : ''}/>`;
      grid += `<text x="${padL - 10}" y="${(yy + 3.5).toFixed(1)}" text-anchor="end"
        font-size="10.5" fill="#8E939E" font-variant-numeric="tabular-nums">${yFormatter(val)}</text>`;
    }

    let xAxis = '';
    labels.forEach((lb, i) => {
      const show = n <= 8 || i === 0 || i === n - 1 || i % Math.ceil(n / 8) === 0;
      if (!show) return;
      xAxis += `<text x="${x(i).toFixed(1)}" y="${H - 8}" text-anchor="middle" font-size="10.5" fill="#8E939E">${esc(lb)}</text>`;
    });

    const loud = labels.length <= 6;   // 数据点少时常显节点，否则像断线
    let defs = '', areas = '', lines = '', dots = '';
    series.forEach((s, si) => {
      const pts = s.values.map((v, i) => `${x(i).toFixed(1)},${y(v).toFixed(1)}`);
      const d = 'M' + pts.join(' L');
      defs += `<linearGradient id="g-${uid}-${si}" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0%" stop-color="${s.color}" stop-opacity=".16"/>
        <stop offset="100%" stop-color="${s.color}" stop-opacity="0"/>
      </linearGradient>`;
      areas += `<path d="${d} L${x(n - 1).toFixed(1)},${padT + plotH} L${x(0).toFixed(1)},${padT + plotH} Z"
        fill="url(#g-${uid}-${si})"/>`;
      lines += `<path d="${d}" fill="none" stroke="${s.color}" stroke-width="2.1"
        stroke-linejoin="round" stroke-linecap="round"/>`;
      s.values.forEach((v, i) => {
        dots += `<circle class="pt" data-si="${si}" data-i="${i}" cx="${x(i).toFixed(1)}"
          cy="${y(v).toFixed(1)}" r="3.4" fill="#fff" stroke="${s.color}" stroke-width="2"
          opacity="${loud ? '1' : '0'}" style="transition:opacity .12s"/>`;
      });
    });

    el.innerHTML = `<div class="chart">
      <svg viewBox="0 0 ${W} ${H}" role="img" aria-label="收支趋势图">
        <defs>${defs}</defs>
        ${grid}${xAxis}
        <line class="guide" x1="0" y1="${padT}" x2="0" y2="${padT + plotH}"
          stroke="#C9C5BA" stroke-width="1" stroke-dasharray="3 3" opacity="0"/>
        ${areas}${lines}
        <g class="dots">${dots}</g>
        <rect class="hit" x="${padL}" y="${padT}" width="${plotW}" height="${plotH}" fill="transparent"/>
      </svg>
    </div>`;

    /* ---- 悬浮提示 ---- */
    const svg = el.querySelector('svg');
    const hit = svg.querySelector('.hit');
    const guide = svg.querySelector('.guide');
    const dotEls = Array.from(svg.querySelectorAll('.pt'));
    let tip = el.querySelector('.chart-tip');
    if (!tip) {
      tip = document.createElement('div');
      tip.className = 'chart-tip';
      document.body.appendChild(tip);
      const old = el._tip;
      if (old && old !== tip && old.parentNode) old.remove();
      el._tip = tip;
    }

    function clear() {
      guide.setAttribute('opacity', '0');
      dotEls.forEach((d) => d.setAttribute('opacity', '0'));
      tip.classList.remove('is-on');
    }

    hit.addEventListener('mousemove', (ev) => {
      const box = svg.getBoundingClientRect();
      const ratio = (ev.clientX - box.left) / box.width;
      const px = ratio * W;
      const i = Math.max(0, Math.min(n - 1, Math.round((px - padL) / (stepX || 1))));
      const gx = x(i);
      guide.setAttribute('x1', gx); guide.setAttribute('x2', gx);
      guide.setAttribute('opacity', '1');
      dotEls.forEach((d) => {
        d.setAttribute('opacity', Number(d.dataset.i) === i || labels.length <= 6 ? '1' : '0');
        if (Number(d.dataset.i) === i) {
          d.setAttribute('r', '4.2');
        } else {
          d.setAttribute('r', '3.2');
        }
      });
      const rows = series.map((s) => `<div class="tip-row">
          <span class="legend-dot" style="background:${s.color};width:7px;height:7px;border-radius:2px"></span>
          <span style="color:#5C6270">${esc(s.name)}</span>
          <b style="margin-left:auto;padding-left:12px">${fmtMoney(s.values[i])}</b>
        </div>`).join('');
      tip.innerHTML = `<div style="font-weight:600;color:#171A1F;margin-bottom:4px">${esc(labels[i])}</div>${rows}`;
      tip.classList.add('is-on');
      const tw = tip.offsetWidth, th = tip.offsetHeight;
      const left = Math.min(ev.clientX + 14, window.innerWidth - tw - 10);
      const top = Math.max(8, Math.min(ev.clientY - th - 12, window.innerHeight - th - 8));
      tip.style.left = left + 'px';
      tip.style.top = top + 'px';
    });
    hit.addEventListener('mouseleave', clear);
    el.addEventListener('mouseleave', clear);
  }

  return { donut, bars, line, PALETTE, colorFor };
})();
