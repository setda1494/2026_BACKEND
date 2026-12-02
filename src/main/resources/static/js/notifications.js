(() => {
  const badges = document.querySelectorAll('[data-notification-badge]');
  if (!badges.length) return;
  async function update() {
    if (document.hidden) return;
    try {
      const response = await fetch('/notifications/feed', { headers: { Accept: 'application/json' } });
      if (!response.ok || !response.headers.get('content-type')?.includes('application/json')) return;
      const data = await response.json();
      badges.forEach(badge => { badge.textContent = String(data.unread); badge.setAttribute('aria-label', `미확인 알림 ${data.unread}개`); });
    } catch { /* Preserve the last known count when offline. */ }
  }
  let timer = window.setInterval(update, 30000);
  window.addEventListener('pagehide', () => clearInterval(timer));
  window.addEventListener('pageshow', event => {
    if (event.persisted) { clearInterval(timer); update(); timer = window.setInterval(update, 30000); }
  });
})();
