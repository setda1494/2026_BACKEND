const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const path = require('node:path');
function setup() {
  let posted = 0;
  const submitter = { focus() { this.focused = true; } };
  const form = { dataset: { confirm: '삭제할까요?' }, listeners: {}, addEventListener(name, handler) { this.listeners[name] = handler; }, requestSubmit(button) { const event = { submitter: button, prevented: false, preventDefault() { this.prevented = true; } }; this.listeners.submit(event); if (!event.prevented) posted++; } };
  const dialogForm = { listeners: {}, addEventListener(name, handler) { this.listeners[name] = handler; } };
  const description = {};
  const dialog = { listeners: {}, open: false, returnValue: '', addEventListener(name, handler) { this.listeners[name] = handler; }, showModal() { this.open = true; }, close(value) { this.returnValue = value; this.open = false; /* Native close event may be deferred. */ }, querySelector(selector) { return selector === 'form' ? dialogForm : description; } };
  const context = { document: { querySelector: selector => selector === '#confirm-dialog' ? dialog : null, querySelectorAll: selector => selector === 'form[data-confirm]' ? [form] : [] }, window: { addEventListener() {}, setTimeout: fn => fn() }, location: { pathname: '/items', search: '' }, URLSearchParams };
  vm.runInNewContext(fs.readFileSync(path.join(__dirname, '../../main/resources/static/js/app.js'), 'utf8'), context);
  function open() { const event = { submitter, preventDefault() { this.prevented = true; } }; form.listeners.submit(event); assert.equal(event.prevented, true); }
  function choose(value) {
    const event = { submitter: { value }, preventDefault() { this.prevented = true; } };
    dialogForm.listeners.submit?.(event);
    if (!event.prevented) dialog.close(value);
  }
  return { open, choose, posted: () => posted, dialog };
}
test('confirmation submits exactly once without waiting for a deferred close event', () => {
  const f = setup(); f.open(); f.choose('confirm'); assert.equal(f.posted(), 1); assert.equal(f.dialog.open, false);
});
test('cancelling a confirmation never submits the protected form', () => {
  const f = setup(); f.open(); f.choose('cancel'); assert.equal(f.posted(), 0); assert.equal(f.dialog.open, false);
});
test('cancel then reopen and confirm does not accumulate submissions', () => {
  const f = setup(); f.open(); f.choose('cancel'); f.open(); f.choose('confirm'); assert.equal(f.posted(), 1);
});
