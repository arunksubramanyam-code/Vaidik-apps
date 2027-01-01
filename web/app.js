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
      sankalpaFull: false,
      engineId: localStorage.getItem('arunodaya_panchanga_engine') || 'drig',
      monthSystem: localStorage.getItem('arunodaya_panchanga_month_system') || 'amanta',
      janmashtamiTradition: localStorage.getItem('arunodaya_janmashtami_tradition') || 'smarta',
      viewMode: localStorage.getItem('arunodaya_panchanga_view') === 'calendar' ? 'calendar' : 'daily',
      calYear: today.year,
      calMonth: today.month,
      calSelectedDateIso: today.formatIso(),
      fromCalendarBreadcrumb: false,
      showAllBanners: false,
      showAnadhyayanaInfo: false,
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

  function ui(key, fallback) {
    if (JI && JI.UI && JI.UI[state.lang] && typeof JI.UI[state.lang][key] === 'string') {
      return JI.UI[state.lang][key];
    }
    return fallback;
  }

  function unitLbl(key, fallback) {
    return (JI && typeof JI.unit === 'function') ? JI.unit(key, state.lang) : fallback;
  }

  function kalaLbl(id, fallback) {
    return (JI && typeof JI.kala === 'function') ? JI.kala(id, state.lang) : fallback;
  }

  function ayanDisplay(id) {
    return (JI && typeof JI.ayanamshaName === 'function') ? JI.ayanamshaName(id, state.lang) : (id === 'KP' ? 'KP' : 'Lahiri');
  }

  function masaDisplay(sys) {
    const tr = I.t(state.lang);
    return sys === 'AMANTA' ? (tr.amanta || 'Amanta') : (tr.purnimanta || 'Purnimanta');
  }

  // ===== Direct Keyboard Date (DD/MM/YYYY) & Time (HH:MM + AM/PM) Helpers =====
  function pad2Num(n) {
    return String(n).padStart(2, '0');
  }

  function isoToDisplayDate(iso) {
    const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(String(iso || '').trim());
    return m ? `${m[3]}/${m[2]}/${m[1]}` : '';
  }

  function isRealCalendarDate(y, m, d) {
    if (!Number.isInteger(y) || !Number.isInteger(m) || !Number.isInteger(d)) return false;
    if (y < 1900 || y > 2100 || m < 1 || m > 12 || d < 1 || d > 31) return false;
    const dt = new Date(Date.UTC(y, m - 1, d));
    return dt.getUTCFullYear() === y && dt.getUTCMonth() === m - 1 && dt.getUTCDate() === d;
  }

  function parseDisplayDateToIso(str) {
    const s = String(str || '').trim();
    let d, m, y;
    let match = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(s);
    if (match) {
      d = Number(match[1]); m = Number(match[2]); y = Number(match[3]);
    } else if ((match = /^(\d{2})-(\d{2})-(\d{4})$/.exec(s))) {
      d = Number(match[1]); m = Number(match[2]); y = Number(match[3]);
    } else if ((match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(s))) {
      y = Number(match[1]); m = Number(match[2]); d = Number(match[3]);
    } else if ((match = /^(\d{2})(\d{2})(\d{4})$/.exec(s))) {
      d = Number(match[1]); m = Number(match[2]); y = Number(match[3]);
    } else {
      return null;
    }
    return isRealCalendarDate(y, m, d) ? `${y}-${pad2Num(m)}-${pad2Num(d)}` : null;
  }

  function formatDateInputMask(raw) {
    const s = String(raw || '').trim();
    const isoPaste = /^(\d{4})-(\d{2})-(\d{2})$/.exec(s);
    if (isoPaste) return `${isoPaste[3]}/${isoPaste[2]}/${isoPaste[1]}`;
    const dashPaste = /^(\d{2})-(\d{2})-(\d{4})$/.exec(s);
    if (dashPaste) return `${dashPaste[1]}/${dashPaste[2]}/${dashPaste[3]}`;
    const digits = s.replace(/\D/g, '').slice(0, 8);
    if (digits.length <= 2) return digits;
    if (digits.length <= 4) return `${digits.slice(0, 2)}/${digits.slice(2)}`;
    return `${digits.slice(0, 2)}/${digits.slice(2, 4)}/${digits.slice(4)}`;
  }

  function time24ToDisplay12(hhmm) {
    const m = /^(\d{1,2}):(\d{2})$/.exec(String(hhmm || '').trim());
    if (!m) return { text: '06:30', period: 'AM' };
    const h24 = Number(m[1]);
    const min = Number(m[2]);
    if (!Number.isInteger(h24) || h24 < 0 || h24 > 23 || !Number.isInteger(min) || min < 0 || min > 59) {
      return { text: '06:30', period: 'AM' };
    }
    const period = h24 >= 12 ? 'PM' : 'AM';
    const h12 = h24 % 12 === 0 ? 12 : h24 % 12;
    return { text: `${pad2Num(h12)}:${pad2Num(min)}`, period };
  }

  function formatTimeInputMask(raw) {
    const digits = String(raw || '').replace(/\D/g, '').slice(0, 4);
    if (digits.length <= 2) return digits;
    return `${digits.slice(0, 2)}:${digits.slice(2)}`;
  }

  function parseDisplayTimeTo24(text, currentPeriod) {
    const clean = String(text || '').trim();
    const digits = clean.replace(/\D/g, '');
    if (digits.length !== 4) return null;
    const hRaw = Number(digits.slice(0, 2));
    const min = Number(digits.slice(2, 4));
    if (!Number.isInteger(min) || min < 0 || min > 59) return null;
    // Detect 24-hour entry (e.g. 1430 -> 02:30 PM, 0015 -> 12:15 AM)
    if (hRaw >= 13 && hRaw <= 23) {
      const h12 = hRaw - 12;
      return {
        hhmm24: `${pad2Num(hRaw)}:${pad2Num(min)}`,
        display12: `${pad2Num(h12)}:${pad2Num(min)}`,
        period: 'PM',
        convertedFrom24: true
      };
    }
    if (hRaw === 0) {
      return {
        hhmm24: `00:${pad2Num(min)}`,
        display12: `12:${pad2Num(min)}`,
        period: 'AM',
        convertedFrom24: true
      };
    }
    if (hRaw >= 1 && hRaw <= 12) {
      const per = currentPeriod === 'PM' ? 'PM' : 'AM';
      let h24 = hRaw % 12;
      if (per === 'PM') h24 += 12;
      return {
        hhmm24: `${pad2Num(h24)}:${pad2Num(min)}`,
        display12: `${pad2Num(hRaw)}:${pad2Num(min)}`,
        period: per,
        convertedFrom24: false
      };
    }
    return null;
  }

  function renderWhatsAppMarkdownSafe(raw) {
    // XSS-safe: escape HTML first, then convert WhatsApp _italic_ and *bold* markers
    let html = esc(raw);
    html = html.replace(/\*([^\*\n]+)\*/g, '<strong>$1</strong>');
    html = html.replace(/(^|[\s,(])_([^_\n]+)_(?=[\s.,;:!?)]|$)/g, '$1<em>$2</em>');
    html = html.replace(/\n/g, '<br />');
    return html;
  }

  function copyTextToClipboard(txt) {
    if (navigator.clipboard && navigator.clipboard.writeText) {
      return navigator.clipboard.writeText(txt).then(() => true).catch(() => fallbackCopy(txt));
    }
    return Promise.resolve(fallbackCopy(txt));
  }

  function fallbackCopy(txt) {
    try {
      const tmp = document.createElement('textarea');
      tmp.value = txt;
      tmp.style.position = 'fixed';
      tmp.style.opacity = '0';
      document.body.appendChild(tmp);
      tmp.select();
      const ok = document.execCommand('copy');
      document.body.removeChild(tmp);
      return Boolean(ok);
    } catch (e) {
      return false;
    }
  }

  const WA_SVG_ICON = '<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M12.04 2C6.58 2 2.13 6.45 2.13 11.91c0 1.75.46 3.45 1.32 4.95L2 22l5.25-1.38a9.87 9.87 0 0 0 4.79 1.22h.01c5.46 0 9.91-4.45 9.91-9.91C21.96 6.45 17.5 2 12.04 2zm5.8 14.12c-.24.68-1.42 1.3-1.95 1.38-.5.08-1.13.11-1.82-.11-.42-.13-.96-.31-1.65-.61-2.9-1.25-4.79-4.18-4.94-4.38-.14-.2-1.18-1.57-1.18-3s.75-2.12 1.01-2.41c.27-.29.59-.36.79-.36.2 0 .4 0 .57.01.18.01.43-.07.67.51.24.59.84 2.04.91 2.19.07.15.12.32.02.52-.1.2-.15.32-.29.49-.15.17-.31.38-.44.51-.15.15-.3.31-.13.6.17.29.75 1.24 1.62 2.01 1.11.99 2.05 1.3 2.34 1.44.29.15.46.12.63-.07.17-.2.73-.85.92-1.14.2-.29.39-.24.66-.15.27.1 1.71.81 2 .95.29.15.49.22.56.34.07.12.07.7-.17 1.38z"/></svg>';

  const CALENDAR_SVG = '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="4" width="18" height="18" rx="2" ry="2"></rect><line x1="16" y1="2" x2="16" y2="6"></line><line x1="8" y1="2" x2="8" y2="6"></line><line x1="3" y1="10" x2="21" y2="10"></line></svg>';

  const CLOCK_SVG = '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="10"></circle><polyline points="12 6 12 12 16 14"></polyline></svg>';

  const COPY_SVG = '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="9" y="9" width="13" height="13" rx="2" ry="2"></rect><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"></path></svg>';

  function localizeStaticChrome() {
    const tr = I.t(state.lang);
    const setText = (sel, txt) => { const n = document.querySelector(sel); if (n && txt) n.textContent = txt; };
    const setPlaceholder = (id, txt) => { const n = document.getElementById(id); if (n && txt) n.placeholder = txt; };
    setText('#shortlistTray .tray-sub', ui('traySub', 'Multi-select windows for your Swastishree PDF Patrika'));
    const locModal = document.getElementById('locationModal');
    if (locModal) {
      const h3 = locModal.querySelector('h3'); if (h3) h3.textContent = tr.locTitle || 'Location & Timezone';
      setPlaceholder('placeSearchInput', ui('locSearchPlaceholder', 'Search any city worldwide...'));
      const sum = locModal.querySelector('details summary'); if (sum) sum.textContent = tr.hpManualFallback || 'Enter Lat/Lon manually (offline fallback)';
      const labels = locModal.querySelectorAll('.loc-manual-body label.field');
      const keys = [
        [ui('locPlaceName', 'Place Name'), 'locName'],
        [ui('locTzLabel', 'TZ Label'), 'locTzLabel'],
        [ui('locLat', 'Latitude (+N)'), 'locLat'],
        [ui('locLon', 'Longitude (+E)'), 'locLon'],
        [ui('locUtcOffset', 'UTC Offset (hrs)'), 'locTz']
      ];
      labels.forEach((lbl, idx) => {
        if (!keys[idx]) return;
        const inp = lbl.querySelector('input');
        lbl.textContent = keys[idx][0];
        if (inp) lbl.appendChild(inp);
      });
      setText('#locCancel', tr.cancel || 'Cancel');
      setText('#locApply', tr.applyLocation || 'Apply Location');
    }
    const astroModalEl = document.getElementById('astroProfileModal');
    if (astroModalEl) {
      setText('#astroProfileTitle', ui('astroModalTitle', 'Astrologer / Purohit Profile'));
      const desc = astroModalEl.querySelector('p.muted'); if (desc) desc.textContent = ui('astroModalDesc', 'Saved on this device and auto-populated in PDFs.');
      const lbls = astroModalEl.querySelectorAll('label.field');
      const astroLbls = [
        ui('astroNameLbl', 'Astrologer / Purohit Name'),
        ui('astroTitleLbl', 'Title / Credentials (optional)'),
        ui('astroPhoneLbl', 'Phone / WhatsApp'),
        ui('astroCityLbl', 'City / Address (optional)')
      ];
      lbls.forEach((lbl, idx) => {
        if (!astroLbls[idx]) return;
        const inp = lbl.querySelector('input');
        lbl.textContent = astroLbls[idx];
        if (inp) lbl.appendChild(inp);
      });
      setText('#apClear', ui('astroClear', 'Clear'));
      setText('#apCancel', tr.cancel || 'Cancel');
      setText('#apSave', ui('astroSave', 'Save Profile'));
      setText('#practitionerSignInBtn', ui('practitionerSignIn', 'Practitioner Sign-In'));
      setText('#practitionerSignOutBtn', ui('practitionerSignOut', 'Sign Out'));
      setText('#astroProfileModal a[href="./privacy.html"]', ui('privacyPolicy', 'Privacy Policy'));
      const closeBtn = document.getElementById('apCloseTop');
      if (closeBtn) closeBtn.setAttribute('aria-label', ui('close', 'Close'));
    }
    const astroBtn = document.getElementById('astroProfileBtn');
    if (astroBtn) {
      const t = ui('astroModalTitle', 'Astrologer / Purohit Profile');
      astroBtn.setAttribute('aria-label', t);
      astroBtn.title = t;
    }
    const waModal = document.getElementById('waPreviewModal');
    if (waModal) {
      setText('#waPreviewTitle', ui('dpWaModalTitle', 'WhatsApp Share Preview'));
      setText('#waMetaNote', ui('dpWaMetaNote', 'Rendered as WhatsApp displays *bold* and _italic_ formatting.'));
      setText('#waCopyTextBtn', ui('dpWaCopyText', 'Copy Text'));
      const waClose = document.getElementById('waCloseTop');
      if (waClose) waClose.setAttribute('aria-label', ui('dpWaClose', 'Close'));
      const waShare = document.getElementById('waModalShareLink');
      if (waShare) waShare.innerHTML = `${WA_SVG_ICON}<span>${esc(ui('dpShareWaBtn', 'Share to WhatsApp'))}</span>`;
    }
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
    document.getElementById('ayanBtn').innerHTML = `${esc(tr.ayanLabel || 'Ayan')}: <span id="ayanLabel">${esc(ayanDisplay(state.ayanamshaId))}</span>`;
    document.getElementById('masaBtn').innerHTML = `${esc(tr.masaLabel || 'Masa')}: <span id="masaLabel">${esc(masaDisplay(state.masaSystem))}</span>`;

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
      mBtn.textContent = pariharaAuthorized ? ui('modeMuhurthaShort', 'Muhurtha') : (tr.modeMuhurtha || 'Muhurtha Suite');
      mBtn.classList.toggle('active', isMuhurtha);
      mBtn.setAttribute('aria-selected', String(isMuhurtha));
    }
    if (hBtn) {
      hBtn.textContent = pariharaAuthorized ? ui('modeHoroscopeShort', 'Horoscope') : (tr.modeHoroscope || 'One Page Horoscope');
      hBtn.classList.toggle('active', isHoroscope);
      hBtn.setAttribute('aria-selected', String(isHoroscope));
    }
    if (dpBtn) {
      dpBtn.textContent = pariharaAuthorized ? ui('modePanchangaShort', 'Panchanga') : (ui('modeDailyPanchanga', 'Daily Panchanga'));
      dpBtn.classList.toggle('active', isDailyPanchanga);
      dpBtn.setAttribute('aria-selected', String(isDailyPanchanga));
    }
    if (pBtn) {
      pBtn.textContent = ui('modeParihara', 'Parihara & Prescription');
      pBtn.classList.toggle('hidden', !pariharaAuthorized);
      pBtn.classList.toggle('active', isParihara);
      pBtn.setAttribute('aria-selected', String(isParihara));
    }

    const wizardActive = Boolean(window.ArunodayaMuhurthaWizard && window.ArunodayaMuhurthaTaxonomy);
    const stepperEl = document.getElementById('muhurthaStepper');
    if (stepperEl) stepperEl.classList.toggle('hidden', !isMuhurtha || wizardActive);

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
    const showTray = !wizardActive && isMuhurtha && state.step === 3 && state.shortlist.length >= 0;
    tray.classList.toggle('hidden', !showTray);
    document.getElementById('trayCount').textContent = `${tr.selectedMuhurthas || 'Selected Muhurthas'}: ${state.shortlist.length}`;
    const trayBtn = document.getElementById('trayGoPatrika');
    if (trayBtn) trayBtn.textContent = tr.reviewPatrika || 'Review Patrika →';

    localizeStaticChrome();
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

  function wizardCtx() {
    return {
      state,
      render,
      ui,
      openWaPreviewModal,
      astroSummaryHtml,
      openAstroProfileModal,
      hasAstroProfile,
      formatAstroSignature
    };
  }

  function renderStep1() {
    const el = document.getElementById('step1View');
    if (window.ArunodayaMuhurthaWizard && window.ArunodayaMuhurthaTaxonomy) {
      window.ArunodayaMuhurthaWizard.renderStep1(el, wizardCtx());
      return;
    }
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
          <h3 style="margin:0;color:var(--maroon)">${esc(ui('s1BizModeTitle', 'Business Structure Mode'))}</h3>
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
            ${esc(ui('s1PartnerHint', 'Enter the two most critical partners—typically the Largest Shareholder and the Primary Executioner / Managing Partner.'))}
          </div>
        ` : ''}
      </div>
    ` : '';

    function renderCompanyBadgeInner(match, manual) {
      if (!match) {
        return `<p class="muted" style="margin:0">${esc(ui('s1CompanyHint', 'Type a company or brand name to auto-derive its Nama Nakshatra, Pada & Rashi using the 108-syllable Avakahada Chakra.'))}</p>`;
      }
      const tone = manual ? 'var(--warn)' : 'var(--ok)';
      const bg = manual ? '#FFF7EA' : '#EDF8F2';
      const bd = manual ? '#E5C896' : '#B7E1C8';
      const locNak = JI ? JI.nakshatra(Math.max(0, match.nakshatra.number - 1), state.lang)[0] : match.nakshatra.displayName;
      const locRashi = JI ? JI.rashi(Math.max(0, match.rashi.number - 1), state.lang) : match.rashi.sanskritName;
      return `
        <div style="padding:10px 12px;border-radius:10px;background:${bg};border:1px solid ${bd}">
          <div class="row between" style="gap:6px">
            <strong style="color:${tone}">${esc(ui('s1DetectedSyllable', 'Detected syllable'))}: &ldquo;${esc(match.matchedSyllable)}&rdquo;</strong>
            <span class="badge ${manual ? 'badge-warn' : 'badge-ok'}">${esc(manual ? ui('s1ManualOverride', 'Manual Override') : ui('s1AutoNama', 'Auto Nama'))}</span>
          </div>
          <div style="margin-top:4px;font-size:0.86rem">
            ${manual
              ? `${esc(ui('s1AutoNama', 'Auto Nama'))}: <strong>${esc(locNak)}</strong> P${match.pada} (${esc(locRashi)})`
              : `${esc(ui('s1JanmaNak', 'Nama Nakshatra'))}: <strong>${esc(locNak)}</strong> · ${esc(tr.hpPadaLabel || 'Pada')} ${match.pada} · ${esc(ui('s1DerivedRashi', 'Rashi'))}: <strong>${esc(locRashi)}</strong>`}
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
      const nakOpts = V.NAKSHATRAS.map((n) => `<option value="${n.id}" ${n.id === p.nakId ? 'selected' : ''}>${n.number}. ${esc(JI ? JI.nakshatra(n.number - 1, state.lang)[0] : n.displayName)}</option>`).join('');
      const padaOpts = [1, 2, 3, 4].map((num) => {
        const r = V.rashiForNakshatraPada(p.nakId, num);
        return `<option value="${num}" ${num === curPada ? 'selected' : ''}>${esc(tr.hpPadaLabel || 'Pada')} ${num} → ${esc(JI ? JI.rashi(r.number - 1, state.lang) : r.sanskritName)}</option>`;
      }).join('');
      return `
        <div class="card">
          <h3 style="margin-top:0;color:var(--maroon)">${esc(ui('s1CompanyTitle', 'Company / Brand Name (Avakahada Chakra)'))}</h3>
          <label class="field">${esc(ui('s1CompanyLbl', 'Company / Entity / Brand Name'))}
            <input class="input" id="companyNameInput" value="${esc(state.companyName)}" placeholder="${esc(ui('s1CompanyPh', 'e.g., Sri Lakshmi Traders, Kaveri Tech'))}" />
          </label>
          <div id="companyAutoBadge" style="margin-top:10px">
            ${renderCompanyBadgeInner(bizMatch, state.companyManualOverride)}
          </div>
          <div class="nak-pada-row" style="margin-top:10px">
            <label class="field">${esc(ui('s1NamaNakManual', 'Nama Nakshatra (Manual Override)'))}
              <select class="input" id="companyNakSelect" data-pnak="0">${nakOpts}</select>
            </label>
            <label class="field">${esc(tr.hpPadaLabel || 'Pada')}
              <select class="input" id="companyPadaSelect" data-ppada="0">${padaOpts}</select>
            </label>
          </div>
          <div class="derived-rashi-pill" id="companyDerivedRashi">
            <span class="muted">${esc(ui('s1DerivedRashi', 'Derived Rashi'))}</span>
            <strong>${esc(JI ? JI.rashi(derivedRashi.number - 1, state.lang) : derivedRashi.displayLabel)}</strong>
          </div>
          ${state.companyManualOverride && bizMatch ? `
            <div style="margin-top:10px">
              <button type="button" class="btn-outline" id="companyResetAutoBtn" style="min-height:44px">${esc(ui('s1ResetAuto', 'Reset to Auto'))}</button>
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
      const nakOpts = V.NAKSHATRAS.map((n) => `<option value="${n.id}" ${n.id === p.nakId ? 'selected' : ''}>${n.number}. ${esc(JI ? JI.nakshatra(n.number - 1, state.lang)[0] : n.displayName)}</option>`).join('');
      const padaOpts = [1, 2, 3, 4].map((num) => {
        const ra = V.rashiForNakshatraPada(p.nakId, num);
        return `<option value="${num}" ${num === curPada ? 'selected' : ''}>${esc(tr.hpPadaLabel || 'Pada')} ${num} → ${esc(JI ? JI.rashi(ra.number - 1, state.lang) : ra.sanskritName)}</option>`;
      }).join('');
      return `
        <div class="card">
          <div class="row between">
            <h3>${esc(p.role)} ${esc(ui('s1DetailsSuffix', 'Details'))}</h3>
            <div class="row">
              <button type="button" class="btn-chip ${!p.useBirth ? 'active' : ''}" data-pmode="${idx}:nak">${esc(ui('s1ModeNak', 'Nakshatra'))}</button>
              <button type="button" class="btn-chip ${p.useBirth ? 'active' : ''}" data-pmode="${idx}:birth">${esc(ui('s1ModeBirth', 'Birth Chart'))}</button>
            </div>
          </div>
          <div class="grid-2" style="margin-top:8px">
            <label class="field">${esc(p.role)} ${esc(ui('s1NameOpt', 'Name (optional)'))}
              <input class="input" data-pname="${idx}" value="${esc(p.name)}" placeholder="${esc(ui('s1NamePh', 'Enter full name'))}" />
            </label>
            ${p.useBirth ? `
              <label class="field">${esc(tr.hpBirthDate || 'Birth Date')}
                <input type="date" class="input" data-pbdate="${idx}" value="${esc(p.birthDateIso)}" />
              </label>
              <label class="field">${esc(ui('s1BirthTimePrec', 'Birth Time (1-min precision)'))}
                <input type="time" class="input" step="60" data-pbtime="${idx}" value="${esc(p.birthTime)}" />
              </label>
              <label class="field">${esc(ui('s1BirthPlace', 'Birth Place'))}
                <select class="input" data-pbplace="${idx}">
                  ${E.LOCATION_PRESETS.map((loc, li) => `<option value="${li}" ${loc.name === p.birthPlace.name ? 'selected' : ''}>${esc(loc.name)}</option>`).join('')}
                </select>
              </label>
              <label class="field">${esc(ui('s1FatherOpt', "Father's Name (optional)"))}
                <input class="input" data-pfather="${idx}" value="${esc(p.fatherName || '')}" placeholder="${esc(ui('s1FatherPh', "Father's name"))}" />
              </label>
              <label class="field">${esc(ui('s1MotherOpt', "Mother's Name (optional)"))}
                <input class="input" data-pmother="${idx}" value="${esc(p.motherName || '')}" placeholder="${esc(ui('s1MotherPh', "Mother's name"))}" />
              </label>
              <label class="field">${esc(ui('s1ChildGender', 'Gender (for Patrika)'))}
                <select class="input" data-pgender="${idx}">
                  ${Object.values(JP.CHILD_GENDERS).map((g) => `<option value="${g.id}" ${(p.genderId || 'UNSPECIFIED') === g.id ? 'selected' : ''}>${esc(JI ? JI.gender(g.id, state.lang).label : g.label)}</option>`).join('')}
                </select>
              </label>
            ` : `
              <div class="nak-pada-row" style="grid-column: 1 / -1">
                <label class="field">${esc(ui('s1JanmaNak', 'Janma Nakshatra'))}
                  <select class="input" data-pnak="${idx}">${nakOpts}</select>
                </label>
                <label class="field">${esc(tr.hpPadaLabel || 'Pada')}
                  <select class="input" data-ppada="${idx}">${padaOpts}</select>
                </label>
              </div>
              <div class="derived-rashi-pill" style="grid-column: 1 / -1; margin-top: 0">
                <span class="muted">${esc(ui('s1DerivedRashi', 'Derived Janma Rashi'))}</span>
                <strong>${esc(JI ? JI.rashi(derivedRashi.number - 1, state.lang) : derivedRashi.displayLabel)}</strong>
              </div>
            `}
          </div>
          ${r && r.natalChart ? `<p class="muted" style="margin-top:8px;color:var(--maroon)">${esc(ui('s1AutoCalc', 'Auto-calculated'))}: <strong>${esc(JI ? JI.nakshatra(r.natalChart.janmaNakshatra.number - 1, state.lang)[0] : r.natalChart.janmaNakshatra.displayName)}</strong> (P${r.natalChart.janmaNakshatraPada}) · ${esc(JI ? JI.rashi(r.natalChart.janmaRashi.number - 1, state.lang) : r.natalChart.janmaRashi.sanskritName)} · ${esc(ui('s3Lagna', 'Lagna'))} ${esc(JI ? JI.rashi(r.natalChart.janmaLagnaRashi.number - 1, state.lang) : r.natalChart.janmaLagnaRashi.sanskritName)} ${esc(E.formatDegMin(r.natalChart.janmaLagnaDeg % 30))}</p>` : ''}
          ${p.useBirth ? `
            <div style="margin-top:10px">
              <button type="button" class="btn-outline" style="width:100%" data-jp-preview="${idx}">
                ${esc(ui('s1PreviewPatrikaBtn', 'Preview & Download Janma Patrika PDF'))}
              </button>
            </div>
          ` : `
            <div style="margin-top:10px">
              <button type="button" class="btn-outline" style="width:100%" data-pmode="${idx}:birth">
                ${esc(ui('s1EnterBirthBtn', 'Enter Birth Chart & Parents for Janma Patrika PDF'))}
              </button>
            </div>
          `}
        </div>
      `;
    }).join('');

    const readinessHtml = state.readiness.map((r) => `
      <div style="border:1px solid var(--border);border-radius:10px;padding:10px;background:#FFFDFB;margin-top:8px">
        <div class="row between">
          <strong>${esc(r.displayLabel)}: ${esc(JI ? JI.nakshatra(r.janmaNakshatra.number - 1, state.lang)[0] : r.janmaNakshatra.displayName)} · ${esc(JI ? JI.rashi(r.janmaRashi.number - 1, state.lang) : r.janmaRashi.displayLabel)}</strong>
          ${r.activeDasha ? `<span class="badge badge-ok">${esc(ui('s1DashaPrefix', 'Dasha'))}: ${esc(r.activeDasha.summary)}</span>` : ''}
        </div>
        <p class="muted" style="margin-top:4px">${esc(ui('s1AvoidAshtama', 'Avoid Ashtama Chandra (Moon in'))} <strong>${esc(JI ? JI.rashi(r.eighthRashi.number - 1, state.lang) : r.eighthRashi.sanskritName)}</strong>): ${r.upcomingAshtamaDates.slice(0, 5).map((d) => `<span class="badge badge-bad" style="margin-right:4px">${esc(d.formatShort())}</span>`).join('') || esc(ui('s1NoneNext30', 'None in next 30d'))}</p>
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
    if (window.ArunodayaMuhurthaWizard && window.ArunodayaMuhurthaTaxonomy) {
      window.ArunodayaMuhurthaWizard.renderStep2(el, wizardCtx());
      return;
    }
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
          ${profile.optionalSunday ? `<button type="button" class="btn-chip ${state.includeSunday ? 'active' : ''}" id="toggleSun">${esc(ui('s2SundayOpt', 'Sunday (if clean)'))}</button>` : ''}
          <button type="button" class="btn-chip ${state.hideBadChandra ? 'active' : ''}" id="toggleBadCh">${esc(ui('s2HideBadCh', 'Hide Chandra 6/8/12'))}</button>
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
        ${(sum.excludedTaraChandra > 0 || profile.enforceFavorableTaraAndNoAshtama) ? `<div><div class="stat-val" style="color:var(--warn)">${sum.excludedTaraChandra || 0}</div><div class="stat-lbl">${esc(ui('s2TaraEighth', 'Tara/8th'))}</div></div>` : ''}
      </div>
      <div class="row">
        <span class="muted"><strong>${esc(ui('s2Sort', 'Sort:'))}</strong></span>
        ${[['DATE', ui('s2SortDate', 'Date ↑')], ['TARA', ui('s2SortTara', 'Best Tarabala')], ['CHANDRA', ui('s2SortChandra', 'Best Chandrabala')], ['UTTARAYANA', ui('s2SortUttara', 'Uttarayana')]].map(([k, l]) => `<button type="button" class="btn-chip ${state.sortKey === k ? 'active' : ''}" data-sort="${k}">${esc(l)}</button>`).join('')}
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
                <td>${d.evals.map((ev) => `<div class="mono">${esc(ev.displayLabel)}: T#${ev.tara.index} ${esc(JI && JI.tarabala ? JI.tarabala(ev.tara.index, state.lang) : ev.tara.name)} · C-H${ev.chandra.houseFromJanma}</div>`).join('')}</td>
                <td>${statusBadge(d.overallStatus)}</td>
              </tr>`;
            }).join('') || `<tr><td colspan="7" style="text-align:center;padding:20px">${esc(ui('s2NoDates', 'No dates matched. Try expanding the range or disabling Hide Chandra 6/8/12.'))}</td></tr>`}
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
    if (window.ArunodayaMuhurthaWizard && window.ArunodayaMuhurthaTaxonomy) {
      window.ArunodayaMuhurthaWizard.renderStep3(el, wizardCtx());
      return;
    }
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
          <label class="field" style="flex-direction:row;align-items:center;gap:4px">${esc(ui('s3From', 'From'))} <input id="hStart" type="number" min="0" max="23" value="${state.scanStartHour}" class="input" style="width:68px" /></label>
          <label class="field" style="flex-direction:row;align-items:center;gap:4px">${esc(ui('s3To', 'To'))} <input id="hEnd" type="number" min="1" max="24" value="${state.scanEndHour}" class="input" style="width:68px" /></label>
          <label class="field" style="flex-direction:row;align-items:center;gap:4px">${esc(ui('s3MinDur', 'Min(m)'))} <input id="mDur" type="number" min="1" max="30" value="${state.minDuration}" class="input" style="width:68px" /></label>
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
        <div><div class="stat-val">${d.cPan}</div><div class="stat-lbl">${esc(ui('s3Panchaka', 'Panchaka'))}</div></div>
      </div>
      ${((d.trimmedGandantaSlices || 0) > 0 || (d.trimmedDurmuhurthaSlices || 0) > 0) ? `
        <div class="card card-warm"><p class="muted" style="color:var(--warn)">
          Trimmed ${d.trimmedGandantaSlices || 0} Gandanta and ${d.trimmedDurmuhurthaSlices || 0} Durmuhurtha 15m slice(s).
        </p></div>
      ` : ''}
      ${d.cPreNoon > 0 ? `<div class="card"><p class="muted" style="color:var(--warn)">Upanayana pre-noon rule excluded ${d.cPreNoon} afternoon slice(s).</p></div>` : ''}
      ${(() => {
        const rejEntries = Object.entries(d.rejectionCounts || {}).sort((a, b) => b[1] - a[1]);
        const openAttr = rep.windows.length <= 2 ? 'open' : '';
        return `
          <details class="diag-box" ${openAttr}>
            <summary>${esc(ui('s3Diagnostics', 'Filter Diagnostics'))} · ${rep.windows.length} ${esc(ui('s3WindowsFound', 'window(s) found'))} · ${rejEntries.reduce((s, x) => s + x[1], 0)} ${esc(ui('s3Events', 'blocked/trimmed slice event(s)'))}</summary>
            <div class="diag-body">
              <div class="muted" style="margin-bottom:6px">
                ${esc(ui('s3DaytimeScan', 'Daytime scan'))}: ${d.totalSlotsScanned || 0} × ${d.intervalMinutes || 15}m (${d.cTier1 || 0} Tier-1 · ${d.cAll || 0} ${esc(ui('s3FiveGate', '5-Gate'))})
              </div>
              ${rejEntries.length ? `
                <div class="diag-list">
                  ${rejEntries.map(([label, cnt]) => `<div class="diag-row"><span>${esc(label)}</span><strong class="mono">${cnt}</strong></div>`).join('')}
                </div>
              ` : `<div class="muted" style="color:var(--ok)">${esc(ui('s3ZeroBlocked', 'Zero slices were blocked or trimmed during this scan.'))}</div>`}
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
              <input type="checkbox" class="check-lg" data-shortlist-idx="${idx}" ${checked ? 'checked' : ''} aria-label="${esc(ui('s3AddShortlist', 'Add to Shortlist'))}" />
              <div style="flex:1;min-width:0">
                <div class="row between">
                  <strong class="mono" style="color:var(--maroon);font-size:0.94rem">${esc(w.timeRangeText)} ${esc(w.location.tzLabel)} (${w.durationMinutes} ${esc(unitLbl('min', 'min'))})</strong>
                  <div class="row" style="gap:6px">
                    ${w.passedAllFiveGates ? `<span class="badge badge-bonus">★ ${esc(ui('s3FiveGate', '5-Gate'))}</span>` : ''}
                    <span class="badge badge-ok">${esc(ui('s3Score', 'Score'))} ${comp >= 0 ? '+' : ''}${comp}</span>
                  </div>
                </div>
                <div class="muted" style="margin-top:2px">
                  ${esc(ui('s3Lagna', 'Lagna'))} <strong>${esc(w.lagnaSpanText)}</strong> · ${esc(ui('s3Pushkara', 'Pushkara D9'))} #${w.lagnaD9.navamshaInSign} (${esc(JI ? JI.rashi(Math.max(0, w.lagnaD9.navamshaRashi.number - 1), state.lang) : w.lagnaD9.navamshaRashi.sanskritName)}) · D60 ${esc(w.representativeLagnaD60.name)} #${w.representativeLagnaD60.number}
                </div>
                <div class="muted ${fontClass()}">
                  KP Cusp ${w.targetCusp} CSL: <strong>${esc(w.targetCsl.displayName)}</strong> → H[${w.matchedHouses.join(',')}] · ${esc(ui('s3Panchaka', 'Panchaka'))}: <strong>${esc(locPanchaka)}</strong> (${esc(ui('s3Rem', 'Rem'))} ${w.panchaka.remDisplay})
                </div>
                ${(w.evals && w.evals.length) ? `
                  <div class="row" style="margin-top:6px;gap:6px;flex-wrap:wrap">
                    ${w.evals.map((ev) => {
                      const shortLbl = (ev.name && ev.name.trim()) ? ev.name.trim()
                        : (ev.displayLabel || ev.role || '');
                      const isBad = ev.isAshtama || ev.tara.status === 'INAUSPICIOUS';
                      return `<span class="badge ${isBad ? 'badge-bad' : 'badge-ok'}">${esc(shortLbl)}: ${esc(JI && JI.tarabala ? JI.tarabala(ev.tara.index, state.lang) : ev.tara.name)} (Ch H${ev.chandra.houseFromJanma})</span>`;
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
      }).join('') || `<div class="card"><p class="muted">${esc(ui('s3NoWindows', 'No daytime Lagna windows passed core Tier-1 Shastric checks. Expand Filter Diagnostics above or try another date.'))}</p></div>`}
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
            <div style="font-size:0.8rem;font-weight:700;color:var(--maroon)">${esc(ui('astroModalTitle', 'Astrologer / Purohit Profile'))}</div>
            ${saved ? `
              <div class="muted" style="color:var(--ink);margin-top:2px">
                <strong>${esc(headline || p.phone || p.city)}</strong>${(headline && contact) ? ` · ${esc(contact)}` : (!headline && p.phone && p.city ? ` · ${esc(p.city)}` : '')}
              </div>
            ` : `
              <div class="muted" style="margin-top:2px">${esc(ui('astroSavedNone', 'No default profile saved yet. Add your name, credentials, phone & city once to reuse on all PDFs.'))}</div>
            `}
          </div>
          <button type="button" class="link-btn" id="${editBtnId}">${esc(ui('astroEditDefault', 'Edit Default Details'))}</button>
        </div>
        <label class="toggle-check-row" for="${checkId}">
          <input type="checkbox" id="${checkId}" ${isChecked ? 'checked' : ''} />
          <span>${esc(ui('astroIncludeInPdf', 'Include Astrologer Details in PDF'))}</span>
        </label>
      </div>
    `;
  }

  function renderStep4() {
    const el = document.getElementById('step4View');
    if (window.ArunodayaMuhurthaWizard && window.ArunodayaMuhurthaTaxonomy) {
      window.ArunodayaMuhurthaWizard.renderStep4(el, wizardCtx());
      return;
    }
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
            <p class="muted">${esc(ui('s4ReorderHint', 'Reorder or remove shortlisted windows and print/download your Patrika PDF.'))}</p>
          </div>
          <button type="button" class="btn-primary ${fCls}" id="printPatrikaBtn" ${state.shortlist.length ? '' : 'disabled'}>${esc(tr.downloadMuhurthaPdf || 'Download Muhurtha Patrika (PDF)')}</button>
        </div>
        <div class="grid-2" style="margin-top:12px">
          <label class="field">${esc(ui('s4Yajamana', 'Yajamana Name'))}<input class="input" id="mYajamana" value="${esc(state.meta.yajamanaName)}" placeholder="${esc(ui('s1NamePh', 'Enter full name'))}" /></label>
          <label class="field">${esc(tr.hpGotra || 'Gotra')}<input class="input" id="mGotra" value="${esc(state.meta.gotra)}" placeholder="${esc(tr.hpGotra || 'Gotra')}" /></label>
          <label class="field">${esc(ui('s4Venue', 'Venue / City'))}<input class="input" id="mVenue" value="${esc(state.meta.venueCity)}" /></label>
        </div>
        <div style="margin-top:12px">
          ${astroSummaryHtml('mIncludeAstro', state.meta.includeAstrologer, 'mEditAstroBtn')}
        </div>
      </div>

      ${state.shortlist.length === 0 ? `<div class="card"><p class="muted">${esc(ui('s4Empty', 'No Muhurthas shortlisted yet. Go to Step 3 and check "Add to Shortlist" on one or more windows.'))}</p></div>` : `
        <div class="patrika-sheet">
          <div class="patrika-banner">
            <div class="kicker">${esc(tr.brand)} · ${esc(ui('s4BannerSub', 'Complete Muhurtha Engine'))}</div>
            <h2 class="${fCls}">${esc(tr.patrikaTitle)}</h2>
            <div style="font-size:0.82rem;color:#F7E6C4">${esc(profileTitle(S.profileById(state.shortlist[0].profileId)))} · ${state.shortlist.length} ${esc(ui('s4PreferredOpts', 'Preferred Option(s)'))}</div>
          </div>
          ${(state.meta.yajamanaName || state.meta.gotra || state.meta.venueCity) ? `
            <div style="display:flex;justify-content:space-between;flex-wrap:wrap;gap:8px;padding:8px 12px;background:#FBF4E8;border:1px solid #DEC496;border-radius:6px;font-size:0.84rem">
              <div>${state.meta.yajamanaName ? `<strong>${esc(ui('s4Yajamana', 'Yajamana'))}:</strong> ${esc(state.meta.yajamanaName)} ` : ''}${state.meta.gotra ? `· <strong>${esc(tr.hpGotra || 'Gotra')}:</strong> ${esc(state.meta.gotra)}` : ''}</div>
              <div><strong>${esc(ui('s4Venue', 'Venue'))}:</strong> ${esc(state.meta.venueCity)} · ${esc(ayanDisplay(state.ayanamshaId))} · ${esc(masaDisplay(state.masaSystem))}</div>
            </div>
          ` : ''}
          <h3 class="${fCls}" style="margin:2px 0;color:var(--crimson)">${esc(tr.selectedTitle)}</h3>
          ${state.shortlist.map((w, idx) => `
            <div class="patrika-option">
              <div class="row between">
                <strong>${esc(ui('s4Option', 'Option'))} ${idx + 1} · ${esc(w.date.formatShort())} (${esc(JI ? JI.vara(w.date.dayOfWeek(), state.lang) : w.date.varaSanskrit())}) · ${esc(w.timeRangeText)} ${esc(w.location.tzLabel)}</strong>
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
    if (typeof h.dateText !== 'string') h.dateText = isoToDisplayDate(h.birthDateIso);
    if (typeof h.timeText !== 'string' || !h.timePeriod) {
      const t12 = time24ToDisplay12(h.birthTime);
      h.timeText = t12.text;
      h.timePeriod = t12.period;
    }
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
      const dateDigitsLen = String(h.dateText || '').replace(/\D/g, '').length;
      const showDateErr = Boolean((h.dateTouched || dateDigitsLen === 8) && !parseDisplayDateToIso(h.dateText));
      const timeDigitsLen = String(h.timeText || '').replace(/\D/g, '').length;
      const showTimeErr = Boolean((h.timeTouched || timeDigitsLen === 4) && !parseDisplayTimeTo24(h.timeText, h.timePeriod));

      bodyHtml = `
        <div class="card">
          <h2 class="${fCls}">${esc(tr.hpHeading || 'One Page Horoscope (Janma Patrika)')}</h2>
          <p class="muted ${fCls}">${esc(tr.hpIntro || 'Enter family, Gotra, and birth details below to generate a traditional single-page A4 Janma Patrika ready for matchmaking and print.')}</p>
          <div class="grid-2" style="margin-top:12px">
            <label class="field ${fCls}">${esc(tr.hpFullName || 'Full / Child Name')}
              <input type="text" class="input" id="hpName" value="${esc(h.name)}" placeholder="${esc(ui('s1NamePh', 'Enter full name'))}" />
            </label>
            <label class="field ${fCls}">${esc(tr.hpGotra || 'Gotra')}
              <input type="text" class="input" id="hpGotra" value="${esc(h.gotra)}" placeholder="${esc(tr.hpGotra || 'Gotra')}" />
            </label>
            <label class="field ${fCls}">${esc(tr.hpFather || "Father's Name")}
              <input type="text" class="input" id="hpFather" value="${esc(h.fatherName)}" placeholder="${esc(ui('s1FatherPh', "Father's name"))}" />
            </label>
            <label class="field ${fCls}">${esc(tr.hpMother || "Mother's Name")}
              <input type="text" class="input" id="hpMother" value="${esc(h.motherName)}" placeholder="${esc(ui('s1MotherPh', "Mother's name"))}" />
            </label>
          </div>
          <div style="margin-top:12px">
            <div class="field ${fCls}" style="margin-bottom:6px">${esc(tr.hpGender || 'Gender')}</div>
            <div class="hp-gender-row">
              ${Object.values(JP.CHILD_GENDERS).map((g) => `<button type="button" class="btn-chip ${fCls} ${h.genderId === g.id ? 'active' : ''}" data-hp-gender="${g.id}">${esc(JI ? JI.gender(g.id, state.lang).label : g.label)}</button>`).join('')}
            </div>
          </div>
          <div class="grid-2" style="margin-top:12px">
            <div class="field ${fCls}">
              <label for="hpBirthDateText">${esc(tr.hpBirthDate || 'Birth Date')}</label>
              <div class="hp-input-with-picker">
                <input type="text" inputmode="numeric" autocomplete="off" maxlength="10" class="input ${showDateErr ? 'hp-input-invalid' : ''}" id="hpBirthDateText" value="${esc(h.dateText)}" placeholder="${esc(ui('hpDatePlaceholder', 'DD/MM/YYYY'))}" aria-invalid="${showDateErr}" aria-describedby="hpDateErr hpDateHint" />
                <button type="button" id="hpDatePickerBtn" class="hp-picker-trigger" aria-label="${esc(ui('hpOpenCalendar', 'Open calendar picker'))}" title="${esc(ui('hpOpenCalendar', 'Open calendar picker'))}">${CALENDAR_SVG}</button>
                <input type="date" id="hpBirthDateNative" class="hp-hidden-native-picker" tabindex="-1" aria-hidden="true" min="1900-01-01" max="2100-12-31" value="${esc(h.birthDateIso)}" />
              </div>
              <span id="hpDateErr" class="hp-field-error ${showDateErr ? '' : 'hidden'}">${esc(ui('hpErrInvalidDate', 'Enter a valid calendar date (DD/MM/YYYY).'))}</span>
              <span id="hpDateHint" class="hp-field-hint">${esc(ui('hpDateHint', 'Type DD/MM/YYYY (slashes auto-insert) or paste'))}</span>
            </div>
            <div class="field ${fCls}">
              <label for="hpBirthTimeText">${esc(tr.hpBirthTime || 'Birth Time')}</label>
              <div class="hp-time-combo">
                <div class="hp-input-with-picker">
                  <input type="text" inputmode="numeric" autocomplete="off" maxlength="5" class="input ${showTimeErr ? 'hp-input-invalid' : ''}" id="hpBirthTimeText" value="${esc(h.timeText)}" placeholder="${esc(ui('hpTimePlaceholder', 'HH:MM'))}" aria-invalid="${showTimeErr}" aria-describedby="hpTimeErr hpTimeHint" />
                  <button type="button" id="hpTimePickerBtn" class="hp-picker-trigger" aria-label="${esc(ui('hpOpenClock', 'Open time picker'))}" title="${esc(ui('hpOpenClock', 'Open time picker'))}">${CLOCK_SVG}</button>
                  <input type="time" id="hpBirthTimeNative" class="hp-hidden-native-picker" tabindex="-1" aria-hidden="true" step="60" value="${esc(h.birthTime)}" />
                </div>
                <div class="hp-ampm-group" role="group" aria-label="AM or PM">
                  <button type="button" class="hp-ampm-btn ${h.timePeriod === 'AM' ? 'active' : ''}" data-hp-period="AM" id="hpAmBtn">${esc(ui('hpAm', 'AM'))}</button>
                  <button type="button" class="hp-ampm-btn ${h.timePeriod === 'PM' ? 'active' : ''}" data-hp-period="PM" id="hpPmBtn">${esc(ui('hpPm', 'PM'))}</button>
                </div>
              </div>
              <span id="hpTimeErr" class="hp-field-error ${showTimeErr ? '' : 'hidden'}">${esc(ui('hpErrInvalidTime', 'Enter a valid time (01–12 hour, 00–59 minute).'))}</span>
              <span id="hpTimeHint" class="hp-field-hint">${esc(ui('hpTimeHint', 'Type HH:MM or 24-hr e.g. 1430 → 02:30 PM'))}</span>
            </div>
          </div>
          <div class="loc-combobox" style="margin-top:12px">
            <label class="field ${fCls}">${esc(tr.hpBirthPlace || 'Birth Place')}
              <input type="text" class="input" id="hpPlaceSearch" autocomplete="off" placeholder="${esc(ui('hpPlacePlaceholder', 'Search e.g. Udupi, Tirupati, Shimoga, London...'))}" />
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
                  <label class="field">${esc(ui('locPlaceName', 'Place Name'))}
                    <input type="text" class="input" id="hpLocName" value="${esc(bp.name)}" />
                  </label>
                  <label class="field">${esc(ui('locTzLabel', 'TZ Label'))}
                    <input type="text" class="input" id="hpLocTzLabel" value="${esc(bp.tzLabel)}" />
                  </label>
                  <label class="field">${esc(ui('locLat', 'Latitude (+N)'))}
                    <input type="number" step="0.0001" class="input" id="hpLocLat" value="${esc(bp.latitude)}" />
                  </label>
                  <label class="field">${esc(ui('locLon', 'Longitude (+E)'))}
                    <input type="number" step="0.0001" class="input" id="hpLocLon" value="${esc(bp.longitude)}" />
                  </label>
                  <label class="field">${esc(ui('locUtcOffset', 'UTC Offset (hrs)'))}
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
      const pdRaw = data.pitruDosha;
      const pdLoc = (JI && typeof JI.localizePitruDosha === 'function') ? JI.localizePitruDosha(pdRaw, state.lang) : pdRaw;
      const pitruBannerHtml = (pdLoc && pdLoc.detected) ? (() => {
        const isStrong = pdLoc.severity === 'STRONG';
        const reasons = Array.isArray(pdLoc.reasons) ? pdLoc.reasons : [];
        const hasMultiple = reasons.length > 1;
        const expanded = Boolean(h.pitruExpanded);
        const badgeText = pdLoc.badgeText || `Pitru Dosha Detected — ${pdRaw.severityLabel}`;
        const uiTag = pdLoc.uiOnlyTag || 'Preview Only · Excluded from PDF';
        const showDet = pdLoc.showDetails || 'Details';
        const hideDet = pdLoc.hideDetails || 'Hide Details';
        return `
          <div class="pitru-alert ${isStrong ? 'pitru-strong' : 'pitru-amber'} ${fCls} no-print no-pdf print:hidden" role="alert" data-ui-only="true">
            <div class="pitru-alert-head">
              <div class="row" style="gap:8px;align-items:center;flex-wrap:wrap">
                <span class="pitru-badge">${esc(badgeText)}</span>
                <span class="pitru-ui-tag">${esc(uiTag)}</span>
              </div>
              ${hasMultiple ? `<button type="button" id="pitruToggleBtn" class="pitru-toggle-btn" aria-expanded="${expanded}">${esc(expanded ? hideDet : `${showDet} (${reasons.length})`)}</button>` : ''}
            </div>
            <p class="pitru-summary">${esc(pdLoc.summary)}</p>
            ${hasMultiple && expanded ? `<ul class="pitru-reasons">${reasons.map((r) => `<li>${esc(r)}</li>`).join('')}</ul>` : ''}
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
          <p class="muted ${fCls}" style="max-width:460px">${esc(ui('hpPrintDialogNote', 'Your print/save dialog was opened for'))} <strong>${esc(data.safePdfFileName)}</strong>. ${esc(ui('hpPrintDialogTip', 'Choose "Save as PDF" with portrait A4 paper and background graphics enabled.'))}</p>
          <div class="hp-summary-grid ${fCls}">
            <strong>${esc(ui('hpNameLabel', 'Name'))}</strong><span>${esc(data.name)}</span>
            <strong>${esc(tr.hpGotra || 'Gotra')}</strong><span>${esc(data.gotra || '—')}</span>
            <strong>${esc(ui('hpParentsLabel', 'Parents'))}</strong><span>${esc(data.fatherName)} &amp; ${esc(data.motherName)}</span>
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

    const syncStage1Fields = () => {
      if (stage !== 1) return;
      const read = (id) => document.getElementById(id);
      const nEl = read('hpName'); if (nEl) h.name = nEl.value;
      const gEl = read('hpGotra'); if (gEl) h.gotra = gEl.value;
      const fEl = read('hpFather'); if (fEl) h.fatherName = fEl.value;
      const mEl = read('hpMother'); if (mEl) h.motherName = mEl.value;
      const dEl = read('hpBirthDateText');
      if (dEl) {
        h.dateText = dEl.value;
        const iso = parseDisplayDateToIso(dEl.value);
        if (iso) h.birthDateIso = iso;
      }
      const tEl = read('hpBirthTimeText');
      if (tEl) {
        h.timeText = tEl.value;
        const parsed = parseDisplayTimeTo24(tEl.value, h.timePeriod);
        if (parsed) {
          h.birthTime = parsed.hhmm24;
          h.timeText = parsed.display12;
          h.timePeriod = parsed.period;
        }
      }
    };

    const validateStage1DateTime = () => {
      const validIso = parseDisplayDateToIso(h.dateText);
      const validTime = parseDisplayTimeTo24(h.timeText, h.timePeriod);
      if (!validIso) {
        h.dateTouched = true;
        render();
        const inp = document.getElementById('hpBirthDateText');
        if (inp) inp.focus();
        return false;
      }
      if (!validTime) {
        h.timeTouched = true;
        render();
        const inp = document.getElementById('hpBirthTimeText');
        if (inp) inp.focus();
        return false;
      }
      h.birthDateIso = validIso;
      h.birthTime = validTime.hhmm24;
      h.timeText = validTime.display12;
      h.timePeriod = validTime.period;
      return true;
    };

    el.querySelectorAll('[data-hp-stage]').forEach((btn) => btn.onclick = () => {
      syncStage1Fields();
      const target = Number(btn.dataset.hpStage);
      if (stage === 1 && target > 1 && !validateStage1DateTime()) return;
      h.stage = target;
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

      // Direct keyboard Birth Date (DD/MM/YYYY) + optional native picker
      const dateInput = document.getElementById('hpBirthDateText');
      const dateErr = document.getElementById('hpDateErr');
      const dateNative = document.getElementById('hpBirthDateNative');
      const datePickerBtn = document.getElementById('hpDatePickerBtn');
      const updateDateValidationUi = () => {
        const digits = String(h.dateText || '').replace(/\D/g, '');
        const parsed = parseDisplayDateToIso(h.dateText);
        if (parsed) {
          h.birthDateIso = parsed;
          if (dateNative) dateNative.value = parsed;
        }
        const invalid = Boolean((h.dateTouched || digits.length === 8) && !parsed);
        if (dateInput) {
          dateInput.classList.toggle('hp-input-invalid', invalid);
          dateInput.setAttribute('aria-invalid', String(invalid));
        }
        if (dateErr) dateErr.classList.toggle('hidden', !invalid);
      };
      if (dateInput) {
        dateInput.addEventListener('keydown', (ev) => {
          if (ev.key === 'Backspace' && dateInput.selectionStart === dateInput.selectionEnd) {
            const pos = dateInput.selectionStart;
            if (pos > 0 && dateInput.value[pos - 1] === '/') {
              ev.preventDefault();
              const nextVal = dateInput.value.slice(0, pos - 2) + dateInput.value.slice(pos);
              dateInput.value = formatDateInputMask(nextVal);
              h.dateText = dateInput.value;
              const newPos = Math.max(0, pos - 2);
              try { dateInput.setSelectionRange(newPos, newPos); } catch (e) {}
              updateDateValidationUi();
            }
          }
        });
        dateInput.addEventListener('paste', (ev) => {
          const text = (ev.clipboardData || window.clipboardData).getData('text') || '';
          const parsed = parseDisplayDateToIso(text);
          if (parsed) {
            ev.preventDefault();
            h.birthDateIso = parsed;
            h.dateText = isoToDisplayDate(parsed);
            dateInput.value = h.dateText;
            h.dateTouched = true;
            updateDateValidationUi();
          }
        });
        dateInput.addEventListener('input', () => {
          const masked = formatDateInputMask(dateInput.value);
          dateInput.value = masked;
          h.dateText = masked;
          updateDateValidationUi();
        });
        dateInput.addEventListener('blur', () => {
          h.dateTouched = true;
          updateDateValidationUi();
        });
      }
      if (datePickerBtn && dateNative) {
        datePickerBtn.onclick = () => {
          if (typeof dateNative.showPicker === 'function') {
            try { dateNative.showPicker(); return; } catch (e) {}
          }
          dateNative.click();
          dateNative.focus();
        };
        dateNative.onchange = () => {
          if (/^\d{4}-\d{2}-\d{2}$/.test(dateNative.value)) {
            h.birthDateIso = dateNative.value;
            h.dateText = isoToDisplayDate(dateNative.value);
            h.dateTouched = true;
            if (dateInput) dateInput.value = h.dateText;
            updateDateValidationUi();
          }
        };
      }

      // Direct keyboard Birth Time (HH:MM + AM/PM) + optional native picker
      const timeInput = document.getElementById('hpBirthTimeText');
      const timeErr = document.getElementById('hpTimeErr');
      const timeNative = document.getElementById('hpBirthTimeNative');
      const timePickerBtn = document.getElementById('hpTimePickerBtn');
      const amBtn = document.getElementById('hpAmBtn');
      const pmBtn = document.getElementById('hpPmBtn');
      const syncAmPmBtns = () => {
        if (amBtn) amBtn.classList.toggle('active', h.timePeriod === 'AM');
        if (pmBtn) pmBtn.classList.toggle('active', h.timePeriod === 'PM');
      };
      const updateTimeValidationUi = () => {
        const digits = String(h.timeText || '').replace(/\D/g, '');
        const parsed = parseDisplayTimeTo24(h.timeText, h.timePeriod);
        if (parsed) {
          h.birthTime = parsed.hhmm24;
          if (parsed.convertedFrom24) {
            h.timeText = parsed.display12;
            h.timePeriod = parsed.period;
            if (timeInput) timeInput.value = h.timeText;
            syncAmPmBtns();
          }
          if (timeNative) timeNative.value = parsed.hhmm24;
        }
        const invalid = Boolean((h.timeTouched || digits.length === 4) && !parsed);
        if (timeInput) {
          timeInput.classList.toggle('hp-input-invalid', invalid);
          timeInput.setAttribute('aria-invalid', String(invalid));
        }
        if (timeErr) timeErr.classList.toggle('hidden', !invalid);
      };
      if (timeInput) {
        timeInput.addEventListener('keydown', (ev) => {
          if (ev.key === 'Backspace' && timeInput.selectionStart === timeInput.selectionEnd) {
            const pos = timeInput.selectionStart;
            if (pos > 0 && timeInput.value[pos - 1] === ':') {
              ev.preventDefault();
              const nextVal = timeInput.value.slice(0, pos - 2) + timeInput.value.slice(pos);
              timeInput.value = formatTimeInputMask(nextVal);
              h.timeText = timeInput.value;
              const newPos = Math.max(0, pos - 2);
              try { timeInput.setSelectionRange(newPos, newPos); } catch (e) {}
              updateTimeValidationUi();
            }
          }
        });
        timeInput.addEventListener('input', () => {
          const masked = formatTimeInputMask(timeInput.value);
          timeInput.value = masked;
          h.timeText = masked;
          updateTimeValidationUi();
        });
        timeInput.addEventListener('blur', () => {
          h.timeTouched = true;
          updateTimeValidationUi();
        });
      }
      el.querySelectorAll('[data-hp-period]').forEach((btn) => btn.onclick = () => {
        h.timePeriod = btn.dataset.hpPeriod === 'PM' ? 'PM' : 'AM';
        syncAmPmBtns();
        updateTimeValidationUi();
      });
      if (timePickerBtn && timeNative) {
        timePickerBtn.onclick = () => {
          if (typeof timeNative.showPicker === 'function') {
            try { timeNative.showPicker(); return; } catch (e) {}
          }
          timeNative.click();
          timeNative.focus();
        };
        timeNative.onchange = () => {
          if (/^\d{2}:\d{2}$/.test(timeNative.value)) {
            h.birthTime = timeNative.value;
            const conv = time24ToDisplay12(timeNative.value);
            h.timeText = conv.text;
            h.timePeriod = conv.period;
            h.timeTouched = true;
            if (timeInput) timeInput.value = h.timeText;
            syncAmPmBtns();
            updateTimeValidationUi();
          }
        };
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
          if (pStatus) pStatus.textContent = ui('hpSearching', 'Searching worldwide…');
          hpSearchTimer = setTimeout(async () => {
            try {
              const remote = await searchNominatimPlaces(q);
              if (mySeq !== hpSearchSeq) return;
              if (remote.length) {
                bindResultClicks(remote);
                if (pStatus) pStatus.textContent = '';
              } else if (pStatus) {
                pStatus.textContent = local.length ? '' : ui('hpNoMatches', 'No matches found. Try entering Lat/Lon manually below.');
              }
            } catch (e) {
              if (mySeq !== hpSearchSeq) return;
              if (pStatus) pStatus.textContent = ui('hpOfflineSearch', 'Offline — pick a popular city above or enter Lat/Lon manually.');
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
        if (!validateStage1DateTime()) return;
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
        const defDate = today.formatIso();
        state.horoscope = {
          stage: 1,
          name: '',
          fatherName: '',
          motherName: '',
          gotra: '',
          genderId: 'UNSPECIFIED',
          birthDateIso: defDate,
          dateText: isoToDisplayDate(defDate),
          dateTouched: false,
          birthTime: '06:30',
          timeText: '06:30',
          timePeriod: 'AM',
          timeTouched: false,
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

  let activeWaMessage = '';
  function openWaPreviewModal(messageText, footerStamp) {
    const modal = document.getElementById('waPreviewModal');
    if (!modal) return;
    activeWaMessage = messageText;
    const bubble = document.getElementById('waBubbleContent');
    if (bubble) {
      bubble.className = `wa-bubble ${fontClass()}`;
      bubble.innerHTML = renderWhatsAppMarkdownSafe(messageText);
    }
    const metaNote = document.getElementById('waMetaNote');
    if (metaNote) {
      metaNote.textContent = footerStamp ? `Calculation mode: ${footerStamp}` : '';
    }
    const shareLink = document.getElementById('waModalShareLink');
    if (shareLink) {
      shareLink.href = `https://api.whatsapp.com/send?text=${encodeURIComponent(messageText)}`;
    }
    modal.classList.remove('hidden');
  }

  function renderDailyPanchanga() {
    const view = document.getElementById('dailyPanchangaView');
    if (!view || !DP) return;
    const fCls = fontClass();
    const dpState = state.dailyPanchanga;
    const loc = state.location || E.LOCATION_PRESETS[0];
    const PT = window.ArunodayaPanchangaTypes;
    const CE = window.ArunodayaCalendarEngine;
    const engineId = PT ? PT.normalizeEngineId(dpState.engineId) : 'drig';
    const monthSystem = PT ? PT.normalizeMonthSystem(dpState.monthSystem) : 'amanta';
    const janmashtamiTradition = PT ? PT.normalizeJanmashtamiTradition(dpState.janmashtamiTradition) : 'smarta';
    const viewMode = dpState.viewMode === 'calendar' && CE ? 'calendar' : 'daily';
    const activeEngineLabel = PT ? PT.getEngineDisplayName(engineId, state.lang) : 'Dṛg Gaṇita';
    const activeModeStamp = monthSystem === 'sauramana'
      ? `${activeEngineLabel} · ${state.lang === 'kn' ? 'ಸೌರಮಾನ' : 'Sauramāna'}`
      : activeEngineLabel;

    const engineButtonsHtml = [
      { id: 'drig', label: PT ? PT.getEngineDisplayName('drig', state.lang) : 'Dṛg Gaṇita', pending: false },
      { id: 'siddhanta', label: PT ? PT.getEngineDisplayName('siddhanta', state.lang) : 'Sūrya Siddhānta', pending: false },
      { id: 'vakya', label: PT ? PT.getEngineDisplayName('vakya', state.lang) : 'Vākya', pending: !(window.ArunodayaVakyaEngine && window.ArunodayaVakyaEngine.isVerified) }
    ].map((e) => `
      <button type="button" class="dp-engine-pill ${engineId === e.id ? 'active' : ''}" data-dp-engine="${esc(e.id)}" aria-pressed="${engineId === e.id ? 'true' : 'false'}">
        <span>${esc(e.label)}</span>
        ${e.pending ? `<span class="dp-pending-dot">Pending</span>` : ''}
      </button>
    `).join('');

    const viewToggleHtml = CE ? `
      <div class="dp-view-toggle" role="group" aria-label="Panchanga View Mode">
        <button type="button" id="dpViewDailyBtn" class="dp-view-toggle-btn ${viewMode === 'daily' ? 'active' : ''}" aria-pressed="${viewMode === 'daily' ? 'true' : 'false'}">${state.lang === 'kn' ? 'ದೈನಂದಿನ' : 'Daily'}</button>
        <button type="button" id="dpViewCalendarBtn" class="dp-view-toggle-btn ${viewMode === 'calendar' ? 'active' : ''}" aria-pressed="${viewMode === 'calendar' ? 'true' : 'false'}">${state.lang === 'kn' ? 'ಕ್ಯಾಲೆಂಡರ್' : 'Calendar'}</button>
      </div>
    ` : '';

    const bindSharedEngineControls = () => {
      const changeLocBtn = document.getElementById('dpChangeLocBtn');
      if (changeLocBtn) changeLocBtn.onclick = () => {
        const locBtn = document.getElementById('locationBtn');
        if (locBtn) locBtn.click();
      };
      const vDailyBtn = document.getElementById('dpViewDailyBtn');
      if (vDailyBtn) vDailyBtn.onclick = () => {
        dpState.viewMode = 'daily';
        dpState.fromCalendarBreadcrumb = false;
        try { localStorage.setItem('arunodaya_panchanga_view', 'daily'); } catch (e) {}
        renderDailyPanchanga();
      };
      const vCalBtn = document.getElementById('dpViewCalendarBtn');
      if (vCalBtn) vCalBtn.onclick = () => {
        dpState.viewMode = 'calendar';
        dpState.fromCalendarBreadcrumb = false;
        const cur = E.CivilDate.fromIso(dpState.dateIso);
        if (!dpState.calYear || !dpState.calMonth) {
          dpState.calYear = cur.year;
          dpState.calMonth = cur.month;
        }
        try { localStorage.setItem('arunodaya_panchanga_view', 'calendar'); } catch (e) {}
        renderDailyPanchanga();
      };
      view.querySelectorAll('[data-dp-engine]').forEach((btn) => {
        btn.onclick = () => {
          const nextEngine = btn.getAttribute('data-dp-engine') || 'drig';
          dpState.engineId = nextEngine;
          try { localStorage.setItem('arunodaya_panchanga_engine', nextEngine); } catch (e) {}
          renderDailyPanchanga();
        };
      });
      const amantaBtn = document.getElementById('dpMonthAmantaBtn');
      if (amantaBtn) amantaBtn.onclick = () => {
        dpState.monthSystem = 'amanta';
        try { localStorage.setItem('arunodaya_panchanga_month_system', 'amanta'); } catch (e) {}
        renderDailyPanchanga();
      };
      const sauramanaBtn = document.getElementById('dpMonthSauramanaBtn');
      if (sauramanaBtn) sauramanaBtn.onclick = () => {
        dpState.monthSystem = 'sauramana';
        try { localStorage.setItem('arunodaya_panchanga_month_system', 'sauramana'); } catch (e) {}
        renderDailyPanchanga();
      };
      const onTraditionChange = (val) => {
        dpState.janmashtamiTradition = val;
        try { localStorage.setItem('arunodaya_janmashtami_tradition', val); } catch (e) {}
        renderDailyPanchanga();
      };
      const tradHeroSel = document.getElementById('dpJanmaTraditionSel');
      if (tradHeroSel) tradHeroSel.onchange = () => onTraditionChange(tradHeroSel.value);
      const tradGlobalSel = document.getElementById('dpJanmaTraditionGlobalSel');
      if (tradGlobalSel) tradGlobalSel.onchange = () => onTraditionChange(tradGlobalSel.value);
    };

    // === TWO-PASS CALENDAR MODE (does NOT invoke full day pass until user opens Daily) ===
    if (viewMode === 'calendar') {
      const todayIso = E.CivilDate.today(loc.tzOffsetHours || 5.5).formatIso();
      const calYear = dpState.calYear || E.CivilDate.fromIso(dpState.dateIso).year;
      const calMonth = dpState.calMonth || E.CivilDate.fromIso(dpState.dateIso).month;
      dpState.calYear = calYear;
      dpState.calMonth = calMonth;

      const cal = CE.getMonthGrid(calYear, calMonth, loc, state.ayanamshaId, {
        engineId,
        monthSystem,
        janmashtamiTradition,
        lang: state.lang
      });

      const prefix = `${calYear}-${String(calMonth).padStart(2, '0')}-`;
      let selectedIso = dpState.calSelectedDateIso || '';
      if (!selectedIso.startsWith(prefix)) {
        selectedIso = todayIso.startsWith(prefix) ? todayIso : `${prefix}01`;
        dpState.calSelectedDateIso = selectedIso;
      }
      const selectedDay = cal.days.find((d) => d.dateIso === selectedIso) || cal.days[0];
      const dowLabels = state.lang === 'kn'
        ? ['ರವಿ', 'ಸೋಮ', 'ಮಂಗಳ', 'ಬುಧ', 'ಗುರು', 'ಶುಕ್ರ', 'ಶನಿ']
        : ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];

      const firstWeekday = cal.firstWeekday || 0;
      const numWeeks = Math.ceil((firstWeekday + cal.totalDays) / 7);
      const PI = window.ArunodayaPanchangaIcons;
      const monthShortEn = String(cal.gregMonthName || '').slice(0, 3);

      const renderDayTile = (d) => {
        const isSun = d.dow === 0;
        const isToday = d.dateIso === todayIso;
        const isSelected = d.dateIso === selectedIso;
        const isPurnima = d.tithiSunrise === 15;
        const isAmavasya = d.tithiSunrise === 30;
        const topFest = (d.festivals || []).find((f) => f.tier === 1) || (d.festivals || [])[0];
        const iconBundle = PI ? PI.resolveCellIcons(d) : { primary: null, all: [], extraCount: 0 };
        const prim = iconBundle.primary;
        const primSvg = prim && PI
          ? PI.getFestivalIcon(prim.id, prim.eventType, {
              size: 30,
              inverted: false,
              className: 'dp-cal-svg-icon',
              title: prim.label
            })
          : '';
        const cls = [
          'dp-cal-cell',
          isSun ? 'is-sun' : '',
          isPurnima ? 'is-purnima' : '',
          isAmavasya ? 'is-amavasya' : '',
          isToday ? 'is-today' : '',
          isSelected ? 'is-selected' : '',
          d.anadhyayana ? 'has-anadhyayana' : ''
        ].filter(Boolean).join(' ');
        const ariaParts = [`${d.day} ${monthShortEn}`];
        if (isPurnima) ariaParts.push('Pūrṇimā (Full Moon)');
        if (isAmavasya) ariaParts.push('Amāvāsyā (New Moon)');
        if (d.tithiLabel && !isPurnima && !isAmavasya) ariaParts.push(d.tithiLabel);
        if (iconBundle.all.length) ariaParts.push(iconBundle.all.map((x) => x.label).join(', '));
        else if (topFest) ariaParts.push(topFest.title || topFest.titleEn);
        if (d.anadhyayana) ariaParts.push(d.anadhyayana.label);
        const aria = ariaParts.join(' — ');
        const festLabel = prim && prim.id === 'makara_sankranti'
          ? 'Makara Saṅkrānti'
          : (topFest ? (topFest.title || topFest.titleEn) : (prim ? prim.label : ''));
        return `
          <button type="button" class="${cls}" data-cal-day="${esc(d.dateIso)}" aria-label="${esc(aria)}" title="${esc(aria)}" aria-pressed="${isSelected ? 'true' : 'false'}">
            <div class="dp-cal-tile-top">
              ${cal.engineVerified ? `<span class="dp-cal-tithi-short">${esc(d.shortCode || '')}</span>` : ''}
              ${cal.engineVerified ? `
                <div class="dp-cal-desktop-detail">
                  <span class="dp-cal-detail-line">${esc(d.tithiLabel || '')}</span>
                  ${festLabel ? `<span class="dp-cal-fest-chip">${esc(festLabel)}</span>` : `<span class="dp-cal-detail-line is-nak">${esc(d.nakshatraLabel || '')}</span>`}
                </div>
              ` : ''}
            </div>
            <div class="dp-cal-tile-bottom">
              <div class="dp-cal-icon-corner" aria-hidden="true">
                ${(cal.engineVerified && primSvg) ? `<span class="dp-cal-icon-wrap">${primSvg}${iconBundle.extraCount > 0 ? `<span class="dp-cal-extra-badge">+${iconBundle.extraCount}</span>` : ''}</span>` : ''}
              </div>
              <span class="dp-cal-num">${d.day}</span>
            </div>
            ${d.anadhyayana ? `<span class="dp-cal-anadh-bar" title="${esc(d.anadhyayana.label)}" aria-hidden="true"></span>` : ''}
          </button>
        `;
      };

      const weekRowsHtml = dowLabels.map((lbl, row) => {
        const isSunRow = row === 0;
        const cells = Array.from({ length: numWeeks }, (_, col) => {
          const dayIdx = col * 7 + row - firstWeekday;
          if (dayIdx < 0 || dayIdx >= cal.days.length) {
            return `<div class="dp-cal-cell is-empty" aria-hidden="true"></div>`;
          }
          return renderDayTile(cal.days[dayIdx]);
        }).join('');
        return `
          <div class="dp-cal-week-row" role="row" style="grid-template-columns: var(--dp-dow-col-w, 56px) repeat(${numWeeks}, minmax(0, 1fr));">
            <div class="dp-cal-dow-left ${isSunRow ? 'is-sun' : ''}" role="rowheader">${esc(lbl)}</div>
            ${cells}
          </div>
        `;
      }).join('');

      const shortDateFmt = (iso, dayNum) => `${dayNum} ${monthShortEn}`;
      const hl = cal.highlights || {};
      const renderHlIcon = (fid, type, label) => PI
        ? `<span class="dp-cal-hl-icon" aria-hidden="true">${PI.getFestivalIcon(fid, type, { size: 22, title: label })}</span>`
        : '';
      const renderHlGroup = (heading, items, rowFn) => {
        if (!items || !items.length) return '';
        return `
          <div class="dp-cal-hl-group">
            <h4>${esc(heading)}</h4>
            <div class="dp-cal-hl-list">
              ${items.map(rowFn).join('')}
            </div>
          </div>
        `;
      };

      const highlightsHtml = cal.engineVerified ? `
        <section class="dp-cal-highlights" aria-label="Month Highlights">
          <h3 class="dp-cal-hl-title">${state.lang === 'kn' ? 'ಮಾಸದ ವಿಶೇಷಗಳು' : 'Month Highlights'} · ${esc(cal.gregMonthName)} ${cal.year}</h3>
          <div class="dp-cal-hl-grid">
            ${renderHlGroup(state.lang === 'kn' ? 'ಪ್ರಮುಖ ಹಬ್ಬಗಳು' : 'Major Festivals', hl.festivals, (f) => `
              <button type="button" class="dp-cal-hl-item ${f.dateIso === selectedIso ? 'is-selected' : ''}" data-cal-pick="${esc(f.dateIso)}">
                <span class="dp-cal-hl-left">${renderHlIcon(f.id, 'major', f.fullEn)}<span><span class="dp-cal-hl-date">${esc(shortDateFmt(f.dateIso, f.day))}</span> · ${esc(f.fullEn)}</span></span>
                <span class="dp-cal-hl-sub">${esc(f.subtitle || '')}</span>
              </button>
            `)}
            ${renderHlGroup(state.lang === 'kn' ? 'ಏಕಾದಶಿ' : 'Ekādaśīs', hl.ekadashis, (e) => `
              <button type="button" class="dp-cal-hl-item ${e.dateIso === selectedIso ? 'is-selected' : ''}" data-cal-pick="${esc(e.dateIso)}">
                <span class="dp-cal-hl-left">${renderHlIcon(e.id, 'vrata', e.fullEn)}<span><span class="dp-cal-hl-date">${esc(shortDateFmt(e.dateIso, e.day))}</span> · ${esc(e.fullEn)}</span></span>
                <span class="dp-cal-hl-sub">Ekādaśī</span>
              </button>
            `)}
            ${renderHlGroup(state.lang === 'kn' ? 'ಸಂಕಷ್ಟಹರ ಚತುರ್ಥಿ' : 'Saṅkaṣṭahara Caturthīs', hl.sankashtaharas, (s) => `
              <button type="button" class="dp-cal-hl-item ${s.dateIso === selectedIso ? 'is-selected' : ''}" data-cal-pick="${esc(s.dateIso)}">
                <span class="dp-cal-hl-left">${renderHlIcon(s.id, 'vrata', s.fullEn)}<span><span class="dp-cal-hl-date">${esc(shortDateFmt(s.dateIso, s.day))}</span> · ${esc(s.isAngaraka ? 'Aṅgāraka' : 'Saṅkaṣṭahara')}</span></span>
                <span class="dp-cal-hl-sub">${esc(s.moonriseHours !== null && s.moonriseHours !== undefined ? CE.fmtLocalTime(s.moonriseHours, state.lang) : '')}</span>
              </button>
            `)}
            ${renderHlGroup(state.lang === 'kn' ? 'ಪ್ರದೋಷ' : 'Pradoṣas', hl.pradoshas, (p) => `
              <button type="button" class="dp-cal-hl-item ${p.dateIso === selectedIso ? 'is-selected' : ''}" data-cal-pick="${esc(p.dateIso)}">
                <span class="dp-cal-hl-left">${renderHlIcon('pradosha', 'vrata', p.fullEn)}<span><span class="dp-cal-hl-date">${esc(shortDateFmt(p.dateIso, p.day))}</span> · ${esc(p.subtitle || 'Pradoṣa')}</span></span>
                <span class="dp-cal-hl-sub">Pradoṣa</span>
              </button>
            `)}
            ${renderHlGroup(state.lang === 'kn' ? 'ಅಮಾವಾಸ್ಯೆ / ಪೂರ್ಣಿಮಾ' : 'Amāvāsyā & Pūrṇimā', hl.parvas, (p) => `
              <button type="button" class="dp-cal-hl-item ${p.dateIso === selectedIso ? 'is-selected' : ''}" data-cal-pick="${esc(p.dateIso)}">
                <span class="dp-cal-hl-left">${renderHlIcon(p.id, 'parva', p.fullEn)}<span><span class="dp-cal-hl-date">${esc(shortDateFmt(p.dateIso, p.day))}</span> · ${esc(p.fullEn)}</span></span>
                <span class="dp-cal-hl-sub">${p.id === 'amavasya' ? 'New Moon' : 'Full Moon'}</span>
              </button>
            `)}
            ${renderHlGroup(state.lang === 'kn' ? 'ಸೂರ್ಯ ಸಂಕ್ರಾಂತಿ' : 'Saṅkrāntis', hl.sankrantis, (s) => {
              const isMakara = s.nextSignIdx === 9;
              const sId = isMakara ? 'makara_sankranti' : 'sankranti';
              const sLabel = isMakara ? 'Makara Saṅkrānti / Pongal' : s.fullEn;
              return `
                <button type="button" class="dp-cal-hl-item ${s.dateIso === selectedIso ? 'is-selected' : ''}" data-cal-pick="${esc(s.dateIso)}">
                  <span class="dp-cal-hl-left">${renderHlIcon(sId, sId, sLabel)}<span><span class="dp-cal-hl-date">${esc(shortDateFmt(s.dateIso, s.day))}</span> · ${esc(sLabel)}</span></span>
                  <span class="dp-cal-hl-sub">${isMakara ? 'Pongal' : 'Saṅkrānti'}</span>
                </button>
              `;
            })}
            ${renderHlGroup(state.lang === 'kn' ? 'ಅನಧ್ಯಯನ' : 'Anadhyayana Clusters', hl.anadhyayanaRuns, (r) => {
              const targetIso = r.startIso.startsWith(prefix) ? r.startIso : `${prefix}${String(r.day).padStart(2, '0')}`;
              const rangeLabel = r.startIso === r.endIso ? r.startIso.slice(5) : `${r.startIso.slice(5)} → ${r.endIso.slice(5)}`;
              return `
                <button type="button" class="dp-cal-hl-item ${targetIso === selectedIso ? 'is-selected' : ''}" data-cal-pick="${esc(targetIso)}">
                  <span class="dp-cal-hl-left"><span class="dp-cal-anadh-swatch" aria-hidden="true"></span><span><span class="dp-cal-hl-date">${esc(rangeLabel)}</span> · ${esc(r.label)}</span></span>
                  <span class="dp-cal-hl-sub">${r.runLen}d</span>
                </button>
              `;
            })}
          </div>
        </section>
      ` : '';

      const selIcons = selectedDay && PI ? PI.resolveCellIcons(selectedDay) : { all: [] };
      const previewHtml = selectedDay ? `
        <section class="dp-cal-preview" id="dpCalPreviewStrip" aria-label="Selected Day Preview">
          <div class="dp-cal-preview-head">
            <div>
              <h3 class="dp-cal-preview-date">${esc(selectedDay.dateIso)} · ${esc(dowLabels[selectedDay.dow] || '')}</h3>
              ${cal.engineVerified ? `
                <div class="dp-cal-preview-meta">
                  <span><strong>${state.lang === 'kn' ? 'ತಿಥಿ' : 'Tithi'}:</strong> ${esc(selectedDay.tithiLabel || '')}</span>
                  <span><strong>${state.lang === 'kn' ? 'ನಕ್ಷತ್ರ' : 'Nakṣatra'}:</strong> ${esc(selectedDay.nakshatraLabel || '')}</span>
                  ${selectedDay.moonriseLabel ? `<span><strong>${state.lang === 'kn' ? 'ಚಂದ್ರೋದಯ' : 'Moonrise'}:</strong> ${esc(selectedDay.moonriseLabel)}</span>` : ''}
                </div>
              ` : `<div class="dp-cal-preview-meta"><span>${esc(cal.engineNotice)}</span></div>`}
            </div>
            <button type="button" id="dpCalOpenFullBtn" class="dp-cal-open-btn">
              ${state.lang === 'kn' ? 'ಪೂರ್ಣ ಪಂಚಾಂಗ ತೆರೆಯಿರಿ →' : 'Open Full Pañcāṅga →'}
            </button>
          </div>
          ${(cal.engineVerified && (selIcons.all.length || selectedDay.tithiSunrise === 15 || selectedDay.tithiSunrise === 30 || selectedDay.anadhyayana)) ? `
            <div class="dp-cal-preview-tags">
              ${selectedDay.tithiSunrise === 15 ? `
                <span class="dp-cal-tag is-purnima-tag">
                  ${PI ? PI.getFestivalIcon('purnima', 'parva', { size: 22 }) : ''} Pūrṇimā (Full Moon)
                </span>` : ''}
              ${selectedDay.tithiSunrise === 30 ? `
                <span class="dp-cal-tag is-amavasya-tag">
                  ${PI ? PI.getFestivalIcon('amavasya', 'parva', { size: 22 }) : ''} Amāvāsyā (New Moon)
                </span>` : ''}
              ${selIcons.all.map((ic) => {
                const matchFest = (selectedDay.festivals || []).find((f) => f.id === ic.id);
                const mrTxt = matchFest && matchFest.moonriseLabel ? ` · Chandrodaya ${esc(matchFest.moonriseLabel)}` : '';
                return `
                  <span class="dp-cal-tag ${ic.priority === 1 ? 'is-major' : ''}">
                    ${PI ? PI.getFestivalIcon(ic.id, ic.eventType, { size: 24, inverted: ic.priority === 1 }) : ''}
                    <span>${esc(ic.label)}${mrTxt}</span>
                  </span>
                `;
              }).join('')}
              ${selectedDay.anadhyayana ? `<span class="dp-cal-tag is-anadh"><span class="dp-cal-anadh-swatch" aria-hidden="true"></span> ${esc(selectedDay.anadhyayana.label)}</span>` : ''}
            </div>
          ` : ''}
        </section>
      ` : '';

      view.innerHTML = `
        <div class="dp-shell ${fCls}">
          <div class="dp-header-card">
            <div class="row between" style="gap:10px;flex-wrap:wrap;align-items:flex-start">
              <div>
                <h2 style="margin:0;font-size:1.3rem;color:#FCD34D">${esc(ui('dpTitle', 'Daily Panchanga'))}</h2>
                <p class="muted" style="margin:4px 0 0">${state.lang === 'kn' ? 'ಕಾಲದರ್ಶಕ ಮಾಸಿಕ ಕ್ಯಾಲೆಂಡರ್' : 'Kāladarśaka — Printed Wall-Calendar View'}</p>
              </div>
              <div class="row" style="gap:8px;flex-wrap:wrap;align-items:center">
                ${viewToggleHtml}
                <button type="button" id="dpChangeLocBtn" class="dp-loc-chip" aria-label="${esc(ui('dpChangeLocation', 'Change Location'))}">
                  <span aria-hidden="true">📍</span>
                  <span>${esc(loc.name || 'Bengaluru')}</span>
                </button>
              </div>
            </div>
            <div class="dp-engine-bar">
              <div class="dp-engine-pills" role="group" aria-label="Calculation Engine">
                ${engineButtonsHtml}
              </div>
              <div class="dp-secondary-controls">
                <div class="dp-toggle-group" role="group" aria-label="Month System">
                  <button type="button" id="dpMonthAmantaBtn" class="dp-toggle-btn ${monthSystem === 'amanta' ? 'active' : ''}">${state.lang === 'kn' ? 'ಅಮಾಂತ' : 'Amānta'}</button>
                  <button type="button" id="dpMonthSauramanaBtn" class="dp-toggle-btn ${monthSystem === 'sauramana' ? 'active' : ''}">${state.lang === 'kn' ? 'ಸೌರಮಾನ' : 'Sauramāna'}</button>
                </div>
                <select id="dpJanmaTraditionGlobalSel" class="dp-mini-select" aria-label="Janmashtami Tradition" title="Janmashtami rule tradition">
                  <option value="smarta" ${janmashtamiTradition === 'smarta' ? 'selected' : ''}>Janma: Smārta</option>
                  <option value="vaishnava" ${janmashtamiTradition === 'vaishnava' ? 'selected' : ''}>Janma: Vaiṣṇava</option>
                  <option value="madhva_udupi" ${janmashtamiTradition === 'madhva_udupi' ? 'selected' : ''}>Janma: Mādhva–Udupi</option>
                </select>
              </div>
            </div>
          </div>

          ${!cal.engineVerified ? `
            <section class="dp-notice-card" role="status">
              <h3>Vākya Pañcāṅga — Pending Verified Table</h3>
              <p>${esc(cal.engineNotice)}. Select <strong>Dṛg Gaṇita</strong> or <strong>Sūrya Siddhānta</strong> to view the populated Kāladarśaka wall calendar.</p>
            </section>
          ` : ''}

          <div class="dp-cal-sheet" role="region" aria-label="Kāladarśaka Monthly Calendar">
            <div class="dp-cal-masthead">
              <div class="dp-cal-masthead-top">
                <button type="button" id="dpCalPrevMonthBtn" class="dp-cal-nav-btn" aria-label="Previous month">‹</button>
                <div class="dp-cal-title-block">
                  <h3 class="dp-cal-greg-title">${esc(cal.gregMonthName)} ${cal.year}</h3>
                  ${cal.overlapLabel ? `<div class="dp-cal-overlap">${esc(cal.overlapLabel)}${monthSystem === 'sauramana' ? (state.lang === 'kn' ? ' (ಸೌರಮಾನ)' : ' (Sauramāna)') : (state.lang === 'kn' ? ' (ಅಮಾಂತ)' : ' (Amānta)')}</div>` : ''}
                </div>
                <button type="button" id="dpCalNextMonthBtn" class="dp-cal-nav-btn" aria-label="Next month">›</button>
              </div>
              <div class="dp-cal-samv">
                ${cal.samvLine ? esc(cal.samvLine) : esc(activeModeStamp)}
              </div>
            </div>

            <div class="dp-cal-grid" role="grid" aria-label="Calendar grid with weekdays on the left">
              ${weekRowsHtml}
            </div>

            <div class="dp-cal-legend" aria-label="Calendar Symbol Legend">
              <span class="dp-cal-legend-item"><span class="dp-cal-swatch is-purnima" aria-hidden="true"></span> Full Moon (Pūrṇimā)</span>
              <span class="dp-cal-legend-item"><span class="dp-cal-swatch is-amavasya" aria-hidden="true"></span> Amāvāsyā (New Moon)</span>
              <span class="dp-cal-legend-item">${PI ? PI.getFestivalIcon('sankashtahara', 'vrata', { size: 22 }) : ''} Caturthī / Saṅkaṣṭahara</span>
              <span class="dp-cal-legend-item">${PI ? PI.getFestivalIcon('pradosha', 'vrata', { size: 22 }) : ''} Pradoṣa</span>
              <span class="dp-cal-legend-item">${PI ? PI.getFestivalIcon('makara_sankranti', 'makara_sankranti', { size: 22 }) : ''} Makara Saṅkrānti / Pongal</span>
              <span class="dp-cal-legend-item">${PI ? PI.getFestivalIcon('ekadashi_shukla', 'vrata', { size: 22 }) : ''} Ekādaśī</span>
              <span class="dp-cal-legend-item">${PI ? PI.getFestivalIcon('deepavali', 'major', { size: 22 }) : ''} ${PI ? PI.getFestivalIcon('ugadi', 'major', { size: 22 }) : ''} Major Festivals</span>
              <span class="dp-cal-legend-item"><span class="dp-cal-anadh-bar-legend" aria-hidden="true"></span> Anadhyayana</span>
            </div>
          </div>

          ${previewHtml}
          ${highlightsHtml}
        </div>
      `;

      bindSharedEngineControls();
      const prevM = document.getElementById('dpCalPrevMonthBtn');
      if (prevM) prevM.onclick = () => {
        if (dpState.calMonth === 1) { dpState.calMonth = 12; dpState.calYear -= 1; }
        else dpState.calMonth -= 1;
        renderDailyPanchanga();
      };
      const nextM = document.getElementById('dpCalNextMonthBtn');
      if (nextM) nextM.onclick = () => {
        if (dpState.calMonth === 12) { dpState.calMonth = 1; dpState.calYear += 1; }
        else dpState.calMonth += 1;
        renderDailyPanchanga();
      };
      view.querySelectorAll('[data-cal-day]').forEach((btn) => {
        btn.onclick = () => {
          dpState.calSelectedDateIso = btn.getAttribute('data-cal-day');
          renderDailyPanchanga();
        };
      });
      view.querySelectorAll('[data-cal-pick]').forEach((btn) => {
        btn.onclick = () => {
          const iso = btn.getAttribute('data-cal-pick');
          if (iso) {
            dpState.calSelectedDateIso = iso;
            renderDailyPanchanga();
            const strip = document.getElementById('dpCalPreviewStrip');
            if (strip && strip.scrollIntoView) strip.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
          }
        };
      });
      const openFullBtn = document.getElementById('dpCalOpenFullBtn');
      if (openFullBtn) openFullBtn.onclick = () => {
        if (selectedDay) {
          dpState.dateIso = selectedDay.dateIso;
          dpState.viewMode = 'daily';
          dpState.fromCalendarBreadcrumb = true;
          dpState.showAllBanners = false;
          renderDailyPanchanga();
        }
      };
      return;
    }

    // === DAILY MODE (full lazy Day pass) ===
    const dateObj = E.CivilDate.fromIso(dpState.dateIso);
    const res = DP.generate(dateObj, loc, state.ayanamshaId, state.lang, {
      engineId,
      monthSystem,
      janmashtamiTradition
    });
    const waHref = `https://api.whatsapp.com/send?text=${encodeURIComponent(res.text)}`;
    const sankalpaText = dpState.sankalpaFull ? res.sankalpaFull : res.sankalpaCompact;
    const hrsU = unitLbl('hrs', 'hrs');
    const minsU = unitLbl('mins', 'mins');
    const segU = unitLbl('seg', 'Part');
    const endsLbl = ui('dpEndsAt', 'Ends');
    const remGvLbl = ui('dpRemGv', 'Ghati-Vighati');
    const dinaH = Math.floor(res.dinamanaHours || 0);
    const dinaM = Math.round(((res.dinamanaHours || 0) - dinaH) * 60);
    const durmuhurthas = Array.isArray(res.durmuhurthas) ? res.durmuhurthas : [];
    const isVakyaPending = res.engineId === 'vakya' && res.engineVerified === false;
    const banners = res.banners || { tier1: [], tier2: [], tier3: [], anadhyayana: null, all: [] };
    const tier2Visible = dpState.showAllBanners ? banners.tier2 : banners.tier2.slice(0, 3);
    const tier2HiddenCount = Math.max(0, banners.tier2.length - tier2Visible.length);
    const lunar = res.lunarTimes;
    const nextMrText = (lunar && lunar.moonriseLocalHours === null && res.nextMoonriseLabel)
      ? `${res.nextMoonriseLabel} (${lunar.nextMoonriseDateIso || 'tomorrow'})`
      : '';

    const bannersHtml = (!isVakyaPending && (banners.tier1.length || banners.tier2.length || banners.anadhyayana)) ? `
      <section class="dp-banner-stack" aria-label="Festivals and Observances">
        ${banners.tier1.map((b) => `
          <div class="dp-tier1-hero">
            <div>
              <div class="dp-tier1-kicker">${b.category === 'vrata' ? 'Major Vrata' : 'Major Festival'}</div>
              <div class="dp-tier1-title">${esc(b.title)}</div>
              ${b.subtitle ? `<div class="dp-tier1-sub">${esc(b.subtitle)}</div>` : ''}
            </div>
            ${b.id === 'janmashtami' ? `
              <select id="dpJanmaTraditionSel" class="dp-mini-select" aria-label="Janmashtami Tradition">
                <option value="smarta" ${janmashtamiTradition === 'smarta' ? 'selected' : ''}>Smārta</option>
                <option value="vaishnava" ${janmashtamiTradition === 'vaishnava' ? 'selected' : ''}>Vaiṣṇava</option>
                <option value="madhva_udupi" ${janmashtamiTradition === 'madhva_udupi' ? 'selected' : ''}>Mādhva–Udupi</option>
              </select>` : ''}
          </div>
        `).join('')}
        ${tier2Visible.length ? `
          <div class="dp-tier2-row">
            ${tier2Visible.map((b) => `
              <span class="dp-tier2-pill" title="${esc(b.ruleNote || '')}">
                <span>${esc(b.title)}</span>
                ${b.subtitle ? `<span class="dp-pill-time">· ${esc(b.subtitle)}</span>` : ''}
              </span>
            `).join('')}
            ${tier2HiddenCount > 0 ? `<button type="button" id="dpMoreBannersBtn" class="dp-info-btn">+${tier2HiddenCount} more</button>` : ''}
            ${(dpState.showAllBanners && banners.tier2.length > 3) ? `<button type="button" id="dpMoreBannersBtn" class="dp-info-btn">Show less</button>` : ''}
          </div>
        ` : ''}
        ${banners.anadhyayana ? `
          <div>
            <div class="dp-tier3-strip">
              <span class="dp-tier3-left">
                <span class="dp-tier3-tag">${esc(banners.anadhyayana.title)}</span>
                <span>· ${esc(banners.anadhyayana.subtitle)}</span>
              </span>
              <button type="button" id="dpAnadhyayanaInfoBtn" class="dp-info-btn" aria-expanded="${dpState.showAnadhyayanaInfo ? 'true' : 'false'}">ℹ Info</button>
            </div>
            ${dpState.showAnadhyayanaInfo ? `
              <div class="dp-anadhyayana-popover" role="note">
                <strong>${esc(banners.anadhyayana.title)}</strong>: ${esc(banners.anadhyayana.ruleNote)}<br/>
                <span>Triggering Tithi(s): <strong>${esc((banners.anadhyayana.triggerTithis || []).join(', '))}</strong>${banners.anadhyayana.tags && banners.anadhyayana.tags.length ? ` · Tags: <strong>${esc(banners.anadhyayana.tags.join(', '))}</strong>` : ''}</span>
              </div>
            ` : ''}
          </div>
        ` : ''}
      </section>
    ` : '';

    const breadcrumbHtml = (dpState.fromCalendarBreadcrumb && CE) ? `
      <div class="dp-cal-breadcrumb" role="navigation" aria-label="Calendar Breadcrumb">
        <button type="button" id="dpBackToCalendarBtn" class="dp-cal-back-btn">← ${state.lang === 'kn' ? 'ಕ್ಯಾಲೆಂಡರ್‌ಗೆ ಹಿಂತಿರುಗಿ' : 'Back to Calendar'}</button>
        <span style="color:rgba(253,230,138,0.9);font-weight:600">${esc(dpState.calYear)}-${String(dpState.calMonth).padStart(2, '0')}</span>
      </div>
    ` : '';

    view.innerHTML = `
      <div class="dp-shell ${fCls}">
        ${breadcrumbHtml}
        <div class="dp-header-card">
          <div class="row between" style="gap:10px;flex-wrap:wrap;align-items:flex-start">
            <div>
              <h2 style="margin:0;font-size:1.3rem;color:#FCD34D">${esc(ui('dpTitle', 'Daily Panchanga'))}</h2>
              <p class="muted" style="margin:4px 0 0">${esc(ui('dpSubtitle', 'Traditional Sooryodaya-based Dinamana/8 Panchanga & Sankalpa.'))}</p>
            </div>
            <div class="row" style="gap:8px;flex-wrap:wrap;align-items:center">
              ${viewToggleHtml}
              <button type="button" id="dpChangeLocBtn" class="dp-loc-chip" aria-label="${esc(ui('dpChangeLocation', 'Change Location'))}">
                <span aria-hidden="true">📍</span>
                <span>${esc(res.locationName)}</span>
              </button>
            </div>
          </div>
          <div class="dp-controls-row">
            <div class="dp-date-group">
              <button type="button" id="dpPrevDayBtn" class="btn-outline" aria-label="${esc(ui('dpPrev', 'Prev'))}">${esc(ui('dpPrev', '‹ Prev'))}</button>
              <input type="date" id="dpDateInput" class="input" aria-label="${esc(ui('dpDate', 'Date'))}" value="${esc(dateObj.formatIso())}" />
              <button type="button" id="dpTodayBtn" class="btn-chip">${esc(ui('dpToday', 'Today'))}</button>
              <button type="button" id="dpNextDayBtn" class="btn-outline" aria-label="${esc(ui('dpNext', 'Next'))}">${esc(ui('dpNext', 'Next ›'))}</button>
              <span class="dp-mode-badge" id="dpActiveModeBadge" title="Active calculation engine">${esc(activeModeStamp)}</span>
            </div>
          </div>
          <div class="dp-engine-bar">
            <div class="dp-engine-pills" role="group" aria-label="Calculation Engine">
              ${engineButtonsHtml}
            </div>
            <div class="dp-secondary-controls">
              <div class="dp-toggle-group" role="group" aria-label="Month System">
                <button type="button" id="dpMonthAmantaBtn" class="dp-toggle-btn ${monthSystem === 'amanta' ? 'active' : ''}">${state.lang === 'kn' ? 'ಅಮಾಂತ' : 'Amānta'}</button>
                <button type="button" id="dpMonthSauramanaBtn" class="dp-toggle-btn ${monthSystem === 'sauramana' ? 'active' : ''}">${state.lang === 'kn' ? 'ಸೌರಮಾನ' : 'Sauramāna'}</button>
              </div>
              <select id="dpJanmaTraditionGlobalSel" class="dp-mini-select" aria-label="Janmashtami Tradition" title="Janmashtami rule tradition">
                <option value="smarta" ${janmashtamiTradition === 'smarta' ? 'selected' : ''}>Janma: Smārta</option>
                <option value="vaishnava" ${janmashtamiTradition === 'vaishnava' ? 'selected' : ''}>Janma: Vaiṣṇava</option>
                <option value="madhva_udupi" ${janmashtamiTradition === 'madhva_udupi' ? 'selected' : ''}>Janma: Mādhva–Udupi</option>
              </select>
            </div>
          </div>
        </div>

        ${isVakyaPending ? `
          <section class="dp-notice-card" role="status">
            <h3>Vākya Pañcāṅga — Pending Verified Table</h3>
            <p>${esc(res.engineNotice)}. Select <strong>Dṛg Gaṇita</strong> or <strong>Sūrya Siddhānta</strong> for active Tithi, Nakṣatra, Yoga, and Festival timings. Local optical Moonrise/Moonset sighting times remain available below.</p>
          </section>
        ` : bannersHtml}

        ${!isVakyaPending ? `
        <!-- Prominent Sankalpa for the Day Card -->
        <section class="dp-sankalpa-card" aria-label="${esc(ui('dpSankalpaTitle', 'Sankalpa for the Day'))}">
          <div class="dp-sankalpa-head">
            <h3 class="dp-sankalpa-title">${esc(ui('dpSankalpaTitle', 'Sankalpa for the Day'))}</h3>
            <div class="dp-sankalpa-tools">
              <div class="dp-toggle-group" role="group" aria-label="${esc(ui('dpSankalpaTitle', 'Sankalpa for the Day'))}">
                <button type="button" id="dpSankalpaCompactBtn" class="dp-toggle-btn ${!dpState.sankalpaFull ? 'active' : ''}">${esc(ui('dpSankalpaCompact', 'Compact'))}</button>
                <button type="button" id="dpSankalpaFullBtn" class="dp-toggle-btn ${dpState.sankalpaFull ? 'active' : ''}">${esc(ui('dpSankalpaFull', 'Full Traditional'))}</button>
              </div>
              <button type="button" id="dpCopySankalpaBtn" class="dp-icon-copy-btn" aria-label="${esc(ui('dpCopySankalpa', 'Copy Sankalpa'))}" title="${esc(ui('dpCopySankalpa', 'Copy Sankalpa'))}">
                ${COPY_SVG}
                <span>${esc(ui('dpCopySankalpa', 'Copy Sankalpa'))}</span>
              </button>
            </div>
          </div>
          <p class="dp-sankalpa-text" id="dpSankalpaText">${esc(sankalpaText)}</p>
        </section>` : ''}

        <!-- Sooryodaya / Sooryasta / Moonrise / Moonset & Era Card -->
        <section class="dp-section-card">
          <h3 class="dp-section-title">${esc(ui('dpSunCardTitle', 'Sooryodaya, Sooryasta & Lunar Sighting'))}</h3>
          <div class="dp-anga-grid">
            <div class="dp-dark-tile">
              <div class="dp-tile-label">${esc(kalaLbl('SUNRISE', 'Sooryodaya'))}</div>
              <div class="dp-tile-val">${esc(res.sunriseLabel)}</div>
            </div>
            <div class="dp-dark-tile">
              <div class="dp-tile-label">${esc(kalaLbl('SUNSET', 'Sooryasta'))}</div>
              <div class="dp-tile-val">${esc(res.sunsetLabel)}</div>
            </div>
            <div class="dp-dark-tile">
              <div class="dp-tile-label">${state.lang === 'kn' ? 'ಚಂದ್ರೋದಯ' : 'Moonrise'}</div>
              <div class="dp-tile-val">${esc(res.moonriseLabel)}</div>
              <span class="dp-sighting-note">Local sighting time${res.moonriseTithi ? ` · ${esc(res.moonriseTithi)}` : ''}</span>
              ${res.moonriseNakshatra ? `<div class="dp-tile-sub">${esc(res.moonriseNakshatra)}</div>` : (nextMrText ? `<div class="dp-tile-sub">Next: ${esc(nextMrText)}</div>` : '')}
            </div>
            <div class="dp-dark-tile">
              <div class="dp-tile-label">${state.lang === 'kn' ? 'ಚಂದ್ರಾಸ್ತ' : 'Moonset'}</div>
              <div class="dp-tile-val">${esc(res.moonsetLabel)}</div>
              <span class="dp-sighting-note">Local sighting time</span>
            </div>
            <div class="dp-dark-tile">
              <div class="dp-tile-label">${esc(kalaLbl('DINAMANA', 'Dinamana'))}</div>
              <div class="dp-tile-val">${dinaH} ${esc(hrsU)} ${dinaM} ${esc(minsU)}</div>
            </div>
            ${!isVakyaPending ? `
            <div class="dp-dark-tile">
              <div class="dp-tile-label">${esc(ui('dpShakaKali', 'Shalivahana Shaka / Kali Yuga'))}</div>
              <div class="dp-tile-val">${res.gataShali}–${res.vartamanaShali} / ${res.gataKali}–${res.vartamanaKali}</div>
            </div>` : ''}
          </div>
        </section>

        ${!isVakyaPending ? `
        <!-- Pancha Angas Card -->
        <section class="dp-section-card">
          <h3 class="dp-section-title">${esc(ui('dpAngasTitle', 'Pancha Angas'))}</h3>
          <div class="dp-anga-grid">
            <div class="dp-dark-tile">
              <div class="dp-tile-label">${esc(JI ? JI.UI[state.lang].colTithi : 'Tithi')}</div>
              <div class="dp-tile-val">${esc(res.paksha)} ${esc(res.tithi)}</div>
              <div class="dp-tile-sub">${esc(endsLbl)}: ${esc(res.tithiEndLabel)}</div>
            </div>
            <div class="dp-dark-tile">
              <div class="dp-tile-label">${esc(JI ? JI.UI[state.lang].vara : 'Vara')}</div>
              <div class="dp-tile-val">${esc(res.vara)}</div>
              <div class="dp-tile-sub">${esc(res.masa)} · ${esc(res.ayana)}</div>
            </div>
            <div class="dp-dark-tile">
              <div class="dp-tile-label">${esc(JI ? JI.UI[state.lang].colNakshatra : 'Nakshatra')}</div>
              <div class="dp-tile-val">${esc(res.nakshatra)}</div>
              <div class="dp-tile-sub">${esc(endsLbl)}: ${esc(res.nakshatraEndLabel)}</div>
            </div>
            <div class="dp-dark-tile">
              <div class="dp-tile-label">${esc(JI ? (JI.UI[state.lang].colYogaKarana || 'Yoga').split('/')[0].trim() : 'Yoga')}</div>
              <div class="dp-tile-val">${esc(res.yoga)}</div>
              <div class="dp-tile-sub">${esc(remGvLbl)}: ${esc(res.yogaGv)}</div>
            </div>
            <div class="dp-dark-tile">
              <div class="dp-tile-label">${esc(JI ? (JI.UI[state.lang].colYogaKarana || 'Karana').split('/')[1]?.trim() || 'Karana' : 'Karana')}</div>
              <div class="dp-tile-val">${esc(res.karana)}</div>
              <div class="dp-tile-sub">${esc(remGvLbl)}: ${esc(res.karanaGv)}</div>
            </div>
          </div>
        </section>

        <!-- Rahu / Yamaganda / Gulika / Abhijit / Durmuhurtha -->
        <section class="dp-section-card">
          <h3 class="dp-section-title">${esc(ui('dpKalasTitle', 'Inauspicious & Special Kalas'))}</h3>
          <div class="dp-anga-grid">
            <div class="dp-dark-tile dp-tile-warn">
              <div class="dp-tile-label">${esc(kalaLbl('RAHU', 'Rahu Kala'))} (${esc(segU)} ${res.rahu.segmentNumber}/8)</div>
              <div class="dp-tile-val">${esc(res.rahu.startLabel)} – ${esc(res.rahu.endLabel)}</div>
            </div>
            <div class="dp-dark-tile dp-tile-warn">
              <div class="dp-tile-label">${esc(kalaLbl('YAMAGANDA', 'Yamaganda Kala'))} (${esc(segU)} ${res.yamaganda.segmentNumber}/8)</div>
              <div class="dp-tile-val">${esc(res.yamaganda.startLabel)} – ${esc(res.yamaganda.endLabel)}</div>
            </div>
            <div class="dp-dark-tile dp-tile-warn">
              <div class="dp-tile-label">${esc(kalaLbl('GULIKA', 'Gulika Kala'))} (${esc(segU)} ${res.gulika.segmentNumber}/8)</div>
              <div class="dp-tile-val">${esc(res.gulika.startLabel)} – ${esc(res.gulika.endLabel)}</div>
            </div>
            ${res.abhijit ? `
            <div class="dp-dark-tile dp-tile-good">
              <div class="dp-tile-label">${esc(kalaLbl('ABHIJIT', 'Abhijit Muhurtha'))}</div>
              <div class="dp-tile-val">${esc(res.abhijit.startLabel)} – ${esc(res.abhijit.endLabel)}</div>
            </div>` : ''}
            ${durmuhurthas.map((dm, i) => `
            <div class="dp-dark-tile dp-tile-warn">
              <div class="dp-tile-label">${esc(kalaLbl('DURMUHURTHA', 'Durmuhurtha'))}${durmuhurthas.length > 1 ? ` ${i + 1}` : ''}</div>
              <div class="dp-tile-val">${esc(dm.startLabel)} – ${esc(dm.endLabel)}</div>
            </div>`).join('')}
            <div class="dp-dark-tile">
              <div class="dp-tile-label">${esc(kalaLbl('VARJYAM', 'Varjyam'))}</div>
              <div class="dp-tile-val">${esc(res.vishamGv)}</div>
            </div>
            <div class="dp-dark-tile dp-tile-good">
              <div class="dp-tile-label">${esc(kalaLbl('AMRITA', 'Amrita Kala'))}</div>
              <div class="dp-tile-val">${esc(res.amritaGv)}</div>
            </div>
            <div class="dp-dark-tile">
              <div class="dp-tile-label">${esc(kalaLbl('LAGNA_SHESHA', 'Lagna Shesha'))}</div>
              <div class="dp-tile-val">${esc(res.lagnaSheshaGv)}</div>
            </div>
          </div>
        </section>

        <!-- Clean 2-Button WhatsApp Share Controls (No raw textarea) -->
        <div class="dp-share-bar">
          <button type="button" id="dpPreviewWaBtn" class="dp-btn-preview">
            <span aria-hidden="true">👁</span>
            <span>${esc(ui('dpPreviewWaBtn', 'Preview WhatsApp Share'))}</span>
          </button>
          <a id="dpShareWaBtn" class="dp-btn-wa-primary" href="${esc(waHref)}" target="_blank" rel="noopener noreferrer">
            ${WA_SVG_ICON}
            <span>${esc(ui('dpShareWaBtn', 'Share to WhatsApp'))}</span>
          </a>
        </div>` : ''}
      </div>
    `;

    bindSharedEngineControls();
    const backBtn = document.getElementById('dpBackToCalendarBtn');
    if (backBtn) backBtn.onclick = () => {
      dpState.viewMode = 'calendar';
      dpState.fromCalendarBreadcrumb = false;
      renderDailyPanchanga();
    };
    const dateInput = document.getElementById('dpDateInput');
    if (dateInput) {
      dateInput.onchange = () => {
        if (dateInput.value) {
          dpState.dateIso = dateInput.value;
          dpState.showAllBanners = false;
          renderDailyPanchanga();
        }
      };
    }
    const shiftDate = (days) => {
      dpState.dateIso = E.CivilDate.fromIso(dpState.dateIso).plusDays(days).formatIso();
      dpState.showAllBanners = false;
      renderDailyPanchanga();
    };
    const prevBtn = document.getElementById('dpPrevDayBtn');
    if (prevBtn) prevBtn.onclick = () => shiftDate(-1);
    const nextBtn = document.getElementById('dpNextDayBtn');
    if (nextBtn) nextBtn.onclick = () => shiftDate(1);
    const todayBtn = document.getElementById('dpTodayBtn');
    if (todayBtn) todayBtn.onclick = () => {
      dpState.dateIso = E.CivilDate.today(loc.tzOffsetHours || 5.5).formatIso();
      dpState.showAllBanners = false;
      renderDailyPanchanga();
    };
    const moreBtn = document.getElementById('dpMoreBannersBtn');
    if (moreBtn) moreBtn.onclick = () => { dpState.showAllBanners = !dpState.showAllBanners; renderDailyPanchanga(); };
    const infoBtn = document.getElementById('dpAnadhyayanaInfoBtn');
    if (infoBtn) infoBtn.onclick = () => { dpState.showAnadhyayanaInfo = !dpState.showAnadhyayanaInfo; renderDailyPanchanga(); };
    const compBtn = document.getElementById('dpSankalpaCompactBtn');
    if (compBtn) compBtn.onclick = () => { dpState.sankalpaFull = false; renderDailyPanchanga(); };
    const fullBtn = document.getElementById('dpSankalpaFullBtn');
    if (fullBtn) fullBtn.onclick = () => { dpState.sankalpaFull = true; renderDailyPanchanga(); };
    const copySankBtn = document.getElementById('dpCopySankalpaBtn');
    if (copySankBtn) copySankBtn.onclick = async () => {
      const ok = await copyTextToClipboard(sankalpaText);
      showToast(ok ? ui('dpCopied', 'Copied!') : ui('dpCopyFailed', 'Copy failed — please copy manually.'));
    };
    const previewWaBtn = document.getElementById('dpPreviewWaBtn');
    if (previewWaBtn) previewWaBtn.onclick = () => openWaPreviewModal(res.text, activeModeStamp);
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

  // WhatsApp Preview Modal
  const waModalEl = document.getElementById('waPreviewModal');
  const closeWaModal = () => { if (waModalEl) waModalEl.classList.add('hidden'); };
  const waCloseTop = document.getElementById('waCloseTop');
  if (waCloseTop) waCloseTop.onclick = closeWaModal;
  if (waModalEl) waModalEl.onclick = (ev) => { if (ev.target === waModalEl) closeWaModal(); };
  const waCopyTextBtn = document.getElementById('waCopyTextBtn');
  if (waCopyTextBtn) waCopyTextBtn.onclick = async () => {
    const ok = await copyTextToClipboard(activeWaMessage);
    showToast(ok ? ui('dpCopied', 'Copied!') : ui('dpCopyFailed', 'Copy failed — please copy manually.'));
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
