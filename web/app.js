(function () {
  'use strict';

  const E = window.VivahaEphemeris;
  const V = window.VivahaVedic;
  const I = window.VivahaI18n;

  // --- Escape helper to prevent XSS in template strings ---
  function esc(val) {
    return String(val ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  // --- Application State ---
  const today = E.CivilDate.today(5.5);
  const state = {
    currentStep: 1,
    startDate: today,
    endDate: today.plusDays(60),
    location: { ...E.LOCATION_PRESETS[0] },
    ayanamshaId: 'LAHIRI',
    includeSunday: false,
    dateScanSummary: null,
    selectedDateResult: null,
    groomNakshatra: V.nakshatraById('ROHINI'),
    groomRashi: V.rashiById('VRISHABHA'),
    brideNakshatra: V.nakshatraById('HASTA'),
    brideRashi: V.rashiById('KANYA'),
    coupleReport: null,
    scanStartHour: 5,
    scanEndHour: 20,
    minDurationMinutes: 4,
    muhurthaReport: null,
    expandedWindowKey: null,
    expandAllForPrint: false,
    language: 'en'
  };

  let deferredInstallPrompt = null;
  let searchDebounceTimer = null;
  let searchAbortController = null;

  function t() {
    return I.getStrings(state.language);
  }

  function localizedStatus(status) {
    return I.statusLabelLocalized(status, state.language);
  }

  // --- DOM refs ---
  const el = (id) => document.getElementById(id);

  // --- Theme ---
  function initTheme() {
    const saved = localStorage.getItem('vivaha_theme');
    const prefersDark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
    const theme = saved || (prefersDark ? 'dark' : 'light');
    document.documentElement.setAttribute('data-theme', theme);
    el('themeIcon').innerHTML = theme === 'dark' ? '&#9728;' : '&#9790;';
  }

  function toggleTheme() {
    const curr = document.documentElement.getAttribute('data-theme') === 'dark' ? 'dark' : 'light';
    const next = curr === 'dark' ? 'light' : 'dark';
    document.documentElement.setAttribute('data-theme', next);
    localStorage.setItem('vivaha_theme', next);
    el('themeIcon').innerHTML = next === 'dark' ? '&#9728;' : '&#9790;';
  }

  // --- Language / i18n ---
  function initLanguage() {
    const saved = localStorage.getItem('vivaha_lang');
    const select = el('langSelect');
    select.innerHTML = I.LANGUAGES.map(
      (lang) => `<option value="${esc(lang.code)}">${esc(lang.nativeName)}</option>`
    ).join('');
    const validCodes = I.LANGUAGES.map((l) => l.code);
    state.language = saved && validCodes.includes(saved) ? saved : 'en';
    select.value = state.language;
    applyLanguage(false);
  }

  function setLanguage(code) {
    state.language = code;
    localStorage.setItem('vivaha_lang', code);
    applyLanguage(true);
  }

  function applyLanguage(rerenderDynamic) {
    const s = t();
    document.documentElement.lang = state.language;
    el('brandTitle').textContent = s.appName;
    el('brandSubtitle').textContent = s.appSubtitle;
    el('stepTab1Text').textContent = s.step1Tab;
    el('stepTab2Text').textContent = s.step2Tab;
    el('stepTab3Text').textContent = s.step3Tab;
    el('step1Heading').textContent = s.step1Title;
    el('step1Subtitle').textContent = s.step1Subtitle;
    el('startDateLabel').textContent = s.startDate;
    el('endDateLabel').textContent = s.endDate;
    el('locationEditLabel').textContent = s.edit;
    el('scanDatesBtn').textContent = s.scanDatesCta;
    el('step2Heading').textContent = s.groomDetails;
    el('brideHeading').textContent = s.brideDetails;
    el('groomNakLabel').textContent = s.janmaNakshatra;
    el('brideNakLabel').textContent = s.janmaNakshatra;
    el('step2BackBtn').textContent = s.backToDates;
    el('proceedStep3Btn').textContent = s.proceedStep3Cta;
    el('step3Heading').textContent = s.step3Title;
    el('step3Subtitle').textContent = s.step3Subtitle;
    el('step3BackBtn').textContent = s.coupleLabel;
    el('scanMuhurthaBtn').textContent = s.scanMuhurthaCta;
    el('exportPdfText').textContent = s.exportPdf;
    el('locationModalTitle').textContent = s.locationTitle;
    el('locSearchLabel').textContent = s.searchPlaceLabel;
    el('locSearchInput').placeholder = s.searchPlaceHint;
    el('presetsLabel').textContent = s.presetsTitle;
    el('cancelLocationBtn').textContent = s.cancel;
    el('applyLocationBtn').textContent = s.apply;

    if (rerenderDynamic) {
      renderDateScanResults();
      if (state.selectedDateResult) renderStep2();
      if (state.muhurthaReport) renderMuhurthaResults();
    }
  }

  // --- PWA Install ---
  window.addEventListener('beforeinstallprompt', (e) => {
    e.preventDefault();
    deferredInstallPrompt = e;
    el('installBtn').classList.remove('hidden');
  });

  function isStandaloneMode() {
    return window.matchMedia('(display-mode: standalone)').matches || window.navigator.standalone === true;
  }

  function handleInstallClick() {
    if (deferredInstallPrompt) {
      deferredInstallPrompt.prompt();
      deferredInstallPrompt.userChoice.finally(() => {
        deferredInstallPrompt = null;
      });
    } else {
      el('installModal').classList.remove('hidden');
    }
  }

  // --- Step Navigation ---
  function goToStep(step) {
    const clamped = Math.max(1, Math.min(3, step));
    if (clamped >= 2 && !state.selectedDateResult) return;
    state.currentStep = clamped;
    renderSteps();
    if (clamped === 3 && !state.muhurthaReport) {
      runMuhurthaScan();
    }
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  function renderSteps() {
    [1, 2, 3].forEach((n) => {
      const tab = el(`stepTab${n}`);
      const view = el(`step${n}View`);
      const isActive = state.currentStep === n;
      const isCompleted = state.currentStep > n;
      tab.classList.toggle('active', isActive);
      tab.classList.toggle('completed', isCompleted);
      tab.querySelector('.step-check').textContent = isCompleted ? '✓' : '';
      tab.disabled = n >= 2 && !state.selectedDateResult;
      view.classList.toggle('active', isActive);
    });
  }

  // --- Step 1 Rendering & Actions ---
  function renderStep1Controls() {
    el('startDateInput').value = state.startDate.formatIso();
    el('endDateInput').value = state.endDate.formatIso();
    el('locationNameText').textContent = state.location.name;
    el('locationCoordsText').textContent = E.formatCoordinates(state.location);
    el('includeSundayToggle').checked = state.includeSunday;

    const span = state.startDate.daysUntil(state.endDate);
    document.querySelectorAll('#step1View [data-span]').forEach((btn) => {
      btn.classList.toggle('active', Number(btn.dataset.span) === span);
    });

    el('ayanLahiriBtn').classList.toggle('active', state.ayanamshaId === 'LAHIRI');
    el('ayanKpBtn').classList.toggle('active', state.ayanamshaId === 'KP');
  }

  function runDateScan() {
    const s = t();
    const btn = el('scanDatesBtn');
    btn.disabled = true;
    btn.textContent = s.scanningDates;

    setTimeout(() => {
      const summary = V.scanDateRange(
        state.startDate,
        state.endDate,
        state.location,
        state.ayanamshaId,
        state.includeSunday
      );
      state.dateScanSummary = summary;
      btn.disabled = false;
      btn.textContent = t().scanDatesCta;
      renderDateScanResults();
    }, 10);
  }

  function renderDateScanResults() {
    const s = t();
    const summary = state.dateScanSummary;
    const strip = el('dateSummaryStrip');
    const container = el('dateResultsContainer');
    if (!summary) return;

    strip.classList.remove('hidden');
    strip.innerHTML = `
      <div class="metric-cell"><span class="metric-val">${summary.totalDaysScanned}d</span><span class="metric-lbl">${esc(s.scanned)}</span></div>
      <div class="metric-cell"><span class="metric-val txt-auspicious">${summary.passingDates.length}</span><span class="metric-lbl">${esc(s.passed)}</span></div>
      <div class="metric-cell"><span class="metric-val">-${summary.excludedByVara}</span><span class="metric-lbl">${esc(s.vara)}</span></div>
      <div class="metric-cell"><span class="metric-val txt-caution">-${summary.excludedByCombustion}</span><span class="metric-lbl">${esc(s.combust)}</span></div>
      <div class="metric-cell"><span class="metric-val">-${summary.excludedByTithiOrNakshatra}</span><span class="metric-lbl">${esc(s.tithiNak)}</span></div>
    `;

    if (summary.passingDates.length === 0) {
      const reason =
        summary.excludedByCombustion > summary.totalDaysScanned / 3
          ? `Guru (&lt;11&deg;) or Shukra (&lt;10&deg;) combustion (Moudhya) excluded ${summary.excludedByCombustion} days in this window.`
          : 'No date combined a qualifying Vara, Vivaha Tithi, and Vivaha Nakshatra without combustion.';
      container.innerHTML = `
        <div class="empty-state">
          <h3>${esc(s.noDatesTitle)}</h3>
          <p>${reason}</p>
          <button type="button" class="secondary-btn" id="expandSpanBtn">Expand Range to 120 Days</button>
        </div>
      `;
      el('expandSpanBtn').addEventListener('click', () => {
        state.endDate = state.startDate.plusDays(120);
        renderStep1Controls();
        runDateScan();
      });
      return;
    }

    const rowsHtml = summary.passingDates
      .map((item, idx) => {
        const isSelected = state.selectedDateResult && state.selectedDateResult.date.equals(item.date);
        const varaClass = item.isSundayOptional ? 'txt-caution' : '';
        const timeNote = item.activeAtSunrise ? '' : ` (${esc(item.representativeTimeText)})`;
        return `
          <tr class="clickable-row ${isSelected ? 'selected-row' : ''}" data-date-idx="${idx}">
            <td>
              <span class="cell-mono">${esc(item.date.formatDayMonth())}</span>
              <span class="cell-sub ${varaClass}">${esc(item.date.weekdayShort())} &middot; &#9788; ${esc(item.sunriseLocalText)}</span>
            </td>
            <td>
              <span class="cell-mono txt-primary">${esc(item.tithi.paksha.shortCode)}-${item.tithi.pakshaNumber}</span>
              <span class="cell-sub">${esc(item.tithi.name)}</span>
            </td>
            <td>
              <span class="cell-primary">${esc(item.nakshatra.displayName)}</span>
              <span class="cell-sub">${esc(item.moonRashi.shortCode)} &middot; P${item.nakshatraPada}${timeNote}</span>
            </td>
            <td>
              <span class="cell-sub txt-auspicious">Ju ${item.guruSunSeparationDeg.toFixed(0)}&deg;</span>
              <span class="cell-sub txt-auspicious">Ve ${item.shukraSunSeparationDeg.toFixed(0)}&deg;</span>
            </td>
            <td style="text-align:right; vertical-align:middle; color:var(--ink-muted); font-size:16px;">&rsaquo;</td>
          </tr>
        `;
      })
      .join('');

    container.innerHTML = `
      <div class="table-scroll">
        <table class="data-table">
          <thead>
            <tr>
              <th>${esc(s.colDateVara)}</th>
              <th>${esc(s.colTithi)}</th>
              <th>${esc(s.colNakshatra)}</th>
              <th>${esc(s.colGuruVen)}</th>
              <th></th>
            </tr>
          </thead>
          <tbody>${rowsHtml}</tbody>
        </table>
      </div>
    `;

    container.querySelectorAll('[data-date-idx]').forEach((row) => {
      row.addEventListener('click', () => {
        const picked = summary.passingDates[Number(row.dataset.dateIdx)];
        selectDateForStep2(picked);
      });
    });
  }

  function selectDateForStep2(result) {
    state.selectedDateResult = result;
    state.muhurthaReport = null;
    state.expandedWindowKey = null;
    recomputeCoupleCompatibility();
    renderStep2();
    goToStep(2);
  }

  // --- Step 2 Rendering & Actions ---
  function populateNakshatraSelects() {
    const options = V.NAKSHATRAS.map((n) => {
      const rNames = n.validRashis.map((r) => r.sanskritName).join('/');
      return `<option value="${esc(n.id)}">${n.number}. ${esc(n.displayName)} (${esc(rNames)})</option>`;
    }).join('');
    el('groomNakSelect').innerHTML = options;
    el('brideNakSelect').innerHTML = options;
    el('groomNakSelect').value = state.groomNakshatra.id;
    el('brideNakSelect').value = state.brideNakshatra.id;
  }

  function renderRashiChips(prefix, nakshatra, selectedRashi, onSelect) {
    el(`${prefix}RashiHint`).textContent =
      nakshatra.validRashis.length === 1
        ? `VALID JANMA RASHI (FIXED FOR ${nakshatra.displayName.toUpperCase()})`
        : `VALID JANMA RASHI (SELECT PADA RASHI FOR ${nakshatra.displayName.toUpperCase()})`;

    const group = el(`${prefix}RashiChips`);
    group.innerHTML = nakshatra.validRashis
      .map(
        (r) =>
          `<button type="button" class="chip ${r.id === selectedRashi.id ? 'active' : ''}" data-rashi="${esc(r.id)}">${esc(r.displayLabel)}</button>`
      )
      .join('');
    group.querySelectorAll('[data-rashi]').forEach((btn) => {
      btn.addEventListener('click', () => onSelect(V.rashiById(btn.dataset.rashi)));
    });
  }

  function recomputeCoupleCompatibility() {
    if (!state.selectedDateResult) return;
    state.coupleReport = V.evaluateCoupleCompatibility(
      state.selectedDateResult.date,
      state.selectedDateResult.nakshatra,
      state.selectedDateResult.moonRashi,
      state.groomNakshatra,
      state.groomRashi,
      state.brideNakshatra,
      state.brideRashi
    );
  }

  function renderStep2() {
    const selected = state.selectedDateResult;
    if (!selected) return;

    const s = t();
    el('step2TransitBanner').innerHTML = `
      <div>
        <strong>${esc(selected.date.formatShort())} &middot; ${esc(selected.date.varaSanskrit())}</strong>
        <span>Transit Moon: ${esc(selected.nakshatra.displayName)} (P${selected.nakshatraPada}) &middot; ${esc(selected.moonRashi.displayLabel)}</span>
        <span>Tithi: ${esc(selected.tithi.fullLabel)} &middot; Sunrise ${esc(selected.sunriseLocalText)}</span>
      </div>
      <button type="button" class="link-btn" id="changeDateInlineBtn">${esc(s.change)}</button>
    `;
    el('changeDateInlineBtn').addEventListener('click', () => goToStep(1));

    renderRashiChips('groom', state.groomNakshatra, state.groomRashi, (r) => {
      state.groomRashi = r;
      recomputeCoupleCompatibility();
      renderStep2();
    });
    renderRashiChips('bride', state.brideNakshatra, state.brideRashi, (r) => {
      state.brideRashi = r;
      recomputeCoupleCompatibility();
      renderStep2();
    });

    const report = state.coupleReport;
    if (!report) return;

    function partnerRow(p) {
      return `
        <tr>
          <td>
            <span class="cell-primary">${esc(p.role)}</span>
            <span class="cell-sub">${esc(p.janmaNakshatra.displayName)}</span>
            <span class="cell-sub">${esc(p.janmaRashi.sanskritName)}</span>
          </td>
          <td>
            <span class="cell-mono">${p.tarabala.index} &middot; ${esc(p.tarabala.name)}</span>
            <div style="margin:4px 0;"><span class="status-badge status-${p.tarabala.status}">${esc(localizedStatus(p.tarabala.status))}</span></div>
            <span class="cell-sub">${esc(p.tarabala.meaning)}</span>
          </td>
          <td>
            <span class="cell-mono">House ${p.chandrabala.houseFromJanma} / 12</span>
            <div style="margin:4px 0;"><span class="status-badge status-${p.chandrabala.status}">${esc(localizedStatus(p.chandrabala.status))}</span></div>
            <span class="cell-sub">${esc(p.chandrabala.description)}</span>
          </td>
        </tr>
      `;
    }

    el('coupleReportCard').innerHTML = `
      <div class="couple-card-header">
        <h3 class="card-title">${esc(s.step2Title)}</h3>
        <span class="status-badge status-${report.overallStatus}">${esc(localizedStatus(report.overallStatus))}</span>
      </div>
      <div class="table-scroll">
        <table class="data-table">
          <thead>
            <tr>
              <th>PARTNER</th>
              <th>TARABALA (1&ndash;9)</th>
              <th>CHANDRABALA (1&ndash;12)</th>
            </tr>
          </thead>
          <tbody>
            ${partnerRow(report.groom)}
            ${partnerRow(report.bride)}
          </tbody>
        </table>
      </div>
      <div class="couple-card-footer">
        Auspicious Taras: 2 Sampat, 4 Kshema, 6 Sadhaka, 8 Mitra, 9 Parama Mitra &middot; Auspicious Chandra: Houses 1, 3, 6, 7, 10, 11 (Avoid 8th Chandrashtama).
      </div>
    `;
  }

  // --- Step 3 Rendering & Actions ---
  function renderStep3Controls() {
    const selected = state.selectedDateResult;
    if (!selected) return;
    const ayanObj = E.AyanamshaType[state.ayanamshaId];
    const coupleBadge = state.coupleReport
      ? `<span class="status-badge status-${state.coupleReport.overallStatus}">${esc(localizedStatus(state.coupleReport.overallStatus))}</span>`
      : '';

    el('step3ContextBanner').innerHTML = `
      <div>
        <strong>${esc(selected.date.formatShort())} &middot; ${esc(state.location.name)}</strong>
        <span>${esc(ayanObj.displayName)} &middot; Placidus Houses &middot; ${esc(selected.nakshatra.displayName)}</span>
      </div>
      ${coupleBadge}
    `;

    el('startHourLabel').textContent = `FROM (${state.location.tzLabel})`;
    el('endHourLabel').textContent = `TO (${state.location.tzLabel})`;
    el('startHourVal').textContent = `${String(state.scanStartHour).padStart(2, '0')}:00`;
    el('endHourVal').textContent = `${String(state.scanEndHour).padStart(2, '0')}:00`;
    el('startHourDec').disabled = state.scanStartHour <= 0;
    el('startHourInc').disabled = state.scanStartHour + 1 >= state.scanEndHour;
    el('endHourDec').disabled = state.scanEndHour - 1 <= state.scanStartHour;
    el('endHourInc').disabled = state.scanEndHour >= 24;

    document.querySelectorAll('#step3View [data-hours]').forEach((btn) => {
      btn.classList.toggle('active', btn.dataset.hours === `${state.scanStartHour}-${state.scanEndHour}`);
    });
    document.querySelectorAll('#step3View [data-mindur]').forEach((btn) => {
      btn.classList.toggle('active', Number(btn.dataset.mindur) === state.minDurationMinutes);
    });
  }

  function runMuhurthaScan() {
    if (!state.selectedDateResult) return;
    renderStep3Controls();
    const btn = el('scanMuhurthaBtn');
    btn.disabled = true;
    btn.textContent = t().scanningMinutes;

    setTimeout(() => {
      const report = V.scanMuhurthaWindows(
        state.selectedDateResult.date,
        state.location,
        state.ayanamshaId,
        state.scanStartHour,
        state.scanEndHour,
        state.minDurationMinutes
      );
      state.muhurthaReport = report;
      state.expandedWindowKey = report.windows.length > 0 ? report.windows[0].startMinuteOfDay : null;
      btn.disabled = false;
      btn.textContent = t().scanMuhurthaCta;
      renderMuhurthaResults();
    }, 15);
  }

  function scoreClass(score) {
    if (score >= 3) return 'status-AUSPICIOUS';
    if (score >= 0) return 'status-MODERATE';
    return 'status-INAUSPICIOUS';
  }

  function renderMuhurthaResults() {
    const report = state.muhurthaReport;
    const diagCard = el('muhurthaDiagCard');
    const container = el('muhurthaResultsContainer');
    if (!report) return;

    const d = report.diagnostics;
    diagCard.classList.remove('hidden');
    diagCard.innerHTML = `
      <div class="diag-header">
        <span>Placidus Audit (${d.totalMinutesScanned} min scanned)</span>
        <span class="${report.windows.length > 0 ? 'txt-auspicious' : 'txt-caution'}" style="font-family:var(--font-mono);">
          ${report.windows.length} window(s) &ge;${report.minDurationMinutes}m
        </span>
      </div>
      <div class="diag-grid">
        <div class="metric-cell"><span class="metric-val ${d.passedPushkaraAndD60 > 0 ? 'txt-auspicious' : 'txt-dosha'}">${d.passedPushkaraAndD60}m</span><span class="metric-lbl">PUSHKARA+D60</span></div>
        <div class="metric-cell"><span class="metric-val ${d.passedSeventhCsl > 0 ? 'txt-auspicious' : 'txt-dosha'}">${d.passedSeventhCsl}m</span><span class="metric-lbl">7CSL 2/7/11</span></div>
        <div class="metric-cell"><span class="metric-val ${d.passedD60Chain > 0 ? 'txt-auspicious' : 'txt-dosha'}">${d.passedD60Chain}m</span><span class="metric-lbl">D60 CHAIN&ge;0</span></div>
        <div class="metric-cell"><span class="metric-val ${d.passedCleanHouses78 > 0 ? 'txt-auspicious' : 'txt-dosha'}">${d.passedCleanHouses78}m</span><span class="metric-lbl">CLEAN H7/H8</span></div>
      </div>
    `;

    if (report.windows.length === 0) {
      let hint = 'Try scanning the full 24-hour range (00:00–24:00) or selecting another Vivaha date from Step 1.';
      if (d.passedCleanHouses78 === 0) {
        hint = 'Placidus 7th or 8th house held a natural malefic across the entire selected hour span.';
      } else if (d.passedSeventhCsl === 0) {
        hint = 'No 7th Cusp Sub-Lord signified houses 2, 7, or 11 during this hour range.';
      } else if (d.passedD60Chain === 0) {
        hint = 'No 7th CSL achieved a non-negative 3-layer BPHS D60 Chain score in this window.';
      } else if (d.passedAllFour > 0 && d.passedAllFour < report.minDurationMinutes) {
        hint = `${d.passedAllFour} isolated minute(s) passed all 4 checks, shorter than the ${report.minDurationMinutes}-min minimum.`;
      }
      container.innerHTML = `
        <div class="empty-state">
          <h3>${esc(t().noWindowsTitle)} (&ge;${report.minDurationMinutes}m)</h3>
          <p>${esc(hint)}</p>
          <div style="display:flex; gap:10px; flex-wrap:wrap; justify-content:center;">
            ${report.startHour > 0 || report.endHour < 24 ? '<button type="button" class="secondary-btn" id="scanFullDayBtn">Scan 00:00&ndash;24:00</button>' : ''}
            <button type="button" class="primary-btn" id="pickAnotherDateBtn">Pick Another Date</button>
          </div>
        </div>
      `;
      const fullBtn = el('scanFullDayBtn');
      if (fullBtn) {
        fullBtn.addEventListener('click', () => {
          state.scanStartHour = 0;
          state.scanEndHour = 24;
          runMuhurthaScan();
        });
      }
      el('pickAnotherDateBtn').addEventListener('click', () => goToStep(1));
      return;
    }

    const s = t();
    const rowsHtml = report.windows
      .map((w) => {
        const isExpanded = state.expandAllForPrint || state.expandedWindowKey === w.startMinuteOfDay;
        const scoreLabel = w.d60Chain.totalScore > 0 ? `+${w.d60Chain.totalScore}` : `${w.d60Chain.totalScore}`;
        const h7Text = w.house7Planets.length === 0 ? 'Empty' : w.house7Planets.map((p) => p.displayName).join(', ');
        const h8Text = w.house8Planets.length === 0 ? 'Empty' : w.house8Planets.map((p) => p.displayName).join(', ');
        const deitiesText = w.lagnaD60Deities.map((dt) => `${dt.name} (#${dt.number})`).join(', ');
        const chainLayers = [w.d60Chain.planetLayer, w.d60Chain.starLordLayer, w.d60Chain.d9LordLayer]
          .map(
            (layer) => `
              <div class="chain-line">
                <span>${esc(layer.role)}: ${esc(layer.planet.displayName)} (${esc(E.formatDegMin(layer.longitude % 30))})</span>
                <span class="${layer.deity.isSaumya ? 'txt-auspicious' : 'txt-dosha'}" style="font-family:var(--font-mono); font-size:11.5px;">
                  ${esc(layer.deity.name)} #${layer.deity.number} (${layer.deity.isSaumya ? '+1 Saumya' : '-1 Krura'})
                </span>
              </div>`
          )
          .join('');

        return `
          <tr class="clickable-row" data-win-key="${w.startMinuteOfDay}">
            <td>
              <span class="cell-mono txt-primary">${esc(w.timeRangeText)}</span>
              <span class="cell-sub txt-auspicious">${w.durationMinutes} min &middot; H7/H8 &#10003;</span>
            </td>
            <td>
              <span class="cell-primary">${esc(w.lagnaRashi.sanskritName)} &middot; D9 ${esc(w.lagnaNavamsha.navamshaRashi.shortCode)} (#${w.lagnaNavamsha.navamshaInSign})</span>
              <span class="cell-sub">D60: ${esc(w.representativeLagnaD60.name)} (#${w.representativeLagnaD60.number})</span>
            </td>
            <td>
              <span class="cell-primary">${esc(w.seventhCsl.displayName)}</span>
              <span class="cell-sub txt-auspicious">H: ${esc(w.seventhCslSignification.vivahaMatches.join(','))}</span>
            </td>
            <td style="text-align:right; vertical-align:middle;">
              <span class="score-badge ${scoreClass(w.d60Chain.totalScore)}">${scoreLabel}</span>
            </td>
          </tr>
          ${
            isExpanded
              ? `<tr class="audit-row">
                  <td colspan="4">
                    <div class="audit-box">
                      <div class="audit-section">
                        <strong>Lagna &middot; Pushkara Navamsha &middot; BPHS D60</strong>
                        <div>${esc(w.lagnaSpanText)} &middot; Pushkara Navamsha #${w.lagnaNavamsha.navamshaInSign} (${esc(w.lagnaNavamsha.navamshaRashi.displayLabel)}) &middot; Saumya D60: ${esc(deitiesText)}</div>
                      </div>
                      <div class="audit-section">
                        <strong>KP 7th Cusp (${esc(w.seventhCuspRashi.shortCode)} ${esc(E.formatDegMin(w.seventhCuspDeg % 30))})</strong>
                        <div>7th CSL: ${esc(w.seventhCsl.displayName)} (Star Lord: ${esc(w.seventhCslSignification.starLord.displayName)}) &middot; All Signified Houses: [${esc(w.seventhCslSignification.allSignifiedHouses.join(', '))}] &middot; Vivaha Matches: [${esc(w.seventhCslSignification.vivahaMatches.join(', '))}]</div>
                      </div>
                      <div class="audit-section">
                        <strong>7th CSL 3-Layer BPHS D60 Chain (Score: ${scoreLabel})</strong>
                        ${chainLayers}
                      </div>
                      <div class="audit-section">
                        <strong>Placidus 7th &amp; 8th House Purity (No Su/Ma/Sa/Ra/Ke)</strong>
                        <div>House 7: ${esc(h7Text)} &middot; House 8: ${esc(h8Text)} &middot; Verified Free of Natural Malefics</div>
                      </div>
                    </div>
                  </td>
                </tr>`
              : ''
          }
        `;
      })
      .join('');

    container.innerHTML = `
      <div class="table-scroll">
        <table class="data-table">
          <thead>
            <tr>
              <th>${esc(s.colWindow)} (${esc(state.location.tzLabel)})</th>
              <th>${esc(s.colLagna)}</th>
              <th>${esc(s.col7thCsl)}</th>
              <th style="text-align:right;">${esc(s.colD60)}</th>
            </tr>
          </thead>
          <tbody>${rowsHtml}</tbody>
        </table>
      </div>
    `;

    container.querySelectorAll('[data-win-key]').forEach((row) => {
      row.addEventListener('click', () => {
        const key = Number(row.dataset.winKey);
        state.expandedWindowKey = state.expandedWindowKey === key ? null : key;
        renderMuhurthaResults();
      });
    });
  }

  // --- PDF / Print Export ---
  function buildPrintReportHeader() {
    const selected = state.selectedDateResult;
    const report = state.muhurthaReport;
    const couple = state.coupleReport;
    if (!selected || !report) return;

    const ayanObj = E.AyanamshaType[state.ayanamshaId];
    const d = report.diagnostics;
    const coupleHtml = couple
      ? `<div><strong>Couple:</strong> Groom ${esc(couple.groom.janmaNakshatra.displayName)} (${esc(couple.groom.janmaRashi.sanskritName)}) &mdash; Tara ${couple.groom.tarabala.index} ${esc(couple.groom.tarabala.name)}, Chandra H${couple.groom.chandrabala.houseFromJanma} &middot; Bride ${esc(couple.bride.janmaNakshatra.displayName)} (${esc(couple.bride.janmaRashi.sanskritName)}) &mdash; Tara ${couple.bride.tarabala.index} ${esc(couple.bride.tarabala.name)}, Chandra H${couple.bride.chandrabala.houseFromJanma} (${esc(localizedStatus(couple.overallStatus))})</div>`
      : '';

    el('printReportHeader').innerHTML = `
      <h2>${esc(t().appName)} &mdash; Vedic Muhurtha Report</h2>
      <div class="print-report-meta">
        <div><strong>Date:</strong> ${esc(selected.date.formatShort())} (${esc(selected.date.varaSanskrit())}) &middot; <strong>Tithi:</strong> ${esc(selected.tithi.fullLabel)} &middot; <strong>Nakshatra:</strong> ${esc(selected.nakshatra.displayName)} (P${selected.nakshatraPada}) &middot; <strong>Sunrise:</strong> ${esc(selected.sunriseLocalText)}</div>
        <div><strong>Location:</strong> ${esc(state.location.name)} (${esc(E.formatCoordinates(state.location))}) &middot; <strong>Ayanamsha:</strong> ${esc(ayanObj.displayName)} &middot; <strong>Span:</strong> ${String(report.startHour).padStart(2, '0')}:00&ndash;${String(report.endHour).padStart(2, '0')}:00 ${esc(state.location.tzLabel)}</div>
        ${coupleHtml}
        <div><strong>Placidus Audit:</strong> ${d.totalMinutesScanned} min scanned &middot; Pushkara+D60: ${d.passedPushkaraAndD60}m &middot; 7th CSL 2/7/11: ${d.passedSeventhCsl}m &middot; D60 Chain&ge;0: ${d.passedD60Chain}m &middot; Clean H7/H8: ${d.passedCleanHouses78}m &middot; Passing windows (&ge;${report.minDurationMinutes}m): ${report.windows.length}</div>
      </div>
    `;
  }

  function exportMuhurthaPdf() {
    if (!state.selectedDateResult || !state.muhurthaReport) return;
    buildPrintReportHeader();
    state.expandAllForPrint = true;
    renderMuhurthaResults();

    const restore = () => {
      state.expandAllForPrint = false;
      renderMuhurthaResults();
    };

    window.addEventListener('afterprint', restore, { once: true });
    window.print();
    setTimeout(() => {
      if (state.expandAllForPrint) restore();
    }, 1500);
  }

  // --- Live Worldwide Place Search (Open-Meteo Geocoding API) ---
  function resolveTimezoneOffset(ianaTz, longitude) {
    if (ianaTz && typeof Intl !== 'undefined' && Intl.DateTimeFormat) {
      try {
        const parts = new Intl.DateTimeFormat('en-US', {
          timeZone: ianaTz,
          timeZoneName: 'shortOffset'
        }).formatToParts(new Date());
        const tzPart = parts.find((p) => p.type === 'timeZoneName');
        if (tzPart && tzPart.value) {
          const match = tzPart.value.match(/GMT([+-])(\d{1,2})(?::(\d{2}))?/i);
          if (match) {
            const sign = match[1] === '-' ? -1 : 1;
            const hrs = Number(match[2]);
            const mins = Number(match[3] || 0);
            const offset = sign * (hrs + mins / 60);
            const abbr = ianaTz === 'Asia/Kolkata' ? 'IST' : tzPart.value.replace('GMT', 'UTC');
            return { offset: Math.round(offset * 2) / 2, label: abbr };
          }
          if (/^GMT$/i.test(tzPart.value)) {
            return { offset: 0, label: 'UTC' };
          }
        }
      } catch (_) {
        // fallback below
      }
    }
    const approx = Math.max(-12, Math.min(14, Math.round((longitude / 15) * 2) / 2));
    return { offset: approx, label: approx === 0 ? 'UTC' : `UTC${approx > 0 ? '+' : ''}${approx}` };
  }

  function handlePlaceSearchInput(rawQuery) {
    const query = rawQuery.trim();
    const statusEl = el('locSearchStatus');
    const resultsEl = el('locSearchResults');

    if (searchDebounceTimer) clearTimeout(searchDebounceTimer);
    if (searchAbortController) {
      searchAbortController.abort();
      searchAbortController = null;
    }

    if (query.length < 2) {
      statusEl.classList.add('hidden');
      resultsEl.classList.add('hidden');
      resultsEl.innerHTML = '';
      return;
    }

    statusEl.textContent = t().searchingPlaces;
    statusEl.classList.remove('hidden');
    resultsEl.classList.add('hidden');

    searchDebounceTimer = setTimeout(() => {
      const controller = new AbortController();
      searchAbortController = controller;
      const url = `https://geocoding-api.open-meteo.com/v1/search?name=${encodeURIComponent(query)}&count=8&language=en&format=json`;

      fetch(url, { signal: controller.signal })
        .then((res) => {
          if (!res.ok) throw new Error('Geocoding failed');
          return res.json();
        })
        .then((data) => {
          const list = Array.isArray(data && data.results) ? data.results : [];
          if (list.length === 0) {
            statusEl.textContent = t().noPlacesFound;
            resultsEl.classList.add('hidden');
            resultsEl.innerHTML = '';
            return;
          }

          statusEl.classList.add('hidden');
          resultsEl.classList.remove('hidden');
          resultsEl.innerHTML = list
            .map((item, idx) => {
              const placeTitle = [item.name, item.admin1, item.country].filter(Boolean).join(', ');
              const tzInfo = resolveTimezoneOffset(item.timezone, Number(item.longitude));
              const coords = `${Number(item.latitude).toFixed(4)}°, ${Number(item.longitude).toFixed(4)}° · ${tzInfo.label}`;
              return `
                <button type="button" class="search-result-item" data-search-idx="${idx}">
                  <span class="search-result-title">${esc(placeTitle)}</span>
                  <span class="search-result-meta">${esc(coords)}</span>
                </button>
              `;
            })
            .join('');

          resultsEl.querySelectorAll('[data-search-idx]').forEach((btn) => {
            btn.addEventListener('click', () => {
              const picked = list[Number(btn.dataset.searchIdx)];
              if (!picked) return;
              const tzInfo = resolveTimezoneOffset(picked.timezone, Number(picked.longitude));
              const displayName = picked.admin1 ? `${picked.name}, ${picked.admin1}` : picked.name;
              el('locNameInput').value = displayName;
              el('locLatInput').value = Number(picked.latitude).toFixed(4);
              el('locLonInput').value = Number(picked.longitude).toFixed(4);
              el('locTzInput').value = tzInfo.offset;
              el('locTzLabelInput').value = tzInfo.label;
              el('locErrorText').classList.add('hidden');
              resultsEl.classList.add('hidden');
              statusEl.classList.add('hidden');
              el('locSearchInput').value = '';
              renderCityPresets();
            });
          });
        })
        .catch((err) => {
          if (err && err.name === 'AbortError') return;
          statusEl.textContent = t().placeSearchOffline;
          statusEl.classList.remove('hidden');
          resultsEl.classList.add('hidden');
        });
    }, 320);
  }

  // --- Location Modal ---
  function openLocationModal() {
    el('locNameInput').value = state.location.name;
    el('locLatInput').value = state.location.latitude;
    el('locLonInput').value = state.location.longitude;
    el('locTzInput').value = state.location.tzOffsetHours;
    el('locTzLabelInput').value = state.location.tzLabel;
    el('locSearchInput').value = '';
    el('locSearchStatus').classList.add('hidden');
    el('locSearchResults').classList.add('hidden');
    el('locSearchResults').innerHTML = '';
    el('locErrorText').classList.add('hidden');
    renderCityPresets();
    el('locationModal').classList.remove('hidden');
  }

  function renderCityPresets() {
    const activeName = el('locNameInput').value.trim();
    const row = el('cityPresetsRow');
    row.innerHTML = E.LOCATION_PRESETS.map(
      (p) => `<button type="button" class="chip ${p.name === activeName ? 'active' : ''}" data-city="${esc(p.name)}">${esc(p.name)}</button>`
    ).join('');
    row.querySelectorAll('[data-city]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const preset = E.LOCATION_PRESETS.find((p) => p.name === btn.dataset.city);
        if (!preset) return;
        el('locNameInput').value = preset.name;
        el('locLatInput').value = preset.latitude;
        el('locLonInput').value = preset.longitude;
        el('locTzInput').value = preset.tzOffsetHours;
        el('locTzLabelInput').value = preset.tzLabel;
        el('locErrorText').classList.add('hidden');
        renderCityPresets();
      });
    });
  }

  function applyLocation() {
    const name = el('locNameInput').value.trim() || 'Custom Location';
    const lat = Number(el('locLatInput').value);
    const lon = Number(el('locLonInput').value);
    const tz = Number(el('locTzInput').value);
    const tzLabel = el('locTzLabelInput').value.trim() || 'UTC';
    const errEl = el('locErrorText');

    if (Number.isNaN(lat) || lat < -66 || lat > 66) {
      errEl.textContent = 'Latitude must be between -66 and +66 for Placidus houses.';
      errEl.classList.remove('hidden');
      return;
    }
    if (Number.isNaN(lon) || lon < -180 || lon > 180) {
      errEl.textContent = 'Longitude must be between -180 and +180.';
      errEl.classList.remove('hidden');
      return;
    }
    if (Number.isNaN(tz) || tz < -12 || tz > 14) {
      errEl.textContent = 'UTC offset must be between -12 and +14 hours.';
      errEl.classList.remove('hidden');
      return;
    }

    state.location = { name, latitude: lat, longitude: lon, tzOffsetHours: tz, tzLabel };
    state.muhurthaReport = null;
    el('locationModal').classList.add('hidden');
    renderStep1Controls();
    runDateScan();
  }

  // --- Wire Events ---
  function bindEvents() {
    el('langSelect').addEventListener('change', (e) => setLanguage(e.target.value));
    el('themeToggleBtn').addEventListener('click', toggleTheme);
    el('installBtn').addEventListener('click', handleInstallClick);
    if (isStandaloneMode()) el('installBtn').classList.add('hidden');

    [1, 2, 3].forEach((n) => {
      el(`stepTab${n}`).addEventListener('click', () => goToStep(n));
    });

    el('toggleRulesBtn').addEventListener('click', () => {
      const box = el('rulesInfoBox');
      const hidden = box.classList.toggle('hidden');
      el('toggleRulesBtn').setAttribute('aria-expanded', String(!hidden));
    });

    el('startDateInput').addEventListener('change', (e) => {
      state.startDate = E.CivilDate.fromIso(e.target.value);
      if (state.endDate.compareTo(state.startDate) < 0) {
        state.endDate = state.startDate.plusDays(30);
      }
      renderStep1Controls();
    });

    el('endDateInput').addEventListener('change', (e) => {
      const picked = E.CivilDate.fromIso(e.target.value);
      state.endDate = picked.compareTo(state.startDate) < 0 ? state.startDate : picked;
      renderStep1Controls();
    });

    document.querySelectorAll('#step1View [data-span]').forEach((btn) => {
      btn.addEventListener('click', () => {
        state.endDate = state.startDate.plusDays(Number(btn.dataset.span));
        renderStep1Controls();
        runDateScan();
      });
    });

    el('ayanLahiriBtn').addEventListener('click', () => {
      state.ayanamshaId = 'LAHIRI';
      state.muhurthaReport = null;
      renderStep1Controls();
      runDateScan();
    });
    el('ayanKpBtn').addEventListener('click', () => {
      state.ayanamshaId = 'KP';
      state.muhurthaReport = null;
      renderStep1Controls();
      runDateScan();
    });

    el('includeSundayToggle').addEventListener('change', (e) => {
      state.includeSunday = e.target.checked;
      runDateScan();
    });

    el('scanDatesBtn').addEventListener('click', runDateScan);

    // Location modal
    el('openLocationBtn').addEventListener('click', openLocationModal);
    el('locSearchInput').addEventListener('input', (e) => handlePlaceSearchInput(e.target.value));
    el('closeLocationModalBtn').addEventListener('click', () => el('locationModal').classList.add('hidden'));
    el('cancelLocationBtn').addEventListener('click', () => el('locationModal').classList.add('hidden'));
    el('applyLocationBtn').addEventListener('click', applyLocation);

    // Install modal
    el('closeInstallModalBtn').addEventListener('click', () => el('installModal').classList.add('hidden'));
    el('installModalOkBtn').addEventListener('click', () => el('installModal').classList.add('hidden'));

    // Step 2
    el('groomNakSelect').addEventListener('change', (e) => {
      state.groomNakshatra = V.nakshatraById(e.target.value);
      if (!state.groomNakshatra.validRashis.some((r) => r.id === state.groomRashi.id)) {
        state.groomRashi = state.groomNakshatra.validRashis[0];
      }
      recomputeCoupleCompatibility();
      renderStep2();
    });

    el('brideNakSelect').addEventListener('change', (e) => {
      state.brideNakshatra = V.nakshatraById(e.target.value);
      if (!state.brideNakshatra.validRashis.some((r) => r.id === state.brideRashi.id)) {
        state.brideRashi = state.brideNakshatra.validRashis[0];
      }
      recomputeCoupleCompatibility();
      renderStep2();
    });

    el('step2BackBtn').addEventListener('click', () => goToStep(1));
    el('proceedStep3Btn').addEventListener('click', () => {
      goToStep(3);
      runMuhurthaScan();
    });

    // Step 3
    el('startHourDec').addEventListener('click', () => {
      state.scanStartHour = Math.max(0, state.scanStartHour - 1);
      renderStep3Controls();
    });
    el('startHourInc').addEventListener('click', () => {
      state.scanStartHour = Math.min(state.scanEndHour - 1, state.scanStartHour + 1);
      renderStep3Controls();
    });
    el('endHourDec').addEventListener('click', () => {
      state.scanEndHour = Math.max(state.scanStartHour + 1, state.scanEndHour - 1);
      renderStep3Controls();
    });
    el('endHourInc').addEventListener('click', () => {
      state.scanEndHour = Math.min(24, state.scanEndHour + 1);
      renderStep3Controls();
    });

    document.querySelectorAll('#step3View [data-hours]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const [s, e] = btn.dataset.hours.split('-').map(Number);
        state.scanStartHour = s;
        state.scanEndHour = e;
        runMuhurthaScan();
      });
    });

    document.querySelectorAll('#step3View [data-mindur]').forEach((btn) => {
      btn.addEventListener('click', () => {
        state.minDurationMinutes = Number(btn.dataset.mindur);
        runMuhurthaScan();
      });
    });

    el('step3BackBtn').addEventListener('click', () => goToStep(2));
    el('scanMuhurthaBtn').addEventListener('click', runMuhurthaScan);
    el('exportPdfBtn').addEventListener('click', exportMuhurthaPdf);

    // Register Service Worker for offline PWA support & seamless auto-updates
    if ('serviceWorker' in navigator && (location.protocol === 'https:' || location.hostname === 'localhost')) {
      window.addEventListener('load', () => {
        navigator.serviceWorker.register('./sw.js', { updateViaCache: 'none' }).then((reg) => {
          reg.update().catch(() => {});
        }).catch(() => {});
      });
    }
  }

  // --- Init ---
  initTheme();
  initLanguage();
  populateNakshatraSelects();
  renderStep1Controls();
  renderSteps();
  bindEvents();
  runDateScan();
})();
