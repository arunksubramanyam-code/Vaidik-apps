/**
 * Arunodaya Studio — Complete Muhurtha Engine (PWA)
 * 9 Modular Muhurtha Profiles, Yoga/Karana/Vishti, Shaka/Samvatsara/Masa/Ritu/Ayana,
 * Panchaka Rahita, Vimshottari Dasha, Swastishree Sankalpa (EN/KN/SA),
 * and profile-aware Step 1–4 engine mirroring MuhurthaProfiles.kt & MuhurthaSuiteEngine.kt.
 */
(function (root) {
  'use strict';

  const E = root.VivahaEphemeris;
  const V = root.VivahaVedic;
  const { normalize360, angularSeparation, formatHoursToHHMM, formatDegMin, formatTimeMinutes, julianDay } = E;

  const CHARA_NAK = ['PUNARVASU', 'SWATI', 'SHRAVANA', 'DHANISHTA', 'SHATABHISHA'];
  const STHIRA_NAK = ['ROHINI', 'UTTARA_PHALGUNI', 'UTTARA_ASHADHA', 'UTTARA_BHADRAPADA'];
  const MRIDU_NAK = ['MRIGASHIRA', 'CHITRA', 'ANURADHA', 'REVATI'];
  const KSHIPRA_NAK = ['ASHWINI', 'PUSHYA', 'HASTA'];
  const SF = root.ArunodayaShastricFilter;
  const SHUDDHA_TITHIS_ALL = [2, 3, 5, 7, 10, 13];
  const SHUDDHA_TITHIS_STRICT = [2, 3, 5, 7, 10];
  const SHUDDHA_TITHIS_GRUHARAMBHA = [3, 5, 7, 10, 13];
  const SHUDDHA_TITHIS_BUSINESS = [2, 3, 5, 7, 10, 11, 13];
  const FAVORABLE_TARABALA_INDICES = [2, 4, 6, 8, 9];

  const PANCHAKA_META = {
    SHUBHA: { en: 'Shubha (Auspicious)', kn: 'ಶುಭ', sa: 'शुभम्', isShubha: true },
    MRITYU: { en: 'Mrityu Panchaka', kn: 'ಮೃತ್ಯು ಪಂಚಕ', sa: 'मृत्यु पञ्चकम्', isShubha: false },
    AGNI: { en: 'Agni Panchaka', kn: 'ಅಗ್ನಿ ಪಂಚಕ', sa: 'अग्नि पञ्चकम्', isShubha: false },
    RAJA: { en: 'Raja Panchaka', kn: 'ರಾಜ ಪಂಚಕ', sa: 'राज पञ्चकम्', isShubha: false },
    CHORA: { en: 'Chora Panchaka', kn: 'ಚೋರ ಪಂಚಕ', sa: 'चोर पञ्चकम्', isShubha: false },
    ROGA: { en: 'Roga Panchaka', kn: 'ರೋಗ ಪಂಚಕ', sa: 'रोग पञ्चकम्', isShubha: false }
  };

  function panchakaFromRemainder(rem) {
    const r = ((rem % 9) + 9) % 9;
    if (r === 1) return { key: 'MRITYU', ...PANCHAKA_META.MRITYU, rem: r, remDisplay: r };
    if (r === 2) return { key: 'AGNI', ...PANCHAKA_META.AGNI, rem: r, remDisplay: r };
    if (r === 4) return { key: 'RAJA', ...PANCHAKA_META.RAJA, rem: r, remDisplay: r };
    if (r === 6) return { key: 'CHORA', ...PANCHAKA_META.CHORA, rem: r, remDisplay: r };
    if (r === 8) return { key: 'ROGA', ...PANCHAKA_META.ROGA, rem: r, remDisplay: r };
    return { key: 'SHUBHA', ...PANCHAKA_META.SHUBHA, rem: r, remDisplay: r === 0 ? 9 : r };
  }

  const PROFILES = [
    {
      id: 'VIVAHA', en: 'Vivaha (Marriage)', kn: 'ವಿವಾಹ ಮುಹೂರ್ತ', sa: 'विवाह मुहूर्तः',
      summary: 'KP 7th CSL (2,7,11) · Pure H7, H8 · Avoid Guru/Shukra combustion',
      mode: 'GROOM_BRIDE', participantLabel: 'Groom & Bride',
      targetKpCusps: [7], requiredKpHouses: [2, 7, 11], pureHouses: [7, 8], emptyHouses: [],
      allowedVaras: [1, 3, 4, 5], optionalSunday: true,
      allowedShukla: SHUDDHA_TITHIS_STRICT, allowedKrishna: SHUDDHA_TITHIS_STRICT,
      allowedNak: ['ROHINI', 'MRIGASHIRA', 'MAGHA', 'UTTARA_PHALGUNI', 'HASTA', 'SWATI', 'ANURADHA', 'MULA', 'UTTARA_ASHADHA', 'UTTARA_BHADRAPADA', 'REVATI'],
      avoidRikta: true, avoidAmavasya: true, avoidVishti: false, requireShukla: false, preferUttarayana: false,
      excludeGuru: true, excludeShukra: true, blockedContextualPanchakas: ['MRITYU', 'ROGA'],
      ruleKey: 'vivaha', preNoonOnly: false
    },
    {
      id: 'NAMAKARANA', en: 'Namakarana (Naming)', kn: 'ನಾಮಕರಣ', sa: 'नामकरणम्',
      summary: 'KP 1st/5th CSL (1,5,11) · Pure H8 · Chara/Sthira/Mridu/Kshipra',
      mode: 'CHILD', participantLabel: 'Child',
      targetKpCusps: [1, 5], requiredKpHouses: [1, 5, 11], pureHouses: [8], emptyHouses: [],
      allowedVaras: [1, 3, 4, 5], optionalSunday: true,
      allowedShukla: SHUDDHA_TITHIS_ALL, allowedKrishna: SHUDDHA_TITHIS_ALL,
      allowedNak: [...new Set([...CHARA_NAK, ...STHIRA_NAK, ...MRIDU_NAK, ...KSHIPRA_NAK])],
      avoidRikta: true, avoidAmavasya: true, avoidVishti: false, requireShukla: false, preferUttarayana: false,
      excludeGuru: false, excludeShukra: false, blockedContextualPanchakas: ['MRITYU', 'ROGA'],
      ruleKey: 'namakarana', preNoonOnly: false
    },
    {
      id: 'GRUHA_PRAVESHA', en: 'Gruha Pravesha', kn: 'ಗೃಹ ಪ್ರವೇಶ', sa: 'गृह प्रवेशः',
      summary: 'KP 4th CSL (4,11) · Pure H4, H8 · Sthira & Mridu · Block Agni Panchaka',
      mode: 'YAJAMANA', participantLabel: 'Yajamana (Karta)',
      targetKpCusps: [4], requiredKpHouses: [4, 11], pureHouses: [4, 8], emptyHouses: [],
      allowedVaras: [1, 3, 4, 5], optionalSunday: true,
      allowedShukla: SHUDDHA_TITHIS_ALL, allowedKrishna: SHUDDHA_TITHIS_ALL,
      allowedNak: [...STHIRA_NAK, ...MRIDU_NAK],
      avoidRikta: true, avoidAmavasya: true, avoidVishti: false, requireShukla: false, preferUttarayana: false,
      excludeGuru: true, excludeShukra: true, blockedContextualPanchakas: ['AGNI'],
      ruleKey: 'gruhapravesha', preNoonOnly: false
    },
    {
      id: 'ANNA_PRASHANA', en: 'Anna Prashana', kn: 'ಅನ್ನ ಪ್ರಾಶನ', sa: 'अन्नप्राशनम्',
      summary: 'KP 1st/2nd CSL (1,2,11) · Pure H8 · H10 completely planet-free',
      mode: 'CHILD', participantLabel: 'Child',
      targetKpCusps: [1, 2], requiredKpHouses: [1, 2, 11], pureHouses: [8, 10], emptyHouses: [10],
      allowedVaras: [1, 3, 4, 5], optionalSunday: true,
      allowedShukla: SHUDDHA_TITHIS_ALL, allowedKrishna: SHUDDHA_TITHIS_ALL,
      allowedNak: [...new Set([...MRIDU_NAK, ...CHARA_NAK, ...KSHIPRA_NAK, 'ROHINI'])],
      avoidRikta: true, avoidAmavasya: true, avoidVishti: false, requireShukla: false, preferUttarayana: false,
      excludeGuru: false, excludeShukra: false, blockedContextualPanchakas: ['ROGA'],
      ruleKey: 'annaprashana', preNoonOnly: false
    },
    {
      id: 'UPANAYANA', en: 'Upanayana', kn: 'ಉಪನಯನ', sa: 'उपनयनम्',
      summary: 'KP 5th/9th CSL (5,9,11) · Pre-noon only · Allows Meena/Chaitra',
      mode: 'VATU', participantLabel: 'Vatu (Boy)',
      targetKpCusps: [5, 9], requiredKpHouses: [5, 9, 11], pureHouses: [8], emptyHouses: [],
      allowedVaras: [1, 3, 4, 5], optionalSunday: true,
      allowedShukla: SHUDDHA_TITHIS_ALL, allowedKrishna: [2, 3, 5],
      allowedNak: ['ASHWINI', 'ROHINI', 'MRIGASHIRA', 'PUNARVASU', 'PUSHYA', 'UTTARA_PHALGUNI', 'HASTA', 'CHITRA', 'SWATI', 'ANURADHA', 'UTTARA_ASHADHA', 'SHRAVANA', 'DHANISHTA', 'UTTARA_BHADRAPADA', 'REVATI'],
      avoidRikta: true, avoidAmavasya: true, avoidVishti: false, requireShukla: true, preferUttarayana: true,
      excludeGuru: true, excludeShukra: true, blockedContextualPanchakas: ['MRITYU', 'RAJA'],
      ruleKey: 'upanayana', preNoonOnly: true
    },
    {
      id: 'GRUHARAMBHA', en: 'Gruharambha (Bhoomi Puja)', kn: 'ಗೃಹಾರಂಭ (ಭೂಮಿ ಪೂಜೆ)', sa: 'गृहारम्भः (भूमिपूजनम्)',
      summary: 'KP 4th CSL (4,10,11) · Pure H4, H8 · Sthira & Mridu · Block Agni',
      mode: 'YAJAMANA', participantLabel: 'Yajamana',
      targetKpCusps: [4], requiredKpHouses: [4, 10, 11], pureHouses: [4, 8], emptyHouses: [],
      allowedVaras: [3, 4, 5], optionalSunday: true,
      allowedShukla: SHUDDHA_TITHIS_GRUHARAMBHA, allowedKrishna: SHUDDHA_TITHIS_GRUHARAMBHA,
      allowedNak: [...new Set([...STHIRA_NAK, ...MRIDU_NAK, 'PUSHYA', 'HASTA'])],
      avoidRikta: true, avoidAmavasya: true, avoidVishti: false, requireShukla: false, preferUttarayana: false,
      excludeGuru: true, excludeShukra: true, blockedContextualPanchakas: ['AGNI'],
      ruleKey: 'gruharambha', preNoonOnly: false
    },
    {
      id: 'SHOP_OPENING', en: 'Shop Opening (Vyapara)', kn: 'ವ್ಯಾಪಾರ ಆರಂಭ', sa: 'व्यापारारम्भः',
      summary: 'KP 7th/10th CSL (2,7,10,11) · Pure H7, H8, H10 · Block Chora',
      mode: 'YAJAMANA', participantLabel: 'Yajamana',
      targetKpCusps: [7, 10], requiredKpHouses: [2, 7, 10, 11], pureHouses: [7, 8, 10], emptyHouses: [],
      allowedVaras: [1, 3, 4, 5], optionalSunday: true,
      allowedShukla: SHUDDHA_TITHIS_ALL, allowedKrishna: SHUDDHA_TITHIS_ALL,
      allowedNak: [...new Set([...KSHIPRA_NAK, ...MRIDU_NAK, ...STHIRA_NAK])],
      avoidRikta: true, avoidAmavasya: true, avoidVishti: false, requireShukla: false, preferUttarayana: false,
      excludeGuru: true, excludeShukra: true, blockedContextualPanchakas: ['CHORA'],
      ruleKey: 'shop_opening', preNoonOnly: false
    },
    {
      id: 'NEW_JOB', en: 'Joining New Job (Udyoga)', kn: 'ಉದ್ಯೋಗ ಆರಂಭ', sa: 'उद्योगारम्भः',
      summary: 'KP 6th/10th CSL (2,6,10,11) · Pure H8, H12 · Avoid Vishti · Block Raja',
      mode: 'YAJAMANA', participantLabel: 'Yajamana',
      targetKpCusps: [6, 10], requiredKpHouses: [2, 6, 10, 11], pureHouses: [8, 12], emptyHouses: [],
      allowedVaras: [1, 3, 4, 5], optionalSunday: true,
      allowedShukla: SHUDDHA_TITHIS_ALL, allowedKrishna: SHUDDHA_TITHIS_ALL,
      allowedNak: [...new Set([...KSHIPRA_NAK, ...CHARA_NAK, ...STHIRA_NAK])],
      avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: false,
      excludeGuru: true, excludeShukra: true, blockedContextualPanchakas: ['RAJA'],
      ruleKey: 'new_job', preNoonOnly: false
    },
    {
      id: 'SEEMANTA', en: 'Seemanta (Simantonnayana)', kn: 'ಸೀಮಂತ', sa: 'सीमन्तोन्नयनम्',
      summary: 'KP 5th CSL (5,11) · Pure H5, H8 · Shukla Paksha · Avoid Tue & Sat',
      mode: 'MOTHER', participantLabel: 'Expectant Mother',
      targetKpCusps: [5], requiredKpHouses: [5, 11], pureHouses: [5, 8], emptyHouses: [],
      allowedVaras: [1, 3, 5], optionalSunday: true,
      allowedShukla: SHUDDHA_TITHIS_STRICT, allowedKrishna: [],
      allowedNak: ['ROHINI', 'MRIGASHIRA', 'PUNARVASU', 'PUSHYA', 'HASTA', 'SHRAVANA'],
      avoidRikta: true, avoidAmavasya: true, avoidVishti: false, requireShukla: true, preferUttarayana: false,
      excludeGuru: true, excludeShukra: true, blockedContextualPanchakas: ['ROGA', 'MRITYU'],
      ruleKey: 'seemanta', preNoonOnly: false
    },
    {
      id: 'BUSINESS_OPENING', en: 'Business Opening', kn: 'ವ್ಯಾಪಾರ / ಸಂಸ್ಥೆ ಪ್ರಾರಂಭ', sa: 'व्यापार / संस्था प्रारंभः',
      summary: 'Proprietor / Partnership / Company · Fixed & Dual Lagnas · Favorable Tarabala · Pure H8',
      mode: 'BUSINESS', participantLabel: 'Owner / Partners / Company',
      targetKpCusps: [10, 7, 11], requiredKpHouses: [2, 7, 10, 11], pureHouses: [8], emptyHouses: [],
      allowedVaras: [1, 3, 4, 5], optionalSunday: true,
      allowedShukla: SHUDDHA_TITHIS_BUSINESS, allowedKrishna: SHUDDHA_TITHIS_BUSINESS,
      allowedNak: [
        'ASHWINI', 'ROHINI', 'MRIGASHIRA', 'PUNARVASU', 'PUSHYA', 'UTTARA_PHALGUNI',
        'HASTA', 'CHITRA', 'SWATI', 'ANURADHA', 'UTTARA_ASHADHA', 'SHRAVANA',
        'DHANISHTA', 'SHATABHISHA', 'UTTARA_BHADRAPADA', 'REVATI'
      ],
      avoidRikta: true, avoidAmavasya: true, avoidVishti: true, requireShukla: false, preferUttarayana: false,
      excludeGuru: true, excludeShukra: true, blockedContextualPanchakas: ['CHORA', 'MRITYU'],
      ruleKey: 'business_opening', preNoonOnly: false, enforceFavorableTaraAndNoAshtama: true
    }
  ];

  function profileById(id) {
    return PROFILES.find((p) => p.id === id) || PROFILES[0];
  }

  function defaultParticipantsFor(profile, businessMode = 'PROPRIETOR') {
    if (profile.mode === 'GROOM_BRIDE') {
      return [
        { id: 'groom', role: 'Groom', name: '', useBirth: false, birthDateIso: '', birthTime: '06:30', birthPlace: E.LOCATION_PRESETS[0], nakId: 'ROHINI', pada: 1, rashiId: 'VRISHABHA' },
        { id: 'bride', role: 'Bride', name: '', useBirth: false, birthDateIso: '', birthTime: '07:45', birthPlace: E.LOCATION_PRESETS[0], nakId: 'HASTA', pada: 1, rashiId: 'KANYA' }
      ];
    }
    if (profile.mode === 'BUSINESS') {
      if (businessMode === 'PARTNERSHIP') {
        return [
          { id: 'partner1', role: 'Key Partner 1 (Largest Shareholder)', name: '', useBirth: false, birthDateIso: '', birthTime: '06:30', birthPlace: E.LOCATION_PRESETS[0], nakId: 'ROHINI', pada: 1, rashiId: 'VRISHABHA' },
          { id: 'partner2', role: 'Key Partner 2 (Primary Executioner)', name: '', useBirth: false, birthDateIso: '', birthTime: '07:45', birthPlace: E.LOCATION_PRESETS[0], nakId: 'HASTA', pada: 1, rashiId: 'KANYA' }
        ];
      }
      if (businessMode === 'COMPANY') {
        return [
          { id: 'company', role: 'Company / Brand', name: '', useBirth: false, birthDateIso: '', birthTime: '06:30', birthPlace: E.LOCATION_PRESETS[0], nakId: 'ASHWINI', pada: 1, rashiId: 'MESHA' }
        ];
      }
      return [
        { id: 'owner', role: 'Owner', name: '', useBirth: false, birthDateIso: '', birthTime: '06:30', birthPlace: E.LOCATION_PRESETS[0], nakId: 'PUSHYA', pada: 1, rashiId: 'KARKA' }
      ];
    }
    const roleMap = { CHILD: 'Child', YAJAMANA: 'Yajamana', VATU: 'Vatu (Boy)', MOTHER: 'Expectant Mother' };
    const defNak = { CHILD: ['ASHWINI', 'MESHA'], YAJAMANA: ['PUSHYA', 'KARKA'], VATU: ['PUNARVASU', 'MITHUNA'], MOTHER: ['SHRAVANA', 'MAKARA'] }[profile.mode];
    return [
      { id: profile.mode.toLowerCase(), role: roleMap[profile.mode] || 'Yajamana', name: '', useBirth: false, birthDateIso: '', birthTime: '06:30', birthPlace: E.LOCATION_PRESETS[0], nakId: defNak[0], pada: 1, rashiId: defNak[1] }
    ];
  }

  // --- Extended Panchanga ---
  const YOGAS = [
    ['Vishkambha', 'ವಿಷ್ಕಂಭ', 'विष्कम्भ'], ['Priti', 'ಪ್ರೀತಿ', 'प्रीति'], ['Ayushman', 'ಆಯುಷ್ಮಾನ್', 'आयुष्मान्'],
    ['Saubhagya', 'ಸೌಭಾಗ್ಯ', 'सौभाग्य'], ['Shobhana', 'ಶೋಭನ', 'शोभन'], ['Atiganda', 'ಅತಿಗಂಡ', 'अतिगण्ड'],
    ['Sukarma', 'ಸುಕರ್ಮ', 'सुकर्म'], ['Dhriti', 'ಧೃತಿ', 'धृति'], ['Shula', 'ಶೂಲ', 'शूल'],
    ['Ganda', 'ಗಂಡ', 'गण्ड'], ['Vriddhi', 'ವೃದ್ಧಿ', 'वृद्धि'], ['Dhruva', 'ಧ್ರುವ', 'ध्रुव'],
    ['Vyaghata', 'ವ್ಯಾಘಾತ', 'व्याघात'], ['Harshana', 'ಹರ್ಷಣ', 'हर्षण'], ['Vajra', 'ವಜ್ರ', 'वज्र'],
    ['Siddhi', 'ಸಿದ್ಧಿ', 'सिद्धि'], ['Vyatipata', 'ವ್ಯತೀಪಾತ', 'व्यतीपात'], ['Variyana', 'ವರೀಯಾನ್', 'वरीयान्'],
    ['Parigha', 'ಪರಿಘ', 'परिघ'], ['Shiva', 'ಶಿವ', 'शिव'], ['Siddha', 'ಸಿದ್ಧ', 'सिद्ध'],
    ['Sadhya', 'ಸಾಧ್ಯ', 'साध्य'], ['Shubha', 'ಶುಭ', 'शुभ'], ['Shukla', 'ಶುಕ್ಲ', 'शुक्ल'],
    ['Brahma', 'ಬ್ರಹ್ಮ', 'ब्रह्म'], ['Indra', 'ಇಂದ್ರ', 'इन्द्र'], ['Vaidhriti', 'ವೈಧೃತಿ', 'वैधृति']
  ];
  const MOV_KARANAS = [
    ['Bava', 'ಬವ', 'बव'], ['Balava', 'ಬಾಲವ', 'बालव'], ['Kaulava', 'ಕೌಲವ', 'कौलव'],
    ['Taitila', 'ತೈತಿಲ', 'तैतिल'], ['Garaja', 'ಗರಜ', 'गरज'], ['Vanija', 'ವಣಿಜ', 'वणिज'],
    ['Vishti (Bhadra)', 'ವಿಷ್ಟಿ (ಭದ್ರಾ)', 'विष्टि (भद्रा)']
  ];
  const SAMVATSARAS = [
    ['Prabhava','ಪ್ರಭವ','प्रभव'],['Vibhava','ವಿಭವ','विभव'],['Shukla','ಶುಕ್ಲ','शुक्ल'],['Pramodoota','ಪ್ರಮೋದೂತ','प्रमोदूत'],
    ['Prajotpatti','ಪ್ರಜೋತ್ಪತ್ತಿ','प्रजोत्पत्ति'],['Angirasa','ಆಂಗೀರಸ','आङ्गिरस'],['Shrimukha','ಶ್ರೀಮುಖ','श्रीमुख'],['Bhava','ಭಾವ','भाव'],
    ['Yuva','ಯುವ','युव'],['Dhatu','ಧಾತು','धातु'],['Ishvara','ಈಶ್ವರ','ईश्वर'],['Bahudhanya','ಬಹುಧಾನ್ಯ','बहुधान्य'],
    ['Pramathi','ಪ್ರಮಾಥಿ','प्रमाथी'],['Vikrama','ವಿಕ್ರಮ','विक्रम'],['Vrisha','ವೃಷ','वृष'],['Chitrabhanu','ಚಿತ್ರಭಾನು','चित्रभानु'],
    ['Svabhanu','ಸ್ವಭಾನು','स्वभानु'],['Tarana','ತಾರಣ','तारण'],['Parthiva','ಪಾರ್ಥಿವ','पार्थिव'],['Vyaya','ವ್ಯಯ','व्यय'],
    ['Sarvajit','ಸರ್ವಜಿತ್','सर्वजित्'],['Sarvadhari','ಸರ್ವಧಾರಿ','सर्वधारी'],['Virodhi','ವಿರೋಧಿ','विरोधी'],['Vikriti','ವಿಕೃತಿ','विकृति'],
    ['Khara','ಖರ','खर'],['Nandana','ನಂದನ','नन्दन'],['Vijaya','ವಿಜಯ','विजय'],['Jaya','ಜಯ','जय'],
    ['Manmatha','ಮನ್ಮಥ','मन्मथ'],['Durmukhi','ದುರ್ಮುಖಿ','दुर्मुखि'],['Hevilambi','ಹೇವಿಳಂಬಿ','हेविलम्बि'],['Vilambi','ವಿಳಂಬಿ','विलम्बि'],
    ['Vikari','ವಿಕಾರಿ','विकारि'],['Sharvari','ಶಾರ್ವರಿ','शार्वरि'],['Plava','ಪ್ಲವ','प्लव'],['Shubhakrit','ಶುಭಕೃತ್','शुभकृत्'],
    ['Shobhakrit','ಶೋಭಕೃತ್','शोभकृत्'],['Krodhi','ಕ್ರೋಧಿ','क्रोधि'],['Vishvavasu','ವಿಶ್ವಾವಸು','विश्वावसु'],['Parabhava','ಪರಾಭವ','पराभव'],
    ['Plavanga','ಪ್ಲವಂಗ','प्लवङ्ग'],['Kilaka','ಕೀಲಕ','कीलक'],['Saumya','ಸೌಮ್ಯ','सौम्य'],['Sadharana','ಸಾಧಾರಣ','साधारण'],
    ['Virodhikrit','ವಿರೋಧಿಕೃತ್','विरोधिकृत्'],['Paridhavi','ಪರಿಧಾವಿ','परिधावि'],['Pramadicha','ಪ್ರಮಾದೀಚ','प्रमादीच'],['Ananda','ಆನಂದ','आनन्द'],
    ['Rakshasa','ರಾಕ್ಷಸ','राक्षस'],['Nala','ನಳ','नल'],['Pingala','ಪಿಂಗಳ','पिङ्गल'],['Kalayukta','ಕಾಳಯುಕ್ತ','कालयुक्त'],
    ['Siddharthi','ಸಿದ್ಧಾರ್ಥಿ','सिद्धार्थि'],['Raudra','ರೌದ್ರ','रौद्र'],['Durmati','ದುರ್ಮತಿ','दुर्मति'],['Dundubhi','ದುಂದುಭಿ','दुन्दुभि'],
    ['Rudhirodgari','ರುಧಿರೋದ್ಗಾರಿ','रुधिरोद्गारि'],['Raktakshi','ರಕ್ತಾಕ್ಷಿ','रक्ताक्षि'],['Krodhana','ಕ್ರೋಧನ','क्रोधन'],['Akshaya','ಅಕ್ಷಯ','अक्षय']
  ];
  const MASAS = [
    ['Chaitra','ಚೈತ್ರ','चैत्र'],['Vaishakha','ವೈಶಾಖ','वैशाख'],['Jyeshtha','ಜ್ಯೇಷ್ಠ','ज्येष्ठ'],['Ashadha','ಆಷಾಢ','आषाढ'],
    ['Shravana','ಶ್ರಾವಣ','श्रावण'],['Bhadrapada','ಭಾದ್ರಪದ','भाद्रपद'],['Ashwina','ಆಶ್ವಯುಜ','आश्विन'],['Kartika','ಕಾರ್ತಿಕ','कार्तिक'],
    ['Margashirsha','ಮಾರ್ಗಶಿರ','मार्गशीर्ष'],['Pausha','ಪುಷ್ಯ','पौष'],['Magha','ಮಾಘ','माघ'],['Phalguna','ಫಾಲ್ಗುಣ','फाल्गुन']
  ];
  const RITUS = [
    ['Vasanta','ವಸಂತ','वसन्त'],['Grishma','ಗ್ರೀಷ್ಮ','ग्रीष्म'],['Varsha','ವರ್ಷಾ','वर्षा'],
    ['Sharad','ಶರದ್','शरद्'],['Hemanta','ಹೇಮಂತ','हेमन्त'],['Shishira','ಶಿಶಿರ','शिशिर']
  ];
  const VARAS_EN = ['Bhanu','Soma','Mangala','Budha','Guru','Shukra','Shani'];
  const VARAS_KN = ['ಭಾನುವಾರ','ಸೋಮವಾರ','ಮಂಗಳವಾರ','ಬುಧವಾರ','ಗುರುವಾರ','ಶುಕ್ರವಾರ','ಶನಿವಾರ'];
  const VARAS_SA = ['भानुवासरः','सोमवासरः','मङ्गलवासरः','बुधवासरः','गुरुवासरः','शुक्रवासरः','शनिवासरः'];
  const RASHI_KN = ['ಮೇಷ','ವೃಷಭ','ಮಿಥುನ','ಕರ್ಕಾಟಕ','ಸಿಂಹ','ಕನ್ಯಾ','ತುಲಾ','ವೃಶ್ಚಿಕ','ಧನು','ಮಕರ','ಕುಂಭ','ಮೀನ'];
  const RASHI_SA = ['मेष','वृषभ','मिथुन','कर्क','सिंह','कन्या','तुला','वृश्चिक','धनु','मकर','कुम्भ','मीन'];

  function computeYoga(sunSid, moonSid) {
    const idx = Math.max(0, Math.min(26, Math.floor(normalize360(sunSid + moonSid) / (360 / 27))));
    const [en, kn, sa] = YOGAS[idx];
    return { number: idx + 1, en, kn, sa };
  }

  function computeKarana(sunTrop, moonTrop) {
    const half = Math.max(0, Math.min(59, Math.floor(normalize360(moonTrop - sunTrop) / 6))) + 1;
    if (half === 1) return { number: 1, en: 'Kimstughna', kn: 'ಕಿಂಸ್ತುಘ್ನ', sa: 'किंस्तुघ्न', isVishti: false };
    if (half === 58) return { number: 58, en: 'Shakuni', kn: 'ಶಕುನಿ', sa: 'शकुनि', isVishti: false };
    if (half === 59) return { number: 59, en: 'Chatushpada', kn: 'ಚತುಷ್ಪಾದ', sa: 'चतुष्पाद', isVishti: false };
    if (half === 60) return { number: 60, en: 'Naga', kn: 'ನಾಗ', sa: 'नाग', isVishti: false };
    const m = (half - 2) % 7;
    const [en, kn, sa] = MOV_KARANAS[m];
    return { number: half, en, kn, sa, isVishti: m === 6 };
  }

  function computePanchaka(tithiNum, varaSunOne, nakNum, lagnaSignNum) {
    const sum = tithiNum + varaSunOne + nakNum + lagnaSignNum;
    return { sum, ...panchakaFromRemainder(sum) };
  }

  function buildFullPanchanga(date, tithi, sunTrop, moonTrop, sunSid, moonSid, masaSystem) {
    const isBeforeUgadi = date.month < 3 || (date.month === 3 && date.day < 22);
    const shakaYear = date.year - 78 - (isBeforeUgadi ? 1 : 0);
    const samvIdx = ((shakaYear + 11) % 60 + 60) % 60;
    const [sEn, sKn, sSa] = SAMVATSARAS[samvIdx];
    const sunSign = Math.max(0, Math.min(11, Math.floor(normalize360(sunSid) / 30)));
    const isUttarayana = sunSign >= 9 || sunSign <= 2;
    let masaIdx = (sunSign + 1) % 12;
    if (masaSystem === 'PURNIMANTA' && tithi.paksha.displayName === 'Krishna') {
      masaIdx = (masaIdx + 1) % 12;
    }
    const [mEn, mKn, mSa] = MASAS[masaIdx];
    const [rEn, rKn, rSa] = RITUS[Math.floor(masaIdx / 2)];
    return {
      shakaYear,
      samvatsaraEn: sEn, samvatsaraKn: sKn, samvatsaraSa: sSa,
      ayanaEn: isUttarayana ? 'Uttarayana' : 'Dakshinayana',
      ayanaKn: isUttarayana ? 'ಉತ್ತರಾಯಣ' : 'ದಕ್ಷಿಣಾಯನ',
      ayanaSa: isUttarayana ? 'उत्तरायण' : 'दक्षिणायन',
      isUttarayana,
      rituEn: rEn, rituKn: rKn, rituSa: rSa,
      masaEn: mEn, masaKn: mKn, masaSa: mSa, masaSystem,
      yoga: computeYoga(sunSid, moonSid),
      karana: computeKarana(sunTrop, moonTrop)
    };
  }

  function computeVimshottariDasha(birthDateIso, birthMoonSid, targetDate) {
    const birthDate = E.CivilDate.fromIso(birthDateIso);
    const order = ['KETU', 'VENUS', 'SUN', 'MOON', 'MARS', 'RAHU', 'JUPITER', 'SATURN', 'MERCURY'];
    const labels = { KETU: 'Ketu', VENUS: 'Shukra', SUN: 'Surya', MOON: 'Chandra', MARS: 'Mangala', RAHU: 'Rahu', JUPITER: 'Guru', SATURN: 'Shani', MERCURY: 'Budha' };
    const yrs = { KETU: 7, VENUS: 20, SUN: 6, MOON: 10, MARS: 7, RAHU: 18, JUPITER: 16, SATURN: 19, MERCURY: 17 };
    const norm = normalize360(birthMoonSid);
    const span = 360 / 27;
    const nakIdx = Math.max(0, Math.min(26, Math.floor(norm / span)));
    const frac = (norm % span) / span;
    const startIdx = nakIdx % 9;
    const age = Math.max(0, birthDate.daysUntil(targetDate) / 365.2425);
    let cursor = 0;
    for (let step = 0; step <= 18; step++) {
      const md = order[(startIdx + step) % 9];
      const mdTotal = yrs[md];
      const mdDur = step === 0 ? mdTotal * (1 - frac) : mdTotal;
      if (age < cursor + mdDur) {
        const mdOffset = step === 0 ? mdTotal * frac : 0;
        const elapsed = (age - cursor) + mdOffset;
        let adCursor = 0, adLord = md, adEndAge = age;
        const adStart = order.indexOf(md);
        for (let a = 0; a < 9; a++) {
          const ad = order[(adStart + a) % 9];
          const adSpan = mdTotal * (yrs[ad] / 120);
          if (elapsed < adCursor + adSpan || a === 8) {
            adLord = ad;
            adEndAge = cursor + (adCursor + adSpan - mdOffset);
            break;
          }
          adCursor += adSpan;
        }
        const adEndYear = birthDate.year + Math.floor(adEndAge);
        return { mdLord: md, adLord, summary: `${labels[md]} MD / ${labels[adLord]} AD (till ~${adEndYear})` };
      }
      cursor += mdDur;
    }
    return null;
  }

  function formatSwastishreeSankalpa(lang, win) {
    const JI = root.ArunodayaJyotishaI18n;
    const l = JI ? JI.normLang(lang) : (lang || 'en');
    const profile = profileById(win.profileId);
    const fp = win.fullPanchanga;
    const dow = win.date.dayOfWeek();
    const rIdx = Math.max(0, Math.min(11, win.lagnaRashi.number - 1));
    const pakIsShukla = win.tithi.paksha.displayName === 'Shukla';
    const nakIdx = Math.max(0, (win.nakshatra.number || 1) - 1);
    const samvIdx = ((fp.shakaYear + 11) % 60 + 60) % 60;

    const samv = JI && JI.samvatsara ? JI.samvatsara(samvIdx, l) : fp.samvatsaraEn;
    const ayana = JI ? JI.ayana(Boolean(fp.isUttarayana), false, l) : fp.ayanaEn;
    const ritu = JI ? JI.ritu(fp.rituEn, l) : fp.rituEn;
    const masa = JI ? JI.masa(fp.masaEn, l) : fp.masaEn;
    const paksha = JI ? JI.paksha(pakIsShukla, l) : win.tithi.paksha.displayName;
    const tithi = JI ? JI.tithi(win.tithi, l) : win.tithi.name;
    const vara = JI && JI.varaFull ? JI.varaFull(dow, l) : VARAS_EN[dow];
    const nak = JI ? JI.nakshatra(nakIdx, l)[0] : win.nakshatra.displayName;
    const yoga = JI ? JI.yoga(Math.max(0, (fp.yoga.number || 1) - 1), l) : fp.yoga.en;
    const karana = JI ? JI.karana(fp.karana.en, l) : fp.karana.en;
    const lagnaR = JI ? JI.rashi(rIdx, l) : win.lagnaRashi.sanskritName;
    const profName = JI ? JI.profileName(win.profileId, l) : profile.en;
    const panName = JI ? JI.panchakaName(win.panchaka.key || 'SHUBHA', l) : win.panchaka.en;

    if (l === 'kn') {
      return `ಸ್ವಸ್ತಿ ಶ್ರೀ ವಿಜಯಾಭ್ಯುದಯ ಶಾಲಿವಾಹನ ಶಕ ${fp.shakaYear}, ${samv} ನಾಮ ಸಂವತ್ಸರೇ, ${ayana}, ${ritu} ಋತೌ, ${masa} ಮಾಸೇ, ${paksha} ಪಕ್ಷೇ, ${tithi} (${win.tithi.pakshaNumber}) ತಿಥೌ, ${vara}, ${nak} ನಕ್ಷತ್ರೇ, ${yoga} ಯೋಗೇ, ${karana} ಕರಣೇ, ಶುಭ ${lagnaR} ಲಗ್ನೇ (${win.timeRangeText} ${win.location.tzLabel}) — ${profName} (${panName}).`;
    }
    if (l === 'hi') {
      return `स्वस्ति श्री विजयाभ्युदय शालिवाहन शक ${fp.shakaYear}, ${samv} नाम संवत्सरे, ${ayana}, ${ritu} ऋतौ, ${masa} मासे, ${paksha} पक्षे, ${tithi} (${win.tithi.pakshaNumber}) तिथौ, ${vara}, ${nak} नक्षत्रे, ${yoga} योगे, ${karana} करणे, शुभ ${lagnaR} लग्ने (${win.timeRangeText} ${win.location.tzLabel}) — ${profName} (${panName})।`;
    }
    if (l === 'te') {
      return `స్వస్తి శ్రీ విజయాభ్యుదయ శాలివాహన శక ${fp.shakaYear}, ${samv} నామ సంవత్సరే, ${ayana}, ${ritu} ఋతౌ, ${masa} మాసే, ${paksha} పక్షే, ${tithi} (${win.tithi.pakshaNumber}) తిథౌ, ${vara}, ${nak} నక్షత్రే, ${yoga} యోగే, ${karana} కరణే, శుభ ${lagnaR} లగ్నే (${win.timeRangeText} ${win.location.tzLabel}) — ${profName} (${panName}).`;
    }
    if (l === 'ta') {
      return `ஸ்வஸ்தி ஸ்ரீ விஜயாப்யுதய சாலிவாஹன சகம் ${fp.shakaYear}, ${samv} நாம சம்வத்ஸரே, ${ayana}, ${ritu} ருதௌ, ${masa} மாஸே, ${paksha} பக்ஷே, ${tithi} (${win.tithi.pakshaNumber}) திதௌ, ${vara}, ${nak} நக்ஷத்ரே, ${yoga} யோகே, ${karana} கரணே, சுப ${lagnaR} லக்னே (${win.timeRangeText} ${win.location.tzLabel}) — ${profName} (${panName}).`;
    }
    if (l === 'sa') {
      return `स्वस्ति श्री विजयाभ्युदय शालिवाहन शके ${fp.shakaYear}, ${samv} नाम संवत्सरे, ${ayana}, ${ritu} ऋतौ, ${masa} मासे, ${paksha} पक्षे, ${tithi} (${win.tithi.pakshaNumber}) तिथौ, ${vara}, ${nak} नक्षत्रे, ${yoga} योगे, ${karana} करणे, शुभ ${lagnaR} लग्ने (${win.timeRangeText} ${win.location.tzLabel}) — ${profName} (${panName})।`;
    }
    return `Swasti Shri Vijayabhyudaya Shalivahana Shaka ${fp.shakaYear}, ${samv} Nama Samvatsare, ${ayana}, ${ritu} Ritu, ${masa} Mase, ${paksha} Pakshe, ${tithi} (${win.tithi.pakshaNumber}) Tithau, ${vara}, ${nak} Nakshatre, ${yoga} Yoge, ${karana} Karane, Shubha ${lagnaR} Lagne (${win.timeRangeText} ${win.location.tzLabel}) — ${profName} (${win.representativeLagnaD60.name} D60, ${panName}).`;
  }

  function evaluateYajamanaReadiness(participants, refDate, location, ayanamshaId) {
    return participants.map((p) => {
      const natal = (p.useBirth && p.birthDateIso)
        ? V.computeNatalChart({ name: p.name, birthDateIso: p.birthDateIso, birthTime: p.birthTime, birthPlace: p.birthPlace }, ayanamshaId)
        : null;
      const effNak = natal ? natal.janmaNakshatra : V.nakshatraById(p.nakId);
      const effRashi = natal ? natal.janmaRashi : V.rashiForNakshatraPada(p.nakId, p.pada || 1);
      const dasha = (natal && p.birthDateIso) ? computeVimshottariDasha(p.birthDateIso, natal.moonLongitude, refDate) : null;
      const eighthRashi = V.RASHIS[(effRashi.number - 1 + 7) % 12];
      const warnDates = [];
      for (let off = 0; off < 30; off++) {
        const d = refDate.plusDays(off);
        const snap = E.computePlanetarySnapshot(julianDay(d.year, d.month, d.day, 12 - location.tzOffsetHours), ayanamshaId);
        if (V.rashiFromLongitude(snap.siderealLongitudes.MOON).id === eighthRashi.id) {
          warnDates.push(d);
        }
      }
      return {
        id: p.id, role: p.role, name: p.name, displayLabel: (p.name || '').trim() || p.role,
        janmaNakshatra: effNak, janmaRashi: effRashi, natalChart: natal, activeDasha: dasha,
        eighthRashi, upcomingAshtamaDates: warnDates
      };
    });
  }

  function scanPersonalizedDates(profile, readiness, startDate, endDate, location, ayanamshaId, masaSystem, includeSunday, hideBadChandra) {
    const totalDays = Math.max(1, Math.min(366, startDate.daysUntil(endDate) + 1));
    const allowedVaras = new Set(profile.allowedVaras.filter((d) => !SF.STRICTLY_EXCLUDED_VARAS.includes(d)));
    if (profile.optionalSunday && includeSunday) allowedVaras.add(0);

    let excludedVara = 0, excludedCombust = 0, excludedVishti = 0, excludedPanchanga = 0, excludedShoonya = 0, excludedMahadosha = 0, excludedTaraChandra = 0;
    const passing = [];

    for (let off = 0; off < totalDays; off++) {
      const date = startDate.plusDays(off);
      const dow = date.dayOfWeek();
      if (SF.STRICTLY_EXCLUDED_VARAS.includes(dow) || !allowedVaras.has(dow)) { excludedVara++; continue; }

      const sunriseLocal = E.computeSunriseLocalHours(date, location);
      const jdRise = julianDay(date.year, date.month, date.day, sunriseLocal - location.tzOffsetHours);
      const sunSnap = E.computePlanetarySnapshot(jdRise, ayanamshaId);
      const isVenusRetro = SF.isVenusRetrograde(
        E.computePlanetarySnapshot(jdRise - 0.05, ayanamshaId),
        E.computePlanetarySnapshot(jdRise + 0.05, ayanamshaId)
      );
      const guruSep = angularSeparation(sunSnap.siderealLongitudes.JUPITER, sunSnap.siderealLongitudes.SUN);
      const shukraSep = angularSeparation(sunSnap.siderealLongitudes.VENUS, sunSnap.siderealLongitudes.SUN);

      const riseTithi = V.tithiFromLongitudes(sunSnap.tropicalSunLon, sunSnap.tropicalMoonLon);
      const risePanchanga = buildFullPanchanga(date, riseTithi, sunSnap.tropicalSunLon, sunSnap.tropicalMoonLon, sunSnap.siderealLongitudes.SUN, sunSnap.siderealLongitudes.MOON, masaSystem);
      if (SF.checkShoonyaMasa(profile, sunSnap.siderealLongitudes.SUN, risePanchanga.masaEn)) {
        excludedShoonya++;
        continue;
      }
      if (SF.checkSunMoonCombustion(sunSnap, isVenusRetro).length > 0) {
        excludedCombust++;
        continue;
      }

      const checkpoints = profile.preNoonOnly ? [sunriseLocal, 7.5, 9, 10.5, 11.5] : [sunriseLocal, 8, 10, 12, 14, 16, 18];
      let matched = null, hitVishti = false, hitShoonya = false, hitMahadosha = false, hitTaraChandra = false;
      for (let i = 0; i < checkpoints.length; i++) {
        const lh = checkpoints[i];
        const snap = i === 0 ? sunSnap : E.computePlanetarySnapshot(julianDay(date.year, date.month, date.day, lh - location.tzOffsetHours), ayanamshaId);
        const tithi = V.tithiFromLongitudes(snap.tropicalSunLon, snap.tropicalMoonLon);
        const moonSid = snap.siderealLongitudes.MOON;
        const sunSid = snap.siderealLongitudes.SUN;
        const nak = V.nakshatraFromLongitude(moonSid);
        const karana = computeKarana(snap.tropicalSunLon, snap.tropicalMoonLon);
        const yoga = computeYoga(sunSid, moonSid);

        if (SF.STRICTLY_EXCLUDED_TITHIS.includes(tithi.pakshaNumber)) continue;
        if (profile.avoidAmavasya && tithi.absoluteNumber === 30) continue;
        if (profile.avoidRikta && [4, 9, 14].includes(tithi.pakshaNumber)) continue;
        if (profile.requireShukla && tithi.paksha.displayName !== 'Shukla') continue;

        const tithiOk = tithi.paksha.displayName === 'Shukla'
          ? profile.allowedShukla.includes(tithi.pakshaNumber)
          : profile.allowedKrishna.includes(tithi.pakshaNumber);
        if (!tithiOk || !profile.allowedNak.includes(nak.id)) continue;

        if (karana.isVishti) { hitVishti = true; continue; }

        const fullPanchanga = buildFullPanchanga(date, tithi, snap.tropicalSunLon, snap.tropicalMoonLon, sunSid, moonSid, masaSystem);
        if (SF.checkShoonyaMasa(profile, sunSid, fullPanchanga.masaEn)) { hitShoonya = true; continue; }
        if (SF.BLOCKED_YOGAS.includes(yoga.number) || SF.isEclipseProximity(snap)) {
          hitMahadosha = true;
          continue;
        }

        const moonRashi = V.rashiFromLongitude(moonSid);
        const evals = readiness.map((r) => {
          const tara = V.computeTarabala(r.janmaNakshatra, nak);
          const chandra = V.computeChandrabala(r.janmaRashi, moonRashi);
          return {
            role: r.role, name: r.name, displayLabel: r.displayLabel,
            janmaNakshatra: r.janmaNakshatra, janmaRashi: r.janmaRashi,
            tara, chandra, isAshtama: chandra.houseFromJanma === 8
          };
        });
        if (profile.enforceFavorableTaraAndNoAshtama) {
          const allOk = evals.every((ev) => FAVORABLE_TARABALA_INDICES.includes(ev.tara.index) && !ev.isAshtama);
          if (!allOk) { hitTaraChandra = true; continue; }
        }
        const badChandra = evals.some((ev) => [6, 8, 12].includes(ev.chandra.houseFromJanma));
        if (hideBadChandra && badChandra) continue;

        const overallStatus = evals.some((ev) => ev.isAshtama || ev.tara.status === 'INAUSPICIOUS')
          ? 'INAUSPICIOUS'
          : badChandra ? 'MODERATE' : 'AUSPICIOUS';

        const notes = [];
        if (dow === 0) notes.push('Sunday (Tier 2 minor · clean Lagna req)');
        if (profile.preNoonOnly) notes.push('Purvahna (<12 PM)');
        if (profile.preferUttarayana) notes.push(fullPanchanga.isUttarayana ? 'Uttarayana Preferred ✓' : 'Dakshinayana');

        matched = {
          date, sunriseLocalText: formatHoursToHHMM(sunriseLocal),
          tithi, nakshatra: nak, nakshatraPada: V.padaFromLongitude(moonSid), moonRashi,
          fullPanchanga, guruSep, shukraSep, evals, overallStatus,
          isSundayOptional: dow === 0, profileNote: notes.join(' · ')
        };
        break;
      }

      if (matched) passing.push(matched);
      else if (hitShoonya) excludedShoonya++;
      else if (hitVishti) excludedVishti++;
      else if (hitMahadosha) excludedMahadosha++;
      else if (hitTaraChandra) excludedTaraChandra++;
      else excludedPanchanga++;
    }

    return { totalDaysScanned: totalDays, excludedVara, excludedShoonya, excludedCombust, excludedMahadosha, excludedVishti, excludedTaraChandra, excludedPanchanga, passingDates: passing };
  }

  const LAGNA_SLICE_MINUTES = 15;

  function scanExactMuhurthaWindows(profile, dateResult, readiness, location, ayanamshaId, masaSystem, strictPanchaka, startHour, endHour, minDuration, useDaytimeBounds = true, businessContext = null) {
    const date = dateResult.date;
    const safeStart = Math.max(0, Math.min(23, startHour));
    const safeEnd = Math.max(safeStart + 1, Math.min(24, endHour));
    const dow = date.dayOfWeek();
    const varaSunOne = dow + 1;
    const sunTimes = E.computeSunriseSunsetLocalHours(date, location);
    const sunriseMin = Math.max(0, Math.min(1424, Math.floor(sunTimes.sunrise * 60)));
    const sunsetMin = Math.max(sunriseMin + LAGNA_SLICE_MINUTES, Math.min(1439, Math.floor(sunTimes.sunset * 60)));

    let startMin, endMin;
    if (useDaytimeBounds) {
      startMin = sunriseMin;
      endMin = profile.preNoonOnly ? Math.min(sunsetMin, 720) : sunsetMin;
    } else {
      startMin = safeStart * 60;
      endMin = profile.preNoonOnly ? Math.min(safeEnd * 60, 720) : Math.min(1439, safeEnd * 60);
    }
    const effectiveEnd = Math.max(startMin, endMin);

    const jdNoon = julianDay(date.year, date.month, date.day, 12 - location.tzOffsetHours);
    const venusRetroDay = SF.isVenusRetrograde(
      E.computePlanetarySnapshot(jdNoon - 0.05, ayanamshaId),
      E.computePlanetarySnapshot(jdNoon + 0.05, ayanamshaId)
    );
    const participantJanmaLagnas = (readiness || [])
      .filter((r) => r.natalChart && r.natalChart.janmaLagnaRashi)
      .map((r) => ({ label: r.displayLabel, rashi: r.natalChart.janmaLagnaRashi }));

    let totalSlots = 0, cPush = 0, cCsl = 0, cChain = 0, cPure = 0, cPan = 0, cTier1 = 0, cPreNoon = 0, cAll = 0;
    let trimmedGandantaSlices = 0, trimmedDurmuhurthaSlices = 0;
    const rejectionCounts = {};
    const countRej = (label) => { rejectionCounts[label] = (rejectionCounts[label] || 0) + 1; };
    const trimmedByLagnaIdx = {};
    const labelMap = {
      shoonya: 'Shoonya Masa',
      tithi: 'Excluded Tithi',
      vara: 'Excluded Vara (Tue/Sat)',
      combustion: 'Guru/Shukra Asta',
      eclipse: 'Eclipse (Grahanotpata)',
      yoga: 'Vyatipata / Vaidhriti Yoga',
      bhadra: 'Bhadra (Vishti Karana)',
      lagna_not_allowed: 'Lagna not allowed',
      moon_6_8_12: 'Moon in 6/8/12',
      ashtama_lagna: 'Ashtama Lagna',
      bhrigu_shatka: 'Bhrigu Shatka (Vivaha)',
      kujashtama: 'Kujashtama (Vivaha/Gruha)',
      pre_noon: 'Upanayana after noon'
    };

    const samples = [];

    for (let m = startMin; m < effectiveEnd || (m === startMin && startMin === effectiveEnd); m += LAGNA_SLICE_MINUTES) {
      totalSlots++;
      const sliceEnd = Math.max(m, Math.min(effectiveEnd, m + LAGNA_SLICE_MINUTES));
      const sampleMin = m + Math.floor((sliceEnd - m) / 2);

      if (profile.preNoonOnly && m >= 720) {
        cPreNoon++;
        countRej('Upanayana after noon');
        continue;
      }

      const snap = E.computePlanetarySnapshot(julianDay(date.year, date.month, date.day, sampleMin / 60 - location.tzOffsetHours), ayanamshaId);
      const chart = E.computePlacidusChart(snap, location.latitude, location.longitude);

      const lagnaLon = chart.ascendantSidereal;
      const lagnaIdx = SF.rashiIndexFromLongitude(lagnaLon);
      const lagnaRashi = V.RASHIS[lagnaIdx];
      const lagnaD9 = V.navamshaFromLongitude(lagnaLon);
      const lagnaD60 = V.d60DeityFromLongitude(lagnaLon);
      const p1 = lagnaD9.isPushkaraNavamsha && lagnaD60.isSaumya;
      if (p1) cPush++;

      let chosenCusp = profile.targetKpCusps[0];
      let cuspLon = chart.cusp(chosenCusp);
      let cuspKp = V.getKpPosition(cuspLon);
      let sig = V.computeSignifications(chart, cuspKp.subLord);
      let matchedHouses = sig.allSignifiedHouses.filter((h) => profile.requiredKpHouses.includes(h));
      let p2 = matchedHouses.length > 0;
      if (!p2 && profile.targetKpCusps.length > 1) {
        for (let k = 1; k < profile.targetKpCusps.length; k++) {
          const alt = profile.targetKpCusps[k];
          const aLon = chart.cusp(alt);
          const aKp = V.getKpPosition(aLon);
          const aSig = V.computeSignifications(chart, aKp.subLord);
          const aMatch = aSig.allSignifiedHouses.filter((h) => profile.requiredKpHouses.includes(h));
          if (aMatch.length > 0) {
            chosenCusp = alt; cuspLon = aLon; cuspKp = aKp; sig = aSig; matchedHouses = aMatch; p2 = true; break;
          }
        }
      }
      if (p2) cCsl++;

      const d60Chain = V.evaluateThreeLayerD60Chain(snap, cuspKp.subLord);
      const p3 = d60Chain.isNonNegative;
      if (p3) cChain++;

      const occ = {};
      for (let h = 1; h <= 12; h++) occ[h] = E.PLANET_LIST.filter((p) => chart.planetHouses[p.id] === h);
      const pureOk = profile.pureHouses.every((h) => occ[h].every((p) => !p.isNaturalMalefic));
      const emptyOk = profile.emptyHouses.every((h) => occ[h].length === 0);
      const p4 = pureOk && emptyOk;
      if (p4) cPure++;

      const moonSid = snap.siderealLongitudes.MOON;
      const tithi = V.tithiFromLongitudes(snap.tropicalSunLon, snap.tropicalMoonLon);
      const nak = V.nakshatraFromLongitude(moonSid);
      const panchaka = computePanchaka(tithi.pakshaNumber, varaSunOne, nak.number, lagnaIdx + 1);
      const p5 = strictPanchaka ? panchaka.isShubha : !profile.blockedContextualPanchakas.includes(panchaka.key);
      if (p5) cPan++;

      const fullPanchanga = buildFullPanchanga(date, tithi, snap.tropicalSunLon, snap.tropicalMoonLon, snap.siderealLongitudes.SUN, moonSid, masaSystem);
      const shastricEval = SF.evaluateWindow({
        profile, dayOfWeek: dow, minuteOfDay: sampleMin,
        sunriseLocal: sunTimes.sunrise, sunsetLocal: sunTimes.sunset,
        snap, chart, tithi, fullPanchanga,
        participantJanmaLagnas, isVenusRetro: venusRetroDay,
        enforceAllowedLagna: true
      });

      if (!shastricEval.tier1Passed) {
        (shastricEval.blockCodes || []).forEach((code) => countRej(labelMap[code] || code));
        continue;
      }
      cTier1++;

      if (shastricEval.hasGandantaSlice || shastricEval.hasDurmuhurthaSlice) {
        const rangeTxt = `${formatTimeMinutes(m)}–${formatTimeMinutes(sliceEnd)}`;
        const reasons = [];
        if (shastricEval.hasGandantaSlice) {
          trimmedGandantaSlices++;
          countRej('Trimmed: Gandanta slice');
          reasons.push('Gandanta');
        }
        if (shastricEval.hasDurmuhurthaSlice) {
          trimmedDurmuhurthaSlices++;
          countRej('Trimmed: Durmuhurtha slice');
          reasons.push('Durmuhurtha');
        }
        if (!trimmedByLagnaIdx[lagnaIdx]) trimmedByLagnaIdx[lagnaIdx] = [];
        trimmedByLagnaIdx[lagnaIdx].push(`Trimmed ${reasons.join('/')} (${rangeTxt})`);
        continue;
      }

      const allFive = p1 && p2 && p3 && p4 && p5;
      if (allFive) cAll++;

      samples.push({
        minuteOfDay: m, lagnaLon, lagnaIdx, lagnaRashi, lagnaD9, lagnaD60,
        targetCusp: chosenCusp, cuspLon, cuspRashi: cuspKp.rashi, targetCsl: cuspKp.subLord,
        sig, matchedHouses, d60Chain, panchaka, tithi, nak,
        fullPanchanga, shastricEval, allFive
      });
    }

    const windows = [];
    if (samples.length) {
      let block = [samples[0]];
      const flush = (items) => {
        const winStart = items[0].minuteOfDay;
        const winEnd = Math.max(winStart + 1, Math.min(effectiveEnd, items[items.length - 1].minuteOfDay + LAGNA_SLICE_MINUTES));
        const duration = Math.max(LAGNA_SLICE_MINUTES, winEnd - winStart);
        if (duration < minDuration) return;
        const first = items[0], last = items[items.length - 1], mid = items[Math.floor(items.length / 2)];
        const dMap = new Map();
        items.forEach((it) => dMap.set(it.lagnaD60.number, it.lagnaD60));
        const timeRangeText = `${formatTimeMinutes(winStart)} – ${formatTimeMinutes(winEnd)}`;
        const se = mid.shastricEval;
        const allFiveAny = items.some((it) => it.allFive);
        const compositeScore = mid.d60Chain.totalScore + se.bonusScore - se.activePenalties.length + (allFiveAny ? 3 : 0);
        const trimmedNotes = Array.from(new Set(trimmedByLagnaIdx[mid.lagnaIdx] || []));
        windows.push({
          shortlistKey: `${profile.id}_${date.formatIso()}_${winStart}_${winEnd}`,
          profileId: profile.id, date, location, ayanamshaId, masaSystem,
          startMinuteOfDay: winStart, endMinuteOfDay: winEnd, durationMinutes: duration,
          timeRangeText,
          lagnaSpanText: `${mid.lagnaRashi.shortCode} ${formatDegMin(first.lagnaLon % 30)}–${formatDegMin(last.lagnaLon % 30)}`,
          lagnaRashi: mid.lagnaRashi, lagnaD9: mid.lagnaD9, lagnaD60Deities: Array.from(dMap.values()),
          representativeLagnaD60: mid.lagnaD60,
          targetCusp: mid.targetCusp, cuspLon: mid.cuspLon, cuspRashi: mid.cuspRashi,
          targetCsl: mid.targetCsl, matchedHouses: mid.matchedHouses, d60Chain: mid.d60Chain,
          panchaka: mid.panchaka, tithi: mid.tithi, nakshatra: mid.nak, fullPanchanga: mid.fullPanchanga,
          evals: dateResult.evals,
          shastricEval: se,
          compositeScore,
          trimmedNotes,
          passedAllFiveGates: allFiveAny,
          businessContext
        });
      };
      for (let i = 1; i < samples.length; i++) {
        if (samples[i].minuteOfDay === samples[i - 1].minuteOfDay + LAGNA_SLICE_MINUTES && samples[i].lagnaIdx === samples[i - 1].lagnaIdx) {
          block.push(samples[i]);
        } else {
          flush(block); block = [samples[i]];
        }
      }
      flush(block);
    }

    const shieldedWindows = windows.filter((w) => w.shastricEval.shields.length > 0).length;
    return {
      profile, date, location, ayanamshaId, masaSystem, strictPanchaka,
      startHour: Math.floor(startMin / 60),
      endHour: Math.min(24, Math.max(1, Math.ceil(effectiveEnd / 60))),
      minDuration, windows,
      diagnostics: {
        totalScanned: Math.max(0, effectiveEnd - startMin),
        intervalMinutes: LAGNA_SLICE_MINUTES,
        totalSlotsScanned: totalSlots,
        effectiveStartMinute: startMin,
        effectiveEndMinute: effectiveEnd,
        cPush, cCsl, cChain, cPure, cPan, cTier1, cPreNoon, shieldedWindows, cAll,
        trimmedGandantaSlices, trimmedDurmuhurthaSlices,
        rejectionCounts
      }
    };
  }

  function sortSuiteDates(dates, sortKey) {
    const arr = [...dates];
    const tRank = (s) => s === 'AUSPICIOUS' ? 0 : s === 'MODERATE' ? 1 : 2;
    const cRank = (h) => [1, 3, 7, 10, 11].includes(h) ? 0 : [2, 5, 9].includes(h) ? 1 : h === 6 ? 2 : [4, 12].includes(h) ? 3 : 4;
    if (sortKey === 'TARA') arr.sort((a, b) => Math.max(...a.evals.map((e) => tRank(e.tara.status))) - Math.max(...b.evals.map((e) => tRank(e.tara.status))));
    else if (sortKey === 'CHANDRA') arr.sort((a, b) => Math.max(...a.evals.map((e) => cRank(e.chandra.houseFromJanma))) - Math.max(...b.evals.map((e) => cRank(e.chandra.houseFromJanma))));
    else if (sortKey === 'UTTARAYANA') arr.sort((a, b) => (b.fullPanchanga.isUttarayana ? 1 : 0) - (a.fullPanchanga.isUttarayana ? 1 : 0));
    return arr;
  }

  root.ArunodayaSuite = {
    PROFILES,
    profileById,
    defaultParticipantsFor,
    computeYoga,
    computeKarana,
    computePanchaka,
    buildFullPanchanga,
    computeVimshottariDasha,
    formatSwastishreeSankalpa,
    evaluateYajamanaReadiness,
    scanPersonalizedDates,
    scanExactMuhurthaWindows,
    sortSuiteDates
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
