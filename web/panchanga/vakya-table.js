/**
 * Vararuci 248 Candravākya Table Placeholder
 *
 * IMPORTANT: Do NOT fabricate or approximate the 248 classical Candravākya entries.
 * Until a verified primary-source 248-row Vararuci table is imported here and
 * `isVerified` is set to `true`, the Vākya engine cleanly reports itself as
 * pending verification instead of displaying unverified Tithi/Nakṣatra timings.
 *
 * Expected row format once imported (248 entries, index 0..247):
 *   { index: 0, vakya: 'girnaḥ śreyaḥ', rasi: 0, deg: 12, min: 4, sec: 12, longitudeDeg: 12.07 }
 */
(function (root) {
  'use strict';

  const CANDRAVAKYA_248 = Object.freeze({
    isVerified: false,
    source: 'Pending verified Vararuci 248-row Candravākya table import',
    cycleDays: Object.freeze({
      grand: 12372, // Gīrnaḥ-śreyaḥ grand cycle (days)
      mid: 3031,    // Mid cycle (days)
      small: 248    // Small anomalistic cycle (days / entries)
    }),
    rows: Object.freeze([])
  });

  root.ArunodayaVakyaTable = {
    CANDRAVAKYA_248
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
