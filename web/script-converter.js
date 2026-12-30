/**
 * Arunodaya Darpana — Offline Indic Script Converter (Devanagari Pivot)
 * Converts Telugu (U+0C00–U+0C7F) <-> Kannada (U+0C80–U+0CFF) <-> Devanagari (U+0900–U+097F) -> ISO 15919
 * Preserves dandas (।, ॥), digits, punctuation, and line breaks.
 * Skips prose lines (Japa:, Vidhi:, Note:) from Sanskrit normalization rules.
 */

const SCRIPT_ALIASES = new Map([
  // Kannada
  ['kn', 'kn'],
  ['ka', 'kn'],
  ['kannada', 'kn'],
  ['kn-in', 'kn'],
  ['ಕನ್ನಡ', 'kn'],
  // Telugu
  ['te', 'te'],
  ['telugu', 'te'],
  ['te-in', 'te'],
  ['తెలుగు', 'te'],
  // Devanagari / Sanskrit / Hindi / Marathi
  ['sa', 'sa_deva'],
  ['hi', 'sa_deva'],
  ['mr', 'sa_deva'],
  ['sa_deva', 'sa_deva'],
  ['sa-deva', 'sa_deva'],
  ['sa_dev', 'sa_deva'],
  ['sanskrit', 'sa_deva'],
  ['devanagari', 'sa_deva'],
  ['deva', 'sa_deva'],
  ['hindi', 'sa_deva'],
  ['marathi', 'sa_deva'],
  ['देवनागरी', 'sa_deva'],
  ['संस्कृत', 'sa_deva'],
  ['संस्कृतम्', 'sa_deva'],
  ['हिंदी', 'sa_deva'],
  ['हिन्दी', 'sa_deva'],
  // English / ISO 15919
  ['en', 'iso15919'],
  ['english', 'iso15919'],
  ['iso', 'iso15919'],
  ['iso15919', 'iso15919'],
  ['iso-15919', 'iso15919'],
  ['iast', 'iso15919'],
  ['latin', 'iso15919']
]);

const PROSE_LINE_RE = /^\s*(japa|vidhi|note|notes|phala|count|duration)\s*:/i;

export function normalizeScriptCode(raw) {
  if (raw == null) return '';
  const cleaned = String(raw).trim();
  if (!cleaned) return '';
  const lower = cleaned.toLowerCase();
  return SCRIPT_ALIASES.get(lower) || SCRIPT_ALIASES.get(cleaned) || '';
}

export function scriptShortLabel(code) {
  switch (normalizeScriptCode(code)) {
    case 'kn': return 'KN';
    case 'te': return 'TE';
    case 'sa_deva': return 'DEVA';
    case 'iso15919': return 'ISO';
    default: return String(code || '').toUpperCase();
  }
}

function isProseLine(line) {
  return PROSE_LINE_RE.test(line);
}

/**
 * Detects the dominant Indic script in the shloka lines of a text using Unicode ranges.
 * Returns 'te', 'kn', 'sa_deva', or null if no Indic characters are present.
 */
export function detectSourceScript(text) {
  if (!text) return null;
  const lines = String(text).replace(/\r\n/g, '\n').replace(/\r/g, '\n').split('\n');
  let te = 0;
  let kn = 0;
  let deva = 0;
  for (const line of lines) {
    if (!line.trim() || isProseLine(line)) continue;
    for (let i = 0; i < line.length; i += 1) {
      const cp = line.charCodeAt(i);
      if (cp >= 0x0C00 && cp <= 0x0C7F) te += 1;
      else if (cp >= 0x0C80 && cp <= 0x0CFF) kn += 1;
      else if (cp >= 0x0900 && cp <= 0x097F && cp !== 0x0964 && cp !== 0x0965) deva += 1;
    }
  }
  const best = Math.max(te, kn, deva);
  if (best === 0) return null;
  if (te === best) return 'te';
  if (kn === best) return 'kn';
  return 'sa_deva';
}

function countIndicInLine(line) {
  let te = 0;
  let kn = 0;
  let deva = 0;
  for (let i = 0; i < line.length; i += 1) {
    const cp = line.charCodeAt(i);
    if (cp >= 0x0C00 && cp <= 0x0C7F) te += 1;
    else if (cp >= 0x0C80 && cp <= 0x0CFF) kn += 1;
    else if (cp >= 0x0900 && cp <= 0x097F && cp !== 0x0964 && cp !== 0x0965) deva += 1;
  }
  return { te, kn, deva };
}

