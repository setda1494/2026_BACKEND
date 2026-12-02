(() => {
  function syncThemeControls() {
    const dark = window.CampusTheme?.get() === 'dark';
    document.querySelectorAll('[data-theme-toggle]').forEach(button => {
      const label = dark ? '라이트 모드로 전환' : '다크 모드로 전환';
      button.setAttribute('aria-label', label); button.title = label;
    });
    document.querySelectorAll('[data-set-theme]').forEach(button => button.setAttribute('aria-pressed', String(button.dataset.setTheme === (dark ? 'dark' : 'light'))));
  }
  document.querySelectorAll('[data-theme-toggle]').forEach(button => button.addEventListener('click', () => { window.CampusTheme?.toggle(); syncThemeControls(); }));
  document.querySelectorAll('[data-set-theme]').forEach(button => button.addEventListener('click', () => { window.CampusTheme?.set(button.dataset.setTheme); syncThemeControls(); }));
  window.addEventListener('storage', syncThemeControls);
  window.addEventListener('pageshow', syncThemeControls);
  syncThemeControls();

  const path = location.pathname;
  const kind = new URLSearchParams(location.search).get('kind');
  const group = path === '/' ? 'dashboard' : path.startsWith('/study-plan') ? 'study' : path.startsWith('/academic-changes') ? 'changes' : path.startsWith('/operations') ? 'operations' : path.startsWith('/preferences') ? 'settings' : path.startsWith('/courses') ? 'courses' : path.startsWith('/items') ? (kind === 'TODO' ? 'todos' : 'academic') : path.startsWith('/teams') ? 'teams' : path.startsWith('/profile') ? 'settings' : path.startsWith('/notifications') ? 'notifications' : path.startsWith('/recommendations') ? 'recommendations' : path.startsWith('/calendar') ? 'calendar' : path.startsWith('/weather') ? 'weather' : '';
  document.querySelectorAll('a[data-nav]').forEach(link => { if (link.dataset.nav === group) link.setAttribute('aria-current', 'page'); });
  document.querySelectorAll('.filter-nav a').forEach(link => { if (link.getAttribute('href') === path + location.search) link.setAttribute('aria-current', 'page'); });

  const sidebar = document.querySelector('#app-sidebar');
  const toggle = document.querySelector('[data-sidebar-toggle]');
  const overlay = document.querySelector('[data-sidebar-overlay]');
  if (sidebar && toggle && overlay) {
    const mobile = window.matchMedia('(max-width: 900px)');
    const workspace = document.querySelector('.workspace');
    function closeMenu(restore = false) {
      sidebar.dataset.open = 'false'; sidebar.inert = mobile.matches; overlay.hidden = true;
      toggle.setAttribute('aria-expanded', 'false'); document.body.classList.remove('menu-open');
      sidebar.removeAttribute('role'); sidebar.removeAttribute('aria-modal'); if (workspace) workspace.inert = false;
      if (restore) toggle.focus();
    }
    toggle.addEventListener('click', () => {
      if (sidebar.dataset.open === 'true') { closeMenu(true); return; }
      sidebar.dataset.open = 'true'; sidebar.inert = false; overlay.hidden = false;
      sidebar.setAttribute('role', 'dialog'); sidebar.setAttribute('aria-modal', 'true'); if (workspace) workspace.inert = true;
      toggle.setAttribute('aria-expanded', 'true'); document.body.classList.add('menu-open');
      sidebar.querySelector('a,button')?.focus();
    });
    document.querySelector('[data-sidebar-close]')?.addEventListener('click', () => closeMenu(true));
    overlay.addEventListener('click', () => closeMenu(true));
    sidebar.addEventListener('keydown', event => {
      if (!mobile.matches || sidebar.dataset.open !== 'true') return;
      if (event.key === 'Escape') { closeMenu(true); return; }
      if (event.key === 'Tab') {
        const focusable = Array.from(sidebar.querySelectorAll('a,button')).filter(element => !element.disabled && element.getClientRects().length);
        const first = focusable[0], last = focusable.at(-1);
        if (event.shiftKey && document.activeElement === first) { event.preventDefault(); last.focus(); }
        else if (!event.shiftKey && document.activeElement === last) { event.preventDefault(); first.focus(); }
      }
    });
    mobile.addEventListener('change', () => closeMenu()); closeMenu();
  }

  const dialog = document.querySelector('#confirm-dialog');
  let pendingConfirmation = null;
  dialog?.querySelector('form')?.addEventListener('submit', event => {
    event.preventDefault();
    const pending = pendingConfirmation;
    pendingConfirmation = null;
    const accepted = event.submitter?.value === 'confirm';
    dialog.close(accepted ? 'confirm' : 'cancel');
    if (accepted) pending?.proceed(); else pending?.submitter?.focus();
  });
  dialog?.addEventListener('cancel', () => {
    const pending = pendingConfirmation; pendingConfirmation = null;
    window.setTimeout(() => pending?.submitter?.focus(), 0);
  });
  document.querySelectorAll('form[data-confirm]').forEach(form => {
    let confirmed = false;
    form.addEventListener('submit', event => {
      if (confirmed) return;
      if (!dialog?.showModal) { if (!window.confirm(form.dataset.confirm)) event.preventDefault(); return; }
      event.preventDefault();
      const submitter = event.submitter;
      dialog.querySelector('#confirm-description').textContent = form.dataset.confirm;
      pendingConfirmation = { submitter, proceed() { confirmed = true; form.requestSubmit(submitter || undefined); confirmed = false; } };
      dialog.returnValue = 'cancel'; dialog.showModal();
    });
  });
  document.querySelectorAll('[data-back]').forEach(button => button.addEventListener('click', () => { if (history.length > 1) history.back(); else location.assign('/'); }));
  document.querySelectorAll('[data-toast]').forEach(toast => {
    toast.querySelector('[data-toast-close]')?.addEventListener('click', () => toast.remove());
    window.setTimeout(() => toast.remove(), 6500);
  });
  document.querySelectorAll('[data-ai-form]').forEach(form => form.addEventListener('submit', () => {
    form.querySelector('[data-ai-button]').disabled = true; form.querySelector('[data-ai-wait]').hidden = false;
  }));
  document.querySelectorAll('[data-completion-form]').forEach(form => form.querySelector('input[type=checkbox]')?.addEventListener('change', () => form.requestSubmit()));
  const filterButtons = document.querySelectorAll('[data-list-filter]');
  const rows = document.querySelectorAll('[data-item-status]');
  filterButtons.forEach(button => button.addEventListener('click', () => {
    const selected = button.dataset.listFilter;
    filterButtons.forEach(item => item.setAttribute('aria-pressed', String(item === button)));
    let count = 0;
    rows.forEach(row => {
      const done = row.dataset.itemStatus === 'DONE';
      row.hidden = selected === 'done' ? !done : selected === 'open' ? done : false;
      if (!row.hidden) count++;
    });
    const empty = document.querySelector('[data-filter-empty]'); if (empty) empty.hidden = count !== 0;
    const status = document.querySelector('[data-filter-status]'); if (status) status.textContent = `${count}개 표시`;
  }));
})();
