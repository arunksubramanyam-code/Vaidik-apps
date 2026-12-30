/**
 * Traditional Kannada Matchmaking Janma Patrika (Single-Page A4 Portrait, 210mm x 297mm)
 * Exact 1:1 port of JanmaPatrikaEngine.kt + high-DPI HarfBuzz HTML/CSS/SVG preview & print-to-PDF.
 * Renders using bundled local Noto Serif Kannada & Noto Serif Devanagari so all Kannada ligatures
 * (ottaksharas), ornamental borders, Om sunburst emblem, and South Indian chart grids print crisply offline.
 */
(function (root) {
  'use strict';

  const E = root.VivahaEphemeris;
  const V = root.VivahaVedic;
  const S = root.ArunodayaSuite;
  const JI = root.ArunodayaJyotishaI18n;
  const { normalize360, julianDay, CivilDate } = E;

  function esc(val) {
    return String(val == null ? '' : val)
      .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
  }

  function pad2(n) {
    return String(Math.floor(n)).padStart(2, '0');
  }

  const CHILD_GENDERS = {
    MALE: { id: 'MALE', label: 'Male / Boy', kannadaPrefix: 'ಕುಮಾರ', fallbackLabel: 'ಪುತ್ರರತ್ನ' },
    FEMALE: { id: 'FEMALE', label: 'Female / Girl', kannadaPrefix: 'ಕುಮಾರಿ', fallbackLabel: 'ಪುತ್ರಿರತ್ನ' },
    UNSPECIFIED: { id: 'UNSPECIFIED', label: 'Not Specified', kannadaPrefix: '', fallbackLabel: 'ಶಿಶು' }
  };

  function gvFromHours(hours) {
    const roundedVighatis = Math.round(Math.max(0, hours) * 150.0);
    const vighati = roundedVighatis % 60;
    const ghati = Math.floor(roundedVighatis / 60) % 60;
    return {
      ghati,
      vighati,
      ghatiStr: pad2(ghati),
      vighatiStr: pad2(vighati),
      formatted: `${pad2(ghati)}-${pad2(vighati)}`
    };
  }

  const RETRO_PLANETS = new Set(['MARS', 'MERCURY', 'JUPITER', 'VENUS', 'SATURN']);

  function isPlanetRetrograde(planetId, lonBefore, lonAfter) {
    if (!RETRO_PLANETS.has(planetId)) return false;
    const signedDiff = ((((lonAfter - lonBefore + 540.0) % 360.0) + 360.0) % 360.0) - 180.0;
    return signedDiff < 0;
  }

  function isPlanetCombust(planetId, planetLon, sunLon, isRetro) {
    const sep = E.angularSeparation(planetLon, sunLon);
    switch (planetId) {
      case 'MOON': return sep <= 12.0;
      case 'MARS': return sep <= 17.0;
      case 'MERCURY': return sep <= (isRetro ? 12.0 : 14.0);
      case 'JUPITER': return sep <= 11.0;
      case 'VENUS': return sep <= (isRetro ? 8.0 : 10.0);
      case 'SATURN': return sep <= 15.0;
      default: return false;
    }
  }

  function formatMarkerHtml(isRetro, isCombust, lang) {
    if (!isRetro && !isCombust) return '';
    const m = JI ? JI.markers(lang) : (lang === 'en' ? { r: 'r', c: 'c' } : { r: 'ವ', c: 'ಅ' });
    if (isRetro && isCombust) {
      return `<span class="jp-status-tag">(<span class="jp-retro">${m.r}</span>,<span class="jp-combust">${m.c}</span>)</span>`;
    }
    if (isRetro) return `<span class="jp-status-tag jp-retro">(${m.r})</span>`;
    return `<span class="jp-status-tag jp-combust">(${m.c})</span>`;
  }

  function dashaYmdFromYears(decimalYears) {
    const safe = Math.max(0, decimalYears);
    let y = Math.floor(safe);
    const remMonths = (safe - y) * 12.0;
    let m = Math.floor(remMonths);
    let d = Math.round((remMonths - m) * 30.0);
    if (d >= 30) { d -= 30; m += 1; }
    if (m >= 12) { m -= 12; y += 1; }
    return { years: y, months: m, days: d, formatted: `${y} ವ. ${m} ಮಾ. ${d} ದಿ.` };
  }

  const RASHIS_KN = [
    'ಮೇಷ', 'ವೃಷಭ', 'ಮಿಥುನ', 'ಕರ್ಕಾಟಕ', 'ಸಿಂಹ', 'ಕನ್ಯಾ',
    'ತುಲಾ', 'ವೃಶ್ಚಿಕ', 'ಧನು', 'ಮಕರ', 'ಕುಂಭ', 'ಮೀನ'
  ];

  const NAKSHATRA_KN = [
    ['ಅಶ್ವಿನಿ', 'ಅಶ್ವಿ'], ['ಭರಣಿ', 'ಭರ'], ['ಕೃತ್ತಿಕಾ', 'ಕೃತ್ತಿ'],
    ['ರೋಹಿಣಿ', 'ರೋಹಿ'], ['ಮೃಗಶಿರಾ', 'ಮೃಗ'], ['ಆರ್ದ್ರಾ', 'ಆರ್ದ್ರಾ'],
    ['ಪುನರ್ವಸು', 'ಪುನ'], ['ಪುಷ್ಯ', 'ಪುಷ್ಯ'], ['ಆಶ್ಲೇಷಾ', 'ಆಶ್ಲೇ'],
    ['ಮಘಾ', 'ಮಘಾ'], ['ಪೂರ್ವ ಫಲ್ಗುಣಿ', 'ಪೂ.ಫ'], ['ಉತ್ತರ ಫಲ್ಗುಣಿ', 'ಉ.ಫ'],
    ['ಹಸ್ತಾ', 'ಹಸ್ತಾ'], ['ಚಿತ್ರಾ', 'ಚಿತ್ರಾ'], ['ಸ್ವಾತಿ', 'ಸ್ವಾತಿ'],
    ['ವಿಶಾಖಾ', 'ವಿಶಾ'], ['ಅನುರಾಧಾ', 'ಅನು'], ['ಜ್ಯೇಷ್ಠಾ', 'ಜ್ಯೇಷ್ಠಾ'],
    ['ಮೂಲಾ', 'ಮೂಲಾ'], ['ಪೂರ್ವಾಷಾಢಾ', 'ಪೂ.ಷಾ'], ['ಉತ್ತರಾಷಾಢಾ', 'ಉ.ಷಾ'],
    ['ಶ್ರವಣ', 'ಶ್ರವ'], ['ಧನಿಷ್ಠಾ', 'ಧನಿ'], ['ಶತಭಿಷಾ', 'ಶತ'],
    ['ಪೂರ್ವ ಭಾದ್ರಪದ', 'ಪೂ.ಭಾ'], ['ಉತ್ತರ ಭಾದ್ರಪದ', 'ಉ.ಭಾ'], ['ರೇವತಿ', 'ರೇವ']
  ];

  const TITHIS_KN = [
    'ಪ್ರತಿಪದ', 'ದ್ವಿತೀಯಾ', 'ತೃತೀಯಾ', 'ಚತುರ್ಥೀ', 'ಪಂಚಮೀ',
    'ಷಷ್ಠೀ', 'ಸಪ್ತಮೀ', 'ಅಷ್ಟಮೀ', 'ನವಮೀ', 'ದಶಮೀ',
    'ಏಕಾದಶೀ', 'ದ್ವಾದಶೀ', 'ತ್ರಯೋದಶೀ', 'ಚತುರ್ದಶೀ', 'ಪೂರ್ಣಿಮಾ'
  ];

  const VARAS_KN = ['ಭಾನು', 'ಸೋಮ', 'ಮಂಗಳ', 'ಬುಧ', 'ಗುರು', 'ಶುಕ್ರ', 'ಶನಿ'];

  const PLANET_META_KN = [
    ['SUN', 'ರವಿ', 'ರ'],
    ['MOON', 'ಚಂದ್ರ', 'ಚಂ'],
    ['MARS', 'ಕುಜ', 'ಕು'],
    ['MERCURY', 'ಬುಧ', 'ಬು'],
    ['JUPITER', 'ಗುರು', 'ಗು'],
    ['VENUS', 'ಶುಕ್ರ', 'ಶು'],
    ['SATURN', 'ಶನಿ', 'ಶ'],
    ['RAHU', 'ರಾಹು', 'ರಾ'],
    ['KETU', 'ಕೇತು', 'ಕೇ']
  ];

  const PLANET_FULL_KN = {
    SUN: 'ಸೂರ್ಯ', MOON: 'ಚಂದ್ರ', MARS: 'ಕುಜ', MERCURY: 'ಬುಧ',
    JUPITER: 'ಗುರು', VENUS: 'ಶುಕ್ರ', SATURN: 'ಶನಿ', RAHU: 'ರಾಹು', KETU: 'ಕೇತು'
  };

  const VIMSHOTTARI_ORDER = ['KETU', 'VENUS', 'SUN', 'MOON', 'MARS', 'RAHU', 'JUPITER', 'SATURN', 'MERCURY'];
  const VIMSHOTTARI_YEARS = {
    KETU: 7, VENUS: 20, SUN: 6, MOON: 10, MARS: 7, RAHU: 18, JUPITER: 16, SATURN: 19, MERCURY: 17
  };

  function tithiKnName(tithi) {
    if (tithi.absoluteNumber === 15) return 'ಪೂರ್ಣಿಮಾ';
    if (tithi.absoluteNumber === 30) return 'ಅಮಾವಾಸ್ಯೆ';
    return TITHIS_KN[Math.max(0, Math.min(14, tithi.pakshaNumber - 1))];
  }

  function computeHoraKn(lon) {
    const norm = normalize360(lon);
    const signIdx = Math.max(0, Math.min(11, Math.floor(norm / 30)));
    const degInSign = norm % 30;
    const isOdd = signIdx % 2 === 0;
    const isSunHora = isOdd ? degInSign < 15 : degInSign >= 15;
    return isSunHora ? 'ಸೂರ್ಯ' : 'ಚಂದ್ರ';
  }

  function computeDrekkanaKn(lon) {
    const norm = normalize360(lon);
    const signIdx = Math.max(0, Math.min(11, Math.floor(norm / 30)));
    const part = Math.max(0, Math.min(2, Math.floor((norm % 30) / 10)));
    return RASHIS_KN[(signIdx + part * 4) % 12];
  }

  function computeDwadashamshaKn(lon) {
    const norm = normalize360(lon);
    const signIdx = Math.max(0, Math.min(11, Math.floor(norm / 30)));
    const part = Math.max(0, Math.min(11, Math.floor((norm % 30) / 2.5)));
    return RASHIS_KN[(signIdx + part) % 12];
  }

  function computeTrimshamshaKn(lon) {
    const norm = normalize360(lon);
    const signIdx = Math.max(0, Math.min(11, Math.floor(norm / 30)));
    const deg = norm % 30;
    const isOdd = signIdx % 2 === 0;
    let lord;
    if (isOdd) {
      if (deg < 5) lord = 'MARS';
      else if (deg < 10) lord = 'SATURN';
      else if (deg < 18) lord = 'JUPITER';
      else if (deg < 25) lord = 'MERCURY';
      else lord = 'VENUS';
    } else {
      if (deg < 5) lord = 'VENUS';
      else if (deg < 12) lord = 'MERCURY';
      else if (deg < 20) lord = 'JUPITER';
      else if (deg < 25) lord = 'SATURN';
      else lord = 'MARS';
    }
    return PLANET_FULL_KN[lord];
  }

  function computeTrimshamshaLord(lon) {
    const norm = normalize360(lon);
    const signIdx = Math.max(0, Math.min(11, Math.floor(norm / 30)));
    const deg = norm % 30;
    const isOdd = signIdx % 2 === 0;
    if (isOdd) {
      if (deg < 5) return 'MARS';
      if (deg < 10) return 'SATURN';
      if (deg < 18) return 'JUPITER';
      if (deg < 25) return 'MERCURY';
      return 'VENUS';
    }
    if (deg < 5) return 'VENUS';
    if (deg < 12) return 'MERCURY';
    if (deg < 20) return 'JUPITER';
    if (deg < 25) return 'SATURN';
    return 'MARS';
  }

  function computeHoraIsSun(lon) {
    const norm = normalize360(lon);
    const signIdx = Math.max(0, Math.min(11, Math.floor(norm / 30)));
    const degInSign = norm % 30;
    const isOdd = signIdx % 2 === 0;
    return isOdd ? degInSign < 15 : degInSign >= 15;
  }

  function computeDrekkanaIdx(lon) {
    const norm = normalize360(lon);
    const signIdx = Math.max(0, Math.min(11, Math.floor(norm / 30)));
    const part = Math.max(0, Math.min(2, Math.floor((norm % 30) / 10)));
    return (signIdx + part * 4) % 12;
  }

  function computeDwadashamshaIdx(lon) {
    const norm = normalize360(lon);
    const signIdx = Math.max(0, Math.min(11, Math.floor(norm / 30)));
    const part = Math.max(0, Math.min(11, Math.floor((norm % 30) / 2.5)));
    return (signIdx + part) % 12;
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
          const matches = indexFn(mid) === target;
          if (direction > 0) {
            if (matches) lo = mid; else hi = mid;
          } else {
            if (matches) hi = mid; else lo = mid;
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

  function generate(params) {
    const name = String(params.name || '').trim();
    const fatherName = String(params.fatherName || '').trim();
    const motherName = String(params.motherName || '').trim();
    const gotra = String(params.gotra || '').trim();
    const astrologerName = String(params.astrologerName || '').trim();
    const astrologerTitle = String(params.astrologerTitle || '').trim();
    const astrologerContact = String(params.astrologerContact || '').trim();
    const gender = CHILD_GENDERS[params.genderId] || CHILD_GENDERS.UNSPECIFIED;
    const birthDate = params.birthDateIso ? CivilDate.fromIso(params.birthDateIso) : CivilDate.today(5.5);
    const timeParts = String(params.birthTime || '06:30').split(':');
    const birthHour = Math.max(0, Math.min(23, Number(timeParts[0]) || 0));
    const birthMinute = Math.max(0, Math.min(59, Number(timeParts[1]) || 0));
    const birthPlace = params.birthPlace || E.LOCATION_PRESETS[0];
    const ayanamshaId = params.ayanamshaId || 'LAHIRI';
    const masaSystem = params.masaSystem || 'AMANTA';
    const lang = JI ? JI.normLang(params.lang || 'kn') : (params.lang || 'kn');

    const localBirthHours = birthHour + birthMinute / 60.0;
    const jdBirthUt = julianDay(birthDate.year, birthDate.month, birthDate.day, localBirthHours - birthPlace.tzOffsetHours);

    const sunSetRise = E.computeSunriseSunsetLocalHours(birthDate, birthPlace);
    const isBeforeSunrise = localBirthHours < sunSetRise.sunrise;
    const vedicDate = isBeforeSunrise ? birthDate.plusDays(-1) : birthDate;
    const vedicSunSetRise = isBeforeSunrise ? E.computeSunriseSunsetLocalHours(vedicDate, birthPlace) : sunSetRise;
    const jdVedicSunriseUt = julianDay(
      vedicDate.year, vedicDate.month, vedicDate.day, vedicSunSetRise.sunrise - birthPlace.tzOffsetHours
    );

    const birthHoursFromSunrise = (jdBirthUt - jdVedicSunriseUt) * 24.0;
    const ahahPramanaHours = Math.max(8, Math.min(16, vedicSunSetRise.sunset - vedicSunSetRise.sunrise));

    const snap = E.computePlanetarySnapshot(jdBirthUt, ayanamshaId);
    const snapBefore = E.computePlanetarySnapshot(jdBirthUt - 0.05, ayanamshaId);
    const snapAfter = E.computePlanetarySnapshot(jdBirthUt + 0.05, ayanamshaId);
    const chart = E.computePlacidusChart(snap, birthPlace.latitude, birthPlace.longitude);
    const lagnaLon = chart.ascendantSidereal;
    const sunSid = snap.siderealLongitudes.SUN;
    const moonSid = snap.siderealLongitudes.MOON;

    const tithi = V.tithiFromLongitudes(snap.tropicalSunLon, snap.tropicalMoonLon);
    const fullPanchanga = S.buildFullPanchanga(
      vedicDate, tithi, snap.tropicalSunLon, snap.tropicalMoonLon, sunSid, moonSid, masaSystem
    );

    const tithiIdxFn = (jd) => {
      const s = E.computePlanetarySnapshot(jd, ayanamshaId);
      return Math.max(0, Math.min(29, Math.floor(normalize360(s.tropicalMoonLon - s.tropicalSunLon) / 12.0)));
    };
    const nakIdxFn = (jd) => {
      const s = E.computePlanetarySnapshot(jd, ayanamshaId);
      return Math.max(0, Math.min(26, Math.floor(normalize360(s.siderealLongitudes.MOON) / (360.0 / 27.0))));
    };
    const yogaIdxFn = (jd) => {
      const s = E.computePlanetarySnapshot(jd, ayanamshaId);
      return Math.max(0, Math.min(26, Math.floor(normalize360(s.siderealLongitudes.SUN + s.siderealLongitudes.MOON) / (360.0 / 27.0))));
    };
    const karanaIdxFn = (jd) => {
      const s = E.computePlanetarySnapshot(jd, ayanamshaId);
      return Math.max(0, Math.min(59, Math.floor(normalize360(s.tropicalMoonLon - s.tropicalSunLon) / 6.0)));
    };

    const jdTithiStart = findBoundaryJd(jdBirthUt, -1, 1.5, 2.0, tithiIdxFn);
    const jdTithiEnd = findBoundaryJd(jdBirthUt, +1, 1.5, 2.0, tithiIdxFn);
    const jdNakStart = findBoundaryJd(jdBirthUt, -1, 1.5, 2.0, nakIdxFn);
    const jdNakEnd = findBoundaryJd(jdBirthUt, +1, 1.5, 2.0, nakIdxFn);
    const jdYogaEnd = findBoundaryJd(jdBirthUt, +1, 1.5, 2.0, yogaIdxFn);
    const jdKaranaEnd = findBoundaryJd(jdBirthUt, +1, 1.0, 1.0, karanaIdxFn);

    const lagnaRashi = V.rashiFromLongitude(lagnaLon);
    const lagnaNav = V.navamshaFromLongitude(lagnaLon);
    const nakSpan = 360.0 / 27.0;
    const moonNakIdx0 = Math.max(0, Math.min(26, Math.floor(normalize360(moonSid) / nakSpan)));
    const janmaPada = V.padaFromLongitude(moonSid);
    const janmaRashi = V.rashiFromLongitude(moonSid);

    const fracElapsed = (normalize360(moonSid) % nakSpan) / nakSpan;
    const mdLord = VIMSHOTTARI_ORDER[moonNakIdx0 % 9];
    const mdTotalYears = VIMSHOTTARI_YEARS[mdLord];
    const elapsedDashaYmd = dashaYmdFromYears(mdTotalYears * fracElapsed);
    const balanceDashaYmd = dashaYmdFromYears(mdTotalYears * (1.0 - fracElapsed));

    const rashiMap = {};
    const navMap = {};
    const rashiEntries = {};
    const navEntries = {};
    for (let r = 1; r <= 12; r++) {
      rashiMap[r] = [];
      navMap[r] = [];
      rashiEntries[r] = [];
      navEntries[r] = [];
    }
    rashiMap[lagnaRashi.number].push('ಲ');
    navMap[lagnaNav.navamshaRashi.number].push('ಲ');
    rashiEntries[lagnaRashi.number].push({ symbol: 'ಲ', isRetrograde: false, isCombust: false });
    navEntries[lagnaNav.navamshaRashi.number].push({ symbol: 'ಲ', isRetrograde: false, isCombust: false });

    const planetRows = PLANET_META_KN.map(([id, knHeader, sym]) => {
      const pLon = snap.siderealLongitudes[id];
      const retro = isPlanetRetrograde(id, snapBefore.siderealLongitudes[id], snapAfter.siderealLongitudes[id]);
      const combust = isPlanetCombust(id, pLon, sunSid, retro);
      const pNakIdx0 = Math.max(0, Math.min(26, Math.floor(normalize360(pLon) / nakSpan)));
      const [pNakFull, pNakShort] = NAKSHATRA_KN[pNakIdx0];
      const pPada = V.padaFromLongitude(pLon);
      const pRashiNum = V.rashiFromLongitude(pLon).number;
      const pNavNum = V.navamshaFromLongitude(pLon).navamshaRashi.number;
      rashiMap[pRashiNum].push(sym);
      navMap[pNavNum].push(sym);
      const entry = { symbol: sym, isRetrograde: retro, isCombust: combust };
      rashiEntries[pRashiNum].push(entry);
      navEntries[pNavNum].push(entry);
      const markerKn = (retro && combust) ? '(ವ,ಅ)' : retro ? '(ವ)' : combust ? '(ಅ)' : '';
      const markerEn = (retro && combust) ? '(r,c)' : retro ? '(r)' : combust ? '(c)' : '';
      return {
        planetId: id,
        kannadaHeader: knHeader,
        chartSymbol: sym,
        nakshatraKnFull: pNakFull,
        nakshatraKnShort: pNakShort,
        pada: pPada,
        rashiNumber: pRashiNum,
        navamshaNumber: pNavNum,
        longitudeDeg: normalize360(pLon),
        isRetrograde: retro,
        isCombust: combust,
        markerKn,
        markerEn
      };
    });

    const childGenderAndNameKn = (name && gender.kannadaPrefix)
      ? `${gender.kannadaPrefix} ${name}`
      : (name || gender.fallbackLabel);

    const amPm = birthHour < 12 ? 'AM' : 'PM';
    const h12 = birthHour === 0 ? 12 : birthHour > 12 ? birthHour - 12 : birthHour;
    const dobAndTimeDisplay = `${pad2(birthDate.day)}/${pad2(birthDate.month)}/${birthDate.year}  ${pad2(h12)}:${pad2(birthMinute)} ${amPm}`;

    const ayanaDisplayKn = fullPanchanga.ayanaKn.includes('ಉತ್ತರ')
      ? 'ಉತ್ತರಾ'
      : fullPanchanga.ayanaKn.includes('ದಕ್ಷಿಣ')
        ? 'ದಕ್ಷಿಣಾ'
        : fullPanchanga.ayanaKn;

    const cleanedName = name.replace(/[^A-Za-z0-9_\- ]/g, '').replace(/\s+/g, '_') || 'Native';
    const safeBaseName = `${cleanedName}_Janma_Patrika`;

    const lagnaSymLoc = JI ? JI.lagnaSym(lang) : 'ಲ';
    const rashiEntriesLoc = {};
    const navEntriesLoc = {};
    for (let r = 1; r <= 12; r++) {
      rashiEntriesLoc[r] = [];
      navEntriesLoc[r] = [];
    }
    rashiEntriesLoc[lagnaRashi.number].push({ symbol: lagnaSymLoc, isRetrograde: false, isCombust: false });
    navEntriesLoc[lagnaNav.navamshaRashi.number].push({ symbol: lagnaSymLoc, isRetrograde: false, isCombust: false });
    const markerMeta = JI ? JI.markers(lang) : { r: 'ವ', c: 'ಅ' };

    planetRows.forEach((row) => {
      const pMetaLoc = JI ? JI.planet(row.planetId, lang) : { header: row.kannadaHeader, symbol: row.chartSymbol, full: row.kannadaHeader };
      const pLon = snap.siderealLongitudes[row.planetId];
      const pNakIdx0 = Math.max(0, Math.min(26, Math.floor(normalize360(pLon) / nakSpan)));
      const [, pNakShortLoc] = JI ? JI.nakshatra(pNakIdx0, lang) : [row.nakshatraKnFull, row.nakshatraKnShort];
      row.locHeader = pMetaLoc.header;
      row.locSymbol = pMetaLoc.symbol;
      row.locNakShort = pNakShortLoc;
      row.locMarker = (row.isRetrograde && row.isCombust)
        ? `(${markerMeta.r},${markerMeta.c})`
        : row.isRetrograde ? `(${markerMeta.r})` : row.isCombust ? `(${markerMeta.c})` : '';
      const entryLoc = { symbol: pMetaLoc.symbol, isRetrograde: row.isRetrograde, isCombust: row.isCombust };
      rashiEntriesLoc[row.rashiNumber].push(entryLoc);
      navEntriesLoc[row.navamshaNumber].push(entryLoc);
    });

    const locGender = JI ? JI.gender(gender.id, lang) : { prefix: gender.kannadaPrefix, fallback: gender.fallbackLabel };
    const childGenderAndNameLoc = (name && locGender.prefix)
      ? `${locGender.prefix} ${name}`
      : (name || locGender.fallback);
    const isUttara = fullPanchanga.ayanaKn.includes('ಉತ್ತರ') || fullPanchanga.ayanaEn.toLowerCase().includes('uttar');
    const localized = {
      lang,
      samvatsara: lang === 'kn' ? fullPanchanga.samvatsaraKn : (lang === 'hi' || lang === 'sa' ? (fullPanchanga.samvatsaraSa || fullPanchanga.samvatsaraEn) : fullPanchanga.samvatsaraEn),
      ayanaShort: JI ? JI.ayana(isUttara, true, lang) : ayanaDisplayKn,
      ritu: JI ? JI.ritu(fullPanchanga.rituEn, lang) : fullPanchanga.rituKn,
      masa: JI ? JI.masa(fullPanchanga.masaEn, lang) : fullPanchanga.masaKn,
      paksha: JI ? JI.paksha(tithi.paksha.displayName === 'Shukla', lang) : (tithi.paksha.displayName === 'Shukla' ? 'ಶುಕ್ಲ' : 'ಕೃಷ್ಣ'),
      tithi: JI ? JI.tithi(tithi, lang) : tithiKnName(tithi),
      vasara: JI ? JI.vara(Math.max(0, Math.min(6, vedicDate.dayOfWeek())), lang) : VARAS_KN[Math.max(0, Math.min(6, vedicDate.dayOfWeek()))],
      lagna: JI ? JI.rashi(lagnaRashi.number - 1, lang) : RASHIS_KN[Math.max(0, Math.min(11, lagnaRashi.number - 1))],
      hora: JI ? JI.planet(computeHoraIsSun(lagnaLon) ? 'SUN' : 'MOON', lang).full : computeHoraKn(lagnaLon),
      drekkana: JI ? JI.rashi(computeDrekkanaIdx(lagnaLon), lang) : computeDrekkanaKn(lagnaLon),
      navamsha: JI ? JI.rashi(lagnaNav.navamshaRashi.number - 1, lang) : RASHIS_KN[Math.max(0, Math.min(11, lagnaNav.navamshaRashi.number - 1))],
      dwadashamsha: JI ? JI.rashi(computeDwadashamshaIdx(lagnaLon), lang) : computeDwadashamshaKn(lagnaLon),
      trimshamsha: JI ? JI.planet(computeTrimshamshaLord(lagnaLon), lang).full : computeTrimshamshaKn(lagnaLon),
      janmaNakshatra: JI ? JI.nakshatra(moonNakIdx0, lang)[0] : NAKSHATRA_KN[moonNakIdx0][0],
      janmaRashi: JI ? JI.rashi(janmaRashi.number - 1, lang) : RASHIS_KN[Math.max(0, Math.min(11, janmaRashi.number - 1))],
      childGenderAndName: childGenderAndNameLoc,
      birthMahadashaLord: JI ? JI.planet(mdLord, lang).full : PLANET_FULL_KN[mdLord],
      elapsedDasha: { ...elapsedDashaYmd, formatted: JI ? JI.dashaUnitStr(elapsedDashaYmd.years, elapsedDashaYmd.months, elapsedDashaYmd.days, lang) : elapsedDashaYmd.formatted },
      balanceDasha: { ...balanceDashaYmd, formatted: JI ? JI.dashaUnitStr(balanceDashaYmd.years, balanceDashaYmd.months, balanceDashaYmd.days, lang) : balanceDashaYmd.formatted },
      lagnaSymbol: lagnaSymLoc
    };

    return {
      lang,
      localized,
      name: name || '—',
      fatherName: fatherName || '—',
      motherName: motherName || '—',
      gotra,
      gender,
      birthPlace: birthPlace.name,
      dobAndTimeDisplay,
      shakaYear: fullPanchanga.shakaYear,
      samvatsaraKn: fullPanchanga.samvatsaraKn,
      ayanaKn: fullPanchanga.ayanaKn,
      ayanaDisplayKn,
      rituKn: fullPanchanga.rituKn,
      masaKn: fullPanchanga.masaKn,
      pakshaKn: tithi.paksha.displayName === 'Shukla' ? 'ಶುಕ್ಲ' : 'ಕೃಷ್ಣ',
      tithiKn: tithiKnName(tithi),
      vasaraKn: VARAS_KN[Math.max(0, Math.min(6, vedicDate.dayOfWeek()))],
      tithiEndGv: gvFromHours((jdTithiEnd - jdVedicSunriseUt) * 24.0),
      nakEndGv: gvFromHours((jdNakEnd - jdVedicSunriseUt) * 24.0),
      yogaKn: fullPanchanga.yoga.kn,
      yogaEndGv: gvFromHours((jdYogaEnd - jdVedicSunriseUt) * 24.0),
      karanaKn: fullPanchanga.karana.kn,
      karanaEndGv: gvFromHours((jdKaranaEnd - jdVedicSunriseUt) * 24.0),
      ahahPramanaGv: gvFromHours(ahahPramanaHours),
      bhuktaGv: gvFromHours((jdBirthUt - jdTithiStart) * 24.0),
      birthFromSunriseGv: gvFromHours(birthHoursFromSunrise),
      lagnaKn: RASHIS_KN[Math.max(0, Math.min(11, lagnaRashi.number - 1))],
      lagnaRashiNumber: lagnaRashi.number,
      lagnaNavamshaNumber: lagnaNav.navamshaRashi.number,
      horaKn: computeHoraKn(lagnaLon),
      drekkanaKn: computeDrekkanaKn(lagnaLon),
      navamshaKn: RASHIS_KN[Math.max(0, Math.min(11, lagnaNav.navamshaRashi.number - 1))],
      dwadashamshaKn: computeDwadashamshaKn(lagnaLon),
      trimshamshaKn: computeTrimshamshaKn(lagnaLon),
      janmaNakshatraKn: NAKSHATRA_KN[moonNakIdx0][0],
      janmaPada,
      janmaRashiKn: RASHIS_KN[Math.max(0, Math.min(11, janmaRashi.number - 1))],
      childGenderAndNameKn,
      planetRows,
      totalNakGv: gvFromHours((jdNakEnd - jdNakStart) * 24.0),
      elapsedNakGv: gvFromHours((jdBirthUt - jdNakStart) * 24.0),
      birthMahadashaLordKn: PLANET_FULL_KN[mdLord],
      elapsedDashaYmd,
      balanceDashaYmd,
      rashiChartOccupancy: rashiMap,
      navamshaChartOccupancy: navMap,
      rashiChartEntries: rashiEntries,
      navamshaChartEntries: navEntries,
      rashiChartEntriesLoc: rashiEntriesLoc,
      navamshaChartEntriesLoc: navEntriesLoc,
      astrologerName,
      astrologerTitle,
      astrologerContact,
      pitruDosha: (typeof root.evaluatePitruDosha === 'function')
        ? root.evaluatePitruDosha({
            lagnaRashiNumber: lagnaRashi.number,
            longitudesDeg: Object.fromEntries(planetRows.map((row) => [row.planetId, row.longitudeDeg])),
            rashiNumbers: Object.fromEntries(planetRows.map((row) => [row.planetId, row.rashiNumber]))
          })
        : null,
      safeBaseName,
      safePdfFileName: `${safeBaseName}.pdf`
    };
  }

  function buildOmSunburstSvg(bgColor) {
    const rays = [];
    for (let i = 0; i < 28; i++) {
      const angle = (i * 2 * Math.PI) / 28;
      const innerR = 23;
      const outerR = i % 2 === 0 ? 38 : 31;
      const x1 = (42 + innerR * Math.cos(angle)).toFixed(2);
      const y1 = (42 + innerR * Math.sin(angle)).toFixed(2);
      const x2 = (42 + outerR * Math.cos(angle)).toFixed(2);
      const y2 = (42 + outerR * Math.sin(angle)).toFixed(2);
      rays.push(`<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" stroke="#2B3452" stroke-width="1.35" />`);
    }
    return `
      <svg class="jp-om-svg" viewBox="0 0 84 84" width="56" height="56" aria-label="Om Emblem">
        ${rays.join('')}
        <circle cx="42" cy="42" r="23" fill="#2B3452" />
        <circle cx="42" cy="42" r="19.5" fill="none" stroke="${bgColor}" stroke-width="1.15" />
        <text x="42" y="51" text-anchor="middle" fill="${bgColor}" font-family="'Noto Serif Devanagari', serif" font-weight="700" font-size="27">ॐ</text>
      </svg>
    `;
  }

  function buildOrnamentalBorderSvg() {
    const motifs = [];
    const W = 794;
    const H = 1123;
    const outer = 6;
    const inner = 22;
    const mid = (outer + inner) / 2;
    const lotus = (mx, my) =>
      `<path d="M${mx} ${my - 4.0} Q${mx + 1.9} ${my - 1.9} ${mx + 4.0} ${my} Q${mx + 1.9} ${my + 1.9} ${mx} ${my + 4.0} Q${mx - 1.9} ${my + 1.9} ${mx - 4.0} ${my} Q${mx - 1.9} ${my - 1.9} ${mx} ${my - 4.0} Z" fill="#2B3452" /><circle cx="${mx}" cy="${my}" r="1.2" fill="#546082" />`;

    const step = 22;
    for (let x = inner + 11; x <= W - inner - 11; x += step) {
      motifs.push(lotus(x, mid));
      motifs.push(lotus(x, H - mid));
      if (x + step / 2 <= W - inner - 11) {
        motifs.push(`<circle cx="${x + step / 2}" cy="${mid}" r="1.4" fill="#546082" />`);
        motifs.push(`<circle cx="${x + step / 2}" cy="${H - mid}" r="1.4" fill="#546082" />`);
      }
    }
    for (let y = inner + 11; y <= H - inner - 11; y += step) {
      motifs.push(lotus(mid, y));
      motifs.push(lotus(W - mid, y));
      if (y + step / 2 <= H - inner - 11) {
        motifs.push(`<circle cx="${mid}" cy="${y + step / 2}" r="1.4" fill="#546082" />`);
        motifs.push(`<circle cx="${W - mid}" cy="${y + step / 2}" r="1.4" fill="#546082" />`);
      }
    }
    [[mid, mid], [W - mid, mid], [mid, H - mid], [W - mid, H - mid]].forEach(([cx, cy]) => {
      motifs.push(`<circle cx="${cx}" cy="${cy}" r="6.2" fill="#2B3452" /><circle cx="${cx}" cy="${cy}" r="2.6" fill="#546082" />`);
    });

    return `
      <svg class="jp-border-svg" viewBox="0 0 ${W} ${H}" preserveAspectRatio="none" aria-hidden="true">
        <rect x="${outer}" y="${outer}" width="${W - outer * 2}" height="${H - outer * 2}" fill="none" stroke="#2B3452" stroke-width="1.6" />
        <rect x="${inner}" y="${inner}" width="${W - inner * 2}" height="${H - inner * 2}" fill="none" stroke="#546082" stroke-width="1.0" />
        ${motifs.join('')}
      </svg>
    `;
  }

  function renderSouthIndianChart(title, entriesMap, occupancyFallback, lang) {
    const activeLang = lang || 'kn';
    const cell = (rashiNum, area) => {
      const entries = (entriesMap && entriesMap[rashiNum])
        ? entriesMap[rashiNum]
        : (occupancyFallback[rashiNum] || []).map((symbol) => ({ symbol, isRetrograde: false, isCombust: false }));
      const html = entries.map((e) =>
        `<span class="jp-chart-item">${esc(e.symbol)}${formatMarkerHtml(e.isRetrograde, e.isCombust, activeLang)}</span>`
      ).join(' ');
      return `<div class="jp-cell" style="grid-area:${area}"><div class="jp-cell-wrap">${html}</div></div>`;
    };
    return `
      <div class="jp-south-chart">
        ${cell(12, '1 / 1 / 2 / 2')}
        ${cell(1, '1 / 2 / 2 / 3')}
        ${cell(2, '1 / 3 / 2 / 4')}
        ${cell(3, '1 / 4 / 2 / 5')}
        ${cell(11, '2 / 1 / 3 / 2')}
        <div class="jp-cell jp-chart-center">${esc(title)}</div>
        ${cell(4, '2 / 4 / 3 / 5')}
        ${cell(10, '3 / 1 / 4 / 2')}
        ${cell(5, '3 / 4 / 4 / 5')}
        ${cell(9, '4 / 1 / 5 / 2')}
        ${cell(8, '4 / 2 / 5 / 3')}
        ${cell(7, '4 / 3 / 5 / 4')}
        ${cell(6, '4 / 4 / 5 / 5')}
      </div>
    `;
  }

  function renderSheetHtml(data, useParchment) {
    const bgHex = useParchment ? '#FAF6EE' : '#FFFFFF';
    const lang = (data && data.lang) || 'kn';
    const lbl = JI ? JI.jpLabels(lang) : {
      topShree: '॥ ಶ್ರೀಃ ॥', title: 'ಜನ್ಮ ಪತ್ರಿಕಾ',
      shloka: 'ಜನನೀ ಜನ್ಮ ಸೌಖ್ಯಾನಾಂ ವರ್ಧನೀ ಕುಲಸಂಪದಾಂ । ಪದವೀ ಪೂರ್ವ ಪುಣ್ಯಾನಾಂ ಲಿಖ್ಯತೇ ಜನ್ಮ ಪತ್ರಿಕಾ ॥',
      lblName: 'ಜನ್ಮ ನಾಮ :', lblNak: 'ಜನ್ಮ ನಕ್ಷತ್ರ :', lblPlace: 'ಜನ್ಮ ಸ್ಥಳ :', lblDob: 'ಜನನ ತಾ. :',
      tableTitle: 'ತತ್ಕಾಲ ಗ್ರಹ ಸಂಪತ್ತಿಃ', rowNak: 'ನಕ್ಷತ್ರ', rowPada: 'ಪಾದ', rowGraha: 'ಗ್ರಹ',
      rashiChart: 'ರಾಶಿ ಕುಂಡಲಿ', navamshaChart: 'ಅಂಶ ಕುಂಡಲಿ', closing: '॥ ಶ್ರೀರಸ್ತು ॥',
      brandFooter: 'Arunodaya Darpana · Vedic Matchmaking & Muhurtha Suite'
    };
    const mMeta = JI ? JI.markers(lang) : { r: 'ವ', c: 'ಅ', retroLabel: 'ವಕ್ರಿ / Retrograde', combustLabel: 'ಅಸ್ತ / Combust' };
    const L = data.localized || {};
    const v = (text) => `<span class="jp-val">${esc(text)}</span>`;
    const nakCells = data.planetRows.map((r) => `<td>${esc(r.locNakShort || r.nakshatraKnShort)}</td>`).join('');
    const padaCells = data.planetRows.map((r) => `<td class="jp-bold">${r.pada}</td>`).join('');
    const headerCells = data.planetRows.map((r) =>
      `<td class="jp-bold jp-head-cell">${esc(r.locHeader || r.kannadaHeader)}${formatMarkerHtml(r.isRetrograde, r.isCombust, lang)}</td>`
    ).join('');
    const hasAnyStatus = data.planetRows.some((r) => r.isRetrograde || r.isCombust);
    const hasAstrologer = Boolean((data.astrologerName || '').trim() || (data.astrologerTitle || '').trim() || (data.astrologerContact || '').trim());
    const paragraphHtml = JI
      ? JI.buildParagraphHtml(data, v, lang)
      : `ಸ್ವಸ್ತಿಶ್ರೀ ವಿಜಯಾಭ್ಯುದಯ ಶಾಲಿವಾಹನ ಶಕಾಬ್ದಾಃ ${v(data.shakaYear)} ಶ್ರೀ ${v(data.samvatsaraKn)} ನಾಮ ಸಂವತ್ಸರದ ${v(data.ayanaDisplayKn)} ಯನೇ ${v(data.rituKn)} ಋತೌ ${v(data.masaKn)} ಮಾಸೇ ${v(data.pakshaKn)} ಪಕ್ಷೇ ${v(data.tithiKn)} ತಿಥೌ ${v(data.vasaraKn)} ವಾಸರೇ ಘಟಿಕಾಃ ${v(data.tithiEndGv.ghatiStr)} ವಿಘಟಿಕಾಃ ${v(data.tithiEndGv.vighatiStr)} ನಕ್ಷತ್ರ ಘಟಿಕಾಃ ${v(data.nakEndGv.ghatiStr)} ವಿಘಟಿಕಾಃ ${v(data.nakEndGv.vighatiStr)} ಯೋಗ ಘಟಿಕಾಃ ${v(data.yogaEndGv.ghatiStr)} ವಿಘಟಿಕಾಃ ${v(data.yogaEndGv.vighatiStr)} ಕರಣ ಘಟಿಕಾಃ ${v(data.karanaEndGv.ghatiStr)} ವಿಘಟಿಕಾಃ ${v(data.karanaEndGv.vighatiStr)} ಅಹಃ ಪ್ರಮಾಣ ಘಟಿಕಾಃ ${v(data.ahahPramanaGv.formatted)} ಭುಕ್ತ ಘಟಿಕಾಃ ${v(data.bhuktaGv.formatted)} ಈ ಶುಭ ದಿವಸ ಸೂರ್ಯೋದಯಾದಿ ಜನನ ಕಾಲ ಘಟಿಕಾಃ ${v(data.birthFromSunriseGv.ghatiStr)} ವಿಘಟಿಕಾಃ ${v(data.birthFromSunriseGv.vighatiStr)} ಲಗ್ನೇ ${v(data.lagnaKn)} ${v(data.horaKn)} ಹೋರಾಯಾಂ ${v(data.drekkanaKn)} ದ್ರೇಕ್ಕಾಣೇ ${v(data.navamshaKn)} ನವಾಂಶೇ ${v(data.dwadashamshaKn)} ದ್ವಾದಶಾಂಶೇ ${v(data.trimshamshaKn)} ತ್ರಿಂಶಾಂಶೇ ${v(data.janmaNakshatraKn)} ನಕ್ಷತ್ರೇ ${v(data.janmaPada)} ಚರಣೇ ${v(data.janmaRashiKn)} ರಾಶೌ ಮ॥ ರಾ॥ ಶ್ರೀ ${v(data.fatherName)}${data.gotra ? ` ${v(data.gotra)} ಗೋತ್ರ` : ''} ಧರ್ಮಪತ್ನಿ ಚಿ॥ ಸೌ॥ ${v(data.motherName)} ಗರ್ಭಸುಧಾಂಬುಧಿಯಲ್ಲಿ ${v(data.childGenderAndNameKn)} ಜನನ.`;
    const dashaHtml = JI
      ? JI.buildDashaBlockHtml(data, v, lang)
      : `<p>ಜನ್ಮ ನಕ್ಷತ್ರಾದ್ಯಂತ ಘಟಿಕಾಃ ${v(data.totalNakGv.formatted)} &nbsp;&nbsp;&nbsp; ಗತ ಘಟಿಕಾಃ ${v(data.elapsedNakGv.formatted)}</p>
         <p>ಜನನ ಕಾಲೇ ಉದುದಶಾರಿತ್ಯಾ ${v(data.birthMahadashaLordKn)} ಮಹಾದಶಾಯಾಂ ಗತವರ್ಷಾಃ ${v(data.elapsedDashaYmd.formatted)} ಏಷ್ಯವರ್ಷಾಃ ${v(data.balanceDashaYmd.formatted)}</p>`;

    return `
      <article class="jp-a4 jp-lang-${esc(lang)} ${useParchment ? 'jp-parchment' : 'jp-white'}" id="jpSheet">
        ${buildOrnamentalBorderSvg()}
        <div class="jp-inner">
          <div class="jp-top-shree">${esc(lbl.topShree)}</div>

          <div class="jp-header-grid">
            <div class="jp-meta-col">
              <div class="jp-meta-row"><span>${esc(lbl.lblName)}</span>${v(data.name)}</div>
              <div class="jp-meta-row"><span>${esc(lbl.lblNak)}</span>${v(L.janmaNakshatra || data.janmaNakshatraKn)}</div>
            </div>
            <div class="jp-om-wrap">${buildOmSunburstSvg(bgHex)}</div>
            <div class="jp-meta-col">
              <div class="jp-meta-row"><span>${esc(lbl.lblPlace)}</span>${v(data.birthPlace)}</div>
              <div class="jp-meta-row"><span>${esc(lbl.lblDob)}</span>${v(data.dobAndTimeDisplay)}</div>
            </div>
          </div>

          <h1 class="jp-title">${esc(lbl.title)}</h1>
          <p class="jp-shloka">${esc(lbl.shloka)}</p>

          <p class="jp-paragraph">${paragraphHtml}</p>

          <h2 class="jp-table-title">${esc(lbl.tableTitle)}</h2>
          <table class="jp-planet-table">
            <tbody>
              <tr><th scope="row">${esc(lbl.rowNak)}</th>${nakCells}</tr>
              <tr><th scope="row">${esc(lbl.rowPada)}</th>${padaCells}</tr>
              <tr><th scope="row">${esc(lbl.rowGraha)}</th>${headerCells}</tr>
            </tbody>
          </table>
          ${hasAnyStatus ? `<div class="jp-legend"><span class="jp-retro">(${esc(mMeta.r)})</span> = ${esc(mMeta.retroLabel)} &nbsp;·&nbsp; <span class="jp-combust">(${esc(mMeta.c)})</span> = ${esc(mMeta.combustLabel)}</div>` : ''}

          <div class="jp-charts-row">
            ${renderSouthIndianChart(lbl.rashiChart, data.rashiChartEntriesLoc || data.rashiChartEntries, data.rashiChartOccupancy, lang)}
            ${renderSouthIndianChart(lbl.navamshaChart, data.navamshaChartEntriesLoc || data.navamshaChartEntries, data.navamshaChartOccupancy, lang)}
          </div>

          <div class="jp-dasha-block">${dashaHtml}</div>

          <div class="jp-closing">${esc(lbl.closing)}</div>

          <footer class="jp-footer">
            ${hasAstrologer ? `
              <div class="jp-footer-astro">
                ${data.astrologerName ? `<strong>${esc(data.astrologerName)}</strong>` : ''}
                ${(data.astrologerName && data.astrologerTitle) ? `, <span>${esc(data.astrologerTitle)}</span>` : (data.astrologerTitle ? `<strong>${esc(data.astrologerTitle)}</strong>` : '')}
                ${((data.astrologerName || data.astrologerTitle) && data.astrologerContact) ? ' &nbsp;·&nbsp; ' : ''}
                ${data.astrologerContact ? `<span>${esc(data.astrologerContact)}</span>` : ''}
              </div>
            ` : ''}
            <div class="jp-footer-brand">${esc(lbl.brandFooter)}</div>
            <div class="jp-footer-sub">Calculated via High-Precision VSOP87D / ELP-2000 / Lahiri &amp; KP Ephemeris</div>
          </footer>
        </div>
      </article>
    `;
  }

  let currentData = null;
  let currentUseParchment = true;

  function ensureModal() {
    let modal = document.getElementById('jpModal');
    if (modal) return modal;
    modal = document.createElement('div');
    modal.id = 'jpModal';
    modal.className = 'modal-backdrop hidden no-print';
    modal.setAttribute('role', 'dialog');
    modal.setAttribute('aria-modal', 'true');
    modal.setAttribute('aria-label', 'Matchmaking Janma Patrika Preview');
    modal.innerHTML = `
      <div class="jp-modal-card">
        <div class="jp-modal-header">
          <div>
            <h3>Matchmaking Janma Patrika (A4)</h3>
            <div id="jpFileName" class="jp-modal-sub"></div>
          </div>
          <button type="button" id="jpCloseTop" class="jp-icon-close" aria-label="Close preview">✕</button>
        </div>
        <div class="jp-toolbar">
          <button type="button" id="jpBgParchment" class="btn-chip active">Parchment (#FAF6EE)</button>
          <button type="button" id="jpBgWhite" class="btn-chip">Plain White (Print)</button>
        </div>
        <div class="jp-preview-scroll">
          <div id="jpPreviewSlot" class="jp-preview-slot"></div>
        </div>
        <div class="jp-modal-footer">
          <button type="button" id="jpCloseBtn" class="btn-outline">Close</button>
          <button type="button" id="jpDownloadBtn" class="btn-primary">Download PDF</button>
        </div>
      </div>
    `;
    document.body.appendChild(modal);

    const close = () => modal.classList.add('hidden');
    modal.querySelector('#jpCloseTop').onclick = close;
    modal.querySelector('#jpCloseBtn').onclick = close;
    modal.querySelector('#jpBgParchment').onclick = () => {
      currentUseParchment = true;
      updateModalSheet();
    };
    modal.querySelector('#jpBgWhite').onclick = () => {
      currentUseParchment = false;
      updateModalSheet();
    };
    modal.querySelector('#jpDownloadBtn').onclick = () => printCurrentPatrika();
    return modal;
  }

  function setPrintHostHtml(html) {
    let printHost = document.getElementById('jpPrintHost');
    if (!printHost) {
      printHost = document.createElement('div');
      printHost.id = 'jpPrintHost';
      printHost.className = 'jp-print-host';
      document.body.appendChild(printHost);
    }
    printHost.innerHTML = html;
  }

  function updateModalSheet() {
    if (!currentData) return;
    const modal = ensureModal();
    modal.querySelector('#jpFileName').textContent = currentData.safePdfFileName;
    modal.querySelector('#jpBgParchment').classList.toggle('active', currentUseParchment);
    modal.querySelector('#jpBgWhite').classList.toggle('active', !currentUseParchment);
    const html = renderSheetHtml(currentData, currentUseParchment);
    modal.querySelector('#jpPreviewSlot').innerHTML = html;
    setPrintHostHtml(html);
  }

  function runPrintFor(data, useParchment) {
    if (!data) return;
    setPrintHostHtml(renderSheetHtml(data, useParchment));
    const prevTitle = document.title;
    document.title = data.safeBaseName;
    document.body.classList.add('jp-printing');
    const cleanup = () => {
      document.body.classList.remove('jp-printing');
      document.title = prevTitle;
      window.removeEventListener('afterprint', cleanup);
    };
    window.addEventListener('afterprint', cleanup);
    window.print();
    setTimeout(cleanup, 2500);
  }

  function printCurrentPatrika() {
    if (!currentData) return;
    updateModalSheet();
    runPrintFor(currentData, currentUseParchment);
  }

  function printData(data, useParchment) {
    if (!data) return;
    currentData = data;
    currentUseParchment = useParchment !== false;
    runPrintFor(currentData, currentUseParchment);
  }

  function openPreview(data) {
    currentData = data;
    currentUseParchment = true;
    const modal = ensureModal();
    updateModalSheet();
    modal.classList.remove('hidden');
  }

  root.JanmaPatrika = {
    CHILD_GENDERS,
    generate,
    renderSheetHtml,
    openPreview,
    printCurrentPatrika,
    printData
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
