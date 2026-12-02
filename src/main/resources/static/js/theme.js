(() => {
  const root = document.documentElement;
  const valid = value => value === 'dark' ? 'dark' : 'light';
  let current = 'light';
  try { current = valid(localStorage.getItem('unilife-theme')); } catch { /* A blocked store still allows a page-local theme. */ }
  root.dataset.theme = current;
  root.classList.add('js');
  window.CampusTheme = {
    get: () => current,
    set(value) {
      current = valid(value); root.dataset.theme = current;
      try { localStorage.setItem('unilife-theme', current); } catch { /* Keep the current page usable. */ }
      return current;
    },
    toggle() { return this.set(current === 'light' ? 'dark' : 'light'); }
  };
  window.addEventListener('storage', event => {
    if (event.key !== 'unilife-theme') return;
    current = valid(event.newValue); root.dataset.theme = current;
  });
})();
