/**
 * Vedic Astrology constants, Pushkara Navamsha, BPHS D60 60-Deity table,
 * KP Sub-Lord & House Significator engine, and 3-step Vivaha Muhurtha Scanner.
 * 1:1 port of VedicConstants.kt, KpAstrologyEngine.kt, and VivahaScannerService.kt.
 */

(function (root) {
  'use strict';

  const E = root.VivahaEphemeris;
  const { normalize360, angularSeparation, formatHoursToHHMM, formatDegMin, formatTimeMinutes, julianDay, Planet } = E;

  const PUSHKARA_BY_ELEMENT = {
    FIRE: new Set([7, 9]),
    EARTH: new Set([3, 5]),
    AIR: new Set([6, 8]),
    WATER: new Set([1, 3])
  };

  const RASHIS = [
    { number: 1, id: 'MESHA', sanskritName: 'Mesha', englishName: 'Aries', shortCode: 'Ari', lord: Planet.MARS, element: 'FIRE' },
    { number: 2, id: 'VRISHABHA', sanskritName: 'Vrishabha', englishName: 'Taurus', shortCode: 'Tau', lord: Planet.VENUS, element: 'EARTH' },
    { number: 3, id: 'MITHUNA', sanskritName: 'Mithuna', englishName: 'Gemini', shortCode: 'Gem', lord: Planet.MERCURY, element: 'AIR' },
    { number: 4, id: 'KARKA', sanskritName: 'Karka', englishName: 'Cancer', shortCode: 'Can', lord: Planet.MOON, element: 'WATER' },
    { number: 5, id: 'SIMHA', sanskritName: 'Simha', englishName: 'Leo', shortCode: 'Leo', lord: Planet.SUN, element: 'FIRE' },
    { number: 6, id: 'KANYA', sanskritName: 'Kanya', englishName: 'Virgo', shortCode: 'Vir', lord: Planet.MERCURY, element: 'EARTH' },
    { number: 7, id: 'TULA', sanskritName: 'Tula', englishName: 'Libra', shortCode: 'Lib', lord: Planet.VENUS, element: 'AIR' },
    { number: 8, id: 'VRISHCHIKA', sanskritName: 'Vrishchika', englishName: 'Scorpio', shortCode: 'Sco', lord: Planet.MARS, element: 'WATER' },
    { number: 9, id: 'DHANU', sanskritName: 'Dhanu', englishName: 'Sagittarius', shortCode: 'Sag', lord: Planet.JUPITER, element: 'FIRE' },
    { number: 10, id: 'MAKARA', sanskritName: 'Makara', englishName: 'Capricorn', shortCode: 'Cap', lord: Planet.SATURN, element: 'EARTH' },
    { number: 11, id: 'KUMBHA', sanskritName: 'Kumbha', englishName: 'Aquarius', shortCode: 'Aqu', lord: Planet.SATURN, element: 'AIR' },
    { number: 12, id: 'MEENA', sanskritName: 'Meena', englishName: 'Pisces', shortCode: 'Pis', lord: Planet.JUPITER, element: 'WATER' }
  ].map((r) => ({
    ...r,
    isOddSign: r.number % 2 === 1,
    pushkaraNavamshaNumbers: PUSHKARA_BY_ELEMENT[r.element],
    displayLabel: `${r.sanskritName} (${r.englishName})`
  }));

  function rashiById(id) {
    return RASHIS.find((r) => r.id === id) || RASHIS[0];
  }

  function rashiFromLongitude(siderealLon) {
    const idx = Math.max(0, Math.min(11, Math.floor(normalize360(siderealLon) / 30.0)));
    return RASHIS[idx];
  }

  const NAKSHATRA_SPAN_DEG = 360.0 / 27.0;
  const NAVAMSHA_SPAN_DEG = 30.0 / 9.0;

  const NAKSHATRAS = [
    [1, 'ASHWINI', 'Ashwini', Planet.KETU, false, ['MESHA']],
    [2, 'BHARANI', 'Bharani', Planet.VENUS, false, ['MESHA']],
    [3, 'KRITTIKA', 'Krittika', Planet.SUN, false, ['MESHA', 'VRISHABHA']],
    [4, 'ROHINI', 'Rohini', Planet.MOON, true, ['VRISHABHA']],
    [5, 'MRIGASHIRA', 'Mrigashira', Planet.MARS, true, ['VRISHABHA', 'MITHUNA']],
    [6, 'ARDRA', 'Ardra', Planet.RAHU, false, ['MITHUNA']],
    [7, 'PUNARVASU', 'Punarvasu', Planet.JUPITER, false, ['MITHUNA', 'KARKA']],
    [8, 'PUSHYA', 'Pushya', Planet.SATURN, false, ['KARKA']],
    [9, 'ASHLESHA', 'Ashlesha', Planet.MERCURY, false, ['KARKA']],
    [10, 'MAGHA', 'Magha', Planet.KETU, true, ['SIMHA']],
    [11, 'PURVA_PHALGUNI', 'Purva Phalguni', Planet.VENUS, false, ['SIMHA']],
    [12, 'UTTARA_PHALGUNI', 'Uttara Phalguni', Planet.SUN, true, ['SIMHA', 'KANYA']],
    [13, 'HASTA', 'Hasta', Planet.MOON, true, ['KANYA']],
    [14, 'CHITRA', 'Chitra', Planet.MARS, false, ['KANYA', 'TULA']],
    [15, 'SWATI', 'Swati', Planet.RAHU, true, ['TULA']],
    [16, 'VISHAKHA', 'Vishakha', Planet.JUPITER, false, ['TULA', 'VRISHCHIKA']],
    [17, 'ANURADHA', 'Anuradha', Planet.SATURN, true, ['VRISHCHIKA']],
    [18, 'JYESHTHA', 'Jyeshtha', Planet.MERCURY, false, ['VRISHCHIKA']],
    [19, 'MULA', 'Mula', Planet.KETU, true, ['DHANU']],
    [20, 'PURVA_ASHADHA', 'Purva Ashadha', Planet.VENUS, false, ['DHANU']],
    [21, 'UTTARA_ASHADHA', 'Uttara Ashadha', Planet.SUN, true, ['DHANU', 'MAKARA']],
    [22, 'SHRAVANA', 'Shravana', Planet.MOON, false, ['MAKARA']],
    [23, 'DHANISHTA', 'Dhanishta', Planet.MARS, false, ['MAKARA', 'KUMBHA']],
    [24, 'SHATABHISHA', 'Shatabhisha', Planet.RAHU, false, ['KUMBHA']],
    [25, 'PURVA_BHADRAPADA', 'Purva Bhadrapada', Planet.JUPITER, false, ['KUMBHA', 'MEENA']],
    [26, 'UTTARA_BHADRAPADA', 'Uttara Bhadrapada', Planet.SATURN, true, ['MEENA']],
    [27, 'REVATI', 'Revati', Planet.MERCURY, true, ['MEENA']]
  ].map(([number, id, displayName, starLord, isVivahaNakshatra, rashiIds]) => ({
    number,
    id,
    displayName,
    starLord,
    isVivahaNakshatra,
    validRashis: rashiIds.map(rashiById)
  }));

  function nakshatraById(id) {
    return NAKSHATRAS.find((n) => n.id === id) || NAKSHATRAS[0];
  }

  function rashiForNakshatraPada(nakOrId, pada) {
    const nak = typeof nakOrId === 'string' ? nakshatraById(nakOrId) : (nakOrId || NAKSHATRAS[0]);
    const safePada = Math.max(1, Math.min(4, Math.floor(Number(pada) || 1)));
    const globalPadaIdx = (nak.number - 1) * 4 + (safePada - 1);
    return RASHIS[Math.max(0, Math.min(11, Math.floor(globalPadaIdx / 9)))];
  }

  function nakshatraFromLongitude(siderealLon) {
    const idx = Math.max(0, Math.min(26, Math.floor(normalize360(siderealLon) / NAKSHATRA_SPAN_DEG)));
    return NAKSHATRAS[idx];
  }

  function padaFromLongitude(siderealLon) {
    const rem = normalize360(siderealLon) % NAKSHATRA_SPAN_DEG;
    return Math.max(1, Math.min(4, Math.floor(rem / (NAKSHATRA_SPAN_DEG / 4.0)) + 1));
  }

  const SHUKLA_VIVAHA_NUMS = new Set([2, 3, 5, 7, 10, 11, 12, 13]);
  const KRISHNA_VIVAHA_NUMS = new Set([2, 3, 5, 7, 10]);
  const TITHI_NAMES = [
    'Pratipada', 'Dwitiya', 'Tritiya', 'Chaturthi', 'Panchami',
    'Shashthi', 'Saptami', 'Ashtami', 'Navami', 'Dashami',
    'Ekadashi', 'Dwadashi', 'Trayodashi', 'Chaturdashi', 'Purnima'
  ];

  function tithiFromLongitudes(sunLon, moonLon) {
    const diff = normalize360(moonLon - sunLon);
    const absNum = Math.max(1, Math.min(30, Math.floor(diff / 12.0) + 1));
    const isShukla = absNum <= 15;
    const paksha = isShukla ? { displayName: 'Shukla', shortCode: 'S' } : { displayName: 'Krishna', shortCode: 'K' };
    const pakshaNumber = isShukla ? absNum : absNum - 15;
    const name = absNum === 15 ? 'Purnima' : absNum === 30 ? 'Amavasya' : TITHI_NAMES[pakshaNumber - 1];
    const isVivahaTithi = isShukla ? SHUKLA_VIVAHA_NUMS.has(pakshaNumber) : KRISHNA_VIVAHA_NUMS.has(pakshaNumber);
    return {
      absoluteNumber: absNum,
      paksha,
      pakshaNumber,
      name,
      isVivahaTithi,
      shortLabel: `${paksha.shortCode}-${pakshaNumber} (${name})`,
      fullLabel: `${paksha.displayName} ${name} (${pakshaNumber})`
    };
  }

  function navamshaFromLongitude(siderealLon) {
    const norm = normalize360(siderealLon);
    const rashi = rashiFromLongitude(norm);
    const degInSign = norm % 30.0;
    const navIndex0 = Math.max(0, Math.min(8, Math.floor(degInSign / NAVAMSHA_SPAN_DEG)));
    const navInSign = navIndex0 + 1;
    const startSignIndex =
      rashi.element === 'FIRE' ? 0 : rashi.element === 'EARTH' ? 9 : rashi.element === 'AIR' ? 6 : 3;
    const navamshaRashi = RASHIS[(startSignIndex + navIndex0) % 12];
    return {
      rashi,
      navamshaInSign: navInSign,
      navamshaRashi,
      navamshaLord: navamshaRashi.lord,
      isPushkaraNavamsha: rashi.pushkaraNavamshaNumbers.has(navInSign)
    };
  }

  const BPHS_D60_DEITIES = [
    [1, 'Ghora', false], [2, 'Rakshasa', false], [3, 'Deva', true], [4, 'Kubera', true], [5, 'Yaksha', true],
    [6, 'Kinnara', true], [7, 'Bhrashta', false], [8, 'Kulaghna', false], [9, 'Garala', false], [10, 'Vahni', false],
    [11, 'Maya', false], [12, 'Purishaka', false], [13, 'Apampati', true], [14, 'Marutwan', true], [15, 'Kaala', false],
    [16, 'Sarpa', false], [17, 'Amrita', true], [18, 'Indu', true], [19, 'Mridu', true], [20, 'Komala', true],
    [21, 'Heramba', true], [22, 'Brahma', true], [23, 'Vishnu', true], [24, 'Maheshwara', true], [25, 'Deva', true],
    [26, 'Ardra', true], [27, 'Kalinasha', true], [28, 'Kshitiswara', true], [29, 'Kamalakara', true], [30, 'Gulika', false],
    [31, 'Mrityu', false], [32, 'Kaala', false], [33, 'Davagni', false], [34, 'Ghora', false], [35, 'Yama', false],
    [36, 'Kantaka', false], [37, 'Sudha', true], [38, 'Amrita', true], [39, 'Purnachandra', true], [40, 'Vishadagdha', false],
    [41, 'Kulanasha', false], [42, 'Vamshakshaya', false], [43, 'Utpata', false], [44, 'Kaala', false], [45, 'Saumya', true],
    [46, 'Komala', true], [47, 'Shitala', true], [48, 'Karaladamshtra', false], [49, 'Chandramukhi', true], [50, 'Praveena', true],
    [51, 'Kalapavaka', false], [52, 'Dandayudha', false], [53, 'Nirmala', true], [54, 'Saumya', true], [55, 'Krura', false],
    [56, 'Atishitala', true], [57, 'Amrita', true], [58, 'Payodhi', true], [59, 'Bhramana', false], [60, 'Indurekha', true]
  ].map(([number, name, isSaumya]) => ({
    number,
    name,
    isSaumya,
    polarityLabel: isSaumya ? 'Saumya' : 'Krura',
    score: isSaumya ? 1 : -1
  }));

  function d60DeityFromLongitude(siderealLon) {
    const norm = normalize360(siderealLon);
    const rashi = rashiFromLongitude(norm);
    const degInSign = norm % 30.0;
    const part0 = Math.max(0, Math.min(59, Math.floor(degInSign / 0.5)));
    const deityNumber = rashi.isOddSign ? part0 + 1 : 60 - part0;
    return BPHS_D60_DEITIES[deityNumber - 1];
  }

  // --- KP Astrology Engine ---
  const VIMSHOTTARI_ORDER = [
    Planet.KETU, Planet.VENUS, Planet.SUN, Planet.MOON, Planet.MARS,
    Planet.RAHU, Planet.JUPITER, Planet.SATURN, Planet.MERCURY
  ];

  const VIMSHOTTARI_YEARS = {
    KETU: 7.0, VENUS: 20.0, SUN: 6.0, MOON: 10.0, MARS: 7.0,
    RAHU: 18.0, JUPITER: 16.0, SATURN: 19.0, MERCURY: 17.0
  };

  function getKpPosition(siderealLon) {
    const norm = normalize360(siderealLon);
    const rashi = rashiFromLongitude(norm);
    const nakshatra = nakshatraFromLongitude(norm);
    const pada = padaFromLongitude(norm);

    const degInNakshatra = norm % NAKSHATRA_SPAN_DEG;
    const startIndex = VIMSHOTTARI_ORDER.indexOf(nakshatra.starLord);

    let cursorDeg = 0.0;
    let subLord = nakshatra.starLord;
    for (let offset = 0; offset < 9; offset++) {
      const lord = VIMSHOTTARI_ORDER[(startIndex + offset) % 9];
      const subSpanDeg = NAKSHATRA_SPAN_DEG * (VIMSHOTTARI_YEARS[lord.id] / 120.0);
      if (degInNakshatra < cursorDeg + subSpanDeg || offset === 8) {
        subLord = lord;
        break;
      }
      cursorDeg += subSpanDeg;
    }

    return {
      longitude: norm,
      rashi,
      signLord: rashi.lord,
      nakshatra,
      starLord: nakshatra.starLord,
      subLord,
      pada
    };
  }

  function computeSignifications(chart, planet) {
    const longitudes = chart.snapshot.siderealLongitudes;
    const planetLon = longitudes[planet.id];
    const kpPos = getKpPosition(planetLon);
    const starLord = kpPos.starLord;

    const cuspOwners = {};
    for (let h = 1; h <= 12; h++) {
      cuspOwners[h] = rashiFromLongitude(chart.cusp(h)).lord.id;
    }

    function housesOwnedBy(p) {
      if (p.id === 'RAHU' || p.id === 'KETU') return [];
      const res = [];
      for (let h = 1; h <= 12; h++) {
        if (cuspOwners[h] === p.id) res.push(h);
      }
      return res;
    }

    const planetOcc = chart.planetHouses[planet.id];
    const starOcc = chart.planetHouses[starLord.id];
    const starOwned = housesOwnedBy(starLord);
    const planetOwned = housesOwnedBy(planet);

    const nodeAgentSet = new Set();
    if (planet.id === 'RAHU' || planet.id === 'KETU') {
      const signLord = kpPos.signLord;
      nodeAgentSet.add(chart.planetHouses[signLord.id]);
      housesOwnedBy(signLord).forEach((h) => nodeAgentSet.add(h));

      for (const other of E.PLANET_LIST) {
        if (other.id !== planet.id && other.id !== 'RAHU' && other.id !== 'KETU') {
          if (angularSeparation(planetLon, longitudes[other.id]) <= 3.3333) {
            nodeAgentSet.add(chart.planetHouses[other.id]);
            housesOwnedBy(other).forEach((h) => nodeAgentSet.add(h));
          }
        }
      }
    }

    const combinedSet = new Set([starOcc, planetOcc, ...starOwned, ...planetOwned, ...nodeAgentSet]);
    const allSignifiedHouses = Array.from(combinedSet).sort((a, b) => a - b);
    const vivahaMatches = allSignifiedHouses.filter((h) => h === 2 || h === 7 || h === 11);

    return {
      planet,
      starLord,
      starLordOccupiedHouse: starOcc,
      planetOccupiedHouse: planetOcc,
      starLordOwnedHouses: starOwned,
      planetOwnedHouses: planetOwned,
      nodeAgentHouses: Array.from(nodeAgentSet).sort((a, b) => a - b),
      allSignifiedHouses,
      vivahaMatches,
      signifiesVivahaHouses: vivahaMatches.length > 0
    };
  }

  function evaluateThreeLayerD60Chain(snapshot, planet) {
    const longitudes = snapshot.siderealLongitudes;
    const planetLon = longitudes[planet.id];
    const planetDeity = d60DeityFromLongitude(planetLon);

    const starLord = nakshatraFromLongitude(planetLon).starLord;
    const starLordLon = longitudes[starLord.id];
    const starLordDeity = d60DeityFromLongitude(starLordLon);

    const d9Lord = navamshaFromLongitude(planetLon).navamshaLord;
    const d9LordLon = longitudes[d9Lord.id];
    const d9LordDeity = d60DeityFromLongitude(d9LordLon);

    const totalScore = planetDeity.score + starLordDeity.score + d9LordDeity.score;
    return {
      planetLayer: { role: 'Planet', planet, longitude: planetLon, deity: planetDeity },
      starLordLayer: { role: 'Star Lord', planet: starLord, longitude: starLordLon, deity: starLordDeity },
      d9LordLayer: { role: 'D9 Lord', planet: d9Lord, longitude: d9LordLon, deity: d9LordDeity },
      totalScore,
      isNonNegative: totalScore >= 0
    };
  }

  // --- Vivaha Scanner Service ---
  const GURU_COMBUSTION_MIN_DEG = 11.0;
  const SHUKRA_COMBUSTION_MIN_DEG = 10.0;

  function scanDateRange(startDate, endDate, location, ayanamshaId, includeSunday) {
    const totalDays = Math.max(1, Math.min(366, startDate.daysUntil(endDate) + 1));
    const passingDates = [];
    let excludedByVara = 0;
    let excludedByCombustion = 0;
    let excludedByTithiOrNakshatra = 0;

    const allowedVaras = new Set([1, 3, 4, 5]);
    if (includeSunday) allowedVaras.add(0);

    for (let dayOffset = 0; dayOffset < totalDays; dayOffset++) {
      const date = startDate.plusDays(dayOffset);
      const dow = date.dayOfWeek();
      if (!allowedVaras.has(dow)) {
        excludedByVara++;
        continue;
      }

      const sunriseLocal = E.computeSunriseLocalHours(date, location);
      const jdSunriseUt = julianDay(date.year, date.month, date.day, sunriseLocal - location.tzOffsetHours);
      const sunriseSnap = E.computePlanetarySnapshot(jdSunriseUt, ayanamshaId);

      const sunSid = sunriseSnap.siderealLongitudes.SUN;
      const guruSep = angularSeparation(sunriseSnap.siderealLongitudes.JUPITER, sunSid);
      const shukraSep = angularSeparation(sunriseSnap.siderealLongitudes.VENUS, sunSid);

      if (guruSep < GURU_COMBUSTION_MIN_DEG || shukraSep < SHUKRA_COMBUSTION_MIN_DEG) {
        excludedByCombustion++;
        continue;
      }

      const checkpoints = [sunriseLocal, 8.0, 10.0, 12.0, 14.0, 16.0, 18.0];
      let matchedSlot = null;

      for (let i = 0; i < checkpoints.length; i++) {
        const localHour = checkpoints[i];
        const snap =
          i === 0
            ? sunriseSnap
            : E.computePlanetarySnapshot(
                julianDay(date.year, date.month, date.day, localHour - location.tzOffsetHours),
                ayanamshaId
              );
        const tithi = tithiFromLongitudes(snap.tropicalSunLon, snap.tropicalMoonLon);
        const moonSid = snap.siderealLongitudes.MOON;
        const nak = nakshatraFromLongitude(moonSid);

        if (tithi.isVivahaTithi && nak.isVivahaNakshatra) {
          matchedSlot = {
            date,
            sunriseLocalText: formatHoursToHHMM(sunriseLocal),
            representativeTimeText: formatHoursToHHMM(localHour),
            tithi,
            nakshatra: nak,
            nakshatraPada: padaFromLongitude(moonSid),
            moonRashi: rashiFromLongitude(moonSid),
            guruSunSeparationDeg: guruSep,
            shukraSunSeparationDeg: shukraSep,
            isSundayOptional: dow === 0,
            activeAtSunrise: i === 0
          };
          break;
        }
      }

      if (matchedSlot) {
        passingDates.push(matchedSlot);
      } else {
        excludedByTithiOrNakshatra++;
      }
    }

    return {
      totalDaysScanned: totalDays,
      excludedByVara,
      excludedByCombustion,
      excludedByTithiOrNakshatra,
      passingDates
    };
  }

  function computeTarabala(janmaNakshatra, transitNakshatra) {
    const count = ((transitNakshatra.number - janmaNakshatra.number + 27) % 27) + 1;
    const tara = ((count - 1) % 9) + 1;
    const map = {
      1: [1, 'Janma', 'Birth Star · Moderate', 'MODERATE'],
      2: [2, 'Sampat', 'Prosperity & Wealth', 'AUSPICIOUS'],
      3: [3, 'Vipat', 'Danger & Obstacles', 'INAUSPICIOUS'],
      4: [4, 'Kshema', 'Well-being & Safety', 'AUSPICIOUS'],
      5: [5, 'Pratyak', 'Friction & Delays', 'INAUSPICIOUS'],
      6: [6, 'Sadhaka', 'Fulfillment & Success', 'AUSPICIOUS'],
      7: [7, 'Naidhana', 'Vadha · Avoid', 'INAUSPICIOUS'],
      8: [8, 'Mitra', 'Harmony & Friendship', 'AUSPICIOUS'],
      9: [9, 'Parama Mitra', 'Supreme Alliance', 'AUSPICIOUS']
    };
    const [index, name, meaning, status] = map[tara];
    return { index, name, meaning, status };
  }

  function computeChandrabala(janmaRashi, transitRashi) {
    const house = ((transitRashi.number - janmaRashi.number + 12) % 12) + 1;
    const map = {
      1: ['Janma Rashi · Auspicious', 'AUSPICIOUS'],
      2: ['2nd House · Neutral / Shuddhi', 'MODERATE'],
      3: ['3rd House · Auspicious', 'AUSPICIOUS'],
      4: ['4th House · Chaturtha Dosha', 'INAUSPICIOUS'],
      5: ['5th House · Neutral / Shuddhi', 'MODERATE'],
      6: ['6th House · Auspicious', 'AUSPICIOUS'],
      7: ['7th House · Marriage Harmony', 'AUSPICIOUS'],
      8: ['8th House · Chandrashtama (Avoid)', 'INAUSPICIOUS'],
      9: ['9th House · Neutral / Shuddhi', 'MODERATE'],
      10: ['10th House · Auspicious', 'AUSPICIOUS'],
      11: ['11th House · Gains & Fulfillment', 'AUSPICIOUS'],
      12: ['12th House · Vyaya Dosha', 'INAUSPICIOUS']
    };
    const [description, status] = map[house];
    return { houseFromJanma: house, description, status };
  }

  function statusLabel(status) {
    if (status === 'AUSPICIOUS') return 'Shubha';
    if (status === 'MODERATE') return 'Madhyama';
    return 'Ashubha';
  }

  function computeNatalChart(birthDetails, ayanamshaId) {
    if (!birthDetails || !birthDetails.birthDateIso) return null;
    const birthDate = E.CivilDate.fromIso(birthDetails.birthDateIso);
    const timeParts = String(birthDetails.birthTime || '06:00').split(':');
    const hour = Math.max(0, Math.min(23, Number(timeParts[0]) || 0));
    const minute = Math.max(0, Math.min(59, Number(timeParts[1]) || 0));
    const place = birthDetails.birthPlace || E.LOCATION_PRESETS[0];
    const localHours = hour + minute / 60.0;
    const jdUt = julianDay(birthDate.year, birthDate.month, birthDate.day, localHours - place.tzOffsetHours);
    const snapshot = E.computePlanetarySnapshot(jdUt, ayanamshaId);
    const chart = E.computePlacidusChart(snapshot, place.latitude, place.longitude);
    const moonLon = snapshot.siderealLongitudes.MOON;
    const lagnaLon = chart.ascendantSidereal;
    return {
      janmaLagnaDeg: lagnaLon,
      janmaLagnaRashi: rashiFromLongitude(lagnaLon),
      janmaNakshatra: nakshatraFromLongitude(moonLon),
      janmaNakshatraPada: padaFromLongitude(moonLon),
      janmaRashi: rashiFromLongitude(moonLon),
      moonLongitude: moonLon
    };
  }

  function evaluateAshtamaShuddhi(date, location, ayanamshaId, janmaRashi, natalChart) {
    const sunriseLocal = E.computeSunriseLocalHours(date, location);
    const jdSunriseUt = julianDay(date.year, date.month, date.day, sunriseLocal - location.tzOffsetHours);
    const snapshot = E.computePlanetarySnapshot(jdSunriseUt, ayanamshaId);

    function eighthRashiFrom(rashi) {
      return RASHIS[(rashi.number - 1 + 7) % 12];
    }

    const transitRashiMap = {};
    E.PLANET_LIST.forEach((p) => {
      transitRashiMap[p.id] = rashiFromLongitude(snapshot.siderealLongitudes[p.id]);
    });

    const eighthFromRashi = eighthRashiFrom(janmaRashi);
    const planetsInEighthFromRashi = E.PLANET_LIST.filter((p) => transitRashiMap[p.id].id === eighthFromRashi.id);
    const maleficsInEighthFromRashi = planetsInEighthFromRashi.filter((p) => p.isNaturalMalefic);
    const moonInEighthFromRashi = transitRashiMap.MOON.id === eighthFromRashi.id;

    const lagnaRashi = natalChart ? natalChart.janmaLagnaRashi : null;
    const eighthFromLagna = lagnaRashi ? eighthRashiFrom(lagnaRashi) : null;
    const planetsInEighthFromLagna = eighthFromLagna
      ? E.PLANET_LIST.filter((p) => transitRashiMap[p.id].id === eighthFromLagna.id)
      : [];
    const maleficsInEighthFromLagna = planetsInEighthFromLagna.filter((p) => p.isNaturalMalefic);
    const severeLagnaMalefics = maleficsInEighthFromLagna.filter(
      (p) => p.id === 'SATURN' || p.id === 'MARS' || p.id === 'RAHU'
    );

    let status = 'AUSPICIOUS';
    if (moonInEighthFromRashi || severeLagnaMalefics.length > 0 || maleficsInEighthFromLagna.length >= 2) {
      status = 'INAUSPICIOUS';
    } else if (maleficsInEighthFromLagna.length > 0 || maleficsInEighthFromRashi.length > 0) {
      status = 'MODERATE';
    }

    let summaryText = '';
    if (moonInEighthFromRashi) {
      summaryText = `Chandrashtama (Moon in 8th from ${janmaRashi.sanskritName}).`;
    } else if (maleficsInEighthFromLagna.length > 0) {
      summaryText = `8th from Janma Lagna (${eighthFromLagna.sanskritName}) has ${maleficsInEighthFromLagna.map((p) => p.displayName).join(', ')}.`;
    } else if (maleficsInEighthFromRashi.length > 0) {
      summaryText = `8th from Janma Rashi (${eighthFromRashi.sanskritName}) has ${maleficsInEighthFromRashi.map((p) => p.displayName).join(', ')}.`;
    } else if (lagnaRashi) {
      summaryText = `8th from both Lagna (${eighthFromLagna.sanskritName}) and Rashi (${eighthFromRashi.sanskritName}) are free of natural malefics.`;
    } else {
      summaryText = `8th from Rashi (${eighthFromRashi.sanskritName}) is free of natural malefics. Add birth date, time & place for Lagna Ashtama check.`;
    }

    return {
      janmaLagnaRashi: lagnaRashi,
      eighthFromLagnaRashi: eighthFromLagna,
      maleficsInEighthFromLagna,
      allPlanetsInEighthFromLagna: planetsInEighthFromLagna,
      eighthFromRashi,
      maleficsInEighthFromRashi,
      allPlanetsInEighthFromRashi: planetsInEighthFromRashi,
      moonInEighthFromRashi,
      status,
      summaryText
    };
  }

  function checkWindowAshtamaLagnaConflicts(muhurthaLagnaRashi, coupleReport) {
    if (!coupleReport) return [];
    const warnings = [];
    [coupleReport.groom, coupleReport.bride].forEach((partner) => {
      const label = partner.displayLabel || partner.role;
      const lagnaEighth = partner.ashtamaShuddhi.eighthFromLagnaRashi;
      if (lagnaEighth && muhurthaLagnaRashi.id === lagnaEighth.id) {
        warnings.push(`${label}'s 8th from Janma Lagna (${lagnaEighth.sanskritName})`);
      }
      if (muhurthaLagnaRashi.id === partner.ashtamaShuddhi.eighthFromRashi.id) {
        warnings.push(`${label}'s 8th from Janma Rashi (${partner.ashtamaShuddhi.eighthFromRashi.sanskritName})`);
      }
    });
    return warnings;
  }

  function evaluateCoupleCompatibility(
    date,
    transitNakshatra,
    transitRashi,
    groomNak,
    groomRashi,
    brideNak,
    brideRashi,
    options
  ) {
    const opts = options || {};
    const location = opts.location || E.LOCATION_PRESETS[0];
    const ayanamshaId = opts.ayanamshaId || 'LAHIRI';
    const groomBirth = opts.groomBirthDetails || null;
    const brideBirth = opts.brideBirthDetails || null;

    const groomNatal = groomBirth ? computeNatalChart(groomBirth, ayanamshaId) : null;
    const brideNatal = brideBirth ? computeNatalChart(brideBirth, ayanamshaId) : null;

    const effGroomNak = groomNatal ? groomNatal.janmaNakshatra : groomNak;
    const effGroomRashi = groomNatal ? groomNatal.janmaRashi : groomRashi;
    const effBrideNak = brideNatal ? brideNatal.janmaNakshatra : brideNak;
    const effBrideRashi = brideNatal ? brideNatal.janmaRashi : brideRashi;

    const groomName = groomBirth && groomBirth.name ? groomBirth.name.trim() : '';
    const brideName = brideBirth && brideBirth.name ? brideBirth.name.trim() : '';

    const groom = {
      role: 'Groom',
      name: groomName,
      displayLabel: groomName || 'Groom',
      birthDetails: groomBirth,
      natalChart: groomNatal,
      janmaNakshatra: effGroomNak,
      janmaRashi: effGroomRashi,
      tarabala: computeTarabala(effGroomNak, transitNakshatra),
      chandrabala: computeChandrabala(effGroomRashi, transitRashi),
      ashtamaShuddhi: evaluateAshtamaShuddhi(date, location, ayanamshaId, effGroomRashi, groomNatal)
    };
    const bride = {
      role: 'Bride',
      name: brideName,
      displayLabel: brideName || 'Bride',
      birthDetails: brideBirth,
      natalChart: brideNatal,
      janmaNakshatra: effBrideNak,
      janmaRashi: effBrideRashi,
      tarabala: computeTarabala(effBrideNak, transitNakshatra),
      chandrabala: computeChandrabala(effBrideRashi, transitRashi),
      ashtamaShuddhi: evaluateAshtamaShuddhi(date, location, ayanamshaId, effBrideRashi, brideNatal)
    };

    const statuses = [
      groom.tarabala.status,
      groom.chandrabala.status,
      groom.ashtamaShuddhi.status,
      bride.tarabala.status,
      bride.chandrabala.status,
      bride.ashtamaShuddhi.status
    ];

    let overallStatus = 'MODERATE';
    if (statuses.includes('INAUSPICIOUS')) overallStatus = 'INAUSPICIOUS';
    else if (statuses.every((s) => s === 'AUSPICIOUS')) overallStatus = 'AUSPICIOUS';

    return { date, transitNakshatra, transitRashi, groom, bride, overallStatus };
  }

  function scanMuhurthaWindows(date, location, ayanamshaId, startHour, endHour, minDurationMinutes = 4) {
    const safeStart = Math.max(0, Math.min(23, startHour));
    const safeEnd = Math.max(safeStart + 1, Math.min(24, endHour));
    const startMin = safeStart * 60;
    const endMin = Math.min(1439, safeEnd * 60 - 1);

    let totalScanned = 0;
    let passedPushkaraAndD60 = 0;
    let passedSeventhCsl = 0;
    let passedD60Chain = 0;
    let passedCleanHouses78 = 0;
    let passedAllFour = 0;

    const passingSamples = [];

    for (let minute = startMin; minute <= endMin; minute++) {
      totalScanned++;
      const localHours = minute / 60.0;
      const jdUt = julianDay(date.year, date.month, date.day, localHours - location.tzOffsetHours);
      const snapshot = E.computePlanetarySnapshot(jdUt, ayanamshaId);
      const chart = E.computePlacidusChart(snapshot, location.latitude, location.longitude);

      const lagnaLon = chart.ascendantSidereal;
      const lagnaNavamsha = navamshaFromLongitude(lagnaLon);
      const lagnaD60 = d60DeityFromLongitude(lagnaLon);
      const pass1 = lagnaNavamsha.isPushkaraNavamsha && lagnaD60.isSaumya;
      if (pass1) passedPushkaraAndD60++;

      const seventhCuspLon = chart.cusp(7);
      const seventhCuspKp = getKpPosition(seventhCuspLon);
      const seventhCsl = seventhCuspKp.subLord;
      const cslSignification = computeSignifications(chart, seventhCsl);
      const pass2 = cslSignification.signifiesVivahaHouses;
      if (pass2) passedSeventhCsl++;

      const d60Chain = evaluateThreeLayerD60Chain(snapshot, seventhCsl);
      const pass3 = d60Chain.isNonNegative;
      if (pass3) passedD60Chain++;

      const house7Planets = E.PLANET_LIST.filter((p) => chart.planetHouses[p.id] === 7);
      const house8Planets = E.PLANET_LIST.filter((p) => chart.planetHouses[p.id] === 8);
      const hasMaleficIn7Or8 = house7Planets.concat(house8Planets).some((p) => p.isNaturalMalefic);
      const pass4 = !hasMaleficIn7Or8;
      if (pass4) passedCleanHouses78++;

      if (pass1 && pass2 && pass3 && pass4) {
        passedAllFour++;
        passingSamples.push({
          minuteOfDay: minute,
          lagnaDeg: lagnaLon,
          lagnaRashi: lagnaNavamsha.rashi,
          lagnaNavamsha,
          lagnaD60,
          seventhCuspDeg: seventhCuspLon,
          seventhCuspRashi: seventhCuspKp.rashi,
          seventhCsl,
          seventhCslSignification: cslSignification,
          d60Chain,
          house7Planets,
          house8Planets
        });
      }
    }

    const mergedWindows = [];
    if (passingSamples.length > 0) {
      let block = [passingSamples[0]];

      function finalizeBlock(items) {
        if (items.length < minDurationMinutes) return;
        const first = items[0];
        const last = items[items.length - 1];
        const mid = items[Math.floor(items.length / 2)];
        const deityMap = new Map();
        items.forEach((it) => {
          if (!deityMap.has(it.lagnaD60.number)) deityMap.set(it.lagnaD60.number, it.lagnaD60);
        });
        mergedWindows.push({
          startMinuteOfDay: first.minuteOfDay,
          endMinuteOfDay: last.minuteOfDay,
          durationMinutes: items.length,
          startLagnaDeg: first.lagnaDeg,
          endLagnaDeg: last.lagnaDeg,
          lagnaRashi: mid.lagnaRashi,
          lagnaNavamsha: mid.lagnaNavamsha,
          lagnaD60Deities: Array.from(deityMap.values()),
          representativeLagnaD60: mid.lagnaD60,
          seventhCuspDeg: mid.seventhCuspDeg,
          seventhCuspRashi: mid.seventhCuspRashi,
          seventhCsl: mid.seventhCsl,
          seventhCslSignification: mid.seventhCslSignification,
          d60Chain: mid.d60Chain,
          house7Planets: mid.house7Planets,
          house8Planets: mid.house8Planets,
          timeRangeText: `${formatTimeMinutes(first.minuteOfDay)} – ${formatTimeMinutes(last.minuteOfDay)}`,
          lagnaSpanText: `${mid.lagnaRashi.shortCode} ${formatDegMin(first.lagnaDeg % 30.0)}–${formatDegMin(last.lagnaDeg % 30.0)}`
        });
      }

      for (let i = 1; i < passingSamples.length; i++) {
        const curr = passingSamples[i];
        const prev = passingSamples[i - 1];
        if (curr.minuteOfDay === prev.minuteOfDay + 1 && curr.lagnaRashi.id === prev.lagnaRashi.id) {
          block.push(curr);
        } else {
          finalizeBlock(block);
          block = [curr];
        }
      }
      finalizeBlock(block);
    }

    return {
      date,
      location,
      ayanamshaId,
      startHour: safeStart,
      endHour: safeEnd,
      minDurationMinutes,
      windows: mergedWindows,
      diagnostics: {
        totalMinutesScanned: totalScanned,
        passedPushkaraAndD60,
        passedSeventhCsl,
        passedD60Chain,
        passedCleanHouses78,
        passedAllFour
      }
    };
  }

  root.VivahaVedic = {
    RASHIS,
    NAKSHATRAS,
    BPHS_D60_DEITIES,
    rashiById,
    rashiFromLongitude,
    nakshatraById,
    rashiForNakshatraPada,
    nakshatraFromLongitude,
    padaFromLongitude,
    tithiFromLongitudes,
    navamshaFromLongitude,
    d60DeityFromLongitude,
    getKpPosition,
    computeSignifications,
    evaluateThreeLayerD60Chain,
    scanDateRange,
    computeNatalChart,
    evaluateAshtamaShuddhi,
    checkWindowAshtamaLagnaConflicts,
    computeTarabala,
    computeChandrabala,
    evaluateCoupleCompatibility,
    scanMuhurthaWindows,
    statusLabel
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
