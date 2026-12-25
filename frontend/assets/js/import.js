/* =========================================================================
   Fin · import.js —— 导入页
   拖拽 / 校验 / XHR 上传进度 / 结果展示 / 本地历史
   ========================================================================= */
(function () {
  'use strict';
  const { $, esc, toast, fmtNum, uploadBill, empty } = window.Fin;

  Fin.mount('import');

  const MAX_SIZE = 10 * 1024 * 1024;
  const HISTORY_KEY = 'fin.import.history';
  let picked = null;
  let uploading = false;

  const dz = $('#dz');
  const fileInput = $('#file');
  const btn = $('#upload-btn');
  const clearBtn = $('#clear-btn');
  const hint = $('#hint');
  const progWrap = $('#prog-wrap');
  const prog = $('#prog');

  /* ---------------- 选文件 ---------------- */
  function setFile(file) {
    if (!file) return;
    const name = file.name || '';
    if (!/\.xlsx$/i.test(name)) {
      toast('只支持 .xlsx 文件', 'err');
      return;
    }
    if (file.size > MAX_SIZE) {
      toast('文件不能超过 10MB', 'err');
      return;
    }
    picked = file;
    const kb = file.size / 1024;
    $('#dz-file').hidden = false;
    $('#dz-file').innerHTML = `
      <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z"/><path d="M14 3v5h5"/></svg>
      <span style="max-width:260px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">${esc(name)}</span>
      <span style="color:var(--ink-3)">${kb > 1024 ? (kb / 1024).toFixed(1) + ' MB' : kb.toFixed(0) + ' KB'}</span>`;
    btn.disabled = false;
    clearBtn.style.display = '';
    hint.textContent = '准备就绪，点击「开始导入」';
  }

  function resetFile() {
    picked = null;
    fileInput.value = '';
    $('#dz-file').hidden = true;
    $('#dz-file').innerHTML = '';
    btn.disabled = true;
    clearBtn.style.display = 'none';
    hint.textContent = '选择文件后即可导入';
    progWrap.style.display = 'none';
    prog.style.width = '0%';
  }

  /* ---------------- 上传 ---------------- */
  async function startUpload() {
    if (!picked || uploading) return;
    uploading = true;
    btn.disabled = true;
    btn.textContent = '导入中…';
    dz.classList.add('is-busy');
    progWrap.style.display = '';
    prog.style.width = '0%';

    try {
      const data = await uploadBill(picked, (p) => {
        prog.style.width = p + '%';
        hint.textContent = p < 100 ? `上传中 ${p}%` : '解析入库中…';
      });
      prog.style.width = '100%';
      renderResult(data);
      pushHistory({
        name: picked.name,
        time: new Date().toISOString(),
        total: data.total, success: data.success, duplicate: data.duplicate, failed: data.failed
      });
      toast(`导入完成：新增 ${data.success} 笔`, 'ok');
      window.Fin.pingService();
      hint.textContent = '导入完成，可以再选一份或者去账单页看看';
    } catch (err) {
      toast(err.message, 'err', 4200);
      hint.textContent = '导入失败，检查文件或后端日志';
      progWrap.style.display = 'none';
    } finally {
      uploading = false;
      btn.disabled = false;
      btn.textContent = '开始导入';
      dz.classList.remove('is-busy');
    }
  }

  function renderResult(d) {
    const card = $('#result-card');
    card.hidden = false;
    $('#r-total').textContent = fmtNum(d.total, 0);
    $('#r-success').textContent = fmtNum(d.success, 0);
    $('#r-duplicate').textContent = fmtNum(d.duplicate, 0);
    $('#r-failed').textContent = fmtNum(d.failed, 0);
    $('#res-sub').textContent = d.success > 0
      ? `新增 ${d.success} 笔，重复跳过 ${d.duplicate} 笔`
      : (d.duplicate > 0 ? '这批账单之前已经导入过，没有新增数据' : '本次没有成功导入的数据');

    const slot = $('#errors-slot');
    const errors = d.errors || [];
    if (!errors.length) {
      slot.innerHTML = '<p class="note">没有失败行。</p>';
      return;
    }
    slot.innerHTML = `
      <div class="section-title" style="margin-bottom:8px">失败行（${errors.length}）</div>
      <div class="table-wrap">
        <table class="table">
          <thead><tr><th style="width:100px">行号</th><th>原因</th></tr></thead>
          <tbody>${errors.map((e) => `
            <tr><td class="num">第 ${esc(e.rowNo)} 行</td><td>${esc(e.reason)}</td></tr>`).join('')}
          </tbody>
        </table>
      </div>`;
  }

  /* ---------------- 本地历史 ---------------- */
  function readHistory() {
    try { return JSON.parse(localStorage.getItem(HISTORY_KEY)) || []; } catch { return []; }
  }
  function pushHistory(item) {
    const arr = [item, ...readHistory()].slice(0, 8);
    try { localStorage.setItem(HISTORY_KEY, JSON.stringify(arr)); } catch { /* 隐身模式忽略 */ }
    renderHistory();
  }

  function renderHistory() {
    const slot = $('#history-slot');
    const arr = readHistory();
    if (!arr.length) {
      empty(slot, { title: '还没有导入记录', sub: '这次导入完成后会记录在这里' });
      return;
    }
    slot.innerHTML = `<div class="history">${arr.map((h) => {
      const t = String(h.time || '').replace('T', ' ').slice(0, 16);
      const ok = Number(h.failed) === 0;
      return `<div class="history-row">
        <span class="history-name" title="${esc(h.name)}">${esc(h.name)}</span>
        <span class="history-time">${esc(t)}</span>
        <span class="card-sub">新增 ${esc(h.success)} · 重复 ${esc(h.duplicate)}</span>
        <span class="history-badge">
          <span class="tag ${ok ? 'tag-INCOME' : 'tag-EXPENSE'}">${ok ? '成功' : '有失败行'}</span>
        </span>
      </div>`;
    }).join('')}</div>`;
  }

  /* ---------------- 事件 ---------------- */
  dz.addEventListener('click', () => fileInput.click());
  dz.addEventListener('keydown', (e) => {
    if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); fileInput.click(); }
  });
  fileInput.addEventListener('change', () => setFile(fileInput.files[0]));

  ['dragenter', 'dragover'].forEach((ev) => dz.addEventListener(ev, (e) => {
    e.preventDefault();
    dz.classList.add('is-drag');
  }));
  ['dragleave', 'dragend'].forEach((ev) => dz.addEventListener(ev, () => dz.classList.remove('is-drag')));
  dz.addEventListener('drop', (e) => {
    e.preventDefault();
    dz.classList.remove('is-drag');
    const f = e.dataTransfer.files && e.dataTransfer.files[0];
    if (f) setFile(f);
  });

  btn.addEventListener('click', startUpload);
  clearBtn.addEventListener('click', resetFile);
  $('#clear-history').addEventListener('click', () => {
    localStorage.removeItem(HISTORY_KEY);
    renderHistory();
    toast('记录已清空', 'ok', 1400);
  });

  renderHistory();
})();
