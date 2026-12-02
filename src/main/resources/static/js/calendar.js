(() => {
  'use strict';
  document.querySelector('[data-nav="calendar"]')?.setAttribute('aria-current', 'page');
  const host = document.querySelector('#full-calendar');
  if (!host || !window.FullCalendar) return;
  const fallback = document.querySelector('[data-calendar-fallback]');
  const status = document.querySelector('[data-calendar-status]');
  const retry = document.querySelector('[data-calendar-retry]');
  const dialog = document.querySelector('#calendar-detail');
  let filter = host.dataset.calendarFilter || 'all';
  let pending;
  let sequence = 0;
  let lastFocused;
  const safeLink = value => {
    try { const url = new URL(value, location.origin); return url.origin === location.origin || url.protocol === 'https:' ? url.href : null; }
    catch (_) { return null; }
  };
  const showDetail = info => {
    info.jsEvent.preventDefault();
    const event = info.event, props = event.extendedProps;
    lastFocused = info.el;
    document.querySelector('#calendar-detail-title').textContent = event.title;
    dialog.querySelector('[data-event-kind]').textContent = `${props.typeLabel}${props.mock ? ' · 예시 데이터' : ''}${props.readOnly ? ' · 읽기 전용' : ''}`;
    const start = luxon.DateTime.fromJSDate(event.start).setZone('Asia/Seoul');
    const end = event.end ? luxon.DateTime.fromJSDate(event.end).setZone('Asia/Seoul') : null;
    dialog.querySelector('[data-event-time]').textContent = event.allDay
      ? `${start.toFormat('yyyy-MM-dd')}${end ? ' ~ ' + end.minus({days: 1}).toFormat('yyyy-MM-dd') : ''} · 종일`
      : `${start.toFormat('yyyy-MM-dd HH:mm')}${end ? ' ~ ' + end.toFormat('yyyy-MM-dd HH:mm') : ''} · KST`;
    dialog.querySelector('[data-event-description]').textContent = props.description || '';
    const link = dialog.querySelector('[data-event-link]'), url = safeLink(event.url);
    link.hidden = !url;
    if (url) { link.href = url; link.textContent = props.mock ? 'API 안내 보기' : props.readOnly ? '공식 출처 보기' : '상세·수정 화면'; }
    dialog.showModal();
  };
  const today = luxon.DateTime.now().setZone('Asia/Seoul');
  const initialDate = today.toFormat('yyyy-MM') === host.dataset.calendarMonth ? today.toISODate() : `${host.dataset.calendarMonth}-01`;
  const calendar = new FullCalendar.Calendar(host, {
    locale: 'ko', timeZone: 'Asia/Seoul', firstDay: 1,
    initialDate, initialView: 'dayGridMonth',
    headerToolbar: {left: 'prev,next today', center: 'title', right: 'dayGridMonth,timeGridWeek,timeGridDay,listWeek'},
    buttonIcons: false,
    buttonText: {prev: '이전', next: '다음', today: '오늘', month: '월', week: '주', day: '일', list: '목록'},
    validRange: {start: '1900-01-01', end: '2101-01-01'},
    height: 'auto', dayMaxEvents: 3, eventTimeFormat: {hour: '2-digit', minute: '2-digit', hour12: false},
    nowIndicator: true, editable: false, navLinks: true, displayEventEnd: true,
    datesSet: () => { host.querySelector('.fc-view-harness')?.setAttribute('role', 'region'); },
    moreLinkClick: 'day',
    moreLinkDidMount: info => { info.el.setAttribute('role', 'button'); if (!info.el.getAttribute('aria-controls')) info.el.removeAttribute('aria-controls'); },
    events: (range, success, failure) => {
      pending?.abort(); pending = new AbortController();
      const current = ++sequence;
      status.textContent = '일정을 불러오고 있어요.'; retry.hidden = true;
      const query = new URLSearchParams({start: range.startStr, end: range.endStr, filter});
      fetch(`/api/calendar/events?${query}`, {signal: pending.signal, headers: {Accept: 'application/json'}})
        .then(response => { if (!response.ok || !response.headers.get('content-type')?.includes('application/json')) throw new Error('calendar'); return response.json(); })
        .then(events => {
          if (current !== sequence) return;
          if (!Array.isArray(events)) throw new Error('calendar');
          success(events);
          status.textContent = events.length ? `${events.length}개 일정 · 수업은 등록한 요일마다 표시됩니다.` : '이 기간에는 표시할 일정이 없어요.';
        })
        .catch(error => {
          if (current !== sequence || error.name === 'AbortError') return;
          failure(error); status.textContent = '일정을 불러오지 못했습니다. 로그인을 확인하고 다시 시도해 주세요.'; retry.hidden = false;
        });
    },
    eventClick: showDetail,
    eventDidMount: info => { info.el.setAttribute('aria-label', `${info.event.title} · ${info.event.extendedProps.typeLabel}`); },
    dateClick: info => {
      const value = info.dateStr.slice(0, 10) + 'T' + (info.allDay ? '09:00' : info.dateStr.slice(11, 16));
      location.assign('/items/new?' + new URLSearchParams({kind: 'EVENT', date: value}));
    }
  });
  host.hidden = false; calendar.render(); fallback.hidden = true;
  document.querySelectorAll('.calendar-filters a').forEach(link => link.addEventListener('click', event => {
    event.preventDefault(); filter = new URL(link.href).searchParams.get('filter') || 'all';
    document.querySelectorAll('.calendar-filters a').forEach(other => other.removeAttribute('aria-current'));
    link.setAttribute('aria-current', 'page'); calendar.refetchEvents();
  }));
  retry.addEventListener('click', () => calendar.refetchEvents());
  dialog.querySelector('[data-event-close]').addEventListener('click', () => dialog.close());
  dialog.addEventListener('close', () => lastFocused?.focus());
})();
