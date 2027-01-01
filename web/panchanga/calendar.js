/**
 * Printed Karnataka Wall-Calendar (Kāladarśaka) Two-Pass Engine
 *
 * - Reuses unified Phase 1 engine providers (drig / siddhanta / vakya) & festival rules
 * - Two-pass performance:
 *     1) Grid pass (fast): sunrise-state Tithi, Nakṣatra, Pakṣa, Māsa, Parva flags for
 *        the month + boundary days for Anadhyayana clusters. Topocentric Moonrise is
 *        computed ONLY on candidate Kṛṣṇa Caturthī (19) / Aṣṭamī (23) days where festival
 *        placement depends on Moonrise.
 *     2) Day pass (lazy): full end-times, Rāhukāla/Yamagaṇḍa/Gulika/Abhijit/Varjya,
 *        Saṅkalpa, and Moonrise/Moonset run only when a user opens full Pañcāṅga.
 * - In-memory month cache keyed strictly by:
 *     `${engine}_${tradition}_${monthSystem}_${YYYY-MM}_${lat.toFixed(2)}_${lon.toFixed(2)}`
 */
(function (root) {
  'use strict';

  const T = root.ArunodayaPanchangaTypes;
  const FE = root.ArunodayaFestivalEngine;

  const MONTH_CACHE = new Map();
  let lastLunarCallCount = 0;

  const GREGORIAN_MONTHS_EN = [
    'January', 'February', 'March', 'April', 'May', 'June',
    'July', 'August', 'September', 'October', 'November', 'December'
  ];
  const GREGORIAN_MONTHS_KN = [
    'ಜನವರಿ', 'ಫೆಬ್ರವರಿ', 'ಮಾರ್ಚ್', 'ಏಪ್ರಿಲ್', 'ಮೇ', 'ಜೂನ್',
    'ಜುಲೈ', 'ಆಗಸ್ಟ್', 'ಸೆಪ್ಟೆಂಬರ್', 'ಅಕ್ಟೋಬರ್', 'ನವೆಂಬರ್', 'ಡಿಸೆಂಬರ್'
  ];

  // Short Pakṣa/Tithi codes for compact mobile wall-calendar cells (< 640px)
  const TITHI_SHORT_EN = [
    'Pr.', 'Dv.', 'Tṛ.', 'Ca.', 'Pa.',
    'Ṣa.', 'Sa.', 'Aṣ.', 'Na.', 'Da.',
    'Ek.', 'Dvā.', 'Tr.', 'Ca.d.', 'Pū.',
    'Pr.', 'Dv.', 'Tṛ.', 'Ca.', 'Pa.',
    'Ṣa.', 'Sa.', 'Aṣ.', 'Na.', 'Da.',
    'Ek.', 'Dvā.', 'Tr.', 'Ca.d.', 'Am.'
  ];
  const TITHI_SHORT_KN = [
    'ಪ್ರ', 'ದ್ವಿ', 'ತೃ', 'ಚ', 'ಪಂ',
    'ಷ', 'ಸ', 'ಅ', 'ನ', 'ದ',
    'ಏ', 'ದ್ವಾ', 'ತ್ರ', 'ಚ.ದ', 'ಪೂ',
    'ಪ್ರ', 'ದ್ವಿ', 'ತೃ', 'ಚ', 'ಪಂ',
    'ಷ', 'ಸ', 'ಅ', 'ನ', 'ದ',
    'ಏ', 'ದ್ವಾ', 'ತ್ರ', 'ಚ.ದ', 'ಅಮಾ'
  ];

  function buildCacheKey(engineId, tradition, monthSystem, year, month, location) {
    const ym = `${year}-${String(month).padStart(2, '0')}`;
    const lat = Number(location && location.latitude) || 0;
    const lon = Number(location && location.longitude) || 0;
    return `${engineId}_${tradition}_${monthSystem}_${ym}_${lat.toFixed(2)}_${lon.toFixed(2)}`;
  }

  function resolveEngine(engineId) {
    const id = T.normalizeEngineId(engineId);
    if (id === 'siddhanta' && root.ArunodayaSiddhantaEngine) return root.ArunodayaSiddhantaEngine;
    if (id === 'vakya' && root.ArunodayaVakyaEngine) return root.ArunodayaVakyaEngine;
    return root.ArunodayaDrigEngine;
  }

  function pad2(n) {
    return String(n).padStart(2, '0');
  }

  function daysInMonth(year, month1to12) {
    return new Date(Date.UTC(year, month1to12, 0)).getUTCDate();
  }

  function isoFor(year, month1to12, day) {
    return `${year}-${pad2(month1to12)}-${pad2(day)}`;
  }

  function fmtLocalTime(localHours, lang) {
    if (!Number.isFinite(localHours)) return '';
    const totalMin = ((Math.round(localHours * 60) % 1440) + 1440) % 1440;
    const h24 = Math.floor(totalMin / 60);
    const m = totalMin % 60;
    const h12 = h24 % 12 === 0 ? 12 : h24 % 12;
    const suffix = h24 < 12 ? 'AM' : 'PM';
    return lang === 'en' ? `${h12}:${pad2(m)} ${suffix}` : `${h12}-${pad2(m)} ${suffix}`;
  }

  function tithiAbsFromInst(inst) {
    return Math.max(1, Math.min(30, Math.floor(T.norm360(inst.moonLon - inst.sunLon) / 12.0) + 1));
  }

  function nakIdxFromInst(inst) {
    return Math.max(0, Math.min(26, Math.floor(T.norm360(inst.moonLon) / (360.0 / 27.0))));
  }

  function sunSignFromInst(inst) {
    return Math.max(0, Math.min(11, Math.floor(T.norm360(inst.sunLon) / 30.0)));
  }

  function shortTithiCode(tithiAbs, lang) {
    if (tithiAbs === 15) return lang === 'kn' ? 'ಪೂರ್ಣಿಮಾ' : 'Pūr.';
    if (tithiAbs === 30) return lang === 'kn' ? 'ಅಮಾವಾಸ್ಯೆ' : 'Amā.';
    const isShukla = tithiAbs <= 15;
    if (lang === 'kn') {
      return `${isShukla ? 'ಶು' : 'ಕೃ'}.${TITHI_SHORT_KN[tithiAbs - 1]}`;
    }
    return `${isShukla ? 'Śu.' : 'Kṛ.'}${TITHI_SHORT_EN[tithiAbs - 1]}`;
  }

  const ANADHYAYANA_TITHIS = new Set([1, 8, 14, 15, 16, 23, 29, 30]);
  const YUGADI_KEYS = new Set(['0:1', '1:3', '7:9', '10:15', '5:28']);

  function computeFastDay(dateIso, engine, observer, ayanamshaId) {
    const solar = engine.computeSolarTimes(dateIso, observer);
    const { year, month, day } = T.parseDateIso(dateIso);
    const tz = Number.isFinite(observer && observer.tzOffsetHours) ? observer.tzOffsetHours : 5.5;
    const jd0 = T.julianDayUtc(year, month, day, -tz);
    const jdSr = jd0 + solar.sunriseLocalHours / 24.0;
    const jdSs = jd0 + solar.sunsetLocalHours / 24.0;
    const jdPrad = jdSs + 36.0 / 1440.0;
    // Approximate midnight-ish Nishitha (accurate within ~10m without extra next-sunrise solve)
    const jdNish = jdSs + (24.0 - solar.sunsetLocalHours + solar.sunriseLocalHours) / 48.0;

    const srInst = engine.computeInstant(jdSr, observer, ayanamshaId);
    const ssInst = engine.computeInstant(jdSs, observer, ayanamshaId);
    const pradInst = engine.computeInstant(jdPrad, observer, ayanamshaId);
    const nishInst = engine.computeInstant(jdNish, observer, ayanamshaId);

    const sunSign = sunSignFromInst(srInst);
    const tithiSunrise = tithiAbsFromInst(srInst);
    const tithiSunset = tithiAbsFromInst(ssInst);
    const tithiPradosha = tithiAbsFromInst(pradInst);
    const tithiNishitha = tithiAbsFromInst(nishInst);
    const nakSunrise = nakIdxFromInst(srInst);

    const diff = T.norm360(srInst.moonLon - srInst.sunLon);
    const approxPrevNm = jdSr - diff / 12.190749;
    const approxNextNm = approxPrevNm + 29.53059;
    const prevSign = sunSignFromInst(engine.computeInstant(approxPrevNm, observer, ayanamshaId));
    const nextSign = sunSignFromInst(engine.computeInstant(approxNextNm, observer, ayanamshaId));
    const isAdhikaMasa = prevSign === nextSign;
    const amantaMasaIdx = (prevSign + 1) % 12;

    // Fast Moonrise candidate check: ONLY run topocentric Moonrise when Krishna Chaturthi (19)
    // or Krishna Ashtami (23) touches the day/evening/midnight!
    const isMoonriseCandidate =
      tithiSunrise === 19 || tithiSunset === 19 || tithiNishitha === 19 ||
      tithiSunrise === 23 || tithiSunset === 23 || tithiNishitha === 23;

    let lunar = null;
    let moonriseTithi = null;
    let moonriseNak = null;
    if (isMoonriseCandidate) {
      lastLunarCallCount++;
      lunar = engine.computeLunarTimes(dateIso, observer);
      if (lunar.moonriseJd !== null) {
        const mrInst = engine.computeInstant(lunar.moonriseJd, observer, ayanamshaId);
        moonriseTithi = tithiAbsFromInst(mrInst);
        moonriseNak = nakIdxFromInst(mrInst);
      }
    }

    return {
      dateIso,
      year,
      month,
      day,
      dow: T.dayOfWeekFromIso(dateIso),
      solar,
      lunar,
      sunSign,
      amantaMasaIdx,
      isAdhikaMasa,
      tithiSunrise,
      tithiSunset,
      tithiPradosha,
      tithiNishitha,
      nakSunrise,
      moonriseTithi,
      moonriseNak,
      nishithaHours: (jdNish - jd0) * 24.0,
      pradoshaStartHours: solar.sunsetLocalHours - 0.8,
      pradoshaEndHours: solar.sunsetLocalHours + 1.6,
      isSankranti: false, // filled from day+1
      isAnadhyayana: false, // filled from sunrise tithi + sankranti
      tags: []
    };
  }

  /**
   * Computes (or returns cached) month model for the Karnataka wall-calendar grid.
   */
  function getMonthGrid(year, month1to12, observer, ayanamshaId, options) {
    const opts = options || {};
    const JI = root.ArunodayaJyotishaI18n;
    const lang = JI ? JI.normLang(opts.lang || 'en') : (opts.lang || 'en');
    const engineId = T.normalizeEngineId(opts.engineId);
    const monthSystem = T.normalizeMonthSystem(opts.monthSystem);
    const tradition = T.normalizeJanmashtamiTradition(opts.janmashtamiTradition);
    const loc = observer || { name: 'Bengaluru', latitude: 12.9716, longitude: 77.5946, tzOffsetHours: 5.5 };
    const engine = resolveEngine(engineId);

    const cacheKey = buildCacheKey(engineId, tradition, monthSystem, year, month1to12, loc);
    // Cache is language-neutral for astronomical data; localize names on read so switching script stays instant
    let core = MONTH_CACHE.get(cacheKey);
    let fromCache = true;

    if (!core) {
      fromCache = false;
      lastLunarCallCount = 0;
      const totalDays = daysInMonth(year, month1to12);
      const engineVerified = Boolean(engine && engine.isVerified !== false);

      if (!engineVerified) {
        core = {
          cacheKey,
          year,
          month: month1to12,
          totalDays,
          firstWeekday: T.dayOfWeekFromIso(isoFor(year, month1to12, 1)),
          engineId,
          engineVerified: false,
          engineNotice: (engine && engine.notice) || 'Vākya 248-row Candravākya table pending verified import',
          monthSystem,
          tradition,
          lunarCallCount: 0,
          days: Array.from({ length: totalDays }, (_, idx) => ({
            dateIso: isoFor(year, month1to12, idx + 1),
            day: idx + 1,
            dow: T.dayOfWeekFromIso(isoFor(year, month1to12, idx + 1)),
            markers: [],
            festivals: []
          })),
          highlights: { festivals: [], ekadashis: [], pradoshas: [], sankashtaharas: [], parvas: [], sankrantis: [], anadhyayanaRuns: [] },
          mastheadMeta: { amantaIndices: [], solarIndices: [], gataShali: null, isUttarayana: null, rituIdx: null }
        };
        MONTH_CACHE.set(cacheKey, core);
      } else {
        // Compute boundary window: D-3 .. totalDays+3 for accurate Anadhyayana runs & viddha checks
        const snaps = [];
        for (let offset = -3; offset <= totalDays + 3; offset++) {
          const dt = new Date(Date.UTC(year, month1to12 - 1, 1 + offset));
          const iso = `${dt.getUTCFullYear()}-${pad2(dt.getUTCMonth() + 1)}-${pad2(dt.getUTCDate())}`;
          snaps.push(computeFastDay(iso, engine, loc, ayanamshaId || 'LAHIRI'));
        }
        // Mark Sankranti & Anadhyayana across extended window
        for (let i = 0; i < snaps.length - 1; i++) {
          snaps[i].isSankranti = snaps[i].sunSign !== snaps[i + 1].sunSign;
          snaps[i].isAnadhyayana = ANADHYAYANA_TITHIS.has(snaps[i].tithiSunrise) || snaps[i].isSankranti;
          if (!snaps[i].isAdhikaMasa && YUGADI_KEYS.has(`${snaps[i].amantaMasaIdx}:${snaps[i].tithiSunrise}`)) {
            snaps[i].tags.push('Yugādi');
          }
          if (snaps[i].isSankranti) snaps[i].tags.push('Saṅkrānti');
        }

        const days = [];
        const amantaSet = new Set();
        const solarSet = new Set();
        const highlights = {
          festivals: [],
          ekadashis: [],
          pradoshas: [],
          sankashtaharas: [],
          parvas: [],
          sankrantis: [],
          anadhyayanaRuns: []
        };
        const seenRunStarts = new Set();

        for (let dayNum = 1; dayNum <= totalDays; dayNum++) {
          const idx = dayNum + 2; // 0-based index in snaps where offset=0 is index 3
          const prev = snaps[idx - 1];
          const curr = snaps[idx];
          const next = snaps[idx + 1];
          amantaSet.add(curr.amantaMasaIdx);
          solarSet.add(curr.sunSign);

          const festivals = [];
          const markers = [];

          // Ugadi (handles ksaya Pratipada)
          const isUgadiUdaya = curr.amantaMasaIdx === 0 && !curr.isAdhikaMasa && curr.tithiSunrise === 1;
          const isUgadiKsaya = (curr.amantaMasaIdx === 11 || curr.amantaMasaIdx === 0)
            && next.amantaMasaIdx === 0 && !next.isAdhikaMasa
            && curr.tithiSunrise === 30 && next.tithiSunrise === 2;
          if (isUgadiUdaya || isUgadiKsaya) {
            const f = { id: 'ugadi', tier: 1, titleEn: 'Ugadi', fullEn: 'Chandramana Ugadi', subtitle: isUgadiKsaya ? 'Kṣaya Pratipadā' : 'Sūryodaya' };
            festivals.push(f);
            markers.push({ kind: 'major', glyph: '★', title: 'Ugadi' });
            highlights.festivals.push({ dateIso: curr.dateIso, day: dayNum, ...f });
          }

          // Janmashtami (3 traditions, night Moonrise spanning midnight)
          if ((curr.amantaMasaIdx === 4 && !curr.isAdhikaMasa) || curr.sunSign === 4) {
            let nightMrTithi = curr.moonriseTithi;
            let nightMrNak = curr.moonriseNak;
            let nightMrHours = curr.lunar && curr.lunar.moonriseLocalHours !== null ? curr.lunar.moonriseLocalHours : null;
            if ((!curr.lunar || curr.lunar.moonriseJd === null || curr.lunar.moonriseLocalHours < curr.solar.sunsetLocalHours)
              && next.lunar && next.lunar.moonriseJd !== null && next.lunar.moonriseLocalHours < next.solar.sunriseLocalHours) {
              nightMrTithi = next.moonriseTithi;
              nightMrNak = next.moonriseNak;
              nightMrHours = next.lunar.moonriseLocalHours;
            }
            let matchedSub = null;
            if (tradition === 'smarta' && curr.amantaMasaIdx === 4 && !curr.isAdhikaMasa) {
              const nishMatch = curr.tithiNishitha === 23;
              const fallback = curr.tithiSunrise === 23 && prev.tithiNishitha !== 23 && next.tithiNishitha !== 23;
              if (nishMatch || fallback) matchedSub = nishMatch ? 'Smārta (Niśītha)' : 'Smārta';
            } else if (tradition === 'vaishnava' && curr.amantaMasaIdx === 4 && !curr.isAdhikaMasa && curr.tithiSunrise === 23) {
              matchedSub = 'Vaiṣṇava (Udaya)';
            } else if (tradition === 'madhva_udupi' && curr.sunSign === 4) {
              if (nightMrTithi === 23 && nightMrNak === 3) matchedSub = 'Mādhva–Udupi (Rohiṇī)';
              else if (nightMrTithi === 23 && prev.moonriseTithi !== 23) matchedSub = 'Mādhva–Udupi';
            }
            if (matchedSub) {
              const f = { id: 'janmashtami', tier: 1, titleEn: 'Janmashtami', fullEn: 'Sri Krishna Janmashtami', subtitle: matchedSub, moonriseHours: nightMrHours };
              festivals.push(f);
              markers.push({ kind: 'major', glyph: '★', title: 'Janmashtami' });
              highlights.festivals.push({ dateIso: curr.dateIso, day: dayNum, ...f });
            }
          }

          // Navaratri / Vijayadashami / Deepavali / Mahashivaratri
          if (curr.amantaMasaIdx === 6 && !curr.isAdhikaMasa && curr.tithiSunrise === 1) {
            const f = { id: 'navaratri_start', tier: 1, titleEn: 'Navaratri', fullEn: 'Śārada Navaratri Begins', subtitle: 'Sūryodaya' };
            festivals.push(f);
            markers.push({ kind: 'major', glyph: '★', title: 'Navaratri' });
            highlights.festivals.push({ dateIso: curr.dateIso, day: dayNum, ...f });
          }
          if (curr.amantaMasaIdx === 6 && !curr.isAdhikaMasa && curr.tithiSunrise === 10) {
            const f = { id: 'vijayadashami', tier: 1, titleEn: 'Vijayadashami', fullEn: 'Vijayadashami', subtitle: 'Sūryodaya' };
            festivals.push(f);
            markers.push({ kind: 'major', glyph: '★', title: 'Vijayadashami' });
            highlights.festivals.push({ dateIso: curr.dateIso, day: dayNum, ...f });
          }
          if (curr.amantaMasaIdx === 6 && !curr.isAdhikaMasa && curr.tithiPradosha === 30) {
            const f = { id: 'deepavali', tier: 1, titleEn: 'Deepavali', fullEn: 'Deepavali (Lakshmi Puja)', subtitle: 'Pradoṣa kāla' };
            festivals.push(f);
            markers.push({ kind: 'major', glyph: '★', title: 'Deepavali' });
            highlights.festivals.push({ dateIso: curr.dateIso, day: dayNum, ...f });
          }
          if (curr.amantaMasaIdx === 10 && !curr.isAdhikaMasa && curr.tithiNishitha === 29) {
            const f = { id: 'mahashivaratri', tier: 1, titleEn: 'Maha Shivaratri', fullEn: 'Mahashivaratri', subtitle: 'Niśītha' };
            festivals.push(f);
            markers.push({ kind: 'major', glyph: '★', title: 'Mahashivaratri' });
            highlights.festivals.push({ dateIso: curr.dateIso, day: dayNum, ...f });
          }

          // Ekadashi
          if ((curr.tithiSunrise === 11 && prev.tithiSunrise !== 11) || (curr.tithiSunrise === 26 && prev.tithiSunrise !== 26)) {
            const isShukla = curr.tithiSunrise === 11;
            const f = { id: isShukla ? 'ekadashi_shukla' : 'ekadashi_krishna', tier: 1, titleEn: 'Ekādaśī', fullEn: isShukla ? 'Śukla Ekādaśī' : 'Kṛṣṇa Ekādaśī', subtitle: isShukla ? 'Śukla' : 'Kṛṣṇa' };
            festivals.push(f);
            markers.push({ kind: 'ekadashi', glyph: '◆', title: f.fullEn });
            highlights.ekadashis.push({ dateIso: curr.dateIso, day: dayNum, ...f });
          }

          // Sankashtahara Chaturthi (Moonrise-vyapini Krishna Chaturthi)
          if (curr.moonriseTithi === 19) {
            const isTue = curr.dow === 2;
            const mrHours = curr.lunar && curr.lunar.moonriseLocalHours !== null ? curr.lunar.moonriseLocalHours : null;
            const f = {
              id: isTue ? 'angaraka_sankashtahara' : 'sankashtahara',
              tier: 2,
              titleEn: isTue ? 'Aṅgāraka Saṅkaṣṭ.' : 'Saṅkaṣṭahara',
              fullEn: isTue ? 'Aṅgāraka Saṅkaṣṭahara Chaturthi' : 'Sankashtahara Chaturthi',
              moonriseHours: mrHours,
              isAngaraka: isTue
            };
            festivals.push(f);
            markers.push({ kind: 'sankashtahara', glyph: '☾', title: f.fullEn });
            highlights.sankashtaharas.push({ dateIso: curr.dateIso, day: dayNum, ...f });
          }

          // Pradosha
          if (curr.tithiPradosha === 13 || curr.tithiPradosha === 28) {
            const f = { id: 'pradosha', tier: 2, titleEn: 'Pradoṣa', fullEn: 'Pradoṣa Vrata', subtitle: `${curr.dow === 6 ? 'Śani ' : ''}${curr.dow === 1 ? 'Soma ' : ''}Pradoṣa`.trim() };
            festivals.push(f);
            highlights.pradoshas.push({ dateIso: curr.dateIso, day: dayNum, ...f });
          }

          // Amavasya / Purnima
          if (curr.tithiSunrise === 30) {
            markers.push({ kind: 'amavasya', glyph: '●', title: 'Amāvāsyā' });
            highlights.parvas.push({ dateIso: curr.dateIso, day: dayNum, id: 'amavasya', fullEn: 'Amāvāsyā', glyph: '●' });
          } else if (curr.tithiSunrise === 15) {
            markers.push({ kind: 'purnima', glyph: '○', title: 'Pūrṇimā' });
            highlights.parvas.push({ dateIso: curr.dateIso, day: dayNum, id: 'purnima', fullEn: 'Pūrṇimā', glyph: '○' });
          }

          // Surya Sankranti
          if (curr.isSankranti) {
            markers.push({ kind: 'sankranti', glyph: '✦', title: 'Sūrya Saṅkrānti' });
            highlights.sankrantis.push({ dateIso: curr.dateIso, day: dayNum, id: 'sankranti', fullEn: 'Sūrya Saṅkrānti', nextSignIdx: next.sunSign });
          }

          // Anadhyayana clustering
          let anadhyayana = null;
          if (curr.isAnadhyayana) {
            let lo = idx;
            let hi = idx;
            while (lo > 0 && snaps[lo - 1].isAnadhyayana) lo--;
            while (hi < snaps.length - 1 && snaps[hi + 1].isAnadhyayana) hi++;
            const runLen = hi - lo + 1;
            const label = runLen <= 1 ? 'Anadhyayana'
              : runLen === 2 ? 'Anadhyayana Dwaya'
                : runLen === 3 ? 'Anadhyayana Traya' : `Anadhyayana Chatushtaya${runLen > 4 ? ` (${runLen}d)` : ''}`;
            const startIso = snaps[lo].dateIso;
            const endIso = snaps[hi].dateIso;
            const triggerTithis = Array.from(new Set(snaps.slice(lo, hi + 1).map((s) => FE ? FE.TITHI_NAMES_EN[s.tithiSunrise - 1] : `T${s.tithiSunrise}`)));
            anadhyayana = { runLen, label, startIso, endIso, triggerTithis };
            markers.push({ kind: 'anadhyayana', glyph: '▪', title: label });
            if (!seenRunStarts.has(startIso)) {
              seenRunStarts.add(startIso);
              highlights.anadhyayanaRuns.push({
                startIso,
                endIso,
                day: dayNum,
                runLen,
                label,
                triggerTithis
              });
            }
          }

          days.push({
            dateIso: curr.dateIso,
            day: dayNum,
            dow: curr.dow,
            sunSign: curr.sunSign,
            amantaMasaIdx: curr.amantaMasaIdx,
            isAdhikaMasa: curr.isAdhikaMasa,
            tithiSunrise: curr.tithiSunrise,
            nakSunrise: curr.nakSunrise,
            isSankranti: curr.isSankranti,
            moonriseHours: curr.lunar && curr.lunar.moonriseLocalHours !== null ? curr.lunar.moonriseLocalHours : null,
            festivals,
            markers,
            anadhyayana,
            tags: curr.tags
          });
        }

        const midDay = days[Math.min(14, days.length - 1)];
        const gataShali = month1to12 <= 2 ? year - 79
          : month1to12 >= 5 ? year - 78
            : (midDay.amantaMasaIdx === 0 || midDay.amantaMasaIdx === 1) ? year - 78 : year - 79;

        core = {
          cacheKey,
          year,
          month: month1to12,
          totalDays,
          firstWeekday: T.dayOfWeekFromIso(isoFor(year, month1to12, 1)),
          engineId,
          engineVerified: true,
          engineNotice: null,
          monthSystem,
          tradition,
          lunarCallCount: lastLunarCallCount,
          days,
          highlights,
          mastheadMeta: {
            amantaIndices: Array.from(amantaSet),
            solarIndices: Array.from(solarSet),
            gataShali,
            samvIdx: ((gataShali + 11) % 60 + 60) % 60,
            isUttarayana: midDay.sunSign >= 9 || midDay.sunSign <= 2,
            rituIdx: Math.floor(midDay.amantaMasaIdx / 2)
          }
        };
        MONTH_CACHE.set(cacheKey, core);
      }
    }

    // Attach active-script localized labels without mutating cached core
    const gregMonthName = lang === 'kn' ? GREGORIAN_MONTHS_KN[month1to12 - 1] : GREGORIAN_MONTHS_EN[month1to12 - 1];
    const meta = core.mastheadMeta;
    let overlapLabel = '';
    let samvLine = '';
    if (core.engineVerified && meta.gataShali !== null) {
      const masaArr = monthSystem === 'sauramana'
        ? (T.SAURAMANA_MONTHS[lang] || T.SAURAMANA_MONTHS.en)
        : (JI && (JI.MASAS[lang] || JI.MASAS.en)) || [];
      const indices = monthSystem === 'sauramana' ? meta.solarIndices : meta.amantaIndices;
      overlapLabel = indices.map((i) => masaArr[i] || `M${i + 1}`).join(' – ');
      const samv = JI && JI.samvatsara ? JI.samvatsara(meta.samvIdx, lang) : '';
      const ayana = JI ? JI.ayana(meta.isUttarayana, false, lang) : (meta.isUttarayana ? 'Uttarāyaṇa' : 'Dakṣiṇāyana');
      const ritu = JI ? (JI.RITUS[lang] || JI.RITUS.en)[meta.rituIdx] : '';
      samvLine = [samv, ayana, ritu].filter(Boolean).join(' · ');
    }

    const localizedDays = core.days.map((d) => {
      if (!core.engineVerified) return d;
      const pakshaName = JI ? JI.paksha(d.tithiSunrise <= 15, lang) : (d.tithiSunrise <= 15 ? 'Śukla' : 'Kṛṣṇa');
      const tithiFull = JI && JI.tithiByAbs ? JI.tithiByAbs(d.tithiSunrise, lang) : (FE ? FE.TITHI_NAMES_EN[d.tithiSunrise - 1] : `T${d.tithiSunrise}`);
      const nakName = JI ? JI.nakshatra(d.nakSunrise, lang)[0] : `N${d.nakSunrise + 1}`;
      const localizedFestivals = d.festivals.map((f) => {
        const dictEntry = FE && FE.FESTIVAL_DICT[f.id];
        return {
          ...f,
          title: dictEntry ? FE.localizedTitle(dictEntry, lang) : f.fullEn,
          moonriseLabel: f.moonriseHours !== null && f.moonriseHours !== undefined ? fmtLocalTime(f.moonriseHours, lang) : null
        };
      });
      return {
        ...d,
        shortCode: shortTithiCode(d.tithiSunrise, lang),
        tithiLabel: (d.tithiSunrise === 15 || d.tithiSunrise === 30) ? tithiFull : `${pakshaName} ${tithiFull}`,
        tithiShortFull: tithiFull,
        nakshatraLabel: nakName,
        moonriseLabel: d.moonriseHours !== null && d.moonriseHours !== undefined ? fmtLocalTime(d.moonriseHours, lang) : null,
        festivals: localizedFestivals
      };
    });

    return {
      ...core,
      fromCache,
      lang,
      engineLabel: T.getEngineDisplayName(engineId, lang),
      gregMonthName,
      overlapLabel,
      samvLine,
      days: localizedDays
    };
  }

  function clearCache() {
    MONTH_CACHE.clear();
  }

  function getCacheSize() {
    return MONTH_CACHE.size;
  }

  root.ArunodayaCalendarEngine = {
    getMonthGrid,
    buildCacheKey,
    clearCache,
    getCacheSize,
    shortTithiCode,
    fmtLocalTime
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
