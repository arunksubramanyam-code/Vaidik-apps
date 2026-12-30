/**
 * Arunodaya Darpana — Parihara Bulk CSV Import Helper Module
 * Uses PapaParse (dynamically imported ESM from jsDelivr CDN, mirroring pdf-lib).
 * Pure validation, header normalization, category mapping, Unicode script checks,
 * Firestore payload construction, and UTF-8 BOM CSV template generation.
 */

export const PAPAPARSE_CDN = 'https://cdn.jsdelivr.net/npm/papaparse@5.4.1/+esm';
export const BATCH_LIMIT = 400; // Safely below Firestore's 500-op writeBatch limit
export const EXPECTED_HEADERS = ['id', 'title', 'category', 'language', 'type', 'tags', 'content'];

let papaPromise = null;
export async function loadPapaParse() {
  if (!papaPromise) {
    papaPromise = import(PAPAPARSE_CDN).then((mod) => mod.default || mod);
  }
  try {
    return await papaPromise;
  } catch (err) {
    papaPromise = null;
    throw err;
  }
}

export function normalizeHeader(h) {
  return String(h == null ? '' : h)
    .replace(/^\uFEFF/, '')
    .trim()
    .toLowerCase();
}

const LANGUAGE_ALIASES = new Map([
  ['en', 'en'],
  ['english', 'en'],
  ['eng', 'en'],
  ['kn', 'kn'],
  ['kannada', 'kn'],
  ['kan', 'kn'],
  ['ಕನ್ನಡ', 'kn'],
  ['hi', 'hi'],
  ['hindi', 'hi'],
  ['hin', 'hi'],
  ['हिन्दी', 'hi'],
  ['हिंदी', 'hi'],
  ['te', 'te'],
  ['telugu', 'te'],
  ['tel', 'te'],
  ['తెలుగు', 'te'],
  ['ta', 'ta'],
  ['tamil', 'ta'],
  ['tam', 'ta'],
  ['தமிழ்', 'ta'],
  ['sa', 'sa'],
  ['sa_deva', 'sa'],
  ['sa-deva', 'sa'],
  ['sa_dev', 'sa'],
  ['sanskrit', 'sa'],
  ['devanagari', 'sa'],
  ['deva', 'sa'],
  ['san', 'sa'],
  ['देवनागरी', 'sa'],
  ['संस्कृत', 'sa'],
  ['संस्कृतम्', 'sa']
]);

export function normalizeLanguage(raw) {
  const cleaned = String(raw == null ? '' : raw).trim();
  if (!cleaned) return { code: 'en', recognized: false, raw: '' };
  const key = cleaned.toLowerCase();
  const mapped = LANGUAGE_ALIASES.get(key) || LANGUAGE_ALIASES.get(cleaned);
  if (mapped) return { code: mapped, recognized: true, raw: cleaned };
  return { code: 'en', recognized: false, raw: cleaned };
}

export function normalizeType(raw) {
  const cleaned = String(raw == null ? '' : raw).trim().toLowerCase();
  if (!cleaned || cleaned === 'text' || cleaned === 'text remedy') {
    return { type: 'text', error: '' };
  }
  if (
    cleaned === 'pdf' ||
    cleaned === 'pdf link' ||
    cleaned === 'pdf link (r2)' ||
    cleaned === 'pdf link (cloudflare r2)' ||
    cleaned === 'r2'
  ) {
    return { type: 'pdf', error: '' };
  }
  return { type: cleaned, error: `Unknown type "${raw}" (expected "text" or "pdf").` };
}

export function parseCsvTags(raw) {
  if (Array.isArray(raw)) {
    return Array.from(
      new Set(
        raw
          .map((t) => String(t == null ? '' : t).trim().toLowerCase())
          .filter(Boolean)
      )
    );
  }
  return Array.from(
    new Set(
      String(raw == null ? '' : raw)
        .split(',')
        .map((t) => t.trim().toLowerCase())
        .filter(Boolean)
    )
  );
}

