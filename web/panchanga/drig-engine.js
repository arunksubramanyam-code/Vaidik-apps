/**
 * Dṛg Gaṇita Engine Provider (Default)
 * Wraps the existing VivahaEphemeris VSOP87 + ELP-2000 calculations completely untouched.
 */
(function (root) {
  'use strict';

  const T = root.ArunodayaPanchangaTypes;
  const E = root.VivahaEphemeris;
  const LT = root.ArunodayaLunarTimes;

  function computeInstant(dateUtcOrJd, observer, ayanamshaId) {
    const jdUt = T.dateToJdUtc(dateUtcOrJd);
    const snap = E.computePlanetarySnapshot(jdUt, ayanamshaId || 'LAHIRI');
    return {
      engineId: T.ENGINE_IDS.DRIG,
      jdUt,
      sunLon: snap.siderealLongitudes.SUN,
      moonLon: snap.siderealLongitudes.MOON,
      rahuLon: snap.siderealLongitudes.RAHU,
      ayanamsha: snap.ayanamshaDeg,
      tropicalSunLon: snap.tropicalSunLon,
      tropicalMoonLon: snap.tropicalMoonLon,
      snapshot: snap
    };
  }

  function computeSolarTimes(dateIso, observer) {
    const { year, month, day } = T.parseDateIso(dateIso);
    const loc = observer || E.LOCATION_PRESETS[0];
    const d = new E.CivilDate(year, month, day);
    const { sunrise, sunset } = E.computeSunriseSunsetLocalHours(d, loc);
    return {
      sunrise: T.localHoursToDate(dateIso, sunrise, loc.tzOffsetHours),
      sunset: T.localHoursToDate(dateIso, sunset, loc.tzOffsetHours),
      sunriseLocalHours: sunrise,
      sunsetLocalHours: sunset
    };
  }

  function computeLunarTimes(dateIso, observer) {
    return LT.computeLunarTimes(dateIso, observer || E.LOCATION_PRESETS[0]);
  }

  root.ArunodayaDrigEngine = {
    id: T.ENGINE_IDS.DRIG,
    isVerified: true,
    isAvailable: true,
    notice: null,
    computeInstant,
    computeSolarTimes,
    computeLunarTimes
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
