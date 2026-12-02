(() => {
  const panel = document.querySelector('#team-chat');
  if (!panel) return;
  const team = panel.dataset.teamId;
  const list = document.querySelector('#chat-messages');
  const form = document.querySelector('#chat-form');
  const input = document.querySelector('#chat-body');
  const button = document.querySelector('#chat-send');
  const error = document.querySelector('#chat-error');
  const status = document.querySelector('#chat-connection');
  const empty = document.querySelector('#chat-empty');
  const seen = new Set(Array.from(list.children, row => row.dataset.messageId));
  empty.hidden = seen.size > 0;
  let revoked = false;
  function render(message) {
    if (seen.has(String(message.id))) return;
    seen.add(String(message.id));
    const row = document.createElement('article');
    row.className = 'chat-message' + (message.mine ? ' chat-mine' : '');
    row.dataset.messageId = String(message.id);
    const meta = document.createElement('p'); meta.className = 'chat-meta';
    const author = document.createElement('strong'); author.textContent = message.senderName;
    const time = document.createElement('time'); time.textContent = ' ' + message.timeLabel;
    meta.append(author, time);
    const body = document.createElement('p'); body.className = 'chat-body'; body.textContent = message.body;
    row.append(meta, body);
    const next = Array.from(list.children).find(existing => Number(existing.dataset.messageId) > Number(message.id));
    list.insertBefore(row, next || null);
    empty.hidden = true;
  }
  function showError(text) { error.textContent = text; error.hidden = false; }
  const stream = new EventSource(`/teams/${team}/events?after=${panel.dataset.lastId}`);
  stream.addEventListener('ready', () => { status.textContent = '실시간 연결됨'; });
  stream.addEventListener('messages', event => {
    const atBottom = list.scrollHeight - list.scrollTop - list.clientHeight < 80;
    JSON.parse(event.data).forEach(message => render(message));
    if (atBottom) list.scrollTop = list.scrollHeight;
  });
  stream.addEventListener('access-revoked', () => {
    revoked = true; stream.close(); button.disabled = true;
    status.textContent = '접근 종료'; showError('팀 소속이 변경되었거나 로그인이 종료되었습니다. 다시 로그인해 확인하세요.');
  });
  stream.onerror = () => { if (!revoked) status.textContent = '재연결 중 · 로그인과 팀 소속을 확인해 주세요'; };
  window.addEventListener('pagehide', () => stream.close());
  window.addEventListener('pageshow', event => { if (event.persisted) location.reload(); });
  form.addEventListener('submit', async event => {
    event.preventDefault();
    if (revoked || !input.value.trim() || button.disabled) return;
    error.hidden = true; button.disabled = true;
    try {
      const token = form.querySelector('input[type=hidden]').value;
      const response = await fetch(`/teams/${team}/messages`, { method: 'POST', headers: { 'Content-Type': 'application/json', 'X-CSRF-TOKEN': token }, body: JSON.stringify({ body: input.value }) });
      if (!response.ok || !response.headers.get('content-type')?.includes('application/json')) throw new Error();
      render(await response.json()); input.value = ''; list.scrollTop = list.scrollHeight; input.focus();
    } catch { showError('메시지를 보내지 못했습니다. 내용은 유지됩니다. 로그인과 팀 소속, 연결을 확인해 주세요.'); }
    finally { button.disabled = revoked; }
  });
  input.addEventListener('keydown', event => {
    if (event.key === 'Enter' && !event.shiftKey && !event.isComposing) { event.preventDefault(); form.requestSubmit(); }
  });
  document.querySelector('#chat-older').addEventListener('click', async event => {
    const before = list.firstElementChild?.dataset.messageId;
    if (!before) { event.currentTarget.disabled = true; return; }
    const older = event.currentTarget; older.disabled = true;
    try {
      const response = await fetch(`/teams/${team}/messages?before=${before}`);
      if (!response.ok || !response.headers.get('content-type')?.includes('application/json')) throw new Error();
      const messages = await response.json(); const height = list.scrollHeight;
      messages.reverse().forEach(message => render(message));
      list.scrollTop += list.scrollHeight - height;
      older.disabled = messages.length < 50;
      if (older.disabled) older.textContent = '처음 대화까지 확인했어요';
    } catch { showError('이전 메시지를 불러오지 못했습니다. 다시 시도해 주세요.'); older.disabled = false; }
  });
  list.scrollTop = list.scrollHeight;
})();
