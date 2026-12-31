/**
 * Flexible local-safe date parser for Arunodaya Darpana (DOB & Visit Date).
 *
 * CRITICAL IST / Timezone Guard:
 * NEVER calls Date.prototype.toISOString().slice(0, 10) — canonical ISO strings
 * are always assembled manually from validated integer (year, month, day) parts.
 */

export const MONTHS_SHORT = [
  'Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun',
  'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'
];

const MONTH_MAP = {
  jan: 1, january: 1,
  feb: 2, february: 2,
  mar: 3, march: 3,
  apr: 4, april: 4,
  may: 5,
  jun: 6, june: 6,
  jul: 7, july: 7,
  aug: 8, august: 8,
  sep: 9, sept: 9, september: 9,
  oct: 10, october: 10,
  nov: 11, november: 11,
  dec: 12, december: 12
};

export function pad2(n) {
  return String(n).padStart(2, '0');
}

export function formatIsoManual(year, month, day) {
  return `${String(year).padStart(4, '0')}-${pad2(month)}-${pad2(day)}`;
}

export function todayLocalIso(now = new Date()) {
  return formatIsoManual(now.getFullYear(), now.getMonth() + 1, now.getDate());
}

export function resolveTwoDigitYear(yy, referenceYear = new Date().getFullYear()) {
  const curYY = referenceYear % 100;
  return yy <= curYY ? 2000 + yy : 1900 + yy;
}

export function isValidCalendarDate(year, month, day) {
  if (!Number.isInteger(year) || !Number.isInteger(month) || !Number.isInteger(day)) return false;
  if (month < 1 || month > 12 || day < 1 || day > 31) return false;
  // Construct local calendar date and verify no rollover occurred
  const dt = new Date(year, month - 1, day);
  return dt.getFullYear() === year && dt.getMonth() === month - 1 && dt.getDate() === day;
}

/**
 * Parses a raw user-entered date string into validated local calendar parts.
 * Returns { valid, year, month, day, iso, display, slashDisplay, error }.
 */
export function parseFlexibleDate(raw, options = {}) {
  const {
    rejectFuture = true,
    minYear = 1900,
    referenceDate = new Date()
  } = options;

  const cleaned = String(raw ?? '').trim().replace(/\s+/g, ' ');
  if (!cleaned) {
    return {
      valid: false,
      empty: true,
      year: 0,
      month: 0,
      day: 0,
      iso: '',
      display: '',
      slashDisplay: '',
      error: ''
    };
  }

  const refYear = referenceDate.getFullYear();
  const refIso = formatIsoManual(refYear, referenceDate.getMonth() + 1, referenceDate.getDate());

  // Strip ordinal suffixes (1st, 2nd, 3rd, 4th, 25th) when attached to a day number
  const normalized = cleaned
    .replace(/\b(\d{1,2})(?:st|nd|rd|th)\b/gi, '$1')
    .replace(/\b(\d{1,2})(?:st|nd|rd|th)(?=[a-zA-Z])/gi, '$1');

  let year = 0;
  let month = 0;
  let day = 0;
  let matched = false;

  // 1. ISO: YYYY[-/.:\s]+MM[-/.:\s]+DD
  let m = normalized.match(/^(\d{4})[-/.:\s]+(\d{1,2})[-/.:\s]+(\d{1,2})$/);
  if (m) {
    year = Number(m[1]);
    month = Number(m[2]);
    day = Number(m[3]);
    matched = true;
  }

  // 2. Month-name with optional separators: D[ord][-/.:\s]*Mon[-/.:\s]*(YY|YYYY)
  if (!matched) {
    m = normalized.match(/^(\d{1,2})[-/.:\s]*([a-zA-Z]{3,9})[-/.:\s]*(\d{2}|\d{4})$/);
    if (m) {
      const mKey = m[2].toLowerCase();
      if (Object.prototype.hasOwnProperty.call(MONTH_MAP, mKey)) {
        day = Number(m[1]);
        month = MONTH_MAP[mKey];
        const yRaw = m[3];
        year = yRaw.length === 2 ? resolveTwoDigitYear(Number(yRaw), refYear) : Number(yRaw);
        matched = true;
      }
    }
  }

  // 3. Numeric with separators: D[-/.:\s]+M[-/.:\s]+(YY|YYYY)
  if (!matched) {
    m = normalized.match(/^(\d{1,2})[-/.:\s]+(\d{1,2})[-/.:\s]+(\d{2}|\d{4})$/);
    if (m) {
      day = Number(m[1]);
      month = Number(m[2]);
      const yRaw = m[3];
      year = yRaw.length === 2 ? resolveTwoDigitYear(Number(yRaw), refYear) : Number(yRaw);
      matched = true;
    }
  }

  // 4. Compact numeric: DDMMYYYY or DDMMYY
  if (!matched) {
    m = normalized.match(/^(\d{2})(\d{2})(\d{4})$/);
    if (m) {
      day = Number(m[1]);
      month = Number(m[2]);
      year = Number(m[3]);
      matched = true;
    } else {
      m = normalized.match(/^(\d{2})(\d{2})(\d{2})$/);
      if (m) {
        day = Number(m[1]);
        month = Number(m[2]);
        year = resolveTwoDigitYear(Number(m[3]), refYear);
        matched = true;
      }
    }
  }

  const invalidHint = 'Invalid date — try 25/Dec/1980, 25:dec:80, or 25dec80';

  if (!matched || !isValidCalendarDate(year, month, day)) {
    return {
      valid: false,
      empty: false,
      year: 0,
      month: 0,
      day: 0,
      iso: '',
      display: '',
      slashDisplay: '',
      error: invalidHint
    };
  }

  if (year < minYear) {
    return {
      valid: false,
      empty: false,
      year: 0,
      month: 0,
      day: 0,
      iso: '',
      display: '',
      slashDisplay: '',
      error: invalidHint
    };
  }

  const iso = formatIsoManual(year, month, day);
  if (rejectFuture && iso > refIso) {
    return {
      valid: false,
      empty: false,
      year: 0,
      month: 0,
      day: 0,
      iso: '',
      display: '',
      slashDisplay: '',
      error: 'Date cannot be in the future — check year'
    };
  }

  const monShort = MONTHS_SHORT[month - 1];
  return {
    valid: true,
    empty: false,
    year,
    month,
    day,
    iso,
    display: `${pad2(day)} ${monShort} ${year}`,
    slashDisplay: `${pad2(day)}/${monShort}/${year}`,
    error: ''
  };
}

/**
 * Converts a canonical YYYY-MM-DD string to "25/Dec/1980" for form prefill.
 */
export function isoToDobDisplay(iso) {
  const m = String(iso || '').trim().match(/^(\d{4})-(\d{2})-(\d{2})$/);
  if (!m) return '';
  const year = Number(m[1]);
  const month = Number(m[2]);
  const day = Number(m[3]);
  if (!isValidCalendarDate(year, month, day)) return '';
  return `${pad2(day)}/${MONTHS_SHORT[month - 1]}/${year}`;
}

/**
 * Converts a canonical YYYY-MM-DD string to "25 Dec 1980" for compact display.
 */
export function isoToDobReadable(iso) {
  const m = String(iso || '').trim().match(/^(\d{4})-(\d{2})-(\d{2})$/);
  if (!m) return '';
  const year = Number(m[1]);
  const month = Number(m[2]);
  const day = Number(m[3]);
  if (!isValidCalendarDate(year, month, day)) return '';
  return `${pad2(day)} ${MONTHS_SHORT[month - 1]} ${year}`;
}
