/**
 * Arunodaya Darpana — Classical Avakahada Chakra (108-syllable Nama Nakshatra mapping)
 * & Business Opening (Vyapara / Samstha Prarambha) 3-mode definitions.
 * Exact 1:1 port of AvakahadaChakra.kt.
 */
(function (root) {
  'use strict';

  const BUSINESS_MODES = [
    {
      id: 'PROPRIETOR',
      shortLabel: 'Proprietor',
      en: 'Proprietor (Single Owner)',
      kn: 'ಮಾಲೀಕರು (ಏಕ ಮಾಲೀಕತ್ವ)',
      hi: 'स्वामी (एकल स्वामित्व)',
      te: 'యజమాని (ఏక యజమాన్యం)',
      ta: 'உரிமையாளர் (தனி உரிமை)',
      sa: 'स्वामी (एकल स्वामित्वम्)'
    },
    {
      id: 'PARTNERSHIP',
      shortLabel: 'Partnership',
      en: 'Partnership (2 Key Partners)',
      kn: 'ಪಾಲುದಾರಿಕೆ (2 ಪ್ರಮುಖ ಪಾಲುದಾರರು)',
      hi: 'साझेदारी (2 प्रमुख भागीदार)',
      te: 'భాగస్వామ్యం (2 ప్రధాన భాగస్వాములు)',
      ta: 'கூட்டாண்மை (2 முக்கிய பங்குதாரர்கள்)',
      sa: 'सहभागिता (द्वौ प्रमुखौ)'
    },
    {
      id: 'COMPANY',
      shortLabel: 'Company',
      en: 'Company (Entity / Brand)',
      kn: 'ಕಂಪನಿ / ಸಂಸ್ಥೆ (ಬ್ರಾಂಡ್)',
      hi: 'कंपनी / संस्था (ब्रांड)',
      te: 'కంపెనీ / సంస్థ (బ్రాండ్)',
      ta: 'நிறுவனம் (பிராண்ட்)',
      sa: 'संस्था / व्यवसायनाम'
    }
  ];

  function businessModeLabel(modeId, lang) {
    const m = BUSINESS_MODES.find((x) => x.id === modeId) || BUSINESS_MODES[0];
    return m[lang] || m.en;
  }

  // [nakId, [[pada, rashiId, [syllableVariants]], ...]]
  const RAW_TABLE = [
    ['ASHWINI', [[1, 'MESHA', ['chu', 'choo']], [2, 'MESHA', ['che', 'chai']], [3, 'MESHA', ['cho']], [4, 'MESHA', ['la', 'laa']]]],
    ['BHARANI', [[1, 'MESHA', ['lee', 'li']], [2, 'MESHA', ['lu', 'loo']], [3, 'MESHA', ['le']], [4, 'MESHA', ['lo']]]],
    ['KRITTIKA', [[1, 'MESHA', ['a', 'aa', 'ah']], [2, 'VRISHABHA', ['ee', 'i']], [3, 'VRISHABHA', ['u', 'oo']], [4, 'VRISHABHA', ['e', 'ae']]]],
    ['ROHINI', [[1, 'VRISHABHA', ['o', 'oh']], [2, 'VRISHABHA', ['va', 'wa', 'vaa']], [3, 'VRISHABHA', ['vi', 'vee', 'wi']], [4, 'VRISHABHA', ['vu', 'voo', 'wu']]]],
    ['MRIGASHIRA', [[1, 'VRISHABHA', ['ve', 'we']], [2, 'VRISHABHA', ['vo', 'wo']], [3, 'MITHUNA', ['ka', 'kaa', 'ca']], [4, 'MITHUNA', ['ki', 'kee']]]],
    ['ARDRA', [[1, 'MITHUNA', ['ku', 'koo']], [2, 'MITHUNA', ['gha', 'gh']], [3, 'MITHUNA', ['ng', 'jn', 'n']], [4, 'MITHUNA', ['chha', 'chh', 'jh']]]],
    ['PUNARVASU', [[1, 'MITHUNA', ['ke', 'kay']], [2, 'MITHUNA', ['ko', 'co']], [3, 'MITHUNA', ['ha', 'haa']], [4, 'KARKA', ['hi', 'hee']]]],
    ['PUSHYA', [[1, 'KARKA', ['hu', 'hoo']], [2, 'KARKA', ['he', 'hay']], [3, 'KARKA', ['ho']], [4, 'KARKA', ['da', 'daa']]]],
    ['ASHLESHA', [[1, 'KARKA', ['di', 'dee']], [2, 'KARKA', ['du', 'doo']], [3, 'KARKA', ['de']], [4, 'KARKA', ['do']]]],
    ['MAGHA', [[1, 'SIMHA', ['ma', 'maa']], [2, 'SIMHA', ['mi', 'mee']], [3, 'SIMHA', ['mu', 'moo']], [4, 'SIMHA', ['me']]]],
    ['PURVA_PHALGUNI', [[1, 'SIMHA', ['mo']], [2, 'SIMHA', ['ta', 'taa']], [3, 'SIMHA', ['ti', 'tee']], [4, 'SIMHA', ['tu', 'too']]]],
    ['UTTARA_PHALGUNI', [[1, 'SIMHA', ['te']], [2, 'KANYA', ['to']], [3, 'KANYA', ['pa', 'paa']], [4, 'KANYA', ['pi', 'pee']]]],
    ['HASTA', [[1, 'KANYA', ['pu', 'poo']], [2, 'KANYA', ['sha', 'sh']], [3, 'KANYA', ['na', 'naa']], [4, 'KANYA', ['tha', 'th']]]],
    ['CHITRA', [[1, 'KANYA', ['pe']], [2, 'KANYA', ['po']], [3, 'TULA', ['ra', 'raa']], [4, 'TULA', ['ri', 'ree']]]],
    ['SWATI', [[1, 'TULA', ['ru', 'roo']], [2, 'TULA', ['re']], [3, 'TULA', ['ro']], [4, 'TULA', ['ta', 'tha']]]],
    ['VISHAKHA', [[1, 'TULA', ['ti', 'tee']], [2, 'TULA', ['tu', 'too']], [3, 'TULA', ['te']], [4, 'VRISHCHIKA', ['to']]]],
    ['ANURADHA', [[1, 'VRISHCHIKA', ['na', 'naa']], [2, 'VRISHCHIKA', ['ni', 'nee']], [3, 'VRISHCHIKA', ['nu', 'noo']], [4, 'VRISHCHIKA', ['ne']]]],
    ['JYESHTHA', [[1, 'VRISHCHIKA', ['no']], [2, 'VRISHCHIKA', ['ya', 'yaa']], [3, 'VRISHCHIKA', ['yi', 'yee']], [4, 'VRISHCHIKA', ['yu', 'yoo']]]],
    ['MULA', [[1, 'DHANU', ['ye']], [2, 'DHANU', ['yo']], [3, 'DHANU', ['bha', 'bh']], [4, 'DHANU', ['bhi']]]],
    ['PURVA_ASHADHA', [[1, 'DHANU', ['bhu', 'bhoo']], [2, 'DHANU', ['dha', 'dh']], [3, 'DHANU', ['pha', 'ph', 'fa', 'f']], [4, 'DHANU', ['dha']]]],
    ['UTTARA_ASHADHA', [[1, 'DHANU', ['bhe']], [2, 'MAKARA', ['bho']], [3, 'MAKARA', ['ja', 'jaa']], [4, 'MAKARA', ['ji', 'jee']]]],
    ['SHRAVANA', [[1, 'MAKARA', ['khi', 'khee', 'ju']], [2, 'MAKARA', ['khu', 'khoo', 'je']], [3, 'MAKARA', ['khe', 'jo']], [4, 'MAKARA', ['kho', 'gha']]]],
    ['DHANISHTA', [[1, 'MAKARA', ['ga', 'gaa']], [2, 'MAKARA', ['gi', 'gee']], [3, 'KUMBHA', ['gu', 'goo']], [4, 'KUMBHA', ['ge']]]],
    ['SHATABHISHA', [[1, 'KUMBHA', ['go']], [2, 'KUMBHA', ['sa', 'saa']], [3, 'KUMBHA', ['si', 'see', 'shi']], [4, 'KUMBHA', ['su', 'soo', 'shu']]]],
    ['PURVA_BHADRAPADA', [[1, 'KUMBHA', ['se', 'she']], [2, 'KUMBHA', ['so', 'sho']], [3, 'KUMBHA', ['da', 'daa']], [4, 'MEENA', ['di', 'dee']]]],
    ['UTTARA_BHADRAPADA', [[1, 'MEENA', ['du', 'doo']], [2, 'MEENA', ['tha', 'th']], [3, 'MEENA', ['jha', 'jh']], [4, 'MEENA', ['yna', 'dnya']]]],
    ['REVATI', [[1, 'MEENA', ['de']], [2, 'MEENA', ['do']], [3, 'MEENA', ['cha', 'ch']], [4, 'MEENA', ['chi', 'chee']]]]
  ];

  const SYLLABLE_ENTRIES = [];
  RAW_TABLE.forEach(([nakId, padas]) => {
    padas.forEach(([pada, rashiId, variants]) => {
      variants.forEach((v) => {
        SYLLABLE_ENTRIES.push({
          key: v.toLowerCase(),
          displaySyllable: v.charAt(0).toUpperCase() + v.slice(1),
          nakId,
          pada,
          rashiId
        });
      });
    });
  });
  [
    ['ba', 'Ba', 'ROHINI', 2, 'VRISHABHA'],
    ['be', 'Be', 'ROHINI', 2, 'VRISHABHA'],
    ['bi', 'Bi', 'ROHINI', 3, 'VRISHABHA'],
    ['bo', 'Bo', 'ROHINI', 4, 'VRISHABHA'],
    ['bu', 'Bu', 'ROHINI', 4, 'VRISHABHA'],
    ['ksh', 'Ksh', 'MRIGASHIRA', 3, 'MITHUNA'],
    ['shr', 'Shr', 'SHATABHISHA', 2, 'KUMBHA'],
    ['sri', 'Sri', 'SHATABHISHA', 3, 'KUMBHA'],
    ['shri', 'Shri', 'SHATABHISHA', 3, 'KUMBHA'],
    ['sy', 'Sy', 'SHATABHISHA', 3, 'KUMBHA'],
    ['za', 'Za', 'UTTARA_ASHADHA', 3, 'MAKARA'],
    ['ze', 'Ze', 'UTTARA_ASHADHA', 4, 'MAKARA'],
    ['zi', 'Zi', 'UTTARA_ASHADHA', 4, 'MAKARA'],
    ['zo', 'Zo', 'SHRAVANA', 4, 'MAKARA'],
    ['ce', 'Ce', 'PURVA_BHADRAPADA', 1, 'KUMBHA'],
    ['ci', 'Ci', 'SHATABHISHA', 3, 'KUMBHA'],
    ['cy', 'Cy', 'SHATABHISHA', 3, 'KUMBHA'],
    ['cu', 'Cu', 'MRIGASHIRA', 3, 'MITHUNA'],
    ['qu', 'Qu', 'MRIGASHIRA', 3, 'MITHUNA'],
    ['xa', 'Xa', 'SHATABHISHA', 2, 'KUMBHA'],
    ['z', 'Z', 'UTTARA_ASHADHA', 3, 'MAKARA'],
    ['b', 'B', 'ROHINI', 2, 'VRISHABHA'],
    ['c', 'C', 'MRIGASHIRA', 3, 'MITHUNA'],
    ['d', 'D', 'PUSHYA', 4, 'KARKA'],
    ['g', 'G', 'DHANISHTA', 1, 'MAKARA'],
    ['h', 'H', 'PUNARVASU', 3, 'MITHUNA'],
    ['j', 'J', 'UTTARA_ASHADHA', 3, 'MAKARA'],
    ['k', 'K', 'MRIGASHIRA', 3, 'MITHUNA'],
    ['l', 'L', 'ASHWINI', 4, 'MESHA'],
    ['m', 'M', 'MAGHA', 1, 'SIMHA'],
    ['n', 'N', 'ANURADHA', 1, 'VRISHCHIKA'],
    ['p', 'P', 'UTTARA_PHALGUNI', 3, 'KANYA'],
    ['q', 'Q', 'MRIGASHIRA', 3, 'MITHUNA'],
    ['r', 'R', 'CHITRA', 3, 'TULA'],
    ['s', 'S', 'SHATABHISHA', 2, 'KUMBHA'],
    ['t', 'T', 'PURVA_PHALGUNI', 2, 'SIMHA'],
    ['v', 'V', 'ROHINI', 2, 'VRISHABHA'],
    ['w', 'W', 'ROHINI', 2, 'VRISHABHA'],
    ['x', 'X', 'SHATABHISHA', 2, 'KUMBHA'],
    ['y', 'Y', 'JYESHTHA', 2, 'VRISHCHIKA']
  ].forEach(([key, displaySyllable, nakId, pada, rashiId]) => {
    SYLLABLE_ENTRIES.push({ key, displaySyllable, nakId, pada, rashiId });
  });

  const STRIP_PREFIX_RE = /^(m\/s\.?|messrs\.?|dr\.?|sri\.?|shri\.?|the\s+|new\s+)\s*/i;

  function cleanBrandName(raw) {
    let s = String(raw || '').trim();
    const stripped = s.replace(STRIP_PREFIX_RE, '').trim();
    if (stripped) s = stripped;
    return s.toLowerCase().replace(/[^a-z]/g, '');
  }

  function detectAmbiguity(cleaned) {
    if (cleaned.startsWith('c') && !cleaned.startsWith('ch')) {
      return "'C' can sound like 'S' (Shatabhisha/Purva Bhadra) or 'K' (Mrigashira/Punarvasu) — verify manually if needed.";
    }
    if (cleaned.startsWith('ge') || cleaned.startsWith('gi') || cleaned.startsWith('gy')) {
      return "'G' before E/I/Y can sound like 'J' (Uttara Ashadha/Shravana) or hard 'G' (Dhanishta).";
    }
    if (/^(kn|gn|ps|wr)/.test(cleaned)) {
      return 'Silent starting letter detected — confirm spoken first syllable and override below if needed.';
    }
    if (cleaned.startsWith('x') || cleaned.startsWith('q')) {
      return "Foreign starting letter — confirm phonetic pronunciation or override manually.";
    }
    if (cleaned.startsWith('ph')) {
      return "'Ph' may sound like 'Pha'/'Fa' (Purva Ashadha) — verify spoken sound.";
    }
    if (cleaned.startsWith('ai') || cleaned.startsWith('au')) {
      return 'Vowel diphthong starting sound — confirm Krittika vs Rohini pronunciation.';
    }
    return '';
  }

  function deriveFromName(companyName) {
    const cleaned = cleanBrandName(companyName);
    if (!cleaned) return null;
    let best = null;
    let bestLen = 0;
    for (let i = 0; i < SYLLABLE_ENTRIES.length; i++) {
      const e = SYLLABLE_ENTRIES[i];
      if (cleaned.startsWith(e.key) && e.key.length > bestLen) {
        best = e;
        bestLen = e.key.length;
      }
    }
    const matched = best || SYLLABLE_ENTRIES[0];
    const ambiguityNote = detectAmbiguity(cleaned);
    const V = root.VivahaVedic;
    const nakObj = V && V.nakshatraById ? V.nakshatraById(matched.nakId) : { id: matched.nakId, displayName: matched.nakId };
    const rashiObj = V && V.rashiById ? V.rashiById(matched.rashiId) : { id: matched.rashiId, sanskritName: matched.rashiId, displayLabel: matched.rashiId };
    return {
      cleanedPrefix: cleaned.slice(0, 4),
      matchedSyllable: matched.displaySyllable,
      nakId: matched.nakId,
      pada: matched.pada,
      rashiId: matched.rashiId,
      nakshatra: nakObj,
      rashi: rashiObj,
      isAmbiguous: Boolean(ambiguityNote),
      ambiguityNote
    };
  }

  root.AvakahadaChakra = {
    BUSINESS_MODES,
    businessModeLabel,
    SYLLABLE_ENTRIES,
    deriveFromName
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