// Convert a single code point from Telugu/Kannada/Devanagari -> Devanagari pivot
function charToDevanagari(ch, srcBase) {
  const cp = ch.charCodeAt(0);
  // Preserve dandas identically
  if (cp === 0x0964 || cp === 0x0965) return ch;
  if (srcBase === 0x0900) return ch;
  // Special Kannada LLLA (ೞ U+0CDE) -> Devanagari ऴ (U+0934)
  if (srcBase === 0x0C80 && cp === 0x0CDE) return '\u0934';
  // Telugu TSA/DZA (ౘ/ౙ) -> च/ज fallback
  if (srcBase === 0x0C00 && cp === 0x0C58) return '\u091A';
  if (srcBase === 0x0C00 && cp === 0x0C59) return '\u091C';

  if (cp >= srcBase && cp <= srcBase + 0x7F) {
    const off = cp - srcBase;
    if (
      (off >= 0x01 && off <= 0x03) || // chandrabindu, anusvara, visarga
      (off >= 0x05 && off <= 0x14) || // independent vowels
      (off >= 0x15 && off <= 0x39) || // consonants
      off === 0x3D ||                 // avagraha
      (off >= 0x3E && off <= 0x4D) || // matras + virama
      (off >= 0x60 && off <= 0x63) || // vocalic RR/LL + signs
      (off >= 0x66 && off <= 0x6F)    // digits
    ) {
      return String.fromCharCode(0x0900 + off);
    }
  }
  return ch;
}

// Convert Devanagari pivot string -> Telugu (0x0C00) or Kannada (0x0C80)
function devanagariToTargetBase(text, tgtBase) {
  if (tgtBase === 0x0900) return text;
  let out = '';
  for (let i = 0; i < text.length; i += 1) {
    const cp = text.charCodeAt(i);
    if (cp === 0x0964 || cp === 0x0965) {
      out += text[i];
      continue;
    }
    if (cp === 0x0950) {
      // Om (ॐ) -> ఓం / ಓಂ
      out += tgtBase === 0x0C00 ? 'ఓం' : 'ಓಂ';
      continue;
    }
    if (cp === 0x0934) {
      out += tgtBase === 0x0C80 ? '\u0CDE' : '\u0C33';
      continue;
    }
    if (cp === 0x0929) {
      out += String.fromCharCode(tgtBase + 0x28); // न fallback
      continue;
    }
    if (cp === 0x0931) {
      out += String.fromCharCode(tgtBase + 0x30); // र fallback
      continue;
    }
    if (cp >= 0x0900 && cp <= 0x097F) {
      const off = cp - 0x0900;
      if (
        (off >= 0x01 && off <= 0x03) ||
        (off >= 0x05 && off <= 0x14) ||
        (off >= 0x15 && off <= 0x39) ||
        off === 0x3D ||
        (off >= 0x3E && off <= 0x4D) ||
        (off >= 0x60 && off <= 0x63) ||
        (off >= 0x66 && off <= 0x6F)
      ) {
        out += String.fromCharCode(tgtBase + off);
        continue;
      }
    }
    out += text[i];
  }
  return out;
}

// Parasavarṇa lookup: consonant -> homorganic nasal
function homorganicNasal(cp) {
  if (cp >= 0x0915 && cp <= 0x0918) return '\u0919'; // क-घ -> ङ
  if (cp >= 0x091A && cp <= 0x091D) return '\u091E'; // च-झ -> ञ
  if (cp >= 0x091F && cp <= 0x0922) return '\u0923'; // ट-ढ -> ण
  if (cp >= 0x0924 && cp <= 0x0927) return '\u0928'; // त-ध -> न
  if (cp >= 0x092A && cp <= 0x092D) return '\u092E'; // प-भ -> म
  return null;
}

function isDevaLetter(cp) {
  return (cp >= 0x0904 && cp <= 0x0939) || (cp >= 0x093E && cp <= 0x094D) || (cp >= 0x0960 && cp <= 0x0963) || cp === 0x093D;
}

