/**
 * Arunodaya Studio — Complete Muhurtha Engine PWA Controller
 * 9 Profiles · Global Settings · 4-Step Workflow · Shortlist Tray · Swastishree PDF Patrika
 */
(function () {
  'use strict';

  const E = window.VivahaEphemeris;
  const V = window.VivahaVedic;
  const S = window.ArunodayaSuite;
  const I = window.ArunodayaI18n;
  const JP = window.JanmaPatrika;

  function esc(val) {
    return String(val == null ? '' : val)
      .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
  }

  const today = E.CivilDate.today(5.5);
  const state = {
    section: 'MUHURTHA',
    step: 1,
    horoscope: {
      stage: 1,
      name: '',
      fatherName: '',
      motherName: '',
      gotra: '',
      genderId: 'UNSPECIFIED',
      birthDateIso: today.formatIso(),
      birthTime: '06:30',
      birthPlace: E.LOCATION_PRESETS[0],
      useParchment: true
    },
    lang: localStorage.getItem('arunodaya_lang') || 'en',
    masaSystem: localStorage.getItem('arunodaya_masa') || 'AMANTA',
    ayanamshaId: 'LAHIRI',
    location: E.LOCATION_PRESETS[0],
    profileId: 'VIVAHA',
    participants: S.defaultParticipantsFor(S.profileById('VIVAHA')),
    readiness: [],
    startDate: today,
    endDate: today.plusDays(60),
    includeSunday: false,
    hideBadChandra: false,
    sortKey: 'DATE',
    dateSummary: null,
    selectedDate: null,
    strictPanchaka: true,
    scanStartHour: 5,
    scanEndHour: 21,
    minDuration: 4,
    lagnaReport: null,
    shortlist: [],
    meta: { yajamanaName: '', gotra: '', venueCity: E.LOCATION_PRESETS[0].name, signature: 'Arunodaya Studio — Jyotisha Acharya' }
  };

  function fontClass() {
    return state.lang === 'kn' ? 'font-kn' : state.lang === 'sa' ? 'font-sa' : 'font-en';
  }

  function profileTitle(p) {
    return state.lang === 'kn' ? p.kn : state.lang === 'sa' ? p.sa : p.en;
  }

  function statusBadge(status, label) {
    const cls = status === 'AUSPICIOUS' ? 'badge-ok' : status === 'MODERATE' ? 'badge-warn' : 'badge-bad';
    return `<span class="badge ${cls}">${esc(label || V.statusLabel(status))}</span>`;
  }

  function refreshHeader() {
    const tr = I.t(state.lang);
    document.getElementById('brandTitle').textContent = tr.brand;
    document.getElementById('brandSubtitle').textContent = tr.subtitle;
    document.getElementById('locationLabel').textContent = state.location.name;
    document.getElementById('ayanLabel').textContent = state.ayanamshaId === 'LAHIRI' ? 'Lahiri' : 'KP';
    document.getElementById('masaLabel').textContent = state.masaSystem === 'AMANTA' ? 'Amanta' : 'Purnimanta';

    const isHoroscope = state.section === 'HOROSCOPE';
    const mBtn = document.getElementById('modeMuhurthaBtn');
    const hBtn = document.getElementById('modeHoroscopeBtn');
    if (mBtn) {
      mBtn.textContent = tr.modeMuhurtha || 'Muhurtha Suite';
      mBtn.classList.toggle('active', !isHoroscope);
      mBtn.setAttribute('aria-selected', String(!isHoroscope));
    }
    if (hBtn) {
      hBtn.textContent = tr.modeHoroscope || 'One Page Horoscope';
      hBtn.classList.toggle('active', isHoroscope);
      hBtn.setAttribute('aria-selected', String(isHoroscope));
    }

    const stepperEl = document.getElementById('muhurthaStepper');
    if (stepperEl) stepperEl.classList.toggle('hidden', isHoroscope);

    document.querySelectorAll('[data-lang]').forEach((b) => b.classList.toggle('active', b.dataset.lang === state.lang));
    [1, 2, 3, 4].forEach((n) => {
      const btn = document.getElementById('stepTab' + n);
      btn.textContent = n === 4 && state.shortlist.length ? `${tr.steps[3]} (${state.shortlist.length})` : tr.steps[n - 1];
      btn.classList.toggle('active', !isHoroscope && state.step === n);
      if (n === 3) btn.disabled = !state.selectedDate;
      document.getElementById('step' + n + 'View').classList.toggle('active', !isHoroscope && state.step === n);
    });

    const hpView = document.getElementById('horoscopeView');
    if (hpView) hpView.classList.toggle('active', isHoroscope);

    const tray = document.getElementById('shortlistTray');
    const showTray = !isHoroscope && state.step === 3 && state.shortlist.length >= 0;
    tray.classList.toggle('hidden', !showTray);
    document.getElementById('trayCount').textContent = `Selected Muhurthas: ${state.shortlist.length}`;
  }

  function computeReadiness() {
    state.readiness = S.evaluateYajamanaReadiness(state.participants, state.startDate, state.location, state.ayanamshaId);
  }

  function runDateScan() {
    computeReadiness();
    const profile = S.profileById(state.profileId);
    state.dateSummary = S.scanPersonalizedDates(
      profile, state.readiness, state.startDate, state.endDate,
      state.location, state.ayanamshaId, state.masaSystem, state.includeSunday, state.hideBadChandra
    );
  }

  function runLagnaScan() {
    if (!state.selectedDate) return;
    const profile = S.profileById(state.profileId);
    state.lagnaReport = S.scanExactMuhurthaWindows(
      profile, state.selectedDate, state.readiness, state.location, state.ayanamshaId,
      state.masaSystem, state.strictPanchaka, state.scanStartHour, state.scanEndHour, state.minDuration
    );
  }

  function goToStep(step) {
    if (step === 3 && !state.selectedDate) return;
    state.step = step;
    if (step === 2 && !state.dateSummary) runDateScan();
    if (step === 3 && state.selectedDate && !state.lagnaReport) runLagnaScan();
    render();
  }

  function renderStep1() {
    const el = document.getElementById('step1View');
    const tr = I.t(state.lang);
    const active = S.profileById(state.profileId);
    computeReadiness();

    const profileCards = S.PROFILES.map((p) => `
      <button type="button" class="profile-card ${p.id === state.profileId ? 'selected' : ''}" data-profile="${p.id}">
        <div class="p-title ${fontClass()}">${esc(profileTitle(p))}</div>
        <div class="p-role">${esc(p.participantLabel)}</div>
        <div class="p-meta">${esc(p.summary)}</div>
      </button>
    `).join('');

    const participantCards = state.participants.map((p, idx) => {
      const r = state.readiness[idx];
      const nakObj = V.nakshatraById(p.nakId);
      const nakOpts = V.NAKSHATRAS.map((n) => `<option value="${n.id}" ${n.id === p.nakId ? 'selected' : ''}>${n.number}. ${n.displayName}</option>`).join('');
      const rashiOpts = nakObj.validRashis.map((ra) => `<option value="${ra.id}" ${ra.id === p.rashiId ? 'selected' : ''}>${ra.displayLabel}</option>`).join('');
      return `
        <div class="card">
          <div class="row between">
            <h3>${esc(p.role)} Details</h3>
            <div class="row">
              <button type="button" class="btn-chip ${!p.useBirth ? 'active' : ''}" data-pmode="${idx}:nak">Nakshatra</button>
              <button type="button" class="btn-chip ${p.useBirth ? 'active' : ''}" data-pmode="${idx}:birth">Birth Chart</button>
            </div>
          </div>
          <div class="grid-2" style="margin-top:8px">
            <label class="field">${esc(p.role)} Name (optional)
              <input class="input" data-pname="${idx}" value="${esc(p.name)}" placeholder="Enter full name" />
            </label>
            ${p.useBirth ? `
              <label class="field">Birth Date
                <input type="date" class="input" data-pbdate="${idx}" value="${esc(p.birthDateIso)}" />
              </label>
              <label class="field">Birth Time
                <input type="time" class="input" data-pbtime="${idx}" value="${esc(p.birthTime)}" />
              </label>
              <label class="field">Birth Place
                <select class="input" data-pbplace="${idx}">
                  ${E.LOCATION_PRESETS.map((loc, li) => `<option value="${li}" ${loc.name === p.birthPlace.name ? 'selected' : ''}>${esc(loc.name)}</option>`).join('')}
                </select>
              </label>
              <label class="field">Father's Name (optional)
                <input class="input" data-pfather="${idx}" value="${esc(p.fatherName || '')}" placeholder="Father's name" />
              </label>
              <label class="field">Mother's Name (optional)
                <input class="input" data-pmother="${idx}" value="${esc(p.motherName || '')}" placeholder="Mother's name" />
              </label>
              <label class="field">Child Gender (for Patrika)
                <select class="input" data-pgender="${idx}">
                  ${Object.values(JP.CHILD_GENDERS).map((g) => `<option value="${g.id}" ${(p.genderId || 'UNSPECIFIED') === g.id ? 'selected' : ''}>${esc(g.label)}</option>`).join('')}
                </select>
              </label>
            ` : `
              <label class="field">Janma Nakshatra
                <select class="input" data-pnak="${idx}">${nakOpts}</select>
              </label>
              <label class="field">Valid Janma Rashi
                <select class="input" data-prashi="${idx}">${rashiOpts}</select>
              </label>
            `}
          </div>
          ${r && r.natalChart ? `<p class="muted" style="margin-top:8px;color:var(--maroon)">Auto-calculated: <strong>${esc(r.natalChart.janmaNakshatra.displayName)}</strong> (P${r.natalChart.janmaNakshatraPada}) · ${esc(r.natalChart.janmaRashi.sanskritName)} · Lagna ${esc(r.natalChart.janmaLagnaRashi.sanskritName)} ${esc(E.formatDegMin(r.natalChart.janmaLagnaDeg % 30))}</p>` : ''}
          ${p.useBirth ? `
            <div style="margin-top:10px">
              <button type="button" class="btn-outline" style="width:100%" data-jp-preview="${idx}">
                Preview &amp; Download Matchmaking PDF
              </button>
            </div>
          ` : `
            <div style="margin-top:10px">
              <button type="button" class="btn-outline" style="width:100%" data-pmode="${idx}:birth">
                Enter Birth Chart &amp; Parents for Janma Patrika PDF
              </button>
            </div>
          `}
        </div>
      `;
    }).join('');

    const readinessHtml = state.readiness.map((r) => `
      <div style="border:1px solid var(--border);border-radius:10px;padding:10px;background:#FFFDFB;margin-top:8px">
        <div class="row between">
          <strong>${esc(r.displayLabel)}: ${esc(r.janmaNakshatra.displayName)} · ${esc(r.janmaRashi.displayLabel)}</strong>
          ${r.activeDasha ? `<span class="badge badge-ok">Dasha: ${esc(r.activeDasha.summary)}</span>` : ''}
        </div>
        <p class="muted" style="margin-top:4px">Avoid Ashtama Chandra (Moon in <strong>${esc(r.eighthRashi.sanskritName)}</strong>): ${r.upcomingAshtamaDates.slice(0, 5).map((d) => `<span class="badge badge-bad" style="margin-right:4px">${esc(d.formatShort())}</span>`).join('') || 'None in next 30d'}</p>
      </div>
    `).join('');

    el.innerHTML = `
      <div class="card">
        <h2 class="${fontClass()}">${esc(tr.step1Title)}</h2>
        <p class="muted">Select one of the 9 modular Shastric Muhurtha profiles.</p>
        <div class="profile-grid" style="margin-top:12px">${profileCards}</div>
      </div>
      ${participantCards}
      <div class="card card-warm">
        <h3>Yajamana Readiness Card · ${esc(active.en)}</h3>
        ${readinessHtml}
      </div>
      <button type="button" class="btn-primary" id="toStep2Btn">Continue to Personalized Date Scanner →</button>
    `;

    el.querySelectorAll('[data-profile]').forEach((b) => b.onclick = () => {
      state.profileId = b.dataset.profile;
      state.participants = S.defaultParticipantsFor(S.profileById(state.profileId));
      state.dateSummary = null; state.selectedDate = null; state.lagnaReport = null;
      render();
    });
    el.querySelectorAll('[data-pmode]').forEach((b) => b.onclick = () => {
      const [i, m] = b.dataset.pmode.split(':');
      state.participants[Number(i)].useBirth = (m === 'birth');
      state.dateSummary = null; render();
    });
    el.querySelectorAll('[data-pname]').forEach((inp) => inp.oninput = () => {
      state.participants[Number(inp.dataset.pname)].name = inp.value;
    });
    el.querySelectorAll('[data-pbdate]').forEach((inp) => inp.onchange = () => {
      state.participants[Number(inp.dataset.pbdate)].birthDateIso = inp.value;
      state.dateSummary = null; render();
    });
    el.querySelectorAll('[data-pbtime]').forEach((inp) => inp.onchange = () => {
      state.participants[Number(inp.dataset.pbtime)].birthTime = inp.value;
      state.dateSummary = null; render();
    });
    el.querySelectorAll('[data-pbplace]').forEach((sel) => sel.onchange = () => {
      state.participants[Number(sel.dataset.pbplace)].birthPlace = E.LOCATION_PRESETS[Number(sel.value)];
      state.dateSummary = null; render();
    });
    el.querySelectorAll('[data-pfather]').forEach((inp) => inp.oninput = () => {
      state.participants[Number(inp.dataset.pfather)].fatherName = inp.value;
    });
    el.querySelectorAll('[data-pmother]').forEach((inp) => inp.oninput = () => {
      state.participants[Number(inp.dataset.pmother)].motherName = inp.value;
    });
    el.querySelectorAll('[data-pgender]').forEach((sel) => sel.onchange = () => {
      state.participants[Number(sel.dataset.pgender)].genderId = sel.value;
    });
    const openParticipantPatrika = (p) => {
      const data = JP.generate({
        name: (p && p.name) || (p && p.role) || state.meta.yajamanaName || 'Native',
        fatherName: (p && p.fatherName) || '',
        motherName: (p && p.motherName) || '',
        genderId: (p && p.genderId) || 'UNSPECIFIED',
        birthDateIso: (p && p.birthDateIso) || state.startDate.formatIso(),
        birthTime: (p && p.birthTime) || '06:30',
        birthPlace: (p && p.birthPlace) || state.location,
        ayanamshaId: state.ayanamshaId,
        masaSystem: state.masaSystem
      });
      JP.openPreview(data);
    };
    el.querySelectorAll('[data-jp-preview]').forEach((btn) => btn.onclick = () => {
      openParticipantPatrika(state.participants[Number(btn.dataset.jpPreview)]);
    });
    el.querySelectorAll('[data-pnak]').forEach((sel) => sel.onchange = () => {
      const p = state.participants[Number(sel.dataset.pnak)];
      p.nakId = sel.value;
      const nObj = V.nakshatraById(p.nakId);
      if (!nObj.validRashis.some((ra) => ra.id === p.rashiId)) p.rashiId = nObj.validRashis[0].id;
      state.dateSummary = null; render();
    });
    el.querySelectorAll('[data-prashi]').forEach((sel) => sel.onchange = () => {
      state.participants[Number(sel.dataset.prashi)].rashiId = sel.value;
      state.dateSummary = null; render();
    });
    document.getElementById('toStep2Btn').onclick = () => goToStep(2);
  }

  function renderStep2() {
    const el = document.getElementById('step2View');
    const tr = I.t(state.lang);
    const profile = S.profileById(state.profileId);
    if (!state.dateSummary) runDateScan();
    const sum = state.dateSummary;
    const rows = S.sortSuiteDates(sum.passingDates, state.sortKey);

    el.innerHTML = `
      <div class="card">
        <h2 class="${fontClass()}">${esc(tr.step2Title)}</h2>
        <p class="muted">${esc(profile.en)} · ${esc(state.masaSystem)} Masa · ${esc(state.location.name)}</p>
        <div class="grid-2" style="margin-top:10px">
          <label class="field">Start Date<input type="date" id="s2Start" class="input" value="${state.startDate.formatIso()}" /></label>
          <label class="field">End Date<input type="date" id="s2End" class="input" value="${state.endDate.formatIso()}" /></label>
        </div>
        <div class="row" style="margin-top:10px">
          <button type="button" class="btn-chip" data-span="30">+30d</button>
          <button type="button" class="btn-chip" data-span="60">+60d</button>
          <button type="button" class="btn-chip" data-span="90">+90d</button>
          ${profile.optionalSunday ? `<button type="button" class="btn-chip ${state.includeSunday ? 'active' : ''}" id="toggleSun">Include Sunday</button>` : ''}
          <button type="button" class="btn-chip ${state.hideBadChandra ? 'active' : ''}" id="toggleBadCh">Hide Chandra 6/8/12</button>
          <button type="button" class="btn-primary" id="rescanDatesBtn">Scan Dates</button>
        </div>
      </div>
      <div class="stat-strip">
        <div><div class="stat-val">${sum.totalDaysScanned}</div><div class="stat-lbl">Scanned</div></div>
        <div><div class="stat-val" style="color:var(--ok)">${sum.passingDates.length}</div><div class="stat-lbl">Passed</div></div>
        <div><div class="stat-val">${sum.excludedVara}</div><div class="stat-lbl">Vara</div></div>
        <div><div class="stat-val">${sum.excludedCombust}</div><div class="stat-lbl">Combust</div></div>
        <div><div class="stat-val">${sum.excludedVishti}</div><div class="stat-lbl">Vishti</div></div>
      </div>
      <div class="row">
        <span class="muted"><strong>Sort:</strong></span>
        ${[['DATE','Date ↑'],['TARA','Best Tarabala'],['CHANDRA','Best Chandrabala'],['UTTARAYANA','Uttarayana']].map(([k,l]) => `<button type="button" class="btn-chip ${state.sortKey===k?'active':''}" data-sort="${k}">${l}</button>`).join('')}
      </div>
      <div class="table-wrap">
        <table>
          <thead><tr><th>Date / Vara</th><th>Masa / Ayana</th><th>Tithi</th><th>Nakshatra</th><th>Yoga / Karana</th><th>Tarabala / Chandrabala</th><th>Status</th></tr></thead>
          <tbody>
            ${rows.map((d, i) => `
              <tr class="clickable" data-pick-date="${esc(d.date.formatIso())}">
                <td><strong>${esc(d.date.formatShort())}</strong><div class="muted">${esc(d.date.varaSanskrit())} · ${esc(d.sunriseLocalText)}</div></td>
                <td>${esc(d.fullPanchanga.masaEn)}<div class="muted">${esc(d.fullPanchanga.ayanaEn)}</div></td>
                <td>${esc(d.tithi.fullLabel)}</td>
                <td>${esc(d.nakshatra.displayName)} P${d.nakshatraPada}<div class="muted">${esc(d.moonRashi.sanskritName)}</div></td>
                <td>${esc(d.fullPanchanga.yoga.en)}<div class="muted">${esc(d.fullPanchanga.karana.en)}${d.fullPanchanga.karana.isVishti ? ' ⚠' : ''}</div></td>
                <td>${d.evals.map((ev) => `<div class="mono">${esc(ev.displayLabel)}: T#${ev.tara.index} ${esc(ev.tara.name)} · C-H${ev.chandra.houseFromJanma}</div>`).join('')}</td>
                <td>${statusBadge(d.overallStatus)}</td>
              </tr>
            `).join('') || '<tr><td colspan="7" style="text-align:center;padding:20px">No dates matched. Try expanding the range or disabling Hide Chandra 6/8/12.</td></tr>'}
          </tbody>
        </table>
      </div>
    `;

    el.querySelectorAll('[data-span]').forEach((b) => b.onclick = () => {
      state.endDate = state.startDate.plusDays(Number(b.dataset.span));
      runDateScan(); render();
    });
    const sunBtn = document.getElementById('toggleSun');
    if (sunBtn) sunBtn.onclick = () => { state.includeSunday = !state.includeSunday; runDateScan(); render(); };
    document.getElementById('toggleBadCh').onclick = () => { state.hideBadChandra = !state.hideBadChandra; runDateScan(); render(); };
    document.getElementById('rescanDatesBtn').onclick = () => {
      state.startDate = E.CivilDate.fromIso(document.getElementById('s2Start').value);
      state.endDate = E.CivilDate.fromIso(document.getElementById('s2End').value);
      runDateScan(); render();
    };
    el.querySelectorAll('[data-sort]').forEach((b) => b.onclick = () => { state.sortKey = b.dataset.sort; render(); });
    el.querySelectorAll('[data-pick-date]').forEach((trEl) => trEl.onclick = () => {
      const picked = sum.passingDates.find((x) => x.date.formatIso() === trEl.dataset.pickDate);
      if (picked) { state.selectedDate = picked; state.lagnaReport = null; goToStep(3); }
    });
  }

  function renderStep3() {
    const el = document.getElementById('step3View');
    const tr = I.t(state.lang);
    if (!state.selectedDate) return goToStep(2);
    if (!state.lagnaReport) runLagnaScan();
    const rep = state.lagnaReport;
    const d = rep.diagnostics;
    const keys = new Set(state.shortlist.map((w) => w.shortlistKey));

    el.innerHTML = `
      <div class="card">
        <h2 class="${fontClass()}">${esc(tr.step3Title)}</h2>
        <p class="muted">${esc(rep.profile.en)} · ${esc(state.selectedDate.date.formatShort())} (${esc(state.selectedDate.date.varaSanskrit())}) · ${esc(state.location.name)}</p>
        <div class="row" style="margin-top:10px">
          <button type="button" class="btn-chip ${state.strictPanchaka ? 'active' : ''}" id="pStrict">Strict Panchaka Rahita (All 5 Off)</button>
          <button type="button" class="btn-chip ${!state.strictPanchaka ? 'active' : ''}" id="pContext">Contextual Exceptions</button>
          <label class="field" style="flex-direction:row;align-items:center;gap:4px">From <input id="hStart" type="number" min="0" max="23" value="${state.scanStartHour}" class="input" style="width:68px" /></label>
          <label class="field" style="flex-direction:row;align-items:center;gap:4px">To <input id="hEnd" type="number" min="1" max="24" value="${state.scanEndHour}" class="input" style="width:68px" /></label>
          <label class="field" style="flex-direction:row;align-items:center;gap:4px">Min(m) <input id="mDur" type="number" min="1" max="30" value="${state.minDuration}" class="input" style="width:68px" /></label>
          <button type="button" class="btn-primary" id="rescanLagnaBtn">Scan 5 Gates</button>
        </div>
      </div>
      <div class="stat-strip">
        <div><div class="stat-val">${d.totalScanned}m</div><div class="stat-lbl">Scanned</div></div>
        <div><div class="stat-val">${d.cPush}m</div><div class="stat-lbl">Push+D60</div></div>
        <div><div class="stat-val">${d.cCsl}m</div><div class="stat-lbl">KP CSL</div></div>
        <div><div class="stat-val">${d.cChain}m</div><div class="stat-lbl">Chain≥0</div></div>
        <div><div class="stat-val">${d.cPure}m</div><div class="stat-lbl">Pure H</div></div>
        <div><div class="stat-val">${d.cPan}m</div><div class="stat-lbl">Panchaka</div></div>
      </div>
      ${rep.windows.map((w, idx) => {
        const checked = keys.has(w.shortlistKey);
        return `
          <div class="window-card ${checked ? 'checked' : ''}">
            <div class="window-head">
              <input type="checkbox" class="check-lg" data-shortlist-idx="${idx}" ${checked ? 'checked' : ''} aria-label="Add to Shortlist" />
              <div style="flex:1">
                <div class="row between">
                  <strong class="mono" style="color:var(--maroon);font-size:0.94rem">${esc(w.timeRangeText)} ${esc(w.location.tzLabel)} (${w.durationMinutes} min)</strong>
                  <span class="badge badge-ok">D60 ${w.d60Chain.totalScore >= 0 ? '+' : ''}${w.d60Chain.totalScore}</span>
                </div>
                <div class="muted" style="margin-top:2px">
                  Lagna <strong>${esc(w.lagnaSpanText)}</strong> · Pushkara D9 #${w.lagnaD9.navamshaInSign} (${esc(w.lagnaD9.navamshaRashi.sanskritName)}) · D60 ${esc(w.representativeLagnaD60.name)} #${w.representativeLagnaD60.number}
                </div>
                <div class="muted">
                  KP Cusp ${w.targetCusp} CSL: <strong>${esc(w.targetCsl.displayName)}</strong> → H[${w.matchedHouses.join(',')}] · Panchaka: <strong>${esc(w.panchaka.en)}</strong> (Rem ${w.panchaka.remDisplay})
                </div>
              </div>
            </div>
          </div>
        `;
      }).join('') || `<div class="card"><p class="muted">No windows ≥${rep.minDuration}m passed all 5 gates. Try Contextual Exceptions, hours 0–24, or another date.</p></div>`}
    `;

    document.getElementById('pStrict').onclick = () => { state.strictPanchaka = true; runLagnaScan(); render(); };
    document.getElementById('pContext').onclick = () => { state.strictPanchaka = false; runLagnaScan(); render(); };
    document.getElementById('rescanLagnaBtn').onclick = () => {
      state.scanStartHour = Number(document.getElementById('hStart').value) || 0;
      state.scanEndHour = Number(document.getElementById('hEnd').value) || 24;
      state.minDuration = Number(document.getElementById('mDur').value) || 4;
      runLagnaScan(); render();
    };
    el.querySelectorAll('[data-shortlist-idx]').forEach((cb) => cb.onchange = () => {
      const w = rep.windows[Number(cb.dataset.shortlistIdx)];
      const existsIdx = state.shortlist.findIndex((x) => x.shortlistKey === w.shortlistKey);
      if (existsIdx >= 0) state.shortlist.splice(existsIdx, 1);
      else state.shortlist.push(w);
      render();
    });
  }

  function renderStep4() {
    const el = document.getElementById('step4View');
    const tr = I.t(state.lang);
    const fCls = fontClass();

    el.innerHTML = `
      <div class="card no-print">
        <div class="row between">
          <div>
            <h2 class="${fCls}">${esc(tr.step4Title)}</h2>
            <p class="muted">Reorder/remove shortlisted windows, choose English / Kannada / Sanskrit, and print/download your Patrika PDF.</p>
          </div>
          <button type="button" class="btn-primary" id="printPatrikaBtn" ${state.shortlist.length ? '' : 'disabled'}>Download Muhurtha Patrika (PDF)</button>
        </div>
        <div class="grid-2" style="margin-top:12px">
          <label class="field">Yajamana Name<input class="input" id="mYajamana" value="${esc(state.meta.yajamanaName)}" placeholder="e.g. Sri Raghavendra Rao" /></label>
          <label class="field">Gotra<input class="input" id="mGotra" value="${esc(state.meta.gotra)}" placeholder="e.g. Bharadwaja" /></label>
          <label class="field">Venue / City<input class="input" id="mVenue" value="${esc(state.meta.venueCity)}" /></label>
          <label class="field">Astrologer Signature / Footer<input class="input" id="mSig" value="${esc(state.meta.signature)}" /></label>
        </div>
      </div>

      ${state.shortlist.length === 0 ? `<div class="card"><p class="muted">No Muhurthas shortlisted yet. Go to Step 3 and check "Add to Shortlist" on one or more windows.</p></div>` : `
        <div class="patrika-sheet">
          <div class="patrika-banner">
            <div class="kicker">Arunodaya Studio · Complete Muhurtha Engine</div>
            <h2 class="${fCls}">${esc(tr.patrikaTitle)}</h2>
            <div style="font-size:0.82rem;color:#F7E6C4">${esc(S.profileById(state.shortlist[0].profileId).en)} · ${state.shortlist.length} Preferred Option(s)</div>
          </div>
          ${(state.meta.yajamanaName || state.meta.gotra || state.meta.venueCity) ? `
            <div style="display:flex;justify-content:space-between;flex-wrap:wrap;gap:8px;padding:8px 12px;background:#FBF4E8;border:1px solid #DEC496;border-radius:6px;font-size:0.84rem">
              <div>${state.meta.yajamanaName ? `<strong>Yajamana:</strong> ${esc(state.meta.yajamanaName)} ` : ''}${state.meta.gotra ? `· <strong>Gotra:</strong> ${esc(state.meta.gotra)}` : ''}</div>
              <div><strong>Venue:</strong> ${esc(state.meta.venueCity)} · ${esc(state.ayanamshaId)} · ${esc(state.masaSystem)}</div>
            </div>
          ` : ''}
          <h3 class="${fCls}" style="margin:2px 0;color:var(--crimson)">${esc(tr.selectedTitle)}</h3>
          ${state.shortlist.map((w, idx) => `
            <div class="patrika-option">
              <div class="row between">
                <strong>Option ${idx + 1} · ${esc(w.date.formatShort())} (${esc(w.date.varaSanskrit())}) · ${esc(w.timeRangeText)} ${esc(w.location.tzLabel)}</strong>
                <div class="row no-print">
                  <button type="button" class="btn-chip" data-move="${idx}:-1" ${idx === 0 ? 'disabled' : ''}>↑</button>
                  <button type="button" class="btn-chip" data-move="${idx}:1" ${idx === state.shortlist.length - 1 ? 'disabled' : ''}>↓</button>
                  <button type="button" class="btn-chip" data-rem="${idx}">✕</button>
                </div>
              </div>
              <div class="sankalpa-box ${fCls}">${esc(S.formatSwastishreeSankalpa(state.lang, w))}</div>
              <div class="muted">Lagna: ${esc(w.lagnaSpanText)} · Pushkara D9 #${w.lagnaD9.navamshaInSign} · D60: ${esc(w.representativeLagnaD60.name)} #${w.representativeLagnaD60.number} · KP Cusp ${w.targetCusp} CSL: ${esc(w.targetCsl.displayName)} (H${w.matchedHouses.join(',')}) · Panchaka: ${esc(w.panchaka.en)}</div>
              ${w.evals && w.evals.length ? `<div style="font-size:0.78rem;color:var(--ok);font-weight:600">${w.evals.map((ev) => `${esc(ev.displayLabel)}: Tara #${ev.tara.index} ${esc(ev.tara.name)}, Chandra H${ev.chandra.houseFromJanma}`).join('  |  ')}</div>` : ''}
            </div>
          `).join('')}
          <div style="display:flex;justify-content:space-between;border-top:1px solid var(--gold);padding-top:10px;font-size:0.78rem;color:var(--muted);margin-top:8px">
            <span>Arunodaya Studio — Complete Muhurtha Engine</span>
            <span>${esc(state.meta.signature)}</span>
          </div>
        </div>
      `}
    `;

    const bind = (id, key) => {
      const inp = document.getElementById(id);
      if (inp) inp.oninput = () => { state.meta[key] = inp.value; };
    };
    bind('mYajamana', 'yajamanaName'); bind('mGotra', 'gotra'); bind('mVenue', 'venueCity'); bind('mSig', 'signature');
    const pBtn = document.getElementById('printPatrikaBtn');
    if (pBtn) pBtn.onclick = () => { renderStep4(); window.print(); };
    el.querySelectorAll('[data-move]').forEach((b) => b.onclick = () => {
      const [i, d] = b.dataset.move.split(':').map(Number);
      const t = i + d;
      if (t >= 0 && t < state.shortlist.length) {
        const [item] = state.shortlist.splice(i, 1);
        state.shortlist.splice(t, 0, item);
        render();
      }
    });
    el.querySelectorAll('[data-rem]').forEach((b) => b.onclick = () => {
      state.shortlist.splice(Number(b.dataset.rem), 1);
      render();
    });
  }

  function buildHoroscopeData() {
    const h = state.horoscope;
    return JP.generate({
      name: h.name,
      fatherName: h.fatherName,
      motherName: h.motherName,
      gotra: h.gotra,
      genderId: h.genderId,
      birthDateIso: h.birthDateIso,
      birthTime: h.birthTime,
      birthPlace: h.birthPlace || state.location,
      ayanamshaId: state.ayanamshaId,
      masaSystem: state.masaSystem
    });
  }

  function renderHoroscope() {
    const el = document.getElementById('horoscopeView');
    if (!el) return;
    const h = state.horoscope;
    const stage = h.stage;

    const placeOptions = E.LOCATION_PRESETS.slice();
    const hasCurrentPlace = placeOptions.some((loc) => loc.name === h.birthPlace.name);
    if (!hasCurrentPlace && h.birthPlace) placeOptions.unshift(h.birthPlace);

    const stageBar = `
      <div class="hp-stages no-print" role="navigation" aria-label="Horoscope steps">
        <button type="button" class="hp-stage-pill ${stage === 1 ? 'active' : 'done'}" data-hp-stage="1">${stage > 1 ? '✓ ' : ''}1. Details</button>
        <button type="button" class="hp-stage-pill ${stage === 2 ? 'active' : stage > 2 ? 'done' : ''}" data-hp-stage="2">${stage > 2 ? '✓ ' : ''}2. Preview</button>
        <button type="button" class="hp-stage-pill ${stage === 3 ? 'active' : ''}" data-hp-stage="3">3. Download</button>
      </div>
    `;

    let bodyHtml = '';
    if (stage === 1) {
      bodyHtml = `
        <div class="card">
          <h2>One Page Horoscope (Janma Patrika)</h2>
          <p class="muted">Enter family, Gotra, and birth details below to generate a traditional single-page A4 Kannada Janma Patrika ready for matchmaking and print.</p>
          <div class="grid-2" style="margin-top:12px">
            <label class="field">Full / Child Name
              <input type="text" class="input" id="hpName" value="${esc(h.name)}" placeholder="e.g. Aarav Rao" />
            </label>
            <label class="field">Gotra
              <input type="text" class="input" id="hpGotra" value="${esc(h.gotra)}" placeholder="e.g. Bharadwaja" />
            </label>
            <label class="field">Father's Name
              <input type="text" class="input" id="hpFather" value="${esc(h.fatherName)}" placeholder="Father's full name" />
            </label>
            <label class="field">Mother's Name
              <input type="text" class="input" id="hpMother" value="${esc(h.motherName)}" placeholder="Mother's full name" />
            </label>
          </div>
          <div style="margin-top:12px">
            <div class="field" style="margin-bottom:6px">Gender</div>
            <div class="hp-gender-row">
              ${Object.values(JP.CHILD_GENDERS).map((g) => `<button type="button" class="btn-chip ${h.genderId === g.id ? 'active' : ''}" data-hp-gender="${g.id}">${esc(g.label)}</button>`).join('')}
            </div>
          </div>
          <div class="grid-2" style="margin-top:12px">
            <label class="field">Birth Date
              <input type="date" class="input" id="hpBirthDate" value="${esc(h.birthDateIso)}" />
            </label>
            <label class="field">Birth Time
              <input type="time" class="input" id="hpBirthTime" value="${esc(h.birthTime)}" />
            </label>
            <label class="field" style="grid-column: 1 / -1">Birth Place
              <select class="input" id="hpBirthPlace">
                ${placeOptions.map((loc, idx) => `<option value="${idx}" ${loc.name === h.birthPlace.name ? 'selected' : ''}>${esc(loc.name)} (${loc.latitude.toFixed(2)}°N, ${loc.longitude.toFixed(2)}°E · ${esc(loc.tzLabel)})</option>`).join('')}
              </select>
            </label>
          </div>
          <p class="muted" style="margin-top:10px">Tip: Use the global location, ayanamsha (Lahiri / KP), and masa settings in the top bar for custom coordinates or traditions.</p>
          <div style="margin-top:14px">
            <button type="button" class="btn-primary" style="width:100%" id="hpToPreviewBtn">Preview Horoscope →</button>
          </div>
        </div>
      `;
    } else if (stage === 2) {
      const data = buildHoroscopeData();
      bodyHtml = `
        <div class="card no-print">
          <div class="row between">
            <div>
              <h2>Preview Horoscope</h2>
              <p class="muted">${esc(data.safePdfFileName)} · Single-page A4 Kannada Janma Patrika</p>
            </div>
            <div class="row">
              <button type="button" class="btn-chip ${h.useParchment ? 'active' : ''}" id="hpBgParchment">Parchment (#FAF6EE)</button>
              <button type="button" class="btn-chip ${!h.useParchment ? 'active' : ''}" id="hpBgWhite">Plain White (Print)</button>
            </div>
          </div>
          <div class="hp-actions-row" style="margin-top:12px">
            <button type="button" class="btn-outline" id="hpEditBtn">← Edit Details</button>
            <button type="button" class="btn-primary" id="hpDownloadBtn">Download PDF</button>
          </div>
        </div>
        <div class="hp-preview-box">
          <div class="hp-preview-inner">${JP.renderSheetHtml(data, h.useParchment)}</div>
        </div>
      `;
    } else {
      const data = buildHoroscopeData();
      bodyHtml = `
        <div class="card hp-done-card">
          <div class="hp-done-icon" aria-hidden="true">✓</div>
          <h2>Horoscope Ready to Save</h2>
          <p class="muted" style="max-width:460px">Your print/save dialog was opened for <strong>${esc(data.safePdfFileName)}</strong>. Choose &ldquo;Save as PDF&rdquo; with portrait A4 paper and background graphics enabled for the best result.</p>
          <div class="hp-summary-grid">
            <strong>Name</strong><span>${esc(data.name)}</span>
            <strong>Gotra</strong><span>${esc(data.gotra || '—')}</span>
            <strong>Parents</strong><span>${esc(data.fatherName)} &amp; ${esc(data.motherName)}</span>
            <strong>Janma Nakshatra</strong><span>${esc(data.janmaNakshatraKn)} (ಪಾದ ${data.janmaPada}) · ${esc(data.janmaRashiKn)}</span>
            <strong>Birth Place</strong><span>${esc(data.birthPlace)}</span>
            <strong>Birth Date &amp; Time</strong><span>${esc(data.dobAndTimeDisplay)}</span>
          </div>
          <div class="hp-actions-row" style="width:100%;max-width:520px;margin-top:8px">
            <button type="button" class="btn-primary" id="hpReprintBtn">Print / Save PDF Again</button>
            <button type="button" class="btn-outline" id="hpBackPreviewBtn">Back to Preview</button>
          </div>
          <div class="hp-actions-row" style="width:100%;max-width:520px">
            <button type="button" class="btn-outline" id="hpDoneEditBtn">Edit Details</button>
            <button type="button" class="btn-chip" id="hpCreateNewBtn">Create Another Horoscope</button>
          </div>
        </div>
      `;
    }

    el.innerHTML = stageBar + bodyHtml;

    el.querySelectorAll('[data-hp-stage]').forEach((btn) => btn.onclick = () => {
      h.stage = Number(btn.dataset.hpStage);
      render();
    });

    if (stage === 1) {
      const bindVal = (id, key) => {
        const inp = document.getElementById(id);
        if (inp) inp.oninput = () => { h[key] = inp.value; };
      };
      bindVal('hpName', 'name');
      bindVal('hpGotra', 'gotra');
      bindVal('hpFather', 'fatherName');
      bindVal('hpMother', 'motherName');
      const bDate = document.getElementById('hpBirthDate');
      if (bDate) bDate.onchange = () => { if (bDate.value) h.birthDateIso = bDate.value; };
      const bTime = document.getElementById('hpBirthTime');
      if (bTime) bTime.onchange = () => { if (bTime.value) h.birthTime = bTime.value; };
      const bPlace = document.getElementById('hpBirthPlace');
      if (bPlace) bPlace.onchange = () => { h.birthPlace = placeOptions[Number(bPlace.value)] || E.LOCATION_PRESETS[0]; };
      el.querySelectorAll('[data-hp-gender]').forEach((btn) => btn.onclick = () => {
        h.genderId = btn.dataset.hpGender;
        render();
      });
      document.getElementById('hpToPreviewBtn').onclick = () => {
        h.stage = 2;
        render();
        window.scrollTo({ top: 0, behavior: 'smooth' });
      };
    } else if (stage === 2) {
      document.getElementById('hpBgParchment').onclick = () => { h.useParchment = true; render(); };
      document.getElementById('hpBgWhite').onclick = () => { h.useParchment = false; render(); };
      document.getElementById('hpEditBtn').onclick = () => { h.stage = 1; render(); };
      document.getElementById('hpDownloadBtn').onclick = () => {
        const data = buildHoroscopeData();
        h.stage = 3;
        render();
        JP.printData(data, h.useParchment);
      };
    } else {
      document.getElementById('hpReprintBtn').onclick = () => JP.printData(buildHoroscopeData(), h.useParchment);
      document.getElementById('hpBackPreviewBtn').onclick = () => { h.stage = 2; render(); };
      document.getElementById('hpDoneEditBtn').onclick = () => { h.stage = 1; render(); };
      document.getElementById('hpCreateNewBtn').onclick = () => {
        state.horoscope = {
          stage: 1,
          name: '',
          fatherName: '',
          motherName: '',
          gotra: '',
          genderId: 'UNSPECIFIED',
          birthDateIso: today.formatIso(),
          birthTime: '06:30',
          birthPlace: state.location,
          useParchment: true
        };
        render();
      };
    }
  }

  function render() {
    refreshHeader();
    if (state.section === 'HOROSCOPE') {
      renderHoroscope();
      return;
    }
    if (state.step === 1) renderStep1();
    if (state.step === 2) renderStep2();
    if (state.step === 3) renderStep3();
    if (state.step === 4) renderStep4();
  }

  // Global Header Wire-up
  const modeMuhurthaBtn = document.getElementById('modeMuhurthaBtn');
  if (modeMuhurthaBtn) modeMuhurthaBtn.onclick = () => {
    state.section = 'MUHURTHA';
    render();
  };
  const modeHoroscopeBtn = document.getElementById('modeHoroscopeBtn');
  if (modeHoroscopeBtn) modeHoroscopeBtn.onclick = () => {
    state.section = 'HOROSCOPE';
    render();
  };
  document.querySelectorAll('[data-lang]').forEach((btn) => btn.onclick = () => {
    state.lang = btn.dataset.lang;
    localStorage.setItem('arunodaya_lang', state.lang);
    render();
  });
  document.querySelectorAll('[data-step]').forEach((btn) => btn.onclick = () => {
    state.section = 'MUHURTHA';
    goToStep(Number(btn.dataset.step));
  });
  document.getElementById('ayanBtn').onclick = () => {
    state.ayanamshaId = state.ayanamshaId === 'LAHIRI' ? 'KP' : 'LAHIRI';
    state.dateSummary = null; state.lagnaReport = null; render();
  };
  document.getElementById('masaBtn').onclick = () => {
    state.masaSystem = state.masaSystem === 'AMANTA' ? 'PURNIMANTA' : 'AMANTA';
    localStorage.setItem('arunodaya_masa', state.masaSystem);
    state.dateSummary = null; state.lagnaReport = null; render();
  };
  document.getElementById('trayGoPatrika').onclick = () => goToStep(4);

  // Location Modal
  const locModal = document.getElementById('locationModal');
  document.getElementById('locationBtn').onclick = () => {
    document.getElementById('locName').value = state.location.name;
    document.getElementById('locLat').value = state.location.latitude;
    document.getElementById('locLon').value = state.location.longitude;
    document.getElementById('locTz').value = state.location.tzOffsetHours;
    document.getElementById('locTzLabel').value = state.location.tzLabel;
    document.getElementById('locationPresets').innerHTML = E.LOCATION_PRESETS.map((p, i) => `<button type="button" class="btn-chip" data-preset="${i}">${esc(p.name)}</button>`).join('');
    document.querySelectorAll('[data-preset]').forEach((b) => b.onclick = () => {
      const p = E.LOCATION_PRESETS[Number(b.dataset.preset)];
      document.getElementById('locName').value = p.name;
      document.getElementById('locLat').value = p.latitude;
      document.getElementById('locLon').value = p.longitude;
      document.getElementById('locTz').value = p.tzOffsetHours;
      document.getElementById('locTzLabel').value = p.tzLabel;
    });
    locModal.classList.remove('hidden');
  };
  document.getElementById('locCancel').onclick = () => locModal.classList.add('hidden');
  document.getElementById('locApply').onclick = () => {
    state.location = {
      name: document.getElementById('locName').value || 'Custom',
      latitude: Number(document.getElementById('locLat').value) || 12.9716,
      longitude: Number(document.getElementById('locLon').value) || 77.5946,
      tzOffsetHours: Number(document.getElementById('locTz').value) || 5.5,
      tzLabel: document.getElementById('locTzLabel').value || 'IST'
    };
    state.meta.venueCity = state.location.name;
    state.dateSummary = null; state.lagnaReport = null;
    locModal.classList.add('hidden'); render();
  };

  let searchTimer = null;
  document.getElementById('placeSearchInput').oninput = (ev) => {
    clearTimeout(searchTimer);
    const q = ev.target.value.trim();
    const resEl = document.getElementById('placeResults');
    if (q.length < 2) { resEl.innerHTML = ''; return; }
    searchTimer = setTimeout(async () => {
      try {
        const resp = await fetch(`https://geocoding-api.open-meteo.com/v1/search?name=${encodeURIComponent(q)}&count=5&language=en&format=json`);
        const json = await resp.json();
        const items = json.results || [];
        resEl.innerHTML = items.map((it, idx) => `<div class="search-item" data-sidx="${idx}"><span><strong>${esc(it.name)}</strong>, ${esc(it.admin1 || it.country || '')}</span><span class="muted">${esc(it.timezone || '')}</span></div>`).join('');
        resEl.querySelectorAll('[data-sidx]').forEach((row) => row.onclick = () => {
          const it = items[Number(row.dataset.sidx)];
          document.getElementById('locName').value = it.name;
          document.getElementById('locLat').value = it.latitude;
          document.getElementById('locLon').value = it.longitude;
          document.getElementById('locTz').value = Math.round((it.longitude / 15) * 2) / 2;
          document.getElementById('locTzLabel').value = (it.timezone || 'UTC').split('/').pop().slice(0, 4).toUpperCase();
          resEl.innerHTML = '';
        });
      } catch (e) { resEl.innerHTML = ''; }
    }, 350);
  };

  if ('serviceWorker' in navigator) {
    window.addEventListener('load', () => navigator.serviceWorker.register('./sw.js').catch(() => {}));
  }

  render();
})();
