/**
 * Arunodaya Darpana — 2-Tier Shastric Filter + Dosha Nullification Shield (Parihara)
 * Mirrors app/src/main/java/com/example/astrology/ShastricFilterEngine.kt
 * and aligns with ./muhurtha_rules_21.json.
 *
 * All Rashi / Lagna comparisons are normalized to numeric indices:
 *   0 = Aries/Mesha .. 11 = Pisces/Meena
 */
(function (root) {
  'use strict';

  const E = root.VivahaEphemeris;
  const V = root.VivahaVedic;
  const { normalize360, angularSeparation } = E;

  const STRICTLY_EXCLUDED_TITHIS = [1, 4, 6, 8, 12, 14, 15];
  const STRICTLY_EXCLUDED_VARAS = [2, 6]; // Tue, Sat
  const BLOCKED_YOGAS = [17, 27]; // Vyatipata, Vaidhriti (Core Tier 1)
  const SOFT_PENALTY_YOGAS = [1, 19]; // Vishkambha, Parigha (Tier 2 minor)
  const SHIELD_GURU_HOUSES = [1, 4, 5, 9, 10]; // Excludes 7th
  const BONUS_BENEFIC_HOUSES = [1, 4, 5, 9, 10];
  const SHOONYA_SOLAR_RASHIS = [2, 5, 8, 11]; // Mithuna, Kanya, Dhanu, Meena
  const SHOONYA_LUNAR_MASAS = ['ashadha', 'bhadrapada', 'pausha', 'pushya', 'chaitra'];

  const ALLOWED_LAGNA_INDICES_BY_PROFILE = {
    VIVAHA: [1, 2, 3, 5, 6, 8, 11],
    NAMAKARANA: [1, 4, 7, 10],
    GRUHA_PRAVESHA: [1, 4, 10],
    ANNA_PRASHANA: [1, 2, 3, 8, 11],
    UPANAYANA: [0, 1, 2, 3, 4, 10, 11],
    GRUHARAMBHA: [0, 1, 3, 4, 6, 10],
    SHOP_OPENING: [1, 2, 4, 5, 6, 8, 10, 11],
    BUSINESS_OPENING: [1, 2, 4, 5, 8, 10, 11],
    NEW_JOB: [0, 1, 2, 3, 4, 5, 6, 8, 9, 10, 11],
    SEEMANTA: [0, 8, 11]
  };

  const RASHI_NAME_TO_INDEX = {
    0: 0, aries: 0, mesha: 0, ari: 0, mesh: 0,
    1: 1, taurus: 1, vrishabha: 1, vrishaba: 1, vrsabha: 1, tau: 1,
    2: 2, gemini: 2, mithuna: 2, mithun: 2, gem: 2,
    3: 3, cancer: 3, karka: 3, karkataka: 3, kark: 3, can: 3,
    4: 4, leo: 4, simha: 4, singha: 4, sinha: 4,
    5: 5, virgo: 5, kanya: 5, vir: 5,
    6: 6, libra: 6, tula: 6, thula: 6, lib: 6,
    7: 7, scorpio: 7, vrishchika: 7, vrischika: 7, vruschika: 7, sco: 7,
    8: 8, sagittarius: 8, dhanu: 8, dhanus: 8, dhanur: 8, sag: 8,
    9: 9, capricorn: 9, makara: 9, makar: 9, cap: 9,
    10: 10, aquarius: 10, kumbha: 10, kumbh: 10, aqu: 10,
    11: 11, pisces: 11, meena: 11, mina: 11, meen: 11, pis: 11
  };

  const DURMUHURTHA_SLOTS = {
    0: [14],
    1: [9, 12],
    2: [4],
    3: [8],
    4: [6, 12],
    5: [4, 9],
    6: [1, 2]
  };

  const NAKSHATRA_VISHA_GHATI_START = [
    50, 24, 30, 40, 14, 21, 30, 20, 32,
    30, 20, 18, 21, 20, 14, 14, 10, 14,
    56, 24, 20, 10, 10, 18, 16, 24, 30
  ];

  const EKARGALA_YOGAS = [6, 9, 10, 13, 15];
  const GURU_AFFLICTION_MALEFICS = ['RAHU', 'KETU', 'SATURN', 'MARS'];

  const BADGE_GURU_SHIELD = 'Protected: Guru in Kendra/Kona (Laksha Dosha Hara)';
  const BADGE_SURYA_SHIELD = 'Protected: Surya in 11th';

  const MALEFIC_SET = new Set(['SUN', 'MARS', 'SATURN', 'RAHU', 'KETU']);

  function normalizeRashiIndex(raw) {
    if (raw === null || raw === undefined) return null;
    if (typeof raw === 'number' && Number.isFinite(raw)) {
      const n = Math.floor(raw);
      return n >= 0 && n <= 11 ? n : null;
    }
    if (typeof raw === 'object') {
      if (typeof raw.number === 'number') return ((raw.number - 1) % 12 + 12) % 12;
      if (raw.id) return normalizeRashiIndex(raw.id);
      if (raw.sanskritName) return normalizeRashiIndex(raw.sanskritName);
      if (raw.englishName) return normalizeRashiIndex(raw.englishName);
    }
    const key = String(raw).trim().toLowerCase().replace(/[^a-z0-9]/g, '');
    if (Object.prototype.hasOwnProperty.call(RASHI_NAME_TO_INDEX, key)) {
      return RASHI_NAME_TO_INDEX[key];
    }
    if (key.length >= 3) {
      const pref = key.slice(0, 3);
      if (Object.prototype.hasOwnProperty.call(RASHI_NAME_TO_INDEX, pref)) {
        return RASHI_NAME_TO_INDEX[pref];
      }
    }
    return null;
  }

  function rashiIndexFromLongitude(siderealLon) {
    return Math.max(0, Math.min(11, Math.floor(normalize360(siderealLon) / 30)));
  }

  function allowedLagnaIndicesFor(profile) {
    const id = profile && profile.id;
    const list = ALLOWED_LAGNA_INDICES_BY_PROFILE[id];
    if (Array.isArray(list)) return list;
    if (profile && Array.isArray(profile.allowedLagnaIndices) && profile.allowedLagnaIndices.length) {
      return profile.allowedLagnaIndices;
    }
    return [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11];
  }

  function checkShoonyaMasa(profile, siderealSunLon, masaEn) {
    const sunSignIdx = rashiIndexFromLongitude(siderealSunLon);
    const allowUpanayana = profile.id === 'UPANAYANA';
    const masaNorm = String(masaEn || '').trim().toLowerCase();

    if (SHOONYA_SOLAR_RASHIS.includes(sunSignIdx)) {
      const isMeena = sunSignIdx === 11;
      if (!(allowUpanayana && isMeena)) {
        const rName = V.RASHIS[sunSignIdx] ? V.RASHIS[sunSignIdx].sanskritName : String(sunSignIdx + 1);
        return `Shoonya Masa (Solar ${rName})`;
      }
    }
    if (SHOONYA_LUNAR_MASAS.includes(masaNorm)) {
      const isChaitra = masaNorm === 'chaitra';
      if (!(allowUpanayana && isChaitra)) {
        return `Shoonya Masa (Lunar ${masaEn})`;
      }
    }
    return null;
  }

  function checkSunMoonCombustion(snap, isVenusRetro) {
    const sun = snap.siderealLongitudes.SUN;
    const guru = snap.siderealLongitudes.JUPITER;
    const shukra = snap.siderealLongitudes.VENUS;
    const blocks = [];
    if (angularSeparation(guru, sun) < 11.0) blocks.push('Guru Asta');
    const shukraLimit = isVenusRetro ? 8.0 : 10.0;
    if (angularSeparation(shukra, sun) < shukraLimit) blocks.push('Shukra Asta');
    return blocks;
  }

  function isEclipseProximity(snap) {
    const sun = snap.siderealLongitudes.SUN;
    const moon = snap.siderealLongitudes.MOON;
    const rahu = snap.siderealLongitudes.RAHU;
    const ketu = snap.siderealLongitudes.KETU;
    const elong = angularSeparation(sun, moon);
    if (elong > 15.0 && elong < 165.0) return false;
    const nodeDist = Math.min(
      angularSeparation(sun, rahu),
      angularSeparation(sun, ketu),
      angularSeparation(moon, rahu),
      angularSeparation(moon, ketu)
    );
    return nodeDist <= 18.0;
  }

  function isSuryaSankramana(siderealSunLon) {
    const deg = normalize360(siderealSunLon) % 30;
    return deg <= 0.27 || deg >= 29.73;
  }

  function isGandanta(siderealLon) {
    const lon = normalize360(siderealLon);
    const span = 30 / 9;
    return [0, 120, 240].some((j) => {
      const d = Math.abs((((lon - j + 180) % 360) + 360) % 360 - 180);
      return d < span;
    });
  }

  function isDurmuhurtha(dow, localHour, sunriseLocal, sunsetLocal) {
    if (localHour < sunriseLocal || localHour >= sunsetLocal) return false;
    const slots = DURMUHURTHA_SLOTS[dow];
    if (!slots) return false;
    const dayLen = Math.max(8, sunsetLocal - sunriseLocal);
    const slotIdx = Math.floor((localHour - sunriseLocal) / (dayLen / 15)) + 1;
    return slots.includes(slotIdx);
  }

  function trimshamshaLord(deg, isOdd) {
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

  function isPapashadvarga(lagnaLon) {
    const norm = normalize360(lagnaLon);
    const rIdx = rashiIndexFromLongitude(norm);
    const deg = norm % 30;
    const isOdd = rIdx % 2 === 0;
    const lordId = (idx) => V.RASHIS[idx].lordId || V.RASHIS[idx].lord.id;

    const d1 = lordId(rIdx);
    const d2 = isOdd ? (deg < 15 ? 'SUN' : 'MOON') : (deg < 15 ? 'MOON' : 'SUN');
    const d3 = lordId((rIdx + (deg < 10 ? 0 : deg < 20 ? 4 : 8)) % 12);
    const d9Nav = V.navamshaFromLongitude(norm);
    const d9 = d9Nav.navamshaLord.id || d9Nav.navamshaRashi.lordId;
    const d12 = lordId((rIdx + Math.min(11, Math.floor(deg / 2.5))) % 12);
    const d30 = trimshamshaLord(deg, isOdd);

    return [d1, d2, d3, d9, d12, d30].filter((id) => MALEFIC_SET.has(id)).length >= 4;
  }

  function isKunavamsa(lagnaLon) {
    const nav = V.navamshaFromLongitude(lagnaLon);
    const nIdx = normalizeRashiIndex(nav.navamshaRashi);
    const rIdx = normalizeRashiIndex(nav.rashi);
    const h = ((nIdx - rIdx + 12) % 12) + 1;
    return h === 6 || h === 8 || h === 12;
  }

  function isVishaGhatika(moonSidLon) {
    const norm = normalize360(moonSidLon);
    const span = 360 / 27;
    const idx = Math.max(0, Math.min(26, Math.floor(norm / span)));
    const elapsedGhatis = ((norm % span) / span) * 60;
    const start = NAKSHATRA_VISHA_GHATI_START[idx];
    return elapsedGhatis >= start && elapsedGhatis <= start + 4;
  }

  function isEkargala(sunSidLon, moonSidLon, yogaNum) {
    if (!EKARGALA_YOGAS.includes(yogaNum)) return false;
    const sunNak = Math.floor(normalize360(sunSidLon) / (360 / 27));
    const moonNak = Math.floor(normalize360(moonSidLon) / (360 / 27));
    return (((moonNak - sunNak + 27) % 27) + 1) % 2 === 1;
  }

  function isVenusRetrograde(snapBefore, snapAfter) {
    const before = snapBefore.siderealLongitudes.VENUS;
    const after = snapAfter.siderealLongitudes.VENUS;
    const delta = ((after - before + 540) % 360) - 180;
    return delta < 0;
  }

  function evaluateWindow(opts) {
    const {
      profile, dayOfWeek, minuteOfDay, sunriseLocal, sunsetLocal,
      snap, chart, tithi, fullPanchanga, participantJanmaLagnas, isVenusRetro,
      enforceAllowedLagna = true
    } = opts;
    const localHour = minuteOfDay / 60;
    const sunSid = snap.siderealLongitudes.SUN;
    const moonSid = snap.siderealLongitudes.MOON;
    const lagnaLon = chart.ascendantSidereal;
    const lagnaIdx = rashiIndexFromLongitude(lagnaLon);
    const moonIdx = rashiIndexFromLongitude(moonSid);
    const allowedLagnas = allowedLagnaIndicesFor(profile);

    // Tier 1: Core Hard Blocks ONLY
    const tier1 = [];
    const blockCodes = [];
    const addBlock = (code, label) => {
      if (!blockCodes.includes(code)) blockCodes.push(code);
      tier1.push(label);
    };

    if (STRICTLY_EXCLUDED_VARAS.includes(dayOfWeek)) addBlock('vara', 'Excluded Vara');
    if (profile.preNoonOnly && minuteOfDay >= 720) addBlock('pre_noon', 'Upanayana After Noon');
    const shoonyaMsg = checkShoonyaMasa(profile, sunSid, fullPanchanga.masaEn);
    if (shoonyaMsg) addBlock('shoonya', shoonyaMsg);
    if (STRICTLY_EXCLUDED_TITHIS.includes(tithi.pakshaNumber) || tithi.absoluteNumber === 30) {
      addBlock('tithi', `Excluded Tithi (${tithi.name})`);
    }
    checkSunMoonCombustion(snap, isVenusRetro).forEach((m) => addBlock('combustion', m));
    if (isEclipseProximity(snap)) addBlock('eclipse', 'Grahanotpata (Eclipse)');
    if (BLOCKED_YOGAS.includes(fullPanchanga.yoga.number)) addBlock('yoga', `${fullPanchanga.yoga.en} Yoga`);
    if (fullPanchanga.karana.isVishti) addBlock('bhadra', 'Bhadra (Vishti Karana)');
    if (enforceAllowedLagna && !allowedLagnas.includes(lagnaIdx)) {
      const rName = V.RASHIS[lagnaIdx] ? V.RASHIS[lagnaIdx].sanskritName : String(lagnaIdx);
      addBlock('lagna_not_allowed', `Lagna not allowed (${rName})`);
    }

    const moonHouse = ((moonIdx - lagnaIdx + 12) % 12) + 1;
    if ([6, 8, 12].includes(moonHouse)) addBlock('moon_6_8_12', `Moon in H${moonHouse}`);

    (participantJanmaLagnas || []).forEach(({ label, rashi }) => {
      const jIdx = normalizeRashiIndex(rashi);
      if (jIdx !== null && lagnaIdx === (jIdx + 7) % 12) {
        addBlock('ashtama_lagna', `Ashtama Lagna (${label})`);
      }
    });

    const venusHouse = chart.planetHouses.VENUS || (((rashiIndexFromLongitude(snap.siderealLongitudes.VENUS) - lagnaIdx + 12) % 12) + 1);
    if (profile.id === 'VIVAHA' && venusHouse === 6) addBlock('bhrigu_shatka', 'Bhrigu Shatka (Venus in 6th)');
    const marsHouse = chart.planetHouses.MARS || (((rashiIndexFromLongitude(snap.siderealLongitudes.MARS) - lagnaIdx + 12) % 12) + 1);
    if ((profile.id === 'VIVAHA' || profile.id === 'GRUHA_PRAVESHA') && marsHouse === 8) addBlock('kujashtama', 'Kujashtama (Mars in 8th)');

    // Slice-trimming flags (NOT full-Lagna rejections)
    const hasDurmuhurthaSlice = isDurmuhurtha(dayOfWeek, localHour, sunriseLocal, sunsetLocal);
    const hasGandantaSlice = isGandanta(moonSid) || isGandanta(lagnaLon);

    // Tier 2: Soft Penalties (Never Hard Block; Cancellable by Shield)
    const tier2 = [];
    const h2Mal = E.PLANET_LIST.some((p) => chart.planetHouses[p.id] === 2 && p.isNaturalMalefic);
    const h12Mal = E.PLANET_LIST.some((p) => chart.planetHouses[p.id] === 12 && p.isNaturalMalefic);
    if (h2Mal && h12Mal) tier2.push('Karthari Dosha (H2 & H12)');
    if (isPapashadvarga(lagnaLon)) tier2.push('Papashadvarga');
    if (isKunavamsa(lagnaLon)) tier2.push('Kunavamsa');
    if (profile.id !== 'VIVAHA') {
      const coOcc = E.PLANET_LIST.some((p) => p.id !== 'MOON' &&
        (chart.planetHouses[p.id] === moonHouse || rashiIndexFromLongitude(snap.siderealLongitudes[p.id]) === moonIdx));
      if (coOcc) tier2.push('Sagraha Chandra');
    }
    if (isVishaGhatika(moonSid)) tier2.push('Rashi Visha Ghatika');
    if (isEkargala(sunSid, moonSid, fullPanchanga.yoga.number)) tier2.push('Ekargala');
    if (SOFT_PENALTY_YOGAS.includes(fullPanchanga.yoga.number)) tier2.push(`${fullPanchanga.yoga.en} Yoga (minor)`);
    if (isSuryaSankramana(sunSid)) tier2.push('Surya Sankramana (minor)');
    if (dayOfWeek === 0) tier2.push('Sunday Vara (minor)');
    (profile.pureHouses || []).forEach((h) => {
      const malInH = E.PLANET_LIST.some((p) => chart.planetHouses[p.id] === h && p.isNaturalMalefic);
      if (malInH) tier2.push(`Sthana Shuddhi H${h} (minor)`);
    });

    // Dosha Nullification Shield (Parihara)
    const shields = [];
    const guruHouse = chart.planetHouses.JUPITER || (((rashiIndexFromLongitude(snap.siderealLongitudes.JUPITER) - lagnaIdx + 12) % 12) + 1);
    const guruSep = angularSeparation(snap.siderealLongitudes.JUPITER, sunSid);
    const guruAfflicted = E.PLANET_LIST.some((p) => chart.planetHouses[p.id] === guruHouse && GURU_AFFLICTION_MALEFICS.includes(p.id));
    if (tier1.length === 0 && SHIELD_GURU_HOUSES.includes(guruHouse) && guruSep >= 11.0 && !guruAfflicted) {
      shields.push(BADGE_GURU_SHIELD);
    }
    const sunHouse = chart.planetHouses.SUN || (((rashiIndexFromLongitude(sunSid) - lagnaIdx + 12) % 12) + 1);
    if (tier1.length === 0 && sunHouse === 11) {
      shields.push(BADGE_SURYA_SHIELD);
    }

    const activePenalties = shields.length > 0 ? [] : tier2;
    const clearedPenalties = shields.length > 0 ? tier2 : [];

    // Benefic Score Bonus
    const bonusBadges = [];
    let bonusScore = 0;
    const mercuryHouse = chart.planetHouses.MERCURY || 0;
    if (profile.id === 'BUSINESS_OPENING') {
      const businessBoostHouses = [1, 4, 5, 7, 9, 10, 11];
      if (businessBoostHouses.includes(mercuryHouse)) {
        bonusScore += 2;
        bonusBadges.push(`Budha H${mercuryHouse} (+2)`);
      }
      if (businessBoostHouses.includes(guruHouse) && guruSep >= 11.0 && !guruAfflicted) {
        bonusScore += 2;
        bonusBadges.push(`Guru H${guruHouse} (+2)`);
      }
      if (BONUS_BENEFIC_HOUSES.includes(venusHouse)) {
        bonusScore += 1;
        bonusBadges.push(`Shukra H${venusHouse} (+1)`);
      }
    } else {
      if (BONUS_BENEFIC_HOUSES.includes(venusHouse)) {
        bonusScore += 2;
        bonusBadges.push(`Shukra H${venusHouse} (+2)`);
      }
      if (BONUS_BENEFIC_HOUSES.includes(mercuryHouse)) {
        bonusScore += 2;
        bonusBadges.push(`Budha H${mercuryHouse} (+2)`);
      }
    }

    return {
      tier1Passed: tier1.length === 0,
      tier1Blocks: tier1,
      blockCodes,
      rawTier2Penalties: tier2,
      activePenalties,
      clearedPenalties,
      shields,
      bonusBadges,
      bonusScore,
      hasGandantaSlice,
      hasDurmuhurthaSlice
    };
  }

  root.ArunodayaShastricFilter = {
    STRICTLY_EXCLUDED_TITHIS,
    STRICTLY_EXCLUDED_VARAS,
    BLOCKED_YOGAS,
    SOFT_PENALTY_YOGAS,
    SHIELD_GURU_HOUSES,
    BONUS_BENEFIC_HOUSES,
    ALLOWED_LAGNA_INDICES_BY_PROFILE,
    BADGE_GURU_SHIELD,
    BADGE_SURYA_SHIELD,
    normalizeRashiIndex,
    rashiIndexFromLongitude,
    allowedLagnaIndicesFor,
    checkShoonyaMasa,
    checkSunMoonCombustion,
    isEclipseProximity,
    isSuryaSankramana,
    isGandanta,
    isDurmuhurtha,
    isPapashadvarga,
    isKunavamsa,
    isVishaGhatika,
    isEkargala,
    isVenusRetrograde,
    evaluateWindow
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
