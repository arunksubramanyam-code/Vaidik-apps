/**
 * Classical Sūrya Siddhānta Engine Provider (Mysuru Ontikoppal Pañcāṅga benchmark)
 *
 * Implements genuine classical Sūrya Siddhānta orbital theory:
 *   - Ahargaṇa (elapsed civil days) from Kali Yuga epoch (3102 BCE Feb 17/18, Ujjain midnight)
 *   - Maha Yuga mean motions (Madhya graha) for Sun, Moon, Moon apogee (Mandocca),
 *     Sun apogee, and Rahu (Candra-pāta, retrograde)
 *   - Classical Manda-phala (variable epicycle equation of center) for Sun and Moon
 *   - Classical 54"/yr trepidation ayanāṁśa from 499 CE (Shaka 421) epoch (±27° swing)
 *   - Tunable SIDDHANTA_CONFIG isolated for future calibration against printed
 *     Mysuru Ontikoppal Pañcāṅga editions.
 *
 * Note: Does NOT subtract a Siddhānta ayanāṁśa from Dṛg longitudes. Sun and Moon
 *       longitudes come directly from Sūrya Siddhānta formulas.
 */
(function (root) {
  'use strict';

  const T = root.ArunodayaPanchangaTypes;
  const LT = root.ArunodayaLunarTimes;

  const SIDDHANTA_CONFIG = {
    // Degrees of bīja (empirical) correction — defaults strictly to zero
    bijaCorrections: {
      sun: 0.0,
      moon: 0.0,
      moonApogee: 0.0,
      rahu: 0.0
    },
    // 'center' (disk center at horizon h0 = 0°) | 'upper_limb' (refracted upper limb h0 = -0.8333°)
    sunriseMode: 'center',
    // Ujjain/Laṅkā classical prime meridian longitude (degrees East)
    ujjainLonDeg: 75.768,
    // Classical Kali Yuga epoch: 3102 BCE Feb 18, 00:00 Ujjain (Feb 17 18:56:56 UTC)
    kaliEpochJdUt: 588465.5 - 75.768 / 360.0,
    // Civil days in one Maha Yuga (Sāvana days)
    mahaYugaDays: 1577917828.0,
    // Revolutions per Maha Yuga
    revolutions: {
      sun: 4320000.0,
      moon: 57753336.0,
      moonApogee: 488203.0,
      sunApogee: 387.0,
      rahu: -232238.0
    },
    // Epoch positions (degrees) at Kali Yuga start (traditional Sūrya Siddhānta)
    epochDeg: {
      sun: 0.0,
      moon: 0.0,
      moonApogee: 90.0,
      sunApogee: 77.263,
      rahu: 180.0
    },
    // Classical trepidation ayanāṁśa parameters (Sūrya Siddhānta Ch. 3.9–10)
    trepidationEpochYear: 499.0, // Shaka 421
    trepidationRateArcsecPerYear: 54.0,
    trepidationMaxDeg: 27.0,
    obliquityDeg: 24.0 // Classical Sūrya Siddhānta obliquity (Parama-krānti)
  };

  /**
   * Classical Sūrya Siddhānta trepidation ayanāṁśa (triangle wave ±27° at 54"/yr from 499 CE).
   */
  function computeTrepidationAyanamsha(jdUt) {
    const yearDecimal = 2000.0 + (jdUt - 2451545.0) / 365.2425;
    const rawDeg = (yearDecimal - SIDDHANTA_CONFIG.trepidationEpochYear) * (SIDDHANTA_CONFIG.trepidationRateArcsecPerYear / 3600.0);
    const maxD = SIDDHANTA_CONFIG.trepidationMaxDeg;
    const period = 4.0 * maxD; // 108° equivalent in triangle cycle (7200 yrs)
    let phase = rawDeg % period;
    if (phase < 0.0) phase += period;
    if (phase <= maxD) return phase;
    if (phase <= 3.0 * maxD) return 2.0 * maxD - phase;
    return phase - 4.0 * maxD;
  }

  /**
   * Classical Sūrya Siddhānta Manda-phala equation with odd/even epicycle interpolation.
   * For Sun: P_even = 14°, P_odd = 13°40'
   * For Moon: P_even = 32°, P_odd = 31°40'
   */
  function applyMandaPhala(meanLonDeg, apogeeLonDeg, pEvenDeg, pOddDeg) {
    const anomalyDeg = T.norm360(meanLonDeg - apogeeLonDeg);
    const sinA = T.sinDeg(anomalyDeg);
    const epicycleDeg = pEvenDeg - (pEvenDeg - pOddDeg) * Math.abs(sinA);
    const mandaPhalaDeg = T.asinDeg((epicycleDeg / 360.0) * sinA);
    // Negative sign because anomaly is (mean - apogee), opposite of (apogee - mean)
    return T.norm360(meanLonDeg - mandaPhalaDeg);
  }

  function computeMeanLongitude(ahargana, revPerYuga, epochDeg, bijaDeg) {
    const degPerDay = (revPerYuga * 360.0) / SIDDHANTA_CONFIG.mahaYugaDays;
    return T.norm360(epochDeg + ahargana * degPerDay + (bijaDeg || 0.0));
  }

  function computeInstant(dateUtcOrJd, _observer, _ayanamshaId) {
    const jdUt = T.dateToJdUtc(dateUtcOrJd);
    const ahargana = jdUt - SIDDHANTA_CONFIG.kaliEpochJdUt;
    const r = SIDDHANTA_CONFIG.revolutions;
    const e = SIDDHANTA_CONFIG.epochDeg;
    const b = SIDDHANTA_CONFIG.bijaCorrections;

    // 1. Mean (Madhya) sidereal longitudes directly from Ahargaṇa
    const meanSun = computeMeanLongitude(ahargana, r.sun, e.sun, b.sun);
    const sunApogee = computeMeanLongitude(ahargana, r.sunApogee, e.sunApogee, 0.0);
    const meanMoon = computeMeanLongitude(ahargana, r.moon, e.moon, b.moon);
    const moonApogee = computeMeanLongitude(ahargana, r.moonApogee, e.moonApogee, b.moonApogee);
    const rahuLon = computeMeanLongitude(ahargana, r.rahu, e.rahu, b.rahu);

    // 2. True (Sphuṭa) sidereal longitudes via classical Manda-phala
    const sunLon = applyMandaPhala(meanSun, sunApogee, 14.0, 14.0 - 1.0 / 3.0);
    const moonLon = applyMandaPhala(meanMoon, moonApogee, 32.0, 32.0 - 1.0 / 3.0);

    // 3. Classical Sūrya Siddhānta trepidation ayanāṁśa
    const ayanamsha = computeTrepidationAyanamsha(jdUt);
    const tropicalSunLon = T.norm360(sunLon + ayanamsha);
    const tropicalMoonLon = T.norm360(moonLon + ayanamsha);

    return {
      engineId: T.ENGINE_IDS.SIDDHANTA,
      jdUt,
      ahargana,
      sunLon,
      moonLon,
      rahuLon,
      ayanamsha,
      tropicalSunLon,
      tropicalMoonLon,
      meanSunLon: meanSun,
      meanMoonLon: meanMoon,
      moonApogeeLon: moonApogee
    };
  }

  /**
   * Computes Sunrise & Sunset from Sūrya Siddhānta tropical Sun longitude and
   * SIDDHANTA_CONFIG.sunriseMode ('center' default -> h0 = 0°, 'upper_limb' -> -0.8333°).
   */
  function computeSolarTimes(dateIso, observer) {
    const { year, month, day } = T.parseDateIso(dateIso);
    const loc = observer || { latitude: 12.9716, longitude: 77.5946, tzOffsetHours: 5.5 };
    const tzHours = Number.isFinite(loc.tzOffsetHours) ? loc.tzOffsetHours : 5.5;
    const jdNoonUt = T.julianDayUtc(year, month, day, 12.0 - tzHours);
    const inst = computeInstant(jdNoonUt, loc);

    // Classical solar declination using Sūrya Siddhānta obliquity (24°)
    const eps = SIDDHANTA_CONFIG.obliquityDeg;
    const sunSayana = inst.tropicalSunLon;
    const decDeg = T.asinDeg(T.sinDeg(eps) * T.sinDeg(sunSayana));
    const raDeg = T.norm360(T.atan2Deg(T.cosDeg(eps) * T.sinDeg(sunSayana), T.cosDeg(sunSayana)));
    const meanSunSayana = T.norm360(inst.meanSunLon + inst.ayanamsha);

    // Equation of time (Udayāntara + Bhujāntara combined as mean - RA)
    const eotHours = T.norm180(meanSunSayana - raDeg) / 15.0;
    const h0Deg = SIDDHANTA_CONFIG.sunriseMode === 'upper_limb' ? -0.8333 : 0.0;

    const lat = loc.latitude;
    const cosH0 = (T.sinDeg(h0Deg) - T.sinDeg(lat) * T.sinDeg(decDeg)) / (T.cosDeg(lat) * T.cosDeg(decDeg));
    const h0Hours = T.acosDeg(cosH0) / 15.0;
    const solarNoonLocal = 12.0 + tzHours - loc.longitude / 15.0 - eotHours;
    const sunrise = Math.max(3.0, Math.min(9.5, solarNoonLocal - h0Hours));
    const sunset = Math.max(15.0, Math.min(22.0, solarNoonLocal + h0Hours));

    return {
      sunrise: T.localHoursToDate(dateIso, sunrise, tzHours),
      sunset: T.localHoursToDate(dateIso, sunset, tzHours),
      sunriseLocalHours: sunrise,
      sunsetLocalHours: sunset,
      sunriseMode: SIDDHANTA_CONFIG.sunriseMode
    };
  }

  /**
   * Always returns true local optical sighting Moonrise/Moonset across all 3 engines.
   */
  function computeLunarTimes(dateIso, observer) {
    return LT.computeLunarTimes(dateIso, observer);
  }

  root.ArunodayaSiddhantaEngine = {
    id: T.ENGINE_IDS.SIDDHANTA,
    isVerified: true,
    isAvailable: true,
    notice: null,
    SIDDHANTA_CONFIG,
    computeTrepidationAyanamsha,
    computeInstant,
    computeSolarTimes,
    computeLunarTimes
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