/**
 * Applies classical Sanskrit normalization rules on a Devanagari shloka line:
 * 1. Short e/o (ऎ/ऒ/े/ो variants 0x090E/0x0946/0x0912/0x094A) -> long ए/ओ/े/ो
 * 2. Apostrophe (' / ’) adjacent to Devanagari letters -> avagraha (ऽ U+093D)
 * 3. Parasavarṇa: anusvara (ं U+0902) directly before a vargiya stop consonant -> nasal + virama
 */
function normalizeSanskritDevaLine(line) {
  let s = line
    .replace(/\u090E/g, '\u090F')
    .replace(/\u0946/g, '\u0947')
    .replace(/\u0912/g, '\u0913')
    .replace(/\u094A/g, '\u094B');

  // Apostrophe -> avagraha (when next to Devanagari letters)
  let withAvagraha = '';
  for (let i = 0; i < s.length; i += 1) {
    const ch = s[i];
    if (ch === "'" || ch === '’' || ch === 'ʼ') {
      const prevCp = i > 0 ? s.charCodeAt(i - 1) : 0;
      const nextCp = i + 1 < s.length ? s.charCodeAt(i + 1) : 0;
      if (isDevaLetter(prevCp) || isDevaLetter(nextCp)) {
        withAvagraha += '\u093D';
        continue;
      }
    }
    withAvagraha += ch;
  }

  // Parasavarṇa within words
  let out = '';
  for (let i = 0; i < withAvagraha.length; i += 1) {
    const cp = withAvagraha.charCodeAt(i);
    if (cp === 0x0902 && i + 1 < withAvagraha.length) {
      const nasal = homorganicNasal(withAvagraha.charCodeAt(i + 1));
      if (nasal) {
        out += nasal + '\u094D';
        continue;
      }
    }
    out += withAvagraha[i];
  }
  return out;
}

const DEVA_VOWELS_ISO = {
  0x0905: 'a', 0x0906: 'ā', 0x0907: 'i', 0x0908: 'ī',
  0x0909: 'u', 0x090A: 'ū', 0x090B: 'r̥', 0x090C: 'l̥',
  0x090E: 'e', 0x090F: 'ē', 0x0910: 'ai',
  0x0912: 'o', 0x0913: 'ō', 0x0914: 'au',
  0x0960: 'r̥̄', 0x0961: 'l̥̄'
};

const DEVA_MATRAS_ISO = {
  0x093E: 'ā', 0x093F: 'i', 0x0940: 'ī',
  0x0941: 'u', 0x0942: 'ū', 0x0943: 'r̥', 0x0944: 'r̥̄',
  0x0946: 'e', 0x0947: 'ē', 0x0948: 'ai',
  0x094A: 'o', 0x094B: 'ō', 0x094C: 'au',
  0x0962: 'l̥', 0x0963: 'l̥̄'
};

const DEVA_CONSONANTS_ISO = {
  0x0915: 'k', 0x0916: 'kh', 0x0917: 'g', 0x0918: 'gh', 0x0919: 'ṅ',
  0x091A: 'c', 0x091B: 'ch', 0x091C: 'j', 0x091D: 'jh', 0x091E: 'ñ',
  0x091F: 'ṭ', 0x0920: 'ṭh', 0x0921: 'ḍ', 0x0922: 'ḍh', 0x0923: 'ṇ',
  0x0924: 't', 0x0925: 'th', 0x0926: 'd', 0x0927: 'dh', 0x0928: 'n',
  0x0929: 'ṉ', 0x092A: 'p', 0x092B: 'ph', 0x092C: 'b', 0x092D: 'bh',
  0x092E: 'm', 0x092F: 'y', 0x0930: 'r', 0x0931: 'ṟ', 0x0932: 'l',
  0x0933: 'ḷ', 0x0934: 'ḻ', 0x0935: 'v', 0x0936: 'ś', 0x0937: 'ṣ',
  0x0938: 's', 0x0939: 'h'
};

