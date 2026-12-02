(() => {
    const labels = {ACTIVE: '자동 연동 정상', DEGRADED: '연동 오류 · 기존 일정 표시', MANUAL_ONLY: '공식 자동 연동 미지원', PENDING: '연동 조사 중', DISABLED: '자동 연동 중단'};
    document.querySelectorAll('[data-university-selector]').forEach(root => {
        const input = root.querySelector('input[type=search]');
        const select = root.querySelector('select[name=universityId]');
        const region = root.querySelector('[data-university-region]');
        const schoolType = root.querySelector('[data-university-type]');
        const feedback = root.querySelector('[data-university-feedback]');
        let timer, request, sequence = 0;
        input.addEventListener('keydown', event => {
            if (event.key === 'Enter') { event.preventDefault(); select.focus(); }
        });
        const search = () => {
            clearTimeout(timer);
            request?.abort();
            const current = ++sequence;
            timer = setTimeout(async () => {
                request = new AbortController();
                try {
                    const params = new URLSearchParams({q: input.value.trim(), region: region.value, schoolType: schoolType.value});
                    const response = await fetch('/api/universities?' + params, {signal: request.signal, headers: {'Accept': 'application/json'}});
                    if (!response.ok) throw new Error('search');
                    const results = await response.json();
                    if (current !== sequence) return;
                    const selected = select.selectedOptions[0];
                    const retained = selected?.value ? selected.cloneNode(true) : null;
                    select.replaceChildren(new Option('학교 선택 안 함', ''));
                    if (retained) select.append(retained);
                    results.forEach(university => {
                        if (retained?.value === String(university.id)) return;
                        select.add(new Option(`${university.name} · ${university.campusName} · ${university.region} · ${university.schoolType === 'COLLEGE' ? '전문대학' : university.schoolType === 'UNIV' ? '대학' : '유형 확인 중'} · ${labels[university.calendarSupportStatus] || '연동 조사 중'}`, university.id));
                    });
                    if (retained) select.value = retained.value;
                    feedback.textContent = results.length ? `검색 결과 ${results.length}개${results.length === 30 ? ' (최대 30개, 검색어를 더 입력하세요)' : ''}. 아래에서 학교를 선택하세요.` : '검색 결과가 없습니다. 학교를 선택하지 않아도 가입할 수 있습니다.';
                } catch (error) {
                    if (error.name !== 'AbortError' && current === sequence) feedback.textContent = '학교 검색을 불러오지 못했습니다. 잠시 후 다시 검색하세요. 현재 선택은 유지됩니다.';
                }
            }, 250);
        };
        input.addEventListener('input', search);
        region.addEventListener('change', search);
        schoolType.addEventListener('change', search);
    });
})();
