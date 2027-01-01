/**
 * Unified Panchanga Engine Provider Contract & Shared Helpers
 * Pure zero-build JS module loaded before daily-panchanga.js.
 */
(function (root) {
  'use strict';

  const DEG2RAD = Math.PI / 180.0;
  const RAD2DEG = 180.0 / Math.PI;

  const ENGINE_IDS = Object.freeze({
    DRIG: 'drig',
    SIDDHANTA: 'siddhanta',
    VAKYA: 'vakya'
  });

  const ENGINE_META = Object.freeze({
    drig: {
      id: 'drig',
      name: 'Dṛg Gaṇita',
      shortLabel: 'Dṛg Gaṇita',
      subtitle: 'Modern VSOP87 / ELP-2000 (Citrapakṣa / Lahiri)',
      badge: 'Default',
      names: {
        en: 'Dṛg Gaṇita',
        kn: 'ದೃಗ್ಗಣಿತ',
        te: 'దృగ్గణితం',
        hi: 'दृग्गणित',
        ta: 'திருக்கணிதம்',
        sa: 'दृग्गणितम्'
      }
    },
    siddhanta: {
      id: 'siddhanta',
      name: 'Sūrya Siddhānta',
      shortLabel: 'Sūrya Siddhānta',
      subtitle: 'Classical Siddhānta (Mysuru Ontikoppal benchmark)',
      badge: 'Classical',
      names: {
        en: 'Sūrya Siddhānta',
        kn: 'ಸೂರ್ಯ ಸಿದ್ಧಾಂತ',
        te: 'సూర్య సిద్ధాంతం',
        hi: 'सूर्य सिद्धान्त',
        ta: 'சூர்ய சித்தாந்தம்',
        sa: 'सूर्यसिद्धान्तः'
      }
    },
    vakya: {
      id: 'vakya',
      name: 'Vākya',
      shortLabel: 'Vākya',
      subtitle: 'Vararuci 248 Candravākya (Ahargaṇa reduction)',
      badge: 'Pending Table',
      names: {
        en: 'Vākya',
        kn: 'ವಾಕ್ಯ',
        te: 'వాక్య',
        hi: 'वाक्य',
        ta: 'வாக்கியம்',
        sa: 'वाक्यम्'
      }
    }
  });

  const MONTH_SYSTEMS = Object.freeze({
    AMANTA: 'amanta',
    SAURAMANA: 'sauramana'
  });

  const JANMASHTAMI_TRADITIONS = Object.freeze({
    SMARTA: 'smarta',
    VAISHNAVA: 'vaishnava',
    MADHVA_UDUPI: 'madhva_udupi'
  });

  const JANMASHTAMI_LABELS = Object.freeze({
    smarta: { en: 'Smārta', kn: 'ಸ್ಮಾರ್ತ', te: 'స్మార్త', hi: 'स्मार्त', sa: 'स्मार्त', ta: 'ஸ்மார்த்த' },
    vaishnava: { en: 'Vaiṣṇava', kn: 'ವೈಷ್ಣವ', te: 'వైష్ణవ', hi: 'वैष्णव', sa: 'वैष्णव', ta: 'வைஷ்ணவ' },
    madhva_udupi: { en: 'Mādhva–Udupi', kn: 'ಮಾಧ್ವ–ಉಡುಪಿ', te: 'మాధ్వ–ఉడుపి', hi: 'माध्व–उडुपी', sa: 'माध्व–उडुपि', ta: 'மாத்வ–உடுப்பி' }
  });

  const SAURAMANA_MONTHS = Object.freeze({
    en: ['Meṣa', 'Vṛṣabha', 'Mithuna', 'Karkaṭaka', 'Siṁha', 'Kanyā', 'Tulā', 'Vṛścika', 'Dhanus', 'Makara', 'Kumbha', 'Mīna'],
    kn: ['ಮೇಷ', 'ವೃಷಭ', 'ಮಿಥುನ', 'ಕರ್ಕಾಟಕ', 'ಸಿಂಹ', 'ಕನ್ಯಾ', 'ತುಲಾ', 'ವೃಶ್ಚಿಕ', 'ಧನು', 'ಮಕರ', 'ಕುಂಭ', 'ಮೀನ'],
    te: ['మేష', 'వృషభ', 'మిథున', 'కర్కాటక', 'సింహ', 'కన్యా', 'తులా', 'వృశ్చిక', 'ధను', 'మకర', 'కుంభ', 'మీన'],
    hi: ['मेष', 'वृषभ', 'मिथुन', 'कर्क', 'सिंह', 'कन्या', 'तुला', 'वृश्चिक', 'धनु', 'मकर', 'कुम्भ', 'मीन'],
    sa: ['मेषः', 'वृषभः', 'मिथुनम्', 'कर्कटः', 'सिंहः', 'कन्या', 'तुला', 'वृश्चिकः', 'धनुः', 'मकरः', 'कुम्भः', 'मीनः'],
    ta: ['சித்திரை', 'வைகாசி', 'ஆனி', 'ஆடி', 'ஆவணி', 'புரட்டாசி', 'ஐப்பசி', 'கார்த்திகை', 'மார்கழி', 'தை', 'மாசி', 'பங்குனி']
  });

  function norm360(deg) {
    let x = deg % 360.0;
    if (x < 0.0) x += 360.0;
    return x;
  }

  function norm180(deg) {
    let x = norm360(deg);
    if (x > 180.0) x -= 360.0;
    return x;
  }

  function sinDeg(deg) { return Math.sin(deg * DEG2RAD); }
  function cosDeg(deg) { return Math.cos(deg * DEG2RAD); }
  function tanDeg(deg) { return Math.tan(deg * DEG2RAD); }
  function asinDeg(val) { return Math.asin(Math.max(-1.0, Math.min(1.0, val))) * RAD2DEG; }
  function acosDeg(val) { return Math.acos(Math.max(-1.0, Math.min(1.0, val))) * RAD2DEG; }
  function atan2Deg(y, x) { return Math.atan2(y, x) * RAD2DEG; }

  function parseDateIso(dateIso) {
    const m = String(dateIso || '').trim().match(/^(\d{4})-(\d{2})-(\d{2})$/);
    if (m) {
      return { year: parseInt(m[1], 10), month: parseInt(m[2], 10), day: parseInt(m[3], 10) };
    }
    const now = new Date();
    return { year: now.getUTCFullYear(), month: now.getUTCMonth() + 1, day: now.getUTCDate() };
  }

  function julianDayUtc(year, month, day, utHours) {
    let y = year;
    let m = month;
    if (m <= 2) {
      y -= 1;
      m += 12;
    }
    const a = Math.floor(y / 100);
    const b = 2 - a + Math.floor(a / 4);
    const jd = Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + day + (utHours || 0) / 24.0 + b - 1524.5;
    return jd;
  }

  function dateToJdUtc(date) {
    if (typeof date === 'number') return date;
    const ms = date instanceof Date ? date.getTime() : Date.parse(date);
    return ms / 86400000.0 + 2440587.5;
  }

  function jdUtcToDate(jd) {
    return new Date(Math.round((jd - 2440587.5) * 86400000.0));
  }

  function localHoursToDate(dateIso, localHours, tzOffsetHours) {
    const { year, month, day } = parseDateIso(dateIso);
    const jd0hLocalUt = julianDayUtc(year, month, day, -(tzOffsetHours || 0));
    return jdUtcToDate(jd0hLocalUt + localHours / 24.0);
  }

  function addDaysIso(dateIso, deltaDays) {
    const { year, month, day } = parseDateIso(dateIso);
    const dt = new Date(Date.UTC(year, month - 1, day + deltaDays));
    const y = dt.getUTCFullYear();
    const m = String(dt.getUTCMonth() + 1).padStart(2, '0');
    const d = String(dt.getUTCDate()).padStart(2, '0');
    return `${y}-${m}-${d}`;
  }

  function dayOfWeekFromIso(dateIso) {
    const { year, month, day } = parseDateIso(dateIso);
    return new Date(Date.UTC(year, month - 1, day)).getUTCDay();
  }

  function normalizeEngineId(id) {
    const v = String(id || '').trim().toLowerCase();
    if (v === 'siddhanta' || v === 'surya_siddhanta' || v === 'surya') return ENGINE_IDS.SIDDHANTA;
    if (v === 'vakya' || v === 'vaakya') return ENGINE_IDS.VAKYA;
    return ENGINE_IDS.DRIG;
  }

  function normalizeMonthSystem(id) {
    const v = String(id || '').trim().toLowerCase();
    if (v === 'sauramana' || v === 'solar') return MONTH_SYSTEMS.SAURAMANA;
    return MONTH_SYSTEMS.AMANTA;
  }

  function normalizeJanmashtamiTradition(id) {
    const v = String(id || '').trim().toLowerCase();
    if (v === 'vaishnava') return JANMASHTAMI_TRADITIONS.VAISHNAVA;
    if (v === 'madhva_udupi' || v === 'madhva' || v === 'udupi') return JANMASHTAMI_TRADITIONS.MADHVA_UDUPI;
    return JANMASHTAMI_TRADITIONS.SMARTA;
  }

  function getEngineDisplayName(id, lang) {
    const meta = ENGINE_META[normalizeEngineId(id)] || ENGINE_META.drig;
    return (lang && meta.names[lang]) || meta.name;
  }

  root.ArunodayaPanchangaTypes = {
    DEG2RAD,
    RAD2DEG,
    ENGINE_IDS,
    ENGINE_META,
    MONTH_SYSTEMS,
    JANMASHTAMI_TRADITIONS,
    JANMASHTAMI_LABELS,
    SAURAMANA_MONTHS,
    norm360,
    norm180,
    sinDeg,
    cosDeg,
    tanDeg,
    asinDeg,
    acosDeg,
    atan2Deg,
    parseDateIso,
    julianDayUtc,
    dateToJdUtc,
    jdUtcToDate,
    localHoursToDate,
    addDaysIso,
    dayOfWeekFromIso,
    normalizeEngineId,
    normalizeMonthSystem,
    normalizeJanmashtamiTradition,
    getEngineDisplayName
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