function devanagariToIso15919(text) {
  let out = '';
  for (let i = 0; i < text.length; i += 1) {
    const cp = text.charCodeAt(i);
    if (cp === 0x0964 || cp === 0x0965) {
      out += text[i]; // preserve dandas
      continue;
    }
    if (cp === 0x0950) {
      out += 'ōṁ';
      continue;
    }
    if (cp === 0x093D) {
      out += '’';
      continue;
    }
    if (cp === 0x0901) { out += 'm̐'; continue; }
    if (cp === 0x0902) { out += 'ṁ'; continue; }
    if (cp === 0x0903) { out += 'ḥ'; continue; }
    if (cp >= 0x0966 && cp <= 0x096F) {
      out += String(cp - 0x0966);
      continue;
    }
    if (DEVA_VOWELS_ISO[cp]) {
      out += DEVA_VOWELS_ISO[cp];
      continue;
    }
    if (DEVA_CONSONANTS_ISO[cp]) {
      out += DEVA_CONSONANTS_ISO[cp];
      const next = i + 1 < text.length ? text.charCodeAt(i + 1) : 0;
      if (next === 0x094D) {
        i += 1; // suppress inherent vowel
      } else if (DEVA_MATRAS_ISO[next]) {
        out += DEVA_MATRAS_ISO[next];
        i += 1;
      } else {
        out += 'a';
      }
      continue;
    }
    if (DEVA_MATRAS_ISO[cp]) {
      out += DEVA_MATRAS_ISO[cp];
      continue;
    }
    if (cp === 0x094D) continue;
    out += text[i];
  }
  return out;
}

function lineToDevanagari(line, fallbackSourceScript) {
  const counts = countIndicInLine(line);
  let lineScript = fallbackSourceScript;
  if (counts.te > 0 || counts.kn > 0 || counts.deva > 0) {
    if (counts.te >= counts.kn && counts.te >= counts.deva) lineScript = 'te';
    else if (counts.kn >= counts.te && counts.kn >= counts.deva) lineScript = 'kn';
    else lineScript = 'sa_deva';
  }
  const srcBase = lineScript === 'te' ? 0x0C00 : lineScript === 'kn' ? 0x0C80 : 0x0900;
  let deva = '';
  for (let i = 0; i < line.length; i += 1) {
    deva += charToDevanagari(line[i], srcBase);
  }
  return deva;
}

/**
 * Converts a Parihara remedy's text from sourceScript to targetAppLang via a Devanagari pivot.
 * Automatically falls back to Unicode script detection when sourceScript is missing or mismatched.
 */
export function convertPariharaText(text, sourceScript, targetAppLang) {
  const raw = String(text == null ? '' : text);
  if (!raw) return '';

  const target = normalizeScriptCode(targetAppLang) || 'iso15919';
  const normalizedMeta = normalizeScriptCode(sourceScript);
  const detected = detectSourceScript(raw);
  // Always trust actual Unicode shloka script if present (handles missing/mismatched metadata)
  const effectiveSource = detected || normalizedMeta;

  if (!effectiveSource) return raw;
  if (effectiveSource === target) return raw;
  if (effectiveSource === 'iso15919') return raw; // Latin -> Indic not requested

  const normalized = raw.replace(/\r\n/g, '\n').replace(/\r/g, '\n');
  const lines = normalized.split('\n');
  const outLines = lines.map((line) => {
    if (!line.trim()) return line;
    if (isProseLine(line)) {
      // Skip Sanskrit normalization rules on Japa:/Vidhi:/Note: prose lines;
      // still leave English prose intact (only transliterate if line itself contains Indic script)
      const c = countIndicInLine(line);
      if (c.te === 0 && c.kn === 0 && c.deva === 0) return line;
      const deva = lineToDevanagari(line, effectiveSource);
      if (target === 'iso15919') return devanagariToIso15919(deva);
      if (target === 'sa_deva') return deva;
      return devanagariToTargetBase(deva, target === 'te' ? 0x0C00 : 0x0C80);
    }

    const c = countIndicInLine(line);
    if (c.te === 0 && c.kn === 0 && c.deva === 0) return line;

    const devaRaw = lineToDevanagari(line, effectiveSource);
    const devaNorm = normalizeSanskritDevaLine(devaRaw);
    if (target === 'iso15919') return devanagariToIso15919(devaNorm);
    if (target === 'sa_deva') return devaNorm;
    return devanagariToTargetBase(devaNorm, target === 'te' ? 0x0C00 : 0x0C80);
  });

  return outLines.join('\n');
}
