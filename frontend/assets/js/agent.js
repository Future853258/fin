/* =========================================================================
   Fin · agent.js —— AI 财务助手
   聊天 + 工具调用卡片 + 会话记忆（sessionId 存 localStorage）
   ========================================================================= */
(function () {
  'use strict';

  const { $, esc, api, toast, busy } = window.Fin;

  Fin.mount('agent');

  const KEY = 'fin-agent-session';
  const scroll = $('#chat-scroll');
  const welcome = $('#chat-welcome');
  const input = $('#chat-input');
  const sendBtn = $('#chat-send');
  const clearBtn = $('#agent-clear');

  let sessionId = localStorage.getItem(KEY) || newSessionId();
  localStorage.setItem(KEY, sessionId);

  let sending = false;

  /* ---------------- 基础工具 ---------------- */

  function newSessionId() {
    if (window.crypto && window.crypto.randomUUID) {
      return window.crypto.randomUUID();
    }
    return 's-' + Date.now() + '-' + Math.random().toString(16).slice(2);
  }

  function scrollBottom() {
    scroll.scrollTop = scroll.scrollHeight;
  }

  function hideWelcome() {
    if (welcome) welcome.hidden = true;
  }

  function showWelcome() {
    if (welcome) welcome.hidden = false;
  }

  function autoSize() {
    input.style.height = 'auto';
    input.style.height = Math.min(input.scrollHeight, 120) + 'px';
  }

  function setSending(on) {
    sending = on;
    sendBtn.disabled = on;
    clearBtn.disabled = on;
    sendBtn.classList.toggle('is-loading', on);
  }

  /* ---------------- 消息渲染 ---------------- */

  function addUser(text) {
    const row = document.createElement('div');
    row.className = 'chat-row is-user';
    row.innerHTML = `
      <div class="chat-main">
        <div class="chat-bubble"></div>
      </div>
      <div class="chat-avatar">你</div>`;

    row.querySelector('.chat-bubble').textContent = text;
    scroll.appendChild(row);
  }

  function toolCard(tool) {
    const card = document.createElement('details');
    card.className = 'tool-card';

    let args = '{}';
    try {
      args = JSON.stringify((tool && tool.args) || {}, null, 2);
    } catch (_) {
      args = '{}';
    }

    const name = (tool && tool.name) || 'tool';
    const rows = Number(tool && tool.rows) || 0;
    const elapsed = Number(tool && tool.elapsedMs) || 0;

    card.innerHTML = `
      <summary>
        <span class="tool-name">${esc(name)}</span>
        <span class="tool-stat">${rows} 行 · ${elapsed} ms</span>
      </summary>
      <pre>${esc(args)}</pre>`;

    return card;
  }

  function renderAnswer(text) {
    const safe = esc(text);
    return safe
      .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
      .replace(/`([^`]+)`/g, '<code>$1</code>')
      .replace(/^(\s*)[-*]\s+/gm, '$1• ');
  }

  function addAssistant(answer, tools, usage, traceId, isError) {
    const row = document.createElement('div');
    row.className = 'chat-row is-assistant';
    row.innerHTML = `
      <div class="chat-avatar">AI</div>
      <div class="chat-main">
        <div class="chat-bubble${isError ? ' is-error' : ''}"></div>
        <div class="tool-list"></div>
        <div class="chat-meta"></div>
      </div>`;

    row.querySelector('.chat-bubble').innerHTML = renderAnswer(answer || '（没有回答）');

    const list = row.querySelector('.tool-list');
    const items = Array.isArray(tools) ? tools : [];

    items.forEach((tool) => list.appendChild(toolCard(tool)));
    if (!items.length) {
      list.remove();
    }

    const meta = row.querySelector('.chat-meta');
    const bits = [];

    if (items.length) {
      const totalMs = items.reduce((sum, t) => sum + (Number(t.elapsedMs) || 0), 0);
      bits.push(`${items.length} 次工具调用 · ${totalMs} ms`);
    }

    if (usage && (usage.promptTokens || usage.completionTokens)) {
      bits.push(`${usage.promptTokens || 0} + ${usage.completionTokens || 0} tokens`);
    }

    if (traceId) {
      bits.push(`trace ${String(traceId).slice(0, 8)}`);
    }

    if (bits.length) {
      meta.textContent = bits.join(' · ');
    } else {
      meta.remove();
    }

    scroll.appendChild(row);
  }

  function addLoading() {
    const row = document.createElement('div');
    row.id = 'chat-loading';
    row.className = 'chat-row is-assistant';
    row.innerHTML = `
      <div class="chat-avatar">AI</div>
      <div class="chat-main">
        <div class="chat-bubble">
          <span class="typing"><span></span><span></span><span></span></span>
          正在查数据…
        </div>
      </div>`;
    scroll.appendChild(row);
  }

  function removeLoading() {
    const el = document.getElementById('chat-loading');
    if (el) el.remove();
  }

  /* ---------------- 发送 ---------------- */

  async function send(text) {
    const q = String(text || '').trim();
    if (!q || sending) return;

    hideWelcome();
    addUser(q);

    input.value = '';
    autoSize();

    setSending(true);
    busy(true);
    addLoading();
    scrollBottom();

    try {
      const data = await api.post('/api/chat', {
        sessionId,
        message: q
      });

      removeLoading();

      if (data && data.sessionId) {
        sessionId = data.sessionId;
        localStorage.setItem(KEY, sessionId);
      }

      addAssistant(
        (data && data.answer) || '（没有回答）',
        (data && data.toolCalls) || [],
        data && data.usage,
        data && data.traceId,
        false
      );
    } catch (err) {
      removeLoading();
      addAssistant('请求失败：' + err.message, [], null, null, true);
      toast(err.message, 'err');
    } finally {
      setSending(false);
      busy(false);
      scrollBottom();
      input.focus();
    }
  }

  /* ---------------- 清空 ---------------- */

  function clearChat() {
    if (sending) return;

    sessionId = newSessionId();
    localStorage.setItem(KEY, sessionId);

    scroll.querySelectorAll('.chat-row').forEach((el) => el.remove());
    showWelcome();
    scrollBottom();

    toast('会话已清空', 'ok', 1600);
    input.focus();
  }

  /* ---------------- 事件 ---------------- */

  sendBtn.addEventListener('click', () => send(input.value));

  input.addEventListener('input', autoSize);

  input.addEventListener('keydown', (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      send(input.value);
    }
  });

  document.querySelectorAll('#agent-suggests [data-q]').forEach((btn) => {
    btn.addEventListener('click', () => send(btn.dataset.q));
  });

  clearBtn.addEventListener('click', clearChat);

  // 顶部刷新按钮如果存在，走这里
  window.Fin.refresh = () => {
    toast('AI 助手已就绪', 'ok', 1200);
    input.focus();
  };

  autoSize();
  input.focus();
})();
