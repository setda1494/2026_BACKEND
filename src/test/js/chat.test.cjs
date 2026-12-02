const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const path = require('node:path');

class Element {
  constructor() { this.children = []; this.dataset = {}; this.listeners = {}; this.scrollTop = 0; this.clientHeight = 400; this.disabled = false; this.value = ''; }
  get scrollHeight() { return this.children.length * 100; }
  get firstElementChild() { return this.children[0]; }
  append(...rows) { this.children.push(...rows); }
  prepend(row) { this.children.unshift(row); }
  insertBefore(row, next) { const index = this.children.indexOf(next); if (index < 0) this.append(row); else this.children.splice(index, 0, row); }
  addEventListener(name, handler) { this.listeners[name] = handler; }
  querySelector() { return { value: 'test-csrf-token' }; }
  focus() {}
}
function setup() {
  const selectors = ['#team-chat', '#chat-messages', '#chat-form', '#chat-body', '#chat-send', '#chat-error', '#chat-connection', '#chat-empty', '#chat-older'];
  const elements = Object.fromEntries(selectors.map(selector => [selector, new Element()]));
  elements['#team-chat'].dataset = { teamId: '7', lastId: '0' };
  const events = {};
  let stream;
  let reloads = 0;
  const location = { reload() { reloads++; } };
  class EventSource {
    constructor() { this.events = {}; stream = this; }
    addEventListener(name, listener) { this.events[name] = listener; }
    close() { this.closed = true; }
  }
  const message = id => ({ id, senderName: '팀원', body: '메시지 ' + id, timeLabel: '11.08 12:00', mine: id === 102 });
  const context = {
    document: { querySelector: selector => elements[selector], createElement: () => new Element() },
    window: { addEventListener: (name, handler) => { events[name] = handler; }, location },
    location, EventSource, fetch: async () => ({ ok: true, headers: { get: () => 'application/json' }, json: async () => message(102) }),
  };
  vm.runInNewContext(fs.readFileSync(path.join(__dirname, '../../main/resources/static/js/chat.js'), 'utf8'), context);
  return { elements, events, message, stream, reloads: () => reloads };
}
test('POST response and delayed lower-ID SSE message remain chronological', async () => {
  const f = setup(); f.elements['#chat-body'].value = '내 메시지';
  await f.elements['#chat-form'].listeners.submit({ preventDefault() {} });
  f.stream.events.messages({ data: JSON.stringify([f.message(101), f.message(102)]) });
  assert.deepEqual(f.elements['#chat-messages'].children.map(row => row.dataset.messageId), ['101', '102']);
});
test('replayed SSE events do not duplicate messages', () => {
  const f = setup(); const event = { data: JSON.stringify([f.message(101)]) };
  f.stream.events.messages(event); f.stream.events.messages(event);
  assert.equal(f.elements['#chat-messages'].children.length, 1);
});
test('returning to a cached chat page restores a live connection by reloading its GET page', () => {
  const f = setup(); f.events.pagehide(); assert.equal(f.stream.closed, true);
  assert.equal(typeof f.events.pageshow, 'function');
  f.events.pageshow({ persisted: true }); assert.equal(f.reloads(), 1);
});
