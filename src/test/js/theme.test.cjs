const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const path = require('node:path');
function load(stored, blocked = false) {
  const values = new Map(stored === undefined ? [] : [['unilife-theme', stored]]);
  const root = { dataset: {}, classList: { add() {} }, setAttribute(name, value) { this[name] = value; } };
  const events = {};
  const context = { document: { documentElement: root }, window: { addEventListener(name, listener) { events[name] = listener; } }, localStorage: { getItem(key) { if (blocked) throw Error('blocked'); return values.get(key) ?? null; }, setItem(key, value) { if (blocked) throw Error('blocked'); values.set(key, value); } } };
  vm.runInNewContext(fs.readFileSync(path.join(__dirname, '../../main/resources/static/js/theme.js'), 'utf8'), context);
  return { root, values, events, api: context.window.CampusTheme };
}
test('first visit uses light and does not invent a saved preference', () => {
  const f = load(); assert.equal(f.root.dataset.theme, 'light'); assert.equal(f.values.has('unilife-theme'), false);
});
test('valid saved dark theme is applied before rendering', () => {
  assert.equal(load('dark').root.dataset.theme, 'dark');
});
test('invalid saved values fall back to light', () => {
  assert.equal(load('arbitrary').root.dataset.theme, 'light');
});
test('user toggles and explicit settings persist across reloads', () => {
  const f = load(); f.api.toggle(); assert.equal(f.values.get('unilife-theme'), 'dark');
  assert.equal(load(f.values.get('unilife-theme')).root.dataset.theme, 'dark');
  f.api.set('light'); assert.equal(f.root.dataset.theme, 'light'); assert.equal(f.values.get('unilife-theme'), 'light');
});
test('blocked browser storage still allows the current page theme to work', () => {
  const f = load(undefined, true); assert.equal(f.root.dataset.theme, 'light');
  assert.doesNotThrow(() => f.api.toggle()); assert.equal(f.root.dataset.theme, 'dark');
});
test('storage changes in another tab synchronize without rewriting storage', () => {
  const f = load('light'); f.events.storage({ key: 'unilife-theme', newValue: 'dark' });
  assert.equal(f.root.dataset.theme, 'dark'); assert.equal(f.values.get('unilife-theme'), 'light');
});
