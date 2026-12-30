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
  const JI = window.ArunodayaJyotishaI18n;
  const JP = window.JanmaPatrika;
  const AC = window.AvakahadaChakra;
  const DP = window.ArunodayaDailyPanchanga;

  function esc(val) {
    return String(val == null ? '' : val)
      .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
  }

  const ASTRO_PROFILE_KEY = 'arunodaya_astrologer_profile';

  function loadAstroProfile() {
    try {
      const raw = localStorage.getItem(ASTRO_PROFILE_KEY);
      if (raw) {
        const parsed = JSON.parse(raw);
        if (parsed && typeof parsed === 'object') {
          return {
            name: String(parsed.name || '').trim(),
            title: String(parsed.title || '').trim(),
            phone: String(parsed.phone || '').trim(),
            city: String(parsed.city || '').trim()
          };
        }
      }
    } catch (e) { /* fall through to legacy migration */ }
    const legacyName = (localStorage.getItem('arunodaya_astrologer_name') || '').trim();
    const legacyContact = (localStorage.getItem('arunodaya_astrologer_contact') || '').trim();
    const migrated = { name: legacyName, title: '', phone: legacyContact, city: '' };
    if (legacyName || legacyContact) {
      try { localStorage.setItem(ASTRO_PROFILE_KEY, JSON.stringify(migrated)); } catch (e) {}
    }
    return migrated;
  }

  function hasAstroProfile(p) {
    return Boolean(p && (p.name || p.title || p.phone || p.city));
  }

  function saveAstroProfile(p) {
    const clean = {
      name: String((p && p.name) || '').trim(),
      title: String((p && p.title) || '').trim(),
      phone: String((p && p.phone) || '').trim(),
      city: String((p && p.city) || '').trim()
    };
    try { localStorage.setItem(ASTRO_PROFILE_KEY, JSON.stringify(clean)); } catch (e) {}
    return clean;
  }

  function formatAstroContactLine(p) {
    if (!p) return '';
    return [p.phone, p.city].filter(Boolean).join(' · ');
  }

  function formatAstroHeadline(p) {
    if (!p) return '';
    return [p.name, p.title].filter(Boolean).join(', ');
  }

  function formatAstroSignature(p) {
    if (!p) return '';
    return [formatAstroHeadline(p), formatAstroContactLine(p)].filter(Boolean).join(' · ');
  }

  const initialAstroProfile = loadAstroProfile();
  const initialHasAstro = hasAstroProfile(initialAstroProfile);

  const today = E.CivilDate.today(5.5);
  const state = {
    section: 'MUHURTHA',
    step: 1,
    astrologerProfile: initialAstroProfile,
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
      includeAstrologer: initialHasAstro,
      useParchment: true
    },
    dailyPanchanga: {
      dateIso: today.formatIso(),
      customText: null,
      lastKey: null
    },
    lang: localStorage.getItem('arunodaya_lang') || 'en',
    masaSystem: localStorage.getItem('arunodaya_masa') || 'AMANTA',
    ayanamshaId: 'LAHIRI',
    location: E.LOCATION_PRESETS[0],
    profileId: 'VIVAHA',
    businessMode: 'PROPRIETOR',
    companyName: '',
    companyDetectedSyllable: '',
    companyManualOverride: false,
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
    useCustomScanBounds: false,
    minDuration: 4,
    lagnaReport: null,
    shortlist: [],
    meta: { yajamanaName: '', gotra: '', venueCity: E.LOCATION_PRESETS[0].name, includeAstrologer: initialHasAstro }
  };

  function fontClass() {
    if (JI) return JI.langMeta(state.lang).fontClass;
    return state.lang === 'kn' ? 'font-kn' : state.lang === 'sa' ? 'font-sa' : 'font-en';
  }

  function profileTitle(p) {
    if (JI) return JI.profileName(p.id, state.lang);
    return state.lang === 'kn' ? p.kn : state.lang === 'sa' ? p.sa : p.en;
  }

  function statusBadge(status, label) {
    const cls = status === 'AUSPICIOUS' ? 'badge-ok' : status === 'MODERATE' ? 'badge-warn' : 'badge-bad';
    const text = label || (JI ? JI.statusLabel(status, state.lang) : V.statusLabel(status));
    return `<span class="badge ${cls} ${fontClass()}">${esc(text)}</span>`;
  }

  function refreshHeader() {
    const tr = I.t(state.lang);
    document.documentElement.lang = state.lang;
    const fCls = fontClass();
    const bt = document.getElementById('brandTitle');
    const bs = document.getElementById('brandSubtitle');
    bt.textContent = tr.brand;
    bt.className = fCls;
    bs.textContent = tr.subtitle;
    bs.className = `brand-sub ${fCls}`;
    document.getElementById('locationLabel').textContent = state.location.name;
    document.getElementById('ayanBtn').innerHTML = `${esc(tr.ayanLabel || 'Ayan')}: <span id="ayanLabel">${state.ayanamshaId === 'LAHIRI' ? 'Lahiri' : 'KP'}</span>`;
    document.getElementById('masaBtn').innerHTML = `${esc(tr.masaLabel || 'Masa')}: <span id="masaLabel">${esc(state.masaSystem === 'AMANTA' ? (tr.amanta || 'Amanta') : (tr.purnimanta || 'Purnimanta'))}</span>`;

    const pariharaAuthorized = Boolean(window.ArunodayaParihara && window.ArunodayaParihara.isAuthorized());
    if (state.section === 'PARIHARA' && !pariharaAuthorized) {
      state.section = 'MUHURTHA';
    }
    const isHoroscope = state.section === 'HOROSCOPE';
    const isDailyPanchanga = state.section === 'DAILY_PANCHANGA';
    const isParihara = state.section === 'PARIHARA';
    const isMuhurtha = !isHoroscope && !isDailyPanchanga && !isParihara;

    const modeTabsNav = document.getElementById('modeTabsNav');
    if (modeTabsNav) modeTabsNav.classList.toggle('four-tabs', pariharaAuthorized);

    const mBtn = document.getElementById('modeMuhurthaBtn');
    const hBtn = document.getElementById('modeHoroscopeBtn');
    const dpBtn = document.getElementById('modeDailyPanchangaBtn');
    const pBtn = document.getElementById('modePariharaBtn');
    if (mBtn) {
      mBtn.textContent = pariharaAuthorized ? 'Muhurtha' : (tr.modeMuhurtha || 'Muhurtha Suite');
      mBtn.classList.toggle('active', isMuhurtha);
      mBtn.setAttribute('aria-selected', String(isMuhurtha));
    }
    if (hBtn) {
      hBtn.textContent = pariharaAuthorized ? 'Horoscope' : (tr.modeHoroscope || 'One Page Horoscope');
      hBtn.classList.toggle('active', isHoroscope);
      hBtn.setAttribute('aria-selected', String(isHoroscope));
    }
    if (dpBtn) {
      dpBtn.textContent = pariharaAuthorized ? 'Panchanga' : (tr.modeDailyPanchanga || 'Daily Panchanga');
      dpBtn.classList.toggle('active', isDailyPanchanga);
      dpBtn.setAttribute('aria-selected', String(isDailyPanchanga));
    }
    if (pBtn) {
      pBtn.classList.toggle('hidden', !pariharaAuthorized);
      pBtn.classList.toggle('active', isParihara);
      pBtn.setAttribute('aria-selected', String(isParihara));
    }

    const stepperEl = document.getElementById('muhurthaStepper');
    if (stepperEl) stepperEl.classList.toggle('hidden', !isMuhurtha);

    const langSelect = document.getElementById('langSelect');
    if (langSelect && langSelect.value !== state.lang) langSelect.value = state.lang;
    document.querySelectorAll('[data-lang]').forEach((b) => b.classList.toggle('active', b.dataset.lang === state.lang));
    [1, 2, 3, 4].forEach((n) => {
      const btn = document.getElementById('stepTab' + n);
      btn.textContent = n === 4 && state.shortlist.length ? `${tr.steps[3]} (${state.shortlist.length})` : tr.steps[n - 1];
      btn.classList.toggle('active', isMuhurtha && state.step === n);
      if (n === 3) btn.disabled = !state.selectedDate;
      document.getElementById('step' + n + 'View').classList.toggle('active', isMuhurtha && state.step === n);
    });

    const hpView = document.getElementById('horoscopeView');
    if (hpView) hpView.classList.toggle('active', isHoroscope);
    const dpView = document.getElementById('dailyPanchangaView');
    if (dpView) dpView.classList.toggle('active', isDailyPanchanga);
    const prView = document.getElementById('pariharaView');
    if (prView) prView.classList.toggle('active', isParihara && pariharaAuthorized);

    const tray = document.getElementById('shortlistTray');
    const showTray = isMuhurtha && state.step === 3 && state.shortlist.length >= 0;
    tray.classList.toggle('hidden', !showTray);
    document.getElementById('trayCount').textContent = `${tr.selectedMuhurthas || 'Selected Muhurthas'}: ${state.shortlist.length}`;
    const trayBtn = document.getElementById('trayGoPatrika');
    if (trayBtn) trayBtn.textContent = tr.reviewPatrika || 'Review Patrika →';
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
    const bizCtx = state.profileId === 'BUSINESS_OPENING' ? {
      mode: state.businessMode,
      companyName: String(state.companyName || '').trim(),
      detectedSyllable: state.companyDetectedSyllable || '',
      isManualOverride: Boolean(state.companyManualOverride)
    } : null;
    state.lagnaReport = S.scanExactMuhurthaWindows(
      profile, state.selectedDate, state.readiness, state.location, state.ayanamshaId,
      state.masaSystem, state.strictPanchaka, state.scanStartHour, state.scanEndHour, state.minDuration,
      !state.useCustomScanBounds, bizCtx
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

    const isBusiness = state.profileId === 'BUSINESS_OPENING';
    const isCompanyMode = isBusiness && state.businessMode === 'COMPANY';
    const bizMatch = (isCompanyMode && AC) ? AC.deriveFromName(state.companyName) : null;

    const bizModeHtml = isBusiness ? `
      <div class="card">
        <div class="row between" style="margin-bottom:8px">
          <h3 style="margin:0;color:var(--maroon)">Business Structure Mode</h3>
        </div>
        <div class="row" style="gap:8px;flex-wrap:wrap">
          ${(AC ? AC.BUSINESS_MODES.map((m) => m.id) : ['PROPRIETOR', 'PARTNERSHIP', 'COMPANY']).map((modeId) => `
            <button type="button" class="btn-chip ${state.businessMode === modeId ? 'active' : ''}" data-biz-mode="${modeId}" style="min-height:44px">
              ${esc(AC ? AC.businessModeLabel(modeId, state.lang) : modeId)}
            </button>
          `).join('')}
        </div>
        ${state.businessMode === 'PARTNERSHIP' ? `
          <div style="margin-top:10px;padding:10px 12px;border-radius:10px;background:#FFF7EA;border:1px solid #E5C896;font-size:0.84rem;color:var(--ink)">
            Enter the two most critical partners—typically the Largest Shareholder and the Primary Executioner / Managing Partner
          </div>
        ` : ''}
      </div>
    ` : '';

    function renderCompanyBadgeInner(match, manual) {
      if (!match) {
        return `<p class="muted" style="margin:0">Type a company or brand name to auto-derive its Nama Nakshatra, Pada &amp; Rashi using the 108-syllable Avakahada Chakra.</p>`;
      }
      const tone = manual ? 'var(--warn)' : 'var(--ok)';
      const bg = manual ? '#FFF7EA' : '#EDF8F2';
      const bd = manual ? '#E5C896' : '#B7E1C8';
      return `
        <div style="padding:10px 12px;border-radius:10px;background:${bg};border:1px solid ${bd}">
          <div class="row between" style="gap:6px">
            <strong style="color:${tone}">Detected syllable: &ldquo;${esc(match.matchedSyllable)}&rdquo;</strong>
            <span class="badge ${manual ? 'badge-warn' : 'badge-ok'}">${manual ? 'Manual Override' : 'Auto Nama'}</span>
          </div>
          <div style="margin-top:4px;font-size:0.86rem">
            ${manual
              ? `Auto-detected: <strong>${esc(match.nakshatra.displayName)}</strong> P${match.pada} (${esc(match.rashi.sanskritName)}) · Using override below`
              : `Nama Nakshatra: <strong>${esc(match.nakshatra.displayName)}</strong> · Pada ${match.pada} · Rashi: <strong>${esc(match.rashi.displayLabel)}</strong>`}
          </div>
          ${match.isAmbiguous && match.ambiguityNote ? `<div style="margin-top:4px;font-size:0.8rem;color:var(--warn)">⚠ ${esc(match.ambiguityNote)}</div>` : ''}
        </div>
      `;
    }

    const companyCardHtml = isCompanyMode ? (() => {
      const p = state.participants[0];
      const curPada = p.pada || 1;
      const derivedRashi = V.rashiForNakshatraPada(p.nakId, curPada);
      p.rashiId = derivedRashi.id;
      const nakOpts = V.NAKSHATRAS.map((n) => `<option value="${n.id}" ${n.id === p.nakId ? 'selected' : ''}>${n.number}. ${n.displayName}</option>`).join('');
      const padaOpts = [1, 2, 3, 4].map((num) => {
        const r = V.rashiForNakshatraPada(p.nakId, num);
        return `<option value="${num}" ${num === curPada ? 'selected' : ''}>Pada ${num} → ${r.sanskritName}</option>`;
      }).join('');
      return `
        <div class="card">
          <h3 style="margin-top:0;color:var(--maroon)">Company / Brand Name (Avakahada Chakra)</h3>
          <label class="field">Company / Entity / Brand Name
            <input class="input" id="companyNameInput" value="${esc(state.companyName)}" placeholder="e.g., Sri Lakshmi Traders, Kaveri Tech" />
          </label>
          <div id="companyAutoBadge" style="margin-top:10px">
            ${renderCompanyBadgeInner(bizMatch, state.companyManualOverride)}
          </div>
          <div class="nak-pada-row" style="margin-top:10px">
            <label class="field">Nama Nakshatra (Manual Override)
              <select class="input" id="companyNakSelect" data-pnak="0">${nakOpts}</select>
            </label>
            <label class="field">Pada
              <select class="input" id="companyPadaSelect" data-ppada="0">${padaOpts}</select>
            </label>
          </div>
          <div class="derived-rashi-pill" id="companyDerivedRashi">
            <span class="muted">Derived Rashi</span>
            <strong>${esc(derivedRashi.displayLabel)}</strong>
          </div>
          ${state.companyManualOverride && bizMatch ? `
            <div style="margin-top:10px">
              <button type="button" class="btn-outline" id="companyResetAutoBtn" style="min-height:44px">Reset to Auto</button>
            </div>
          ` : ''}
        </div>
      `;
    })() : '';

    const participantCards = isCompanyMode ? companyCardHtml : state.participants.map((p, idx) => {
      const r = state.readiness[idx];
      const curPada = p.pada || 1;
      const derivedRashi = V.rashiForNakshatraPada(p.nakId, curPada);
      p.rashiId = derivedRashi.id;
      const nakOpts = V.NAKSHATRAS.map((n) => `<option value="${n.id}" ${n.id === p.nakId ? 'selected' : ''}>${n.number}. ${n.displayName}</option>`).join('');
      const padaOpts = [1, 2, 3, 4].map((num) => {
        const ra = V.rashiForNakshatraPada(p.nakId, num);
        return `<option value="${num}" ${num === curPada ? 'selected' : ''}>Pada ${num} → ${ra.sanskritName}</option>`;
      }).join('');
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
              <label class="field">Birth Time (1-min precision)
                <input type="time" class="input" step="60" data-pbtime="${idx}" value="${esc(p.birthTime)}" />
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
              <div class="nak-pada-row" style="grid-column: 1 / -1">
                <label class="field">Janma Nakshatra
                  <select class="input" data-pnak="${idx}">${nakOpts}</select>
                </label>
                <label class="field">Pada
                  <select class="input" data-ppada="${idx}">${padaOpts}</select>
                </label>
              </div>
              <div class="derived-rashi-pill" style="grid-column: 1 / -1; margin-top: 0">
                <span class="muted">Derived Janma Rashi</span>
                <strong>${esc(derivedRashi.displayLabel)}</strong>
              </div>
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
        <p class="muted ${fontClass()}">${esc(tr.selectProfileHint || 'Select one of the 10 modular Shastric Muhurtha profiles.')}</p>
        <div class="profile-grid" style="margin-top:12px">${profileCards}</div>
      </div>
      ${bizModeHtml}
      ${participantCards}
      <div class="card card-warm">
        <h3 class="${fontClass()}">${esc(tr.yajamanaReadiness || 'Yajamana Readiness Card')} · ${esc(profileTitle(active))}</h3>
        ${readinessHtml}
      </div>
      <button type="button" class="btn-primary ${fontClass()}" id="toStep2Btn">${esc(tr.continueDates || 'Continue to Personalized Date Scanner →')}</button>
    `;

    el.querySelectorAll('[data-profile]').forEach((b) => b.onclick = () => {
      state.profileId = b.dataset.profile;
      state.participants = S.defaultParticipantsFor(S.profileById(state.profileId), state.businessMode);
      if (state.profileId === 'BUSINESS_OPENING' && state.businessMode === 'COMPANY' && state.companyName && AC) {
        state.participants[0].name = state.companyName;
        const m = AC.deriveFromName(state.companyName);
        if (m && !state.companyManualOverride) {
          state.participants[0].nakId = m.nakshatra.id;
          state.participants[0].pada = m.pada || 1;
          state.participants[0].rashiId = V.rashiForNakshatraPada(m.nakshatra.id, m.pada || 1).id;
          state.companyDetectedSyllable = m.matchedSyllable;
        }
      }
      state.dateSummary = null; state.selectedDate = null; state.lagnaReport = null;
      render();
    });
    el.querySelectorAll('[data-biz-mode]').forEach((b) => b.onclick = () => {
      state.businessMode = b.dataset.bizMode;
      state.participants = S.defaultParticipantsFor(S.profileById('BUSINESS_OPENING'), state.businessMode);
      if (state.businessMode === 'COMPANY' && state.companyName && AC) {
        state.participants[0].name = state.companyName;
        const m = AC.deriveFromName(state.companyName);
        if (m && !state.companyManualOverride) {
          state.participants[0].nakId = m.nakshatra.id;
          state.participants[0].pada = m.pada || 1;
          state.participants[0].rashiId = V.rashiForNakshatraPada(m.nakshatra.id, m.pada || 1).id;
          state.companyDetectedSyllable = m.matchedSyllable;
        }
      }
      state.dateSummary = null; state.selectedDate = null; state.lagnaReport = null;
      render();
    });
    const compInp = document.getElementById('companyNameInput');
    if (compInp) {
      compInp.oninput = () => {
        state.companyName = compInp.value;
        state.participants[0].name = compInp.value;
        if (!compInp.value.trim()) {
          state.companyManualOverride = false;
          state.companyDetectedSyllable = '';
        }
        const m = AC ? AC.deriveFromName(compInp.value) : null;
        state.companyDetectedSyllable = m ? m.matchedSyllable : '';
        if (m && !state.companyManualOverride) {
          const pada = m.pada || 1;
          const derived = V.rashiForNakshatraPada(m.nakshatra.id, pada);
          state.participants[0].nakId = m.nakshatra.id;
          state.participants[0].pada = pada;
          state.participants[0].rashiId = derived.id;
          const nSel = document.getElementById('companyNakSelect');
          const pSel = document.getElementById('companyPadaSelect');
          const rPill = document.getElementById('companyDerivedRashi');
          if (nSel) nSel.value = m.nakshatra.id;
          if (pSel) {
            pSel.innerHTML = [1, 2, 3, 4].map((num) => {
              const r = V.rashiForNakshatraPada(m.nakshatra.id, num);
              return `<option value="${num}" ${num === pada ? 'selected' : ''}>Pada ${num} → ${r.sanskritName}</option>`;
            }).join('');
            pSel.value = String(pada);
          }
          if (rPill) rPill.innerHTML = `<span class="muted">Derived Rashi</span><strong>${esc(derived.displayLabel)}</strong>`;
        }
        const badgeEl = document.getElementById('companyAutoBadge');
        if (badgeEl) badgeEl.innerHTML = renderCompanyBadgeInner(m, state.companyManualOverride);
        state.dateSummary = null; state.lagnaReport = null;
      };
    }
    const resetAutoBtn = document.getElementById('companyResetAutoBtn');
    if (resetAutoBtn) {
      resetAutoBtn.onclick = () => {
        state.companyManualOverride = false;
        const m = AC ? AC.deriveFromName(state.companyName) : null;
        if (m) {
          const pada = m.pada || 1;
          state.participants[0].nakId = m.nakshatra.id;
          state.participants[0].pada = pada;
          state.participants[0].rashiId = V.rashiForNakshatraPada(m.nakshatra.id, pada).id;
          state.companyDetectedSyllable = m.matchedSyllable;
        }
        state.dateSummary = null; state.lagnaReport = null;
        render();
      };
    }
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
        masaSystem: state.masaSystem,
        lang: state.lang
      });
      JP.openPreview(data);
    };
    el.querySelectorAll('[data-jp-preview]').forEach((btn) => btn.onclick = () => {
      openParticipantPatrika(state.participants[Number(btn.dataset.jpPreview)]);
    });
    el.querySelectorAll('[data-pnak]').forEach((sel) => sel.onchange = () => {
      const p = state.participants[Number(sel.dataset.pnak)];
      p.nakId = sel.value;
      p.pada = 1;
      p.rashiId = V.rashiForNakshatraPada(p.nakId, 1).id;
      if (state.profileId === 'BUSINESS_OPENING' && state.businessMode === 'COMPANY' && p.id === 'company') {
        state.companyManualOverride = true;
      }
      state.dateSummary = null; render();
    });
    el.querySelectorAll('[data-ppada]').forEach((sel) => sel.onchange = () => {
      const p = state.participants[Number(sel.dataset.ppada)];
      p.pada = Math.max(1, Math.min(4, Number(sel.value) || 1));
      p.rashiId = V.rashiForNakshatraPada(p.nakId, p.pada).id;
      if (state.profileId === 'BUSINESS_OPENING' && state.businessMode === 'COMPANY' && p.id === 'company') {
        state.companyManualOverride = true;
      }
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
        <p class="muted ${fontClass()}">${esc(profileTitle(profile))} · ${esc(state.masaSystem === 'AMANTA' ? (tr.amanta || 'Amanta') : (tr.purnimanta || 'Purnimanta'))} · ${esc(state.location.name)}</p>
        <div class="grid-2" style="margin-top:10px">
          <label class="field">${esc(tr.startDate || 'Start Date')}<input type="date" id="s2Start" class="input" value="${state.startDate.formatIso()}" /></label>
          <label class="field">${esc(tr.endDate || 'End Date')}<input type="date" id="s2End" class="input" value="${state.endDate.formatIso()}" /></label>
        </div>
        <div class="row" style="margin-top:10px">
          <button type="button" class="btn-chip" data-span="30">+30d</button>
          <button type="button" class="btn-chip" data-span="60">+60d</button>
          <button type="button" class="btn-chip" data-span="90">+90d</button>
          ${profile.optionalSunday ? `<button type="button" class="btn-chip ${state.includeSunday ? 'active' : ''}" id="toggleSun">Sunday (if clean)</button>` : ''}
          <button type="button" class="btn-chip ${state.hideBadChandra ? 'active' : ''}" id="toggleBadCh">Hide Chandra 6/8/12</button>
          <button type="button" class="btn-primary" id="rescanDatesBtn">${esc(tr.scanDates || 'Scan Dates')}</button>
        </div>
      </div>
      <div class="stat-strip">
        <div><div class="stat-val">${sum.totalDaysScanned}</div><div class="stat-lbl">${esc(tr.scanned || 'Scanned')}</div></div>
        <div><div class="stat-val" style="color:var(--ok)">${sum.passingDates.length}</div><div class="stat-lbl">${esc(tr.passed || 'Passed')}</div></div>
        <div><div class="stat-val">${sum.excludedVara}</div><div class="stat-lbl">${esc(tr.vara || 'Vara')}</div></div>
        <div><div class="stat-val" style="color:var(--bad)">${sum.excludedShoonya || 0}</div><div class="stat-lbl">${esc(tr.shoonya || 'Shoonya')}</div></div>
        <div><div class="stat-val">${sum.excludedCombust}</div><div class="stat-lbl">${esc(tr.combust || 'Combust')}</div></div>
        <div><div class="stat-val" style="color:var(--bad)">${sum.excludedMahadosha || 0}</div><div class="stat-lbl">${esc(tr.dosha || 'Dosha')}</div></div>
        <div><div class="stat-val">${sum.excludedVishti}</div><div class="stat-lbl">${esc(tr.vishti || 'Vishti')}</div></div>
        ${(sum.excludedTaraChandra > 0 || profile.enforceFavorableTaraAndNoAshtama) ? `<div><div class="stat-val" style="color:var(--warn)">${sum.excludedTaraChandra || 0}</div><div class="stat-lbl">Tara/8th</div></div>` : ''}
      </div>
      <div class="row">
        <span class="muted"><strong>Sort:</strong></span>
        ${[['DATE','Date ↑'],['TARA','Best Tarabala'],['CHANDRA','Best Chandrabala'],['UTTARAYANA','Uttarayana']].map(([k,l]) => `<button type="button" class="btn-chip ${state.sortKey===k?'active':''}" data-sort="${k}">${l}</button>`).join('')}
      </div>
      <div class="table-wrap">
        <table>
          <thead><tr class="${fontClass()}"><th>${esc(tr.colDateVara || 'Date / Vara')}</th><th>${esc(tr.colMasaAyana || 'Masa / Ayana')}</th><th>${esc(tr.colTithi || 'Tithi')}</th><th>${esc(tr.colNakshatra || 'Nakshatra')}</th><th>${esc(tr.colYogaKarana || 'Yoga / Karana')}</th><th>${esc(tr.colTaraChandra || 'Tarabala / Chandrabala')}</th><th>${esc(tr.colStatus || 'Status')}</th></tr></thead>
          <tbody>
            ${rows.map((d) => {
              const locVara = JI ? JI.vara(d.date.dayOfWeek(), state.lang) : d.date.varaSanskrit();
              const locMasa = JI ? JI.masa(d.fullPanchanga.masaEn, state.lang) : d.fullPanchanga.masaEn;
              const locAyana = JI ? JI.ayana(Boolean(d.fullPanchanga.isUttarayana), false, state.lang) : d.fullPanchanga.ayanaEn;
              const locTithi = JI ? `${JI.paksha(d.tithi.paksha.displayName === 'Shukla', state.lang)} ${JI.tithi(d.tithi, state.lang)}` : d.tithi.fullLabel;
              const locNak = JI ? JI.nakshatra(Math.max(0, d.nakshatra.number - 1), state.lang)[0] : d.nakshatra.displayName;
              const locRashi = JI ? JI.rashi(Math.max(0, d.moonRashi.number - 1), state.lang) : d.moonRashi.sanskritName;
              const locYoga = JI ? JI.yoga(Math.max(0, (d.fullPanchanga.yoga.number || 1) - 1), state.lang) : d.fullPanchanga.yoga.en;
              const locKarana = JI ? JI.karana(d.fullPanchanga.karana.en, state.lang) : d.fullPanchanga.karana.en;
              return `
              <tr class="clickable ${fontClass()}" data-pick-date="${esc(d.date.formatIso())}">
                <td><strong>${esc(d.date.formatShort())}</strong><div class="muted">${esc(locVara)} · ${esc(d.sunriseLocalText)}</div></td>
                <td>${esc(locMasa)}<div class="muted">${esc(locAyana)}</div>${d.profileNote ? `<div class="muted" style="color:${d.isSundayOptional ? 'var(--warn)' : 'var(--maroon)'}">${esc(d.profileNote)}</div>` : ''}</td>
                <td>${esc(locTithi)}</td>
                <td>${esc(locNak)} P${d.nakshatraPada}<div class="muted">${esc(locRashi)}</div></td>
                <td>${esc(locYoga)}<div class="muted">${esc(locKarana)}${d.fullPanchanga.karana.isVishti ? ' ⚠' : ''}</div></td>
                <td>${d.evals.map((ev) => `<div class="mono">${esc(ev.displayLabel)}: T#${ev.tara.index} ${esc(ev.tara.name)} · C-H${ev.chandra.houseFromJanma}</div>`).join('')}</td>
                <td>${statusBadge(d.overallStatus)}</td>
              </tr>`;
            }).join('') || '<tr><td colspan="7" style="text-align:center;padding:20px">No dates matched. Try expanding the range or disabling Hide Chandra 6/8/12.</td></tr>'}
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
      if (picked) { state.selectedDate = picked; state.useCustomScanBounds = false; state.lagnaReport = null; goToStep(3); }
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
        <p class="muted ${fontClass()}">${esc(profileTitle(rep.profile))} · ${esc(state.selectedDate.date.formatShort())} (${esc(JI ? JI.vara(state.selectedDate.date.dayOfWeek(), state.lang) : state.selectedDate.date.varaSanskrit())}) · ${esc(state.location.name)}</p>
        <div class="row" style="margin-top:10px">
          <button type="button" class="btn-chip ${state.strictPanchaka ? 'active' : ''}" id="pStrict">${esc(tr.strictPanchaka || 'Strict Panchaka Rahita (All 5 Off)')}</button>
          <button type="button" class="btn-chip ${!state.strictPanchaka ? 'active' : ''}" id="pContext">${esc(tr.contextualExceptions || 'Contextual Exceptions')}</button>
          <label class="field" style="flex-direction:row;align-items:center;gap:4px">From <input id="hStart" type="number" min="0" max="23" value="${state.scanStartHour}" class="input" style="width:68px" /></label>
          <label class="field" style="flex-direction:row;align-items:center;gap:4px">To <input id="hEnd" type="number" min="1" max="24" value="${state.scanEndHour}" class="input" style="width:68px" /></label>
          <label class="field" style="flex-direction:row;align-items:center;gap:4px">Min(m) <input id="mDur" type="number" min="1" max="30" value="${state.minDuration}" class="input" style="width:68px" /></label>
          <button type="button" class="btn-primary" id="rescanLagnaBtn">${esc(tr.scan5Gates || 'Scan 5 Gates')}</button>
        </div>
      </div>
      <div class="stat-strip">
        <div><div class="stat-val">${d.totalSlotsScanned || 0}×${d.intervalMinutes || 15}m</div><div class="stat-lbl">${esc(tr.scanned || 'Scanned')}</div></div>
        <div><div class="stat-val" style="color:var(--ok)">${d.cTier1 || 0}</div><div class="stat-lbl">Tier-1</div></div>
        <div><div class="stat-val">${d.cPush}</div><div class="stat-lbl">Push+D60</div></div>
        <div><div class="stat-val">${d.cCsl}</div><div class="stat-lbl">KP CSL</div></div>
        <div><div class="stat-val">${d.cChain}</div><div class="stat-lbl">Chain≥0</div></div>
        <div><div class="stat-val">${d.cPure}</div><div class="stat-lbl">Pure H</div></div>
        <div><div class="stat-val">${d.cPan}</div><div class="stat-lbl">Panchaka</div></div>
      </div>
      ${((d.trimmedGandantaSlices || 0) > 0 || (d.trimmedDurmuhurthaSlices || 0) > 0) ? `
        <div class="card card-warm"><p class="muted" style="color:var(--warn)">
          Trimmed ${d.trimmedGandantaSlices || 0} Gandanta and ${d.trimmedDurmuhurthaSlices || 0} Durmuhurtha 15m slice(s) while preserving clean portions of each Lagna.
        </p></div>
      ` : ''}
      ${d.cPreNoon > 0 ? `<div class="card"><p class="muted" style="color:var(--warn)">Upanayana pre-noon rule excluded ${d.cPreNoon} afternoon slice(s).</p></div>` : ''}
      ${(() => {
        const rejEntries = Object.entries(d.rejectionCounts || {}).sort((a, b) => b[1] - a[1]);
        const openAttr = rep.windows.length <= 2 ? 'open' : '';
        return `
          <details class="diag-box" ${openAttr}>
            <summary>Filter Diagnostics · ${rep.windows.length} window(s) found · ${rejEntries.reduce((s, x) => s + x[1], 0)} blocked/trimmed slice event(s)</summary>
            <div class="diag-body">
              <div class="muted" style="margin-bottom:6px">
                Daytime scan: ${d.totalSlotsScanned || 0} × ${d.intervalMinutes || 15}m intervals (${d.cTier1 || 0} passed Tier-1 · ${d.cAll || 0} passed all 5 gates)
              </div>
              ${rejEntries.length ? `
                <div class="diag-list">
                  ${rejEntries.map(([label, cnt]) => `<div class="diag-row"><span>${esc(label)}</span><strong class="mono">${cnt}</strong></div>`).join('')}
                </div>
              ` : `<div class="muted" style="color:var(--ok)">Zero slices were blocked or trimmed during this scan.</div>`}
            </div>
          </details>
        `;
      })()}
      ${rep.windows.map((w, idx) => {
        const checked = keys.has(w.shortlistKey);
        const se = w.shastricEval || { shields: [], bonusBadges: [], clearedPenalties: [], activePenalties: [] };
        const comp = typeof w.compositeScore === 'number' ? w.compositeScore : w.d60Chain.totalScore;
        const locPanchaka = JI ? JI.panchakaName(w.panchaka.key || 'SHUBHA', state.lang) : w.panchaka.en;
        const trimmedNotes = w.trimmedNotes || [];
        return `
          <div class="window-card ${checked ? 'checked' : ''}">
            <div class="window-head">
              <input type="checkbox" class="check-lg" data-shortlist-idx="${idx}" ${checked ? 'checked' : ''} aria-label="Add to Shortlist" />
              <div style="flex:1;min-width:0">
                <div class="row between">
                  <strong class="mono" style="color:var(--maroon);font-size:0.94rem">${esc(w.timeRangeText)} ${esc(w.location.tzLabel)} (${w.durationMinutes} min)</strong>
                  <div class="row" style="gap:6px">
                    ${w.passedAllFiveGates ? `<span class="badge badge-bonus">★ 5-Gate</span>` : ''}
                    <span class="badge badge-ok">Score ${comp >= 0 ? '+' : ''}${comp}</span>
                  </div>
                </div>
                <div class="muted" style="margin-top:2px">
                  Lagna <strong>${esc(w.lagnaSpanText)}</strong> · Pushkara D9 #${w.lagnaD9.navamshaInSign} (${esc(JI ? JI.rashi(Math.max(0, w.lagnaD9.navamshaRashi.number - 1), state.lang) : w.lagnaD9.navamshaRashi.sanskritName)}) · D60 ${esc(w.representativeLagnaD60.name)} #${w.representativeLagnaD60.number}
                </div>
                <div class="muted ${fontClass()}">
                  KP Cusp ${w.targetCusp} CSL: <strong>${esc(w.targetCsl.displayName)}</strong> → H[${w.matchedHouses.join(',')}] · Panchaka: <strong>${esc(locPanchaka)}</strong> (Rem ${w.panchaka.remDisplay})
                </div>
                ${(w.evals && w.evals.length) ? `
                  <div class="row" style="margin-top:6px;gap:6px;flex-wrap:wrap">
                    ${w.evals.map((ev) => {
                      const shortLbl = (ev.name && ev.name.trim()) ? ev.name.trim()
                        : String(ev.role || '').startsWith('Key Partner 1') ? 'Partner 1'
                        : String(ev.role || '').startsWith('Key Partner 2') ? 'Partner 2'
                        : (ev.displayLabel || ev.role || 'Participant');
                      const isBad = ev.isAshtama || ev.tara.status === 'INAUSPICIOUS';
                      return `<span class="badge ${isBad ? 'badge-bad' : 'badge-ok'}">${esc(shortLbl)}: ${esc(ev.tara.name)} (Ch H${ev.chandra.houseFromJanma})</span>`;
                    }).join('')}
                  </div>
                ` : ''}
                ${(se.shields.length || se.bonusBadges.length || se.clearedPenalties.length || se.activePenalties.length || trimmedNotes.length) ? `
                  <div class="row" style="margin-top:6px;gap:6px">
                    ${se.shields.map((s) => `<span class="badge badge-shield ${fontClass()}">🛡 ${esc(JI ? JI.translateShield(s, state.lang) : s)}</span>`).join('')}
                    ${se.bonusBadges.map((b) => `<span class="badge badge-bonus ${fontClass()}">★ ${esc(b)}</span>`).join('')}
                    ${se.clearedPenalties.map((p) => `<span class="badge badge-cleared ${fontClass()}">${esc(p)}</span>`).join('')}
                    ${se.activePenalties.map((p) => `<span class="badge badge-warn ${fontClass()}">${esc(tr.tier2Prefix || 'Tier 2')}: ${esc(p)}</span>`).join('')}
                    ${trimmedNotes.map((n) => `<span class="badge badge-warn">✂ ${esc(n)}</span>`).join('')}
                  </div>
                ` : ''}
              </div>
            </div>
          </div>
        `;
      }).join('') || `<div class="card"><p class="muted">No daytime Lagna windows passed core Tier-1 Shastric checks. Expand Filter Diagnostics above to see which rule blocked each slice, or try another date.</p></div>`}
    `;

    document.getElementById('pStrict').onclick = () => { state.strictPanchaka = true; runLagnaScan(); render(); };
    document.getElementById('pContext').onclick = () => { state.strictPanchaka = false; runLagnaScan(); render(); };
    document.getElementById('rescanLagnaBtn').onclick = () => {
      state.scanStartHour = Number(document.getElementById('hStart').value) || 0;
      state.scanEndHour = Number(document.getElementById('hEnd').value) || 24;
      state.minDuration = Number(document.getElementById('mDur').value) || 4;
      state.useCustomScanBounds = true;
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

  function astroSummaryHtml(checkId, isChecked, editBtnId) {
    const p = state.astrologerProfile;
    const saved = hasAstroProfile(p);
    const headline = formatAstroHeadline(p);
    const contact = formatAstroContactLine(p);
    return `
      <div class="astro-summary-box">
        <div class="row between" style="gap:6px">
          <div style="min-width:0;flex:1">
            <div style="font-size:0.8rem;font-weight:700;color:var(--maroon)">Astrologer / Purohit Profile</div>
            ${saved ? `
              <div class="muted" style="color:var(--ink);margin-top:2px">
                <strong>${esc(headline || p.phone || p.city)}</strong>${(headline && contact) ? ` · ${esc(contact)}` : (!headline && p.phone && p.city ? ` · ${esc(p.city)}` : '')}
              </div>
            ` : `
              <div class="muted" style="margin-top:2px">No default profile saved yet. Add your name, credentials, phone &amp; city once to reuse on all PDFs.</div>
            `}
          </div>
          <button type="button" class="link-btn" id="${editBtnId}">Edit Default Details</button>
        </div>
        <label class="toggle-check-row" for="${checkId}">
          <input type="checkbox" id="${checkId}" ${isChecked ? 'checked' : ''} />
          <span>Include Astrologer Details in PDF</span>
        </label>
      </div>
    `;
  }

  function renderStep4() {
    const el = document.getElementById('step4View');
    const tr = I.t(state.lang);
    const fCls = fontClass();
    const ap = state.astrologerProfile;
    const showAstroFooter = Boolean(state.meta.includeAstrologer && hasAstroProfile(ap));
    const astroSig = showAstroFooter ? formatAstroSignature(ap) : '';

    el.innerHTML = `
      <div class="card no-print">
        <div class="row between">
          <div>
            <h2 class="${fCls}">${esc(tr.step4Title)}</h2>
            <p class="muted">Reorder/remove shortlisted windows and print/download your Patrika PDF in ${esc(JI ? JI.langMeta(state.lang).nativeLabel : state.lang)}.</p>
          </div>
          <button type="button" class="btn-primary ${fCls}" id="printPatrikaBtn" ${state.shortlist.length ? '' : 'disabled'}>${esc(tr.downloadMuhurthaPdf || 'Download Muhurtha Patrika (PDF)')}</button>
        </div>
        <div class="grid-2" style="margin-top:12px">
          <label class="field">Yajamana Name<input class="input" id="mYajamana" value="${esc(state.meta.yajamanaName)}" placeholder="e.g. Sri Raghavendra Rao" /></label>
          <label class="field">Gotra<input class="input" id="mGotra" value="${esc(state.meta.gotra)}" placeholder="e.g. Bharadwaja" /></label>
          <label class="field">Venue / City<input class="input" id="mVenue" value="${esc(state.meta.venueCity)}" /></label>
        </div>
        <div style="margin-top:12px">
          ${astroSummaryHtml('mIncludeAstro', state.meta.includeAstrologer, 'mEditAstroBtn')}
        </div>
      </div>

      ${state.shortlist.length === 0 ? `<div class="card"><p class="muted">No Muhurthas shortlisted yet. Go to Step 3 and check "Add to Shortlist" on one or more windows.</p></div>` : `
        <div class="patrika-sheet">
          <div class="patrika-banner">
            <div class="kicker">Arunodaya Darpana · Complete Muhurtha Engine</div>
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
              ${w.businessContext ? (() => {
                const bc = w.businessContext;
                if (bc.mode === 'PARTNERSHIP') {
                  return `<div style="font-size:0.8rem;color:var(--maroon);margin-top:4px;line-height:1.45">
                    <div><strong>Mode:</strong> Partnership (2 Key Partners)</div>
                    ${(w.evals || []).map((ev) => `<div><strong>${esc(ev.role || 'Partner')}:</strong> ${esc(ev.displayLabel)} (${esc(ev.janmaNakshatra ? ev.janmaNakshatra.displayName : '')}${ev.janmaRashi ? ' / ' + esc(ev.janmaRashi.sanskritName) : ''}) · Tara #${ev.tara.index} ${esc(ev.tara.name)} · Chandra H${ev.chandra.houseFromJanma}</div>`).join('')}
                  </div>`;
                }
                if (bc.mode === 'COMPANY') {
                  const ev = (w.evals || [])[0];
                  const nakName = ev && ev.janmaNakshatra ? ev.janmaNakshatra.displayName : '';
                  const rashiName = ev && ev.janmaRashi ? ev.janmaRashi.sanskritName : '';
                  const sylPart = bc.detectedSyllable ? `, syllable &ldquo;${esc(bc.detectedSyllable)}&rdquo; [${bc.isManualOverride ? 'Manual' : 'Auto'}]` : '';
                  return `<div style="font-size:0.8rem;color:var(--maroon);margin-top:4px;line-height:1.45">
                    <strong>Mode:</strong> Company · <strong>${esc(bc.companyName || (ev && ev.displayLabel) || 'Entity')}</strong> · Nama Nakshatra: <strong>${esc(nakName)}</strong> (${esc(rashiName)}${sylPart})${ev ? ` · Tara #${ev.tara.index} ${esc(ev.tara.name)} · Chandra H${ev.chandra.houseFromJanma}` : ''}
                  </div>`;
                }
                const ev = (w.evals || [])[0];
                return `<div style="font-size:0.8rem;color:var(--maroon);margin-top:4px;line-height:1.45">
                  <strong>Mode:</strong> Proprietor · Owner: <strong>${esc(ev ? ev.displayLabel : '')}</strong>${ev && ev.janmaNakshatra ? ` (${esc(ev.janmaNakshatra.displayName)} / ${esc(ev.janmaRashi ? ev.janmaRashi.sanskritName : '')})` : ''}${ev ? ` · Tara #${ev.tara.index} ${esc(ev.tara.name)} · Chandra H${ev.chandra.houseFromJanma}` : ''}
                </div>`;
              })() : (w.evals && w.evals.length ? `<div style="font-size:0.78rem;color:var(--ok);font-weight:600">${w.evals.map((ev) => `${esc(ev.displayLabel)}: Tara #${ev.tara.index} ${esc(ev.tara.name)}, Chandra H${ev.chandra.houseFromJanma}`).join('  |  ')}</div>` : '')}
            </div>
          `).join('')}
          <div style="display:flex;justify-content:space-between;flex-wrap:wrap;gap:6px;border-top:1px solid var(--gold);padding-top:10px;font-size:0.78rem;color:var(--muted);margin-top:8px">
            <span>Arunodaya Darpana — Complete Muhurtha Engine</span>
            ${astroSig ? `<span style="color:var(--ink);font-weight:600">${esc(astroSig)}</span>` : ''}
          </div>
        </div>
      `}
    `;

    const bind = (id, key) => {
      const inp = document.getElementById(id);
      if (inp) inp.oninput = () => { state.meta[key] = inp.value; };
    };
    bind('mYajamana', 'yajamanaName'); bind('mGotra', 'gotra'); bind('mVenue', 'venueCity');
    const mInc = document.getElementById('mIncludeAstro');
    if (mInc) mInc.onchange = () => { state.meta.includeAstrologer = mInc.checked; render(); };
    const mEdit = document.getElementById('mEditAstroBtn');
    if (mEdit) mEdit.onclick = () => openAstroProfileModal();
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

  const ALL_LOCAL_CITIES = (E.MAJOR_INDIAN_CITIES && E.MAJOR_INDIAN_CITIES.length)
    ? E.MAJOR_INDIAN_CITIES
    : E.LOCATION_PRESETS;

  function filterLocalCities(query, limit = 8) {
    const q = String(query || '').trim().toLowerCase();
    if (!q) return ALL_LOCAL_CITIES.slice(0, limit);
    return ALL_LOCAL_CITIES.filter((c) =>
      c.name.toLowerCase().includes(q) ||
      String(c.state || '').toLowerCase().includes(q) ||
      String(c.country || '').toLowerCase().includes(q)
    ).slice(0, limit);
  }

  function resolveNominatimTz(countryCode, lon) {
    const cc = String(countryCode || '').toLowerCase();
    if (cc === 'in') return { ianaTz: 'Asia/Kolkata', tzOffsetHours: 5.5, tzLabel: 'IST' };
    if (cc === 'lk') return { ianaTz: 'Asia/Colombo', tzOffsetHours: 5.5, tzLabel: 'IST' };
    if (cc === 'np') return { ianaTz: 'Asia/Kathmandu', tzOffsetHours: 5.75, tzLabel: 'NPT' };
    if (cc === 'sg') return { ianaTz: 'Asia/Singapore', tzOffsetHours: 8.0, tzLabel: 'SGT' };
    if (cc === 'my') return { ianaTz: 'Asia/Kuala_Lumpur', tzOffsetHours: 8.0, tzLabel: 'MYT' };
    if (cc === 'ae') return { ianaTz: 'Asia/Dubai', tzOffsetHours: 4.0, tzLabel: 'GST' };
    if (cc === 'jp') return { ianaTz: 'Asia/Tokyo', tzOffsetHours: 9.0, tzLabel: 'JST' };
    if (cc === 'gb') return { ianaTz: 'Europe/London', tzOffsetHours: 0.0, tzLabel: 'GMT' };
    if (cc === 'de' || cc === 'fr' || cc === 'it' || cc === 'es' || cc === 'nl' || cc === 'ch') {
      return { ianaTz: 'Europe/Berlin', tzOffsetHours: 1.0, tzLabel: 'CET' };
    }
    if (cc === 'us' || cc === 'ca') {
      if (lon < -115) return { ianaTz: 'America/Los_Angeles', tzOffsetHours: -8.0, tzLabel: 'PST' };
      if (lon < -102) return { ianaTz: 'America/Denver', tzOffsetHours: -7.0, tzLabel: 'MST' };
      if (lon < -86) return { ianaTz: 'America/Chicago', tzOffsetHours: -6.0, tzLabel: 'CST' };
      return { ianaTz: 'America/New_York', tzOffsetHours: -5.0, tzLabel: 'EST' };
    }
    if (cc === 'au') {
      if (lon < 129) return { ianaTz: 'Australia/Perth', tzOffsetHours: 8.0, tzLabel: 'AWST' };
      if (lon < 141) return { ianaTz: 'Australia/Adelaide', tzOffsetHours: 9.5, tzLabel: 'ACST' };
      return { ianaTz: 'Australia/Sydney', tzOffsetHours: 10.0, tzLabel: 'AEST' };
    }
    const est = Math.round((lon / 15) * 2) / 2;
    const label = est === 0 ? 'UTC' : `UTC${est > 0 ? '+' : ''}${est}`;
    return { ianaTz: label, tzOffsetHours: est, tzLabel: label };
  }

  async function searchNominatimPlaces(query) {
    const resp = await fetch(
      `https://nominatim.openstreetmap.org/search?format=json&addressdetails=1&limit=8&q=${encodeURIComponent(query)}`,
      { headers: { Accept: 'application/json' } }
    );
    if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
    const items = await resp.json();
    if (!Array.isArray(items)) return [];
    return items.map((it) => {
      const lat = Number(it.lat);
      const lon = Number(it.lon);
      if (!Number.isFinite(lat) || !Number.isFinite(lon) || lat < -66 || lat > 66 || lon < -180 || lon > 180) return null;
      const addr = it.address || {};
      const name = it.name || addr.city || addr.town || addr.village || addr.hamlet || String(it.display_name || '').split(',')[0].trim();
      if (!name) return null;
      const state = addr.state || addr.county || '';
      const country = addr.country || '';
      const tz = resolveNominatimTz(addr.country_code, lon);
      return {
        name,
        state,
        country,
        latitude: lat,
        longitude: lon,
        tzOffsetHours: tz.tzOffsetHours,
        tzLabel: tz.tzLabel,
        ianaTz: tz.ianaTz
      };
    }).filter(Boolean);
  }

  function renderLocationOptionsHtml(items) {
    return items.map((it, idx) => {
      const sub = [it.state, it.country].filter(Boolean).join(', ');
      return `
        <button type="button" class="loc-option" data-loc-idx="${idx}">
          <span class="loc-option-main">
            <div class="loc-option-name">${esc(it.name)}</div>
            ${sub ? `<div class="loc-option-sub">${esc(sub)}</div>` : ''}
          </span>
          <span class="loc-option-tz">${esc(it.ianaTz || it.tzLabel)}</span>
        </button>
      `;
    }).join('');
  }

  let hpSearchTimer = null;
  let hpSearchSeq = 0;

  function buildHoroscopeData() {
    const h = state.horoscope;
    const ap = state.astrologerProfile;
    const includeAstro = Boolean(h.includeAstrologer && hasAstroProfile(ap));
    return JP.generate({
      name: h.name,
      fatherName: h.fatherName,
      motherName: h.motherName,
      gotra: h.gotra,
      genderId: h.genderId,
      birthDateIso: h.birthDateIso,
      birthTime: h.birthTime,
      birthPlace: h.birthPlace || state.location,
      astrologerName: includeAstro ? ap.name : '',
      astrologerTitle: includeAstro ? ap.title : '',
      astrologerContact: includeAstro ? formatAstroContactLine(ap) : '',
      ayanamshaId: state.ayanamshaId,
      masaSystem: state.masaSystem,
      lang: state.lang
    });
  }

  function renderHoroscope() {
    const el = document.getElementById('horoscopeView');
    if (!el) return;
    const h = state.horoscope;
    const stage = h.stage;

    const tr = I.t(state.lang);
    const fCls = fontClass();
    const hpStages = tr.hpStages || ['1. Details', '2. Preview', '3. Download'];
    const stageBar = `
      <div class="hp-stages no-print" role="navigation" aria-label="Horoscope steps">
        <button type="button" class="hp-stage-pill ${fCls} ${stage === 1 ? 'active' : 'done'}" data-hp-stage="1">${stage > 1 ? '✓ ' : ''}${esc(hpStages[0])}</button>
        <button type="button" class="hp-stage-pill ${fCls} ${stage === 2 ? 'active' : stage > 2 ? 'done' : ''}" data-hp-stage="2">${stage > 2 ? '✓ ' : ''}${esc(hpStages[1])}</button>
        <button type="button" class="hp-stage-pill ${fCls} ${stage === 3 ? 'active' : ''}" data-hp-stage="3">${esc(hpStages[2])}</button>
      </div>
    `;

    let bodyHtml = '';
    if (stage === 1) {
      const bp = h.birthPlace || state.location;
      bodyHtml = `
        <div class="card">
          <h2 class="${fCls}">${esc(tr.hpHeading || 'One Page Horoscope (Janma Patrika)')}</h2>
          <p class="muted ${fCls}">${esc(tr.hpIntro || 'Enter family, Gotra, and birth details below to generate a traditional single-page A4 Janma Patrika ready for matchmaking and print.')}</p>
          <div class="grid-2" style="margin-top:12px">
            <label class="field ${fCls}">${esc(tr.hpFullName || 'Full / Child Name')}
              <input type="text" class="input" id="hpName" value="${esc(h.name)}" placeholder="e.g. Aarav Rao" />
            </label>
            <label class="field ${fCls}">${esc(tr.hpGotra || 'Gotra')}
              <input type="text" class="input" id="hpGotra" value="${esc(h.gotra)}" placeholder="e.g. Bharadwaja" />
            </label>
            <label class="field ${fCls}">${esc(tr.hpFather || "Father's Name")}
              <input type="text" class="input" id="hpFather" value="${esc(h.fatherName)}" placeholder="Father's full name" />
            </label>
            <label class="field ${fCls}">${esc(tr.hpMother || "Mother's Name")}
              <input type="text" class="input" id="hpMother" value="${esc(h.motherName)}" placeholder="Mother's full name" />
            </label>
          </div>
          <div style="margin-top:12px">
            <div class="field ${fCls}" style="margin-bottom:6px">${esc(tr.hpGender || 'Gender')}</div>
            <div class="hp-gender-row">
              ${Object.values(JP.CHILD_GENDERS).map((g) => `<button type="button" class="btn-chip ${fCls} ${h.genderId === g.id ? 'active' : ''}" data-hp-gender="${g.id}">${esc(JI ? JI.gender(g.id, state.lang).label : g.label)}</button>`).join('')}
            </div>
          </div>
          <div class="grid-2" style="margin-top:12px">
            <label class="field ${fCls}">${esc(tr.hpBirthDate || 'Birth Date')}
              <input type="date" class="input" id="hpBirthDate" min="1900-01-01" max="2100-12-31" value="${esc(h.birthDateIso)}" />
            </label>
            <label class="field ${fCls}">${esc(tr.hpBirthTime || 'Birth Time')}
              <input type="time" class="input" step="60" id="hpBirthTime" value="${esc(h.birthTime)}" />
            </label>
          </div>
          <div class="loc-combobox" style="margin-top:12px">
            <label class="field ${fCls}">${esc(tr.hpBirthPlace || 'Birth Place (search any city, town, or village worldwide)')}
              <input type="text" class="input" id="hpPlaceSearch" autocomplete="off" placeholder="Search e.g. Udupi, Tirupati, Shimoga, London..." />
            </label>
            <div id="hpPlaceSelected" class="loc-selected-pill">
              <strong>📍 ${esc(bp.name)}</strong>
              <span class="muted">${esc(E.formatCoordinates(bp))}</span>
            </div>
            <div id="hpPlaceStatus" class="muted" style="margin-top:4px"></div>
            <div id="hpPlaceResults" class="loc-suggestions"></div>
            <details class="loc-manual-details" id="hpManualDetails">
              <summary class="${fCls}">${esc(tr.hpManualFallback || 'Enter Lat/Lon manually (offline fallback)')}</summary>
              <div class="loc-manual-body">
                <div class="grid-2">
                  <label class="field">Place Name
                    <input type="text" class="input" id="hpLocName" value="${esc(bp.name)}" />
                  </label>
                  <label class="field">Timezone Label
                    <input type="text" class="input" id="hpLocTzLabel" value="${esc(bp.tzLabel)}" />
                  </label>
                  <label class="field">Latitude (+N)
                    <input type="number" step="0.0001" class="input" id="hpLocLat" value="${esc(bp.latitude)}" />
                  </label>
                  <label class="field">Longitude (+E)
                    <input type="number" step="0.0001" class="input" id="hpLocLon" value="${esc(bp.longitude)}" />
                  </label>
                  <label class="field">UTC Offset (hrs)
                    <input type="number" step="0.25" class="input" id="hpLocTz" value="${esc(bp.tzOffsetHours)}" />
                  </label>
                </div>
              </div>
            </details>
          </div>
          <div style="margin-top:14px;padding-top:12px;border-top:1px solid var(--border)">
            ${astroSummaryHtml('hpIncludeAstro', h.includeAstrologer, 'hpEditAstroBtn')}
          </div>
          <div style="margin-top:14px">
            <button type="button" class="btn-primary ${fCls}" style="width:100%" id="hpToPreviewBtn">${esc(tr.hpPreviewBtn || 'Preview Horoscope →')}</button>
          </div>
        </div>
      `;
    } else if (stage === 2) {
      const data = buildHoroscopeData();
      const pd = data.pitruDosha;
      const pitruBannerHtml = (pd && pd.detected) ? (() => {
        const isStrong = pd.severity === 'STRONG';
        const hasMultiple = Array.isArray(pd.reasons) && pd.reasons.length > 1;
        const expanded = Boolean(h.pitruExpanded);
        return `
          <div class="pitru-alert ${isStrong ? 'pitru-strong' : 'pitru-amber'} no-print no-pdf print:hidden" role="alert" data-ui-only="true">
            <div class="pitru-alert-head">
              <div class="row" style="gap:8px;align-items:center;flex-wrap:wrap">
                <span class="pitru-badge">Pitru Dosha Detected — ${esc(pd.severityLabel)}</span>
                <span class="pitru-ui-tag">UI Preview Only · Excluded from PDF</span>
              </div>
              ${hasMultiple ? `<button type="button" id="pitruToggleBtn" class="pitru-toggle-btn" aria-expanded="${expanded}">${expanded ? 'Hide Details' : `Details (${pd.reasons.length})`}</button>` : ''}
            </div>
            <p class="pitru-summary">${esc(pd.summary)}</p>
            ${hasMultiple && expanded ? `<ul class="pitru-reasons">${pd.reasons.map((r) => `<li>${esc(r)}</li>`).join('')}</ul>` : ''}
          </div>
        `;
      })() : '';
      bodyHtml = `
        <div class="card no-print">
          ${pitruBannerHtml}
          <div class="row between">
            <div>
              <h2 class="${fCls}">${esc(tr.hpPreviewHeading || 'Preview Horoscope')}</h2>
              <p class="muted">${esc(data.safePdfFileName)} · ${esc(JI ? JI.langMeta(state.lang).nativeLabel : state.lang)} · A4</p>
            </div>
            <div class="row">
              <button type="button" class="btn-chip ${fCls} ${h.useParchment ? 'active' : ''}" id="hpBgParchment">${esc(tr.hpParchment || 'Parchment (#FAF6EE)')}</button>
              <button type="button" class="btn-chip ${fCls} ${!h.useParchment ? 'active' : ''}" id="hpBgWhite">${esc(tr.hpWhite || 'Plain White (Print)')}</button>
            </div>
          </div>
          <div style="margin-top:10px">
            ${astroSummaryHtml('hpPreviewIncludeAstro', h.includeAstrologer, 'hpPreviewEditAstroBtn')}
          </div>
          <div class="hp-actions-row" style="margin-top:12px">
            <button type="button" class="btn-outline ${fCls}" id="hpEditBtn">${esc(tr.hpEditBtn || '← Edit Details')}</button>
            <button type="button" class="btn-primary ${fCls}" id="hpDownloadBtn">${esc(tr.hpDownloadBtn || 'Download PDF')}</button>
          </div>
        </div>
        <div class="hp-preview-box">
          <div class="hp-preview-inner">${JP.renderSheetHtml(data, h.useParchment)}</div>
        </div>
      `;
    } else {
      const data = buildHoroscopeData();
      const L = data.localized || {};
      bodyHtml = `
        <div class="card hp-done-card">
          <div class="hp-done-icon" aria-hidden="true">✓</div>
          <h2 class="${fCls}">${esc(tr.hpReadyTitle || 'Horoscope Ready to Save')}</h2>
          <p class="muted" style="max-width:460px">Your print/save dialog was opened for <strong>${esc(data.safePdfFileName)}</strong>. Choose &ldquo;Save as PDF&rdquo; with portrait A4 paper and background graphics enabled for the best result.</p>
          <div class="hp-summary-grid ${fCls}">
            <strong>${esc(tr.hpFullName || 'Name')}</strong><span>${esc(data.name)}</span>
            <strong>${esc(tr.hpGotra || 'Gotra')}</strong><span>${esc(data.gotra || '—')}</span>
            <strong>${esc(tr.hpFather || 'Parents')}</strong><span>${esc(data.fatherName)} &amp; ${esc(data.motherName)}</span>
            <strong>${esc(tr.colNakshatra || 'Janma Nakshatra')}</strong><span>${esc(L.janmaNakshatra || data.janmaNakshatraKn)} (${esc(tr.hpPadaLabel || 'Pada')} ${data.janmaPada}) · ${esc(L.janmaRashi || data.janmaRashiKn)}</span>
            <strong>${esc(tr.hpBirthPlace || 'Birth Place')}</strong><span>${esc(data.birthPlace)}</span>
            <strong>${esc(tr.hpBirthDate || 'Birth Date & Time')}</strong><span>${esc(data.dobAndTimeDisplay)}</span>
          </div>
          <div class="hp-actions-row" style="width:100%;max-width:520px;margin-top:8px">
            <button type="button" class="btn-primary ${fCls}" id="hpReprintBtn">${esc(tr.hpReprint || 'Print / Save PDF Again')}</button>
            <button type="button" class="btn-outline ${fCls}" id="hpBackPreviewBtn">${esc(tr.hpBackPreview || 'Back to Preview')}</button>
          </div>
          <div class="hp-actions-row" style="width:100%;max-width:520px">
            <button type="button" class="btn-outline ${fCls}" id="hpDoneEditBtn">${esc(tr.hpEditBtn || 'Edit Details')}</button>
            <button type="button" class="btn-chip ${fCls}" id="hpCreateNewBtn">${esc(tr.hpCreateNew || 'Create Another Horoscope')}</button>
          </div>
        </div>
      `;
    }

    el.innerHTML = stageBar + bodyHtml;

    const ISO_DATE_RE = /^\d{4}-\d{2}-\d{2}$/;
    const TIME_RE = /^\d{2}:\d{2}$/;
    const syncStage1Fields = () => {
      if (stage !== 1) return;
      const read = (id) => document.getElementById(id);
      const nEl = read('hpName'); if (nEl) h.name = nEl.value;
      const gEl = read('hpGotra'); if (gEl) h.gotra = gEl.value;
      const fEl = read('hpFather'); if (fEl) h.fatherName = fEl.value;
      const mEl = read('hpMother'); if (mEl) h.motherName = mEl.value;
      const dEl = read('hpBirthDate'); if (dEl && ISO_DATE_RE.test(dEl.value)) h.birthDateIso = dEl.value;
      const tEl = read('hpBirthTime'); if (tEl && TIME_RE.test(tEl.value)) h.birthTime = tEl.value;
    };

    el.querySelectorAll('[data-hp-stage]').forEach((btn) => btn.onclick = () => {
      syncStage1Fields();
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
      const hpInc = document.getElementById('hpIncludeAstro');
      if (hpInc) hpInc.onchange = () => { h.includeAstrologer = hpInc.checked; };
      const hpEditAstro = document.getElementById('hpEditAstroBtn');
      if (hpEditAstro) hpEditAstro.onclick = () => openAstroProfileModal();
      const bDate = document.getElementById('hpBirthDate');
      if (bDate) {
        const commitDate = () => {
          if (ISO_DATE_RE.test(bDate.value)) h.birthDateIso = bDate.value;
        };
        bDate.oninput = commitDate;
        bDate.onchange = commitDate;
      }
      const bTime = document.getElementById('hpBirthTime');
      if (bTime) {
        const commitTime = () => {
          if (TIME_RE.test(bTime.value)) h.birthTime = bTime.value;
        };
        bTime.oninput = commitTime;
        bTime.onchange = commitTime;
      }

      const pSearch = document.getElementById('hpPlaceSearch');
      const pResults = document.getElementById('hpPlaceResults');
      const pStatus = document.getElementById('hpPlaceStatus');
      const pSelected = document.getElementById('hpPlaceSelected');
      const syncManualInputs = (loc) => {
        const set = (id, val) => { const node = document.getElementById(id); if (node) node.value = val; };
        set('hpLocName', loc.name);
        set('hpLocLat', loc.latitude);
        set('hpLocLon', loc.longitude);
        set('hpLocTz', loc.tzOffsetHours);
        set('hpLocTzLabel', loc.tzLabel);
        if (pSelected) {
          pSelected.innerHTML = `<strong>📍 ${esc(loc.name)}</strong><span class="muted">${esc(E.formatCoordinates(loc))}</span>`;
        }
      };
      const bindResultClicks = (items) => {
        if (!pResults) return;
        pResults.innerHTML = renderLocationOptionsHtml(items);
        pResults.querySelectorAll('[data-loc-idx]').forEach((btn) => btn.onclick = () => {
          const picked = items[Number(btn.dataset.locIdx)];
          if (!picked) return;
          h.birthPlace = picked;
          syncManualInputs(picked);
          if (pSearch) pSearch.value = '';
          pResults.innerHTML = '';
          if (pStatus) pStatus.textContent = '';
        });
      };
      if (pSearch && pResults) {
        pSearch.onfocus = () => {
          if (!pSearch.value.trim()) bindResultClicks(filterLocalCities('', 6));
        };
        pSearch.oninput = () => {
          clearTimeout(hpSearchTimer);
          const q = pSearch.value.trim();
          const local = filterLocalCities(q, 6);
          bindResultClicks(local);
          if (q.length < 2) {
            if (pStatus) pStatus.textContent = '';
            return;
          }
          const mySeq = ++hpSearchSeq;
          if (pStatus) pStatus.textContent = 'Searching worldwide…';
          hpSearchTimer = setTimeout(async () => {
            try {
              const remote = await searchNominatimPlaces(q);
              if (mySeq !== hpSearchSeq) return;
              if (remote.length) {
                bindResultClicks(remote);
                if (pStatus) pStatus.textContent = '';
              } else if (pStatus) {
                pStatus.textContent = local.length ? '' : 'No matches found. Try entering Lat/Lon manually below.';
              }
            } catch (e) {
              if (mySeq !== hpSearchSeq) return;
              if (pStatus) pStatus.textContent = 'Offline — pick a popular city above or enter Lat/Lon manually.';
            }
          }, 400);
        };
      }
      const applyManualPlace = () => {
        const lat = Number(document.getElementById('hpLocLat').value);
        const lon = Number(document.getElementById('hpLocLon').value);
        const tz = Number(document.getElementById('hpLocTz').value);
        h.birthPlace = {
          name: document.getElementById('hpLocName').value.trim() || 'Custom Location',
          latitude: Number.isFinite(lat) ? Math.max(-66, Math.min(66, lat)) : h.birthPlace.latitude,
          longitude: Number.isFinite(lon) ? Math.max(-180, Math.min(180, lon)) : h.birthPlace.longitude,
          tzOffsetHours: Number.isFinite(tz) ? Math.max(-12, Math.min(14, tz)) : h.birthPlace.tzOffsetHours,
          tzLabel: document.getElementById('hpLocTzLabel').value.trim() || 'UTC',
          ianaTz: ''
        };
        if (pSelected) {
          pSelected.innerHTML = `<strong>📍 ${esc(h.birthPlace.name)}</strong><span class="muted">${esc(E.formatCoordinates(h.birthPlace))}</span>`;
        }
      };
      ['hpLocName', 'hpLocLat', 'hpLocLon', 'hpLocTz', 'hpLocTzLabel'].forEach((id) => {
        const node = document.getElementById(id);
        if (node) node.oninput = applyManualPlace;
      });
      el.querySelectorAll('[data-hp-gender]').forEach((btn) => btn.onclick = () => {
        syncStage1Fields();
        h.genderId = btn.dataset.hpGender;
        render();
      });
      document.getElementById('hpToPreviewBtn').onclick = () => {
        syncStage1Fields();
        h.stage = 2;
        render();
        window.scrollTo({ top: 0, behavior: 'smooth' });
      };
    } else if (stage === 2) {
      const pitruToggleBtn = document.getElementById('pitruToggleBtn');
      if (pitruToggleBtn) pitruToggleBtn.onclick = () => { h.pitruExpanded = !h.pitruExpanded; render(); };
      document.getElementById('hpBgParchment').onclick = () => { h.useParchment = true; render(); };
      document.getElementById('hpBgWhite').onclick = () => { h.useParchment = false; render(); };
      const hpPrevInc = document.getElementById('hpPreviewIncludeAstro');
      if (hpPrevInc) hpPrevInc.onchange = () => { h.includeAstrologer = hpPrevInc.checked; render(); };
      const hpPrevEdit = document.getElementById('hpPreviewEditAstroBtn');
      if (hpPrevEdit) hpPrevEdit.onclick = () => openAstroProfileModal();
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
          includeAstrologer: hasAstroProfile(state.astrologerProfile),
          useParchment: true
        };
        render();
      };
    }
  }

  function showToast(message) {
    let el = document.getElementById('dpToastEl');
    if (!el) {
      el = document.createElement('div');
      el.id = 'dpToastEl';
      el.className = 'dp-toast';
      el.setAttribute('role', 'status');
      el.setAttribute('aria-live', 'polite');
      document.body.appendChild(el);
    }
    el.textContent = message;
    el.classList.add('show');
    clearTimeout(showToast._timer);
    showToast._timer = setTimeout(() => el.classList.remove('show'), 2200);
  }

  function renderDailyPanchanga() {
    const view = document.getElementById('dailyPanchangaView');
    if (!view || !DP) return;
    const dpState = state.dailyPanchanga;
    const dateObj = E.CivilDate.fromIso(dpState.dateIso);
    const loc = state.location || E.LOCATION_PRESETS[0];
    const cacheKey = `${dateObj.formatIso()}|${loc.name}|${loc.latitude}|${loc.longitude}|${loc.tzOffsetHours}|${state.ayanamshaId}`;
    const res = DP.generate(dateObj, loc, state.ayanamshaId);
    if (dpState.lastKey !== cacheKey) {
      dpState.lastKey = cacheKey;
      dpState.customText = null;
    }
    const activeText = dpState.customText !== null ? dpState.customText : res.text;
    const isEdited = dpState.customText !== null && dpState.customText !== res.text;
    const waHref = `https://wa.me/?text=${encodeURIComponent(activeText)}`;

    view.innerHTML = `
      <div class="card">
        <div class="dp-controls">
          <div>
            <h2 class="font-kn" style="margin:0;font-size:1.3rem">ದೈನಂದಿನ ಪಂಚಾಂಗ <span class="muted" style="font-size:0.86rem;font-weight:600">· Daily Panchanga</span></h2>
            <p class="muted" style="margin:4px 0 0">WhatsApp-ready traditional Kannada Panchanga with Sooryodaya-based Dinamana/8 timings.</p>
          </div>
          <div class="dp-date-group">
            <button type="button" id="dpPrevDayBtn" class="btn-outline" aria-label="Previous Day">‹ Prev</button>
            <label class="field" style="margin:0">Date
              <input type="date" id="dpDateInput" class="input" value="${esc(dateObj.formatIso())}" />
            </label>
            <button type="button" id="dpTodayBtn" class="btn-chip">Today</button>
            <button type="button" id="dpNextDayBtn" class="btn-outline" aria-label="Next Day">Next ›</button>
          </div>
        </div>

        <div class="dp-meta-grid">
          <div class="dp-meta-tile">
            <div class="dp-meta-label">Location</div>
            <div class="dp-meta-val">${esc(res.locationName)}</div>
          </div>
          <div class="dp-meta-tile">
            <div class="dp-meta-label">ಸೂ-ಉ / ಸೂ-ಅ</div>
            <div class="dp-meta-val">${esc(res.sunriseLabel)} / ${esc(res.sunsetLabel)}</div>
          </div>
          <div class="dp-meta-tile dp-kala" style="background-color:#1E120F;border:1px solid rgba(245,158,11,0.3);color:#FFF8EC;">
            <div class="dp-meta-label" style="color:#FCD34D;opacity:1;">ರಾಹುಕಾಲ (Seg ${res.rahu.segmentNumber}/8)</div>
            <div class="dp-meta-val" style="color:#FFF8EC;-webkit-text-fill-color:#FFF8EC;opacity:1;">${esc(res.rahu.startLabel)} - ${esc(res.rahu.endLabel)}</div>
          </div>
          <div class="dp-meta-tile dp-kala" style="background-color:#1E120F;border:1px solid rgba(245,158,11,0.3);color:#FFF8EC;">
            <div class="dp-meta-label" style="color:#FCD34D;opacity:1;">ಯಮಗಂಡಕಾಲ (Seg ${res.yamaganda.segmentNumber}/8)</div>
            <div class="dp-meta-val" style="color:#FFF8EC;-webkit-text-fill-color:#FFF8EC;opacity:1;">${esc(res.yamaganda.startLabel)} - ${esc(res.yamaganda.endLabel)}</div>
          </div>
          <div class="dp-meta-tile dp-kala" style="background-color:#1E120F;border:1px solid rgba(245,158,11,0.3);color:#FFF8EC;">
            <div class="dp-meta-label" style="color:#FCD34D;opacity:1;">ಗುಳಿಕಕಾಲ (Seg ${res.gulika.segmentNumber}/8)</div>
            <div class="dp-meta-val" style="color:#FFF8EC;-webkit-text-fill-color:#FFF8EC;opacity:1;">${esc(res.gulika.startLabel)} - ${esc(res.gulika.endLabel)}</div>
          </div>
          <div class="dp-meta-tile">
            <div class="dp-meta-label">Shaka / Kali</div>
            <div class="dp-meta-val">${res.gataShali}-${res.vartamanaShali} / ${res.gataKali}-${res.vartamanaKali}</div>
          </div>
        </div>
      </div>

      <div class="card">
        <div class="row between" style="flex-wrap:wrap;gap:8px">
          <div>
            <h3 style="margin:0">WhatsApp-Ready Panchanga Preview</h3>
            <span class="muted" style="font-size:0.8rem">All <code>_italic_</code> underscores and symbols are preserved. You may edit freely before copying.</span>
          </div>
          ${isEdited ? '<button type="button" id="dpResetBtn" class="btn-outline">Reset Text</button>' : ''}
        </div>

        <textarea id="dpOutputTextarea" class="dp-textarea" spellcheck="false" aria-label="Daily Panchanga WhatsApp message" style="background-color:#1E120F;color:#FFF8EC;-webkit-text-fill-color:#FFF8EC;border:1px solid rgba(245,158,11,0.3);opacity:1;">${esc(activeText)}</textarea>

        <div class="dp-actions">
          <button type="button" id="dpCopyBtn" class="btn-primary" style="min-height:48px">Copy for WhatsApp</button>
          <a id="dpShareLink" class="btn-whatsapp" href="${esc(waHref)}" target="_blank" rel="noopener noreferrer">Share on WhatsApp</a>
          <button type="button" id="dpChangeLocBtn" class="btn-outline" style="min-height:48px">Change Location (${esc(res.locationName)})</button>
        </div>
      </div>
    `;

    const textarea = document.getElementById('dpOutputTextarea');
    const shareLink = document.getElementById('dpShareLink');
    if (textarea) {
      textarea.oninput = () => {
        dpState.customText = textarea.value;
        if (shareLink) shareLink.href = `https://wa.me/?text=${encodeURIComponent(textarea.value)}`;
      };
    }
    const dateInput = document.getElementById('dpDateInput');
    if (dateInput) {
      dateInput.onchange = () => {
        if (dateInput.value) {
          dpState.dateIso = dateInput.value;
          dpState.customText = null;
          renderDailyPanchanga();
        }
      };
    }
    const shiftDate = (days) => {
      dpState.dateIso = E.CivilDate.fromIso(dpState.dateIso).plusDays(days).formatIso();
      dpState.customText = null;
      renderDailyPanchanga();
    };
    const prevBtn = document.getElementById('dpPrevDayBtn');
    if (prevBtn) prevBtn.onclick = () => shiftDate(-1);
    const nextBtn = document.getElementById('dpNextDayBtn');
    if (nextBtn) nextBtn.onclick = () => shiftDate(1);
    const todayBtn = document.getElementById('dpTodayBtn');
    if (todayBtn) todayBtn.onclick = () => {
      dpState.dateIso = E.CivilDate.today(loc.tzOffsetHours || 5.5).formatIso();
      dpState.customText = null;
      renderDailyPanchanga();
    };
    const resetBtn = document.getElementById('dpResetBtn');
    if (resetBtn) resetBtn.onclick = () => {
      dpState.customText = null;
      renderDailyPanchanga();
    };
    const copyBtn = document.getElementById('dpCopyBtn');
    if (copyBtn) copyBtn.onclick = async () => {
      const txt = textarea ? textarea.value : activeText;
      try {
        if (navigator.clipboard && navigator.clipboard.writeText) {
          await navigator.clipboard.writeText(txt);
        } else {
          const tmp = document.createElement('textarea');
          tmp.value = txt;
          tmp.style.position = 'fixed';
          tmp.style.opacity = '0';
          document.body.appendChild(tmp);
          tmp.select();
          document.execCommand('copy');
          document.body.removeChild(tmp);
        }
        showToast('Copied!');
      } catch (err) {
        showToast('Copy failed — please select and copy manually.');
      }
    };
    const changeLocBtn = document.getElementById('dpChangeLocBtn');
    if (changeLocBtn) changeLocBtn.onclick = () => {
      const locBtn = document.getElementById('locationBtn');
      if (locBtn) locBtn.click();
    };
  }

  function render() {
    refreshHeader();
    if (state.section === 'HOROSCOPE') {
      renderHoroscope();
      return;
    }
    if (state.section === 'DAILY_PANCHANGA') {
      renderDailyPanchanga();
      return;
    }
    if (state.section === 'PARIHARA') {
      if (window.ArunodayaParihara && window.ArunodayaParihara.isAuthorized()) {
        window.ArunodayaParihara.renderView(document.getElementById('pariharaView'));
      }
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
  const modeDailyPanchangaBtn = document.getElementById('modeDailyPanchangaBtn');
  if (modeDailyPanchangaBtn) modeDailyPanchangaBtn.onclick = () => {
    state.section = 'DAILY_PANCHANGA';
    render();
    window.scrollTo(0, 0);
  };
  const modePariharaBtn = document.getElementById('modePariharaBtn');
  if (modePariharaBtn) modePariharaBtn.onclick = () => {
    if (!window.ArunodayaParihara || !window.ArunodayaParihara.isAuthorized()) return;
    state.section = 'PARIHARA';
    render();
  };
  const langSelectEl = document.getElementById('langSelect');
  if (langSelectEl) {
    langSelectEl.value = state.lang;
    langSelectEl.onchange = () => {
      state.lang = langSelectEl.value;
      localStorage.setItem('arunodaya_lang', state.lang);
      render();
    };
  }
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

  // Reusable Astrologer / Purohit Profile Modal
  const astroModal = document.getElementById('astroProfileModal');
  function openAstroProfileModal() {
    if (!astroModal) return;
    const p = state.astrologerProfile;
    document.getElementById('apName').value = p.name || '';
    document.getElementById('apTitle').value = p.title || '';
    document.getElementById('apPhone').value = p.phone || '';
    document.getElementById('apCity').value = p.city || '';
    if (window.ArunodayaParihara && typeof window.ArunodayaParihara.syncAuthModalUi === 'function') {
      window.ArunodayaParihara.syncAuthModalUi();
    }
    astroModal.classList.remove('hidden');
  }
  const closeAstroModal = () => { if (astroModal) astroModal.classList.add('hidden'); };
  const astroProfileBtn = document.getElementById('astroProfileBtn');
  if (astroProfileBtn) astroProfileBtn.onclick = openAstroProfileModal;
  const apCloseTop = document.getElementById('apCloseTop');
  if (apCloseTop) apCloseTop.onclick = closeAstroModal;
  const apCancel = document.getElementById('apCancel');
  if (apCancel) apCancel.onclick = closeAstroModal;
  const apClear = document.getElementById('apClear');
  if (apClear) apClear.onclick = () => {
    state.astrologerProfile = saveAstroProfile({ name: '', title: '', phone: '', city: '' });
    state.horoscope.includeAstrologer = false;
    state.meta.includeAstrologer = false;
    closeAstroModal();
    render();
  };
  const apSave = document.getElementById('apSave');
  if (apSave) apSave.onclick = () => {
    const saved = saveAstroProfile({
      name: document.getElementById('apName').value,
      title: document.getElementById('apTitle').value,
      phone: document.getElementById('apPhone').value,
      city: document.getElementById('apCity').value
    });
    state.astrologerProfile = saved;
    const hasDetails = hasAstroProfile(saved);
    state.horoscope.includeAstrologer = hasDetails;
    state.meta.includeAstrologer = hasDetails;
    closeAstroModal();
    render();
  };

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
  let globalSearchSeq = 0;
  const globalSearchInput = document.getElementById('placeSearchInput');
  const bindGlobalResults = (items) => {
    const resEl = document.getElementById('placeResults');
    resEl.innerHTML = renderLocationOptionsHtml(items);
    resEl.querySelectorAll('[data-loc-idx]').forEach((row) => row.onclick = () => {
      const it = items[Number(row.dataset.locIdx)];
      if (!it) return;
      document.getElementById('locName').value = it.name;
      document.getElementById('locLat').value = it.latitude;
      document.getElementById('locLon').value = it.longitude;
      document.getElementById('locTz').value = it.tzOffsetHours;
      document.getElementById('locTzLabel').value = it.tzLabel;
      resEl.innerHTML = '';
    });
  };
  globalSearchInput.onfocus = () => {
    if (!globalSearchInput.value.trim()) bindGlobalResults(filterLocalCities('', 6));
  };
  globalSearchInput.oninput = (ev) => {
    clearTimeout(searchTimer);
    const q = ev.target.value.trim();
    const local = filterLocalCities(q, 6);
    bindGlobalResults(local);
    if (q.length < 2) return;
    const mySeq = ++globalSearchSeq;
    searchTimer = setTimeout(async () => {
      try {
        const remote = await searchNominatimPlaces(q);
        if (mySeq !== globalSearchSeq) return;
        if (remote.length) bindGlobalResults(remote);
      } catch (e) { /* keep instant local results on offline */ }
    }, 400);
  };

  window.ArunodayaAppBridge = {
    getAstroProfile: () => state.astrologerProfile,
    getLang: () => state.lang,
    getAyanamshaId: () => state.ayanamshaId,
    getMasaSystem: () => state.masaSystem,
    getDefaultLocation: () => ({ ...(state.location || E.LOCATION_PRESETS[0]) }),
    getLocationPresets: () => E.LOCATION_PRESETS.slice(),
    filterLocalCities: (q, limit = 6) => filterLocalCities(q, limit),
    searchNominatimPlaces: (q) => searchNominatimPlaces(q),
    formatCoordinates: (loc) => E.formatCoordinates(loc),
    getActiveHoroscope: () => {
      const h = state.horoscope;
      const bp = h.birthPlace || state.location || E.LOCATION_PRESETS[0];
      let janmaNakshatraLabel = '';
      let janmaRashiLabel = '';
      try {
        const d = buildHoroscopeData();
        const L = d.localized || {};
        janmaNakshatraLabel = `${L.janmaNakshatra || d.janmaNakshatraKn} (P${d.janmaPada})`;
        janmaRashiLabel = L.janmaRashi || d.janmaRashiKn;
      } catch { /* ignore */ }
      return {
        name: h.name || '',
        fatherName: h.fatherName || '',
        motherName: h.motherName || '',
        gotra: h.gotra || '',
        genderId: h.genderId || 'UNSPECIFIED',
        birthDateIso: h.birthDateIso || today.formatIso(),
        birthTime: h.birthTime || '06:30',
        birthPlace: { ...bp },
        useParchment: h.useParchment !== false,
        includeAstrologer: Boolean(h.includeAstrologer),
        nakshatraRashiSummary: [janmaNakshatraLabel, janmaRashiLabel].filter(Boolean).join(' / ')
      };
    },
    generatePatrika: (opts) => {
      const ap = state.astrologerProfile;
      const includeAstro = opts.includeAstrologer !== false && hasAstroProfile(ap);
      return JP.generate({
        name: opts.name || '',
        fatherName: opts.fatherName || '',
        motherName: opts.motherName || '',
        gotra: opts.gotra || '',
        genderId: opts.genderId || 'UNSPECIFIED',
        birthDateIso: opts.birthDateIso || today.formatIso(),
        birthTime: opts.birthTime || '06:30',
        birthPlace: opts.birthPlace || state.location || E.LOCATION_PRESETS[0],
        astrologerName: includeAstro ? ap.name : '',
        astrologerTitle: includeAstro ? ap.title : '',
        astrologerContact: includeAstro ? formatAstroContactLine(ap) : '',
        ayanamshaId: state.ayanamshaId,
        masaSystem: state.masaSystem,
        lang: state.lang
      });
    },
    openAstroProfileModal,
    onPariharaAuthChanged: (authorized) => {
      if (!authorized && state.section === 'PARIHARA') {
        state.section = 'MUHURTHA';
      }
      render();
    }
  };

  // Smooth shrinking sticky header on scroll with hysteresis (>40px compact, <10px expand)
  const appHeaderEl = document.querySelector('.app-header');
  if (appHeaderEl) {
    let isHeaderCompact = false;
    window.addEventListener('scroll', () => {
      const y = window.scrollY || document.documentElement.scrollTop || 0;
      if (!isHeaderCompact && y > 40) {
        isHeaderCompact = true;
        appHeaderEl.classList.add('compact');
      } else if (isHeaderCompact && y < 10) {
        isHeaderCompact = false;
        appHeaderEl.classList.remove('compact');
      }
    }, { passive: true });
  }

  if ('serviceWorker' in navigator) {
    window.addEventListener('load', () => navigator.serviceWorker.register('./sw.js').catch(() => {}));
  }

  render();
})();