function fnv1aHex(str) {
  let h = 0x811c9dc5;
  const s = String(str || '');
  for (let i = 0; i < s.length; i += 1) {
    h ^= s.charCodeAt(i);
    h = Math.imul(h, 0x01000193);
  }
  return (h >>> 0).toString(16).padStart(8, '0');
}

export function slugifyTitle(title) {
  const raw = String(title == null ? '' : title).trim();
  const ascii = raw
    .toLowerCase()
    .normalize('NFKD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/[^a-z0-9_-]+/g, '-')
    .replace(/-+/g, '-')
    .replace(/^[-_]+|[-_]+$/g, '')
    .slice(0, 80);
  if (ascii && ascii !== '.' && ascii !== '..') return ascii;
  return `remedy-${fnv1aHex(raw)}`;
}

export function validateOrSanitizeId(rawId, title) {
  const trimmed = String(rawId == null ? '' : rawId).trim();
  if (!trimmed) {
    return { id: slugifyTitle(title), error: '', derived: true, sanitized: false };
  }
  if (trimmed === '.' || trimmed === '..' || trimmed.includes('/') || trimmed.includes('\\')) {
    return {
      id: '',
      error: `Invalid id "${trimmed}" (cannot contain "/" or be "." / "..").`,
      derived: false,
      sanitized: false
    };
  }
  const slug = trimmed
    .toLowerCase()
    .replace(/\s+/g, '-')
    .replace(/[^a-z0-9_-]+/g, '-')
    .replace(/-+/g, '-')
    .replace(/^[-_]+|[-_]+$/g, '')
    .slice(0, 120);
  if (!slug || slug === '.' || slug === '..') {
    return {
      id: '',
      error: `Invalid id "${trimmed}" (must contain at least one letter or digit).`,
      derived: false,
      sanitized: false
    };
  }
  return {
    id: slug,
    error: '',
    derived: false,
    sanitized: slug !== trimmed
  };
}

export function normalizeMultilineContent(raw, type) {
  const normalized = String(raw == null ? '' : raw).replace(/\r\n/g, '\n').replace(/\r/g, '\n');
  if (type === 'pdf') return normalized.trim();
  // Preserve internal line breaks inside text remedies; trim only leading/trailing outer whitespace
  return normalized.trim();
}

function isProseInstructionLine(line) {
  return /^\s*(japa|vidhi|note|notes|phala|count|duration)\s*:/i.test(line);
}

const SCRIPT_LABELS = {
  deva: 'Devanagari',
  kn: 'Kannada',
  te: 'Telugu',
  ta: 'Tamil',
  ascii: 'ASCII/Latin'
};

export function detectScriptWarnings(content, langCode) {
  const warnings = [];
  const lines = String(content || '')
    .replace(/\r\n/g, '\n')
    .split('\n')
    .filter((ln) => ln.trim().length > 0 && !isProseInstructionLine(ln));

  const shlokaText = lines.join('\n');
  if (!shlokaText) return warnings;

  let deva = 0;
  let kn = 0;
  let te = 0;
  let ta = 0;
  let ascii = 0;
  let vedicSwaras = 0;

  for (let i = 0; i < shlokaText.length; i += 1) {
    const cp = shlokaText.charCodeAt(i);
    if (cp >= 0x0900 && cp <= 0x097F) deva += 1;
    else if (cp >= 0x0C80 && cp <= 0x0CFF) kn += 1;
    else if (cp >= 0x0C00 && cp <= 0x0C7F) te += 1;
    else if (cp >= 0x0B80 && cp <= 0x0BFF) ta += 1;
    else if ((cp >= 0x1CD0 && cp <= 0x1CFF) || (cp >= 0xA8E0 && cp <= 0xA8FF)) vedicSwaras += 1;
    else if ((cp >= 0x41 && cp <= 0x5A) || (cp >= 0x61 && cp <= 0x7A)) ascii += 1;
  }

  // Flag Vedic swaras stored under non-Devanagari language codes
  if (vedicSwaras > 0 && langCode !== 'sa' && langCode !== 'hi') {
    warnings.push('Contains Vedic swara marks (U+1CD0–1CFF / A8E0–A8FF) under a non-Devanagari language.');
  }

  const totalAlpha = deva + kn + te + ta + ascii;
  if (totalAlpha === 0) return warnings;

  const expectedScript =
    langCode === 'kn' ? 'kn'
      : langCode === 'te' ? 'te'
        : (langCode === 'sa' || langCode === 'hi') ? 'deva'
          : langCode === 'ta' ? 'ta'
            : null;

  if (!expectedScript) return warnings;

  const counts = { deva, kn, te, ta, ascii };
  const targetCount = counts[expectedScript];
  const dominant = Object.entries(counts).sort((a, b) => b[1] - a[1])[0];
  const [domKey, domCount] = dominant;

  if (ascii / totalAlpha > 0.65 && targetCount < 5) {
    warnings.push(`Mostly ASCII text under "${langCode}" (possible Baraha ANSI encoding).`);
  } else if (domKey !== expectedScript && domCount >= 6 && domCount > targetCount * 2) {
    warnings.push(
      `Script mismatch: language "${langCode}" expects ${SCRIPT_LABELS[expectedScript]}, detected mostly ${SCRIPT_LABELS[domKey]}.`
    );
  }

  return warnings;
}

export function validateAndBuildPreview(parsedRows, knownCategories, isSafePdfUrlFn) {
  const knownList = Array.isArray(knownCategories) ? knownCategories : [];
  const knownLower = new Map(knownList.map((c) => [c.toLowerCase(), c]));
  const unmappedSet = new Set();
  const seenIds = new Map();
  const rows = [];

  let validCount = 0;
  let errorCount = 0;
  let warningRowsCount = 0;

  for (let i = 0; i < parsedRows.length; i += 1) {
    const raw = parsedRows[i] || {};
    const rowNumber = i + 2; // 1-based CSV line (header = line 1)
    const errors = [];
    const warnings = [];

    const title = String(raw.title == null ? '' : raw.title).trim();
    const rawCategory = String(raw.category == null ? '' : raw.category).trim();
    const matchedKnownCat = rawCategory ? knownLower.get(rawCategory.toLowerCase()) : null;
    const category = matchedKnownCat || rawCategory || 'General';
    if (rawCategory && !matchedKnownCat) {
      unmappedSet.add(rawCategory);
    }

    const langInfo = normalizeLanguage(raw.language);
    if (!langInfo.recognized && langInfo.raw) {
      warnings.push(`Unrecognized language "${langInfo.raw}"; mapped to "en".`);
    }

    const typeInfo = normalizeType(raw.type);
    if (typeInfo.error) {
      errors.push(typeInfo.error);
    }
    const type = typeInfo.error ? 'text' : typeInfo.type;

    const tags = parseCsvTags(raw.tags);
    const content = normalizeMultilineContent(raw.content, type);

    if (!title) {
      errors.push('Missing title.');
    }
    if (!content) {
      errors.push(type === 'pdf' ? 'Missing PDF URL in content column.' : 'Missing remedy text in content column.');
    }

    if (type === 'pdf' && content) {
      const startsHttp = /^https?:\/\//i.test(content);
      if (!startsHttp) {
        errors.push('PDF content must start with https:// or http://.');
      } else if (/^http:\/\//i.test(content)) {
        warnings.push('Uses http:// instead of https:// (PDF preview/merge requires public https:// URLs).');
      } else if (typeof isSafePdfUrlFn === 'function' && !isSafePdfUrlFn(content)) {
        errors.push('PDF URL is invalid or points to a private/local address.');
      }
    }

    const idInfo = validateOrSanitizeId(raw.id, title);
    if (idInfo.error) {
      errors.push(idInfo.error);
    } else if (idInfo.sanitized) {
      warnings.push(`ID sanitized to "${idInfo.id}".`);
    }

    if (idInfo.id) {
      if (seenIds.has(idInfo.id)) {
        warnings.push(`Duplicate ID "${idInfo.id}" (also in row ${seenIds.get(idInfo.id)}); later row will overwrite.`);
      } else {
        seenIds.set(idInfo.id, rowNumber);
      }
    }

    if (type === 'text' && content) {
      const scriptWarns = detectScriptWarnings(content, langInfo.code);
      for (const sw of scriptWarns) warnings.push(sw);
    }

    const isValid = errors.length === 0;
    if (isValid) validCount += 1;
    else errorCount += 1;
    if (warnings.length > 0) warningRowsCount += 1;

    const singleLine = content.replace(/\s+/g, ' ').trim();
    const snippet = singleLine.length > 90 ? `${singleLine.slice(0, 90)}…` : singleLine;

    rows.push({
      rowNumber,
      id: idInfo.id,
      idDerived: idInfo.derived,
      title,
      rawCategory,
      category,
      isCustomCategory: Boolean(rawCategory && !matchedKnownCat),
      language: langInfo.code,
      rawLanguage: langInfo.raw,
      type,
      tags,
      content,
      snippet,
      errors,
      warnings,
      isValid
    });
  }

  return {
    rows,
    summary: {
      total: rows.length,
      valid: validCount,
      errors: errorCount,
      warnings: warningRowsCount
    },
    unmappedCategories: Array.from(unmappedSet)
  };
}

export function resolveFinalCategory(row, categoryMap) {
  if (!row.rawCategory) return 'General';
  if (!row.isCustomCategory) return row.category;
  const choice = categoryMap && categoryMap[row.rawCategory];
  if (!choice || choice === '__KEEP__') return row.rawCategory;
  return choice;
}

export function buildFirestorePayload(row, categoryMap, serverTimestampFn, userEmail, isExistingDoc) {
  const payload = {
    title: row.title,
    category: resolveFinalCategory(row, categoryMap),
    tags: Array.isArray(row.tags) ? row.tags : parseCsvTags(row.tags),
    language: row.language,
    type: row.type === 'pdf' ? 'pdf' : 'text',
    text_content: row.type === 'text' ? row.content : '',
    pdf_url: row.type === 'pdf' ? row.content : '',
    updatedAt: serverTimestampFn(),
    updatedBy: userEmail || ''
  };
  if (!isExistingDoc) {
    payload.createdAt = serverTimestampFn();
    payload.createdBy = userEmail || '';
  }
  return payload;
}

export function parseCsvWithPapa(Papa, csvText) {
  const cleaned = String(csvText == null ? '' : csvText).replace(/^\uFEFF/, '');
  const result = Papa.parse(cleaned, {
    header: true,
    skipEmptyLines: 'greedy',
    transformHeader: normalizeHeader
  });
  const fields = (result && result.meta && Array.isArray(result.meta.fields)) ? result.meta.fields : [];
  const data = Array.isArray(result && result.data) ? result.data : [];
  const parseErrors = Array.isArray(result && result.errors) ? result.errors : [];
  return { fields, data, parseErrors };
}

function csvEscape(val) {
  const s = String(val == null ? '' : val);
  if (/[",\r\n]/.test(s)) {
    return `"${s.replace(/"/g, '""')}"`;
  }
  return s;
}

export function generateTemplateCsv() {
  const header = EXPECTED_HEADERS.join(',');
  const sampleRow = [
    'surya-namaskara-te',
    'శ్రీ సూర్య అష్టోత్తర నామావళి (నమూనా)',
    'Graha Shanti',
    'te',
    'text',
    'surya, sunday, health, graha shanti',
    'ఓం సూర్యాయ నమః\nఓం ఆదిత్యాయ నమః\nJapa: 108 times every Sunday morning\nVidhi: Offer Arghya facing East after sunrise.'
  ].map(csvEscape).join(',');
  return `\uFEFF${header}\n${sampleRow}\n`;
}
