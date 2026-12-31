/**
 * Arunodaya Darpana — 3-Part Readable Case Identifier & Date/Slug Helpers
 * Format: {YAJAMANA}-{OPEN_YYYYMM}-V{NN}_{REV_YYYYMM}
 *   Initial visit (Dec 2026):    RAMESH-202612-V01_202612
 *   Amend (Mar 2027):            RAMESH-202612-V02_202703
 *   Same-month amend (Mar 2027): RAMESH-202612-V03_202703
 */

import { convertPariharaText, detectSourceScript } from './script-converter.js';

export const CASE_SLUG_MAX = 12;
export const FALLBACK_SLUG = 'YAJAMANA';

const HONORIFICS = new Set([
  'sri', 'shri', 'smt', 'mr', 'mrs', 'ms', 'dr', 'kum', 'kumari',
  'chi', 'sri.', 'shri.', 'smt.', 'mr.', 'mrs.', 'ms.', 'dr.', 'kum.', 'pt', 'pandit', 'prof'
]);

const SPECIAL_ASCII_MAP = {
  'ā': 'a', 'Ā': 'A',
  'ī': 'i', 'Ī': 'I',
  'ū': 'u', 'Ū': 'U',
  'ē': 'e', 'Ē': 'E',
  'ō': 'o', 'Ō': 'O',
  'ś': 's', 'Ś': 'S',
  'ṣ': 's', 'Ṣ': 'S',
  'ṇ': 'n', 'Ṇ': 'N',
  'ṅ': 'n', 'Ṅ': 'N',
  'ñ': 'n', 'Ñ': 'N',
  'ṉ': 'n', 'Ṉ': 'N',
  'ṭ': 't', 'Ṭ': 'T',
  'ḍ': 'd', 'Ḍ': 'D',
  'ḷ': 'l', 'Ḷ': 'L',
  'ḻ': 'l', 'Ḻ': 'L',
  'ṟ': 'r', 'Ṟ': 'R',
  'ṛ': 'r', 'Ṛ': 'R',
  'ṝ': 'r', 'Ṝ': 'R',
  'ṁ': 'm', 'Ṁ': 'M',
  'ṃ': 'm', 'Ṃ': 'M',
  'ḥ': 'h', 'Ḥ': 'H',
  'r̥': 'r', 'l̥': 'l'
};

/**
 * Folds ISO 15919 / Latin diacritics down to plain ASCII letters.
 */
export function foldDiacritics(input) {
  if (!input) return '';
  let out = String(input)
    .replace(/r\u0325\u0304?/gi, 'r')
    .replace(/l\u0325\u0304?/gi, 'l');
  let mapped = '';
  for (const ch of out) {
    mapped += SPECIAL_ASCII_MAP[ch] || ch;
  }
  return mapped
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .normalize('NFC');
}

/**
 * Transliterates Kannada/Telugu/Devanagari names offline using scriptConverter
 * and strips diacritics to plain ASCII.
 */
export function transliterateNameToAscii(rawName) {
  const s = String(rawName || '').trim();
  if (!s) return '';
  const detected = detectSourceScript(s);
  const iso = detected ? convertPariharaText(s, detected, 'iso15919') : s;
  return foldDiacritics(iso);
}

/**
 * Strips punctuation and common honorifics (Sri, Smt, Mr, Mrs, Dr, Kum, etc.).
 */
export function normalizeHonorifics(asciiText) {
  const tokens = String(asciiText || '')
    .replace(/[^A-Za-z0-9\s]/g, ' ')
    .split(/\s+/)
    .map((t) => t.trim())
    .filter(Boolean);

  let start = 0;
  while (start < tokens.length && HONORIFICS.has(tokens[start].toLowerCase())) {
    start += 1;
  }
  return tokens.slice(start);
}

/**
 * Generates Part 1 (`yajamanaSlug`):
 * - Up to 12 uppercase alphanumeric characters (`[A-Z0-9]`).
 * - Default: first name, plus first initial of second word if first name is short.
 * - Fallback: "YAJAMANA" if empty after stripping.
 */
export function buildYajamanaSlug(rawName) {
  const ascii = transliterateNameToAscii(rawName);
  const words = normalizeHonorifics(ascii)
    .map((w) => w.toUpperCase().replace(/[^A-Z0-9]/g, ''))
    .filter(Boolean);

  if (!words.length) return FALLBACK_SLUG;
  const first = words[0];
  let combined = first;
  if (words.length >= 2 && first.length <= 7 && words[1].length >= 1) {
    combined = first + words[1][0];
  }
  return combined.slice(0, CASE_SLUG_MAX) || FALLBACK_SLUG;
}

