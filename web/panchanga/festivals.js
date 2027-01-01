/**
 * 3-Tier Festival, Vrata & Anadhyayana Banner Engine
 *
 * - Multilingual dictionary (kn, te, sa_deva, en) — NEVER passed through scriptConverter
 * - Evaluates a D-1 / D / D+1 window for viddha checks & D-3..D+3 for Anadhyayana clusters
 * - Tier 1 (Hero Banner — max 1): Ugadi, Janmashtami, Navaratri, Vijayadashami, Deepavali,
 *                                Mahashivaratri, Ekadashi
 * - Tier 2 (Vrata / Parva Pills): Sankashtahara Chaturthi (incl. Angaraka), Pradosha,
 *                                 Masa Shivaratri, Amavasya, Purnima, Surya Sankranti
 * - Tier 3 (Notice Strip): Anadhyayana (1), Anadhyayana Dwaya (2), Traya (3), Chatushtaya (4+)
 */
(function (root) {
  'use strict';

  const T = root.ArunodayaPanchangaTypes;

  const FESTIVAL_DICT = Object.freeze({
    ugadi: {
      id: 'ugadi', tier: 1, category: 'festival',
      en: 'Chandramana Ugadi', kn: 'ಚಂದ್ರಮಾನ ಯುಗಾದಿ', te: 'చాంద్రమాన ఉగాది', sa_deva: 'चान्द्रमान युगादिः',
      ruleNote: 'Chaitra Śukla Pratipadā at sunrise (Dharmasindhu; skips Adhika Caitra).'
    },
    janmashtami: {
      id: 'janmashtami', tier: 1, category: 'festival',
      en: 'Sri Krishna Janmashtami', kn: 'ಶ್ರೀ ಕೃಷ್ಣ ಜನ್ಮಾಷ್ಟಮಿ', te: 'శ్రీ కృష్ణ జన్మాష్టమి', sa_deva: 'श्रीकृष्णजन्माष्टमी',
      ruleNote: 'Evaluated per selected tradition (Smārta Niśītha / Vaiṣṇava Udaya / Mādhva–Udupi).'
    },
    navaratri_start: {
      id: 'navaratri_start', tier: 1, category: 'festival',
      en: 'Śārada Navaratri Begins', kn: 'ಶಾರದಾ ನವರಾತ್ರಿ ಆರಂಭ', te: 'శారదా నవరాత్రి ప్రారంభం', sa_deva: 'शारदनवरात्रारम्भः',
      ruleNote: 'Āśvayuja Śukla Pratipadā at sunrise.'
    },
    vijayadashami: {
      id: 'vijayadashami', tier: 1, category: 'festival',
      en: 'Vijayadashami', kn: 'ವಿಜಯದಶಮಿ', te: 'విజయదశమి', sa_deva: 'विजयादशमी',
      ruleNote: 'Āśvayuja Śukla Daśamī at sunrise.'
    },
    deepavali: {
      id: 'deepavali', tier: 1, category: 'festival',
      en: 'Deepavali (Lakshmi Puja)', kn: 'ದೀಪಾವಳಿ (ಲಕ್ಷ್ಮೀ ಪೂಜೆ)', te: 'దీపావళి (లక్ష్మీ పూజ)', sa_deva: 'दीपावलिः (लक्ष्मीपूजा)',
      ruleNote: 'Āśvayuja Amāvāsyā overlapping Pradoṣa kāla.'
    },
    mahashivaratri: {
      id: 'mahashivaratri', tier: 1, category: 'festival',
      en: 'Mahashivaratri', kn: 'ಮಹಾಶಿವರಾತ್ರಿ', te: 'మహాశివరాత్రి', sa_deva: 'महाशिवरात्रिः',
      ruleNote: 'Māgha Kṛṣṇa Caturdaśī overlapping Niśītha.'
    },
    ekadashi_shukla: {
      id: 'ekadashi_shukla', tier: 1, category: 'vrata',
      en: 'Śukla Ekādaśī', kn: 'ಶುಕ್ಲ ಏಕಾದಶಿ', te: 'శుక్ల ఏకాదశి', sa_deva: 'शुक्ल एकादशी',
      ruleNote: 'Śukla Pakṣa Ekādaśī at sunrise (Fasting & Harivāsara vrata).'
    },
    ekadashi_krishna: {
      id: 'ekadashi_krishna', tier: 1, category: 'vrata',
      en: 'Kṛṣṇa Ekādaśī', kn: 'ಕೃಷ್ಣ ಏಕಾದಶಿ', te: 'కృష్ణ ఏకాదశి', sa_deva: 'कृष्ण एकादशी',
      ruleNote: 'Kṛṣṇa Pakṣa Ekādaśī at sunrise (Fasting & Harivāsara vrata).'
    },
    sankashtahara: {
      id: 'sankashtahara', tier: 2, category: 'vrata',
      en: 'Sankashtahara Chaturthi', kn: 'ಸಂಕಷ್ಟಹರ ಚತುರ್ಥಿ', te: 'సంకష్టహర చతుర్థి', sa_deva: 'सङ्कष्टहरचतुर्थी',
      ruleNote: 'Kṛṣṇa Caturthī prevailing at local Moonrise (Chandrodaya).'
    },
    angaraka_sankashtahara: {
      id: 'angaraka_sankashtahara', tier: 2, category: 'vrata',
      en: 'Aṅgāraka Saṅkaṣṭahara Chaturthi', kn: 'ಅಂಗಾರಕ ಸಂಕಷ್ಟಹರ ಚತುರ್ಥಿ', te: 'అంగారక సంకష్టహర చతుర్థి', sa_deva: 'अङ्गारकसङ्कष्टहरचतुर्थी',
      ruleNote: 'Tuesday Kṛṣṇa Caturthī prevailing at local Moonrise (Chandrodaya).'
    },
    pradosha: {
      id: 'pradosha', tier: 2, category: 'vrata',
      en: 'Pradoṣa Vrata', kn: 'ಪ್ರದೋಷ ವ್ರತ', te: 'ప్రదోష వ్రతం', sa_deva: 'प्रदोषव्रतम्',
      ruleNote: 'Trayodaśī overlapping sunset-centered Pradoṣa kāla.'
    },
    masa_shivaratri: {
      id: 'masa_shivaratri', tier: 2, category: 'vrata',
      en: 'Māsa Śivarātri', kn: 'ಮಾಸ ಶಿವರಾತ್ರಿ', te: 'మాస శివరాత్రి', sa_deva: 'मासशिवरात्रिः',
      ruleNote: 'Kṛṣṇa Caturdaśī prevailing at Niśītha.'
    },
    amavasya: {
      id: 'amavasya', tier: 2, category: 'parva',
      en: 'Amāvāsyā', kn: 'ಅಮಾವಾಸ್ಯೆ', te: 'అమావాస్య', sa_deva: 'अमावास्या',
      ruleNote: 'New Moon day (Pitṛ tarpaṇa / Parva).'
    },
    purnima: {
      id: 'purnima', tier: 2, category: 'parva',
      en: 'Pūrṇimā', kn: 'ಪೂರ್ಣಿಮಾ', te: 'పూర్ణిమ', sa_deva: 'पूर्णिमा',
      ruleNote: 'Full Moon day (Satyanārāyaṇa / Parva).'
    },
    sankranti: {
      id: 'sankranti', tier: 2, category: 'parva',
      en: 'Sūrya Saṅkrānti', kn: 'ಸೂರ್ಯ ಸಂಕ್ರಾಂತಿ', te: 'సూర్య సంక్రాంతి', sa_deva: 'सूर्यसंक्रान्तिः',
      ruleNote: 'Sun transits into the next sidereal rāśi.'
    },
    anadhyayana_1: {
      id: 'anadhyayana_1', tier: 3, category: 'anadhyayana',
      en: 'Anadhyayana', kn: 'ಅನಧ್ಯಯನ', te: 'అనధ్యయనం', sa_deva: 'अनध्ययनम्',
      ruleNote: 'Pauses new Vedic study under a guru (nitya-karma & personal revision continue).'
    },
    anadhyayana_2: {
      id: 'anadhyayana_2', tier: 3, category: 'anadhyayana',
      en: 'Anadhyayana Dwaya', kn: 'ಅನಧ್ಯಯನ ದ್ವಯ', te: 'అనధ్యయన ద్వయం', sa_deva: 'अनध्ययनद्वयम्',
      ruleNote: '2 consecutive Anadhyayana days. Pauses new Vedic study under a guru (not nitya-karma).'
    },
    anadhyayana_3: {
      id: 'anadhyayana_3', tier: 3, category: 'anadhyayana',
      en: 'Anadhyayana Traya', kn: 'ಅನಧ್ಯಯನ ತ್ರಯ', te: 'అనధ్యయన త్రయం', sa_deva: 'अनध्ययनत्रयम्',
      ruleNote: '3 consecutive Anadhyayana days. Pauses new Vedic study under a guru (not nitya-karma).'
    },
    anadhyayana_4: {
      id: 'anadhyayana_4', tier: 3, category: 'anadhyayana',
      en: 'Anadhyayana Chatushtaya', kn: 'ಅನಧ್ಯಯನ ಚತುಷ್ಟಯ', te: 'అనధ్యయన చతుష్టయం', sa_deva: 'अनध्ययनचतुष्टयम्',
      ruleNote: '4 consecutive Anadhyayana days. Pauses new Vedic study under a guru (not nitya-karma).'
    }
  });

  const TITHI_NAMES_EN = [
    'Pratipadā', 'Dvitīyā', 'Tṛtīyā', 'Caturthī', 'Pañcamī',
    'Ṣaṣṭhī', 'Saptamī', 'Aṣṭamī', 'Navamī', 'Daśamī',
    'Ekādaśī', 'Dvādaśī', 'Trayodaśī', 'Caturdaśī', 'Pūrṇimā',
    'Pratipadā', 'Dvitīyā', 'Tṛtīyā', 'Caturthī', 'Pañcamī',
    'Ṣaṣṭhī', 'Saptamī', 'Aṣṭamī', 'Navamī', 'Daśamī',
    'Ekādaśī', 'Dvādaśī', 'Trayodaśī', 'Caturdaśī', 'Amāvāsyā'
  ];

  const ANADHYAYANA_TITHIS = new Set([1, 8, 14, 15, 16, 23, 29, 30]);

  // Classical Yugādi tags: (masaIdx, tithiAbs)
  const YUGADI_KEYS = new Set(['0:1', '1:3', '7:9', '10:15', '5:28']);
  // Selected Manvādi tags
  const MANVADI_KEYS = new Set(['0:3', '0:15', '3:10', '3:15', '4:23', '5:3', '6:9', '7:12', '7:15', '9:11', '10:7', '11:15']);

  function localizedTitle(entry, lang) {
    if (!entry) return '';
    if (lang === 'kn') return entry.kn || entry.en;
    if (lang === 'te') return entry.te || entry.en;
    if (lang === 'hi' || lang === 'sa') return entry.sa_deva || entry.en;
    // Never run English festival names through scriptConverter!
    return entry.en;
  }

  function formatLocalHHMM(localHours, lang) {
    if (!Number.isFinite(localHours)) return '';
    const totalMin = ((Math.round(localHours * 60) % 1440) + 1440) % 1440;
    const h24 = Math.floor(totalMin / 60);
    const m = totalMin % 60;
    const h12 = h24 % 12 === 0 ? 12 : h24 % 12;
    const mm = String(m).padStart(2, '0');
    const suffix = h24 < 12 ? 'AM' : 'PM';
    return lang === 'en' ? `${h12}:${mm} ${suffix}` : `${h12}-${mm} ${suffix}`;
  }

  function tithiAbsFromInstant(inst) {
    return Math.max(1, Math.min(30, Math.floor(T.norm360(inst.moonLon - inst.sunLon) / 12.0) + 1));
  }

  function nakshatraIdxFromInstant(inst) {
    return Math.max(0, Math.min(26, Math.floor(T.norm360(inst.moonLon) / (360.0 / 27.0))));
  }

  function sunSignFromInstant(inst) {
    return Math.max(0, Math.min(11, Math.floor(T.norm360(inst.sunLon) / 30.0)));
  }

  function masaInfoAtSunrise(engine, sunriseJd, observer, ayanamshaId) {
    const sr = engine.computeInstant(sunriseJd, observer, ayanamshaId);
    const sunLon = sr.sunLon;
    const moonLon = sr.moonLon;
    const diff = T.norm360(moonLon - sunLon);
    const approxPrevNm = sunriseJd - diff / 12.190749;
    const approxNextNm = approxPrevNm + 29.53059;
    const prevSign = sunSignFromInstant(engine.computeInstant(approxPrevNm, observer, ayanamshaId));
    const nextSign = sunSignFromInstant(engine.computeInstant(approxNextNm, observer, ayanamshaId));
    // Adhika Māsa occurs when Sun stays in the same sidereal sign at both bounding New Moons
    const isAdhikaMasa = prevSign === nextSign;
    const masaIdx = (prevSign + 1) % 12;
    return { masaIdx, isAdhikaMasa, sunSign: sunSignFromInstant(sr), sunriseInst: sr };
  }

  function buildDaySnapshot(dateIso, engine, observer, ayanamshaId) {
    const solar = engine.computeSolarTimes(dateIso, observer);
    const lunar = engine.computeLunarTimes(dateIso, observer);
    const nextSolar = engine.computeSolarTimes(T.addDaysIso(dateIso, 1), observer);
    const tz = Number.isFinite(observer && observer.tzOffsetHours) ? observer.tzOffsetHours : 5.5;
    const { year, month, day } = T.parseDateIso(dateIso);
    const jd0 = T.julianDayUtc(year, month, day, -tz);
    const jdSunrise = jd0 + solar.sunriseLocalHours / 24.0;
    const jdSunset = jd0 + solar.sunsetLocalHours / 24.0;
    const jdNextSunrise = jd0 + 1.0 + nextSolar.sunriseLocalHours / 24.0;
    const jdNishitha = (jdSunset + jdNextSunrise) * 0.5;
    const jdPradoshaStart = jdSunset - 48.0 / 1440.0; // 48m before sunset
    const jdPradoshaMid = jdSunset + 36.0 / 1440.0;   // classic midpoint
    const jdPradoshaEnd = jdSunset + 96.0 / 1440.0;   // ~1h36m after sunset

    const masa = masaInfoAtSunrise(engine, jdSunrise, observer, ayanamshaId);
    const tithiSunrise = tithiAbsFromInstant(masa.sunriseInst);
    const tithiSunset = tithiAbsFromInstant(engine.computeInstant(jdSunset, observer, ayanamshaId));
    const tithiPradosha = tithiAbsFromInstant(engine.computeInstant(jdPradoshaMid, observer, ayanamshaId));
    const tithiNishitha = tithiAbsFromInstant(engine.computeInstant(jdNishitha, observer, ayanamshaId));
    const tithiNextSunrise = tithiAbsFromInstant(engine.computeInstant(jdNextSunrise, observer, ayanamshaId));
    const sunSignNextSunrise = sunSignFromInstant(engine.computeInstant(jdNextSunrise, observer, ayanamshaId));

    let tithiMoonrise = null;
    let nakMoonrise = null;
    if (lunar.moonriseJd !== null) {
      const mrInst = engine.computeInstant(lunar.moonriseJd, observer, ayanamshaId);
      tithiMoonrise = tithiAbsFromInstant(mrInst);
      nakMoonrise = nakshatraIdxFromInstant(mrInst);
    }

    const isSankranti = masa.sunSign !== sunSignNextSunrise;
    const isAnadhyayanaTithi = ANADHYAYANA_TITHIS.has(tithiSunrise) || isSankranti;
    const tags = [];
    const ymKey = `${masa.masaIdx}:${tithiSunrise}`;
    if (!masa.isAdhikaMasa && YUGADI_KEYS.has(ymKey)) tags.push('Yugādi');
    if (!masa.isAdhikaMasa && MANVADI_KEYS.has(ymKey)) tags.push('Manvādi');
    if (isSankranti) tags.push('Saṅkrānti');

    return {
      dateIso,
      dow: T.dayOfWeekFromIso(dateIso),
      solar,
      lunar,
      jdSunrise,
      jdSunset,
      jdNishitha,
      pradoshaWindow: {
        startHours: (jdPradoshaStart - jd0) * 24.0,
        endHours: (jdPradoshaEnd - jd0) * 24.0
      },
      nishithaHours: (jdNishitha - jd0) * 24.0,
      masaIdx: masa.masaIdx,
      isAdhikaMasa: masa.isAdhikaMasa,
      sunSign: masa.sunSign,
      tithiSunrise,
      tithiSunset,
      tithiPradosha,
      tithiNishitha,
      tithiNextSunrise,
      tithiMoonrise,
      nakMoonrise,
      isSankranti,
      isAnadhyayana: isAnadhyayanaTithi,
      tags
    };
  }

  function makeItem(dictId, lang, subtitle, meta) {
    const entry = FESTIVAL_DICT[dictId];
    return Object.assign({
      id: entry.id,
      tier: entry.tier,
      category: entry.category,
      title: localizedTitle(entry, lang),
      titleEn: entry.en,
      ruleNote: entry.ruleNote,
      subtitle: subtitle || ''
    }, meta || {});
  }

  /**
   * Evaluates 3-tier banners for `dateIso` using a D-1 / D / D+1 window (and D-3..D+3 for Anadhyayana clustering).
   */
  function evaluateDay(dateIso, engine, observer, ayanamshaId, options) {
    if (!engine || engine.isAvailable === false || engine.isVerified === false) {
      return {
        tier1: [],
        tier2: [],
        tier3: [],
        anadhyayana: null,
        all: []
      };
    }

    const opts = options || {};
    const lang = opts.lang || 'en';
    const tradition = T.normalizeJanmashtamiTradition(opts.janmashtamiTradition);

    const prev = buildDaySnapshot(T.addDaysIso(dateIso, -1), engine, observer, ayanamshaId);
    const curr = buildDaySnapshot(dateIso, engine, observer, ayanamshaId);
    const next = buildDaySnapshot(T.addDaysIso(dateIso, 1), engine, observer, ayanamshaId);

    const tier1Candidates = [];
    const tier2Items = [];

    // 1. Chandramana Ugadi (Chaitra Shukla Pratipada, skipping Adhika Caitra)
    // Dharmasindhu: if Pratipada is at sunrise -> today.
    // If Pratipada is ksaya (starts after sunrise today and ends before sunrise tomorrow, e.g. Mar 19 2026)
    // -> today (when Phalguna Amavasya ends before Pratipada) is Ugadi!
    const isUgadiUdaya = curr.masaIdx === 0 && !curr.isAdhikaMasa && curr.tithiSunrise === 1;
    const isUgadiKsaya = (curr.masaIdx === 11 || curr.masaIdx === 0)
      && next.masaIdx === 0 && !next.isAdhikaMasa
      && curr.tithiSunrise === 30 && next.tithiSunrise === 2;
    if (isUgadiUdaya || isUgadiKsaya) {
      const sub = isUgadiKsaya
        ? `Pratipadā starts after Sūryodaya (${formatLocalHHMM(curr.solar.sunriseLocalHours, lang)})`
        : `Sūryodaya: ${formatLocalHHMM(curr.solar.sunriseLocalHours, lang)}`;
      tier1Candidates.push(makeItem('ugadi', lang, sub));
    }

    // 2. Sri Krishna Janmashtami (3 traditions) — handle night Moonrise spanning midnight (next.lunar.moonriseJd)
    const isShravanaOrSimha = (curr.masaIdx === 4 && !curr.isAdhikaMasa) || curr.sunSign === 4;
    if (isShravanaOrSimha) {
      const nightMoonriseJd = (curr.lunar.moonriseJd !== null && curr.lunar.moonriseLocalHours >= curr.solar.sunsetLocalHours)
        ? curr.lunar.moonriseJd
        : ((next.lunar.moonriseJd !== null && next.lunar.moonriseLocalHours < next.solar.sunriseLocalHours)
          ? next.lunar.moonriseJd
          : curr.lunar.moonriseJd);
      const nightMrInst = nightMoonriseJd !== null ? engine.computeInstant(nightMoonriseJd, observer, ayanamshaId) : null;
      const nightMrTithi = nightMrInst ? tithiAbsFromInstant(nightMrInst) : null;
      const nightMrNak = nightMrInst ? nakshatraIdxFromInstant(nightMrInst) : null;
      const nightMrHours = nightMoonriseJd === next.lunar.moonriseJd ? next.lunar.moonriseLocalHours : curr.lunar.moonriseLocalHours;

      let isJanmashtami = false;
      let janmaSubtitle = '';
      if (tradition === 'smarta' && curr.masaIdx === 4 && !curr.isAdhikaMasa) {
        const nishMatch = curr.tithiNishitha === 23;
        const daytimeFallback = curr.tithiSunrise === 23 && prev.tithiNishitha !== 23 && next.tithiNishitha !== 23;
        if (nishMatch || daytimeFallback) {
          isJanmashtami = true;
          janmaSubtitle = `Smārta · ${nishMatch ? `Niśītha: ${formatLocalHHMM(curr.nishithaHours, lang)}` : `Udaya–Astamana Aṣṭamī`}`;
        }
      } else if (tradition === 'vaishnava' && curr.masaIdx === 4 && !curr.isAdhikaMasa && curr.tithiSunrise === 23) {
        isJanmashtami = true;
        janmaSubtitle = `Vaiṣṇava · Udaya: ${formatLocalHHMM(curr.solar.sunriseLocalHours, lang)}`;
      } else if (tradition === 'madhva_udupi' && curr.sunSign === 4) {
        const exactMatch = nightMrTithi === 23 && nightMrNak === 3;
        const ashtamiMrFallback = nightMrTithi === 23 && prev.tithiMoonrise !== 23;
        if (exactMatch || ashtamiMrFallback) {
          isJanmashtami = true;
          const mrLbl = nightMrHours !== null ? formatLocalHHMM(nightMrHours, lang) : 'Local';
          janmaSubtitle = exactMatch
            ? `Mādhva–Udupi · Rohiṇī @ Chandrodaya: ${mrLbl}`
            : `Mādhva–Udupi · Aṣṭamī @ Chandrodaya: ${mrLbl}`;
        }
      }
      if (isJanmashtami) {
        tier1Candidates.push(makeItem('janmashtami', lang, janmaSubtitle, { tradition }));
      }
    }

    // 3. Sharada Navaratri & Vijayadashami
    if (curr.masaIdx === 6 && !curr.isAdhikaMasa && curr.tithiSunrise === 1) {
      tier1Candidates.push(makeItem('navaratri_start', lang, `Sūryodaya: ${formatLocalHHMM(curr.solar.sunriseLocalHours, lang)}`));
    }
    if (curr.masaIdx === 6 && !curr.isAdhikaMasa && curr.tithiSunrise === 10) {
      tier1Candidates.push(makeItem('vijayadashami', lang, `Sūryodaya: ${formatLocalHHMM(curr.solar.sunriseLocalHours, lang)}`));
    }

    // 4. Deepavali (Ashvayuja Amavasya at Pradosha)
    if (curr.masaIdx === 6 && !curr.isAdhikaMasa && curr.tithiPradosha === 30) {
      const pStart = formatLocalHHMM(curr.pradoshaWindow.startHours, lang);
      const pEnd = formatLocalHHMM(curr.pradoshaWindow.endHours, lang);
      tier1Candidates.push(makeItem('deepavali', lang, `Pradoṣa: ${pStart}–${pEnd}`));
    }

    // 5. Mahashivaratri (Magha Krishna Chaturdashi at Nishitha)
    if (curr.masaIdx === 10 && !curr.isAdhikaMasa && curr.tithiNishitha === 29) {
      tier1Candidates.push(makeItem('mahashivaratri', lang, `Niśītha: ${formatLocalHHMM(curr.nishithaHours, lang)}`));
    }

    // 6. Ekadashi (Shukla 11 / Krishna 26 at sunrise, avoiding duplicate when viddha pushes to next day)
    if (curr.tithiSunrise === 11 && prev.tithiSunrise !== 11) {
      tier1Candidates.push(makeItem('ekadashi_shukla', lang, `Sūryodaya: ${formatLocalHHMM(curr.solar.sunriseLocalHours, lang)}`));
    } else if (curr.tithiSunrise === 26 && prev.tithiSunrise !== 26) {
      tier1Candidates.push(makeItem('ekadashi_krishna', lang, `Sūryodaya: ${formatLocalHHMM(curr.solar.sunriseLocalHours, lang)}`));
    }

    // Tier 2: Sankashtahara Chaturthi (Krishna Chaturthi = 19 at local Moonrise)
    if (curr.tithiMoonrise === 19) {
      const isTuesday = curr.dow === 2;
      const mrText = formatLocalHHMM(curr.lunar.moonriseLocalHours, lang);
      tier2Items.push(makeItem(
        isTuesday ? 'angaraka_sankashtahara' : 'sankashtahara',
        lang,
        `Chandrodaya: ${mrText}`,
        { moonriseTime: mrText, isAngaraka: isTuesday }
      ));
    }

    // Tier 2: Pradosha (Trayodashi 13 or 28 overlapping sunset-centered Pradosha kala)
    if (curr.tithiPradosha === 13 || curr.tithiPradosha === 28) {
      const pStart = formatLocalHHMM(curr.pradoshaWindow.startHours, lang);
      const pEnd = formatLocalHHMM(curr.pradoshaWindow.endHours, lang);
      tier2Items.push(makeItem('pradosha', lang, `Pradoṣa kāla: ${pStart}–${pEnd}`));
    }

    // Tier 2: Masa Shivaratri (Krishna Chaturdashi at Nishitha, when not already Mahashivaratri)
    const isMahashiva = curr.masaIdx === 10 && !curr.isAdhikaMasa;
    if (!isMahashiva && curr.tithiNishitha === 29) {
      tier2Items.push(makeItem('masa_shivaratri', lang, `Niśītha: ${formatLocalHHMM(curr.nishithaHours, lang)}`));
    }

    // Tier 2: Amavasya / Purnima
    if (curr.tithiSunrise === 30) {
      tier2Items.push(makeItem('amavasya', lang, 'Darśa / Amāvāsyā'));
    } else if (curr.tithiSunrise === 15) {
      tier2Items.push(makeItem('purnima', lang, 'Pūrṇimā'));
    }

    // Tier 2: Surya Sankranti
    if (curr.isSankranti) {
      tier2Items.push(makeItem('sankranti', lang, `Saṅkramaṇa`));
    }

    // Tier 3: Anadhyayana clustering (D-3..D+3 run length)
    let anadhyayana = null;
    const tier3Items = [];
    if (curr.isAnadhyayana) {
      const windowDays = [
        buildDaySnapshot(T.addDaysIso(dateIso, -3), engine, observer, ayanamshaId),
        buildDaySnapshot(T.addDaysIso(dateIso, -2), engine, observer, ayanamshaId),
        prev,
        curr,
        next,
        buildDaySnapshot(T.addDaysIso(dateIso, 2), engine, observer, ayanamshaId),
        buildDaySnapshot(T.addDaysIso(dateIso, 3), engine, observer, ayanamshaId)
      ];
      let lo = 3;
      let hi = 3;
      while (lo > 0 && windowDays[lo - 1].isAnadhyayana) lo--;
      while (hi < windowDays.length - 1 && windowDays[hi + 1].isAnadhyayana) hi++;
      const cluster = windowDays.slice(lo, hi + 1);
      const count = cluster.length;
      const dictId = count <= 1 ? 'anadhyayana_1'
        : count === 2 ? 'anadhyayana_2'
          : count === 3 ? 'anadhyayana_3' : 'anadhyayana_4';
      const triggerTithis = Array.from(new Set(cluster.map((w) => TITHI_NAMES_EN[w.tithiSunrise - 1])));
      const tagSuffix = curr.tags.length > 0 ? ` · ${curr.tags.join(', ')}` : '';
      const countNote = count > 4 ? ` (${count} days)` : '';
      anadhyayana = {
        id: dictId,
        count,
        dayIndexInRun: 3 - lo + 1,
        title: localizedTitle(FESTIVAL_DICT[dictId], lang) + countNote,
        titleEn: FESTIVAL_DICT[dictId].en + countNote,
        triggerTithis,
        tags: curr.tags,
        ruleNote: FESTIVAL_DICT[dictId].ruleNote,
        subtitle: `${triggerTithis.join(' / ')}${tagSuffix}`
      };
      tier3Items.push(Object.assign({ tier: 3, category: 'anadhyayana' }, anadhyayana));
    }

    // Strictly max 1 item in Tier 1 Hero Banner; any overflow spills gently to Tier 2 pills
    const tier1 = tier1Candidates.slice(0, 1);
    const overflow = tier1Candidates.slice(1);
    const tier2 = overflow.concat(tier2Items);

    return {
      tier1,
      tier2,
      tier3: tier3Items,
      anadhyayana,
      all: tier1.concat(tier2, tier3Items)
    };
  }

  function buildBannerSummaryText(banners, lunarTimes, lang) {
    if (!banners || !Array.isArray(banners.all) || banners.all.length === 0) return '';
    const parts = [];
    banners.tier1.forEach((b) => parts.push(`• *${b.title}*${b.subtitle ? ` (${b.subtitle})` : ''}`));
    banners.tier2.forEach((b) => parts.push(`• ${b.title}${b.subtitle ? ` (${b.subtitle})` : ''}`));
    if (banners.anadhyayana) {
      parts.push(`• ${banners.anadhyayana.title}: ${banners.anadhyayana.subtitle}`);
    }
    const mrRelevant = banners.tier2.some((b) => b.id === 'sankashtahara' || b.id === 'angaraka_sankashtahara')
      || banners.tier1.some((b) => b.id === 'janmashtami');
    if (mrRelevant && lunarTimes && lunarTimes.moonriseLocalHours !== null) {
      parts.push(`• Chandrodaya (local): ${formatLocalHHMM(lunarTimes.moonriseLocalHours, lang || 'en')}`);
    }
    return parts.join('\n');
  }

  root.ArunodayaFestivalEngine = {
    FESTIVAL_DICT,
    TITHI_NAMES_EN,
    evaluateDay,
    buildBannerSummaryText,
    localizedTitle
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
