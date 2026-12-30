/**
 * Automated Pitru Dosha Detection Engine (UI-Only Practitioner Alert)
 * Computes Strong / Moderate / Mild indicators from Rashi placements, exact planetary
 * degrees, house placements, Parashari aspects, and Jupiter mitigation.
 * Strictly excluded from all PDF and print exports.
 */
(function (root) {
  'use strict';

  const SIGN_LORDS = [
    'MARS', 'VENUS', 'MERCURY', 'MOON', 'SUN', 'MERCURY',
    'VENUS', 'MARS', 'JUPITER', 'SATURN', 'SATURN', 'JUPITER'
  ];

  const DEBILITATION_SIGN = {
    SUN: 6, MOON: 7, MARS: 3, MERCURY: 11, JUPITER: 9, VENUS: 5, SATURN: 0
  };

  const PLANET_LABELS = {
    SUN: 'Sun', MOON: 'Moon', MARS: 'Mars', MERCURY: 'Mercury',
    JUPITER: 'Jupiter', VENUS: 'Venus', SATURN: 'Saturn', RAHU: 'Rahu', KETU: 'Ketu'
  };

  const DUSTHANA_HOUSES = new Set([6, 8, 12]);
  const STRONG_NODE_HOUSES = new Set([1, 5, 8, 9, 12]);
  const NATURAL_MALEFICS = ['SATURN', 'MARS', 'RAHU', 'KETU'];
  const HEAVY_AFFLICTORS = ['RAHU', 'KETU', 'SATURN'];

  function norm360(deg) {
    const r = Number(deg) % 360;
    return r < 0 ? r + 360 : r;
  }

  function signOf(deg) {
    return Math.max(0, Math.min(11, Math.floor(norm360(deg) / 30)));
  }

  function angularSep(a, b) {
    const diff = Math.abs(norm360(a) - norm360(b)) % 360;
    return diff > 180 ? 360 - diff : diff;
  }

  function houseOf(signIdx, lagnaSignIdx) {
    return ((signIdx - lagnaSignIdx + 12) % 12) + 1;
  }

  function ordinal(n) {
    if (n === 1) return '1st';
    if (n === 2) return '2nd';
    if (n === 3) return '3rd';
    return `${n}th`;
  }

  function aspectOffsets(planetId) {
    if (planetId === 'SATURN') return [2, 6, 9];          // 3rd, 7th, 10th
    if (planetId === 'MARS') return [3, 6, 7];            // 4th, 7th, 8th
    if (planetId === 'JUPITER' || planetId === 'RAHU' || planetId === 'KETU') {
      return [4, 6, 8];                                   // 5th, 7th, 9th
    }
    return [6];                                           // 7th
  }

  function planetAspectsSign(planetId, fromSign, targetSign) {
    const delta = (targetSign - fromSign + 12) % 12;
    return aspectOffsets(planetId).includes(delta);
  }

  function findAfflictionsOnSign(targetSign, planetSignMap, afflictors) {
    const occ = [];
    const asp = [];
    for (const pid of afflictors) {
      const pSign = planetSignMap[pid];
      if (pSign === undefined) continue;
      if (pSign === targetSign) occ.push(pid);
      else if (planetAspectsSign(pid, pSign, targetSign)) asp.push(pid);
    }
    return { occ, asp, isAfflicted: occ.length > 0 || asp.length > 0 };
  }

  function findAfflictionsOnPlanet(targetId, planetSignMap, afflictors) {
    const targetSign = planetSignMap[targetId];
    if (targetSign === undefined) return { occ: [], asp: [], isAfflicted: false };
    const occ = [];
    const asp = [];
    for (const pid of afflictors) {
      if (pid === targetId) continue;
      const pSign = planetSignMap[pid];
      if (pSign === undefined) continue;
      if (pSign === targetSign) occ.push(pid);
      else if (planetAspectsSign(pid, pSign, targetSign)) asp.push(pid);
    }
    return { occ, asp, isAfflicted: occ.length > 0 || asp.length > 0 };
  }

  function formatNames(ids) {
    return ids.map((id) => PLANET_LABELS[id] || id).join('/');
  }

  /**
   * @param {Object} input
   * @param {number} input.lagnaRashiNumber 1..12
   * @param {Object<string, number>} input.longitudesDeg map planetId -> sidereal longitude 0..360
   * @param {Object<string, number>} [input.rashiNumbers] optional fallback map planetId -> 1..12
   */
  function evaluatePitruDosha(input) {
    const lagnaSign = Math.max(0, Math.min(11, (Number(input.lagnaRashiNumber) || 1) - 1));
    const lonMap = input.longitudesDeg || {};
    const rashiMap = input.rashiNumbers || {};
    const signMap = {};

    Object.keys(PLANET_LABELS).forEach((pid) => {
      if (Number.isFinite(lonMap[pid])) {
        signMap[pid] = signOf(lonMap[pid]);
      } else if (Number.isFinite(rashiMap[pid])) {
        signMap[pid] = Math.max(0, Math.min(11, Math.floor(rashiMap[pid]) - 1));
      }
    });

    const strongReasons = [];
    const moderateReasons = [];
    const mildReasons = [];
    const strongItems = [];
    const moderateItems = [];
    const mildItems = [];

    const hasExactLon = (a, b) => Number.isFinite(lonMap[a]) && Number.isFinite(lonMap[b]);

    const sunSign = signMap.SUN;
    const moonSign = signMap.MOON;
    const saturnSign = signMap.SATURN;
    const jupSign = signMap.JUPITER;
    const sunHouse = sunSign !== undefined ? houseOf(sunSign, lagnaSign) : null;

    const ninthSign = (lagnaSign + 8) % 12;
    const ninthLord = SIGN_LORDS[ninthSign];
    const ninthLordSign = signMap[ninthLord];
    const ninthLordHouse = ninthLordSign !== undefined ? houseOf(ninthLordSign, lagnaSign) : null;

    const fifthSign = (lagnaSign + 4) % 12;
    const fifthLord = SIGN_LORDS[fifthSign];

    // Check Sun–Rahu / Sun–Ketu conjunctions
    let sunNodeStrongTriggered = false;
    for (const node of ['RAHU', 'KETU']) {
      if (sunSign !== undefined && signMap[node] === sunSign) {
        const orb = hasExactLon('SUN', node) ? angularSep(lonMap.SUN, lonMap[node]) : null;
        const hText = sunHouse ? `${ordinal(sunHouse)} house` : 'same Rashi';
        if (orb !== null && orb <= 10.0) {
          sunNodeStrongTriggered = true;
          const orbFixed = orb.toFixed(1);
          strongReasons.push(`Sun–${PLANET_LABELS[node]} in ${hText} (${orbFixed}° orb)`);
          strongItems.push({ key: 'SUN_NODE_TIGHT', node, house: sunHouse || 0, orb: orbFixed });
        } else {
          const orbFixed = orb !== null ? orb.toFixed(1) : '';
          const orbNote = orbFixed ? ` (${orbFixed}° orb)` : '';
          moderateReasons.push(`Sun–${PLANET_LABELS[node]} in same Rashi, ${hText}${orbNote}`);
          moderateItems.push({ key: 'SUN_NODE_WIDE', node, house: sunHouse || 0, orb: orbFixed });
        }
      }
    }

    // 9th house occupants (Rahu, Ketu, Saturn) & 9th lord affliction
    const ninthHeavyOcc = HEAVY_AFFLICTORS.filter((pid) => signMap[pid] === ninthSign);
    const ninthLordHeavyAff = findAfflictionsOnPlanet(ninthLord, signMap, HEAVY_AFFLICTORS);
    const ninthLordDebilitated = ninthLordSign !== undefined && DEBILITATION_SIGN[ninthLord] === ninthLordSign;
    const ninthLordDusthana = ninthLordHouse !== null && DUSTHANA_HOUSES.has(ninthLordHouse);
    const ninthLordAnyAfflicted = ninthLordHeavyAff.isAfflicted || ninthLordDebilitated || ninthLordDusthana;

    if (ninthHeavyOcc.length > 0 && ninthLordAnyAfflicted) {
      const affDetails = [];
      if (ninthLordHeavyAff.occ.length > 0) affDetails.push(`conjunct ${formatNames(ninthLordHeavyAff.occ)}`);
      if (ninthLordHeavyAff.asp.length > 0) affDetails.push(`aspected by ${formatNames(ninthLordHeavyAff.asp)}`);
      if (ninthLordDebilitated) affDetails.push('debilitated');
      if (ninthLordDusthana) affDetails.push(`in ${ordinal(ninthLordHouse)} house`);
      strongReasons.push(
        `${formatNames(ninthHeavyOcc)} in 9th house & 9th lord (${PLANET_LABELS[ninthLord]}) ${affDetails.join(', ')}`
      );
      strongItems.push({
        key: 'NINTH_HEAVY_AND_LORD',
        occ: ninthHeavyOcc.slice(),
        lord: ninthLord,
        aff: {
          occ: ninthLordHeavyAff.occ.slice(),
          asp: ninthLordHeavyAff.asp.slice(),
          debilitated: ninthLordDebilitated,
          house: ninthLordDusthana ? ninthLordHouse : null
        }
      });
    } else {
      if (ninthHeavyOcc.length > 0) {
        moderateReasons.push(`${formatNames(ninthHeavyOcc)} placed in 9th house`);
        moderateItems.push({ key: 'NINTH_HEAVY_ONLY', occ: ninthHeavyOcc.slice() });
      }
      if (ninthLordHeavyAff.isAfflicted) {
        const parts = [];
        if (ninthLordHeavyAff.occ.length > 0) parts.push(`conjunct ${formatNames(ninthLordHeavyAff.occ)}`);
        if (ninthLordHeavyAff.asp.length > 0) parts.push(`aspected by ${formatNames(ninthLordHeavyAff.asp)}`);
        moderateReasons.push(`9th lord (${PLANET_LABELS[ninthLord]}) ${parts.join(' & ')}`);
        moderateItems.push({
          key: 'NINTH_LORD_AFF_ONLY',
          lord: ninthLord,
          aff: { occ: ninthLordHeavyAff.occ.slice(), asp: ninthLordHeavyAff.asp.slice(), debilitated: false, house: null }
        });
      }
    }

    // Sun in 8th or 12th house AND conjunct/aspected by Saturn
    if (sunSign !== undefined && saturnSign !== undefined && (sunHouse === 8 || sunHouse === 12)) {
      const satConjSun = saturnSign === sunSign;
      const satAspSun = !satConjSun && planetAspectsSign('SATURN', saturnSign, sunSign);
      if (satConjSun || satAspSun) {
        moderateReasons.push(
          `Sun in ${ordinal(sunHouse)} house ${satConjSun ? 'conjunct' : 'aspected by'} Saturn`
        );
        moderateItems.push({ key: 'SUN_SATURN_DUSTHANA', house: sunHouse, conj: satConjSun });
      }
    }

    // Classical Pitru Shapa: 5th house / 5th lord AND Sun simultaneously afflicted by natural malefics
    const fifthHouseAff = findAfflictionsOnSign(fifthSign, signMap, NATURAL_MALEFICS);
    const fifthLordAff = findAfflictionsOnPlanet(fifthLord, signMap, NATURAL_MALEFICS);
    const sunMalAff = findAfflictionsOnPlanet('SUN', signMap, NATURAL_MALEFICS);
    if ((fifthHouseAff.isAfflicted || fifthLordAff.isAfflicted) && sunMalAff.isAfflicted) {
      const fifthLabel = fifthHouseAff.isAfflicted ? '5th house' : `5th lord (${PLANET_LABELS[fifthLord]})`;
      moderateReasons.push(
        `Pitru Shapa: ${fifthLabel} & Sun both afflicted by natural malefics`
      );
      moderateItems.push({ key: 'PITRU_SHAPA', fifthIsHouse: fifthHouseAff.isAfflicted, fifthLord });
    }

    // Mild Indicators
    for (const node of ['RAHU', 'KETU']) {
      if (moonSign !== undefined && signMap[node] === moonSign) {
        const orbFixed = hasExactLon('MOON', node) ? angularSep(lonMap.MOON, lonMap[node]).toFixed(1) : '';
        const orb = orbFixed ? ` (${orbFixed}° orb)` : '';
        mildReasons.push(`Moon–${PLANET_LABELS[node]} conjunction (lineage indicator)${orb}`);
        mildItems.push({ key: 'MOON_NODE', node, orb: orbFixed });
      }
    }

    const ninthLordHasMalConj = findAfflictionsOnPlanet(ninthLord, signMap, HEAVY_AFFLICTORS).occ.length > 0;
    if (ninthLordDusthana && !ninthLordHasMalConj && !(ninthHeavyOcc.length > 0 && ninthLordAnyAfflicted)) {
      mildReasons.push(`9th lord (${PLANET_LABELS[ninthLord]}) in ${ordinal(ninthLordHouse)} house (Dusthana)`);
      mildItems.push({ key: 'NINTH_LORD_DUSTHANA', lord: ninthLord, house: ninthLordHouse });
    }

    // Determine raw severity
    let rawSeverity = 'NONE';
    if (strongReasons.length > 0) rawSeverity = 'STRONG';
    else if (moderateReasons.length > 0) rawSeverity = 'MODERATE';
    else if (mildReasons.length > 0) rawSeverity = 'MILD';

    const reasons = [...strongReasons, ...moderateReasons, ...mildReasons];
    const reasonItems = [...strongItems, ...moderateItems, ...mildItems];
    const detected = rawSeverity !== 'NONE';

    // Jupiter Mitigation Rule: occupies or aspects (5th, 7th, 9th) the 9th house, 9th lord, or Sun
    let mitigatedByJupiter = false;
    const jupTargets = [];
    const jupTargetItems = [];
    if (detected && jupSign !== undefined) {
      const jupCovers = (targetSign) =>
        targetSign !== undefined && (jupSign === targetSign || planetAspectsSign('JUPITER', jupSign, targetSign));
      if (jupCovers(ninthSign)) {
        jupTargets.push('9th house');
        jupTargetItems.push({ type: 'NINTH_HOUSE' });
      }
      if (ninthLord !== 'JUPITER' && jupCovers(ninthLordSign)) {
        jupTargets.push(`9th lord (${PLANET_LABELS[ninthLord]})`);
        jupTargetItems.push({ type: 'NINTH_LORD', lord: ninthLord });
      }
      if (jupCovers(sunSign)) {
        jupTargets.push('Sun');
        jupTargetItems.push({ type: 'SUN' });
      }
      if (jupTargets.length > 0) {
        mitigatedByJupiter = true;
      }
    }

    let severity = rawSeverity;
    if (mitigatedByJupiter) {
      if (rawSeverity === 'STRONG') severity = 'MODERATE';
      else if (rawSeverity === 'MODERATE') severity = 'MILD';
      reasons.push(`Mitigated by Jupiter's aspect (${jupTargets.join(', ')})`);
      reasonItems.push({ key: 'MITIGATED_BY_JUPITER', targets: jupTargetItems });
    }

    const severityLabel =
      severity === 'STRONG' ? 'Strong'
        : severity === 'MODERATE' ? 'Moderate'
          : severity === 'MILD' ? 'Mild' : 'None';

    return {
      detected,
      rawSeverity,
      severity,
      severityLabel,
      mitigatedByJupiter,
      jupiterTargets: jupTargets,
      summary: reasons[0] || '',
      reasons,
      reasonItems,
      strongCount: strongReasons.length,
      moderateCount: moderateReasons.length,
      mildCount: mildReasons.length,
      sunNodeStrongTriggered
    };
  }

  root.evaluatePitruDosha = evaluatePitruDosha;
  root.ArunodayaPitruDosha = { evaluate: evaluatePitruDosha };
})(typeof globalThis !== 'undefined' ? globalThis : window);
