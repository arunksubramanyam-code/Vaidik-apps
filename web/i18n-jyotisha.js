/**
 * Arunodaya Darpana — Complete Multi-Language Jyotisha & UI Localization Tables
 * Supports: English (en), Kannada (kn), Hindi (hi), Telugu (te), Tamil (ta), Sanskrit (sa)
 *
 * Traditional [Value] [Label] Shadvarga phrasing after Lagna is preserved across
 * Kannada, Hindi, Telugu, Tamil, and Sanskrit horoscope headers.
 */
(function (root) {
  'use strict';

  const LANGS = [
    { code: 'en', label: 'English', nativeLabel: 'English', shortCode: 'EN', fontClass: 'font-en' },
    { code: 'kn', label: 'Kannada', nativeLabel: 'ಕನ್ನಡ', shortCode: 'ಕ', fontClass: 'font-kn' },
    { code: 'hi', label: 'Hindi', nativeLabel: 'हिन्दी', shortCode: 'हि', fontClass: 'font-hi' },
    { code: 'te', label: 'Telugu', nativeLabel: 'తెలుగు', shortCode: 'తె', fontClass: 'font-te' },
    { code: 'ta', label: 'Tamil', nativeLabel: 'தமிழ்', shortCode: 'த', fontClass: 'font-ta' },
    { code: 'sa', label: 'Sanskrit', nativeLabel: 'संस्कृतम्', shortCode: 'सं', fontClass: 'font-sa' }
  ];

  const MARKERS = {
    en: { r: 'r', c: 'c', retroLabel: 'Retrograde', combustLabel: 'Combust' },
    kn: { r: 'ವ', c: 'ಅ', retroLabel: 'ವಕ್ರಿ / Retrograde', combustLabel: 'ಅಸ್ತ / Combust' },
    hi: { r: 'व', c: 'अ', retroLabel: 'वक्री / Retrograde', combustLabel: 'अस्त / Combust' },
    te: { r: 'వ', c: 'అ', retroLabel: 'వక్రి / Retrograde', combustLabel: 'అస్త / Combust' },
    ta: { r: 'வ', c: 'அ', retroLabel: 'வக்ரம் / Retrograde', combustLabel: 'அஸ்தம் / Combust' },
    sa: { r: 'व', c: 'अ', retroLabel: 'वक्री / Retrograde', combustLabel: 'अस्तः / Combust' }
  };

  const RASHIS = {
    en: ['Mesha', 'Vrishabha', 'Mithuna', 'Karkataka', 'Simha', 'Kanya', 'Tula', 'Vrishchika', 'Dhanu', 'Makara', 'Kumbha', 'Meena'],
    kn: ['ಮೇಷ', 'ವೃಷಭ', 'ಮಿಥುನ', 'ಕರ್ಕಾಟಕ', 'ಸಿಂಹ', 'ಕನ್ಯಾ', 'ತುಲಾ', 'ವೃಶ್ಚಿಕ', 'ಧನು', 'ಮಕರ', 'ಕುಂಭ', 'ಮೀನ'],
    hi: ['मेष', 'वृषभ', 'मिथुन', 'कर्क', 'सिंह', 'कन्या', 'तुला', 'वृश्चिक', 'धनु', 'मकर', 'कुम्भ', 'मीन'],
    te: ['మేషం', 'వృషభం', 'మిథునం', 'కర్కాటకం', 'సింహం', 'కన్య', 'తుల', 'వృశ్చికం', 'ధనుస్సు', 'మకరం', 'కుంభం', 'మీనం'],
    ta: ['மேஷம்', 'ரிஷபம்', 'மிதுனம்', 'கடகம்', 'சிம்மம்', 'கன்னி', 'துலாம்', 'விருச்சிகம்', 'தனுசு', 'மகரம்', 'கும்பம்', 'மீனம்'],
    sa: ['मेषः', 'वृषभः', 'मिथुनम्', 'कर्कटः', 'सिंहः', 'कन्या', 'तुला', 'वृश्चिकः', 'धनुः', 'मकरः', 'कुम्भः', 'मीनः']
  };

  const NAKSHATRAS = {
    en: [
      ['Ashwini', 'Ashw'], ['Bharani', 'Bhar'], ['Krittika', 'Krit'],
      ['Rohini', 'Rohi'], ['Mrigashira', 'Mrig'], ['Ardra', 'Ardr'],
      ['Punarvasu', 'Puna'], ['Pushya', 'Push'], ['Ashlesha', 'Ashl'],
      ['Magha', 'Magh'], ['Purva Phalguni', 'P.Ph'], ['Uttara Phalguni', 'U.Ph'],
      ['Hasta', 'Hast'], ['Chitra', 'Chit'], ['Swati', 'Swat'],
      ['Vishakha', 'Vish'], ['Anuradha', 'Anur'], ['Jyeshtha', 'Jyes'],
      ['Mula', 'Mula'], ['Purva Ashadha', 'P.As'], ['Uttara Ashadha', 'U.As'],
      ['Shravana', 'Shra'], ['Dhanishta', 'Dhan'], ['Shatabhisha', 'Shat'],
      ['Purva Bhadrapada', 'P.Bh'], ['Uttara Bhadrapada', 'U.Bh'], ['Revati', 'Reva']
    ],
    kn: [
      ['ಅಶ್ವಿನಿ', 'ಅಶ್ವಿ'], ['ಭರಣಿ', 'ಭರ'], ['ಕೃತ್ತಿಕಾ', 'ಕೃತ್ತಿ'],
      ['ರೋಹಿಣಿ', 'ರೋಹಿ'], ['ಮೃಗಶಿರಾ', 'ಮೃಗ'], ['ಆರ್ದ್ರಾ', 'ಆರ್ದ್ರಾ'],
      ['ಪುನರ್ವಸು', 'ಪುನ'], ['ಪುಷ್ಯ', 'ಪುಷ್ಯ'], ['ಆಶ್ಲೇಷಾ', 'ಆಶ್ಲೇ'],
      ['ಮಘಾ', 'ಮಘಾ'], ['ಪೂರ್ವ ಫಲ್ಗುಣಿ', 'ಪೂ.ಫ'], ['ಉತ್ತರ ಫಲ್ಗುಣಿ', 'ಉ.ಫ'],
      ['ಹಸ್ತಾ', 'ಹಸ್ತಾ'], ['ಚಿತ್ರಾ', 'ಚಿತ್ರಾ'], ['ಸ್ವಾತಿ', 'ಸ್ವಾತಿ'],
      ['ವಿಶಾಖಾ', 'ವಿಶಾ'], ['ಅನುರಾಧಾ', 'ಅನು'], ['ಜ್ಯೇಷ್ಠಾ', 'ಜ್ಯೇಷ್ಠಾ'],
      ['ಮೂಲಾ', 'ಮೂಲಾ'], ['ಪೂರ್ವಾಷಾಢಾ', 'ಪೂ.ಷಾ'], ['ಉತ್ತರಾಷಾಢಾ', 'ಉ.ಷಾ'],
      ['ಶ್ರವಣ', 'ಶ್ರವ'], ['ಧನಿಷ್ಠಾ', 'ಧನಿ'], ['ಶತಭಿಷಾ', 'ಶತ'],
      ['ಪೂರ್ವ ಭಾದ್ರಪದ', 'ಪೂ.ಭಾ'], ['ಉತ್ತರ ಭಾದ್ರಪದ', 'ಉ.ಭಾ'], ['ರೇವತಿ', 'ರೇವ']
    ],
    hi: [
      ['अश्विनी', 'अश्वि'], ['भरणी', 'भर'], ['कृत्तिका', 'कृत्ति'],
      ['रोहिणी', 'रोहि'], ['मृगशिरा', 'मृग'], ['आर्द्रा', 'आर्द्रा'],
      ['पुनर्वसु', 'पुन'], ['पुष्य', 'पुष्य'], ['आश्लेषा', 'आश्ले'],
      ['मघा', 'मघा'], ['पूर्व फाल्गुनी', 'पू.फा'], ['उत्तर फाल्गुनी', 'उ.फा'],
      ['हस्त', 'हस्त'], ['चित्रा', 'चित्रा'], ['स्वाती', 'स्वाती'],
      ['विशाखा', 'विशा'], ['अनुराधा', 'अनु'], ['ज्येष्ठा', 'ज्येष्ठा'],
      ['मूल', 'मूल'], ['पूर्वाषाढ़ा', 'पू.षा'], ['उत्तराषाढ़ा', 'उ.षा'],
      ['श्रवण', 'श्रव'], ['धनिष्ठा', 'धनि'], ['शतभिषा', 'शत'],
      ['पूर्व भाद्रपद', 'पू.भा'], ['उत्तर भाद्रपद', 'उ.भा'], ['रेवती', 'रेव']
    ],
    te: [
      ['అశ్విని', 'అశ్వి'], ['భరణి', 'భర'], ['కృత్తిక', 'కృత్తి'],
      ['రోహిణి', 'రోహి'], ['మృగశిర', 'మృగ'], ['ఆరుద్ర', 'ఆరు'],
      ['పునర్వసు', 'పున'], ['పుష్యమి', 'పుష్య'], ['ఆశ్లేష', 'ఆశ్లే'],
      ['మఘ', 'మఘ'], ['పూర్వ ఫల్గుని', 'పూ.ఫ'], ['ఉత్తర ఫల్గుని', 'ఉ.ఫ'],
      ['హస్త', 'హస్త'], ['చిత్త', 'చిత్త'], ['స్వాతి', 'స్వాతి'],
      ['విశాఖ', 'విశా'], ['అనురాధ', 'అను'], ['జ్యేష్ఠ', 'జ్యేష్ఠ'],
      ['మూల', 'మూల'], ['పూర్వాషాఢ', 'పూ.షా'], ['ఉత్తరాషాఢ', 'ఉ.షా'],
      ['శ్రవణం', 'శ్రవ'], ['ధనిష్ఠ', 'ధని'], ['శతభిషం', 'శత'],
      ['పూర్వాభాద్ర', 'పూ.భా'], ['ఉత్తరాభాద్ర', 'ఉ.భా'], ['రేవతి', 'రేవ']
    ],
    ta: [
      ['அஸ்வினி', 'அஸ்'], ['பரணி', 'பர'], ['கார்த்திகை', 'கார்'],
      ['ரோகிணி', 'ரோகி'], ['மிருகசீரிஷம்', 'மிரு'], ['திருவாதிரை', 'திரு'],
      ['புனர்பூசம்', 'புன'], ['பூசம்', 'பூச'], ['ஆயில்யம்', 'ஆயி'],
      ['மகம்', 'மகம்'], ['பூரம்', 'பூரம்'], ['உத்திரம்', 'உத்தி'],
      ['ஹஸ்தம்', 'ஹஸ்'], ['சித்திரை', 'சித்'], ['ஸ்வாதி', 'ஸ்வா'],
      ['விசாகம்', 'விசா'], ['அனுஷம்', 'அனு'], ['கேட்டை', 'கேட்'],
      ['மூலம்', 'மூல'], ['பூராடம்', 'பூரா'], ['உத்திராடம்', 'உ.ஆ'],
      ['திருவோணம்', 'திருவோ'], ['அவிட்டம்', 'அவி'], ['சதயம்', 'சத'],
      ['பூரட்டாதி', 'பூரட்'], ['உத்திரட்டாதி', 'உ.ட்'], ['ரேவதி', 'ரேவ']
    ],
    sa: [
      ['अश्विनी', 'अश्वि'], ['भरणी', 'भर'], ['कृत्तिका', 'कृत्ति'],
      ['रोहिणी', 'रोहि'], ['मृगशिरा', 'मृग'], ['आर्द्रा', 'आर्द्रा'],
      ['पुनर्वसुः', 'पुन'], ['पुष्यः', 'पुष्य'], ['आश्लेषा', 'आश्ले'],
      ['मघा', 'मघा'], ['पूर्वफल्गुनी', 'पू.फ'], ['उत्तरफल्गुनी', 'उ.फ'],
      ['हस्तः', 'हस्त'], ['चित्रा', 'चित्रा'], ['स्वाती', 'स्वाती'],
      ['विशाखा', 'विशा'], ['अनुराधा', 'अनु'], ['ज्येष्ठा', 'ज्येष्ठा'],
      ['मूलम्', 'मूल'], ['पूर्वाषाढा', 'पू.षा'], ['उत्तराषाढा', 'उ.षा'],
      ['श्रवणः', 'श्रव'], ['धनिष्ठा', 'धनि'], ['शतभिषक्', 'शत'],
      ['पूर्वभाद्रपदा', 'पू.भा'], ['उत्तरभाद्रपदा', 'उ.भा'], ['रेवती', 'रेव']
    ]
  };

  const TITHIS = {
    en: ['Pratipada', 'Dwitiya', 'Tritiya', 'Chaturthi', 'Panchami', 'Shashti', 'Saptami', 'Ashtami', 'Navami', 'Dashami', 'Ekadashi', 'Dwadashi', 'Trayodashi', 'Chaturdashi', 'Purnima', 'Amavasya'],
    kn: ['ಪ್ರತಿಪದ', 'ದ್ವಿತೀಯಾ', 'ತೃತೀಯಾ', 'ಚತುರ್ಥೀ', 'ಪಂಚಮೀ', 'ಷಷ್ಠೀ', 'ಸಪ್ತಮೀ', 'ಅಷ್ಟಮೀ', 'ನವಮೀ', 'ದಶಮೀ', 'ಏಕಾದಶೀ', 'ದ್ವಾದಶೀ', 'ತ್ರಯೋದಶೀ', 'ಚತುರ್ದಶೀ', 'ಪೂರ್ಣಿಮಾ', 'ಅಮಾವಾಸ್ಯೆ'],
    hi: ['प्रतिपदा', 'द्वितीया', 'तृतीया', 'चतुर्थी', 'पञ्चमी', 'षष्ठी', 'सप्तमी', 'अष्टमी', 'नवमी', 'दशमी', 'एकादशी', 'द्वादशी', 'त्रयोदशी', 'चतुर्दशी', 'पूर्णिमा', 'अमावस्या'],
    te: ['పాడ్యమి', 'విదియ', 'తదియ', 'చవితి', 'పంచమి', 'షష్ఠి', 'సప్తమి', 'అష్టమి', 'నవమి', 'దశమి', 'ఏకాదశి', 'ద్వాదశి', 'త్రయోదశి', 'చతుర్దశి', 'పౌర్ణమి', 'అమావాస్య'],
    ta: ['பிரதமை', 'துவிதியை', 'திருதியை', 'சதுர்த்தி', 'பஞ்சமி', 'சஷ்டி', 'சப்தமி', 'அஷ்டமி', 'நவமி', 'தசமி', 'ஏகாதசி', 'துவாதசி', 'திரயோதசி', 'சதுர்த்தசி', 'பௌர்ணமி', 'அமாவாசை'],
    sa: ['प्रतिपत्', 'द्वितीया', 'तृतीया', 'चतुर्थी', 'पञ्चमी', 'षष्ठी', 'सप्तमी', 'अष्टमी', 'नवमी', 'दशमी', 'एकादशी', 'द्वादशी', 'त्रयोदशी', 'चतुर्दशी', 'पूर्णिमा', 'अमावास्या']
  };

  const VARAS = {
    en: ['Bhanu', 'Soma', 'Mangala', 'Budha', 'Guru', 'Shukra', 'Shani'],
    kn: ['ಭಾನು', 'ಸೋಮ', 'ಮಂಗಳ', 'ಬುಧ', 'ಗುರು', 'ಶುಕ್ರ', 'ಶನಿ'],
    hi: ['रवि', 'सोम', 'मंगल', 'बुध', 'गुरु', 'शुक्र', 'शनि'],
    te: ['భాను', 'సోమ', 'మంగళ', 'బుధ', 'గురు', 'శుక్ర', 'శని'],
    ta: ['ஞாயிறு', 'திங்கள்', 'செவ்வாய்', 'புதன்', 'வியாழன்', 'வெள்ளி', 'சனி'],
    sa: ['भानु', 'सोम', 'भौम', 'बुध', 'गुरु', 'शुक्र', 'शनि']
  };

  const LAGNA_SYM = {
    en: 'La', kn: 'ಲ', hi: 'ल', te: 'ల', ta: 'ல', sa: 'ल'
  };

  const PLANETS = {
    en: { SUN: ['Sun', 'Su', 'Surya'], MOON: ['Moon', 'Mo', 'Chandra'], MARS: ['Mars', 'Ma', 'Kuja'], MERCURY: ['Merc', 'Me', 'Budha'], JUPITER: ['Jup', 'Ju', 'Guru'], VENUS: ['Ven', 'Ve', 'Shukra'], SATURN: ['Sat', 'Sa', 'Shani'], RAHU: ['Rahu', 'Ra', 'Rahu'], KETU: ['Ketu', 'Ke', 'Ketu'] },
    kn: { SUN: ['ರವಿ', 'ರ', 'ಸೂರ್ಯ'], MOON: ['ಚಂದ್ರ', 'ಚಂ', 'ಚಂದ್ರ'], MARS: ['ಕುಜ', 'ಕು', 'ಕುಜ'], MERCURY: ['ಬುಧ', 'ಬು', 'ಬುಧ'], JUPITER: ['ಗುರು', 'ಗು', 'ಗುರು'], VENUS: ['ಶುಕ್ರ', 'ಶು', 'ಶುಕ್ರ'], SATURN: ['ಶನಿ', 'ಶ', 'ಶನಿ'], RAHU: ['ರಾಹು', 'ರಾ', 'ರಾಹು'], KETU: ['ಕೇತು', 'ಕೇ', 'ಕೇತು'] },
    hi: { SUN: ['सूर्य', 'सू', 'सूर्य'], MOON: ['चन्द्र', 'चं', 'चन्द्र'], MARS: ['मंगल', 'मं', 'मंगल'], MERCURY: ['बुध', 'बु', 'बुध'], JUPITER: ['गुरु', 'गु', 'गुरु'], VENUS: ['शुक्र', 'शु', 'शुक्र'], SATURN: ['शनि', 'श', 'शनि'], RAHU: ['राहु', 'रा', 'राहु'], KETU: ['केतु', 'के', 'केतु'] },
    te: { SUN: ['రవి', 'ర', 'సూర్యుడు'], MOON: ['చంద్ర', 'చం', 'చంద్రుడు'], MARS: ['కుజ', 'కు', 'కుజుడు'], MERCURY: ['బుధ', 'బు', 'బుధుడు'], JUPITER: ['గురు', 'గు', 'గురువు'], VENUS: ['శుక్ర', 'శు', 'శుక్రుడు'], SATURN: ['శని', 'శ', 'శని'], RAHU: ['రాహు', 'రా', 'రాహువు'], KETU: ['కేతు', 'కే', 'కేతువు'] },
    ta: { SUN: ['சூரி', 'சூ', 'சூரியன்'], MOON: ['சந்', 'சந்', 'சந்திரன்'], MARS: ['செவ்', 'செ', 'செவ்வாய்'], MERCURY: ['புத', 'பு', 'புதன்'], JUPITER: ['குரு', 'கு', 'குரு'], VENUS: ['சுக்', 'சு', 'சுக்கிரன்'], SATURN: ['சனி', 'ச', 'சனி'], RAHU: ['ராகு', 'ரா', 'ராகு'], KETU: ['கேது', 'கே', 'கேது'] },
    sa: { SUN: ['रविः', 'र', 'सूर्यः'], MOON: ['चन्द्रः', 'चं', 'चन्द्रः'], MARS: ['भौमः', 'मं', 'कुजः'], MERCURY: ['बुधः', 'बु', 'बुधः'], JUPITER: ['गुरुः', 'गु', 'गुरुः'], VENUS: ['शुक्रः', 'शु', 'शुक्रः'], SATURN: ['शनिः', 'श', 'शनिः'], RAHU: ['राहुः', 'रा', 'राहुः'], KETU: ['केतुः', 'के', 'केतुः'] }
  };

  const YOGAS = {
    en: ['Vishkambha', 'Priti', 'Ayushman', 'Saubhagya', 'Shobhana', 'Atiganda', 'Sukarma', 'Dhriti', 'Shula', 'Ganda', 'Vriddhi', 'Dhruva', 'Vyaghata', 'Harshana', 'Vajra', 'Siddhi', 'Vyatipata', 'Variyana', 'Parigha', 'Shiva', 'Siddha', 'Sadhya', 'Shubha', 'Shukla', 'Brahma', 'Indra', 'Vaidhriti'],
    kn: ['ವಿಷ್ಕಂಭ', 'ಪ್ರೀತಿ', 'ಆಯುಷ್ಮಾನ್', 'ಸೌಭಾಗ್ಯ', 'ಶೋಭನ', 'ಅತಿಗಂಡ', 'ಸುಕರ್ಮ', 'ಧೃತಿ', 'ಶೂಲ', 'ಗಂಡ', 'ವೃದ್ಧಿ', 'ಧ್ರುವ', 'ವ್ಯಾಘಾತ', 'ಹರ್ಷಣ', 'ವಜ್ರ', 'ಸಿದ್ಧಿ', 'ವ್ಯತೀಪಾತ', 'ವರೀಯಾನ್', 'ಪರಿಘ', 'ಶಿವ', 'ಸಿದ್ಧ', 'ಸಾಧ್ಯ', 'ಶುಭ', 'ಶುಕ್ಲ', 'ಬ್ರಹ್ಮ', 'ಇಂದ್ರ', 'ವೈಧೃತಿ'],
    hi: ['विष्कम्भ', 'प्रीति', 'आयुष्मान्', 'सौभाग्य', 'शोभन', 'अतिगण्ड', 'सुकर्मा', 'धृति', 'शूल', 'गण्ड', 'वृद्धि', 'ध्रुव', 'व्याघात', 'हर्षण', 'वज्र', 'सिद्धि', 'व्यतीपात', 'वरीयान्', 'परिघ', 'शिव', 'सिद्ध', 'साध्य', 'शुभ', 'शुक्ल', 'ब्रह्म', 'इन्द्र', 'वैधृति'],
    te: ['విష్కంభ', 'ప్రీతి', 'ఆయుష్మాన్', 'సౌభాగ్య', 'శోభన', 'అతిగండ', 'సుకర్మ', 'ధృతి', 'శూల', 'గండ', 'వృద్ధి', 'ధ్రువ', 'వ్యాఘాత', 'హర్షణ', 'వజ్ర', 'సిద్ధి', 'వ్యతీపాత', 'వరీయాన్', 'పరిఘ', 'శివ', 'సిద్ధ', 'సాధ్య', 'శుభ', 'శుక్ల', 'బ్రహ్మ', 'ఇంద్ర', 'వైధృతి'],
    ta: ['விஷ்கம்பம்', 'ப்ரீதி', 'ஆயுஷ்மான்', 'சௌபாக்கியம்', 'சோபனம்', 'அதிகண்டம்', 'சுகர்மா', 'திருதி', 'சூலம்', 'கண்டம்', 'விருத்தி', 'துருவம்', 'வியாகாதம்', 'ஹர்ஷணம்', 'வஜ்ரம்', 'சித்தி', 'வியதீபாதம்', 'வரியான்', 'பரிகம்', 'சிவம்', 'சித்தம்', 'சாத்தியம்', 'சுபம்', 'சுக்லம்', 'பிரம்மம்', 'இந்திரம்', 'வைதிருதி'],
    sa: ['विष्कम्भः', 'प्रीतिः', 'आयुष्मान्', 'सौभाग्यम्', 'शोभनम्', 'अतिगण्डः', 'सुकर्मा', 'धृतिः', 'शूलः', 'गण्डः', 'वृद्धिः', 'ध्रुवः', 'व्याघातः', 'हर्षणः', 'वज्रम्', 'सिद्धिः', 'व्यतीपातः', 'वरीयान्', 'परिघः', 'शिवः', 'सिद्धः', 'साध्यम्', 'शुभम्', 'शुक्लः', 'ब्रह्म', 'इन्द्रः', 'वैधृतिः']
  };

  const KARANAS = {
    en: ['Bava', 'Balava', 'Kaulava', 'Taitila', 'Garaja', 'Vanija', 'Vishti (Bhadra)', 'Shakuni', 'Chatushpada', 'Naga', 'Kimstughna'],
    kn: ['ಬವ', 'ಬಾಲವ', 'ಕೌಲವ', 'ತೈತಿಲ', 'ಗರಜ', 'ವಣಿಜ', 'ವಿಷ್ಟಿ (ಭದ್ರಾ)', 'ಶಕುನಿ', 'ಚತುಷ್ಪಾದ', 'ನಾಗ', 'ಕಿಂಸ್ತುಘ್ನ'],
    hi: ['बव', 'बालव', 'कौलव', 'तैतिल', 'गरज', 'वणिज', 'विष्टि (भद्रा)', 'शकुनि', 'चतुष्पाद', 'नाग', 'किंस्तुघ्न'],
    te: ['బవ', 'బాలవ', 'కౌలవ', 'తైతిల', 'గరజ', 'వణిజ', 'విష్టి (భద్ర)', 'శకుని', 'చతుష్పాద', 'నాగ', 'కింస్తుఘ్న'],
    ta: ['பவம்', 'பாலவம்', 'கௌலவம்', 'தைதுலை', 'கரசை', 'வணிசை', 'பத்திரை (விஷ்டி)', 'சகுனி', 'சதுஷ்பாதம்', 'நாகவம்', 'கிம்ஸ்துக்னம்'],
    sa: ['बवः', 'बालवः', 'कौलवः', 'तैतिलः', 'गरजः', 'वणिजः', 'विष्टिः (भद्रा)', 'शकुनिः', 'चतुष्पात्', 'नागः', 'किंस्तुघ्नः']
  };

  const MASAS = {
    en: ['Chaitra', 'Vaishakha', 'Jyeshtha', 'Ashadha', 'Shravana', 'Bhadrapada', 'Ashwina', 'Kartika', 'Margashirsha', 'Pushya', 'Magha', 'Phalguna'],
    kn: ['ಚೈತ್ರ', 'ವೈಶಾಖ', 'ಜ್ಯೇಷ್ಠ', 'ಆಷಾಢ', 'ಶ್ರಾವಣ', 'ಭಾದ್ರಪದ', 'ಆಶ್ವಯುಜ', 'ಕಾರ್ತಿಕ', 'ಮಾರ್ಗಶಿರ', 'ಪುಷ್ಯ', 'ಮಾಘ', 'ಫಾಲ್ಗುಣ'],
    hi: ['चैत्र', 'वैशाख', 'ज्येष्ठ', 'आषाढ़', 'श्रावण', 'भाद्रपद', 'आश्विन', 'कार्तिक', 'मार्गशीर्ष', 'पौष', 'माघ', 'फाल्गुन'],
    te: ['చైత్రం', 'వైశాఖం', 'జ్యేష్ఠం', 'ఆషాఢం', 'శ్రావణం', 'భాద్రపదం', 'ఆశ్వయుజం', 'కార్తీకం', 'మార్గశిరం', 'పుష్యం', 'మాఘం', 'ఫాల్గుణం'],
    ta: ['சித்திரை', 'வைகாசி', 'ஆனி', 'ஆடி', 'ஆவணி', 'புரட்டாசி', 'ஐப்பசி', 'கார்த்திகை', 'மார்கழி', 'தை', 'மாசி', 'பங்குனி'],
    sa: ['चैत्रः', 'वैशाखः', 'ज्येष्ठः', 'आषाढः', 'श्रावणः', 'भाद्रपदः', 'आश्विनः', 'कार्तिकः', 'मार्गशीर्षः', 'पौषः', 'माघः', 'फाल्गुनः']
  };

  const RITUS = {
    en: ['Vasanta', 'Grishma', 'Varsha', 'Sharad', 'Hemanta', 'Shishira'],
    kn: ['ವಸಂತ', 'ಗ್ರೀಷ್ಮ', 'ವರ್ಷಾ', 'ಶರದ್', 'ಹೇಮಂತ', 'ಶಿಶಿರ'],
    hi: ['वसन्त', 'ग्रीष्म', 'वर्षा', 'शरद्', 'हेमन्त', 'शिशिर'],
    te: ['వసంత', 'గ్రీష్మ', 'వర్ష', 'శరత్', 'హేమంత', 'శిశిర'],
    ta: ['வசந்த', 'கிரீஷ்ம', 'வர்ஷ', 'சரத்', 'ஹேமந்த', 'சிசிர'],
    sa: ['वसन्तः', 'ग्रीष्मः', 'वर्षा', 'शरद्', 'हेमन्तः', 'शिशिरः']
  };

  const AYANAS = {
    en: { UTTARA: 'Uttarayana', DAKSHINA: 'Dakshinayana', UTTARA_SHORT: 'Uttarayana', DAKSHINA_SHORT: 'Dakshinayana' },
    kn: { UTTARA: 'ಉತ್ತರಾಯಣ', DAKSHINA: 'ದಕ್ಷಿಣಾಯನ', UTTARA_SHORT: 'ಉತ್ತರಾ', DAKSHINA_SHORT: 'ದಕ್ಷಿಣಾ' },
    hi: { UTTARA: 'उत्तरायण', DAKSHINA: 'दक्षिणायन', UTTARA_SHORT: 'उत्तरायणे', DAKSHINA_SHORT: 'दक्षिणायने' },
    te: { UTTARA: 'ఉత్తరాయణం', DAKSHINA: 'దక్షిణాయనం', UTTARA_SHORT: 'ఉత్తరాయణే', DAKSHINA_SHORT: 'దక్షిణాయనే' },
    ta: { UTTARA: 'உத்தராயணம்', DAKSHINA: 'தட்சிணாயனம்', UTTARA_SHORT: 'உத்தராயணம்', DAKSHINA_SHORT: 'தட்சிணாயனம்' },
    sa: { UTTARA: 'उत्तरायणम्', DAKSHINA: 'दक्षिणायनम्', UTTARA_SHORT: 'उत्तरायणे', DAKSHINA_SHORT: 'दक्षिणायने' }
  };

  const PAKSHAS = {
    en: { SHUKLA: 'Shukla', KRISHNA: 'Krishna' },
    kn: { SHUKLA: 'ಶುಕ್ಲ', KRISHNA: 'ಕೃಷ್ಣ' },
    hi: { SHUKLA: 'शुक्ल', KRISHNA: 'कृष्ण' },
    te: { SHUKLA: 'శుక్ల', KRISHNA: 'కృష్ణ' },
    ta: { SHUKLA: 'சுக்ல', KRISHNA: 'கிருஷ்ண' },
    sa: { SHUKLA: 'शुक्ल', KRISHNA: 'कृष्ण' }
  };

  const PROFILES = {
    VIVAHA: { en: 'Vivaha (Marriage)', kn: 'ವಿವಾಹ ಮುಹೂರ್ತ', hi: 'विवाह मुहूर्त', te: 'వివాహ ముహూర్తం', ta: 'திருமண முகூர்த்தம்', sa: 'विवाह मुहूर्तः' },
    NAMAKARANA: { en: 'Namakarana (Naming)', kn: 'ನಾಮಕರಣ', hi: 'नामकरण', te: 'నామకరణం', ta: 'பெயர் சூட்டுதல்', sa: 'नामकरणम्' },
    GRUHA_PRAVESHA: { en: 'Gruha Pravesha', kn: 'ಗೃಹ ಪ್ರವೇಶ', hi: 'गृह प्रवेश', te: 'గృహ ప్రవేశం', ta: 'கிரகப்பிரவேசம்', sa: 'गृह प्रवेशः' },
    ANNA_PRASHANA: { en: 'Anna Prashana', kn: 'ಅನ್ನ ಪ್ರಾಶನ', hi: 'अन्नप्राशन', te: 'అన్నప్రాశన', ta: 'அன்னப்பிராசனம்', sa: 'अन्नप्राशनम्' },
    UPANAYANA: { en: 'Upanayana', kn: 'ಉಪನಯನ', hi: 'उपनयन', te: 'ఉపనయనం', ta: 'உபநயனம்', sa: 'उपनयनम्' },
    GRUHARAMBHA: { en: 'Gruharambha (Bhoomi)', kn: 'ಗೃಹಾರಂಭ / ಭೂಮಿ ಪೂಜೆ', hi: 'गृहारम्भ / भूमि पूजन', te: 'గృహారంభం / భూమి పూజ', ta: 'பூமி பூஜை', sa: 'गृहारम्भः (भूमिपूजा)' },
    SHOP_OPENING: { en: 'Shop Opening (Vyapara)', kn: 'ವ್ಯಾಪಾರ ಆರಂಭ', hi: 'व्यापार / दुकान आरम्भ', te: 'వ్యాపార / షాపు ప్రారంభం', ta: 'தொழில் / கடை தொடக்கம்', sa: 'व्यापारारम्भः' },
    NEW_JOB: { en: 'Joining New Job (Udyoga)', kn: 'ಉದ್ಯೋಗ ಆರಂಭ', hi: 'नयी नौकरी / उद्योगारम्भ', te: 'కొత్త ఉద్యోగం చేరిక', ta: 'புதிய வேலை சேர்க்கை', sa: 'उद्योगारम्भः' },
    SEEMANTA: { en: 'Seemanta (Simantonnayana)', kn: 'ಸೀಮಂತ', hi: 'सीमन्त (सीमन्तोन्नयन)', te: 'సీమంతం (సీమంతోన్నయనం)', ta: 'சீமந்தம் (வளைகாப்பு)', sa: 'सीमन्तोन्नयनम्' },
    BUSINESS_OPENING: { en: 'Business Opening', kn: 'ವ್ಯಾಪಾರ / ಸಂಸ್ಥೆ ಪ್ರಾರಂಭ', hi: 'व्यापार / संस्था प्रारंभ', te: 'వ్యాపార / సంస్థ ప్రారంభం', ta: 'வணிக / நிறுவன தொடக்கம்', sa: 'व्यापार / संस्था प्रारंभः' }
  };

  const PANCHAKA = {
    SHUBHA: { en: 'Shubha (Auspicious)', kn: 'ಶುಭ', hi: 'शुभ', te: 'శుభం', ta: 'சுபம்', sa: 'शुभम्' },
    MRITYU: { en: 'Mrityu Panchaka', kn: 'ಮೃತ್ಯು ಪಂಚಕ', hi: 'मृत्यु पञ्चक', te: 'మృత్యు పంచకం', ta: 'மிருத்யு பஞ்சகம்', sa: 'मृत्यु पञ्चकम्' },
    AGNI: { en: 'Agni Panchaka', kn: 'ಅಗ್ನಿ ಪಂಚಕ', hi: 'अग्नि पञ्चक', te: 'అగ్ని పంచకం', ta: 'அக்னி பஞ்சகம்', sa: 'अग्नि पञ्चकम्' },
    RAJA: { en: 'Raja Panchaka', kn: 'ರಾಜ ಪಂಚಕ', hi: 'राज पञ्चक', te: 'రాజ పంచకం', ta: 'ராஜ பஞ்சகம்', sa: 'राज पञ्चकम्' },
    CHORA: { en: 'Chora Panchaka', kn: 'ಚೋರ ಪಂಚಕ', hi: 'चोर पञ्चक', te: 'చోర పంచకం', ta: 'சோர பஞ்சகம்', sa: 'चोर पञ्चकम्' },
    ROGA: { en: 'Roga Panchaka', kn: 'ರೋಗ ಪಂಚಕ', hi: 'रोग पञ्चक', te: 'రోగ పంచకం', ta: 'ரோக பஞ்சகம்', sa: 'रोग पञ्चकम्' }
  };

  const GENDERS = {
    en: { MALE: { label: 'Male / Boy', prefix: 'Master', fallback: 'Boy' }, FEMALE: { label: 'Female / Girl', prefix: 'Miss', fallback: 'Girl' }, UNSPECIFIED: { label: 'Not Specified', prefix: '', fallback: 'Child' } },
    kn: { MALE: { label: 'ಪುರುಷ / ಗಂಡು', prefix: 'ಕುಮಾರ', fallback: 'ಪುತ್ರರತ್ನ' }, FEMALE: { label: 'ಸ್ತ್ರೀ / ಹೆಣ್ಣು', prefix: 'ಕುಮಾರಿ', fallback: 'ಪುತ್ರಿರತ್ನ' }, UNSPECIFIED: { label: 'ನಿರ್ದಿಷ್ಟಪಡಿಸಿಲ್ಲ', prefix: '', fallback: 'ಶಿಶು' } },
    hi: { MALE: { label: 'पुरुष / बालक', prefix: 'कुमार', fallback: 'पुत्ररत्न' }, FEMALE: { label: 'स्त्री / बालिका', prefix: 'कुमारी', fallback: 'पुत्रीरत्न' }, UNSPECIFIED: { label: 'निर्दिष्ट नहीं', prefix: '', fallback: 'शिशु' } },
    te: { MALE: { label: 'పురుషుడు / బాలుడు', prefix: 'కుమార', fallback: 'పుత్రరత్నం' }, FEMALE: { label: 'స్త్రీ / బాలిక', prefix: 'కుమారి', fallback: 'పుత్రికారత్నం' }, UNSPECIFIED: { label: 'పేర్కొనలేదు', prefix: '', fallback: 'శిశువు' } },
    ta: { MALE: { label: 'ஆண் / சிறுவன்', prefix: 'குமாரன்', fallback: 'புத்திரன்' }, FEMALE: { label: 'பெண் / சிறுமி', prefix: 'குமாரி', fallback: 'புத்திரி' }, UNSPECIFIED: { label: 'குறிப்பிடப்படவில்லை', prefix: '', fallback: 'குழந்தை' } },
    sa: { MALE: { label: 'पुरुषः / बालकः', prefix: 'कुमारः', fallback: 'पुत्ररत्नम्' }, FEMALE: { label: 'स्त्री / बालिका', prefix: 'कुमारी', fallback: 'पुत्रीरत्नम्' }, UNSPECIFIED: { label: 'अनिर्दिष्टम्', prefix: '', fallback: 'शिशुः' } }
  };

  const UI = {
    en: {
      brand: 'Arunodaya Darpana',
      subtitle: 'Complete Muhurtha Engine · Vedic · KP · D60',
      modeMuhurtha: 'Muhurtha Suite',
      modeHoroscope: 'One Page Horoscope',
      steps: ['1. Profile', '2. Dates', '3. Lagna', '4. Patrika'],
      patrikaTitle: 'Shubha Muhurtha Patrika',
      selectedTitle: 'Selected Auspicious Muhurtha Options',
      step1Title: 'Step 1 · Muhurtha Profile & Yajamana Evaluation',
      step2Title: 'Step 2 · Personalized Date Range Scanner',
      step3Title: 'Step 3 · Exact Lagna & Panchaka Rahita Scanner',
      step4Title: 'Step 4 · Multi-Select Dates & Swastishree Patrika',
      ayanLabel: 'Ayan', masaLabel: 'Masa', amanta: 'Amanta', purnimanta: 'Purnimanta',
      selectProfileHint: 'Select one of the 10 modular Shastric Muhurtha profiles.',
      yajamanaReadiness: 'Yajamana Readiness Card',
      continueDates: 'Continue to Personalized Date Scanner →',
      scanDates: 'Scan Dates', startDate: 'Start Date', endDate: 'End Date',
      colDateVara: 'Date / Vara', colMasaAyana: 'Masa / Ayana', colTithi: 'Tithi', colNakshatra: 'Nakshatra', colYogaKarana: 'Yoga / Karana', colTaraChandra: 'Tarabala / Chandrabala', colStatus: 'Status',
      scanned: 'Scanned', passed: 'Passed', vara: 'Vara', shoonya: 'Shoonya', combust: 'Combust', dosha: 'Dosha', vishti: 'Vishti',
      strictPanchaka: 'Strict Panchaka Rahita (All 5 Off)', contextualExceptions: 'Contextual Exceptions', scan5Gates: 'Scan 5 Gates',
      selectedMuhurthas: 'Selected Muhurthas', reviewPatrika: 'Review Patrika →', downloadMuhurthaPdf: 'Download Muhurtha Patrika (PDF)',
      hpStages: ['1. Details', '2. Preview', '3. Download'],
      hpHeading: 'One Page Horoscope (Janma Patrika)',
      hpIntro: 'Enter family, Gotra, and birth details below to generate a traditional single-page A4 Janma Patrika ready for matchmaking and print.',
      hpFullName: 'Full / Child Name', hpGotra: 'Gotra', hpFather: "Father's Name", hpMother: "Mother's Name",
      hpGender: 'Gender', hpBirthDate: 'Birth Date', hpBirthTime: 'Birth Time',
      hpBirthPlace: 'Birth Place (search any city, town, or village worldwide)',
      hpManualFallback: 'Enter Lat/Lon manually (offline fallback)',
      hpAstroName: "Astrologer's Name (optional · saved)", hpAstroContact: 'Contact Details (phone / WhatsApp / address · optional)',
      hpPreviewBtn: 'Preview Horoscope →', hpPreviewHeading: 'Preview Horoscope',
      hpParchment: 'Parchment (#FAF6EE)', hpWhite: 'Plain White (Print)',
      hpEditBtn: '← Edit Details', hpDownloadBtn: 'Download PDF',
      hpReadyTitle: 'Horoscope Ready to Save', hpReprint: 'Print / Save PDF Again',
      hpBackPreview: 'Back to Preview', hpCreateNew: 'Create Another Horoscope',
      hpPadaLabel: 'Pada', locTitle: 'Location & Timezone', cancel: 'Cancel', applyLocation: 'Apply Location',
      statusAuspicious: 'Auspicious', statusModerate: 'Moderate', statusAvoid: 'Avoid',
      tier2Prefix: 'Tier 2', shieldGuru: 'Protected: Guru in Kendra/Kona (Laksha Dosha Hara)', shieldSurya: 'Protected: Surya in 11th'
    },
    kn: {
      brand: 'ಅರುಣೋದಯ ದರ್ಪಣ',
      subtitle: 'ಸಂಪೂರ್ಣ ಮುಹೂರ್ತ ಎಂಜಿನ್ · ವೈದಿಕ · KP · D60',
      modeMuhurtha: 'ಮುಹೂರ್ತ ಸೂಟ್',
      modeHoroscope: 'ಒನ್ ಪೇಜ್ ಜಾತಕ',
      steps: ['1. ಪ್ರೊಫೈಲ್', '2. ದಿನಾಂಕ', '3. ಲಗ್ನ', '4. ಪತ್ರಿಕಾ'],
      patrikaTitle: 'ಶುಭ ಮುಹೂರ್ತ ಪತ್ರಿಕಾ',
      selectedTitle: 'ಆಯ್ಕೆ ಮಾಡಿದ ಶುಭ ಮುಹೂರ್ತಗಳು',
      step1Title: 'ಹಂತ 1 · ಮುಹೂರ್ತ ಆಯ್ಕೆ ಮತ್ತು ಯಜಮಾನ ವಿವರ',
      step2Title: 'ಹಂತ 2 · ಶುಭ ದಿನಾಂಕ ಶೋಧಕ',
      step3Title: 'ಹಂತ 3 · ನಿಖರ ಲಗ್ನ ಮತ್ತು ಪಂಚಕ ರಹಿತ ಶೋಧಕ',
      step4Title: 'ಹಂತ 4 · ಸ್ವಸ್ತಿಶ್ರೀ ಮುಹೂರ್ತ ಪತ್ರಿಕಾ',
      ayanLabel: 'ಅಯನಾಂಶ', masaLabel: 'ಮಾಸ', amanta: 'ಅಮಾಂತ', purnimanta: 'ಪೂರ್ಣಿಮಾಂತ',
      selectProfileHint: '10 ಶಾಸ್ತ್ರೀಯ ಮುಹೂರ್ತ ವಿಧಾನಗಳಲ್ಲಿ ಒಂದನ್ನು ಆಯ್ಕೆಮಾಡಿ.',
      yajamanaReadiness: 'ಯಜಮಾನ ಸಿದ್ಧತೆ ವಿವರ',
      continueDates: 'ಶುಭ ದಿನಾಂಕ ಶೋಧಕಕ್ಕೆ ಮುಂದುವರಿಯಿರಿ →',
      scanDates: 'ದಿನಾಂಕ ಶೋಧಿಸಿ', startDate: 'ಆರಂಭ ದಿನಾಂಕ', endDate: 'ಅಂತಿಮ ದಿನಾಂಕ',
      colDateVara: 'ದಿನಾಂಕ / ವಾರ', colMasaAyana: 'ಮಾಸ / ಅಯನ', colTithi: 'ತಿಥಿ', colNakshatra: 'ನಕ್ಷತ್ರ', colYogaKarana: 'ಯೋಗ / ಕರಣ', colTaraChandra: 'ತಾರಾಬಲ / ಚಂದ್ರಬಲ', colStatus: 'ಸ್ಥಿತಿ',
      scanned: 'ಪರಿಶೀಲಿಸಿದ', passed: 'ಪಾಸಾದ', vara: 'ವಾರ', shoonya: 'ಶೂನ್ಯ', combust: 'ಅಸ್ತ', dosha: 'ದೋಷ', vishti: 'ವಿಷ್ಟಿ',
      strictPanchaka: 'ಕಠಿಣ ಪಂಚಕ ರಹಿತ (ಎಲ್ಲಾ 5 ಬಂದ್)', contextualExceptions: 'ಸಂದರ್ಭೋಚಿತ ವಿನಾಯಿತಿ', scan5Gates: '5 ಹಂತ ಶೋಧಿಸಿ',
      selectedMuhurthas: 'ಆಯ್ಕೆ ಮಾಡಿದ ಮುಹೂರ್ತಗಳು', reviewPatrika: 'ಪತ್ರಿಕಾ ನೋಡಿ →', downloadMuhurthaPdf: 'ಮುಹೂರ್ತ ಪತ್ರಿಕಾ ಡೌನ್‌ಲೋಡ್ (PDF)',
      hpStages: ['1. ವಿವರಗಳು', '2. ಮುನ್ನೋಟ', '3. ಡೌನ್‌ಲೋಡ್'],
      hpHeading: 'ಒನ್ ಪೇಜ್ ಜಾತಕ (ಜನ್ಮ ಪತ್ರಿಕಾ)',
      hpIntro: 'ಕುಟುಂಬ, ಗೋತ್ರ ಮತ್ತು ಜನನ ವಿವರಗಳನ್ನು ನಮೂದಿಸಿ ಸಾಂಪ್ರದಾಯಿಕ A4 ಜನ್ಮ ಪತ್ರಿಕೆಯನ್ನು ತಯಾರಿಸಿ.',
      hpFullName: 'ಪೂರ್ಣ / ಮಗುವಿನ ಹೆಸರು', hpGotra: 'ಗೋತ್ರ', hpFather: 'ತಂದೆಯ ಹೆಸರು', hpMother: 'ತಾಯಿಯ ಹೆಸರು',
      hpGender: 'ಲಿಂಗ', hpBirthDate: 'ಜನ್ಮ ದಿನಾಂಕ', hpBirthTime: 'ಜನ್ಮ ಸಮಯ',
      hpBirthPlace: 'ಜನ್ಮ ಸ್ಥಳ (ಯಾವುದೇ ಊರು / ನಗರ ಹುಡುಕಿ)',
      hpManualFallback: 'ಅಕ್ಷಾಂಶ/ರೇಖಾಂಶ ಕೈಯಿಂದ ನಮೂದಿಸಿ (ಆಫ್‌ಲೈನ್)',
      hpAstroName: 'ಜ್ಯೋತಿಷಿಗಳ ಹೆಸರು (ಐಚ್ಛಿಕ · ಉಳಿಸಲಾಗುವುದು)', hpAstroContact: 'ಸಂಪರ್ಕ ವಿವರಗಳು (ಫೋನ್ / WhatsApp / ವಿಳಾಸ)',
      hpPreviewBtn: 'ಜಾತಕ ಮುನ್ನೋಟ →', hpPreviewHeading: 'ಜಾತಕ ಮುನ್ನೋಟ',
      hpParchment: 'ಪಾರ್ಚ್‌ಮೆಂಟ್ (#FAF6EE)', hpWhite: 'ಬಿಳಿ ಹಾಳೆ (ಮುದ್ರಣ)',
      hpEditBtn: '← ವಿವರ ತಿದ್ದಿ', hpDownloadBtn: 'PDF ಡೌನ್‌ಲೋಡ್',
      hpReadyTitle: 'ಜಾತಕ ಉಳಿಸಲು ಸಿದ್ಧವಾಗಿದೆ', hpReprint: 'ಮತ್ತೆ ಮುದ್ರಿಸಿ / PDF ಉಳಿಸಿ',
      hpBackPreview: 'ಮುನ್ನೋಟಕ್ಕೆ ಹಿಂತಿರುಗಿ', hpCreateNew: 'ಹೊಸ ಜಾತಕ ರಚಿಸಿ',
      hpPadaLabel: 'ಪಾದ', locTitle: 'ಸ್ಥಳ ಮತ್ತು ಸಮಯವಲಯ', cancel: 'ರದ್ದುಮಾಡಿ', applyLocation: 'ಸ್ಥಳ ಅನ್ವಯಿಸಿ',
      statusAuspicious: 'ಶುಭ', statusModerate: 'ಮಧ್ಯಮ', statusAvoid: 'ತ್ಯಾಜ್ಯ',
      tier2Prefix: 'ಹಂತ 2', shieldGuru: 'ರಕ್ಷಿತ: ಕೇಂದ್ರ/ಕೋಣದಲ್ಲಿ ಗುರು (ಲಕ್ಷ ದೋಷ ಹರ)', shieldSurya: 'ರಕ್ಷಿತ: 11ನೇ ಮನೆಯಲ್ಲಿ ಸೂರ್ಯ'
    },
    hi: {
      brand: 'अरुणोदय दर्पण',
      subtitle: 'सम्पूर्ण मुहूर्त इंजन · वैदिक · KP · D60',
      modeMuhurtha: 'मुहूर्त सूट',
      modeHoroscope: 'एकपृष्ठ जन्मपत्रिका',
      steps: ['1. चयन', '2. तिथियाँ', '3. लग्न', '4. पत्रिका'],
      patrikaTitle: 'शुभ मुहूर्त पत्रिका',
      selectedTitle: 'चयनित शुभ मुहूर्त विकल्प',
      step1Title: 'चरण 1 · मुहूर्त चयन एवं यजमान मूल्यांकन',
      step2Title: 'चरण 2 · व्यक्तिगत तिथि अन्वेषक',
      step3Title: 'चरण 3 · सटीक लग्न एवं पञ्चक रहित अन्वेषक',
      step4Title: 'चरण 4 · स्वस्तिश्री मुहूर्त पत्रिका',
      ayanLabel: 'अयनांश', masaLabel: 'मास', amanta: 'अमान्त', purnimanta: 'पूर्णिमान्त',
      selectProfileHint: '10 शास्त्रीय मुहूर्त विकल्पों में से किसी एक का चयन करें।',
      yajamanaReadiness: 'यजमान पात्रता विवरण',
      continueDates: 'तिथि अन्वेषक पर आगे बढ़ें →',
      scanDates: 'तिथियाँ खोजें', startDate: 'आरम्भ तिथि', endDate: 'अन्तिम तिथि',
      colDateVara: 'तिथि / वार', colMasaAyana: 'मास / अयन', colTithi: 'तिथि', colNakshatra: 'नक्षत्र', colYogaKarana: 'योग / करण', colTaraChandra: 'ताराबल / चन्द्रबल', colStatus: 'स्थिति',
      scanned: 'जाँचे गए', passed: 'उत्तीर्ण', vara: 'वार', shoonya: 'शून्य', combust: 'अस्त', dosha: 'दोष', vishti: 'विष्टि',
      strictPanchaka: 'कठोर पञ्चक रहित (सभी 5 बन्द)', contextualExceptions: 'प्रसंगानुसार छूट', scan5Gates: '5 द्वार जाँचें',
      selectedMuhurthas: 'चयनित मुहूर्त', reviewPatrika: 'पत्रिका देखें →', downloadMuhurthaPdf: 'मुहूर्त पत्रिका डाउनलोड (PDF)',
      hpStages: ['1. विवरण', '2. पूर्वावलोकन', '3. डाउनलोड'],
      hpHeading: 'एकपृष्ठ जन्मपत्रिका (कुण्डली)',
      hpIntro: 'पारम्परिक एक-पृष्ठ A4 जन्मपत्रिका बनाने के लिए परिवार, गोत्र और जन्म विवरण दर्ज करें।',
      hpFullName: 'पूरा / बालक का नाम', hpGotra: 'गोत्र', hpFather: 'पिता का नाम', hpMother: 'माता का नाम',
      hpGender: 'लिंग', hpBirthDate: 'जन्म तिथि', hpBirthTime: 'जन्म समय',
      hpBirthPlace: 'जन्म स्थान (विश्व का कोई भी शहर/गाँव खोजें)',
      hpManualFallback: 'अक्षांश/देशान्तर स्वयं दर्ज करें (ऑफ़लाइन)',
      hpAstroName: 'ज्योतिषी का नाम (वैकल्पिक · सुरक्षित)', hpAstroContact: 'सम्पर्क विवरण (फ़ोन / WhatsApp / पता)',
      hpPreviewBtn: 'पत्रिका पूर्वावलोकन →', hpPreviewHeading: 'जन्मपत्रिका पूर्वावलोकन',
      hpParchment: 'पर्चमेन्ट (#FAF6EE)', hpWhite: 'श्वेत पृष्ठ (प्रिन्ट)',
      hpEditBtn: '← विवरण सुधारें', hpDownloadBtn: 'PDF डाउनलोड',
      hpReadyTitle: 'जन्मपत्रिका सहेजने हेतु तैयार है', hpReprint: 'पुनः प्रिन्ट / PDF सहेजें',
      hpBackPreview: 'पूर्वावलोकन पर वापस', hpCreateNew: 'नई जन्मपत्रिका बनाएँ',
      hpPadaLabel: 'पाद', locTitle: 'स्थान और समय क्षेत्र', cancel: 'रद्द करें', applyLocation: 'स्थान लागू करें',
      statusAuspicious: 'शुभ', statusModerate: 'मध्यम', statusAvoid: 'वर्जित',
      tier2Prefix: 'स्तर 2', shieldGuru: 'सुरक्षित: केन्द्र/त्रिकोण में गुरु (लक्ष दोष हर)', shieldSurya: 'सुरक्षित: एकादश भाव में सूर्य'
    },
    te: {
      brand: 'అరుణోదయ దర్పణం',
      subtitle: 'సంపూర్ణ ముహూర్త యంత్రం · వైదిక · KP · D60',
      modeMuhurtha: 'ముహూర్త సూట్',
      modeHoroscope: 'ఒక పేజీ జాతకం',
      steps: ['1. ఎంపిక', '2. తేదీలు', '3. లగ్నం', '4. పత్రిక'],
      patrikaTitle: 'శుభ ముహూర్త పత్రిక',
      selectedTitle: 'ఎంచుకున్న శుభ ముహూర్తాలు',
      step1Title: 'దశ 1 · ముహూర్త ఎంపిక మరియు యజమాని వివరాలు',
      step2Title: 'దశ 2 · శుభ తేదీల శోధన',
      step3Title: 'దశ 3 · ఖచ్చితమైన లగ్న మరియు పంచక రహిత శోధన',
      step4Title: 'దశ 4 · స్వస్తిశ్రీ ముహూర్త పత్రిక',
      ayanLabel: 'అయనాంశ', masaLabel: 'మాసం', amanta: 'అమాంతం', purnimanta: 'పూర్ణిమాంతం',
      selectProfileHint: '10 శాస్త్రీయ ముహూర్త విభాగాలలో ఒకదానిని ఎంచుకోండి.',
      yajamanaReadiness: 'యజమాని అర్హత వివరాలు',
      continueDates: 'తేదీల శోధనకు కొనసాగండి →',
      scanDates: 'తేదీలను శోధించండి', startDate: 'ప్రారంభ తేదీ', endDate: 'ముగింపు తేదీ',
      colDateVara: 'తేదీ / వారం', colMasaAyana: 'మాసం / అయనం', colTithi: 'తిథి', colNakshatra: 'నక్షత్రం', colYogaKarana: 'యోగం / కరణం', colTaraChandra: 'తారాబలం / చంద్రబలం', colStatus: 'స్థితి',
      scanned: 'పరిశీలించినవి', passed: 'అర్హమైనవి', vara: 'వారం', shoonya: 'శూన్యం', combust: 'అస్తమయం', dosha: 'దోషం', vishti: 'విష్టి',
      strictPanchaka: 'కఠిన పంచక రహితం (5 నిషేధం)', contextualExceptions: 'సందర్భోచిత మినహాయింపు', scan5Gates: '5 దశలు శోధించండి',
      selectedMuhurthas: 'ఎంచుకున్న ముహూర్తాలు', reviewPatrika: 'పత్రిక చూడండి →', downloadMuhurthaPdf: 'ముహూర్త పత్రిక డౌన్‌లోడ్ (PDF)',
      hpStages: ['1. వివరాలు', '2. ముందస్తు వీక్షణ', '3. డౌన్‌లోడ్'],
      hpHeading: 'ఒక పేజీ జాతకం (జన్మ పత్రిక)',
      hpIntro: 'సాంప్రదాయ ఒక పేజీ A4 జన్మ పత్రిక కోసం కుటుంబం, గోత్రం మరియు జనన వివరాలను నమోదు చేయండి.',
      hpFullName: 'పూర్తి / శిశువు పేరు', hpGotra: 'గోత్రం', hpFather: 'తండ్రి పేరు', hpMother: 'తల్లి పేరు',
      hpGender: 'లింగం', hpBirthDate: 'పుట్టిన తేదీ', hpBirthTime: 'పుట్టిన సమయం',
      hpBirthPlace: 'జన్మ స్థలం (ప్రపంచంలోని ఏ నగరం/గ్రామమైనా వెతకండి)',
      hpManualFallback: 'అక్షాంశం/రేఖాంశం మాన్యువల్‌గా నమోదు చేయండి (ఆఫ్‌లైన్)',
      hpAstroName: 'జ్యోతిష్కుల పేరు (ఐచ్ఛికం · సేవ్ చేయబడుతుంది)', hpAstroContact: 'సంప్రదింపు వివరాలు (ఫోన్ / WhatsApp / చిరునామా)',
      hpPreviewBtn: 'జాతకం ప్రివ్యూ →', hpPreviewHeading: 'జాతకం ప్రివ్యూ',
      hpParchment: 'పార్చ్‌మెంట్ (#FAF6EE)', hpWhite: 'తెల్ల కాగితం (ప్రింట్)',
      hpEditBtn: '← వివరాలు సవరించండి', hpDownloadBtn: 'PDF డౌన్‌లోడ్',
      hpReadyTitle: 'జాతకం సేవ్ చేయడానికి సిద్ధంగా ఉంది', hpReprint: 'మళ్ళీ ప్రింట్ / PDF సేవ్ చేయండి',
      hpBackPreview: 'ప్రివ్యూకు తిరిగి వెళ్ళండి', hpCreateNew: 'కొత్త జాతకం రూపొందించండి',
      hpPadaLabel: 'పాదం', locTitle: 'స్థలం మరియు సమయ మండలి', cancel: 'రద్దు చేయండి', applyLocation: 'స్థలం వర్తింపజేయండి',
      statusAuspicious: 'శుభం', statusModerate: 'మధ్యమం', statusAvoid: 'వర్జ్యం',
      tier2Prefix: 'స్థాయి 2', shieldGuru: 'రక్షణ: కేంద్ర/కోణంలో గురువు (లక్ష దోష హర)', shieldSurya: 'రక్షణ: 11వ భావంలో సూర్యుడు'
    },
    ta: {
      brand: 'அருணோதய தர்ப்பணம்',
      subtitle: 'முழுமையான முகூர்த்த எஞ்சின் · வைதிகம் · KP · D60',
      modeMuhurtha: 'முகூர்த்த தொகுப்பு',
      modeHoroscope: 'ஒரு பக்க ஜாதகம்',
      steps: ['1. தேர்வு', '2. தேதிகள்', '3. லக்னம்', '4. பத்திரிகை'],
      patrikaTitle: 'சுப முகூர்த்த பத்திரிகை',
      selectedTitle: 'தேர்ந்தெடுக்கப்பட்ட சுப முகூர்த்தங்கள்',
      step1Title: 'நிலை 1 · முகூர்த்த தேர்வு மற்றும் யஜமானர் விவரம்',
      step2Title: 'நிலை 2 · சுப தேதி தேடுபொறி',
      step3Title: 'நிலை 3 · துல்லிய லக்னம் மற்றும் பஞ்சக ரஹித தேடல்',
      step4Title: 'நிலை 4 · ஸ்வஸ்திஸ்ரீ முகூர்த்த பத்திரிகை',
      ayanLabel: 'அயனாம்சம்', masaLabel: 'மாதம்', amanta: 'அமாந்தம்', purnimanta: 'பூர்ணிமாந்தம்',
      selectProfileHint: '10 சாஸ்திரீய முகூர்த்த வகைகளில் ஒன்றைத் தேர்ந்தெடுக்கவும்.',
      yajamanaReadiness: 'யஜமானர் தகுதி விவரம்',
      continueDates: 'தேதி தேடுபொறிக்குச் செல்லவும் →',
      scanDates: 'தேதிகளைத் தேடு', startDate: 'தொடக்க தேதி', endDate: 'முடிவு தேதி',
      colDateVara: 'தேதி / கிழமை', colMasaAyana: 'மாதம் / அயனம்', colTithi: 'திதி', colNakshatra: 'நட்சத்திரம்', colYogaKarana: 'யோகம் / கரணம்', colTaraChandra: 'தாராபலம் / சந்திரபலம்', colStatus: 'நிலை',
      scanned: 'ஆய்வு செய்தவை', passed: 'தேர்வானவை', vara: 'கிழமை', shoonya: 'சூன்யம்', combust: 'அஸ்தமனம்', dosha: 'தோஷம்', vishti: 'பத்திரை',
      strictPanchaka: 'கடுமையான பஞ்சக ரஹிதம் (5 தடை)', contextualExceptions: 'சூழல் விதிவிலக்குகள்', scan5Gates: '5 நிலைகளைத் தேடு',
      selectedMuhurthas: 'தேர்ந்தெடுத்த முகூர்த்தங்கள்', reviewPatrika: 'பத்திரிகை பார்வை →', downloadMuhurthaPdf: 'முகூர்த்த பத்திரிகை பதிவிறக்கம் (PDF)',
      hpStages: ['1. விவரங்கள்', '2. முன்னோட்டம்', '3. பதிவிறக்கம்'],
      hpHeading: 'ஒரு பக்க ஜாதகம் (ஜன்ம பத்திரிகை)',
      hpIntro: 'பாரம்பரிய ஒரு பக்க A4 ஜன்ம பத்திரிகை உருவாக்க குடும்பம், கோத்திரம் மற்றும் பிறப்பு விவரங்களை உள்ளிடவும்.',
      hpFullName: 'முழுப் பெயர் / குழந்தையின் பெயர்', hpGotra: 'கோத்திரம்', hpFather: 'தந்தையின் பெயர்', hpMother: 'தாயின் பெயர்',
      hpGender: 'பாலினம்', hpBirthDate: 'பிறந்த தேதி', hpBirthTime: 'பிறந்த நேரம்',
      hpBirthPlace: 'பிறந்த இடம் (உலகின் எந்த ஊரையும் தேடவும்)',
      hpManualFallback: 'அட்சரேகை/தீர்க்கரேகை கைமுறையாக உள்ளிடவும் (ஆஃப்லைன்)',
      hpAstroName: 'ஜோதிடர் பெயர் (விருப்பமானது · சேமிக்கப்படும்)', hpAstroContact: 'தொடர்பு விவரம் (தொலைபேசி / WhatsApp / முகவரி)',
      hpPreviewBtn: 'ஜாதக முன்னோட்டம் →', hpPreviewHeading: 'ஜாதக முன்னோட்டம்',
      hpParchment: 'பழைய காகிதம் (#FAF6EE)', hpWhite: 'வெள்ளை தாள் (அச்சு)',
      hpEditBtn: '← விவரம் திருத்து', hpDownloadBtn: 'PDF பதிவிறக்கம்',
      hpReadyTitle: 'ஜாதகம் சேமிக்கத் தயாராக உள்ளது', hpReprint: 'மீண்டும் அச்சிடு / PDF சேமி',
      hpBackPreview: 'முன்னோட்டத்திற்குத் திரும்பு', hpCreateNew: 'புதிய ஜாதகம் உருவாக்கு',
      hpPadaLabel: 'பாதம்', locTitle: 'இடம் மற்றும் நேர மண்டலம்', cancel: 'ரத்து செய்', applyLocation: 'இடத்தைப் பயன்படுத்து',
      statusAuspicious: 'சுபம்', statusModerate: 'நடுத்தரம்', statusAvoid: 'தவிர்க்கவும்',
      tier2Prefix: 'நிலை 2', shieldGuru: 'பாதுகாப்பு: கேந்திரம்/கோணத்தில் குரு (லட்ச தோஷ ஹர)', shieldSurya: 'பாதுகாப்பு: 11-ஆம் இடத்தில் சூரியன்'
    },
    sa: {
      brand: 'अरुणोदय दर्पण',
      subtitle: 'सम्पूर्ण मुहूर्त यन्त्रम् · वैदिक · KP · D60',
      modeMuhurtha: 'मुहूर्त सूट',
      modeHoroscope: 'एकपृष्ठ जन्मपत्रिका',
      steps: ['1. चयनम्', '2. तिथयः', '3. लग्नम्', '4. पत्रिका'],
      patrikaTitle: 'शुभ मुहूर्त पत्रिका',
      selectedTitle: 'चयनित शुभ मुहूर्ताः',
      step1Title: 'चरणम् 1 · मुहूर्त चयनम् यजमान मूल्याङ्कनम् च',
      step2Title: 'चरणम् 2 · व्यक्तिगत तिथि अन्वेषकः',
      step3Title: 'चरणम् 3 · सूक्ष्म लग्न पञ्चक-रहित अन्वेषकः',
      step4Title: 'चरणम् 4 · स्वस्तिश्री मुहूर्त पत्रिका',
      ayanLabel: 'अयनांशः', masaLabel: 'मासः', amanta: 'अमान्तः', purnimanta: 'पूर्णिमान्तः',
      selectProfileHint: '10 शास्त्रीय मुहूर्त विकल्पेषु एकं चिनुत।',
      yajamanaReadiness: 'यजमान पात्रता विवरणम्',
      continueDates: 'तिथि अन्वेषकं प्रति गच्छतु →',
      scanDates: 'तिथीः अन्वेषयतु', startDate: 'आरम्भ तिथिः', endDate: 'अन्तिम तिथिः',
      colDateVara: 'तिथिः / वारः', colMasaAyana: 'मासः / अयनम्', colTithi: 'तिथिः', colNakshatra: 'नक्षत्रम्', colYogaKarana: 'योगः / करणम्', colTaraChandra: 'ताराबलम् / चन्द्रबलम्', colStatus: 'स्थितिः',
      scanned: 'परीक्षिताः', passed: 'उत्तीर्णाः', vara: 'वारः', shoonya: 'शून्यम्', combust: 'अस्तः', dosha: 'दोषः', vishti: 'विष्टिः',
      strictPanchaka: 'कठोर पञ्चकरहितम्', contextualExceptions: 'प्रसङ्गानुसारेण', scan5Gates: '5 द्वाराणि परीक्षतु',
      selectedMuhurthas: 'चयनित मुहूर्ताः', reviewPatrika: 'पत्रिकां पश्यतु →', downloadMuhurthaPdf: 'मुहूर्त पत्रिका PDF',
      hpStages: ['1. विवरणम्', '2. पूर्वावलोकनम्', '3. अवतरणम्'],
      hpHeading: 'एकपृष्ठ जन्मपत्रिका',
      hpIntro: 'पारम्परिक A4 जन्मपत्रिकायै कुल-गोत्र-जन्मविवरणानि प्रविशन्तु।',
      hpFullName: 'पूर्णम् / शिशोः नाम', hpGotra: 'गोत्रम्', hpFather: 'पितुः नाम', hpMother: 'मातुः नाम',
      hpGender: 'लिङ्गम्', hpBirthDate: 'जन्म तिथिः', hpBirthTime: 'जन्म समयः',
      hpBirthPlace: 'जन्म स्थानम्',
      hpManualFallback: 'अक्षांश/देशान्तरं स्वयम् लिखतु',
      hpAstroName: 'दैवज्ञस्य नाम (ऐच्छिकम्)', hpAstroContact: 'सम्पर्क विवरणम्',
      hpPreviewBtn: 'पूर्वावलोकनम् →', hpPreviewHeading: 'जन्मपत्रिका पूर्वावलोकनम्',
      hpParchment: 'पुरातनपत्रम् (#FAF6EE)', hpWhite: 'श्वेतपत्रम् (मुद्रणम्)',
      hpEditBtn: '← विवरणं संशोधयतु', hpDownloadBtn: 'PDF अवतरणम्',
      hpReadyTitle: 'जन्मपत्रिका रक्षणाय सज्जा', hpReprint: 'पुनः मुद्रयतु / PDF',
      hpBackPreview: 'पूर्वावलोकनं प्रति', hpCreateNew: 'नूतनपत्रिका निर्माणम्',
      hpPadaLabel: 'पादः', locTitle: 'स्थानं समयक्षेत्रं च', cancel: 'निरस्यतु', applyLocation: 'स्थानं योजयतु',
      statusAuspicious: 'शुभम्', statusModerate: 'मध्यमम्', statusAvoid: 'वर्ज्यम्',
      tier2Prefix: 'स्तरः 2', shieldGuru: 'रक्षितम्: केन्द्रकोणे गुरुः (लक्षदोषहरः)', shieldSurya: 'रक्षितम्: एकादशे सूर्यः'
    }
  };

  function normLang(lang) {
    return UI[lang] ? lang : 'en';
  }

  function translateShield(raw, lang) {
    const l = normLang(lang);
    const t = UI[l];
    const s = String(raw || '');
    if (/Guru in Kendra\/Kona/i.test(s) || /Laksha Dosha Hara/i.test(s)) return t.shieldGuru;
    if (/Surya in 11/i.test(s)) return t.shieldSurya;
    return s;
  }

  function statusLabel(status, lang) {
    const t = UI[normLang(lang)];
    if (status === 'AUSPICIOUS') return t.statusAuspicious;
    if (status === 'MODERATE') return t.statusModerate;
    return t.statusAvoid;
  }

  function dashaUnitStr(y, m, d, lang) {
    switch (normLang(lang)) {
      case 'kn': return `${y} ವ. ${m} ಮಾ. ${d} ದಿ.`;
      case 'hi': return `${y} व. ${m} मा. ${d} दि.`;
      case 'te': return `${y} సం. ${m} మా. ${d} రో.`;
      case 'ta': return `${y} வ. ${m} மா. ${d} நா.`;
      case 'sa': return `${y} व. ${m} मा. ${d} दि.`;
      default: return `${y}y ${m}m ${d}d`;
    }
  }

  function jpLabels(lang) {
    switch (normLang(lang)) {
      case 'hi': return {
        topShree: '॥ श्रीः ॥',
        title: 'जन्म पत्रिका',
        shloka: 'जननी जन्म सौख्यानां वर्धनी कुलसम्पदाम् । पदवी पूर्व पुण्यानां लिख्यते जन्म पत्रिका ॥',
        lblName: 'जन्म नाम :', lblNak: 'जन्म नक्षत्र :', lblPlace: 'जन्म स्थान :', lblDob: 'जन्म दिनांक :',
        tableTitle: 'तत्काल ग्रह सम्पत्',
        rowNak: 'नक्षत्र', rowPada: 'पाद', rowGraha: 'ग्रह',
        rashiChart: 'राशि कुण्डली', navamshaChart: 'नवांश कुण्डली',
        closing: '॥ श्रीरस्तु ॥',
        brandFooter: 'अरुणोदय दर्पण · वैदिक मिलान एवं मुहूर्त सूट'
      };
      case 'te': return {
        topShree: '॥ శ్రీః ॥',
        title: 'జన్మ పత్రిక',
        shloka: 'జననీ జన్మ సౌఖ్యానాం వర్ధనీ కులసంపదామ్ । పదవీ పూర్వ పుణ్యానాం లిఖ్యతే జన్మ పత్రికా ॥',
        lblName: 'జన్మ నామం :', lblNak: 'జన్మ నక్షత్రం :', lblPlace: 'జన్మ స్థలం :', lblDob: 'జన్మ తేదీ :',
        tableTitle: 'తత్కాల గ్రహ సంపత్తిః',
        rowNak: 'నక్షత్రం', rowPada: 'పాదం', rowGraha: 'గ్రహం',
        rashiChart: 'రాశి కుండలి', navamshaChart: 'నవాంశ కుండలి',
        closing: '॥ శ్రీరస్తు ॥',
        brandFooter: 'అరుణోదయ దర్పణం · వైదిక మ్యాచ్‌మేకింగ్ & ముహూర్త సూట్'
      };
      case 'ta': return {
        topShree: '॥ ஸ்ரீ: ॥',
        title: 'ஜன்ம பத்திரிகை',
        shloka: 'ஜனனீ ஜன்ம சௌக்யானாம் வர்தனீ குலஸம்பதாம் । பதவீ பூர்வ புண்யானாம் லிக்யதே ஜன்ம பத்ரிகா ॥',
        lblName: 'பெயர் :', lblNak: 'ஜன்ம நட்சத்திரம் :', lblPlace: 'பிறந்த இடம் :', lblDob: 'பிறந்த தேதி :',
        tableTitle: 'தற்கால கிரக நிலை',
        rowNak: 'நட்சத்திரம்', rowPada: 'பாதம்', rowGraha: 'கிரகம்',
        rashiChart: 'ராசி சக்கரம்', navamshaChart: 'நவாம்ச சக்கரம்',
        closing: '॥ ஸ்ரீரஸ்து ॥',
        brandFooter: 'அருணோதய தர்ப்பணம் · வைதிக பொருத்தம் மற்றும் முகூர்த்த தொகுப்பு'
      };
      case 'sa': return {
        topShree: '॥ श्रीः ॥',
        title: 'जन्म पत्रिका',
        shloka: 'जननी जन्म सौख्यानां वर्धनी कुलसम्पदाम् । पदवी पूर्व पुण्यानां लिख्यते जन्म पत्रिका ॥',
        lblName: 'जन्म नाम :', lblNak: 'जन्म नक्षत्रम् :', lblPlace: 'जन्म स्थानम् :', lblDob: 'जन्म तिथिः :',
        tableTitle: 'तत्काल ग्रह सम्पत्तिः',
        rowNak: 'नक्षत्रम्', rowPada: 'पादः', rowGraha: 'ग्रहः',
        rashiChart: 'राशि कुण्डली', navamshaChart: 'अंश कुण्डली',
        closing: '॥ श्रीरस्तु ॥',
        brandFooter: 'अरुणोदय दर्पण · वैदिक मुहूर्त यन्त्रम्'
      };
      case 'en': return {
        topShree: '|| Shree ||',
        title: 'Janma Patrika',
        shloka: 'Janani Janma Saukhyanam Vardhani Kulasampadam | Padavi Purva Punyanam Likhyate Janma Patrika ||',
        lblName: 'Name :', lblNak: 'Nakshatra :', lblPlace: 'Birth Place :', lblDob: 'Date & Time :',
        tableTitle: 'Planetary Positions (Tatkaala Graha Sampatti)',
        rowNak: 'Nakshatra', rowPada: 'Pada', rowGraha: 'Planet',
        rashiChart: 'Rashi Chart', navamshaChart: 'Navamsha Chart',
        closing: '|| Shreerastu ||',
        brandFooter: 'Arunodaya Darpana · Vedic Matchmaking & Muhurtha Suite'
      };
      default: return {
        topShree: '॥ ಶ್ರೀಃ ॥',
        title: 'ಜನ್ಮ ಪತ್ರಿಕಾ',
        shloka: 'ಜನನೀ ಜನ್ಮ ಸೌಖ್ಯಾನಾಂ ವರ್ಧನೀ ಕುಲಸಂಪದಾಂ । ಪದವೀ ಪೂರ್ವ ಪುಣ್ಯಾನಾಂ ಲಿಖ್ಯತೇ ಜನ್ಮ ಪತ್ರಿಕಾ ॥',
        lblName: 'ಜನ್ಮ ನಾಮ :', lblNak: 'ಜನ್ಮ ನಕ್ಷತ್ರ :', lblPlace: 'ಜನ್ಮ ಸ್ಥಳ :', lblDob: 'ಜನನ ತಾ. :',
        tableTitle: 'ತತ್ಕಾಲ ಗ್ರಹ ಸಂಪತ್ತಿಃ',
        rowNak: 'ನಕ್ಷತ್ರ', rowPada: 'ಪಾದ', rowGraha: 'ಗ್ರಹ',
        rashiChart: 'ರಾಶಿ ಕುಂಡಲಿ', navamshaChart: 'ಅಂಶ ಕುಂಡಲಿ',
        closing: '॥ ಶ್ರೀರಸ್ತು ॥',
        brandFooter: 'Arunodaya Darpana · Vedic Matchmaking & Muhurtha Suite'
      };
    }
  }

  /**
   * Builds the localized traditional Janma Patrika birth paragraph HTML using the exact
   * [Value] [Label] Shadvarga sequence starting from Hora onwards after Lagna.
   */
  function buildParagraphHtml(data, v, lang) {
    const l = normLang(lang);
    const L = data.localized || {};
    const gotraPart = (text) => data.gotra ? ` ${v(data.gotra)} ${text}` : '';
    const sv = {
      lagna: L.lagna || data.lagnaKn,
      hora: L.hora || data.horaKn,
      drekkana: L.drekkana || data.drekkanaKn,
      navamsha: L.navamsha || data.navamshaKn,
      dwadashamsha: L.dwadashamsha || data.dwadashamshaKn,
      trimshamsha: L.trimshamsha || data.trimshamshaKn,
      samvatsara: L.samvatsara || data.samvatsaraKn,
      ayanaShort: L.ayanaShort || data.ayanaDisplayKn,
      ritu: L.ritu || data.rituKn,
      masa: L.masa || data.masaKn,
      paksha: L.paksha || data.pakshaKn,
      tithi: L.tithi || data.tithiKn,
      vasara: L.vasara || data.vasaraKn,
      janmaNak: L.janmaNakshatra || data.janmaNakshatraKn,
      janmaRashi: L.janmaRashi || data.janmaRashiKn,
      childText: L.childGenderAndName || data.childGenderAndNameKn
    };

    if (l === 'hi') {
      return `स्वस्तिश्री विजयाभ्युदय शालिवाहन शकाब्दाः ${v(data.shakaYear)} श्री ${v(sv.samvatsara)} नाम संवत्सर ${v(sv.ayanaShort)} ${v(sv.ritu)} ऋतौ ${v(sv.masa)} मासे ${v(sv.paksha)} पक्षे ${v(sv.tithi)} तिथौ ${v(sv.vasara)} वासरे घटिकाः ${v(data.tithiEndGv.ghatiStr)} विघटिकाः ${v(data.tithiEndGv.vighatiStr)} नक्षत्र घटिकाः ${v(data.nakEndGv.ghatiStr)} विघटिकाः ${v(data.nakEndGv.vighatiStr)} योग घटिकाः ${v(data.yogaEndGv.ghatiStr)} विघटिकाः ${v(data.yogaEndGv.vighatiStr)} करण घटिकाः ${v(data.karanaEndGv.ghatiStr)} विघटिकाः ${v(data.karanaEndGv.vighatiStr)} अहः प्रमाण घटिकाः ${v(data.ahahPramanaGv.formatted)} भुक्त घटिकाः ${v(data.bhuktaGv.formatted)} इस शुभ दिवस सूर्योदयादि जन्म काल घटिकाः ${v(data.birthFromSunriseGv.ghatiStr)} विघटिकाः ${v(data.birthFromSunriseGv.vighatiStr)} लग्ने ${v(sv.lagna)} ${v(sv.hora)} होरायां ${v(sv.drekkana)} द्रेक्काणे ${v(sv.navamsha)} नवांशे ${v(sv.dwadashamsha)} द्वादशांशे ${v(sv.trimshamsha)} त्रिंशांशे ${v(sv.janmaNak)} नक्षत्रे ${v(data.janmaPada)} चरणे ${v(sv.janmaRashi)} राशौ श्री ${v(data.fatherName)}${gotraPart('गोत्र')} धर्मपत्नी श्रीमती ${v(data.motherName)} के गर्भ से ${v(sv.childText)} का शुभ जन्म हुआ।`;
    }
    if (l === 'te') {
      return `స్వస్తిశ్రీ విజయాభ్యుదయ శాలివాహన శకాబ్దాః ${v(data.shakaYear)} శ్రీ ${v(sv.samvatsara)} నామ సంవత్సర ${v(sv.ayanaShort)} ${v(sv.ritu)} ఋతౌ ${v(sv.masa)} మాసే ${v(sv.paksha)} పక్షే ${v(sv.tithi)} తిథౌ ${v(sv.vasara)} వాసరే ఘటికాః ${v(data.tithiEndGv.ghatiStr)} విఘటికాః ${v(data.tithiEndGv.vighatiStr)} నక్షత్ర ఘటికాః ${v(data.nakEndGv.ghatiStr)} విఘటికాః ${v(data.nakEndGv.vighatiStr)} యోగ ఘటికాః ${v(data.yogaEndGv.ghatiStr)} విఘటికాః ${v(data.yogaEndGv.vighatiStr)} కరణ ఘటికాః ${v(data.karanaEndGv.ghatiStr)} విఘటికాః ${v(data.karanaEndGv.vighatiStr)} అహః ప్రమాణ ఘటికాః ${v(data.ahahPramanaGv.formatted)} భుక్త ఘటికాః ${v(data.bhuktaGv.formatted)} ఈ శుభ దిన సూర్యోదయాది జనన కాల ఘటికాః ${v(data.birthFromSunriseGv.ghatiStr)} విఘటికాః ${v(data.birthFromSunriseGv.vighatiStr)} లగ్నే ${v(sv.lagna)} ${v(sv.hora)} హోరాయాం ${v(sv.drekkana)} ద్రేక్కాణే ${v(sv.navamsha)} నవాంశే ${v(sv.dwadashamsha)} ద్వాదశాంశే ${v(sv.trimshamsha)} త్రింశాంశే ${v(sv.janmaNak)} నక్షత్రే ${v(data.janmaPada)} చరణే ${v(sv.janmaRashi)} రాశౌ శ్రీ ${v(data.fatherName)}${gotraPart('గోత్రం')} ధర్మపత్ని శ్రీమతి ${v(data.motherName)} గర్భసుధాంబుధియందు ${v(sv.childText)} జననం.`;
    }
    if (l === 'ta') {
      return `ஸ்வஸ்திஸ்ரீ விஜயாப்யுதய சாலிவாஹன சகாப்தம் ${v(data.shakaYear)} ஸ்ரீ ${v(sv.samvatsara)} நாம சம்வத்ஸரம் ${v(sv.ayanaShort)} ${v(sv.ritu)} ருது ${v(sv.masa)} மாதம் ${v(sv.paksha)} பக்ஷம் ${v(sv.tithi)} திதி ${v(sv.vasara)} கிழமை கடிகை ${v(data.tithiEndGv.ghatiStr)} விகடிகை ${v(data.tithiEndGv.vighatiStr)} நட்சத்திர கடிகை ${v(data.nakEndGv.ghatiStr)} விகடிகை ${v(data.nakEndGv.vighatiStr)} யோக கடிகை ${v(data.yogaEndGv.ghatiStr)} விகடிகை ${v(data.yogaEndGv.vighatiStr)} கரண கடிகை ${v(data.karanaEndGv.ghatiStr)} விகடிகை ${v(data.karanaEndGv.vighatiStr)} அஹப் பிரமாணம் ${v(data.ahahPramanaGv.formatted)} புக்த கடிகை ${v(data.bhuktaGv.formatted)} இந்த சுப தினம் சூரியோதயம் முதல் ஜன்ம கால கடிகை ${v(data.birthFromSunriseGv.ghatiStr)} விகடிகை ${v(data.birthFromSunriseGv.vighatiStr)} லக்னம் ${v(sv.lagna)} ${v(sv.hora)} ஹோரையில் ${v(sv.drekkana)} த்ரேக்காணத்தில் ${v(sv.navamsha)} நவாம்சத்தில் ${v(sv.dwadashamsha)} த்வாதசாம்சத்தில் ${v(sv.trimshamsha)} த்ரிம்சாம்சத்தில் ${v(sv.janmaNak)} நட்சத்திரம் ${v(data.janmaPada)} பாதம் ${v(sv.janmaRashi)} ராசியில் ஸ்ரீ ${v(data.fatherName)}${gotraPart('கோத்திரம்')} தர்மபத்தினி ஸ்ரீமதி ${v(data.motherName)} தம்பதியருக்கு ${v(sv.childText)} திருஅவதாரம்.`;
    }
    if (l === 'sa') {
      return `स्वस्तिश्री विजयाभ्युदय शालिवाहन शकाब्दाः ${v(data.shakaYear)} श्री ${v(sv.samvatsara)} नाम संवत्सरे ${v(sv.ayanaShort)} ${v(sv.ritu)} ऋतौ ${v(sv.masa)} मासे ${v(sv.paksha)} पक्षे ${v(sv.tithi)} तिथौ ${v(sv.vasara)} वासरे घटिकाः ${v(data.tithiEndGv.ghatiStr)} विघटिकाः ${v(data.tithiEndGv.vighatiStr)} नक्षत्र घटिकाः ${v(data.nakEndGv.ghatiStr)} विघटिकाः ${v(data.nakEndGv.vighatiStr)} योग घटिकाः ${v(data.yogaEndGv.ghatiStr)} विघटिकाः ${v(data.yogaEndGv.vighatiStr)} करण घटिकाः ${v(data.karanaEndGv.ghatiStr)} विघटिकाः ${v(data.karanaEndGv.vighatiStr)} अहः प्रमाण घटिकाः ${v(data.ahahPramanaGv.formatted)} भुक्त घटिकाः ${v(data.bhuktaGv.formatted)} अस्मिन् शुभदिने सूर्योदयादि जन्मकाल घटिकाः ${v(data.birthFromSunriseGv.ghatiStr)} विघटिकाः ${v(data.birthFromSunriseGv.vighatiStr)} लग्ने ${v(sv.lagna)} ${v(sv.hora)} होरायां ${v(sv.drekkana)} द्रेक्काणे ${v(sv.navamsha)} नवांशे ${v(sv.dwadashamsha)} द्वादशांशे ${v(sv.trimshamsha)} त्रिंशांशे ${v(sv.janmaNak)} नक्षत्रे ${v(data.janmaPada)} चरणे ${v(sv.janmaRashi)} राशौ श्री ${v(data.fatherName)}${gotraPart('गोत्रस्य')} धर्मपत्नी श्रीमती ${v(data.motherName)} गर्भसुधाम्बुधौ ${v(sv.childText)} जननम्।`;
    }
    if (l === 'en') {
      return `Swastishree Shalivahana Shaka ${v(data.shakaYear)}, ${v(sv.samvatsara)} Samvatsara, ${v(sv.ayanaShort)}, ${v(sv.ritu)} Ritu, ${v(sv.masa)} Masa, ${v(sv.paksha)} Paksha, ${v(sv.tithi)} Tithi, ${v(sv.vasara)} Vasara (Ghati ${v(data.tithiEndGv.ghatiStr)} Vighati ${v(data.tithiEndGv.vighatiStr)}), Nakshatra Ghati ${v(data.nakEndGv.ghatiStr)} Vighati ${v(data.nakEndGv.vighatiStr)}, Yoga Ghati ${v(data.yogaEndGv.ghatiStr)} Vighati ${v(data.yogaEndGv.vighatiStr)}, Karana Ghati ${v(data.karanaEndGv.ghatiStr)} Vighati ${v(data.karanaEndGv.vighatiStr)}, Day Span ${v(data.ahahPramanaGv.formatted)}, Elapsed ${v(data.bhuktaGv.formatted)}, Birth Time from Sunrise Ghati ${v(data.birthFromSunriseGv.ghatiStr)} Vighati ${v(data.birthFromSunriseGv.vighatiStr)}. Lagna ${v(sv.lagna)}, ${v(sv.hora)} Hora, ${v(sv.drekkana)} Drekkana, ${v(sv.navamsha)} Navamsha, ${v(sv.dwadashamsha)} Dwadashamsha, ${v(sv.trimshamsha)} Trimshamsha; ${v(sv.janmaNak)} Nakshatra, Pada ${v(data.janmaPada)}, ${v(sv.janmaRashi)} Rashi. Born to Sri ${v(data.fatherName)}${gotraPart('Gotra')} and Smt. ${v(data.motherName)}: ${v(sv.childText)}.`;
    }
    return `ಸ್ವಸ್ತಿಶ್ರೀ ವಿಜಯಾಭ್ಯುದಯ ಶಾಲಿವಾಹನ ಶಕಾಬ್ದಾಃ ${v(data.shakaYear)} ಶ್ರೀ ${v(data.samvatsaraKn)} ನಾಮ ಸಂವತ್ಸರದ ${v(data.ayanaDisplayKn)} ಯನೇ ${v(data.rituKn)} ಋತೌ ${v(data.masaKn)} ಮಾಸೇ ${v(data.pakshaKn)} ಪಕ್ಷೇ ${v(data.tithiKn)} ತಿಥೌ ${v(data.vasaraKn)} ವಾಸರೇ ಘಟಿಕಾಃ ${v(data.tithiEndGv.ghatiStr)} ವಿಘಟಿಕಾಃ ${v(data.tithiEndGv.vighatiStr)} ನಕ್ಷತ್ರ ಘಟಿಕಾಃ ${v(data.nakEndGv.ghatiStr)} ವಿಘಟಿಕಾಃ ${v(data.nakEndGv.vighatiStr)} ಯೋಗ ಘಟಿಕಾಃ ${v(data.yogaEndGv.ghatiStr)} ವಿಘಟಿಕಾಃ ${v(data.yogaEndGv.vighatiStr)} ಕರಣ ಘಟಿಕಾಃ ${v(data.karanaEndGv.ghatiStr)} ವಿಘಟಿಕಾಃ ${v(data.karanaEndGv.vighatiStr)} ಅಹಃ ಪ್ರಮಾಣ ಘಟಿಕಾಃ ${v(data.ahahPramanaGv.formatted)} ಭುಕ್ತ ಘಟಿಕಾಃ ${v(data.bhuktaGv.formatted)} ಈ ಶುಭ ದಿವಸ ಸೂರ್ಯೋದಯಾದಿ ಜನನ ಕಾಲ ಘಟಿಕಾಃ ${v(data.birthFromSunriseGv.ghatiStr)} ವಿಘಟಿಕಾಃ ${v(data.birthFromSunriseGv.vighatiStr)} ಲಗ್ನೇ ${v(data.lagnaKn)} ${v(data.horaKn)} ಹೋರಾಯಾಂ ${v(data.drekkanaKn)} ದ್ರೇಕ್ಕಾಣೇ ${v(data.navamshaKn)} ನವಾಂಶೇ ${v(data.dwadashamshaKn)} ದ್ವಾದಶಾಂಶೇ ${v(data.trimshamshaKn)} ತ್ರಿಂಶಾಂಶೇ ${v(data.janmaNakshatraKn)} ನಕ್ಷತ್ರೇ ${v(data.janmaPada)} ಚರಣೇ ${v(data.janmaRashiKn)} ರಾಶೌ ಮ॥ ರಾ॥ ಶ್ರೀ ${v(data.fatherName)}${gotraPart('ಗೋತ್ರ')} ಧರ್ಮಪತ್ನಿ ಚಿ॥ ಸೌ॥ ${v(data.motherName)} ಗರ್ಭಸುಧಾಂಬುಧಿಯಲ್ಲಿ ${v(data.childGenderAndNameKn)} ಜನನ.`;
  }

  function buildDashaBlockHtml(data, v, lang) {
    const l = normLang(lang);
    const L = data.localized || {};
    const lord = L.birthMahadashaLord || data.birthMahadashaLordKn;
    const elapsed = (L.elapsedDasha && L.elapsedDasha.formatted) || data.elapsedDashaYmd.formatted;
    const balance = (L.balanceDasha && L.balanceDasha.formatted) || data.balanceDashaYmd.formatted;
    if (l === 'hi') {
      return `<p>जन्म नक्षत्राद्यन्त घटिकाः ${v(data.totalNakGv.formatted)} &nbsp;&nbsp;&nbsp; गत घटिकाः ${v(data.elapsedNakGv.formatted)}</p>
              <p>जन्म काले उडुदशारीत्या ${v(lord)} महादशायां गतवर्षाः ${v(elapsed)} एष्यवर्षाः ${v(balance)}</p>`;
    }
    if (l === 'te') {
      return `<p>జన్మ నక్షత్రాద్యంత ఘటికాః ${v(data.totalNakGv.formatted)} &nbsp;&nbsp;&nbsp; గత ఘటికాః ${v(data.elapsedNakGv.formatted)}</p>
              <p>జనన కాలే ఉడుదశారీత్యా ${v(lord)} మహాదశాయాం గతవర్షాః ${v(elapsed)} ఏష్యవర్షాః ${v(balance)}</p>`;
    }
    if (l === 'ta') {
      return `<p>ஜன்ம நட்சத்திர மொத்த கடிகை ${v(data.totalNakGv.formatted)} &nbsp;&nbsp;&nbsp; சென்ற கடிகை ${v(data.elapsedNakGv.formatted)}</p>
              <p>பிறந்த கால விம்சோத்தரி ${v(lord)} மகாதசையில் சென்றது ${v(elapsed)} இருப்பு ${v(balance)}</p>`;
    }
    if (l === 'sa') {
      return `<p>जन्म नक्षत्राद्यन्त घटिकाः ${v(data.totalNakGv.formatted)} &nbsp;&nbsp;&nbsp; गत घटिकाः ${v(data.elapsedNakGv.formatted)}</p>
              <p>जन्मकाले उडुदशारीत्या ${v(lord)} महादशायां गतवर्षाः ${v(elapsed)} एष्यवर्षाः ${v(balance)}</p>`;
    }
    if (l === 'en') {
      return `<p>Birth Nakshatra Total Ghati: ${v(data.totalNakGv.formatted)} &nbsp;&nbsp;&nbsp; Elapsed Ghati: ${v(data.elapsedNakGv.formatted)}</p>
              <p>Vimshottari ${v(lord)} Mahadasha — Elapsed: ${v(elapsed)} &nbsp;&nbsp;&nbsp; Balance: ${v(balance)}</p>`;
    }
    return `<p>ಜನ್ಮ ನಕ್ಷತ್ರಾದ್ಯಂತ ಘಟಿಕಾಃ ${v(data.totalNakGv.formatted)} &nbsp;&nbsp;&nbsp; ಗತ ಘಟಿಕಾಃ ${v(data.elapsedNakGv.formatted)}</p>
            <p>ಜನನ ಕಾಲೇ ಉದುದಶಾರಿತ್ಯಾ ${v(lord)} ಮಹಾದಶಾಯಾಂ ಗತವರ್ಷಾಃ ${v(elapsed)} ಏಷ್ಯವರ್ಷಾಃ ${v(balance)}</p>`;
  }

  root.ArunodayaJyotishaI18n = {
    LANGS, MARKERS, RASHIS, NAKSHATRAS, TITHIS, VARAS, LAGNA_SYM, PLANETS,
    YOGAS, KARANAS, MASAS, RITUS, AYANAS, PAKSHAS, PROFILES, PANCHAKA, GENDERS, UI,
    normLang,
    t(lang) { return UI[normLang(lang)]; },
    langMeta(lang) { return LANGS.find((x) => x.code === lang) || LANGS[0]; },
    markers(lang) { return MARKERS[normLang(lang)]; },
    rashi(idx0, lang) { return (RASHIS[normLang(lang)] || RASHIS.en)[Math.max(0, Math.min(11, idx0))]; },
    nakshatra(idx0, lang) { return (NAKSHATRAS[normLang(lang)] || NAKSHATRAS.en)[Math.max(0, Math.min(26, idx0))]; },
    tithi(tithiObj, lang) {
      const arr = TITHIS[normLang(lang)] || TITHIS.en;
      if (tithiObj.absoluteNumber === 15) return arr[14];
      if (tithiObj.absoluteNumber === 30) return arr[15];
      return arr[Math.max(0, Math.min(13, tithiObj.pakshaNumber - 1))];
    },
    vara(dow0Sun, lang) { return (VARAS[normLang(lang)] || VARAS.en)[Math.max(0, Math.min(6, dow0Sun))]; },
    planet(id, lang) {
      const row = (PLANETS[normLang(lang)] || PLANETS.en)[id] || [id, id.slice(0, 2), id];
      return { header: row[0], symbol: row[1], full: row[2] };
    },
    lagnaSym(lang) { return LAGNA_SYM[normLang(lang)] || 'La'; },
    yoga(idx0, lang) { return (YOGAS[normLang(lang)] || YOGAS.en)[Math.max(0, Math.min(26, idx0))]; },
    karana(enName, lang) {
      const idx = KARANAS.en.findIndex((k) => enName && enName.toLowerCase().startsWith(k.toLowerCase().split(' ')[0]));
      if (idx < 0) return enName;
      return (KARANAS[normLang(lang)] || KARANAS.en)[idx];
    },
    masa(enName, lang) {
      const idx = MASAS.en.findIndex((m) => enName && enName.toLowerCase().includes(m.toLowerCase()));
      if (idx < 0) return enName;
      return (MASAS[normLang(lang)] || MASAS.en)[idx];
    },
    ritu(enName, lang) {
      const idx = RITUS.en.findIndex((r) => enName && enName.toLowerCase().includes(r.toLowerCase()));
      if (idx < 0) return enName;
      return (RITUS[normLang(lang)] || RITUS.en)[idx];
    },
    ayana(isUttara, shortForm, lang) {
      const a = AYANAS[normLang(lang)] || AYANAS.en;
      if (shortForm) return isUttara ? a.UTTARA_SHORT : a.DAKSHINA_SHORT;
      return isUttara ? a.UTTARA : a.DAKSHINA;
    },
    paksha(isShukla, lang) {
      const p = PAKSHAS[normLang(lang)] || PAKSHAS.en;
      return isShukla ? p.SHUKLA : p.KRISHNA;
    },
    profileName(profileId, lang) {
      const p = PROFILES[profileId];
      if (!p) return profileId;
      return p[normLang(lang)] || p.en;
    },
    panchakaName(key, lang) {
      const p = PANCHAKA[key];
      if (!p) return key;
      return p[normLang(lang)] || p.en;
    },
    gender(genderId, lang) {
      const g = GENDERS[normLang(lang)] || GENDERS.en;
      return g[genderId] || g.UNSPECIFIED;
    },
    statusLabel,
    translateShield,
    dashaUnitStr,
    jpLabels,
    buildParagraphHtml,
    buildDashaBlockHtml
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
