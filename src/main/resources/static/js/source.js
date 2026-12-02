(() => {
  document.querySelector('[data-nav="source"]')?.setAttribute('aria-current', 'page');
  const control = document.querySelector('[data-source-wrap]');
  control?.addEventListener('click', () => {
    const enabled = document.querySelector('#source-content').classList.toggle('source-wrap');
    control.setAttribute('aria-pressed', String(enabled));
  });
})();