/**
 * Sanitizes a user-edited override for Part 1 (keeps uppercase [A-Z0-9], max 12 chars).
 */
export function sanitizePart1Override(raw) {
  const cleaned = transliterateNameToAscii(raw)
    .toUpperCase()
    .replace(/[^A-Z0-9]/g, '')
    .slice(0, CASE_SLUG_MAX);
  return cleaned;
}

/**
 * Applies numeric suffix INSIDE Part 1 for same-month collisions (keeps strictly 3 hyphen parts).
 * seq <= 1 -> rawSlug (e.g. RAMESH)
 * seq = 2  -> RAMESH2 (truncated to fit <= 12 chars if needed)
 */
export function applyCollisionSuffix(rawSlug, seq) {
  const base = sanitizePart1Override(rawSlug) || FALLBACK_SLUG;
  const n = Number(seq) || 1;
  if (n <= 1) return base;
  const suffix = String(n);
  const maxBaseLen = Math.max(1, CASE_SLUG_MAX - suffix.length);
  return `${base.slice(0, maxBaseLen)}${suffix}`;
}

export function isValidIsoDate(iso) {
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(String(iso || '').trim());
  if (!m) return false;
  const y = Number(m[1]);
  const mo = Number(m[2]);
  const d = Number(m[3]);
  if (y < 1900 || y > 2150 || mo < 1 || mo > 12 || d < 1 || d > 31) return false;
  const dt = new Date(Date.UTC(y, mo - 1, d));
  return dt.getUTCFullYear() === y && (dt.getUTCMonth() + 1) === mo && dt.getUTCDate() === d;
}

/**
 * Parses typed DD/MM/YYYY (also accepts DD-MM-YYYY or YYYY-MM-DD) into ISO YYYY-MM-DD.
 * Returns '' if invalid or empty.
 */
export function parseDdMmYyyyToIso(raw) {
  const s = String(raw || '').trim();
  if (!s) return '';
  if (isValidIsoDate(s)) return s;
  const m = /^(\d{1,2})[\/\-.](\d{1,2})[\/\-.](\d{4})$/.exec(s);
  if (!m) return '';
  const d = Number(m[1]);
  const mo = Number(m[2]);
  const y = Number(m[3]);
  const iso = `${String(y).padStart(4, '0')}-${String(mo).padStart(2, '0')}-${String(d).padStart(2, '0')}`;
  return isValidIsoDate(iso) ? iso : '';
}

/**
 * Formats ISO YYYY-MM-DD as DD/MM/YYYY for UI display & typed inputs.
 */
export function isoToDdMmYyyy(iso) {
  const s = String(iso || '').trim();
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(s);
  if (!m) return s;
  return `${m[3]}/${m[2]}/${m[1]}`;
}

/**
 * Derives YYYYMM from an ISO YYYY-MM-DD date string (or fallback to current UTC month).
 */
export function isoToYm(isoDate, fallbackDate = new Date()) {
  const s = String(isoDate || '').trim();
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(s);
  if (m) return `${m[1]}${m[2]}`;
  const y = fallbackDate.getUTCFullYear();
  const mo = fallbackDate.getUTCMonth() + 1;
  return `${String(y).padStart(4, '0')}${String(mo).padStart(2, '0')}`;
}

/**
 * Formats Part 3 version key: e.g. (1, '202612') -> 'V01_202612'
 */
export function formatVersionKey(version, revYm) {
  const v = Math.max(1, Math.floor(Number(version) || 1));
  const vStr = String(v).padStart(2, '0');
  const ym = String(revYm || '').replace(/\D/g, '').slice(0, 6) || isoToYm('');
  return `V${vStr}_${ym}`;
}

/**
 * Formats base case key: '{YAJAMANA}-{OPEN_YYYYMM}'
 */
export function formatBaseCaseKey(yajamanaSlug, openYm) {
  const slug = sanitizePart1Override(yajamanaSlug) || FALLBACK_SLUG;
  const ym = String(openYm || '').replace(/\D/g, '').slice(0, 6) || isoToYm('');
  return `${slug}-${ym}`;
}

/**
 * Formats full 3-part display ID: '{YAJAMANA}-{OPEN_YYYYMM}-V{NN}_{REV_YYYYMM}'
 */
export function formatDisplayId(yajamanaSlug, openYm, version, revYm) {
  return `${formatBaseCaseKey(yajamanaSlug, openYm)}-${formatVersionKey(version, revYm)}`;
}

/**
 * Sanitizes phone last 4 digits (keeps at most 4 ASCII digits).
 */
export function sanitizePhoneLast4(raw) {
  return String(raw || '').replace(/\D/g, '').slice(-4);
}
