/**
 * Daily Panchanga (ದೈನಂದಿನ ಪಂಚಾಂಗ) Engine
 * Computes Sooryodaya-based Dinamana/8 Rahu/Yamaganda/Gulika Kala,
 * Ugadi-adjusted Shalivahana Shaka & Kali Yuga eras, Kannada Panchanga Angas,
 * Ghati-Vighati end timings (strictly vighati < 60), and the exact WhatsApp template.
 */
(function (root) {
  'use strict';

  const E = root.VivahaEphemeris;
  const V = root.VivahaVedic;

  // 0=Sun..6=Sat -> 1-indexed segment (1..8) of Dinamana/8
  const RAHU_SEGMENT = [8, 2, 7, 5, 6, 4, 3];
  const YAMAGANDA_SEGMENT = [5, 4, 3, 2, 1, 7, 6];
  const GULIKA_SEGMENT = [7, 6, 5, 4, 3, 2, 1];

  // Classical South Indian Varjyam (ವಿಷಂ) & Amrita Kala (ಅಮೃ) start Ghatis (out of 60) from Nakshatra start
  const VARJYAM_START_GHATI = [
    50, 24, 30, 40, 14, 21, 30, 20, 32,
    30, 20, 18, 21, 20, 14, 14, 10, 14,
    20, 24, 20, 10, 10, 18, 16, 24, 30
  ];
  const AMRITA_START_GHATI = [
    42, 48, 54, 52, 38, 35, 54, 44, 56,
    54, 44, 42, 45, 44, 38, 38, 34, 38,
    44, 48, 44, 34, 34, 42, 40, 48, 54
  ];

  const SAMVATSARAS_KN = [
    'ಪ್ರಭವ', 'ವಿಭವ', 'ಶುಕ್ಲ', 'ಪ್ರಮೋದೂತ', 'ಪ್ರಜೋತ್ಪತ್ತಿ', 'ಆಂಗೀರಸ',
    'ಶ್ರೀಮುಖ', 'ಭಾವ', 'ಯುವ', 'ಧಾತು', 'ಈಶ್ವರ', 'ಬಹುಧಾನ್ಯ',
    'ಪ್ರಮಾಥಿ', 'ವಿಕ್ರಮ', 'ವೃಷ', 'ಚಿತ್ರಭಾನು', 'ಸ್ವಭಾನು', 'ತಾರಣ',
    'ಪಾರ್ಥಿವ', 'ವ್ಯಯ', 'ಸರ್ವಜಿತ್', 'ಸರ್ವಧಾರಿ', 'ವಿರೋಧಿ', 'ವಿಕೃತಿ',
    'ಖರ', 'ನಂದನ', 'ವಿಜಯ', 'ಜಯ', 'ಮನ್ಮಥ', 'ದುರ್ಮುಖಿ',
    'ಹೇವಿಳಂಬಿ', 'ವಿಳಂಬಿ', 'ವಿಕಾರಿ', 'ಶಾರ್ವರಿ', 'ಪ್ಲವ', 'ಶುಭಕೃತ್',
    'ಶೋಭಕೃತ್', 'ಕ್ರೋಧಿ', 'ವಿಶ್ವಾವಸು', 'ಪರಾಭವ', 'ಪ್ಲವಂಗ', 'ಕೀಲಕ',
    'ಸೌಮ್ಯ', 'ಸಾಧಾರಣ', 'ವಿರೋಧಿಕೃತ್', 'ಪರಿಧಾವಿ', 'ಪ್ರಮಾದೀಚ', 'ಆನಂದ',
    'ರಾಕ್ಷಸ', 'ನಳ', 'ಪಿಂಗಳ', 'ಕಾಳಯುಕ್ತ', 'ಸಿದ್ಧಾರ್ಥಿ', 'ರೌದ್ರ',
    'ದುರ್ಮತಿ', 'ದುಂದುಭಿ', 'ರುಧಿರೋದ್ಗಾರಿ', 'ರಕ್ತಾಕ್ಷಿ', 'ಕ್ರೋಧನ', 'ಅಕ್ಷಯ'
  ];

  const MASAS_KN = [
    'ಚೈತ್ರ', 'ವೈಶಾಖ', 'ಜ್ಯೇಷ್ಠ', 'ಆಷಾಢ',
    'ಶ್ರಾವಣ', 'ಭಾದ್ರಪದ', 'ಆಶ್ವಯುಜ', 'ಕಾರ್ತಿಕ',
    'ಮಾರ್ಗಶಿರ', 'ಪುಷ್ಯ', 'ಮಾಘ', 'ಫಾಲ್ಗುಣ'
  ];

  const RITUS_KN = ['ವಸಂತ', 'ಗ್ರೀಷ್ಮ', 'ವರ್ಷಾ', 'ಶರದ್', 'ಹೇಮಂತ', 'ಶಿಶಿರ'];

  const VARAS_KN = [
    'ಭಾನುವಾರ', 'ಸೋಮವಾರ', 'ಮಂಗಳವಾರ', 'ಬುಧವಾರ',
    'ಗುರುವಾರ', 'ಶುಕ್ರವಾರ', 'ಶನಿವಾರ'
  ];

  const TITHIS_KN = [
    'ಪ್ರತಿಪತ್', 'ದ್ವಿತೀಯಾ', 'ತೃತೀಯಾ', 'ಚತುರ್ಥೀ', 'ಪಂಚಮೀ',
    'ಷಷ್ಠೀ', 'ಸಪ್ತಮೀ', 'ಅಷ್ಟಮೀ', 'ನವಮೀ', 'ದಶಮೀ',
    'ಏಕಾದಶೀ', 'ದ್ವಾದಶೀ', 'ತ್ರಯೋದಶೀ', 'ಚತುರ್ದಶೀ', 'ಪೂರ್ಣಿಮಾ'
  ];

  const NAKSHATRAS_KN = [
    'ಅಶ್ವಿನಿ', 'ಭರಣಿ', 'ಕೃತ್ತಿಕಾ', 'ರೋಹಿಣಿ', 'ಮೃಗಶಿರ', 'ಆರ್ದ್ರಾ',
    'ಪುನರ್ವಸು', 'ಪುಷ್ಯ', 'ಆಶ್ಲೇಷ', 'ಮಘಾ', 'ಪೂರ್ವ ಫಲ್ಗುಣಿ', 'ಉತ್ತರ ಫಲ್ಗುಣಿ',
    'ಹಸ್ತ', 'ಚಿತ್ರಾ', 'ಸ್ವಾತಿ', 'ವಿಶಾಖ', 'ಅನುರಾಧಾ', 'ಜ್ಯೇಷ್ಠ',
    'ಮೂಲ', 'ಪೂರ್ವಾಷಾಢ', 'ಉತ್ತರಾಷಾಢ', 'ಶ್ರವಣ', 'ಧನಿಷ್ಠ', 'ಶತಭಿಷ',
    'ಪೂರ್ವಾಭಾದ್ರ', 'ಉತ್ತರಾಭಾದ್ರ', 'ರೇವತಿ'
  ];

  const YOGAS_KN = [
    'ವಿಷ್ಕಂಭ', 'ಪ್ರೀತಿ', 'ಆಯುಷ್ಮಾನ್', 'ಸೌಭಾಗ್ಯ', 'ಶೋಭನ', 'ಅತಿಗಂಡ',
    'ಸುಕರ್ಮ', 'ಧೃತಿ', 'ಶೂಲ', 'ಗಂಡ', 'ವೃದ್ಧಿ', 'ಧ್ರುವ',
    'ವ್ಯಾಘಾತ', 'ಹರ್ಷಣ', 'ವಜ್ರ', 'ಸಿದ್ಧಿ', 'ವ್ಯತೀಪಾತ', 'ವರೀಯಾನ್',
    'ಪರಿಘ', 'ಶಿವ', 'ಸಿದ್ಧ', 'ಸಾಧ್ಯ', 'ಶುಭ', 'ಶುಕ್ಲ',
    'ಬ್ರಹ್ಮ', 'ಇಂದ್ರ', 'ವೈಧೃತಿ'
  ];

  const MOV_KARANAS_KN = ['ಬವ', 'ಬಾಲವ', 'ಕೌಲವ', 'ತೈತಿಲ', 'ಗರಜ', 'ವಣಿಜ', 'ವಿಷ್ಟಿ'];

  function pad2(n) {
    return String(Math.max(0, Math.floor(n))).padStart(2, '0');
  }

  function norm360(deg) {
    return E.normalize360(deg);
  }

  function formatHours12Hyphen(localHours) {
    const totalMin = ((Math.round(localHours * 60) % 1440) + 1440) % 1440;
    const h24 = Math.floor(totalMin / 60);
    const m = totalMin % 60;
    const h12 = h24 % 12 === 0 ? 12 : h24 % 12;
    return `${h12}-${pad2(m)}`;
  }

  function kannadaTimePrefix(hour24) {
    if (hour24 >= 6 && hour24 < 12) return 'ಬೆ';
    if (hour24 >= 12 && hour24 < 16) return 'ಮ';
    if (hour24 >= 16 && hour24 < 19) return 'ಸಾ';
    if (hour24 >= 19 && hour24 < 24) return 'ರಾ';
    return 'ಮುಂ';
  }

  function formatKannadaClockWithPrefix(localHours) {
    const totalMin = ((Math.round(localHours * 60) % 1440) + 1440) % 1440;
    const h24 = Math.floor(totalMin / 60);
    const m = totalMin % 60;
    const h12 = h24 % 12 === 0 ? 12 : h24 % 12;
    return `${kannadaTimePrefix(h24)} ${h12}-${pad2(m)}`;
  }

  function formatGhatiVighati(hours) {
    const safeHours = Math.max(0, Number.isFinite(hours) ? hours : 0);
    const totalVighatis = Math.round(safeHours * 150.0); // 1 hr = 2.5 ghati = 150 vighati
    const ghatis = Math.floor(totalVighatis / 60);
    const vighatis = totalVighatis % 60; // strictly 0..59
    return `${pad2(ghatis)}-${pad2(vighatis)}`;
  }

  function formatTimePrefixForLang(hour24, lang) {
    const JI = root.ArunodayaJyotishaI18n;
    const key = (hour24 >= 6 && hour24 < 12) ? 'MORNING'
      : (hour24 >= 12 && hour24 < 16) ? 'NOON'
        : (hour24 >= 16 && hour24 < 19) ? 'EVENING'
          : (hour24 >= 19 && hour24 < 24) ? 'NIGHT' : 'PREDAWN';
    if (JI && typeof JI.timePrefix === 'function') return JI.timePrefix(key, lang);
    return kannadaTimePrefix(hour24);
  }

  function formatLocalizedClockWithPrefix(localHours, lang) {
    const totalMin = ((Math.round(localHours * 60) % 1440) + 1440) % 1440;
    const h24 = Math.floor(totalMin / 60);
    const m = totalMin % 60;
    const h12 = h24 % 12 === 0 ? 12 : h24 % 12;
    const l = lang || 'kn';
    if (l === 'en') {
      const suffix = h24 < 12 ? 'AM' : 'PM';
      return `${h12}:${pad2(m)} ${suffix}`;
    }
    return `${formatTimePrefixForLang(h24, l)} ${h12}-${pad2(m)}`;
  }

  function computeKalaWindows(sunriseHours, sunsetHours, weekday0Sun) {
    const dow = ((weekday0Sun % 7) + 7) % 7;
    const dinamana = Math.max(0, sunsetHours - sunriseHours);
    const segment = dinamana / 8.0;
    const muhurtha = dinamana / 15.0; // Classical 15 daytime Muhurthas
    const windowFor = (n) => {
      const start = sunriseHours + (n - 1) * segment;
      const end = sunriseHours + n * segment;
      return {
        segmentNumber: n,
        startHours: start,
        endHours: end,
        startLabel: formatHours12Hyphen(start),
        endLabel: formatHours12Hyphen(end)
      };
    };
    const muhurthaWindow = (m1to15) => {
      const start = sunriseHours + (m1to15 - 1) * muhurtha;
      const end = sunriseHours + m1to15 * muhurtha;
      return {
        muhurthaNumber: m1to15,
        startHours: start,
        endHours: end,
        startLabel: formatHours12Hyphen(start),
        endLabel: formatHours12Hyphen(end)
      };
    };
    // Classical South Indian daytime Durmuhurtha slot(s) (1-indexed out of 15 Muhurthas)
    const DURMUHURTHA_BY_DOW = {
      0: [14],        // Sun
      1: [9, 12],     // Mon
      2: [4],         // Tue (daytime slot)
      3: [8],         // Wed
      4: [6, 12],     // Thu
      5: [4, 9],      // Fri
      6: [1, 2]       // Sat
    };
    const durmuhurthas = (DURMUHURTHA_BY_DOW[dow] || [8]).map(muhurthaWindow);
    return {
      dinamanaHours: dinamana,
      segmentHours: segment,
      rahu: windowFor(RAHU_SEGMENT[dow]),
      yamaganda: windowFor(YAMAGANDA_SEGMENT[dow]),
      gulika: windowFor(GULIKA_SEGMENT[dow]),
      abhijit: muhurthaWindow(8), // 8th daytime Muhurtha (solar noon)
      durmuhurthas
    };
  }

  function findBoundaryJd(jdOrigin, direction, maxDays, stepHours, indexFn) {
    const target = indexFn(jdOrigin);
    const stepDays = (stepHours / 24.0) * direction;
    let prev = jdOrigin;
    let curr = jdOrigin + stepDays;
    let traveled = stepHours / 24.0;
    while (traveled <= maxDays) {
      if (indexFn(curr) !== target) {
        let lo = direction > 0 ? prev : curr;
        let hi = direction > 0 ? curr : prev;
        for (let i = 0; i < 16; i++) {
          const mid = (lo + hi) * 0.5;
          const midMatches = indexFn(mid) === target;
          if (direction > 0) {
            if (midMatches) lo = mid; else hi = mid;
          } else {
            if (midMatches) hi = mid; else lo = mid;
          }
        }
        return (lo + hi) * 0.5;
      }
      prev = curr;
      curr += stepDays;
      traveled += stepHours / 24.0;
    }
    return jdOrigin + maxDays * direction;
  }

  function karanaKnByHalf(half1to60) {
    if (half1to60 === 1) return 'ಕಿಂಸ್ತುಘ್ನ';
    if (half1to60 === 58) return 'ಶಕುನಿ';
    if (half1to60 === 59) return 'ಚತುಷ್ಪಾದ';
    if (half1to60 === 60) return 'ನಾಗ';
    return MOV_KARANAS_KN[(half1to60 - 2) % 7];
  }

  function tithiKnByAbs(abs1to30) {
    if (abs1to30 === 15) return 'ಪೂರ್ಣಿಮಾ';
    if (abs1to30 === 30) return 'ಅಮಾವಾಸ್ಯೆ';
    const pakshaNum = abs1to30 <= 15 ? abs1to30 : abs1to30 - 15;
    return TITHIS_KN[Math.max(0, Math.min(14, pakshaNum - 1))];
  }

  function buildWhatsAppText(p, lang) {
    const l = lang || p.lang || 'kn';
    const engineStamp = p.engineLabel ? `${p.engineLabel}` : 'Dṛg Gaṇita';
    const monthStamp = p.monthSystem === 'sauramana' ? (l === 'kn' ? 'ಸೌರಮಾನ' : 'Sauramāna') : '';
    const modeFooter = monthStamp ? `${engineStamp} · ${monthStamp}` : engineStamp;
    const bannerBlock = (p.bannerSummaryText && String(p.bannerSummaryText).trim())
      ? `\n${p.bannerSummaryText.trim()}\n`
      : '';
    if (l === 'kn') {
      return [
        '🔯ಶ್ರೀಮಾತಾ🔯',
        '🕉 ಶ್ರೀ ಶುಭಮಸ್ತು 🕉',
        '_ಮಂಗಳಂದಿಶತುಮೇ ವಿನಾಯಕೋ_',
        '_ಮಂಗಳಂದಿಶತುಮೇ ಸರಸ್ವತೀ |_',
        '_ಮಂಗಳಂದಿಶತುಮೇ ಮಹೇಶ್ವರೋ_',
        '_ಮಂಗಳಂದಿಶತುಮೇ ಮಹೇಶ್ವರೀ ||_',
        '',
        '_ತಿಥಿವಾರಂ ಚ ನಕ್ಷತ್ರಂ_',
        '_ಯೋಗಂ ಚ ಕರಣಂ ತಥಾ |_',
        '_ಏತತ್ಪಂಚ ಶುಭಂ ಚೈವ_',
        '_ಪಂಚಾಂಗಂ ಶುದ್ಧಿ ಮದ್ಭವೇತ್ ||_',
        '',
        `_${p.locationName}_ · ${p.dateIso} (${modeFooter})`,
        `ಸೂ-ಉ (*${p.sunriseLabel}*)`,
        `ಸೂ-ಅ (*${p.sunsetLabel}*)`,
        p.moonriseShortLine ? p.moonriseShortLine : null,
        '',
        `ಶ್ರೀ ಮನ್ನೃಪ ಶಾಲಿವಾಹನ ಶಕವರ್ಷ ಗತಶಾಲಿ (${p.gataShali}) ವರ್ತಮಾನಶಾಲಿ (${p.vartamanaShali}) ಗತಕಲಿ (${p.gataKali}) ವರ್ತಮಾನಕಲಿ (${p.vartamanaKali}) ಸ್ವಸ್ತಿ ಶ್ರೀಮತು ಶ್ರೀ ${p.samvatsaraKn} ನಾಮ ಸಂವತ್ಸರ ${p.ayanaKn} ${p.rituKn} ಋತು ${p.masaKn} ಮಾಸ ${p.pakshaKn} ಪಕ್ಷ *${p.tithiKn} (${p.tithiEndLabel})* *${p.varaKn}* *${p.nakshatraKn} (${p.nakshatraEndLabel})* *${p.yogaKn} (${p.yogaGv})* *${p.karanaKn} (${p.karanaGv})* *ವಿಷಂ (${p.vishamGv})* *ಅಮೃ (${p.amritaGv})* *ಲ, ಶಿ (${p.lagnaSheshaGv})*`,
        bannerBlock ? bannerBlock.trimEnd() : null,
        '',
        '_ತಿಥೇಶ್ಚಶ್ರಿಯಮಾಪ್ನೋತಿ ವಾರಾದಾಯುಷ್ಯವರ್ಧನಂ | ನಕ್ಷತ್ರಾಧ್ಧರತೇಪಾಪಂ ಯೋಗಾದ್ರೋಗನಿವಾರಣಂ | ಕರಣಾತ್ಕಾರ್ಯಸಿದ್ಧಿಶ್ಚ ಪಂಚಾಂಗ ಫಲಮುತ್ತಮಂ || ಏತೇಷಾಂ ಶ್ರವಣಾನ್ನಿತ್ಯಂ ಗಂಗಾಸ್ನಾನಫಲಂ ಲಭೇತ್ ||_',
        '',
        `_ರಾಹುಕಾಲ *${p.rahu.startLabel} - ${p.rahu.endLabel}*,_`,
        `_ಯಮಗಂಡಕಾಲ *${p.yamaganda.startLabel} - ${p.yamaganda.endLabel}*,_`,
        `_ಗುಳಿಕಕಾಲ *${p.gulika.startLabel} - ${p.gulika.endLabel}*,_`,
        '',
        '_ಸರ್ವಾಬಾಧಾ ವಿನಿರ್ಮುಕ್ತೋ ಧನಧಾನ್ಯ ಸಮನ್ವಿತಃ | ಮನುಷ್ಯೋಮತ್ಪ್ರಸಾದೇನ ಭವಿಷ್ಯತಿ ನ ಸಂಶಯಃ ||_',
        '',
        '_|| ಕಲ್ಯಾಣಮಸ್ತು ||_',
        `_${modeFooter}_`
      ].filter((line) => line !== null).join('\n');
    }
    const JI = root.ArunodayaJyotishaI18n;
    const k = (id) => JI ? JI.kala(id, l) : id;
    if (l === 'hi' || l === 'sa') {
      const endLine = '_|| कल्याणमस्तु ||_';
      const titleLine = '🕉 श्री शुभमस्तु 🕉';
      const shloka1 = [
        '_मङ्गलं दिशतु मे विनायको_',
        '_मङ्गलं दिशतु मे सरस्वती |_',
        '_मङ्गलं दिशतु मे महेश्वरो_',
        '_मङ्गलं दिशतु मे महेश्वरी ||_'
      ].join('\n');
      return [
        '🔯 श्रीमाता 🔯',
        titleLine,
        shloka1,
        '',
        `_${p.locationName}_ · ${p.dateIso} (${modeFooter})`,
        `${k('SUNRISE_SHORT')} (*${p.sunriseLabel}*) · ${k('SUNSET_SHORT')} (*${p.sunsetLabel}*)`,
        p.moonriseShortLine ? p.moonriseShortLine : null,
        '',
        `शालिवाहन शक: (${p.gataShali}-${p.vartamanaShali}) | कलियुग: (${p.gataKali}-${p.vartamanaKali})`,
        `${p.samvatsara} नाम संवत्सर, ${p.ayana}, ${p.ritu} ऋतु, ${p.masa} मास, ${p.paksha} पक्ष`,
        `*${p.tithi} (${p.tithiEndLabel})* · *${p.vara}* · *${p.nakshatra} (${p.nakshatraEndLabel})* · *${p.yoga} (${p.yogaGv})* · *${p.karana} (${p.karanaGv})*`,
        `*${k('VARJYAM')} (${p.vishamGv})* · *${k('AMRITA')} (${p.amritaGv})* · *${k('LAGNA_SHESHA')} (${p.lagnaSheshaGv})*`,
        bannerBlock ? bannerBlock.trimEnd() : null,
        '',
        `_${k('RAHU')} *${p.rahu.startLabel} - ${p.rahu.endLabel}*,_`,
        `_${k('YAMAGANDA')} *${p.yamaganda.startLabel} - ${p.yamaganda.endLabel}*,_`,
        `_${k('GULIKA')} *${p.gulika.startLabel} - ${p.gulika.endLabel}*,_`,
        '',
        '_तिथेश्च श्रियमाप्नोति वारादायुष्यवर्धनम् | नक्षत्राद्धरते पापं योगाद्रोगनिवारणम् | करणात्कार्यसिद्धिश्‍च पञ्चाङ्गफलमुत्तमम् ||_',
        '',
        endLine,
        `_${modeFooter}_`
      ].filter((line) => line !== null).join('\n');
    }
    if (l === 'te') {
      return [
        '🔯 శ్రీమాతా 🔯',
        '🕉 శ్రీ శుభమస్తు 🕉',
        '_మంగళం దిశతు మే వినాయకో_',
        '_మంగళం దిశతు మే సరస్వతీ |_',
        '',
        `_${p.locationName}_ · ${p.dateIso} (${modeFooter})`,
        `${k('SUNRISE_SHORT')} (*${p.sunriseLabel}*) · ${k('SUNSET_SHORT')} (*${p.sunsetLabel}*)`,
        p.moonriseShortLine ? p.moonriseShortLine : null,
        '',
        `శాలివాహన శకం (${p.gataShali}-${p.vartamanaShali}) | కలియుగం (${p.gataKali}-${p.vartamanaKali})`,
        `${p.samvatsara} నామ సంవత్సరం, ${p.ayana}, ${p.ritu} ఋతువు, ${p.masa} మాసం, ${p.paksha} పక్షం`,
        `*${p.tithi} (${p.tithiEndLabel})* · *${p.vara}* · *${p.nakshatra} (${p.nakshatraEndLabel})* · *${p.yoga} (${p.yogaGv})* · *${p.karana} (${p.karanaGv})*`,
        `*${k('VARJYAM')} (${p.vishamGv})* · *${k('AMRITA')} (${p.amritaGv})* · *${k('LAGNA_SHESHA')} (${p.lagnaSheshaGv})*`,
        bannerBlock ? bannerBlock.trimEnd() : null,
        '',
        `_${k('RAHU')} *${p.rahu.startLabel} - ${p.rahu.endLabel}*,_`,
        `_${k('YAMAGANDA')} *${p.yamaganda.startLabel} - ${p.yamaganda.endLabel}*,_`,
        `_${k('GULIKA')} *${p.gulika.startLabel} - ${p.gulika.endLabel}*,_`,
        '',
        '_|| కళ్యాణమస్తు ||_',
        `_${modeFooter}_`
      ].filter((line) => line !== null).join('\n');
    }
    if (l === 'ta') {
      return [
        '🔯 ஸ்ரீமாதா 🔯',
        '🕉 ஸ்ரீ சுபமஸ்து 🕉',
        '_மங்களம் திசது மே விநாயகோ_',
        '_மங்களம் திசது மே சரஸ்வதீ |_',
        '',
        `_${p.locationName}_ · ${p.dateIso} (${modeFooter})`,
        `${k('SUNRISE_SHORT')} (*${p.sunriseLabel}*) · ${k('SUNSET_SHORT')} (*${p.sunsetLabel}*)`,
        p.moonriseShortLine ? p.moonriseShortLine : null,
        '',
        `சாலிவாஹன சகம் (${p.gataShali}-${p.vartamanaShali}) | கலியுகம் (${p.gataKali}-${p.vartamanaKali})`,
        `${p.samvatsara} நாம சம்வத்ஸரம், ${p.ayana}, ${p.ritu} ருது, ${p.masa} மாதம், ${p.paksha} பக்ஷம்`,
        `*${p.tithi} (${p.tithiEndLabel})* · *${p.vara}* · *${p.nakshatra} (${p.nakshatraEndLabel})* · *${p.yoga} (${p.yogaGv})* · *${p.karana} (${p.karanaGv})*`,
        `*${k('VARJYAM')} (${p.vishamGv})* · *${k('AMRITA')} (${p.amritaGv})* · *${k('LAGNA_SHESHA')} (${p.lagnaSheshaGv})*`,
        bannerBlock ? bannerBlock.trimEnd() : null,
        '',
        `_${k('RAHU')} *${p.rahu.startLabel} - ${p.rahu.endLabel}*,_`,
        `_${k('YAMAGANDA')} *${p.yamaganda.startLabel} - ${p.yamaganda.endLabel}*,_`,
        `_${k('GULIKA')} *${p.gulika.startLabel} - ${p.gulika.endLabel}*,_`,
        '',
        '_|| கல்யாணமஸ்து ||_',
        `_${modeFooter}_`
      ].filter((line) => line !== null).join('\n');
    }
    // English (consistent classical transliteration)
    return [
      'Shree Mata',
      'Shree Shubhamastu',
      '_Mangalam dishatu me Vinayako_',
      '_Mangalam dishatu me Saraswati |_',
      '',
      `_${p.locationName}_ · ${p.dateIso} (${modeFooter})`,
      `${k('SUNRISE')} (*${p.sunriseLabel}*) · ${k('SUNSET')} (*${p.sunsetLabel}*)`,
      p.moonriseShortLine ? p.moonriseShortLine : null,
      '',
      `Shalivahana Shaka: (${p.gataShali}-${p.vartamanaShali}) | Kali Yuga: (${p.gataKali}-${p.vartamanaKali})`,
      `${p.samvatsara} Nama Samvatsara, ${p.ayana}, ${p.ritu} Ritu, ${p.masa} Masa, ${p.paksha} Paksha`,
      `*${p.tithi} (${p.tithiEndLabel})* · *${p.vara}* · *${p.nakshatra} (${p.nakshatraEndLabel})* · *${p.yoga} (${p.yogaGv})* · *${p.karana} (${p.karanaGv})*`,
      `*${k('VARJYAM')} (${p.vishamGv})* · *${k('AMRITA')} (${p.amritaGv})* · *${k('LAGNA_SHESHA')} (${p.lagnaSheshaGv})*`,
      bannerBlock ? bannerBlock.trimEnd() : null,
      '',
      `_${k('RAHU')}: *${p.rahu.startLabel} - ${p.rahu.endLabel}*,_`,
      `_${k('YAMAGANDA')}: *${p.yamaganda.startLabel} - ${p.yamaganda.endLabel}*,_`,
      `_${k('GULIKA')}: *${p.gulika.startLabel} - ${p.gulika.endLabel}*,_`,
      '',
      '_|| Kalyanamasthu ||_',
      `_${modeFooter}_`
    ].filter((line) => line !== null).join('\n');
  }

  function resolveEngine(engineId) {
    const T = root.ArunodayaPanchangaTypes;
    const id = T ? T.normalizeEngineId(engineId) : (engineId || 'drig');
    if (id === 'siddhanta' && root.ArunodayaSiddhantaEngine) return root.ArunodayaSiddhantaEngine;
    if (id === 'vakya' && root.ArunodayaVakyaEngine) return root.ArunodayaVakyaEngine;
    if (root.ArunodayaDrigEngine) return root.ArunodayaDrigEngine;
    return null;
  }

  function generate(date, location, ayanamshaId, lang, options) {
    const JI = root.ArunodayaJyotishaI18n;
    const T = root.ArunodayaPanchangaTypes;
    const FE = root.ArunodayaFestivalEngine;
    const opts = options || {};
    const activeLang = JI ? JI.normLang(lang || 'kn') : (lang || 'kn');
    const loc = location || E.LOCATION_PRESETS[0];
    const ayan = ayanamshaId || 'LAHIRI';
    const d = (date && typeof date.year === 'number')
      ? E.CivilDate.fromIso(date.formatIso ? date.formatIso() : `${date.year}-${pad2(date.month)}-${pad2(date.day)}`)
      : E.CivilDate.today(loc.tzOffsetHours || 5.5);
    const dateIso = d.formatIso();

    const engineId = T ? T.normalizeEngineId(opts.engineId) : 'drig';
    const engineLabel = T ? T.getEngineDisplayName(engineId, activeLang) : 'Dṛg Gaṇita';
    const engineLabelEn = T ? T.getEngineDisplayName(engineId, 'en') : 'Dṛg Gaṇita';
    const monthSystem = T ? T.normalizeMonthSystem(opts.monthSystem) : 'amanta';
    const janmashtamiTradition = T ? T.normalizeJanmashtamiTradition(opts.janmashtamiTradition) : 'smarta';
    const engine = resolveEngine(engineId);

    const solarTimes = engine
      ? engine.computeSolarTimes(dateIso, loc)
      : E.computeSunriseSunsetLocalHours(d, loc);
    const sunrise = solarTimes.sunriseLocalHours !== undefined ? solarTimes.sunriseLocalHours : solarTimes.sunrise;
    const sunset = solarTimes.sunsetLocalHours !== undefined ? solarTimes.sunsetLocalHours : solarTimes.sunset;
    const jd0hLocalUt = E.julianDay(d.year, d.month, d.day, -loc.tzOffsetHours);
    const jdSunrise = jd0hLocalUt + sunrise / 24.0;
    const dow = d.dayOfWeek();
    const varaKn = VARAS_KN[dow];
    const vara = JI && JI.varaFull ? JI.varaFull(dow, activeLang) : varaKn;
    const kalas = computeKalaWindows(sunrise, sunset, dow);

    // Topocentric optical Moonrise & Moonset (always local sighting time across all 3 engines)
    const lunarTimes = (engine && engine.computeLunarTimes)
      ? engine.computeLunarTimes(dateIso, loc)
      : (root.ArunodayaLunarTimes ? root.ArunodayaLunarTimes.computeLunarTimes(dateIso, loc) : null);

    const moonriseLabel = (lunarTimes && lunarTimes.moonriseLocalHours !== null)
      ? formatLocalizedClockWithPrefix(lunarTimes.moonriseLocalHours, activeLang)
      : (activeLang === 'kn' ? 'ಇಂದು ಚಂದ್ರೋದಯವಿಲ್ಲ' : 'No Moonrise today');
    const moonsetLabel = (lunarTimes && lunarTimes.moonsetLocalHours !== null)
      ? formatLocalizedClockWithPrefix(lunarTimes.moonsetLocalHours, activeLang)
      : (activeLang === 'kn' ? 'ಇಂದು ಚಂದ್ರಾಸ್ತವಿಲ್ಲ' : 'No Moonset today');
    const nextMoonriseLabel = (lunarTimes && lunarTimes.nextMoonriseLocalHours !== null)
      ? formatLocalizedClockWithPrefix(lunarTimes.nextMoonriseLocalHours, activeLang)
      : null;

    // Guard Vākya when CANDRAVAKYA_248.isVerified === false (never show fabricated Tithi/Nakṣatra timings!)
    if (engine && engine.isVerified === false) {
      const pendingNotice = engine.notice || 'Vākya 248-row Candravākya table pending verified import';
      return {
        lang: activeLang,
        dateIso,
        locationName: loc.name || 'Bengaluru',
        engineId,
        engineLabel,
        engineLabelEn,
        engineVerified: false,
        engineNotice: pendingNotice,
        monthSystem,
        janmashtamiTradition,
        sunriseHours: sunrise,
        sunsetHours: sunset,
        sunriseLabel: formatHours12Hyphen(sunrise),
        sunsetLabel: formatHours12Hyphen(sunset),
        dinamanaHours: kalas.dinamanaHours,
        segmentHours: kalas.segmentHours,
        rahu: kalas.rahu,
        yamaganda: kalas.yamaganda,
        gulika: kalas.gulika,
        abhijit: kalas.abhijit,
        durmuhurthas: kalas.durmuhurthas,
        lunarTimes,
        moonriseLabel,
        moonsetLabel,
        nextMoonriseLabel,
        moonriseTithi: null,
        moonriseNakshatra: null,
        vara,
        varaKn,
        banners: { tier1: [], tier2: [], tier3: [], anadhyayana: null, all: [] },
        bannerSummaryText: '',
        sankalpaCompact: pendingNotice,
        sankalpaFull: pendingNotice,
        text: `${loc.name || 'Bengaluru'} · ${dateIso} (${engineLabelEn})\n${pendingNotice}`
      };
    }

    const instAt = (jd) => engine
      ? engine.computeInstant(jd, loc, ayan)
      : (() => {
        const s = E.computePlanetarySnapshot(jd, ayan);
        return { sunLon: s.siderealLongitudes.SUN, moonLon: s.siderealLongitudes.MOON, rahuLon: s.siderealLongitudes.RAHU, ayanamsha: s.ayanamshaDeg, snapshot: s };
      })();
    const sunAt = (jd) => instAt(jd).sunLon;
    const moonAt = (jd) => instAt(jd).moonLon;

    const sunriseInst = instAt(jdSunrise);
    const sunSid = sunriseInst.sunLon;
    const moonSid = sunriseInst.moonLon;
    const sunSignIdx = Math.max(0, Math.min(11, Math.floor(norm360(sunSid) / 30)));

    // Find exact Amanta Masa & Ugadi boundary using the most recent New Moon (Amavasya end)
    const moonSunDiff = norm360(moonSid - sunSid);
    const daysSinceAmavasya = moonSunDiff / 12.190749;
    const approxNewMoonJd = jdSunrise - daysSinceAmavasya;
    const newMoonSunSign = Math.max(0, Math.min(11, Math.floor(norm360(sunAt(approxNewMoonJd)) / 30)));
    const amantaMasaIdx = (newMoonSunSign + 1) % 12; // New Moon in Meena (11) -> Chaitra (0)
    const masaIdx = amantaMasaIdx;
    const rituIdx = Math.floor(masaIdx / 2);

    // Exact Ugadi-adjusted Shalivahana Shaka year
    let gataShali;
    if (d.month <= 2) {
      gataShali = d.year - 79;
    } else if (d.month >= 5) {
      gataShali = d.year - 78;
    } else {
      gataShali = (amantaMasaIdx === 0 || amantaMasaIdx === 1) ? d.year - 78 : d.year - 79;
    }
    const vartamanaShali = gataShali + 1;
    const gataKali = gataShali + 3179;
    const vartamanaKali = gataKali + 1;

    const samvIdx = ((gataShali + 11) % 60 + 60) % 60;
    const samvatsaraKn = SAMVATSARAS_KN[samvIdx];
    const isUttarayana = sunSignIdx >= 9 || sunSignIdx <= 2;
    const ayanaKn = isUttarayana ? 'ಉತ್ತರಾಯಣ' : 'ದಕ್ಷಿಣಾಯನ';
    const rituKn = RITUS_KN[rituIdx];
    const solarMonthArr = (T && T.SAURAMANA_MONTHS && (T.SAURAMANA_MONTHS[activeLang] || T.SAURAMANA_MONTHS.en)) || MASAS_KN;
    const solarMonthKn = (T && T.SAURAMANA_MONTHS && T.SAURAMANA_MONTHS.kn[sunSignIdx]) || MASAS_KN[sunSignIdx];
    const masaKn = monthSystem === 'sauramana' ? solarMonthKn : MASAS_KN[amantaMasaIdx];

    // Tithi at Sunrise + End Time
    const tithiIndexFn = (jd) => {
      const s = instAt(jd);
      return Math.max(0, Math.min(29, Math.floor(norm360(s.moonLon - s.sunLon) / 12.0)));
    };
    const tithiIdx0 = tithiIndexFn(jdSunrise);
    const tithiAbs = tithiIdx0 + 1;
    const isShukla = tithiAbs <= 15;
    const pakshaKn = isShukla ? 'ಶುಕ್ಲ' : 'ಕೃಷ್ಣ';
    const tithiKn = tithiKnByAbs(tithiAbs);
    const jdTithiEnd = findBoundaryJd(jdSunrise, 1, 1.5, 1.0, tithiIndexFn);
    const tithiEndLocalHours = (jdTithiEnd - jd0hLocalUt) * 24.0;
    const tithiEndLabelKn = formatKannadaClockWithPrefix(tithiEndLocalHours);
    const tithiEndLabel = formatLocalizedClockWithPrefix(tithiEndLocalHours, activeLang);

    // Nakshatra at Sunrise + End Time + Varjyam/Amrita
    const nakSpan = 360.0 / 27.0;
    const nakIndexFn = (jd) => Math.max(0, Math.min(26, Math.floor(norm360(moonAt(jd)) / nakSpan)));
    const nakIdx0 = nakIndexFn(jdSunrise);
    const nakshatraKn = NAKSHATRAS_KN[nakIdx0];
    const jdNakStart = findBoundaryJd(jdSunrise, -1, 1.5, 1.0, nakIndexFn);
    const jdNakEnd = findBoundaryJd(jdSunrise, 1, 1.5, 1.0, nakIndexFn);
    const nakEndLocalHours = (jdNakEnd - jd0hLocalUt) * 24.0;
    const nakshatraEndLabelKn = formatKannadaClockWithPrefix(nakEndLocalHours);
    const nakshatraEndLabel = formatLocalizedClockWithPrefix(nakEndLocalHours, activeLang);

    // Active Tithi & Nakshatra evaluated at exact local Moonrise instant using the SELECTED engine
    let moonriseTithi = null;
    let moonriseNakshatra = null;
    if (lunarTimes && lunarTimes.moonriseJd !== null) {
      const mrInst = instAt(lunarTimes.moonriseJd);
      const mrTithiAbs = Math.max(1, Math.min(30, Math.floor(norm360(mrInst.moonLon - mrInst.sunLon) / 12.0) + 1));
      const mrNakIdx = Math.max(0, Math.min(26, Math.floor(norm360(mrInst.moonLon) / nakSpan)));
      const mrPaksha = mrTithiAbs <= 15 ? (JI ? JI.paksha(true, activeLang) : 'ಶುಕ್ಲ') : (JI ? JI.paksha(false, activeLang) : 'ಕೃಷ್ಣ');
      const mrTithiName = JI && JI.tithiByAbs ? JI.tithiByAbs(mrTithiAbs, activeLang) : tithiKnByAbs(mrTithiAbs);
      moonriseTithi = `${mrPaksha} ${mrTithiName}`;
      moonriseNakshatra = JI ? JI.nakshatra(mrNakIdx, activeLang)[0] : NAKSHATRAS_KN[mrNakIdx];
    }

    // Yoga at Sunrise + Ghati-Vighati remaining
    const yogaIndexFn = (jd) => {
      const s = instAt(jd);
      return Math.max(0, Math.min(26, Math.floor(norm360(s.sunLon + s.moonLon) / nakSpan)));
    };
    const yogaIdx0 = yogaIndexFn(jdSunrise);
    const yogaKn = YOGAS_KN[yogaIdx0];
    const jdYogaEnd = findBoundaryJd(jdSunrise, 1, 1.5, 1.0, yogaIndexFn);
    const yogaRemHours = Math.max(0, (jdYogaEnd - jdSunrise) * 24.0);
    const yogaGv = formatGhatiVighati(yogaRemHours);

    // Karana at Sunrise + Ghati-Vighati remaining
    const karanaIndexFn = (jd) => {
      const s = instAt(jd);
      return Math.max(0, Math.min(59, Math.floor(norm360(s.moonLon - s.sunLon) / 6.0)));
    };
    const karanaIdx0 = karanaIndexFn(jdSunrise);
    const karanaKn = karanaKnByHalf(karanaIdx0 + 1);
    const jdKaranaEnd = findBoundaryJd(jdSunrise, 1, 1.0, 0.5, karanaIndexFn);
    const karanaRemHours = Math.max(0, (jdKaranaEnd - jdSunrise) * 24.0);
    const karanaGv = formatGhatiVighati(karanaRemHours);

    // Varjyam & Amrita Kala in Ghati-Vighati from Sunrise
    const nakDurDays = Math.max(0.5, jdNakEnd - jdNakStart);
    const nextNakIdx0 = (nakIdx0 + 1) % 27;
    const jdNextNakEnd = findBoundaryJd(jdNakEnd + 0.002, 1, 1.5, 1.0, nakIndexFn);
    const nextNakDurDays = Math.max(0.5, jdNextNakEnd - jdNakEnd);

    const resolveGhatiOffsetHours = (table) => {
      const currStartJd = jdNakStart + nakDurDays * (table[nakIdx0] / 60.0);
      if (currStartJd >= jdSunrise) {
        return (currStartJd - jdSunrise) * 24.0;
      }
      const nextStartJd = jdNakEnd + nextNakDurDays * (table[nextNakIdx0] / 60.0);
      return Math.max(0, (nextStartJd - jdSunrise) * 24.0);
    };

    const vishamGv = formatGhatiVighati(resolveGhatiOffsetHours(VARJYAM_START_GHATI));
    const amritaGv = formatGhatiVighati(resolveGhatiOffsetHours(AMRITA_START_GHATI));

    // Lagna Shesha at Sunrise in Ghati-Vighati (uses standard horizon snapshot for ascendant)
    const lagnaSignIndexFn = (jd) => {
      const ch = E.computePlacidusChart(E.computePlanetarySnapshot(jd, ayan), loc.latitude, loc.longitude);
      const offset = (engineId === 'siddhanta') ? (sunriseInst.ayanamsha - ch.snapshot.ayanamshaDeg) : 0;
      return Math.max(0, Math.min(11, Math.floor(norm360(ch.ascendantSidereal - offset) / 30.0)));
    };
    const jdLagnaEnd = findBoundaryJd(jdSunrise, 1, 0.25, 0.25, lagnaSignIndexFn);
    const lagnaSheshaHours = Math.max(0, (jdLagnaEnd - jdSunrise) * 24.0);
    const lagnaSheshaGv = formatGhatiVighati(lagnaSheshaHours);

    // 3-Tier Festival & Anadhyayana Banner Evaluation
    const banners = (FE && engine)
      ? FE.evaluateDay(dateIso, engine, loc, ayan, { lang: activeLang, janmashtamiTradition })
      : { tier1: [], tier2: [], tier3: [], anadhyayana: null, all: [] };
    const bannerSummaryText = (FE && banners)
      ? FE.buildBannerSummaryText(banners, lunarTimes, activeLang)
      : '';

    const moonriseRelevant = banners.all.some((b) =>
      b.id === 'sankashtahara' || b.id === 'angaraka_sankashtahara' || b.id === 'janmashtami'
    );
    const moonriseShortLine = moonriseRelevant && lunarTimes && lunarTimes.moonriseLocalHours !== null
      ? (activeLang === 'kn' ? `ಚಂದ್ರೋದಯ (*${moonriseLabel}*) · _ಸ್ಥಳೀಯ ದೃಶ್ಯ ಸಮಯ_` : `Moonrise (*${moonriseLabel}*) · _Local sighting time_`)
      : null;

    // Localized names via centralized ArunodayaJyotishaI18n (zero English leaks in Indic modes)
    const samvatsara = JI && JI.samvatsara ? JI.samvatsara(samvIdx, activeLang) : samvatsaraKn;
    const ayana = JI ? JI.ayana(isUttarayana, false, activeLang) : ayanaKn;
    const ritu = JI ? (JI.RITUS[activeLang] || JI.RITUS.en)[rituIdx] : rituKn;
    const masaAmanta = JI ? (JI.MASAS[activeLang] || JI.MASAS.en)[amantaMasaIdx] : MASAS_KN[amantaMasaIdx];
    const masa = monthSystem === 'sauramana' ? (solarMonthArr[sunSignIdx] || masaAmanta) : masaAmanta;
    const paksha = JI ? JI.paksha(isShukla, activeLang) : pakshaKn;
    const tithi = JI && JI.tithiByAbs ? JI.tithiByAbs(tithiAbs, activeLang) : tithiKn;
    const nakshatra = JI ? JI.nakshatra(nakIdx0, activeLang)[0] : nakshatraKn;
    const yoga = JI ? JI.yoga(yogaIdx0, activeLang) : yogaKn;
    const karana = JI && JI.karanaByHalf ? JI.karanaByHalf(karanaIdx0 + 1, activeLang) : karanaKn;

    const payload = {
      lang: activeLang,
      dateIso,
      locationName: loc.name || 'Bengaluru',
      engineId,
      engineLabel,
      engineLabelEn,
      engineVerified: true,
      engineNotice: null,
      monthSystem,
      janmashtamiTradition,
      sunLon: sunSid,
      moonLon: moonSid,
      ayanamshaDeg: sunriseInst.ayanamsha,
      sunriseHours: sunrise,
      sunsetHours: sunset,
      sunriseLabel: formatHours12Hyphen(sunrise),
      sunsetLabel: formatHours12Hyphen(sunset),
      lunarTimes,
      moonriseLabel,
      moonsetLabel,
      nextMoonriseLabel,
      moonriseTithi,
      moonriseNakshatra,
      moonriseShortLine,
      gataShali,
      vartamanaShali,
      gataKali,
      vartamanaKali,
      samvatsara,
      ayana,
      ritu,
      masa,
      masaAmanta,
      masaSolar: solarMonthArr[sunSignIdx],
      paksha,
      tithi,
      vara,
      nakshatra,
      yoga,
      karana,
      samvatsaraKn,
      ayanaKn,
      rituKn,
      masaKn,
      pakshaKn,
      tithiKn,
      tithiEndLabel: activeLang === 'kn' ? tithiEndLabelKn : tithiEndLabel,
      tithiEndLabelKn,
      varaKn,
      nakshatraKn,
      nakshatraEndLabel: activeLang === 'kn' ? nakshatraEndLabelKn : nakshatraEndLabel,
      nakshatraEndLabelKn,
      yogaKn,
      yogaGv,
      karanaKn,
      karanaGv,
      vishamGv,
      amritaGv,
      lagnaSheshaGv,
      dinamanaHours: kalas.dinamanaHours,
      segmentHours: kalas.segmentHours,
      rahu: kalas.rahu,
      yamaganda: kalas.yamaganda,
      gulika: kalas.gulika,
      abhijit: kalas.abhijit,
      durmuhurthas: kalas.durmuhurthas,
      banners,
      bannerSummaryText
    };

    payload.sankalpaCompact = JI && JI.buildSankalpaCompact
      ? JI.buildSankalpaCompact(payload, activeLang)
      : `${samvatsara} nama samvatsare, ${ayana} ayane, ${ritu} ritau, ${masa} mase, ${paksha} pakshe, ${tithi} tithau, ${vara} vasare, ${nakshatra} nakshatre, ${yoga} yoge, ${karana} karane`;
    payload.sankalpaFull = JI && JI.buildSankalpaFull
      ? JI.buildSankalpaFull(payload, activeLang)
      : payload.sankalpaCompact;
    payload.text = buildWhatsAppText(payload, activeLang);
    return payload;
  }

  root.ArunodayaDailyPanchanga = {
    generate,
    computeKalaWindows,
    formatHours12Hyphen,
    formatKannadaClockWithPrefix,
    formatLocalizedClockWithPrefix,
    kannadaTimePrefix,
    formatGhatiVighati,
    buildWhatsAppText
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
