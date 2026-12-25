/**
 * Arunodaya Darpana — 2-Tier Shastric Filter + Dosha Nullification Shield (Parihara)
 * Mirrors app/src/main/java/com/example/astrology/ShastricFilterEngine.kt
 * and aligns with ./muhurtha_rules_21.json.
 */
(function (root) {
  'use strict';

  const E = root.VivahaEphemeris;
  const V = root.VivahaVedic;
  const { normalize360, angularSeparation } = E;

  const STRICTLY_EXCLUDED_TITHIS = [1, 4, 6, 8, 12, 14, 15];
  const STRICTLY_EXCLUDED_VARAS = [2, 6]; // Tue, Sat
  const BLOCKED_YOGAS = [1, 17, 19, 27]; // Vishkambha, Vyatipata, Parigha, Vaidhriti
  const SHIELD_GURU_HOUSES = [1, 4, 5, 9, 10]; // Excludes 7th
  const BONUS_BENEFIC_HOUSES = [1, 4, 5, 9, 10];
  const SHOONYA_SOLAR_RASHIS = [2, 5, 8, 11]; // Mithuna, Kanya, Dhanu, Meena
  const SHOONYA_LUNAR_MASAS = ['ashadha', 'bhadrapada', 'pausha', 'pushya', 'chaitra'];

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

  function checkShoonyaMasa(profile, siderealSunLon, masaEn) {
    const sunSignIdx = Math.max(0, Math.min(11, Math.floor(normalize360(siderealSunLon) / 30)));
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
    const rIdx = Math.max(0, Math.min(11, Math.floor(norm / 30)));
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
    const h = ((nav.navamshaRashi.number - nav.rashi.number + 12) % 12) + 1;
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
      snap, chart, tithi, fullPanchanga, participantJanmaLagnas, isVenusRetro
    } = opts;
    const localHour = minuteOfDay / 60;
    const sunSid = snap.siderealLongitudes.SUN;
    const moonSid = snap.siderealLongitudes.MOON;
    const lagnaLon = chart.ascendantSidereal;
    const lagnaRashi = V.rashiFromLongitude(lagnaLon);

    // Tier 1: Hard Blocks
    const tier1 = [];
    if (STRICTLY_EXCLUDED_VARAS.includes(dayOfWeek)) tier1.push('Excluded Vara');
    if (profile.preNoonOnly && minuteOfDay >= 720) tier1.push('Upanayana After Noon');
    const shoonyaMsg = checkShoonyaMasa(profile, sunSid, fullPanchanga.masaEn);
    if (shoonyaMsg) tier1.push(shoonyaMsg);
    if (STRICTLY_EXCLUDED_TITHIS.includes(tithi.pakshaNumber) || tithi.absoluteNumber === 30) {
      tier1.push(`Excluded Tithi (${tithi.name})`);
    }
    tier1.push(...checkSunMoonCombustion(snap, isVenusRetro));
    if (isEclipseProximity(snap)) tier1.push('Grahanotpata (Eclipse)');
    if (isSuryaSankramana(sunSid)) tier1.push('Surya Sankramana (±16 Ghatis)');
    if (BLOCKED_YOGAS.includes(fullPanchanga.yoga.number)) tier1.push(`${fullPanchanga.yoga.en} Yoga`);
    if (fullPanchanga.karana.isVishti) tier1.push('Bhadra (Vishti Karana)');
    if (isDurmuhurtha(dayOfWeek, localHour, sunriseLocal, sunsetLocal)) tier1.push('Durmuhurtha');
    if (isGandanta(moonSid) || isGandanta(lagnaLon)) tier1.push('Gandanta');

    const moonHouse = chart.planetHouses.MOON || (((V.rashiFromLongitude(moonSid).number - lagnaRashi.number + 12) % 12) + 1);
    if ([6, 8, 12].includes(moonHouse)) tier1.push(`Moon in H${moonHouse}`);

    (participantJanmaLagnas || []).forEach(({ label, rashi }) => {
      const eighth = V.RASHIS[(rashi.number - 1 + 7) % 12];
      if (lagnaRashi.number === eighth.number) tier1.push(`Ashtama Lagna (${label})`);
    });

    const h2Mal = E.PLANET_LIST.some((p) => chart.planetHouses[p.id] === 2 && p.isNaturalMalefic);
    const h12Mal = E.PLANET_LIST.some((p) => chart.planetHouses[p.id] === 12 && p.isNaturalMalefic);
    if (h2Mal && h12Mal) tier1.push('Karthari Dosha (H2 & H12)');

    const venusHouse = chart.planetHouses.VENUS || 0;
    if (profile.id === 'VIVAHA' && venusHouse === 6) tier1.push('Bhrigu Shatka (Venus in 6th)');
    const marsHouse = chart.planetHouses.MARS || 0;
    if ((profile.id === 'VIVAHA' || profile.id === 'GRUHA_PRAVESHA') && marsHouse === 8) tier1.push('Kujashtama (Mars in 8th)');

    // Tier 2: Soft Penalties (Cancellable)
    const tier2 = [];
    if (isPapashadvarga(lagnaLon)) tier2.push('Papashadvarga');
    if (isKunavamsa(lagnaLon)) tier2.push('Kunavamsa');
    if (profile.id !== 'VIVAHA') {
      const moonRashi = V.rashiFromLongitude(moonSid);
      const coOcc = E.PLANET_LIST.some((p) => p.id !== 'MOON' &&
        (chart.planetHouses[p.id] === moonHouse || V.rashiFromLongitude(snap.siderealLongitudes[p.id]).number === moonRashi.number));
      if (coOcc) tier2.push('Sagraha Chandra');
    }
    if (isVishaGhatika(moonSid)) tier2.push('Rashi Visha Ghatika');
    if (isEkargala(sunSid, moonSid, fullPanchanga.yoga.number)) tier2.push('Ekargala');
    if (dayOfWeek === 0) tier2.push('Sunday Vara (minor)');

    // Dosha Nullification Shield (Parihara)
    const shields = [];
    const guruHouse = chart.planetHouses.JUPITER || 0;
    const guruSep = angularSeparation(snap.siderealLongitudes.JUPITER, sunSid);
    const guruAfflicted = E.PLANET_LIST.some((p) => chart.planetHouses[p.id] === guruHouse && GURU_AFFLICTION_MALEFICS.includes(p.id));
    if (tier1.length === 0 && SHIELD_GURU_HOUSES.includes(guruHouse) && guruSep >= 11.0 && !guruAfflicted) {
      shields.push(BADGE_GURU_SHIELD);
    }
    const sunHouse = chart.planetHouses.SUN || 0;
    if (tier1.length === 0 && sunHouse === 11) {
      shields.push(BADGE_SURYA_SHIELD);
    }

    const activePenalties = shields.length > 0 ? [] : tier2;
    const clearedPenalties = shields.length > 0 ? tier2 : [];

    // Benefic Score Bonus (Venus or Mercury in 1, 4, 5, 9, 10)
    const bonusBadges = [];
    let bonusScore = 0;
    if (BONUS_BENEFIC_HOUSES.includes(venusHouse)) {
      bonusScore += 2;
      bonusBadges.push(`Shukra H${venusHouse} (+2)`);
    }
    const mercuryHouse = chart.planetHouses.MERCURY || 0;
    if (BONUS_BENEFIC_HOUSES.includes(mercuryHouse)) {
      bonusScore += 2;
      bonusBadges.push(`Budha H${mercuryHouse} (+2)`);
    }

    return {
      tier1Passed: tier1.length === 0,
      tier1Blocks: tier1,
      rawTier2Penalties: tier2,
      activePenalties,
      clearedPenalties,
      shields,
      bonusBadges,
      bonusScore
    };
  }

  root.ArunodayaShastricFilter = {
    STRICTLY_EXCLUDED_TITHIS,
    STRICTLY_EXCLUDED_VARAS,
    BLOCKED_YOGAS,
    SHIELD_GURU_HOUSES,
    BONUS_BENEFIC_HOUSES,
    BADGE_GURU_SHIELD,
    BADGE_SURYA_SHIELD,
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
