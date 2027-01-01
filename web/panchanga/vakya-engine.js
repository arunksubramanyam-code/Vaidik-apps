/**
 * Vākya Pañcāṅga Engine Provider
 * Implements the modular Kali Ahargaṇa reduction architecture (12372 / 3031 / 248 cycles).
 * Checks CANDRAVAKYA_248.isVerified before returning any lunar/Tithi/Nakṣatra longitude so
 * unverified placeholder data is NEVER shown to practitioners.
 */
(function (root) {
  'use strict';

  const T = root.ArunodayaPanchangaTypes;
  const VT = root.ArunodayaVakyaTable;
  const LT = root.ArunodayaLunarTimes;
  const SS = root.ArunodayaSiddhantaEngine;

  const KALI_EPOCH_JD_UT = 588465.5 - 75.768 / 360.0;
  const PENDING_NOTICE = 'Vākya 248-row Candravākya table pending verified import';

  function reduceAhargana(aharganaDays) {
    const cycles = (VT && VT.CANDRAVAKYA_248 && VT.CANDRAVAKYA_248.cycleDays) || { grand: 12372, mid: 3031, small: 248 };
    const safeDay = Math.floor(aharganaDays);
    const grandCount = Math.floor(safeDay / cycles.grand);
    const remAfterGrand = ((safeDay % cycles.grand) + cycles.grand) % cycles.grand;
    const midCount = Math.floor(remAfterGrand / cycles.mid);
    const remAfterMid = remAfterGrand % cycles.mid;
    const smallCount = Math.floor(remAfterMid / cycles.small);
    const vakyaDay = remAfterMid % cycles.small;
    const fracDay = aharganaDays - safeDay;
    return {
      ahargana: aharganaDays,
      grandCount,
      midCount,
      smallCount,
      vakyaDay,
      fracDay
    };
  }

  function isTableVerified() {
    const tbl = VT && VT.CANDRAVAKYA_248;
    return Boolean(tbl && tbl.isVerified === true && Array.isArray(tbl.rows) && tbl.rows.length === 248);
  }

  function computeInstant(dateUtcOrJd, observer, ayanamshaId) {
    const jdUt = T.dateToJdUtc(dateUtcOrJd);
    const ahargana = jdUt - KALI_EPOCH_JD_UT;
    const reduction = reduceAhargana(ahargana);

    if (!isTableVerified()) {
      return {
        engineId: T.ENGINE_IDS.VAKYA,
        isAvailable: false,
        isVerified: false,
        notice: PENDING_NOTICE,
        jdUt,
        ahargana,
        reduction,
        sunLon: null,
        moonLon: null,
        rahuLon: null,
        ayanamsha: null
      };
    }

    // Verified path: linearly interpolate consecutive Candravākya rows + classical cycle offsets
    const rows = VT.CANDRAVAKYA_248.rows;
    const idx0 = ((reduction.vakyaDay % 248) + 248) % 248;
    const idx1 = (idx0 + 1) % 248;
    const lon0 = Number(rows[idx0].longitudeDeg);
    const lon1 = Number(rows[idx1].longitudeDeg);
    const delta = T.norm360(lon1 - lon0);
    const cycleBaseDeg = T.norm360(
      reduction.grandCount * 240.0 + reduction.midCount * 337.75 + reduction.smallCount * 27.727
    );
    const moonLon = T.norm360(cycleBaseDeg + lon0 + delta * reduction.fracDay);
    // Classical solar/nodal basis reused from Siddhānta until dedicated solar vākya rows exist
    const siddhanta = SS.computeInstant(jdUt, observer, ayanamshaId);

    return {
      engineId: T.ENGINE_IDS.VAKYA,
      isAvailable: true,
      isVerified: true,
      notice: null,
      jdUt,
      ahargana,
      reduction,
      sunLon: siddhanta.sunLon,
      moonLon,
      rahuLon: siddhanta.rahuLon,
      ayanamsha: siddhanta.ayanamsha
    };
  }

  function computeSolarTimes(dateIso, observer) {
    // Solar sighting times are independent of the pending Candravākya Moon table
    return SS.computeSolarTimes(dateIso, observer);
  }

  function computeLunarTimes(dateIso, observer) {
    return LT.computeLunarTimes(dateIso, observer);
  }

  root.ArunodayaVakyaEngine = {
    id: T.ENGINE_IDS.VAKYA,
    get isVerified() { return isTableVerified(); },
    get isAvailable() { return isTableVerified(); },
    notice: PENDING_NOTICE,
    reduceAhargana,
    computeInstant,
    computeSolarTimes,
    computeLunarTimes
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
