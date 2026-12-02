// Bounded DOM-free check for the shared selector's filters, stale-response guard and retained selection.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
class Option {
    constructor(text, value) { this.text = text; this.value = String(value); }
    cloneNode() { return new Option(this.text, this.value); }
}
const control = value => ({value, handlers: {}, addEventListener(event, handler) { this.handlers[event] = handler; }, focus() {}});
const input = control('연세'), region = control(''), type = control('');
const select = control('42');
select.children = [new Option('기존에 선택한 학교', '42')];
Object.defineProperty(select, 'selectedOptions', {get() { return this.children.filter(option => option.value === this.value); }});
select.replaceChildren = function(...children) { this.children = children; this.value = children[0]?.value; };
select.append = select.add = function(option) { this.children.push(option); };
const feedback = {textContent: ''};
const root = {querySelector(selector) { return ({'input[type=search]': input, 'select[name=universityId]': select, '[data-university-region]': region, '[data-university-type]': type, '[data-university-feedback]': feedback})[selector]; }};
let timer;
const requests = [];
vm.runInNewContext(fs.readFileSync('src/main/resources/static/js/university-selector.js', 'utf8'), {
    document: {querySelectorAll() { return [root]; }}, Option, AbortController, URLSearchParams,
    setTimeout(callback) { timer = callback; return 1; }, clearTimeout() { timer = null; },
    fetch(url, options) { return new Promise(resolve => requests.push({url, options, resolve})); }
});
(async () => {
    input.handlers.input();
    const first = timer();
    region.value = '서울특별시'; type.value = 'UNIV';
    type.handlers.change();
    assert.equal(requests[0].options.signal.aborted, true);
    const second = timer();
    const params = new URL(requests[1].url, 'http://localhost').searchParams;
    assert.equal(params.get('region'), '서울특별시'); assert.equal(params.get('schoolType'), 'UNIV');
    requests[1].resolve({ok: true, async json() { return [{id: 100, name: '<script>학교</script>', campusName: '신촌', region: '서울특별시', schoolType: 'UNIV', calendarSupportStatus: 'PENDING'}]; }});
    await second;
    assert.equal(select.value, '42');
    assert.equal(select.children.length, 3);
    assert.equal(select.children[2].text.startsWith('<script>학교</script>'), true);
    requests[0].resolve({ok: true, async json() { return [{id: 200, name: '오래된 결과'}]; }});
    await first;
    assert.equal(select.children.length, 3);
    assert.equal(select.children.some(option => option.value === '200'), false);
    console.log('University selector: filters, abort, stale responses and selected school preservation PASS');
})().catch(error => { console.error(error); process.exitCode = 1; });
