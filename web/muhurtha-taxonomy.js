/**
 * Arunodaya Darpana — Canonical Shastric Muhurtha Taxonomy & Wizard Metadata
 *
 * CRITICAL PRESERVATION GUARANTEE:
 * - Does NOT modify, delete, rename, or weaken any rule in muhurtha_rules_21.json,
 *   shastric-filter.js, or profiles.js.
 * - Maps ALL 21 events from muhurtha_rules_21.json (+ SHOP_OPENING, NEW_JOB, BUSINESS_OPENING)
 *   as ruleTier: 'full' with additive UI metadata only.
 * - Adds 'standard' everyday events (Standard Panca-shuddhi + targeted filters + Disha Shula)
 *   and 'info' reference rites (authentic classical rules sheet, no fake date finder).
 */
(function (root) {
  'use strict';

  const RECENT_KEY = 'arunodaya_muhurtha_recent_events';
  const DRAFT_KEY = 'arunodaya_muhurtha_wizard_draft';
  const DEFAULT_QUICK_ACCESS = ['vivaha', 'gruhapravesha', 'namakarana', 'prayana_yatre'];

  const CATEGORIES = [
    {
      id: 'sanskaras',
      label: 'Ṣoḍaśa Saṁskāras',
      shortLabel: 'Saṁskāras',
      subtitle: 'Canonical lifecycle rites (#1–#15)',
      footnote: '#16 Antyeṣṭi is intentionally excluded from auspicious Muhūrtha search.'
    },
    {
      id: 'property',
      label: 'Home, Land & Vehicles',
      shortLabel: 'Gṛha & Vāstu',
      subtitle: 'Gṛha, land, water, vehicles & agriculture'
    },
    {
      id: 'career',
      label: 'Career, Business & Deals',
      shortLabel: 'Vṛtti & Vyāpāra',
      subtitle: 'Work, agreements, openings & finance'
    },
    {
      id: 'everyday',
      label: 'Daily & Everyday Needs',
      shortLabel: 'Nitya–Naimittika',
      subtitle: 'Travel, wellness, grooming & attire'
    },
    {
      id: 'devotion',
      label: 'Devotion & Parihāra',
      shortLabel: 'Upāsanā',
      subtitle: 'Mantra Dīkṣā, Homa, Śānti & remedies'
    }
  ];

  // Classical weekday Disha Shula table (0=Sun..6=Sat)
  const DISHA_SHULA = {
    EAST:  { id: 'EAST',  label: 'East (Pūrva)',  blockedDays: [1, 6], rule: 'Avoid East on Monday & Saturday.' },
    WEST:  { id: 'WEST',  label: 'West (Paścima)', blockedDays: [0, 5], rule: 'Avoid West on Sunday & Friday.' },
    NORTH: { id: 'NORTH', label: 'North (Uttara)', blockedDays: [2, 3], rule: 'Avoid North on Tuesday & Wednesday.' },
    SOUTH: { id: 'SOUTH', label: 'South (Dakṣiṇa)', blockedDays: [4],   rule: 'Avoid South on Thursday.' }
  };

  // Helper: map muhurtha_rules_21.json day strings & lagna names to engine indices
  const VARA_STR_TO_NUM = { Sun: 0, Mon: 1, Tue: 2, Wed: 3, Thu: 4, Fri: 5, Sat: 6 };
  const LAGNA_STR_TO_IDX = {
    Aries: 0, Taurus: 1, Gemini: 2, Cancer: 3, Leo: 4, Virgo: 5,
    Libra: 6, Scorpio: 7, Sagittarius: 8, Capricorn: 9, Aquarius: 10, Pisces: 11
  };
  const NAK_SETS = {
    CHARA: ['PUNARVASU', 'SWATI', 'SHRAVANA', 'DHANISHTA', 'SHATABHISHA'],
    STHIRA: ['ROHINI', 'UTTARA_PHALGUNI', 'UTTARA_ASHADHA', 'UTTARA_BHADRAPADA'],
    MRIDU: ['MRIGASHIRA', 'CHITRA', 'ANURADHA', 'REVATI'],
    KSHIPRA: ['ASHWINI', 'PUSHYA', 'HASTA']
  };
  const STANDARD_SHUDDHA_NAK = Array.from(new Set([
    ...NAK_SETS.KSHIPRA, ...NAK_SETS.MRIDU, ...NAK_SETS.STHIRA, ...NAK_SETS.CHARA
  ]));

  const EVENTS = [
    // === GROUP A: Ṣoḍaśa Saṁskāras (canonical lifecycle sequence) ===
    {
      id: 'garbhadhana',
      jsonRuleKey: 'garbhadhana',
      pairRuleKeys: ['nisheka'],
      categoryGroup: 'sanskaras',
      sequenceOrder: 1,
      ruleTier: 'full',
      title: 'Garbhādhāna (Niṣeka)',
      shortLabel: 'Garbhādhāna',
      subtitle: 'Conception & Niṣeka rite (JSON #1 & #2)',
      requiredInputs: 'GROOM_BRIDE',
      defaultWindowDays: 60,
      ruleNotes: 'Uses full 2-tier engine from muhurtha_rules_21.json (garbhadhana & nisheka). Shukla/Krishna 2, 3, 5, 7, 10, 13; Mon/Wed/Thu/Fri; Rohini, Mrigashira, Uttara trio, Hasta, Swati, Anuradha, Shravana, Dhanishta, Shatabhisha, Revati.',
      fallbackProfile: {
        id: 'JSON_GARBHADHANA', en: 'Garbhadhana (Nisheka)', kn: 'ಗರ್ಭಾಧಾನ (ನಿಷೇಕ)', sa: 'गर्भाधानम् (निषेकः)',
        mode: 'GROOM_BRIDE', participantLabel: 'Couple',
        targetKpCusps: [5], requiredKpHouses: [2, 5, 11], pureHouses: [5, 8], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: false,
        allowedShukla: [2, 3, 5, 7, 10, 13], allowedKrishna: [2, 3, 5, 7, 10, 13],
        allowedNak: ['ROHINI', 'MRIGASHIRA', 'UTTARA_PHALGUNI', 'HASTA', 'SWATI', 'ANURADHA', 'UTTARA_ASHADHA', 'SHRAVANA', 'DHANISHTA', 'SHATABHISHA', 'UTTARA_BHADRAPADA', 'REVATI'],
        allowedLagnaIndices: [1, 2, 3, 5, 6, 8, 11],
        avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: false,
        excludeGuru: true, excludeShukra: true, blockedContextualPanchakas: ['MRITYU', 'ROGA'],
        ruleKey: 'garbhadhana', preNoonOnly: false
      }
    },
    {
      id: 'pumsavana',
      jsonRuleKey: 'pumsavana',
      categoryGroup: 'sanskaras',
      sequenceOrder: 2,
      ruleTier: 'full',
      title: 'Puṁsavana',
      shortLabel: 'Puṁsavana',
      subtitle: 'Prenatal protection & well-being (JSON #3)',
      requiredInputs: 'MOTHER',
      defaultWindowDays: 45,
      ruleNotes: 'Mon/Wed/Thu/Fri; Tithis 2, 3, 5, 7, 10; Aries/Sagittarius/Pisces Lagnas; Punarvasu, Pushya, Hasta, Mrigashira, Shravana, Rohini.',
      fallbackProfile: {
        id: 'JSON_PUMSAVANA', en: 'Pumsavana', kn: 'ಪುಂಸವನ', sa: 'पुंसवनम्',
        mode: 'MOTHER', participantLabel: 'Expectant Mother',
        targetKpCusps: [5], requiredKpHouses: [5, 11], pureHouses: [5, 8], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: false,
        allowedShukla: [2, 3, 5, 7, 10], allowedKrishna: [2, 3, 5, 7, 10],
        allowedNak: ['PUNARVASU', 'PUSHYA', 'HASTA', 'MRIGASHIRA', 'SHRAVANA', 'ROHINI'],
        allowedLagnaIndices: [0, 8, 11],
        avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: false,
        excludeGuru: true, excludeShukra: true, blockedContextualPanchakas: ['ROGA', 'MRITYU'],
        ruleKey: 'pumsavana', preNoonOnly: false
      }
    },
    {
      id: 'seemanta',
      jsonRuleKey: 'seemanta',
      mappedProfileId: 'SEEMANTA',
      categoryGroup: 'sanskaras',
      sequenceOrder: 3,
      ruleTier: 'full',
      title: 'Sīmantonnayana (Sīmanta)',
      shortLabel: 'Sīmanta',
      subtitle: 'Hair-parting prenatal rite (JSON #4)',
      requiredInputs: 'MOTHER',
      defaultWindowDays: 60,
      ruleNotes: 'Full engine (SEEMANTA): Shukla Paksha 2, 3, 5, 7, 10; Mon/Wed/Fri; Aries/Sagittarius/Pisces Lagna; Rohini, Mrigashira, Punarvasu, Pushya, Hasta, Shravana.'
    },
    {
      id: 'jatakarma',
      categoryGroup: 'sanskaras',
      sequenceOrder: 4,
      ruleTier: 'info',
      title: 'Jātakarma',
      shortLabel: 'Jātakarma',
      subtitle: 'Birth-time rite (classical reference)',
      requiredInputs: 'NONE',
      ruleNotes: 'Performed immediately after birth before cutting the umbilical cord (or within the first day). Because its timing is governed by the moment of birth itself, no advance Muhūrtha date scan is performed.',
      infoSheet: {
        timing: 'Immediately at birth (Prasava-kāla), prior to or alongside Nāla-cchedana.',
        keyRites: [
          'Medhājanana: touching the newborn’s tongue with golden spoon dipped in ghee and honey (Prāśana).',
          'Āyuṣya-karaṇa: whispering Vedic blessings into the child’s right ear for longevity and intellect.',
          'Recording exact local birth time, place, Tithi, Nakṣatra, Yoga, Karaṇa, and Lagna for the Janma Patrika.'
        ],
        classicalNote: 'In modern hospital deliveries, families often perform a condensed Saṅkalpa and honey-ghee rite shortly after discharge or combine its auspicious prayers alongside Nāmakaraṇa.'
      }
    },
    {
      id: 'namakarana',
      jsonRuleKey: 'namakarana',
      mappedProfileId: 'NAMAKARANA',
      categoryGroup: 'sanskaras',
      sequenceOrder: 5,
      ruleTier: 'full',
      title: 'Nāmakaraṇa',
      shortLabel: 'Nāmakaraṇa',
      subtitle: 'Naming ceremony (JSON #5)',
      requiredInputs: 'CHILD',
      defaultWindowDays: 45,
      ruleNotes: 'Full engine (NAMAKARANA): Fixed Lagnas (Taurus, Leo, Scorpio, Aquarius); Chara/Sthira/Mridu/Kshipra nakshatras; pure H8; traditionally 11th/12th day or later auspicious day.'
    },
    {
      id: 'tottilu',
      jsonRuleKey: 'tottilu',
      categoryGroup: 'sanskaras',
      sequenceOrder: 5.5,
      ruleTier: 'full',
      title: 'Toṭṭilu (Cradle Ceremony)',
      shortLabel: 'Toṭṭilu',
      subtitle: 'Karnataka cradle rite (JSON #7)',
      requiredInputs: 'CHILD',
      defaultWindowDays: 45,
      ruleNotes: 'Preserved from muhurtha_rules_21.json (#7 tottilu): Mon/Wed/Thu/Fri; Tithis 2,3,5,7,10,13; Fixed Lagnas; Rohini, Mrigashira, Punarvasu, Pushya, Uttara trio, Hasta, Swati, Anuradha, Shravana, Revati.',
      fallbackProfile: {
        id: 'JSON_TOTTILU', en: 'Tottilu (Cradle Ceremony)', kn: 'ತೊಟ್ಟಿಲು ಶಾಸ್ತ್ರ', sa: 'दोला-संस्कारः',
        mode: 'CHILD', participantLabel: 'Child',
        targetKpCusps: [1, 5], requiredKpHouses: [1, 4, 5, 11], pureHouses: [8], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: true,
        allowedShukla: [2, 3, 5, 7, 10, 13], allowedKrishna: [2, 3, 5, 7, 10, 13],
        allowedNak: ['ROHINI', 'MRIGASHIRA', 'PUNARVASU', 'PUSHYA', 'UTTARA_PHALGUNI', 'HASTA', 'SWATI', 'ANURADHA', 'UTTARA_ASHADHA', 'SHRAVANA', 'UTTARA_BHADRAPADA', 'REVATI'],
        allowedLagnaIndices: [1, 4, 7, 10],
        avoidRikta: true, avoidAmavasya: true, avoidVishti: false, requireShukla: false, preferUttarayana: false,
        excludeGuru: false, excludeShukra: false, blockedContextualPanchakas: ['MRITYU', 'ROGA'],
        ruleKey: 'tottilu', preNoonOnly: false
      }
    },
    {
      id: 'nishkramana',
      categoryGroup: 'sanskaras',
      sequenceOrder: 6,
      ruleTier: 'standard',
      title: 'Niṣkramaṇa',
      shortLabel: 'Niṣkramaṇa',
      subtitle: 'First outing to see Sun & Moon',
      requiredInputs: 'CHILD',
      defaultWindowDays: 30,
      ruleNotes: 'Standard Pañca-śuddhi: classically in the 3rd or 4th month; auspicious soft/movable/swift nakshatras, clean daylight window avoiding Rahu Kala.',
      fallbackProfile: {
        id: 'STD_NISHKRAMANA', en: 'Nishkramana (First Outing)', kn: 'ನಿಷ್ಕ್ರಮಣ', sa: 'निष्क्रमणम्',
        mode: 'CHILD', participantLabel: 'Child',
        targetKpCusps: [1, 3], requiredKpHouses: [1, 3, 11], pureHouses: [8], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: true,
        allowedShukla: [2, 3, 5, 7, 10, 13], allowedKrishna: [2, 3, 5, 7, 10, 13],
        allowedNak: [...NAK_SETS.KSHIPRA, ...NAK_SETS.MRIDU, 'PUNARVASU', 'ROHINI', 'SHRAVANA'],
        avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: false,
        excludeGuru: false, excludeShukra: false, blockedContextualPanchakas: ['MRITYU', 'ROGA'],
        ruleKey: 'nishkramana', preNoonOnly: false
      }
    },
    {
      id: 'annaprashana',
      jsonRuleKey: 'annaprashana',
      mappedProfileId: 'ANNA_PRASHANA',
      categoryGroup: 'sanskaras',
      sequenceOrder: 7,
      ruleTier: 'full',
      title: 'Annaprāśana',
      shortLabel: 'Annaprāśana',
      subtitle: 'First solid food (JSON #8 · H10 empty)',
      requiredInputs: 'CHILD',
      defaultWindowDays: 60,
      ruleNotes: 'Full engine (ANNA_PRASHANA): preserves mandatory planet-free 10th house rule, pure H8, Taurus/Gemini/Cancer/Sagittarius/Pisces Lagnas, and gentle nakshatras.'
    },
    {
      id: 'choodakarma',
      jsonRuleKey: 'choodakarma',
      categoryGroup: 'sanskaras',
      sequenceOrder: 8,
      ruleTier: 'full',
      title: 'Cūḍākaraṇa (Caula / Muṇḍana)',
      shortLabel: 'Cūḍākaraṇa',
      subtitle: 'First tonsure ceremony (JSON #10)',
      requiredInputs: 'CHILD',
      defaultWindowDays: 60,
      ruleNotes: 'Preserved from muhurtha_rules_21.json (#10 choodakarma): Mon/Wed/Thu/Fri; Tithis 2,3,5,7,10,13; Uttama nakshatras (Ashwini, Mrigashira, Punarvasu, Pushya, Hasta, Chitra, Swati, Shravana, Dhanishta, Shatabhisha, Revati) + Madhyama (Rohini, Jyeshtha, Uttara trio).',
      fallbackProfile: {
        id: 'JSON_CHOODAKARMA', en: 'Choodakarma (Mundan)', kn: 'ಚೌಲ (ಮುಂಡನ)', sa: 'चूडाकरणम्',
        mode: 'CHILD', participantLabel: 'Child',
        targetKpCusps: [1, 5], requiredKpHouses: [1, 5, 11], pureHouses: [8], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: false,
        allowedShukla: [2, 3, 5, 7, 10, 13], allowedKrishna: [2, 3, 5, 7, 10, 13],
        allowedNak: ['ASHWINI', 'MRIGASHIRA', 'PUNARVASU', 'PUSHYA', 'HASTA', 'CHITRA', 'SWATI', 'SHRAVANA', 'DHANISHTA', 'SHATABHISHA', 'REVATI', 'ROHINI', 'JYESHTHA', 'UTTARA_PHALGUNI', 'UTTARA_ASHADHA', 'UTTARA_BHADRAPADA'],
        allowedLagnaIndices: [1, 2, 3, 5, 8, 11],
        avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: true,
        excludeGuru: true, excludeShukra: true, blockedContextualPanchakas: ['MRITYU', 'ROGA'],
        ruleKey: 'choodakarma', preNoonOnly: false
      }
    },
    {
      id: 'karnavedhana',
      jsonRuleKey: 'karnavedhana',
      categoryGroup: 'sanskaras',
      sequenceOrder: 9,
      ruleTier: 'full',
      title: 'Karṇavedha',
      shortLabel: 'Karṇavedha',
      subtitle: 'Ear-piercing rite (JSON #9)',
      requiredInputs: 'CHILD',
      defaultWindowDays: 60,
      ruleNotes: 'Regional ordering note: some South Indian traditions perform Karṇavedha before Cūḍākaraṇa, while several Gṛhyasūtra sequences list Cūḍākaraṇa first. Uses full JSON #9 rules: Mon/Wed/Thu/Fri; Tithis 2,3,5,7,10,13.',
      fallbackProfile: {
        id: 'JSON_KARNAVEDHANA', en: 'Karnavedhana (Ear Piercing)', kn: 'ಕರ್ಣವೇಧ', sa: 'कर्णवेधः',
        mode: 'CHILD', participantLabel: 'Child',
        targetKpCusps: [1, 3], requiredKpHouses: [1, 3, 11], pureHouses: [8], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: false,
        allowedShukla: [2, 3, 5, 7, 10, 13], allowedKrishna: [2, 3, 5, 7, 10, 13],
        allowedNak: ['ASHWINI', 'MRIGASHIRA', 'PUNARVASU', 'PUSHYA', 'HASTA', 'CHITRA', 'SHRAVANA', 'DHANISHTA', 'REVATI'],
        allowedLagnaIndices: [1, 2, 3, 5, 6, 8, 11],
        avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: false,
        excludeGuru: true, excludeShukra: true, blockedContextualPanchakas: ['ROGA', 'MRITYU'],
        ruleKey: 'karnavedhana', preNoonOnly: false
      }
    },
    {
      id: 'vidyarambha',
      jsonRuleKey: 'aksharabhyasa',
      pairRuleKeys: ['vidyarambha'],
      categoryGroup: 'sanskaras',
      sequenceOrder: 10,
      ruleTier: 'full',
      title: 'Vidyārambha (Akṣarābhyāsa)',
      shortLabel: 'Vidyārambha',
      subtitle: 'Initiation into letters (JSON #11 & #12)',
      requiredInputs: 'CHILD',
      defaultWindowDays: 60,
      ruleNotes: 'Preserved from muhurtha_rules_21.json (#11 aksharabhyasa & #12 vidyarambha): Mon/Wed/Thu/Fri; Tithis 2,3,5,7,10,13; Ashwini, Rohini, Mrigashira, Punarvasu, Pushya, Hasta, Chitra, Swati, Anuradha, Shravana, Revati.',
      fallbackProfile: {
        id: 'JSON_AKSHARABHYASA', en: 'Vidyarambha (Aksharabhyasa)', kn: 'ಅಕ್ಷರಾಭ್ಯಾಸ (ವಿದ್ಯಾರಂಭ)', sa: 'विद्यारम्भः (अक्षराभ्यासः)',
        mode: 'CHILD', participantLabel: 'Child',
        targetKpCusps: [4, 5], requiredKpHouses: [4, 5, 9, 11], pureHouses: [8], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: true,
        allowedShukla: [2, 3, 5, 7, 10, 13], allowedKrishna: [2, 3, 5, 7, 10, 13],
        allowedNak: ['ASHWINI', 'ROHINI', 'MRIGASHIRA', 'PUNARVASU', 'PUSHYA', 'HASTA', 'CHITRA', 'SWATI', 'ANURADHA', 'SHRAVANA', 'REVATI'],
        allowedLagnaIndices: [1, 2, 4, 5, 7, 8, 10, 11],
        avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: true,
        excludeGuru: true, excludeShukra: true, blockedContextualPanchakas: ['MRITYU', 'ROGA'],
        ruleKey: 'aksharabhyasa', preNoonOnly: false
      }
    },
    {
      id: 'upanayana',
      jsonRuleKey: 'upanayana',
      mappedProfileId: 'UPANAYANA',
      categoryGroup: 'sanskaras',
      sequenceOrder: 11,
      ruleTier: 'full',
      title: 'Upanayana (Brahmopadeśa)',
      shortLabel: 'Upanayana',
      subtitle: 'Sacred thread · pre-noon · Meena/Chaitra OK (JSON #13)',
      requiredInputs: 'VATU',
      defaultWindowDays: 90,
      ruleNotes: 'Full engine (UPANAYANA): strictly pre-noon (<12:00 PM) Lagna check and Meena/Chaitra Shoonya Masa exception preserved untouched.'
    },
    {
      id: 'vedarambha',
      categoryGroup: 'sanskaras',
      sequenceOrder: 12,
      ruleTier: 'info',
      title: 'Vedārambha',
      shortLabel: 'Vedārambha',
      subtitle: 'Beginning of Vedic study (classical reference)',
      requiredInputs: 'NONE',
      ruleNotes: 'Traditionally begun immediately after Upanayana (or within one year on a Śubha Uttarāyaṇa morning) under the guidance of a Guru.',
      infoSheet: {
        timing: 'Typically immediately follows Upanayana or on an auspicious Uttarāyaṇa morning (Śukla Pakṣa, Guru/Budha/Śukra vāra).',
        keyRites: [
          'Śākhā-prārambha: invocation to the student’s Vedic Śākhā, Ṛṣi, and Chandas.',
          'Offering Samidhs (Samidādhāna) and reciting the first Mantra/Anuvāka after the Ācārya.',
          'Avoid Anadhyayana days (Pratipadā, Aṣṭamī, Caturdaśī, Pūrṇimā, Amāvāsyā, Saṅkrānti).'
        ],
        classicalNote: 'Verify Anadhyayana status in the Daily Pañcāṅga / Calendar tab before commencing a new Vedic text or recitational vow.'
      }
    },
    {
      id: 'keshanta',
      categoryGroup: 'sanskaras',
      sequenceOrder: 13,
      ruleTier: 'info',
      title: 'Keśānta (Godāna)',
      shortLabel: 'Keśānta',
      subtitle: 'Coming-of-age vow (classical reference)',
      requiredInputs: 'NONE',
      ruleNotes: 'Classical rite observed around age 16 during Brahmacarya, involving ceremonial tonsure, vow renewal, and dāna of a cow (Godāna).',
      infoSheet: {
        timing: 'Observed around the 16th year in Uttarāyaṇa, Śukla Pakṣa, following the same purity canons as Cūḍākaraṇa.',
        keyRites: [
          'Symbolic trimming/shaving followed by Vrata renewal and Ācārya blessings.',
          'Godāna (or equivalent gift/charity) honoring the preceptor.',
          'Silence (Mauna) and disciplined Brahmacarya observance following the rite.'
        ],
        classicalNote: 'In contemporary practice this rite is rarely scheduled independently and is often recalled symbolically before Samāvartana / Vivāha.'
      }
    },
    {
      id: 'samavartana',
      categoryGroup: 'sanskaras',
      sequenceOrder: 14,
      ruleTier: 'info',
      title: 'Samāvartana (Snātaka)',
      shortLabel: 'Samāvartana',
      subtitle: 'Completion of Vedic study (classical reference)',
      requiredInputs: 'NONE',
      ruleNotes: 'Graduation from Brahmacarya into the Snātaka stage. Commonly performed on the morning preceding Vivāha in South Indian traditions.',
      infoSheet: {
        timing: 'Classically after completion of Vedic study; in modern Karnataka/South Indian weddings it is performed as part of the pre-Vivāha Snātaka ritual (Kāśī-yātrā).',
        keyRites: [
          'Avabhṛtha-snāna (ceremonial bath) marking completion of the student vows.',
          'Guru-dakṣiṇā offered to the Ācārya.',
          'Receiving staff/umbrella/sandals signifying readiness for Gṛhastha life.'
        ],
        classicalNote: 'When combined with marriage, schedule the ceremony using the full Vivāha Muhūrtha search below.'
      }
    },
    {
      id: 'vivaha',
      jsonRuleKey: 'vivaha',
      mappedProfileId: 'VIVAHA',
      categoryGroup: 'sanskaras',
      sequenceOrder: 15,
      ruleTier: 'full',
      title: 'Vivāha (Marriage)',
      shortLabel: 'Vivāha',
      subtitle: 'Full marriage Muhūrtha & KP 7th CSL (JSON #14)',
      requiredInputs: 'GROOM_BRIDE',
      defaultWindowDays: 90,
      ruleNotes: 'Full engine (VIVAHA): Bhrigu Shatka (Venus in 6th), Kujashtama (Mars in 8th), Guru/Shukra Asta, Shoonya Masa, Dosha Nullification Shield, and Bride/Groom Tarabala & Chandrabala.'
    },
    {
      id: 'vadhoo_pravesha',
      jsonRuleKey: 'vadhoo_pravesha',
      categoryGroup: 'sanskaras',
      sequenceOrder: 15.5,
      ruleTier: 'full',
      title: 'Vadhū Praveśa',
      shortLabel: 'Vadhū Praveśa',
      subtitle: 'Bride’s ceremonial home entry (JSON #15)',
      requiredInputs: 'GROOM_BRIDE',
      defaultWindowDays: 45,
      ruleNotes: 'Preserved from muhurtha_rules_21.json (#15 vadhoo_pravesha): Fixed Lagnas (Taurus, Leo, Scorpio, Aquarius); Mon/Wed/Thu/Fri; Tithis 2,3,5,7,10,13.',
      fallbackProfile: {
        id: 'JSON_VADHOO_PRAVESHA', en: 'Vadhoo Pravesha', kn: 'ವಧೂ ಪ್ರವೇಶ', sa: 'वधूप्रवेशः',
        mode: 'GROOM_BRIDE', participantLabel: 'Groom & Bride',
        targetKpCusps: [4, 7], requiredKpHouses: [2, 4, 7, 11], pureHouses: [4, 8], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: true,
        allowedShukla: [2, 3, 5, 7, 10, 13], allowedKrishna: [2, 3, 5, 7, 10, 13],
        allowedNak: ['ROHINI', 'MRIGASHIRA', 'UTTARA_PHALGUNI', 'HASTA', 'CHITRA', 'SWATI', 'ANURADHA', 'UTTARA_ASHADHA', 'SHRAVANA', 'UTTARA_BHADRAPADA', 'REVATI'],
        allowedLagnaIndices: [1, 4, 7, 10],
        avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: false,
        excludeGuru: true, excludeShukra: true, blockedContextualPanchakas: ['AGNI', 'MRITYU'],
        ruleKey: 'vadhoo_pravesha', preNoonOnly: false
      }
    },

    // === GROUP B: Home, Land & Vehicles (Gṛha & Vāstu) ===
    {
      id: 'gruharambha',
      jsonRuleKey: 'gruharambha',
      mappedProfileId: 'GRUHARAMBHA',
      categoryGroup: 'property',
      sequenceOrder: 1,
      ruleTier: 'full',
      title: 'Bhūmi Pūjā / Śilānyāsa',
      shortLabel: 'Bhūmi Pūjā',
      subtitle: 'Gṛhārambha foundation rite (JSON #19)',
      requiredInputs: 'PROPERTY',
      defaultWindowDays: 60,
      ruleNotes: 'Full engine (GRUHARAMBHA): Wed/Thu/Fri; Tithis 3, 5, 7, 10, 13; Sthira/Mridu + Pushya/Hasta; blocks Agni Panchaka.'
    },
    {
      id: 'kooparambha',
      jsonRuleKey: 'kooparambha',
      categoryGroup: 'property',
      sequenceOrder: 2,
      ruleTier: 'full',
      title: 'Kūpa-khanana (Well / Borewell)',
      shortLabel: 'Kūpa-khanana',
      subtitle: 'Water source / borewell start (JSON #18)',
      requiredInputs: 'PROPERTY',
      defaultWindowDays: 45,
      ruleNotes: 'Preserved from muhurtha_rules_21.json (#18 kooparambha): Water/Earth Lagnas (Taurus, Cancer, Scorpio, Capricorn, Pisces); Mon/Wed/Thu/Fri; Jala-oriented nakshatras.',
      fallbackProfile: {
        id: 'JSON_KOOPARAMBHA', en: 'Kooparambha (Well / Borewell)', kn: 'ಕೂಪಾರಂಭ (ಬೋರ್‌ವೆಲ್)', sa: 'कूपारम्भः',
        mode: 'YAJAMANA', participantLabel: 'Yajamana',
        targetKpCusps: [4], requiredKpHouses: [4, 11], pureHouses: [4, 8], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: false,
        allowedShukla: [2, 3, 5, 7, 10, 13], allowedKrishna: [2, 3, 5, 7, 10, 13],
        allowedNak: ['ROHINI', 'MRIGASHIRA', 'PUSHYA', 'UTTARA_PHALGUNI', 'HASTA', 'ANURADHA', 'PURVA_ASHADHA', 'UTTARA_ASHADHA', 'SHRAVANA', 'SHATABHISHA', 'UTTARA_BHADRAPADA', 'REVATI'],
        allowedLagnaIndices: [1, 3, 7, 9, 11],
        avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: false,
        excludeGuru: true, excludeShukra: true, blockedContextualPanchakas: ['AGNI', 'MRITYU'],
        ruleKey: 'kooparambha', preNoonOnly: false
      }
    },
    {
      id: 'dvara_bandha',
      categoryGroup: 'property',
      sequenceOrder: 3,
      ruleTier: 'standard',
      title: 'Dvāra-bandha (Main Door Frame)',
      shortLabel: 'Dvāra-bandha',
      subtitle: 'Threshold & frame installation',
      requiredInputs: 'PROPERTY',
      defaultWindowDays: 45,
      ruleNotes: 'Standard Pañca-śuddhi: Sthira & Mridu nakshatras, fixed Lagnas preferred, avoid Rikta/Amavasya/Vishti.',
      fallbackProfile: {
        id: 'STD_DVARA_BANDHA', en: 'Dvara-bandha (Main Door)', kn: 'ದ್ವಾರ ಬಂಧ', sa: 'द्वारबन्धः',
        mode: 'YAJAMANA', participantLabel: 'Yajamana',
        targetKpCusps: [4], requiredKpHouses: [4, 11], pureHouses: [4, 8], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: true,
        allowedShukla: [2, 3, 5, 7, 10, 13], allowedKrishna: [2, 3, 5, 7, 10, 13],
        allowedNak: [...NAK_SETS.STHIRA, ...NAK_SETS.MRIDU, 'PUSHYA', 'HASTA'],
        avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: false,
        excludeGuru: true, excludeShukra: true, blockedContextualPanchakas: ['AGNI'],
        ruleKey: 'dvara_bandha', preNoonOnly: false
      }
    },
    {
      id: 'gruhapravesha',
      jsonRuleKey: 'gruhapravesha',
      mappedProfileId: 'GRUHA_PRAVESHA',
      categoryGroup: 'property',
      sequenceOrder: 4,
      ruleTier: 'full',
      title: 'Gṛhapraveśa',
      shortLabel: 'Gṛhapraveśa',
      subtitle: 'Apūrva / Sapūrva housewarming (JSON #20)',
      requiredInputs: 'PROPERTY_TYPE',
      defaultWindowDays: 90,
      ruleNotes: 'Full engine (GRUHA_PRAVESHA): Fixed Lagnas (Taurus, Leo, Aquarius); Sthira & Mridu nakshatras; Kujashtama (Mars in 8th) & Agni Panchaka blocked. Supports Apūrva (new) and Sapūrva (existing/renovated).'
    },
    {
      id: 'property_registration',
      categoryGroup: 'property',
      sequenceOrder: 5,
      ruleTier: 'standard',
      title: 'Property Purchase / Registration',
      shortLabel: 'Property Deed',
      subtitle: 'Sale deed, plot or flat registration',
      requiredInputs: 'PROPERTY',
      defaultWindowDays: 30,
      ruleNotes: 'Standard Pañca-śuddhi: Sthira/Mridu/Kshipra nakshatras; Mon/Wed/Thu/Fri; avoids Rikta, Vishti & Ashtama Chandra.',
      fallbackProfile: {
        id: 'STD_PROPERTY_REG', en: 'Property Purchase / Registration', kn: 'ಆಸ್ತಿ ನೋಂದಣಿ', sa: 'भूमि-क्रय / पंजीकरण',
        mode: 'YAJAMANA', participantLabel: 'Buyer / Yajamana',
        targetKpCusps: [4, 11], requiredKpHouses: [4, 11], pureHouses: [4, 8], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: false,
        allowedShukla: [2, 3, 5, 7, 10, 11, 13], allowedKrishna: [2, 3, 5, 7, 10, 11, 13],
        allowedNak: [...NAK_SETS.STHIRA, ...NAK_SETS.MRIDU, ...NAK_SETS.KSHIPRA],
        avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: false,
        excludeGuru: false, excludeShukra: false, blockedContextualPanchakas: ['AGNI', 'CHORA'],
        ruleKey: 'property_registration', preNoonOnly: false
      }
    },
    {
      id: 'vahana_kraya',
      categoryGroup: 'property',
      sequenceOrder: 6,
      ruleTier: 'standard',
      title: 'Vāhana Kraya / Pūjā',
      shortLabel: 'Vehicle Purchase',
      subtitle: 'New car/bike delivery & Vāhana Pūjā',
      requiredInputs: 'DAILY',
      defaultWindowDays: 21,
      ruleNotes: 'Standard Pañca-śuddhi: Chara/Kshipra/Mridu nakshatras favoring smooth movement; avoid Tue/Sat, Rikta & Vishti.',
      fallbackProfile: {
        id: 'STD_VAHANA', en: 'Vahana Kraya / Puja', kn: 'ವಾಹನ ಖರೀದಿ / ಪೂಜೆ', sa: 'वाहन क्रयः / पूजा',
        mode: 'YAJAMANA', participantLabel: 'Owner',
        targetKpCusps: [4, 11], requiredKpHouses: [4, 11], pureHouses: [8], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: true,
        allowedShukla: [2, 3, 5, 7, 10, 11, 13], allowedKrishna: [2, 3, 5, 7, 10, 11, 13],
        allowedNak: [...NAK_SETS.CHARA, ...NAK_SETS.KSHIPRA, ...NAK_SETS.MRIDU, 'ROHINI'],
        avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: false,
        excludeGuru: false, excludeShukra: false, blockedContextualPanchakas: ['MRITYU', 'CHORA'],
        ruleKey: 'vahana_kraya', preNoonOnly: false
      }
    },
    {
      id: 'beejavapana',
      jsonRuleKey: 'beejavapana',
      categoryGroup: 'property',
      sequenceOrder: 7,
      ruleTier: 'full',
      title: 'Bījavāpana (Seed Sowing)',
      shortLabel: 'Bījavāpana',
      subtitle: 'Agricultural planting start (JSON #21)',
      requiredInputs: 'DAILY',
      defaultWindowDays: 45,
      ruleNotes: 'Preserved from muhurtha_rules_21.json (#21 beejavapana): Mon/Wed/Thu/Fri; Tithis 2,3,5,7,10,13; Ashwini, Rohini, Mrigashira, Punarvasu, Pushya, Uttara trio, Hasta, Chitra, Swati, Anuradha, Mula, Revati.',
      fallbackProfile: {
        id: 'JSON_BEEJAVAPANA', en: 'Beejavapana (Seed Sowing)', kn: 'ಬೀಜ ಬಿತ್ತನೆ', sa: 'बीजवापनम्',
        mode: 'YAJAMANA', participantLabel: 'Landowner / Farmer',
        targetKpCusps: [4, 5], requiredKpHouses: [4, 5, 11], pureHouses: [8], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: true,
        allowedShukla: [2, 3, 5, 7, 10, 13], allowedKrishna: [2, 3, 5, 7, 10, 13],
        allowedNak: ['ASHWINI', 'ROHINI', 'MRIGASHIRA', 'PUNARVASU', 'PUSHYA', 'UTTARA_PHALGUNI', 'HASTA', 'CHITRA', 'SWATI', 'ANURADHA', 'MULA', 'UTTARA_ASHADHA', 'UTTARA_BHADRAPADA', 'REVATI'],
        allowedLagnaIndices: [1, 2, 3, 5, 8, 10, 11],
        avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: false,
        excludeGuru: false, excludeShukra: false, blockedContextualPanchakas: ['ROGA', 'MRITYU'],
        ruleKey: 'beejavapana', preNoonOnly: false
      }
    },

    // === GROUP C: Career, Business & Deals (Vṛtti & Vyāpāra) ===
    {
      id: 'new_job',
      mappedProfileId: 'NEW_JOB',
      categoryGroup: 'career',
      sequenceOrder: 1,
      ruleTier: 'full',
      title: 'Accepting Job / Joining Work',
      shortLabel: 'New Job',
      subtitle: 'Udyogārambha · KP 6th/10th CSL',
      requiredInputs: 'YAJAMANA',
      defaultWindowDays: 30,
      ruleNotes: 'Full engine (NEW_JOB): KP 6th/10th CSL (2,6,10,11); pure H8/H12; avoids Vishti & Raja Panchaka.'
    },
    {
      id: 'sign_deal',
      categoryGroup: 'career',
      sequenceOrder: 2,
      ruleTier: 'standard',
      title: 'Signing Deal / Contract',
      shortLabel: 'Sign Contract',
      subtitle: 'Agreements, MOUs & major commitments',
      requiredInputs: 'DAILY',
      defaultWindowDays: 21,
      ruleNotes: 'Standard Pañca-śuddhi: favors Mercury/Jupiter weekdays (Wed/Thu/Fri/Mon), Kshipra/Mridu/Sthira nakshatras, avoids Rikta & Vishti.',
      fallbackProfile: {
        id: 'STD_SIGN_DEAL', en: 'Signing Deal / Contract', kn: 'ಒಪ್ಪಂದ ಸಹಿ', sa: 'सन्धि / हस्ताक्षरम्',
        mode: 'YAJAMANA', participantLabel: 'Signatory',
        targetKpCusps: [7, 10], requiredKpHouses: [2, 7, 10, 11], pureHouses: [8], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: false,
        allowedShukla: [2, 3, 5, 7, 10, 11, 13], allowedKrishna: [2, 3, 5, 7, 10, 11, 13],
        allowedNak: STANDARD_SHUDDHA_NAK,
        avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: false,
        excludeGuru: false, excludeShukra: false, blockedContextualPanchakas: ['CHORA', 'RAJA'],
        ruleKey: 'sign_deal', preNoonOnly: false
      }
    },
    {
      id: 'business_opening',
      mappedProfileId: 'BUSINESS_OPENING',
      categoryGroup: 'career',
      sequenceOrder: 3,
      ruleTier: 'full',
      title: 'Business / Company Opening',
      shortLabel: 'Business Launch',
      subtitle: 'Proprietor, Partnership or Company (Avakahada)',
      requiredInputs: 'BUSINESS',
      defaultWindowDays: 45,
      ruleNotes: 'Full engine (BUSINESS_OPENING): includes Avakahada Chakra company Nama Nakshatra derivation, favorable Tarabala, and no Ashtama Chandra.'
    },
    {
      id: 'shop_opening',
      mappedProfileId: 'SHOP_OPENING',
      categoryGroup: 'career',
      sequenceOrder: 4,
      ruleTier: 'full',
      title: 'Shop / Office Inauguration',
      shortLabel: 'Shop Opening',
      subtitle: 'Vyāpārārambha · blocks Chora Panchaka',
      requiredInputs: 'YAJAMANA',
      defaultWindowDays: 45,
      ruleNotes: 'Full engine (SHOP_OPENING): KP 7th/10th CSL (2,7,10,11); pure H7/H8/H10; blocks Chora Panchaka.'
    },
    {
      id: 'investment_debt',
      categoryGroup: 'career',
      sequenceOrder: 5,
      ruleTier: 'standard',
      title: 'Investment / Debt Repayment',
      shortLabel: 'Finance / Ṛṇa',
      subtitle: 'Ṛṇa-mocana & capital commitment',
      requiredInputs: 'DAILY',
      defaultWindowDays: 21,
      ruleNotes: 'Standard Pañca-śuddhi: Wed/Thu/Fri/Mon; Tithis 2, 3, 5, 7, 10, 11, 13; avoids Vishti (Bhadra) & Rikta.',
      fallbackProfile: {
        id: 'STD_FINANCE', en: 'Investment / Debt Repayment', kn: 'ಹೂಡಿಕೆ / ಋಣ ಮೋಚನ', sa: 'ऋणमोचनम् / निवेशः',
        mode: 'YAJAMANA', participantLabel: 'Yajamana',
        targetKpCusps: [2, 11], requiredKpHouses: [2, 11], pureHouses: [8], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: false,
        allowedShukla: [2, 3, 5, 7, 10, 11, 13], allowedKrishna: [2, 3, 5, 7, 10, 11, 13],
        allowedNak: STANDARD_SHUDDHA_NAK,
        avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: false,
        excludeGuru: false, excludeShukra: false, blockedContextualPanchakas: ['CHORA', 'MRITYU'],
        ruleKey: 'investment_debt', preNoonOnly: false
      }
    },

    // === GROUP D: Daily & Everyday Needs (Nitya–Naimittika) ===
    {
      id: 'kshaura',
      categoryGroup: 'everyday',
      sequenceOrder: 1,
      ruleTier: 'standard',
      title: 'Haircut / Shaving (Kṣaura)',
      shortLabel: 'Kṣaura',
      subtitle: 'Grooming & nails (classical Nitya rule)',
      requiredInputs: 'DAILY',
      defaultWindowDays: 10,
      ruleNotes: 'Standard Pañca-śuddhi: classically Mon/Wed/Fri preferred; avoids Tue/Sat, Rikta (4,9,14), Pūrṇimā/Amāvāsyā & Vishti.',
      fallbackProfile: {
        id: 'STD_KSHAURA', en: 'Kshaura-karma (Haircut/Shaving)', kn: 'ಕ್ಷೌರ ಕರ್ಮ', sa: 'क्षौरकर्म',
        mode: 'YAJAMANA', participantLabel: 'Person',
        targetKpCusps: [1], requiredKpHouses: [1, 11], pureHouses: [8], emptyHouses: [],
        allowedVaras: [1, 3, 5], optionalSunday: false,
        allowedShukla: [2, 3, 5, 7, 10, 13], allowedKrishna: [2, 3, 5, 7, 10, 13],
        allowedNak: [...NAK_SETS.KSHIPRA, ...NAK_SETS.CHARA, 'MRIGASHIRA', 'CHITRA', 'REVATI'],
        avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: false,
        excludeGuru: false, excludeShukra: false, blockedContextualPanchakas: ['ROGA'],
        ruleKey: 'kshaura', preNoonOnly: false
      }
    },
    {
      id: 'prayana_yatre',
      jsonRuleKey: 'prayana_yatre',
      categoryGroup: 'everyday',
      sequenceOrder: 2,
      ruleTier: 'full',
      title: 'Travel & Journey (Yātrā)',
      shortLabel: 'Yātrā (Travel)',
      subtitle: 'JSON #17 + Diśā Śūla direction check',
      requiredInputs: 'TRAVEL',
      defaultWindowDays: 14,
      ruleNotes: 'Preserved from muhurtha_rules_21.json (#17 prayana_yatre) plus live Diśā Śūla check for your chosen travel direction.',
      fallbackProfile: {
        id: 'JSON_YATRA', en: 'Prayana / Yatre (Journey)', kn: 'ಪ್ರಯಾಣ / ಯಾತ್ರೆ', sa: 'प्रयाणम् / यात्रा',
        mode: 'YAJAMANA', participantLabel: 'Traveler',
        targetKpCusps: [3, 9], requiredKpHouses: [3, 9, 11], pureHouses: [8], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: true,
        allowedShukla: [2, 3, 5, 7, 10, 13], allowedKrishna: [2, 3, 5, 7, 10, 13],
        allowedNak: ['ASHWINI', 'MRIGASHIRA', 'PUNARVASU', 'PUSHYA', 'HASTA', 'ANURADHA', 'SHRAVANA', 'DHANISHTA', 'REVATI'],
        allowedLagnaIndices: [0, 1, 3, 5, 6, 8, 10, 11],
        avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: false,
        excludeGuru: false, excludeShukra: false, blockedContextualPanchakas: ['MRITYU', 'CHORA'],
        ruleKey: 'prayana_yatre', preNoonOnly: false
      }
    },
    {
      id: 'medical_consult',
      categoryGroup: 'everyday',
      sequenceOrder: 3,
      ruleTier: 'standard',
      title: 'Medical Consult / Elective Care',
      shortLabel: 'Auṣadha / Health',
      subtitle: 'Auṣadha-ārambha (urgent care always first)',
      requiredInputs: 'DAILY',
      defaultWindowDays: 14,
      safetyNotice: 'Important: Urgent or emergency medical care always takes absolute priority over Muhūrtha selection.',
      ruleNotes: 'Standard Pañca-śuddhi: Ashwini, Rohini, Mrigashira, Punarvasu, Pushya, Hasta, Chitra, Swati, Anuradha, Shravana, Dhanishta, Revati; avoids Rikta & Vishti.',
      fallbackProfile: {
        id: 'STD_MEDICAL', en: 'Aushadha-arambha (Elective Care)', kn: 'ಔಷಧ ಆರಂಭ', sa: 'औषधारम्भः',
        mode: 'YAJAMANA', participantLabel: 'Patient',
        targetKpCusps: [1, 6], requiredKpHouses: [1, 11], pureHouses: [8], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: true,
        allowedShukla: [2, 3, 5, 7, 10, 11, 13], allowedKrishna: [2, 3, 5, 7, 10, 11, 13],
        allowedNak: ['ASHWINI', 'ROHINI', 'MRIGASHIRA', 'PUNARVASU', 'PUSHYA', 'HASTA', 'CHITRA', 'SWATI', 'ANURADHA', 'SHRAVANA', 'DHANISHTA', 'REVATI'],
        avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: false,
        excludeGuru: false, excludeShukra: false, blockedContextualPanchakas: ['ROGA', 'MRITYU'],
        ruleKey: 'medical_consult', preNoonOnly: false
      }
    },
    {
      id: 'hosa_batte',
      jsonRuleKey: 'hosa_batte',
      pairRuleKeys: ['shishu_nava_vastradharane'],
      categoryGroup: 'everyday',
      sequenceOrder: 4,
      ruleTier: 'full',
      title: 'New Clothes / Ornaments',
      shortLabel: 'New Clothes',
      subtitle: 'Hosa Baṭṭe & Śiśu Nava Vastra (JSON #6 & #16)',
      requiredInputs: 'DAILY',
      defaultWindowDays: 14,
      ruleNotes: 'Preserved from muhurtha_rules_21.json (#16 hosa_batte & #6 shishu_nava_vastradharane): Mon/Wed/Thu/Fri; Tithis 2,3,5,7,10,13; Ashwini, Rohini, Punarvasu, Pushya, Hasta, Chitra, Swati, Anuradha, Dhanishta, Revati.',
      fallbackProfile: {
        id: 'JSON_HOSA_BATTE', en: 'Hosa Batte (New Clothes/Ornaments)', kn: 'ಹೊಸ ಬಟ್ಟೆ / ಆಭರಣ', sa: 'नववस्त्रधारणम्',
        mode: 'YAJAMANA', participantLabel: 'Wearer',
        targetKpCusps: [1, 2], requiredKpHouses: [1, 2, 11], pureHouses: [8], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: true,
        allowedShukla: [2, 3, 5, 7, 10, 13], allowedKrishna: [2, 3, 5, 7, 10, 13],
        allowedNak: ['ASHWINI', 'ROHINI', 'PUNARVASU', 'PUSHYA', 'HASTA', 'CHITRA', 'SWATI', 'ANURADHA', 'DHANISHTA', 'REVATI'],
        allowedLagnaIndices: [1, 2, 3, 5, 6, 8, 11],
        avoidRikta: true, avoidAmavasya: true, avoidVishti: false, requireShukla: false, preferUttarayana: false,
        excludeGuru: false, excludeShukra: false, blockedContextualPanchakas: ['AGNI', 'CHORA'],
        ruleKey: 'hosa_batte', preNoonOnly: false
      }
    },
    {
      id: 'shifting_residence',
      categoryGroup: 'everyday',
      sequenceOrder: 5,
      ruleTier: 'standard',
      title: 'Shifting Residence / Renting',
      shortLabel: 'Move / Rent',
      subtitle: 'Moving into a rented house or apartment',
      requiredInputs: 'DAILY',
      defaultWindowDays: 21,
      ruleNotes: 'Standard Pañca-śuddhi: Sthira/Mridu/Chara nakshatras; avoids Rikta, Amavasya, Vishti & Agni Panchaka.',
      fallbackProfile: {
        id: 'STD_SHIFTING', en: 'Shifting Residence / Renting', kn: 'ಮನೆ ಬದಲಾವಣೆ', sa: 'गृह-परिवर्तनम्',
        mode: 'YAJAMANA', participantLabel: 'Resident / Yajamana',
        targetKpCusps: [4], requiredKpHouses: [4, 11], pureHouses: [4, 8], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: true,
        allowedShukla: [2, 3, 5, 7, 10, 13], allowedKrishna: [2, 3, 5, 7, 10, 13],
        allowedNak: [...NAK_SETS.STHIRA, ...NAK_SETS.MRIDU, 'PUSHYA', 'HASTA'],
        avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: false,
        excludeGuru: false, excludeShukra: false, blockedContextualPanchakas: ['AGNI', 'CHORA'],
        ruleKey: 'shifting_residence', preNoonOnly: false
      }
    },

    // === GROUP E: Devotion & Parihāra (Upāsanā) ===
    {
      id: 'mantra_diksha',
      categoryGroup: 'devotion',
      sequenceOrder: 1,
      ruleTier: 'standard',
      title: 'Mantra Dīkṣā / Japa Ārambha',
      shortLabel: 'Mantra Dīkṣā',
      subtitle: 'Initiation & spiritual practice start',
      requiredInputs: 'DAILY',
      defaultWindowDays: 30,
      ruleNotes: 'Standard Pañca-śuddhi: Guru/Budha/Shukra/Soma varas; auspicious nakshatras; morning hours preferred; avoids Rikta & Vishti.',
      fallbackProfile: {
        id: 'STD_MANTRA', en: 'Mantra Diksha / Japa Arambha', kn: 'ಮಂತ್ರ ದೀಕ್ಷೆ / ಜಪಾರಂಭ', sa: 'मन्त्रदीक्षा / जपारम्भः',
        mode: 'YAJAMANA', participantLabel: 'Sadhaka / Yajamana',
        targetKpCusps: [5, 9], requiredKpHouses: [5, 9, 11], pureHouses: [8, 9], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: true,
        allowedShukla: [2, 3, 5, 7, 10, 11, 13], allowedKrishna: [2, 3, 5, 7, 10, 11, 13],
        allowedNak: STANDARD_SHUDDHA_NAK,
        avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: false,
        excludeGuru: false, excludeShukra: false, blockedContextualPanchakas: ['MRITYU'],
        ruleKey: 'mantra_diksha', preNoonOnly: false
      }
    },
    {
      id: 'homa_shanti',
      categoryGroup: 'devotion',
      sequenceOrder: 2,
      ruleTier: 'standard',
      title: 'Homa / Śānti / Parihāra',
      shortLabel: 'Homa / Śānti',
      subtitle: 'Remedial rituals (+ link to Parihara tab)',
      requiredInputs: 'DAILY',
      defaultWindowDays: 30,
      linksToParihara: true,
      ruleNotes: 'Standard Pañca-śuddhi: avoids Agni Panchaka, Rikta & Vishti. Authorized practitioners can jump directly to the Parihara & Case Log tab.',
      fallbackProfile: {
        id: 'STD_HOMA', en: 'Homa / Shanti / Parihara', kn: 'ಹೋಮ / ಶಾಂತಿ / ಪರಿಹಾರ', sa: 'होमः / शान्तिः / परिहारः',
        mode: 'YAJAMANA', participantLabel: 'Yajamana',
        targetKpCusps: [9, 12], requiredKpHouses: [5, 9, 11], pureHouses: [8], emptyHouses: [],
        allowedVaras: [1, 3, 4, 5], optionalSunday: true,
        allowedShukla: [2, 3, 5, 7, 10, 11, 13], allowedKrishna: [2, 3, 5, 7, 10, 11, 13],
        allowedNak: STANDARD_SHUDDHA_NAK,
        avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: false,
        excludeGuru: false, excludeShukra: false, blockedContextualPanchakas: ['AGNI', 'MRITYU'],
        ruleKey: 'homa_shanti', preNoonOnly: false
      }
    }
  ];

  function eventById(id) {
    return EVENTS.find((e) => e.id === id) || EVENTS.find((e) => e.id === 'vivaha') || EVENTS[0];
  }

  function eventsInCategory(catId) {
    return EVENTS
      .filter((e) => e.categoryGroup === catId)
      .sort((a, b) => a.sequenceOrder - b.sequenceOrder);
  }

  function resolveRuntimeProfile(eventObj) {
    const S = root.ArunodayaSuite;
    const ev = typeof eventObj === 'string' ? eventById(eventObj) : eventObj;
    if (!ev) return S ? S.PROFILES[0] : null;
    if (ev.mappedProfileId && S) {
      return S.profileById(ev.mappedProfileId);
    }
    if (ev.fallbackProfile) {
      return ev.fallbackProfile;
    }
    return S ? S.PROFILES[0] : null;
  }

  function checkDishaShula(directionId, dayOfWeek) {
    const d = DISHA_SHULA[String(directionId || '').toUpperCase()];
    if (!d) return { isBlocked: false, direction: null, note: '' };
    const blocked = d.blockedDays.includes(dayOfWeek);
    return {
      isBlocked: blocked,
      direction: d,
      note: blocked ? `Diśā Śūla: ${d.rule}` : `Clear for ${d.label}`
    };
  }

  function loadRecentEvents() {
    try {
      const raw = localStorage.getItem(RECENT_KEY);
      if (!raw) return [];
      const arr = JSON.parse(raw);
      return Array.isArray(arr) ? arr.filter((id) => EVENTS.some((e) => e.id === id)).slice(0, 3) : [];
    } catch (e) {
      return [];
    }
  }

  function recordRecentEvent(eventId) {
    const ev = EVENTS.find((e) => e.id === eventId);
    if (!ev || ev.ruleTier === 'info') return;
    try {
      const prev = loadRecentEvents().filter((id) => id !== eventId);
      const next = [eventId, ...prev].slice(0, 3);
      localStorage.setItem(RECENT_KEY, JSON.stringify(next));
    } catch (e) {}
  }

  function getQuickAccessEvents() {
    const recent = loadRecentEvents();
    const merged = [];
    for (const id of recent) {
      if (!merged.includes(id)) merged.push(id);
    }
    for (const id of DEFAULT_QUICK_ACCESS) {
      if (merged.length >= 4) break;
      if (!merged.includes(id)) merged.push(id);
    }
    return merged.slice(0, 4).map(eventById);
  }

  function saveDraft(draft) {
    try {
      localStorage.setItem(DRAFT_KEY, JSON.stringify(draft));
    } catch (e) {}
  }

  function loadDraft() {
    try {
      const raw = localStorage.getItem(DRAFT_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch (e) {
      return null;
    }
  }

  function clearDraft() {
    try {
      localStorage.removeItem(DRAFT_KEY);
    } catch (e) {}
  }

  function ruleTierLabel(tier) {
    if (tier === 'full') return 'Full 2-Tier Engine';
    if (tier === 'standard') return 'Standard Pañca-śuddhi';
    return 'Classical Reference';
  }

  root.ArunodayaMuhurthaTaxonomy = {
    CATEGORIES,
    EVENTS,
    DISHA_SHULA,
    DEFAULT_QUICK_ACCESS,
    VARA_STR_TO_NUM,
    LAGNA_STR_TO_IDX,
    eventById,
    eventsInCategory,
    resolveRuntimeProfile,
    checkDishaShula,
    loadRecentEvents,
    recordRecentEvent,
    getQuickAccessEvents,
    saveDraft,
    loadDraft,
    clearDraft,
    ruleTierLabel
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
