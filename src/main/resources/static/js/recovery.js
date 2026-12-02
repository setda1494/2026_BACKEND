(() => {
  const token = document.querySelector('#reset-token');
  if (token && location.hash) {
    const value = new URLSearchParams(location.hash.slice(1)).get('token');
    if (value && /^[A-Za-z0-9_-]{43}$/.test(value)) token.value = value;
    history.replaceState(null, '', location.pathname);
  }
  const copy = document.querySelector('[data-copy-recovery]');
  copy?.addEventListener('click', async () => {
    const status = document.querySelector('[data-copy-status]');
    try { await navigator.clipboard.writeText(document.querySelector('#recovery-code').textContent.trim()); status.textContent = '복사했습니다. 비밀번호 관리자 등 안전한 곳에 보관하세요.'; }
    catch { status.textContent = '자동 복사할 수 없습니다. 코드를 선택해 직접 복사하세요.'; }
  });
})();
