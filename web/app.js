(function () {
  'use strict';

  const E = window.VivahaEphemeris;
  const V = window.VivahaVedic;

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
    expandedWindowKey: null
  };

  let deferredInstallPrompt = null;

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
    const btn = el('scanDatesBtn');
    btn.disabled = true;
    btn.textContent = 'Computing Ephemeris...';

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
      btn.textContent = 'Scan Auspicious Dates';
      renderDateScanResults();
    }, 10);
  }

  function renderDateScanResults() {
    const summary = state.dateScanSummary;
    const strip = el('dateSummaryStrip');
    const container = el('dateResultsContainer');
    if (!summary) return;

    strip.classList.remove('hidden');
    strip.innerHTML = `
      <div class="metric-cell"><span class="metric-val">${summary.totalDaysScanned}d</span><span class="metric-lbl">SCANNED</span></div>
      <div class="metric-cell"><span class="metric-val txt-auspicious">${summary.passingDates.length}</span><span class="metric-lbl">PASSED</span></div>
      <div class="metric-cell"><span class="metric-val">-${summary.excludedByVara}</span><span class="metric-lbl">VARA</span></div>
      <div class="metric-cell"><span class="metric-val txt-caution">-${summary.excludedByCombustion}</span><span class="metric-lbl">COMBUST</span></div>
      <div class="metric-cell"><span class="metric-val">-${summary.excludedByTithiOrNakshatra}</span><span class="metric-lbl">TITHI/NAK</span></div>
    `;

    if (summary.passingDates.length === 0) {
      const reason =
        summary.excludedByCombustion > summary.totalDaysScanned / 3
          ? `Guru (&lt;11&deg;) or Shukra (&lt;10&deg;) combustion (Moudhya) excluded ${summary.excludedByCombustion} days in this window.`
          : 'No date combined a qualifying Vara, Vivaha Tithi, and Vivaha Nakshatra without combustion.';
      container.innerHTML = `
        <div class="empty-state">
          <h3>No Vivaha Dates in This Span</h3>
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
              <th>DATE / VARA</th>
              <th>TITHI</th>
              <th>NAKSHATRA</th>
              <th>GURU / VEN</th>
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

    el('step2TransitBanner').innerHTML = `
      <div>
        <strong>${esc(selected.date.formatShort())} &middot; ${esc(selected.date.varaSanskrit())}</strong>
        <span>Transit Moon: ${esc(selected.nakshatra.displayName)} (P${selected.nakshatraPada}) &middot; ${esc(selected.moonRashi.displayLabel)}</span>
        <span>Tithi: ${esc(selected.tithi.fullLabel)} &middot; Sunrise ${esc(selected.sunriseLocalText)}</span>
      </div>
      <button type="button" class="link-btn" id="changeDateInlineBtn">Change</button>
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
            <div style="margin:4px 0;"><span class="status-badge status-${p.tarabala.status}">${V.statusLabel(p.tarabala.status)}</span></div>
            <span class="cell-sub">${esc(p.tarabala.meaning)}</span>
          </td>
          <td>
            <span class="cell-mono">House ${p.chandrabala.houseFromJanma} / 12</span>
            <div style="margin:4px 0;"><span class="status-badge status-${p.chandrabala.status}">${V.statusLabel(p.chandrabala.status)}</span></div>
            <span class="cell-sub">${esc(p.chandrabala.description)}</span>
          </td>
        </tr>
      `;
    }

    el('coupleReportCard').innerHTML = `
      <div class="couple-card-header">
        <h3 class="card-title">Tarabala &amp; Chandrabala</h3>
        <span class="status-badge status-${report.overallStatus}">${V.statusLabel(report.overallStatus)}</span>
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
      ? `<span class="status-badge status-${state.coupleReport.overallStatus}">${V.statusLabel(state.coupleReport.overallStatus)}</span>`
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
    btn.textContent = 'Scanning Minutes...';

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
      btn.textContent = 'Scan Placidus Windows';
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
          <h3>No &ge;${report.minDurationMinutes}-Min Windows Found</h3>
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

    const rowsHtml = report.windows
      .map((w) => {
        const isExpanded = state.expandedWindowKey === w.startMinuteOfDay;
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
              <th>WINDOW (${esc(state.location.tzLabel)})</th>
              <th>LAGNA &middot; D9 &middot; D60</th>
              <th>7TH CSL</th>
              <th style="text-align:right;">D60</th>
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

  // --- Location Modal ---
  function openLocationModal() {
    el('locNameInput').value = state.location.name;
    el('locLatInput').value = state.location.latitude;
    el('locLonInput').value = state.location.longitude;
    el('locTzInput').value = state.location.tzOffsetHours;
    el('locTzLabelInput').value = state.location.tzLabel;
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

    // Register Service Worker for offline PWA support
    if ('serviceWorker' in navigator && (location.protocol === 'https:' || location.hostname === 'localhost')) {
      window.addEventListener('load', () => {
        navigator.serviceWorker.register('./sw.js').catch(() => {});
      });
    }
  }

  // --- Init ---
  initTheme();
  populateNakshatraSelects();
  renderStep1Controls();
  renderSteps();
  bindEvents();
  runDateScan();
})();
