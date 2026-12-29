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

  function computeKalaWindows(sunriseHours, sunsetHours, weekday0Sun) {
    const dow = ((weekday0Sun % 7) + 7) % 7;
    const dinamana = Math.max(0, sunsetHours - sunriseHours);
    const segment = dinamana / 8.0;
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
    return {
      dinamanaHours: dinamana,
      segmentHours: segment,
      rahu: windowFor(RAHU_SEGMENT[dow]),
      yamaganda: windowFor(YAMAGANDA_SEGMENT[dow]),
      gulika: windowFor(GULIKA_SEGMENT[dow])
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

  function buildWhatsAppText(p) {
    return [
      '🔯ಶ್ರೀಮಾತಾ🔯',
      '🕉 ಶ್ರೀ ಶುಭಮಸ್ತು 🕉',
      '_ಮಂಗಳಂದಿಶತುಮೇ ವಿನಾಯಕೋ_ ',
      '_ಮಂಗಳಂದಿಶತುಮೇ ಸರಸ್ವತೀ |_',
      '_ಮಂಗಳಂದಿಶತುಮೇ ಮಹೇಶ್ವರೋ_ ',
      '_ಮಂಗಳಂದಿಶತುಮೇ ಮಹೇಶ್ವರೀ ||_',
      '',
      '_ತಿಥಿವಾರಂ ಚ ನಕ್ಷತ್ರಂ_',
      '_ಯೋಗಂ ಚ  ಕರಣಂ ತಥಾ_|',
      '_ಏತತ್ಪಂಚ ಶುಭಂ ಚೈವ_',
      '_ಪಂಚಾಂಗಂ ಶುದ್ಧಿ ಮದ್ಭವೇತ್_||',
      '',
      `_${p.locationName}_`,
      `ಸೂ-ಉ (*${p.sunriseLabel}*)`,
      `ಸೂ-ಅ (*${p.sunsetLabel}*)`,
      '',
      `ಶ್ರೀ ಮನ್ನೃಪ ಶಾಲಿವಾಹನ ಶಕವರ್ಷ ಗತಶಾಲಿ (${p.gataShali}) ವರ್ತಮಾನಶಾಲಿ (${p.vartamanaShali}) ಗತಕಲಿ (${p.gataKali}) ವರ್ತಮಾನಕಲಿ (${p.vartamanaKali}) ಸ್ವಸ್ತಿ ಶ್ರೀಮತು ಶ್ರೀ ${p.samvatsaraKn} ನಾಮ ಸಂವತ್ಸರ ${p.ayanaKn} ${p.rituKn} ಋತು ${p.masaKn} ಮಾಸ ${p.pakshaKn} ಪಕ್ಷ *${p.tithiKn} (${p.tithiEndLabel})* *${p.varaKn}* *${p.nakshatraKn} (${p.nakshatraEndLabel})* *${p.yogaKn} (${p.yogaGv})* *${p.karanaKn} (${p.karanaGv})* *ವಿಷಂ (${p.vishamGv})* *ಅಮೃ (${p.amritaGv})* *ಲ, ಶಿ (${p.lagnaSheshaGv})*`,
      '',
      '_ತಿಥೇಶ್ಚಶ್ರಿಯಮಾಪ್ನೋತಿ ವಾರಾದಾಯುಷ್ಯವರ್ಧನಂ | ನಕ್ಷತ್ರಾಧ್ಧರತೇಪಾಪಂ ಯೋಗಾದ್ರೋಗನಿವಾರಣಂ | ಕರಣಾತ್ಕಾರ್ಯಸಿದ್ಧಿಶ್ಚ ಪಂಚಾಂಗ ಫಲಮುತ್ತಮಂ || ಏತೇಷಾಂ ಶ್ರವಣಾನ್ನಿತ್ಯಂ ಗಂಗಾಸ್ನಾನಫಲಂ ಲಭೇತ್ ||_ ',
      '',
      `_ರಾಹುಕಾಲ *${p.rahu.startLabel} - ${p.rahu.endLabel}*,_`,
      `_ಯಮಗಂಡಕಾಲ *${p.yamaganda.startLabel} - ${p.yamaganda.endLabel}*,_  `,
      `_ಗುಳಿಕಕಾಲ *${p.gulika.startLabel} - ${p.gulika.endLabel}*,_`,
      '',
      '_ಸರ್ವಾಬಾಧಾ ವಿನಿರ್ಮುಕ್ತೋ ಧನಧಾನ್ಯ ಸಮನ್ವಿತಃ |_ _ಮನುಷ್ಯೋಮತ್ಪ್ರಸಾದೇನ ಭವಿಷ್ಯತಿ ನ ಸಂಶಯಃ ||_',
      '',
      '_|| ಕಲ್ಯಾಣಮಸ್ತು ||_'
    ].join('\n');
  }

  function generate(date, location, ayanamshaId) {
    const loc = location || E.LOCATION_PRESETS[0];
    const ayan = ayanamshaId || 'LAHIRI';
    const d = (date && typeof date.year === 'number')
      ? E.CivilDate.fromIso(date.formatIso ? date.formatIso() : `${date.year}-${pad2(date.month)}-${pad2(date.day)}`)
      : E.CivilDate.today(loc.tzOffsetHours || 5.5);

    const { sunrise, sunset } = E.computeSunriseSunsetLocalHours(d, loc);
    const jd0hLocalUt = E.julianDay(d.year, d.month, d.day, -loc.tzOffsetHours);
    const jdSunrise = jd0hLocalUt + sunrise / 24.0;

    const snapAt = (jd) => E.computePlanetarySnapshot(jd, ayan);
    const sunAt = (jd) => snapAt(jd).siderealLongitudes.SUN;
    const moonAt = (jd) => snapAt(jd).siderealLongitudes.MOON;

    const sunriseSnap = snapAt(jdSunrise);
    const sunSid = sunriseSnap.siderealLongitudes.SUN;
    const moonSid = sunriseSnap.siderealLongitudes.MOON;
    const sunSignIdx = Math.max(0, Math.min(11, Math.floor(norm360(sunSid) / 30)));

    // Find exact Amanta Masa & Ugadi boundary using the most recent New Moon (Amavasya end)
    const moonSunDiff = norm360(moonSid - sunSid);
    const daysSinceAmavasya = moonSunDiff / 12.190749;
    const approxNewMoonJd = jdSunrise - daysSinceAmavasya;
    const newMoonSunSign = Math.max(0, Math.min(11, Math.floor(norm360(sunAt(approxNewMoonJd)) / 30)));
    const masaIdx = (newMoonSunSign + 1) % 12; // New Moon in Meena (11) -> Chaitra (0)
    const rituIdx = Math.floor(masaIdx / 2);

    // Exact Ugadi-adjusted Shalivahana Shaka year
    let gataShali;
    if (d.month <= 2) {
      gataShali = d.year - 79;
    } else if (d.month >= 5) {
      gataShali = d.year - 78;
    } else {
      // In March or April: Ugadi has started if the lunar month is Chaitra (0) or Vaishakha (1)
      gataShali = (masaIdx === 0 || masaIdx === 1) ? d.year - 78 : d.year - 79;
    }
    const vartamanaShali = gataShali + 1;
    const gataKali = gataShali + 3179;
    const vartamanaKali = gataKali + 1;

    const samvIdx = ((gataShali + 11) % 60 + 60) % 60;
    const samvatsaraKn = SAMVATSARAS_KN[samvIdx];
    const isUttarayana = sunSignIdx >= 9 || sunSignIdx <= 2;
    const ayanaKn = isUttarayana ? 'ಉತ್ತರಾಯಣ' : 'ದಕ್ಷಿಣಾಯನ';
    const rituKn = RITUS_KN[rituIdx];
    const masaKn = MASAS_KN[masaIdx];

    // Weekday (0=Sun..6=Sat)
    const dow = d.dayOfWeek();
    const varaKn = VARAS_KN[dow];

    // Tithi at Sunrise + End Time
    const tithiIndexFn = (jd) => {
      const s = snapAt(jd);
      return Math.max(0, Math.min(29, Math.floor(norm360(s.siderealLongitudes.MOON - s.siderealLongitudes.SUN) / 12.0)));
    };
    const tithiIdx0 = tithiIndexFn(jdSunrise);
    const tithiAbs = tithiIdx0 + 1;
    const isShukla = tithiAbs <= 15;
    const pakshaKn = isShukla ? 'ಶುಕ್ಲ' : 'ಕೃಷ್ಣ';
    const tithiKn = tithiKnByAbs(tithiAbs);
    const jdTithiEnd = findBoundaryJd(jdSunrise, 1, 1.5, 1.0, tithiIndexFn);
    const tithiEndLocalHours = (jdTithiEnd - jd0hLocalUt) * 24.0;
    const tithiEndLabel = formatKannadaClockWithPrefix(tithiEndLocalHours);

    // Nakshatra at Sunrise + End Time + Varjyam/Amrita
    const nakSpan = 360.0 / 27.0;
    const nakIndexFn = (jd) => Math.max(0, Math.min(26, Math.floor(norm360(moonAt(jd)) / nakSpan)));
    const nakIdx0 = nakIndexFn(jdSunrise);
    const nakshatraKn = NAKSHATRAS_KN[nakIdx0];
    const jdNakStart = findBoundaryJd(jdSunrise, -1, 1.5, 1.0, nakIndexFn);
    const jdNakEnd = findBoundaryJd(jdSunrise, 1, 1.5, 1.0, nakIndexFn);
    const nakEndLocalHours = (jdNakEnd - jd0hLocalUt) * 24.0;
    const nakshatraEndLabel = formatKannadaClockWithPrefix(nakEndLocalHours);

    // Yoga at Sunrise + Ghati-Vighati remaining
    const yogaIndexFn = (jd) => {
      const s = snapAt(jd);
      return Math.max(0, Math.min(26, Math.floor(norm360(s.siderealLongitudes.SUN + s.siderealLongitudes.MOON) / nakSpan)));
    };
    const yogaIdx0 = yogaIndexFn(jdSunrise);
    const yogaKn = YOGAS_KN[yogaIdx0];
    const jdYogaEnd = findBoundaryJd(jdSunrise, 1, 1.5, 1.0, yogaIndexFn);
    const yogaRemHours = Math.max(0, (jdYogaEnd - jdSunrise) * 24.0);
    const yogaGv = formatGhatiVighati(yogaRemHours);

    // Karana at Sunrise + Ghati-Vighati remaining
    const karanaIndexFn = (jd) => {
      const s = snapAt(jd);
      return Math.max(0, Math.min(59, Math.floor(norm360(s.siderealLongitudes.MOON - s.siderealLongitudes.SUN) / 6.0)));
    };
    const karanaIdx0 = karanaIndexFn(jdSunrise);
    const karanaKn = karanaKnByHalf(karanaIdx0 + 1);
    const jdKaranaEnd = findBoundaryJd(jdSunrise, 1, 1.0, 0.5, karanaIndexFn);
    const karanaRemHours = Math.max(0, (jdKaranaEnd - jdSunrise) * 24.0);
    const karanaGv = formatGhatiVighati(karanaRemHours);

    // Varjyam (ವಿಷಂ) & Amrita Kala (ಅಮೃ) in Ghati-Vighati from Sunrise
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

    // Lagna Shesha (ಲ, ಶಿ) at Sunrise in Ghati-Vighati
    const lagnaSignIndexFn = (jd) => {
      const ch = E.computePlacidusChart(snapAt(jd), loc.latitude, loc.longitude);
      return Math.max(0, Math.min(11, Math.floor(norm360(ch.ascendantSidereal) / 30.0)));
    };
    const jdLagnaEnd = findBoundaryJd(jdSunrise, 1, 0.25, 0.25, lagnaSignIndexFn);
    const lagnaSheshaHours = Math.max(0, (jdLagnaEnd - jdSunrise) * 24.0);
    const lagnaSheshaGv = formatGhatiVighati(lagnaSheshaHours);

    // Exact Sooryodaya-based Rahu, Yamaganda, Gulika Kala (Dinamana / 8)
    const kalas = computeKalaWindows(sunrise, sunset, dow);

    const payload = {
      dateIso: d.formatIso(),
      locationName: loc.name || 'Bengaluru',
      sunriseHours: sunrise,
      sunsetHours: sunset,
      sunriseLabel: formatHours12Hyphen(sunrise),
      sunsetLabel: formatHours12Hyphen(sunset),
      gataShali,
      vartamanaShali,
      gataKali,
      vartamanaKali,
      samvatsaraKn,
      ayanaKn,
      rituKn,
      masaKn,
      pakshaKn,
      tithiKn,
      tithiEndLabel,
      varaKn,
      nakshatraKn,
      nakshatraEndLabel,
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
      gulika: kalas.gulika
    };

    payload.text = buildWhatsAppText(payload);
    return payload;
  }

  root.ArunodayaDailyPanchanga = {
    generate,
    computeKalaWindows,
    formatHours12Hyphen,
    formatKannadaClockWithPrefix,
    kannadaTimePrefix,
    formatGhatiVighati,
    buildWhatsAppText
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
