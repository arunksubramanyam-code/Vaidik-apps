/**
 * Topocentric Moonrise & Moonset Solver
 * Implements Jean Meeus Astronomical Algorithms (2nd Ed., Ch. 47 & Ch. 13/15)
 * including:
 *   - Geocentric lunar longitude, latitude, and Earth-Moon distance (km)
 *   - Horizontal parallax (~54'-61'), atmospheric refraction (34'), semi-diameter (~15'-16')
 *   - Local upper-limb sighting altitude threshold: h0 = pi - refraction - semidiameter
 *   - Clean handling of days with NO Moonrise or NO Moonset (+ next day's Moonrise)
 */
(function (root) {
  'use strict';

  const T = root.ArunodayaPanchangaTypes;
  const EARTH_RADIUS_KM = 6378.14;
  const MOON_RADIUS_KM = 1737.4;
  const REFRACTION_DEG = 34.0 / 60.0; // 34'

  // [D, M, M', F, sigmaL (0.000001 deg), sigmaR (m)]
  const LON_DIST_TERMS = [
    [0, 0, 1, 0, 6288774, -20905355],
    [2, 0, -1, 0, 1274027, -3699111],
    [2, 0, 0, 0, 658314, -2955968],
    [0, 0, 2, 0, 213618, -569925],
    [0, 1, 0, 0, -185116, 48888],
    [0, 0, 0, 2, -114332, -3149],
    [2, 0, -2, 0, 58793, 246158],
    [2, -1, -1, 0, 57066, -152138],
    [2, 0, 1, 0, 53322, -170733],
    [2, -1, 0, 0, 45758, -204586],
    [0, 1, -1, 0, -40923, -129620],
    [1, 0, 0, 0, -34720, 108743],
    [0, 1, 1, 0, -30383, 104755],
    [2, 0, 0, -2, 15327, 10321],
    [0, 0, 1, 2, -12528, 0],
    [0, 0, 1, -2, 10980, 79661],
    [4, 0, -1, 0, 10675, -34782],
    [0, 0, 3, 0, 10034, -23210],
    [4, 0, -2, 0, 8548, -21636],
    [2, 1, -1, 0, -7888, 24208],
    [2, 1, 0, 0, -6766, 30824],
    [1, 0, -1, 0, -5163, -8379],
    [1, 1, 0, 0, 4987, -16675],
    [2, -1, 1, 0, 4036, -12831],
    [2, 0, 2, 0, 3994, -10445],
    [4, 0, 0, 0, 3861, -11650],
    [2, 0, -3, 0, 3665, 14403],
    [0, 1, -2, 0, -2689, -7003],
    [2, 0, -1, 2, -2602, 0],
    [2, -1, -2, 0, 2390, 10056],
    [1, 0, 1, 0, -2348, 6322],
    [2, -2, 0, 0, 2236, -9884]
  ];

  // [D, M, M', F, sigmaB (0.000001 deg)]
  const LAT_TERMS = [
    [0, 0, 0, 1, 5128122],
    [0, 0, 1, 1, 280602],
    [0, 0, 1, -1, 277693],
    [2, 0, 0, -1, 173237],
    [2, 0, -1, 1, 55413],
    [2, 0, -1, -1, 46271],
    [2, 0, 0, 1, 32573],
    [0, 0, 2, 1, 17198],
    [2, 0, 1, -1, 9266],
    [0, 0, 2, -1, 8822],
    [2, -1, 0, -1, 8216],
    [2, 0, -2, -1, 4324],
    [2, 0, 1, 1, 4200],
    [2, 1, 0, -1, -3359],
    [2, -1, -1, 1, 2463],
    [2, -1, 0, 1, 2211],
    [2, -1, -1, -1, 2065],
    [0, 1, -1, -1, -1870],
    [4, 0, -1, -1, 1828],
    [0, 1, 0, 1, -1794]
  ];

  function deltaTSeconds(jdUt) {
    const year = 2000.0 + (jdUt - 2451545.0) / 365.25;
    if (year >= 2005 && year <= 2050) {
      const t = year - 2000.0;
      return 62.92 + 0.32217 * t + 0.005589 * t * t;
    }
    const u = (year - 1820.0) / 100.0;
    return -20.0 + 32.0 * u * u;
  }

  function moonGeocentricEquatorial(jdUt) {
    const jdEt = jdUt + deltaTSeconds(jdUt) / 86400.0;
    const t = (jdEt - 2451545.0) / 36525.0;
    const t2 = t * t;
    const t3 = t2 * t;
    const t4 = t3 * t;

    const lp = T.norm360(218.3164477 + 481267.88123421 * t - 0.0015786 * t2 + t3 / 538841.0 - t4 / 65194000.0);
    const d = T.norm360(297.8501921 + 445267.1114034 * t - 0.0018819 * t2 + t3 / 545868.0 - t4 / 113065000.0);
    const m = T.norm360(357.5291092 + 35999.0502909 * t - 0.0001536 * t2 + t3 / 24490000.0);
    const mp = T.norm360(134.9633964 + 477198.8675055 * t + 0.0087414 * t2 + t3 / 69699.0 - t4 / 14712000.0);
    const f = T.norm360(93.2720950 + 483202.0175233 * t - 0.0036539 * t2 - t3 / 3526000.0 + t4 / 863310000.0);

    const a1 = T.norm360(119.75 + 131.849 * t);
    const a2 = T.norm360(53.09 + 479264.290 * t);
    const a3 = T.norm360(313.45 + 481266.484 * t);
    const e = 1.0 - 0.002516 * t - 0.0000074 * t2;

    let sumL = 0.0;
    let sumR = 0.0;
    for (let i = 0; i < LON_DIST_TERMS.length; i++) {
      const term = LON_DIST_TERMS[i];
      const absM = Math.abs(term[1]);
      const factor = absM === 1 ? e : (absM === 2 ? e * e : 1.0);
      const arg = term[0] * d + term[1] * m + term[2] * mp + term[3] * f;
      sumL += term[4] * factor * T.sinDeg(arg);
      if (term[5] !== 0) sumR += term[5] * factor * T.cosDeg(arg);
    }
    sumL += 3958.0 * T.sinDeg(a1) + 1962.0 * T.sinDeg(lp - f) + 318.0 * T.sinDeg(a2);

    let sumB = 0.0;
    for (let i = 0; i < LAT_TERMS.length; i++) {
      const term = LAT_TERMS[i];
      const absM = Math.abs(term[1]);
      const factor = absM === 1 ? e : (absM === 2 ? e * e : 1.0);
      const arg = term[0] * d + term[1] * m + term[2] * mp + term[3] * f;
      sumB += term[4] * factor * T.sinDeg(arg);
    }
    sumB += -2235.0 * T.sinDeg(lp) + 382.0 * T.sinDeg(a3) + 175.0 * T.sinDeg(a1 - f) + 175.0 * T.sinDeg(a1 + f);

    const lonDeg = T.norm360(lp + sumL / 1000000.0);
    const latDeg = sumB / 1000000.0;
    const distKm = 385000.56 + sumR / 1000.0;

    // Mean obliquity (Meeus Eq. 22.2)
    const epsDeg = 23.43929111 - (46.8150 * t + 0.00059 * t2 - 0.001813 * t3) / 3600.0;
    const sinL = T.sinDeg(lonDeg);
    const cosL = T.cosDeg(lonDeg);
    const sinB = T.sinDeg(latDeg);
    const cosB = T.cosDeg(latDeg);
    const sinE = T.sinDeg(epsDeg);
    const cosE = T.cosDeg(epsDeg);

    const raDeg = T.norm360(T.atan2Deg(sinL * cosE - (sinB / cosB) * sinE, cosL));
    const decDeg = T.asinDeg(sinB * cosE + cosB * sinE * sinL);

    const parallaxDeg = T.asinDeg(EARTH_RADIUS_KM / distKm);
    const semiDiameterDeg = T.asinDeg(MOON_RADIUS_KM / distKm);

    return {
      raDeg,
      decDeg,
      distKm,
      parallaxDeg,
      semiDiameterDeg
    };
  }

  function gmstDeg(jdUt) {
    const t = (jdUt - 2451545.0) / 36525.0;
    return T.norm360(
      280.46061837 +
        360.98564736629 * (jdUt - 2451545.0) +
        0.000387933 * t * t -
        (t * t * t) / 38710000.0
    );
  }

  /**
   * Returns (geocentric_altitude - target_upper_limb_altitude) in degrees.
   * Crossing 0 upward = local optical Moonrise; downward = local optical Moonset.
   */
  function lunarAltitudeResidual(jdUt, latDeg, lonDeg) {
    const eq = moonGeocentricEquatorial(jdUt);
    const lstDeg = T.norm360(gmstDeg(jdUt) + lonDeg);
    const haDeg = T.norm180(lstDeg - eq.raDeg);
    const sinAlt = T.sinDeg(latDeg) * T.sinDeg(eq.decDeg) + T.cosDeg(latDeg) * T.cosDeg(eq.decDeg) * T.cosDeg(haDeg);
    const geoAltDeg = T.asinDeg(sinAlt);
    // Apparent upper limb on horizon: geoAlt + parallax + semiDiameter + refraction = 0
    // => Wait: parallax lowers apparent altitude (topocentric < geocentric), refraction raises it,
    //    upper limb is +semiDiameter above center:
    //    (geoAlt - parallax*cos(alt) + refraction + semiDiameter) = 0
    //    At horizon cos(alt) ≈ 1 => geoAlt = parallax - refraction - semiDiameter
    const h0Deg = eq.parallaxDeg * T.cosDeg(Math.max(0, geoAltDeg)) - REFRACTION_DEG - eq.semiDiameterDeg;
    return {
      residual: geoAltDeg - h0Deg,
      parallaxDeg: eq.parallaxDeg,
      semiDiameterDeg: eq.semiDiameterDeg
    };
  }

  function refineCrossing(loJd, hiJd, isRising, latDeg, lonDeg) {
    let lo = loJd;
    let hi = hiJd;
    for (let i = 0; i < 18; i++) {
      const mid = (lo + hi) * 0.5;
      const val = lunarAltitudeResidual(mid, latDeg, lonDeg).residual;
      if (isRising) {
        if (val < 0) lo = mid; else hi = mid;
      } else {
        if (val >= 0) lo = mid; else hi = mid;
      }
    }
    return (lo + hi) * 0.5;
  }

  function scanDayCrossings(dateIso, observer) {
    const { year, month, day } = T.parseDateIso(dateIso);
    const lat = Number(observer && observer.latitude) || 12.9716;
    const lon = Number(observer && observer.longitude) || 77.5946;
    const tz = Number(observer && observer.tzOffsetHours);
    const tzHours = Number.isFinite(tz) ? tz : 5.5;

    const jdStart = T.julianDayUtc(year, month, day, -tzHours);
    const steps = 144; // 10-minute intervals across 24h local civil day
    const stepDays = 1.0 / steps;

    let moonriseJd = null;
    let moonsetJd = null;
    let prev = lunarAltitudeResidual(jdStart, lat, lon);
    const noonSample = lunarAltitudeResidual(jdStart + 0.5, lat, lon);

    for (let i = 1; i <= steps; i++) {
      const jdCurr = jdStart + i * stepDays;
      const curr = lunarAltitudeResidual(jdCurr, lat, lon);
      if (moonriseJd === null && prev.residual < 0.0 && curr.residual >= 0.0) {
        moonriseJd = refineCrossing(jdCurr - stepDays, jdCurr, true, lat, lon);
      }
      if (moonsetJd === null && prev.residual >= 0.0 && curr.residual < 0.0) {
        moonsetJd = refineCrossing(jdCurr - stepDays, jdCurr, false, lat, lon);
      }
      prev = curr;
    }

    return {
      jdStart,
      moonriseJd,
      moonsetJd,
      moonriseLocalHours: moonriseJd !== null ? (moonriseJd - jdStart) * 24.0 : null,
      moonsetLocalHours: moonsetJd !== null ? (moonsetJd - jdStart) * 24.0 : null,
      horizontalParallaxArcmin: noonSample.parallaxDeg * 60.0,
      semiDiameterArcmin: noonSample.semiDiameterDeg * 60.0,
      refractionArcmin: REFRACTION_DEG * 60.0
    };
  }

  function computeLunarTimes(dateIso, observer) {
    const today = scanDayCrossings(dateIso, observer);
    let nextMoonriseJd = null;
    let nextMoonriseLocalHours = null;
    let nextMoonriseDateIso = null;

    if (today.moonriseJd === null) {
      const nextIso = T.addDaysIso(dateIso, 1);
      const tomorrow = scanDayCrossings(nextIso, observer);
      if (tomorrow.moonriseJd !== null) {
        nextMoonriseJd = tomorrow.moonriseJd;
        nextMoonriseLocalHours = tomorrow.moonriseLocalHours;
        nextMoonriseDateIso = nextIso;
      }
    }

    return {
      moonrise: today.moonriseJd !== null ? T.jdUtcToDate(today.moonriseJd) : null,
      moonset: today.moonsetJd !== null ? T.jdUtcToDate(today.moonsetJd) : null,
      nextMoonrise: nextMoonriseJd !== null ? T.jdUtcToDate(nextMoonriseJd) : null,
      moonriseJd: today.moonriseJd,
      moonsetJd: today.moonsetJd,
      nextMoonriseJd,
      moonriseLocalHours: today.moonriseLocalHours,
      moonsetLocalHours: today.moonsetLocalHours,
      nextMoonriseLocalHours,
      nextMoonriseDateIso,
      horizontalParallaxArcmin: Number(today.horizontalParallaxArcmin.toFixed(1)),
      semiDiameterArcmin: Number(today.semiDiameterArcmin.toFixed(1)),
      refractionArcmin: Number(today.refractionArcmin.toFixed(1)),
      sightingLabel: 'Local sighting time'
    };
  }

  root.ArunodayaLunarTimes = {
    computeLunarTimes,
    moonGeocentricEquatorial,
    lunarAltitudeResidual
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
