/**
 * Arunodaya Darpana — Extended Full-App i18n & Classical Transliteration Module
 * Covers EN / KN / HI / TE / TA / SA for:
 *  - All 60 Samvatsaras, 9 Tarabalas, Ashtakoota & South Indian Koota names
 *  - Kala names (Rahu, Yamaganda, Gulika, Abhijit, Durmuhurtha, Varjyam, Amrita, Lagna Shesha)
 *  - Classical South Indian Sankalpa templates (Compact & Full Traditional)
 *  - Daily Panchanga, WhatsApp Preview, Horoscope keyboard input errors & Pitru Dosha alerts
 *  - Complete UI strings for header, tabs, modals, Steps 1–4, diagnostics, units & toasts
 */
(function (root) {
  'use strict';

  const SAMVATSARAS = {
    en: [
      'Prabhava', 'Vibhava', 'Shukla', 'Pramoduta', 'Prajotpatti', 'Angirasa',
      'Shrimukha', 'Bhava', 'Yuva', 'Dhatu', 'Ishvara', 'Bahudhanya',
      'Pramathi', 'Vikrama', 'Vrisha', 'Chitrabhanu', 'Svabhanu', 'Tarana',
      'Parthiva', 'Vyaya', 'Sarvajit', 'Sarvadhari', 'Virodhi', 'Vikriti',
      'Khara', 'Nandana', 'Vijaya', 'Jaya', 'Manmatha', 'Durmukhi',
      'Hevilambi', 'Vilambi', 'Vikari', 'Sharvari', 'Plava', 'Shubhakrit',
      'Shobhakrit', 'Krodhi', 'Vishvavasu', 'Parabhava', 'Plavanga', 'Kilaka',
      'Saumya', 'Sadharana', 'Virodhikrit', 'Paridhavi', 'Pramadicha', 'Ananda',
      'Rakshasa', 'Nala', 'Pingala', 'Kalayukta', 'Siddharthi', 'Raudra',
      'Durmati', 'Dundubhi', 'Rudhirodgari', 'Raktakshi', 'Krodhana', 'Akshaya'
    ],
    kn: [
      'ಪ್ರಭವ', 'ವಿಭವ', 'ಶುಕ್ಲ', 'ಪ್ರಮೋದೂತ', 'ಪ್ರಜೋತ್ಪತ್ತಿ', 'ಆಂಗೀರಸ',
      'ಶ್ರೀಮುಖ', 'ಭಾವ', 'ಯುವ', 'ಧಾತು', 'ಈಶ್ವರ', 'ಬಹುಧಾನ್ಯ',
      'ಪ್ರಮಾಥಿ', 'ವಿಕ್ರಮ', 'ವೃಷ', 'ಚಿತ್ರಭಾನು', 'ಸ್ವಭಾನು', 'ತಾರಣ',
      'ಪಾರ್ಥಿವ', 'ವ್ಯಯ', 'ಸರ್ವಜಿತ್', 'ಸರ್ವಧಾರಿ', 'ವಿರೋಧಿ', 'ವಿಕೃತಿ',
      'ಖರ', 'ನಂದನ', 'ವಿಜಯ', 'ಜಯ', 'ಮನ್ಮಥ', 'ದುರ್ಮುಖಿ',
      'ಹೇವಿಳಂಬಿ', 'ವಿಳಂಬಿ', 'ವಿಕಾರಿ', 'ಶಾರ್ವರಿ', 'ಪ್ಲವ', 'ಶುಭಕೃತ್',
      'ಶೋಭಕೃತ್', 'ಕ್ರೋಧಿ', 'ವಿಶ್ವಾವಸು', 'ಪರಾಭವ', 'ಪ್ಲವಂಗ', 'ಕೀಲಕ',
      'ಸೌಮ್ಯ', 'ಸಾಧಾರಣ', 'ವಿರೋಧಿಕೃತ್', 'ಪರಿಧಾವಿ', 'ಪ್ರಮಾದೀಚ', 'ಆನಂದ',
      'ರಾಕ್ಷಸ', 'ನಳ', 'ಪಿಂಗಳ', 'ಕಾಳಯುಕ್ತ', 'ಸಿದ್ಧಾರ್ಥಿ', 'ರೌದ್ರ',
      'ದುರ್ಮತಿ', 'ದುಂದುಭಿ', 'ರುಧಿರೋದ್ಗಾರಿ', 'ರಕ್ತಾಕ್ಷಿ', 'ಕ್ರೋಧನ', 'ಅಕ್ಷಯ'
    ],
    hi: [
      'प्रभव', 'विभव', 'शुक्ल', 'प्रमोदूत', 'प्रजोत्पत्ति', 'आङ्गिरस',
      'श्रीमुख', 'भाव', 'युवा', 'धातु', 'ईश्वर', 'बहुधान्य',
      'प्रमाथी', 'विक्रम', 'वृष', 'चित्रभानु', 'स्वभानु', 'तारण',
      'पार्थिव', 'व्यय', 'सर्वजित्', 'सर्वधारी', 'विरोधी', 'विकृति',
      'खर', 'नन्दन', 'विजय', 'जय', 'मन्मथ', 'दुर्मुखी',
      'हेविलम्बी', 'विलम्बी', 'विकारी', 'शार्वरी', 'प्लव', 'शुभकृत्',
      'शोभकृत्', 'क्रोधी', 'विश्वावसु', 'पराभव', 'प्लवङ्ग', 'कीलक',
      'सौम्य', 'साधारण', 'विरोधिकृत्', 'परिधावी', 'प्रमादीच', 'आनन्द',
      'राक्षस', 'नल', 'पिङ्गल', 'कालयुक्त', 'सिद्धार्थी', 'रौद्र',
      'दुर्मति', 'दुन्दुभि', 'रुधिरोद्गारी', 'रक्ताक्षी', 'क्रोधन', 'अक्षय'
    ],
    te: [
      'ప్రభవ', 'విభవ', 'శుక్ల', 'ప్రమోదూత', 'ప్రజోత్పత్తి', 'ఆంగీరస',
      'శ్రీముఖ', 'భావ', 'యువ', 'ధాతు', 'ఈశ్వర', 'బహుధాన్య',
      'ప్రమాథి', 'విక్రమ', 'వృష', 'చిత్రభాను', 'స్వభాను', 'తారణ',
      'పార్థివ', 'వ్యయ', 'సర్వజిత్', 'సర్వధారి', 'విరోధి', 'వికృతి',
      'ఖర', 'నందన', 'విజయ', 'జయ', 'మన్మథ', 'దుర్ముఖి',
      'హేవిళంబి', 'విళంబి', 'వికారి', 'శార్వరి', 'ప్లవ', 'శుభకృత్',
      'శోభకృత్', 'క్రోధి', 'విశ్వావసు', 'పరాభవ', 'ప్లవంగ', 'కీలక',
      'సౌమ్య', 'సాధారణ', 'విరోధికృత్', 'పరిధావి', 'ప్రమాదీచ', 'ఆనంద',
      'రాక్షస', 'నళ', 'పింగళ', 'కాళయుక్త', 'సిద్ధార్థి', 'రౌద్ర',
      'దుర్మతి', 'దుందుభి', 'రుధిరోద్గారి', 'రక్తాక్షి', 'క్రోధన', 'అక్షయ'
    ],
    ta: [
      'பிரபவ', 'விபவ', 'சுக்ல', 'பிரமோதூத', 'பிரஜோத்பத்தி', 'ஆங்கீரச',
      'ஸ்ரீமுக', 'பவ', 'யுவ', 'தாது', 'ஈஸ்வர', 'வெகுதான்ய',
      'பிரமாதி', 'விக்ரம', 'விஷு', 'சித்ரபானு', 'சுபானு', 'தாரண',
      'பார்த்திப', 'விய', 'சர்வஜித்', 'சர்வதாரி', 'விரோதி', 'விக்ருதி',
      'கர', 'நந்தன', 'விஜய', 'ஜய', 'மன்மத', 'துர்முகி',
      'ஹேவிளம்பி', 'விளம்பி', 'விகாரி', 'சார்வரி', 'பிலவ', 'சுபகிருது',
      'சோபகிருது', 'குரோதி', 'விஸ்வாவசு', 'பராபவ', 'பிலவங்க', 'கீலக',
      'சௌம்ய', 'சாதாரண', 'விரோதிகிருது', 'பரிதாபி', 'பிரமாதீச', 'ஆனந்த',
      'ராக்ஷச', 'நள', 'பிங்கள', 'காளயுக்தி', 'சித்தார்த்தி', 'ரௌத்ரி',
      'துன்மதி', 'துந்துபி', 'ருத்ரோத்காரி', 'ரக்தாக்ஷி', 'குரோதன', 'அக்ஷய'
    ],
    sa: [
      'प्रभव', 'विभव', 'शुक्ल', 'प्रमोदूत', 'प्रजोत्पत्ति', 'आङ्गिरस',
      'श्रीमुख', 'भाव', 'युव', 'धातु', 'ईश्वर', 'बहुधान्य',
      'प्रमाथि', 'विक्रम', 'वृष', 'चित्रभानु', 'स्वभानु', 'तारण',
      'पार्थिव', 'व्यय', 'सर्वजित्', 'सर्वधारि', 'विरोधि', 'विकृति',
      'खर', 'नन्दन', 'विजय', 'जय', 'मन्मथ', 'दुर्मुखि',
      'हेविलम्बि', 'विलम्बि', 'विकारि', 'शार्वरि', 'प्लव', 'शुभकृत्',
      'शोभकृत्', 'क्रोधि', 'विश्वावसु', 'पराभव', 'प्लवङ्ग', 'कीलक',
      'सौम्य', 'साधारण', 'विरोधिकृत्', 'परिधावि', 'प्रमादीच', 'आनन्द',
      'राक्षस', 'नल', 'पिङ्गल', 'कालयुक्त', 'सिद्धार्थि', 'रौद्र',
      'दुर्मति', 'दुन्दुभि', 'रुधिरोद्गारि', 'रक्ताक्षि', 'क्रोधन', 'अक्षय'
    ]
  };

  const TARABALAS = {
    en: ['Janma', 'Sampat', 'Vipat', 'Kshema', 'Pratyak', 'Sadhaka', 'Vadha', 'Mitra', 'Parama Mitra'],
    kn: ['ಜನ್ಮ', 'ಸಂಪತ್', 'ವಿಪತ್', 'ಕ್ಷೇಮ', 'ಪ್ರತ್ಯಕ್', 'ಸಾಧಕ', 'ವಧ', 'ಮಿತ್ರ', 'ಪರಮ ಮಿತ್ರ'],
    hi: ['जन्म', 'सम्पत्', 'विपत्', 'क्षेम', 'प्रत्यक्', 'साधक', 'वध', 'मित्र', 'परम मित्र'],
    te: ['జన్మ', 'సంపత్', 'విపత్', 'క్షేమ', 'ప్రత్యక్', 'సాధక', 'వధ', 'మిత్ర', 'పరమ మిత్ర'],
    ta: ['ஜன்மம்', 'சம்பத்', 'விபத்', 'க்ஷேமம்', 'பிரத்யக்', 'சாதகம்', 'வதை', 'மித்ரம்', 'பரம மித்ரம்'],
    sa: ['जन्म', 'सम्पत्', 'विपत्', 'क्षेमम्', 'प्रत्यक्', 'साधकः', 'वधः', 'मित्रम्', 'परममित्रम्']
  };

  const KOOTAS = {
    VARNA: { en: 'Varna', kn: 'ವರ್ಣ', hi: 'वर्ण', te: 'వర్ణం', ta: 'வர்ணம்', sa: 'वर्णः' },
    VASHYA: { en: 'Vashya', kn: 'ವಶ್ಯ', hi: 'वश्य', te: 'వశ్యం', ta: 'வஸ்யம்', sa: 'वश्यम्' },
    TARA: { en: 'Tara', kn: 'ತಾರಾ', hi: 'तारा', te: 'తార', ta: 'தாரா', sa: 'तारा' },
    YONI: { en: 'Yoni', kn: 'ಯೋನಿ', hi: 'योनि', te: 'యోని', ta: 'யோனி', sa: 'योनिः' },
    MAITRI: { en: 'Graha Maitri', kn: 'ಗ್ರಹ ಮೈತ್ರಿ', hi: 'ग्रह मैत्री', te: 'గ్రహ మైత్రి', ta: 'கிரக மைத்ரி', sa: 'ग्रहमैत्री' },
    GANA: { en: 'Gana', kn: 'ಗಣ', hi: 'गण', te: 'గణం', ta: 'கணம்', sa: 'गणः' },
    BHAKOOT: { en: 'Bhakoota', kn: 'ಭಕೂಟ', hi: 'भकूट', te: 'భకూటం', ta: 'ராசி கூட்டம்', sa: 'भकूटः' },
    NADI: { en: 'Nadi', kn: 'ನಾಡಿ', hi: 'नाड़ी', te: 'నాడి', ta: 'நாடி', sa: 'नाडी' },
    RAJJU: { en: 'Rajju', kn: 'ರಜ್ಜು', hi: 'रज्जु', te: 'రజ్జు', ta: 'ரஜ்ஜு', sa: 'रज्जुः' },
    VEDHA: { en: 'Vedha', kn: 'ವೇಧ', hi: 'वेध', te: 'వేధ', ta: 'வேதை', sa: 'वेधः' },
    MAHENDRA: { en: 'Mahendra', kn: 'ಮಹೇಂದ್ರ', hi: 'महेन्द्र', te: 'మహేంద్రం', ta: 'மகேந்திரம்', sa: 'महेन्द्रः' }
  };

  const KALAS = {
    RAHU: { en: 'Rahu Kala', kn: 'ರಾಹುಕಾಲ', hi: 'राहु काल', te: 'రాహు కాలం', ta: 'ராகு காலம்', sa: 'राहुकालः' },
    YAMAGANDA: { en: 'Yamaganda Kala', kn: 'ಯಮಗಂಡಕಾಲ', hi: 'यमगण्ड काल', te: 'యమగండ కాలం', ta: 'எமகண்டம்', sa: 'यमगण्डकालः' },
    GULIKA: { en: 'Gulika Kala', kn: 'ಗುಳಿಕಕಾಲ', hi: 'गुलिक काल', te: 'గుళిక కాలం', ta: 'குளிகை', sa: 'गुलिककालः' },
    ABHIJIT: { en: 'Abhijit Muhurtha', kn: 'ಅಭಿಜಿತ್ ಮುಹೂರ್ತ', hi: 'अभिजित् मुहूर्त', te: 'అభిజిత్ ముహూర్తం', ta: 'அபிஜித் முகூர்த்தம்', sa: 'अभिजिन्मुहूर्तः' },
    DURMUHURTHA: { en: 'Durmuhurtha', kn: 'ದುರ್ಮುಹೂರ್ತ', hi: 'दुर्मुहूर्त', te: 'దుర్ముహూర్తం', ta: 'துர்முகூர்த்தம்', sa: 'दुर्मुहूर्तः' },
    VARJYAM: { en: 'Varjyam (Visham)', kn: 'ವಿಷಂ (ವರ್ಜ್ಯ)', hi: 'वर्ज्यम् (विष)', te: 'వర్జ్యం (విషం)', ta: 'வர்ஜ்யம் (விஷம்)', sa: 'वर्ज्यम् (विषम्)' },
    AMRITA: { en: 'Amrita Kala', kn: 'ಅಮೃತ ಕಾಲ', hi: 'अमृत काल', te: 'అమృత కాలం', ta: 'அமிர்த காலம்', sa: 'अमृतकालः' },
    LAGNA_SHESHA: { en: 'Lagna Shesha', kn: 'ಲಗ್ನ ಶೇಷ', hi: 'लग्न शेष', te: 'లగ్న శేషం', ta: 'லக்ன சேஷம்', sa: 'लग्नशेषः' },
    SUNRISE: { en: 'Sooryodaya', kn: 'ಸೂರ್ಯೋದಯ', hi: 'सूर्योदय', te: 'సూర్యోదయం', ta: 'சூரியோதயம்', sa: 'सूर्योदयः' },
    SUNSET: { en: 'Sooryasta', kn: 'ಸೂರ್ಯಾಸ್ತ', hi: 'सूर्यास्त', te: 'సూర్యాస్తమయం', ta: 'சூரியாஸ்தமனம்', sa: 'सूर्यास्तः' },
    SUNRISE_SHORT: { en: 'Soo-U', kn: 'ಸೂ-ಉ', hi: 'सू-उ', te: 'సూ-ఉ', ta: 'சூ-உ', sa: 'सू-उ' },
    SUNSET_SHORT: { en: 'Soo-A', kn: 'ಸೂ-ಅ', hi: 'सू-अ', te: 'సూ-అ', ta: 'சூ-அ', sa: 'सू-अ' },
    DINAMANA: { en: 'Dinamana', kn: 'ದಿನಮಾನ', hi: 'दिनमान', te: 'దినమానం', ta: 'தினமானம்', sa: 'दिनमानम्' }
  };

  const TIME_PREFIXES = {
    en: { MORNING: 'AM', NOON: 'Noon', EVENING: 'Eve', NIGHT: 'Night', PREDAWN: 'Pre-dawn' },
    kn: { MORNING: 'ಬೆ', NOON: 'ಮ', EVENING: 'ಸಾ', NIGHT: 'ರಾ', PREDAWN: 'ಮುಂ' },
    hi: { MORNING: 'प्रातः', NOON: 'मध्या', EVENING: 'सायं', NIGHT: 'रात्रि', PREDAWN: 'उषा' },
    te: { MORNING: 'ఉ', NOON: 'మ', EVENING: 'సా', NIGHT: 'రా', PREDAWN: 'తె' },
    ta: { MORNING: 'கா', NOON: 'ம', EVENING: 'மா', NIGHT: 'இர', PREDAWN: 'அதி' },
    sa: { MORNING: 'प्रातः', NOON: 'मध्याह्ने', EVENING: 'सायं', NIGHT: 'रात्रौ', PREDAWN: 'उषसि' }
  };

  const VARAS_FULL = {
    en: ['Ravivara (Sunday)', 'Somavara (Monday)', 'Mangalavara (Tuesday)', 'Budhavara (Wednesday)', 'Guruvara (Thursday)', 'Shukravara (Friday)', 'Shanivara (Saturday)'],
    kn: ['ಭಾನುವಾರ', 'ಸೋಮವಾರ', 'ಮಂಗಳವಾರ', 'ಬುಧವಾರ', 'ಗುರುವಾರ', 'ಶುಕ್ರವಾರ', 'ಶನಿವಾರ'],
    hi: ['रविवार', 'सोमवार', 'मंगलवार', 'बुधवार', 'गुरुवार', 'शुक्रवार', 'शनिवार'],
    te: ['ఆదివారం', 'సోమవారం', 'మంగళవారం', 'బుధవారం', 'గురువారం', 'శుక్రవారం', 'శనివారం'],
    ta: ['ஞாயிற்றுக்கிழமை', 'திங்கட்கிழமை', 'செவ்வாய்க்கிழமை', 'புதன்கிழமை', 'வியாழக்கிழமை', 'வெள்ளிக்கிழமை', 'சனிக்கிழமை'],
    sa: ['रविवासरः', 'सोमवासरः', 'मङ्गलवासरः', 'बुधवासरः', 'गुरुवासरः', 'शुक्रवासरः', 'शनिवासरः']
  };

  const AYANA_SHORT_UI = {
    en: { LAHIRI: 'Lahiri', KP: 'KP' },
    kn: { LAHIRI: 'ಲಾಹಿರಿ', KP: 'ಕೆ.ಪಿ.' },
    hi: { LAHIRI: 'लाहिरी', KP: 'के.पी.' },
    te: { LAHIRI: 'లాహిరి', KP: 'కె.పి.' },
    ta: { LAHIRI: 'லஹிரி', KP: 'கே.பி.' },
    sa: { LAHIRI: 'लाहिरी', KP: 'के.पी.' }
  };

  const UNITS = {
    en: { hrs: 'hrs', min: 'min', mins: 'mins', deg: 'deg', ghati: 'Ghati', vighati: 'Vighati', days: 'd', seg: 'Part' },
    kn: { hrs: 'ಗಂ.', min: 'ನಿ.', mins: 'ನಿ.', deg: 'ಡಿ.', ghati: 'ಘಟಿ', vighati: 'ವಿಘಟಿ', days: 'ದಿ.', seg: 'ಭಾಗ' },
    hi: { hrs: 'घं.', min: 'मि.', mins: 'मि.', deg: 'अं.', ghati: 'घटी', vighati: 'विघटी', days: 'दि.', seg: 'भाग' },
    te: { hrs: 'గం.', min: 'ని.', mins: 'ని.', deg: 'డి.', ghati: 'ఘటి', vighati: 'విఘటి', days: 'రో.', seg: 'భాగం' },
    ta: { hrs: 'மணி', min: 'நிமி', mins: 'நிமி', deg: 'பாகை', ghati: 'கடிகை', vighati: 'விகடிகை', days: 'நா.', seg: 'பகுதி' },
    sa: { hrs: 'हो.', min: 'नि.', mins: 'नि.', deg: 'अं.', ghati: 'घटिका', vighati: 'विघटिका', days: 'दि.', seg: 'भागः' }
  };

  const DIRECTIONS = {
    en: { N: 'N', S: 'S', E: 'E', W: 'W', DAKSHINA: 'South of Meru' },
    kn: { N: 'ಉ', S: 'ದ', E: 'ಪೂ', W: 'ಪ', DAKSHINA: 'ಮೇರೋರ್ದಕ್ಷಿಣೇ ಪಾರ್ಶ್ವೇ' },
    hi: { N: 'उ', S: 'द', E: 'पू', W: 'प', DAKSHINA: 'मेरोर्दक्षिणे पार्श्वे' },
    te: { N: 'ఉ', S: 'ద', E: 'తూ', W: 'ప', DAKSHINA: 'మేరోర్దక్షిణే పార్శ్వే' },
    ta: { N: 'வ', S: 'தெ', E: 'கி', W: 'மே', DAKSHINA: 'மேரோர்தக்ஷிணே பார்ஷ்வே' },
    sa: { N: 'उ', S: 'द', E: 'पू', W: 'प', DAKSHINA: 'मेरोर्दक्षिणे पार्श्वे' }
  };

  const PITRU_UI = {
    en: {
      badgePrefix: 'Pitru Dosha Detected',
      uiOnlyTag: 'Preview Only · Excluded from PDF',
      showDetails: 'Details',
      hideDetails: 'Hide Details',
      sevSTRONG: 'Strong',
      sevMODERATE: 'Moderate',
      sevMILD: 'Mild',
      houseOrd: (n) => n === 1 ? '1st' : n === 2 ? '2nd' : n === 3 ? '3rd' : `${n}th`,
      sunNodeTight: (node, house, orb) => `Sun–${node} in ${house} house (${orb}° orb)`,
      sunNodeWide: (node, house, orb) => `Sun–${node} in same Rashi, ${house} house${orb ? ` (${orb}° orb)` : ''}`,
      ninthHeavyAndLord: (occ, lord, aff) => `${occ} in 9th house & 9th lord (${lord}) ${aff}`,
      ninthHeavyOnly: (occ) => `${occ} placed in 9th house`,
      ninthLordAffOnly: (lord, aff) => `9th lord (${lord}) ${aff}`,
      sunSaturnDusthana: (house, rel) => `Sun in ${house} house ${rel} Saturn`,
      pitruShapa: (fifthTarget) => `Pitru Shapa: ${fifthTarget} & Sun both afflicted by natural malefics`,
      moonNode: (node, orb) => `Moon–${node} conjunction (lineage indicator)${orb ? ` (${orb}° orb)` : ''}`,
      ninthLordDusthana: (lord, house) => `9th lord (${lord}) in ${house} house (Dusthana)`,
      mitigated: (targets) => `Mitigated by Jupiter's aspect (${targets})`,
      conjunct: 'conjunct',
      aspectedBy: 'aspected by',
      debilitated: 'debilitated',
      inHouse: (h) => `in ${h} house`,
      ninthHouse: '9th house',
      fifthHouse: '5th house',
      fifthLord: (p) => `5th lord (${p})`,
      ninthLord: (p) => `9th lord (${p})`
    },
    kn: {
      badgePrefix: 'ಪಿತೃ ದೋಷ ಕಂಡುಬಂದಿದೆ',
      uiOnlyTag: 'ಮುನ್ನೋಟದಲ್ಲಿ ಮಾತ್ರ · PDF ನಲ್ಲಿ ಇರುವುದಿಲ್ಲ',
      showDetails: 'ವಿವರಗಳು',
      hideDetails: 'ವಿವರ ಮರೆಮಾಡಿ',
      sevSTRONG: 'ತೀವ್ರ',
      sevMODERATE: 'ಮಧ್ಯಮ',
      sevMILD: 'ಸೌಮ್ಯ',
      houseOrd: (n) => `${n}ನೇ`,
      sunNodeTight: (node, house, orb) => `${house} ಮನೆಯಲ್ಲಿ ಸೂರ್ಯ–${node} ಯುತಿ (${orb}° ಅಂತರ)`,
      sunNodeWide: (node, house, orb) => `${house} ಮನೆಯಲ್ಲಿ ಒಂದೇ ರಾಶಿಯಲ್ಲಿ ಸೂರ್ಯ–${node}${orb ? ` (${orb}° ಅಂತರ)` : ''}`,
      ninthHeavyAndLord: (occ, lord, aff) => `9ನೇ ಮನೆಯಲ್ಲಿ ${occ} ಮತ್ತು 9ನೇ ಅಧಿಪತಿ (${lord}) ${aff}`,
      ninthHeavyOnly: (occ) => `9ನೇ ಮನೆಯಲ್ಲಿ ${occ} ಸ್ಥಿತಿ`,
      ninthLordAffOnly: (lord, aff) => `9ನೇ ಅಧಿಪತಿ (${lord}) ${aff}`,
      sunSaturnDusthana: (house, rel) => `${house} ಮನೆಯಲ್ಲಿ ಸೂರ್ಯ ಶನಿಯಿಂದ ${rel}`,
      pitruShapa: (fifthTarget) => `ಪಿತೃ ಶಾಪ: ${fifthTarget} ಮತ್ತು ಸೂರ್ಯ ಎರಡೂ ಪಾಪಗ್ರಹಗಳಿಂದ ಪೀಡಿತ`,
      moonNode: (node, orb) => `ಚಂದ್ರ–${node} ಯುತಿ (ಪಿತೃ/ಮಾತೃ ವಂಶ ಸೂಚನೆ)${orb ? ` (${orb}° ಅಂತರ)` : ''}`,
      ninthLordDusthana: (lord, house) => `9ನೇ ಅಧಿಪತಿ (${lord}) ${house} ಮನೆಯಲ್ಲಿ (ದುಸ್ಥಾನ)`,
      mitigated: (targets) => `ಗುರುವಿನ ದೃಷ್ಟಿಯಿಂದ ಪರಿಹಾರ/ಲಘು (${targets})`,
      conjunct: 'ಯುತಿ',
      aspectedBy: 'ದೃಷ್ಟಿ',
      debilitated: 'ನೀಚ',
      inHouse: (h) => `${h} ಮನೆಯಲ್ಲಿ`,
      ninthHouse: '9ನೇ ಮನೆ',
      fifthHouse: '5ನೇ ಮನೆ',
      fifthLord: (p) => `5ನೇ ಅಧಿಪತಿ (${p})`,
      ninthLord: (p) => `9ನೇ ಅಧಿಪತಿ (${p})`
    },
    hi: {
      badgePrefix: 'पितृ दोष पाया गया',
      uiOnlyTag: 'केवल पूर्वावलोकन में · PDF में शामिल नहीं',
      showDetails: 'विवरण',
      hideDetails: 'विवरण छिपाएँ',
      sevSTRONG: 'प्रबल',
      sevMODERATE: 'मध्यम',
      sevMILD: 'मृदु',
      houseOrd: (n) => `${n}वें`,
      sunNodeTight: (node, house, orb) => `${house} भाव में सूर्य–${node} युति (${orb}° अन्तर)`,
      sunNodeWide: (node, house, orb) => `${house} भाव में समान राशि में सूर्य–${node}${orb ? ` (${orb}° अन्तर)` : ''}`,
      ninthHeavyAndLord: (occ, lord, aff) => `9वें भाव में ${occ} एवं नवमेश (${lord}) ${aff}`,
      ninthHeavyOnly: (occ) => `9वें भाव में ${occ} की स्थिति`,
      ninthLordAffOnly: (lord, aff) => `नवमेश (${lord}) ${aff}`,
      sunSaturnDusthana: (house, rel) => `${house} भाव में सूर्य शनि से ${rel}`,
      pitruShapa: (fifthTarget) => `पितृ शाप: ${fifthTarget} एवं सूर्य दोनों पापग्रहों से पीड़ित`,
      moonNode: (node, orb) => `चन्द्र–${node} युति (वंश संकेतक)${orb ? ` (${orb}° अन्तर)` : ''}`,
      ninthLordDusthana: (lord, house) => `नवमेश (${lord}) ${house} भाव में (दुःस्थान)`,
      mitigated: (targets) => `गुरु दृष्टि से शमन (${targets})`,
      conjunct: 'युत',
      aspectedBy: 'दृष्ट',
      debilitated: 'नीच',
      inHouse: (h) => `${h} भाव में`,
      ninthHouse: '9वाँ भाव',
      fifthHouse: '5वाँ भाव',
      fifthLord: (p) => `पञ्चमेश (${p})`,
      ninthLord: (p) => `नवमेश (${p})`
    },
    te: {
      badgePrefix: 'పితృ దోషం గుర్తించబడింది',
      uiOnlyTag: 'ప్రివ్యూలో మాత్రమే · PDF లో ఉండదు',
      showDetails: 'వివరాలు',
      hideDetails: 'వివరాలు దాచు',
      sevSTRONG: 'తీవ్రమైనది',
      sevMODERATE: 'మధ్యమం',
      sevMILD: 'స్వల్పం',
      houseOrd: (n) => `${n}వ`,
      sunNodeTight: (node, house, orb) => `${house} భావంలో సూర్య–${node} యుతి (${orb}° తేడా)`,
      sunNodeWide: (node, house, orb) => `${house} భావంలో ఒకే రాశిలో సూర్య–${node}${orb ? ` (${orb}° తేడా)` : ''}`,
      ninthHeavyAndLord: (occ, lord, aff) => `9వ భావంలో ${occ} మరియు భాగ్యేశుడు (${lord}) ${aff}`,
      ninthHeavyOnly: (occ) => `9వ భావంలో ${occ} స్థితి`,
      ninthLordAffOnly: (lord, aff) => `భాగ్యేశుడు (${lord}) ${aff}`,
      sunSaturnDusthana: (house, rel) => `${house} భావంలో సూర్యుడు శనితో ${rel}`,
      pitruShapa: (fifthTarget) => `పితృ శాపం: ${fifthTarget} మరియు సూర్యుడు పాపగ్రహాలతో పీడితం`,
      moonNode: (node, orb) => `చంద్ర–${node} యుతి (వంశ సూచిక)${orb ? ` (${orb}° తేడా)` : ''}`,
      ninthLordDusthana: (lord, house) => `భాగ్యేశుడు (${lord}) ${house} భావంలో (దుస్థానం)`,
      mitigated: (targets) => `గురు దృష్టి వల్ల ఉపశమనం (${targets})`,
      conjunct: 'యుతి',
      aspectedBy: 'వీక్షణ',
      debilitated: 'నీచ',
      inHouse: (h) => `${h} భావంలో`,
      ninthHouse: '9వ భావం',
      fifthHouse: '5వ భావం',
      fifthLord: (p) => `పంచమేశుడు (${p})`,
      ninthLord: (p) => `భాగ్యేశుడు (${p})`
    },
    ta: {
      badgePrefix: 'பித்ரு தோஷம் கண்டறியப்பட்டது',
      uiOnlyTag: 'முன்னோட்டத்தில் மட்டும் · PDF இல் இல்லை',
      showDetails: 'விவரங்கள்',
      hideDetails: 'விவரம் மறை',
      sevSTRONG: 'தீவிரமானது',
      sevMODERATE: 'நடுத்தரம்',
      sevMILD: 'குறைவு',
      houseOrd: (n) => `${n}-ஆம்`,
      sunNodeTight: (node, house, orb) => `${house} இடத்தில் சூரியன்–${node} சேர்க்கை (${orb}° இடைவெளி)`,
      sunNodeWide: (node, house, orb) => `${house} இடத்தில் ஒரே ராசியில் சூரியன்–${node}${orb ? ` (${orb}° இடைவெளி)` : ''}`,
      ninthHeavyAndLord: (occ, lord, aff) => `9-ஆம் இடத்தில் ${occ} மற்றும் 9-ஆம் அதிபதி (${lord}) ${aff}`,
      ninthHeavyOnly: (occ) => `9-ஆம் இடத்தில் ${occ}`,
      ninthLordAffOnly: (lord, aff) => `9-ஆம் அதிபதி (${lord}) ${aff}`,
      sunSaturnDusthana: (house, rel) => `${house} இடத்தில் சூரியன் சனியுடன் ${rel}`,
      pitruShapa: (fifthTarget) => `பித்ரு சாபம்: ${fifthTarget} மற்றும் சூரியன் பாபகிரகங்களால் பாதிப்பு`,
      moonNode: (node, orb) => `சந்திரன்–${node} சேர்க்கை (வம்ச குறிப்பு)${orb ? ` (${orb}° இடைவெளி)` : ''}`,
      ninthLordDusthana: (lord, house) => `9-ஆம் அதிபதி (${lord}) ${house} இடத்தில் (துஸ்தானம்)`,
      mitigated: (targets) => `குரு பார்வையால் நிவர்த்தி (${targets})`,
      conjunct: 'சேர்க்கை',
      aspectedBy: 'பார்வை',
      debilitated: 'நீசம்',
      inHouse: (h) => `${h} இடத்தில்`,
      ninthHouse: '9-ஆம் இடம்',
      fifthHouse: '5-ஆம் இடம்',
      fifthLord: (p) => `5-ஆம் அதிபதி (${p})`,
      ninthLord: (p) => `9-ஆம் அதிபதி (${p})`
    },
    sa: {
      badgePrefix: 'पितृदोषः दृष्टः',
      uiOnlyTag: 'पूर्वावलोकने एव · PDF मध्ये नास्ति',
      showDetails: 'विवरणम्',
      hideDetails: 'विवरणं गोपयतु',
      sevSTRONG: 'प्रबलः',
      sevMODERATE: 'मध्यमः',
      sevMILD: 'मृदुः',
      houseOrd: (n) => `${n}मे`,
      sunNodeTight: (node, house, orb) => `${house} भावे सूर्य–${node} युतिः (${orb}° अन्तरम्)`,
      sunNodeWide: (node, house, orb) => `${house} भावे एकराशौ सूर्य–${node}${orb ? ` (${orb}° अन्तरम्)` : ''}`,
      ninthHeavyAndLord: (occ, lord, aff) => `9मे भावे ${occ} नवमेशश्च (${lord}) ${aff}`,
      ninthHeavyOnly: (occ) => `9मे भावे ${occ} स्थितिः`,
      ninthLordAffOnly: (lord, aff) => `नवमेशः (${lord}) ${aff}`,
      sunSaturnDusthana: (house, rel) => `${house} भावे सूर्यः शनिना ${rel}`,
      pitruShapa: (fifthTarget) => `पितृशापः: ${fifthTarget} सूर्यश्च पापग्रहपीडितौ`,
      moonNode: (node, orb) => `चन्द्र–${node} युतिः (वंशसूचकम्)${orb ? ` (${orb}° अन्तरम्)` : ''}`,
      ninthLordDusthana: (lord, house) => `नवमेशः (${lord}) ${house} भावे (दुःस्थानम्)`,
      mitigated: (targets) => `गुरुदृष्ट्या शमनम् (${targets})`,
      conjunct: 'युतः',
      aspectedBy: 'दृष्टः',
      debilitated: 'नीचः',
      inHouse: (h) => `${h} भावे`,
      ninthHouse: 'नवमभावः',
      fifthHouse: 'पञ्चमभावः',
      fifthLord: (p) => `पञ्चमेशः (${p})`,
      ninthLord: (p) => `नवमेशः (${p})`
    }
  };

  const EXTRA_UI = {
    en: {
      modeMuhurthaShort: 'Muhurtha', modeHoroscopeShort: 'Horoscope', modePanchangaShort: 'Panchanga',
      modeDailyPanchanga: 'Daily Panchanga', modeParihara: 'Parihara & Prescription',
      traySub: 'Multi-select windows for your Swastishree PDF Patrika',
      dpTitle: 'Daily Panchanga',
      dpSubtitle: 'Traditional Sooryodaya-based Dinamana/8 Panchanga & Sankalpa.',
      dpPrev: '‹ Prev', dpToday: 'Today', dpNext: 'Next ›', dpDate: 'Date',
      dpLocation: 'Location', dpChangeLocation: 'Change Location',
      dpSankalpaTitle: 'Sankalpa for the Day',
      dpSankalpaCompact: 'Compact', dpSankalpaFull: 'Full Traditional',
      dpCopySankalpa: 'Copy Sankalpa',
      dpSunCardTitle: 'Sooryodaya & Sooryasta',
      dpAngasTitle: 'Pancha Angas',
      dpKalasTitle: 'Inauspicious & Special Kalas',
      dpShakaKali: 'Shalivahana Shaka / Kali Yuga',
      dpEndsAt: 'Ends', dpRemGv: 'Ghati-Vighati',
      dpPreviewWaBtn: 'Preview WhatsApp Share',
      dpShareWaBtn: 'Share to WhatsApp',
      dpWaModalTitle: 'WhatsApp Share Preview',
      dpWaCopyText: 'Copy Text',
      dpWaClose: 'Close',
      dpCopied: 'Copied!',
      dpCopyFailed: 'Copy failed — please copy manually.',
      dpWaMetaNote: 'Rendered exactly as WhatsApp displays *bold* and _italic_ formatting.',
      dpTodayLabel: 'Today',
      hpDatePlaceholder: 'DD/MM/YYYY',
      hpTimePlaceholder: 'HH:MM',
      hpAm: 'AM', hpPm: 'PM',
      hpErrInvalidDate: 'Enter a valid calendar date (DD/MM/YYYY).',
      hpErrInvalidTime: 'Enter a valid time (01–12 hour, 00–59 minute).',
      hpOpenCalendar: 'Open calendar picker',
      hpOpenClock: 'Open time picker',
      hpDateHint: 'Type DD/MM/YYYY (slashes auto-insert) or paste',
      hpTimeHint: 'Type HH:MM or 24-hr e.g. 1430 → 02:30 PM',
      hpPrintDialogNote: 'Your print/save dialog was opened for',
      hpPrintDialogTip: 'Choose "Save as PDF" with portrait A4 paper and background graphics enabled.',
      hpParentsLabel: 'Parents', hpNameLabel: 'Name',
      hpPlacePlaceholder: 'Search e.g. Udupi, Tirupati, Shimoga, London...',
      hpSearching: 'Searching worldwide…',
      hpNoMatches: 'No matches found. Try entering Lat/Lon manually below.',
      hpOfflineSearch: 'Offline — pick a popular city above or enter Lat/Lon manually.',
      locSearchPlaceholder: 'Search any city worldwide (e.g. Mysuru, London, San Jose)...',
      locPlaceName: 'Place Name', locTzLabel: 'TZ Label', locLat: 'Latitude (+N)', locLon: 'Longitude (+E)', locUtcOffset: 'UTC Offset (hrs)',
      astroModalTitle: 'Astrologer / Purohit Profile',
      astroModalDesc: 'Saved on this device and auto-populated in your Muhurtha Patrika and One-Page Horoscope PDFs.',
      astroNameLbl: 'Astrologer / Purohit Name', astroTitleLbl: 'Title / Credentials (optional)',
      astroPhoneLbl: 'Phone / WhatsApp', astroCityLbl: 'City / Address (optional)',
      astroClear: 'Clear', astroSave: 'Save Profile',
      astroSavedNone: 'No default profile saved yet. Add your name, credentials, phone & city once to reuse on all PDFs.',
      astroEditDefault: 'Edit Default Details', astroIncludeInPdf: 'Include Astrologer Details in PDF',
      practitionerSignIn: 'Practitioner Sign-In', practitionerSignOut: 'Sign Out',
      privacyPolicy: 'Privacy Policy',
      close: 'Close',
      s1DetailsSuffix: 'Details', s1ModeNak: 'Nakshatra', s1ModeBirth: 'Birth Chart',
      s1NameOpt: 'Name (optional)', s1NamePh: 'Enter full name',
      s1FatherOpt: "Father's Name (optional)", s1FatherPh: "Father's name",
      s1MotherOpt: "Mother's Name (optional)", s1MotherPh: "Mother's name",
      s1BirthPlace: 'Birth Place', s1BirthTimePrec: 'Birth Time (1-min precision)',
      s1ChildGender: 'Gender (for Patrika)', s1JanmaNak: 'Janma Nakshatra', s1DerivedRashi: 'Derived Janma Rashi',
      s1AutoCalc: 'Auto-calculated', s1PreviewPatrikaBtn: 'Preview & Download Janma Patrika PDF',
      s1EnterBirthBtn: 'Enter Birth Chart & Parents for Janma Patrika PDF',
      s1AvoidAshtama: 'Avoid Ashtama Chandra (Moon in', s1NoneNext30: 'None in next 30d',
      s1DashaPrefix: 'Dasha',
      s1BizModeTitle: 'Business Structure Mode',
      s1PartnerHint: 'Enter the two most critical partners—typically the Largest Shareholder and the Primary Executioner / Managing Partner.',
      s1CompanyTitle: 'Company / Brand Name (Avakahada Chakra)',
      s1CompanyLbl: 'Company / Entity / Brand Name',
      s1CompanyPh: 'e.g., Sri Lakshmi Traders, Kaveri Tech',
      s1CompanyHint: 'Type a company or brand name to auto-derive its Nama Nakshatra, Pada & Rashi using the 108-syllable Avakahada Chakra.',
      s1DetectedSyllable: 'Detected syllable', s1ManualOverride: 'Manual Override', s1AutoNama: 'Auto Nama',
      s1NamaNakManual: 'Nama Nakshatra (Manual Override)', s1ResetAuto: 'Reset to Auto',
      s2SundayOpt: 'Sunday (if clean)', s2HideBadCh: 'Hide Chandra 6/8/12',
      s2Sort: 'Sort:', s2SortDate: 'Date ↑', s2SortTara: 'Best Tarabala', s2SortChandra: 'Best Chandrabala', s2SortUttara: 'Uttarayana',
      s2NoDates: 'No dates matched. Try expanding the range or disabling Hide Chandra 6/8/12.',
      s2TaraEighth: 'Tara/8th',
      s3From: 'From', s3To: 'To', s3MinDur: 'Min(m)',
      s3Diagnostics: 'Filter Diagnostics', s3WindowsFound: 'window(s) found', s3Events: 'blocked/trimmed slice event(s)',
      s3DaytimeScan: 'Daytime scan', s3ZeroBlocked: 'Zero slices were blocked or trimmed during this scan.',
      s3NoWindows: 'No daytime Lagna windows passed core Tier-1 Shastric checks. Expand Filter Diagnostics above or try another date.',
      s3AddShortlist: 'Add to Shortlist', s3Score: 'Score', s3Panchaka: 'Panchaka', s3Rem: 'Rem',
      s3Lagna: 'Lagna', s3Pushkara: 'Pushkara D9', s3FiveGate: '5-Gate',
      s4ReorderHint: 'Reorder or remove shortlisted windows and print/download your Patrika PDF.',
      s4Yajamana: 'Yajamana Name', s4Venue: 'Venue / City',
      s4Empty: 'No Muhurthas shortlisted yet. Go to Step 3 and check "Add to Shortlist" on one or more windows.',
      s4Option: 'Option', s4PreferredOpts: 'Preferred Option(s)', s4Mode: 'Mode',
      s4BannerSub: 'Complete Muhurtha Engine'
    },
    kn: {
      modeMuhurthaShort: 'ಮುಹೂರ್ತ', modeHoroscopeShort: 'ಜಾತಕ', modePanchangaShort: 'ಪಂಚಾಂಗ',
      modeDailyPanchanga: 'ದೈನಂದಿನ ಪಂಚಾಂಗ', modeParihara: 'ಪರಿಹಾರ ಮತ್ತು ಸಲಹೆ',
      traySub: 'ಸ್ವಸ್ತಿಶ್ರೀ PDF ಪತ್ರಿಕೆಗಾಗಿ ಮುಹೂರ್ತಗಳನ್ನು ಆಯ್ಕೆಮಾಡಿ',
      dpTitle: 'ದೈನಂದಿನ ಪಂಚಾಂಗ',
      dpSubtitle: 'ಸೂರ್ಯೋದಯ ಆಧಾರಿತ ದಿನಮಾನ/8 ಪಂಚಾಂಗ ಮತ್ತು ನಿತ್ಯ ಸಂಕಲ್ಪ.',
      dpPrev: '‹ ಹಿಂದೆ', dpToday: 'ಇಂದು', dpNext: 'ಮುಂದೆ ›', dpDate: 'ದಿನಾಂಕ',
      dpLocation: 'ಸ್ಥಳ', dpChangeLocation: 'ಸ್ಥಳ ಬದಲಿಸಿ',
      dpSankalpaTitle: 'ದಿನದ ಸಂಕಲ್ಪ',
      dpSankalpaCompact: 'ಸಂಕ್ಷಿಪ್ತ', dpSankalpaFull: 'ಪೂರ್ಣ ಸಾಂಪ್ರದಾಯಿಕ',
      dpCopySankalpa: 'ಸಂಕಲ್ಪ ನಕಲಿಸಿ',
      dpSunCardTitle: 'ಸೂರ್ಯೋದಯ ಮತ್ತು ಸೂರ್ಯಾಸ್ತ',
      dpAngasTitle: 'ಪಂಚಾಂಗ ಅಂಗಗಳು',
      dpKalasTitle: 'ಅಶುಭ ಮತ್ತು ವಿಶೇಷ ಕಾಲಗಳು',
      dpShakaKali: 'ಶಾಲಿವಾಹನ ಶಕ / ಕಲಿಯುಗ',
      dpEndsAt: 'ಅಂತ್ಯ', dpRemGv: 'ಘಟಿ-ವಿಘಟಿ',
      dpPreviewWaBtn: 'WhatsApp ಹಂಚಿಕೆ ಮುನ್ನೋಟ',
      dpShareWaBtn: 'WhatsApp ನಲ್ಲಿ ಹಂಚಿಕೊಳ್ಳಿ',
      dpWaModalTitle: 'WhatsApp ಸಂದೇಶ ಮುನ್ನೋಟ',
      dpWaCopyText: 'ಪಠ್ಯ ನಕಲಿಸಿ',
      dpWaClose: 'ಮುಚ್ಚಿ',
      dpCopied: 'ನಕಲಿಸಲಾಗಿದೆ!',
      dpCopyFailed: 'ನಕಲಿಸಲು ವಿಫಲವಾಯಿತು — ಕೈಯಿಂದ ನಕಲಿಸಿ.',
      dpWaMetaNote: 'WhatsApp ನಲ್ಲಿ *ದಪ್ಪ* ಮತ್ತು _ಓರೆ_ ಅಕ್ಷರಗಳು ಕಾಣಿಸುವಂತೆ ತೋರಿಸಲಾಗಿದೆ.',
      dpTodayLabel: 'ಇಂದು',
      hpDatePlaceholder: 'DD/MM/YYYY',
      hpTimePlaceholder: 'HH:MM',
      hpAm: 'ಬೆಳಿಗ್ಗೆ', hpPm: 'ಮಧ್ಯಾ/ರಾತ್ರಿ',
      hpErrInvalidDate: 'ಸರಿಯಾದ ದಿನಾಂಕ ನಮೂದಿಸಿ (DD/MM/YYYY).',
      hpErrInvalidTime: 'ಸರಿಯಾದ ಸಮಯ ನಮೂದಿಸಿ (01–12 ಗಂಟೆ, 00–59 ನಿಮಿಷ).',
      hpOpenCalendar: 'ಕ್ಯಾಲೆಂಡರ್ ತೆರೆಯಿರಿ',
      hpOpenClock: 'ಸಮಯ ಆಯ್ಕೆ ತೆರೆಯಿರಿ',
      hpDateHint: 'DD/MM/YYYY ನಮೂದಿಸಿ (ಸ್ಲ್ಯಾಶ್ ಸ್ವಯಂ ಸೇರುತ್ತದೆ) ಅಥವಾ ಪೇಸ್ಟ್ ಮಾಡಿ',
      hpTimeHint: 'HH:MM ಅಥವಾ 24-ಗಂ. ಉದಾ: 1430 → 02:30 PM',
      hpPrintDialogNote: 'ಮುದ್ರಣ / ಉಳಿಸುವ ಸಂವಾದ ತೆರೆಯಲಾಗಿದೆ:',
      hpPrintDialogTip: 'ಉತ್ತಮ ಫಲಿತಾಂಶಕ್ಕಾಗಿ A4 ಪೋರ್ಟ್ರೇಟ್ ಮತ್ತು ಹಿನ್ನೆಲೆ ಗ್ರಾಫಿಕ್ಸ್ ಆಯ್ಕೆಮಾಡಿ.',
      hpParentsLabel: 'ಪೋಷಕರು', hpNameLabel: 'ಹೆಸರು',
      hpPlacePlaceholder: 'ಉದಾ: ಉಡುಪಿ, ತಿರುಪತಿ, ಶಿವಮೊಗ್ಗ, ಲಂಡನ್...',
      hpSearching: 'ವಿಶ್ವದಾದ್ಯಂತ ಹುಡುಕುತ್ತಿದೆ…',
      hpNoMatches: 'ಫಲಿತಾಂಶ ಕಂಡುಬಂದಿಲ್ಲ. ಕೆಳಗೆ ಅಕ್ಷಾಂಶ/ರೇಖಾಂಶ ನಮೂದಿಸಿ.',
      hpOfflineSearch: 'ಆಫ್‌ಲೈನ್ — ಮೇಲಿನ ನಗರ ಆಯ್ಕೆಮಾಡಿ ಅಥವಾ ಕೈಯಿಂದ ನಮೂದಿಸಿ.',
      locSearchPlaceholder: 'ಯಾವುದೇ ನಗರ ಹುಡುಕಿ (ಉದಾ: ಮೈಸೂರು, ಲಂಡನ್)...',
      locPlaceName: 'ಸ್ಥಳದ ಹೆಸರು', locTzLabel: 'ಸಮಯವಲಯ', locLat: 'ಅಕ್ಷಾಂಶ (+ಉ)', locLon: 'ರೇಖಾಂಶ (+ಪೂ)', locUtcOffset: 'UTC ವ್ಯತ್ಯಾಸ (ಗಂ.)',
      astroModalTitle: 'ಜ್ಯೋತಿಷಿ / ಪುರೋಹಿತರ ವಿವರ',
      astroModalDesc: 'ಈ ಸಾಧನದಲ್ಲಿ ಉಳಿಸಲಾಗುತ್ತದೆ ಮತ್ತು ಎಲ್ಲಾ ಜಾತಕ ಹಾಗೂ ಮುಹೂರ್ತ ಪತ್ರಿಕೆ PDF ಗಳಲ್ಲಿ ಸ್ವಯಂ ಬಳಕೆಯಾಗುತ್ತದೆ.',
      astroNameLbl: 'ಜ್ಯೋತಿಷಿ / ಪುರೋಹಿತರ ಹೆಸರು', astroTitleLbl: 'ಪದವಿ / ಅರ್ಹತೆ (ಐಚ್ಛಿಕ)',
      astroPhoneLbl: 'ಫೋನ್ / WhatsApp', astroCityLbl: 'ನಗರ / ವಿಳಾಸ (ಐಚ್ಛಿಕ)',
      astroClear: 'ಅಳಿಸಿ', astroSave: 'ವಿವರ ಉಳಿಸಿ',
      astroSavedNone: 'ಡೀಫಾಲ್ಟ್ ವಿವರ ಇನ್ನೂ ಉಳಿಸಿಲ್ಲ. ಎಲ್ಲಾ PDF ಗಳಲ್ಲಿ ಬಳಸಲು ಒಮ್ಮೆ ನಮೂದಿಸಿ.',
      astroEditDefault: 'ವಿವರ ತಿದ್ದಿ', astroIncludeInPdf: 'PDF ನಲ್ಲಿ ಜ್ಯೋತಿಷಿಗಳ ವಿವರ ಸೇರಿಸಿ',
      practitionerSignIn: 'ಅಭ್ಯಾಸಿ ಪ್ರವೇಶ', practitionerSignOut: 'ನಿರ್ಗಮಿಸಿ',
      privacyPolicy: 'ಗೌಪ್ಯತಾ ನೀತಿ',
      close: 'ಮುಚ್ಚಿ',
      s1DetailsSuffix: 'ವಿವರಗಳು', s1ModeNak: 'ನಕ್ಷತ್ರ', s1ModeBirth: 'ಜನ್ಮ ಕುಂಡಲಿ',
      s1NameOpt: 'ಹೆಸರು (ಐಚ್ಛಿಕ)', s1NamePh: 'ಪೂರ್ಣ ಹೆಸರು ನಮೂದಿಸಿ',
      s1FatherOpt: 'ತಂದೆಯ ಹೆಸರು (ಐಚ್ಛಿಕ)', s1FatherPh: 'ತಂದೆಯ ಹೆಸರು',
      s1MotherOpt: 'ತಾಯಿಯ ಹೆಸರು (ಐಚ್ಛಿಕ)', s1MotherPh: 'ತಾಯಿಯ ಹೆಸರು',
      s1BirthPlace: 'ಜನ್ಮ ಸ್ಥಳ', s1BirthTimePrec: 'ಜನ್ಮ ಸಮಯ (1-ನಿ. ನಿಖರತೆ)',
      s1ChildGender: 'ಲಿಂಗ (ಪತ್ರಿಕೆಗಾಗಿ)', s1JanmaNak: 'ಜನ್ಮ ನಕ್ಷತ್ರ', s1DerivedRashi: 'ನಿರ್ಧರಿತ ಜನ್ಮ ರಾಶಿ',
      s1AutoCalc: 'ಸ್ವಯಂ ಲೆಕ್ಕಾಚಾರ', s1PreviewPatrikaBtn: 'ಜನ್ಮ ಪತ್ರಿಕಾ ಮುನ್ನೋಟ ಮತ್ತು PDF',
      s1EnterBirthBtn: 'ಜನ್ಮ ಪತ್ರಿಕೆಗಾಗಿ ಜನನ ವಿವರ ನಮೂದಿಸಿ',
      s1AvoidAshtama: 'ಅಷ್ಟಮ ಚಂದ್ರ ವರ್ಜ್ಯ (ರಾಶಿ:', s1NoneNext30: 'ಮುಂದಿನ 30 ದಿನಗಳಲ್ಲಿ ಇಲ್ಲ',
      s1DashaPrefix: 'ದಶೆ',
      s1BizModeTitle: 'ವ್ಯವಹಾರ ವಿಧಾನ',
      s1PartnerHint: 'ಇಬ್ಬರು ಪ್ರಮುಖ ಪಾಲುದಾರರ ವಿವರ ನಮೂದಿಸಿ — ಪ್ರಧಾನ ಪಾಲುದಾರರು ಮತ್ತು ಕಾರ್ಯನಿರ್ವಾಹಕ ಪಾಲುದಾರರು.',
      s1CompanyTitle: 'ಸಂಸ್ಥೆ / ಬ್ರಾಂಡ್ ಹೆಸರು (ಅವಕಹಡ ಚಕ್ರ)',
      s1CompanyLbl: 'ಕಂಪನಿ / ಸಂಸ್ಥೆಯ ಹೆಸರು',
      s1CompanyPh: 'ಉದಾ: ಶ್ರೀ ಲಕ್ಷ್ಮೀ ಟ್ರೇಡರ್ಸ್',
      s1CompanyHint: '108 ಅಕ್ಷರಗಳ ಅವಕಹಡ ಚಕ್ರದ ಮೂಲಕ ನಾಮ ನಕ್ಷತ್ರ, ಪಾದ ಮತ್ತು ರಾಶಿ ಪಡೆಯಲು ಹೆಸರು ನಮೂದಿಸಿ.',
      s1DetectedSyllable: 'ಗುರುತಿಸಿದ ಅಕ್ಷರ', s1ManualOverride: 'ಕೈಯಿಂದ ಬದಲಾವಣೆ', s1AutoNama: 'ಸ್ವಯಂ ನಾಮ',
      s1NamaNakManual: 'ನಾಮ ನಕ್ಷತ್ರ (ಕೈಯಿಂದ ಬದಲಾವಣೆ)', s1ResetAuto: 'ಸ್ವಯಂ ಮರುಹೊಂದಿಸಿ',
      s2SundayOpt: 'ಭಾನುವಾರ (ಶುದ್ಧವಿದ್ದರೆ)', s2HideBadCh: 'ಚಂದ್ರ 6/8/12 ಮರೆಮಾಡಿ',
      s2Sort: 'ಕ್ರಮ:', s2SortDate: 'ದಿನಾಂಕ ↑', s2SortTara: 'ಶ್ರೇಷ್ಠ ತಾರಾಬಲ', s2SortChandra: 'ಶ್ರೇಷ್ಠ ಚಂದ್ರಬಲ', s2SortUttara: 'ಉತ್ತರಾಯಣ',
      s2NoDates: 'ಯಾವುದೇ ದಿನಾಂಕ ಸಿಗಲಿಲ್ಲ. ವ್ಯಾಪ್ತಿಯನ್ನು ಹೆಚ್ಚಿಸಿ ಅಥವಾ ಫಿಲ್ಟರ್ ಬದಲಿಸಿ.',
      s2TaraEighth: 'ತಾರಾ/8ನೇ',
      s3From: 'ಇಂದ', s3To: 'ವರೆಗೆ', s3MinDur: 'ಕನಿಷ್ಠ(ನಿ.)',
      s3Diagnostics: 'ಶೋಧಕ ವಿವರ', s3WindowsFound: 'ಮುಹೂರ್ತಗಳು ಲಭ್ಯ', s3Events: 'ನಿರ್ಬಂಧಿಸಿದ / ಕತ್ತರಿಸಿದ ಭಾಗಗಳು',
      s3DaytimeScan: 'ಹಗಲು ಶೋಧನೆ', s3ZeroBlocked: 'ಈ ಶೋಧನೆಯಲ್ಲಿ ಯಾವುದೇ ಭಾಗ ನಿರ್ಬಂಧಿತವಾಗಿಲ್ಲ.',
      s3NoWindows: 'ಶಾಸ್ತ್ರೀಯ ಹಂತ-1 ಪರಿಶೀಲನೆಯಲ್ಲಿ ಯಾವುದೇ ಲಗ್ನ ಪಾಸಾಗಲಿಲ್ಲ. ಬೇರೆ ದಿನಾಂಕ ಪ್ರಯತ್ನಿಸಿ.',
      s3AddShortlist: 'ಪಟ್ಟಿಗೆ ಸೇರಿಸಿ', s3Score: 'ಅಂಕ', s3Panchaka: 'ಪಂಚಕ', s3Rem: 'ಶೇಷ',
      s3Lagna: 'ಲಗ್ನ', s3Pushkara: 'ಪುಷ್ಕರ D9', s3FiveGate: '5-ಹಂತ',
      s4ReorderHint: 'ಆಯ್ಕೆ ಮಾಡಿದ ಮುಹೂರ್ತಗಳನ್ನು ಕ್ರಮಗೊಳಿಸಿ ಮತ್ತು PDF ಡೌನ್‌ಲೋಡ್ ಮಾಡಿ.',
      s4Yajamana: 'ಯಜಮಾನರ ಹೆಸರು', s4Venue: 'ಸ್ಥಳ / ನಗರ',
      s4Empty: 'ಇನ್ನೂ ಯಾವುದೇ ಮುಹೂರ್ತ ಆಯ್ಕೆ ಮಾಡಿಲ್ಲ. ಹಂತ 3 ರಲ್ಲಿ ಆಯ್ಕೆ ಮಾಡಿ.',
      s4Option: 'ಆಯ್ಕೆ', s4PreferredOpts: 'ಶುಭ ಆಯ್ಕೆಗಳು', s4Mode: 'ವಿಧಾನ',
      s4BannerSub: 'ಸಂಪೂರ್ಣ ಮುಹೂರ್ತ ಎಂಜಿನ್'
    },
    hi: {
      modeMuhurthaShort: 'मुहूर्त', modeHoroscopeShort: 'जन्मपत्रिका', modePanchangaShort: 'पञ्चाङ्ग',
      modeDailyPanchanga: 'दैनिक पञ्चाङ्ग', modeParihara: 'परिहार एवं परामर्श',
      traySub: 'स्वस्तिश्री PDF पत्रिका हेतु शुभ मुहूर्त चुनें',
      dpTitle: 'दैनिक पञ्चाङ्ग',
      dpSubtitle: 'सूर्योदय आधारित दिनमान/8 पञ्चाङ्ग एवं नित्य सङ्कल्प।',
      dpPrev: '‹ पिछला', dpToday: 'आज', dpNext: 'अगला ›', dpDate: 'तिथि',
      dpLocation: 'स्थान', dpChangeLocation: 'स्थान बदलें',
      dpSankalpaTitle: 'आज का सङ्कल्प',
      dpSankalpaCompact: 'संक्षिप्त', dpSankalpaFull: 'पूर्ण पारम्परिक',
      dpCopySankalpa: 'सङ्कल्प कॉपी करें',
      dpSunCardTitle: 'सूर्योदय एवं सूर्यास्त',
      dpAngasTitle: 'पञ्चाङ्ग अङ्ग',
      dpKalasTitle: 'अशुभ एवं विशेष काल',
      dpShakaKali: 'शालिवाहन शक / कलियुग',
      dpEndsAt: 'अन्त', dpRemGv: 'घटी-विघटी',
      dpPreviewWaBtn: 'WhatsApp साझा पूर्वावलोकन',
      dpShareWaBtn: 'WhatsApp पर साझा करें',
      dpWaModalTitle: 'WhatsApp सन्देश पूर्वावलोकन',
      dpWaCopyText: 'पाठ कॉपी करें',
      dpWaClose: 'बन्द करें',
      dpCopied: 'कॉपी हो गया!',
      dpCopyFailed: 'कॉपी विफल — कृपया मैन्युअल रूप से कॉपी करें।',
      dpWaMetaNote: 'WhatsApp में *बोल्ड* और _इटैलिक_ स्वरूप इसी प्रकार दिखेगा।',
      dpTodayLabel: 'आज',
      hpDatePlaceholder: 'DD/MM/YYYY',
      hpTimePlaceholder: 'HH:MM',
      hpAm: 'पूर्वा', hpPm: 'अपरा',
      hpErrInvalidDate: 'सही तिथि दर्ज करें (DD/MM/YYYY)।',
      hpErrInvalidTime: 'सही समय दर्ज करें (01–12 घण्टे, 00–59 मिनट)।',
      hpOpenCalendar: 'कैलेंडर खोलें',
      hpOpenClock: 'समय चयन खोलें',
      hpDateHint: 'DD/MM/YYYY लिखें (स्लैश स्वतः आएगा) या पेस्ट करें',
      hpTimeHint: 'HH:MM या 24-घं. उदा. 1430 → 02:30 PM',
      hpPrintDialogNote: 'प्रिन्ट / सहेजने का संवाद खुला है:',
      hpPrintDialogTip: 'सर्वोत्तम परिणाम के लिए A4 पोर्ट्रेट और बैकग्राउन्ड ग्राफ़िक्स चुनें।',
      hpParentsLabel: 'माता-पिता', hpNameLabel: 'नाम',
      hpPlacePlaceholder: 'उदा. उडुपी, तिरुपति, वाराणसी, लन्दन...',
      hpSearching: 'विश्व में खोज जारी…',
      hpNoMatches: 'कोई परिणाम नहीं। नीचे अक्षांश/देशान्तर दर्ज करें।',
      hpOfflineSearch: 'ऑफ़लाइन — ऊपर से शहर चुनें या स्वयं दर्ज करें।',
      locSearchPlaceholder: 'कोई भी शहर खोजें (उदा. जयपुर, लन्दन)...',
      locPlaceName: 'स्थान का नाम', locTzLabel: 'समय क्षेत्र', locLat: 'अक्षांश (+उ)', locLon: 'देशान्तर (+पू)', locUtcOffset: 'UTC अन्तर (घं.)',
      astroModalTitle: 'ज्योतिषी / पुरोहित विवरण',
      astroModalDesc: 'इस उपकरण में सुरक्षित रहता है और सभी PDF पत्रिकाओं में स्वतः जुड़ता है।',
      astroNameLbl: 'ज्योतिषी / पुरोहित का नाम', astroTitleLbl: 'उपाधि / योग्यता (वैकल्पिक)',
      astroPhoneLbl: 'फ़ोन / WhatsApp', astroCityLbl: 'नगर / पता (वैकल्पिक)',
      astroClear: 'हटाएँ', astroSave: 'विवरण सहेजें',
      astroSavedNone: 'अभी कोई डिफ़ॉल्ट विवरण सुरक्षित नहीं है। सभी PDF हेतु एक बार जोड़ें।',
      astroEditDefault: 'विवरण सुधारें', astroIncludeInPdf: 'PDF में ज्योतिषी विवरण शामिल करें',
      practitionerSignIn: 'अभ्यासी प्रवेश', practitionerSignOut: 'साइन आउट',
      privacyPolicy: 'गोपनीयता नीति',
      close: 'बन्द करें',
      s1DetailsSuffix: 'विवरण', s1ModeNak: 'नक्षत्र', s1ModeBirth: 'जन्म कुण्डली',
      s1NameOpt: 'नाम (वैकल्पिक)', s1NamePh: 'पूरा नाम दर्ज करें',
      s1FatherOpt: 'पिता का नाम (वैकल्पिक)', s1FatherPh: 'पिता का नाम',
      s1MotherOpt: 'माता का नाम (वैकल्पिक)', s1MotherPh: 'माता का नाम',
      s1BirthPlace: 'जन्म स्थान', s1BirthTimePrec: 'जन्म समय (1-मि. सटीकता)',
      s1ChildGender: 'लिंग (पत्रिका हेतु)', s1JanmaNak: 'जन्म नक्षत्र', s1DerivedRashi: 'निर्मित जन्म राशि',
      s1AutoCalc: 'स्वतः गणना', s1PreviewPatrikaBtn: 'जन्मपत्रिका पूर्वावलोकन एवं PDF',
      s1EnterBirthBtn: 'जन्मपत्रिका हेतु जन्म विवरण दर्ज करें',
      s1AvoidAshtama: 'अष्टम चन्द्र वर्जित (राशि:', s1NoneNext30: 'अगले 30 दिनों में नहीं',
      s1DashaPrefix: 'दशा',
      s1BizModeTitle: 'व्यवसाय संरचना प्रकार',
      s1PartnerHint: 'दो प्रमुख भागीदारों का विवरण दर्ज करें — प्रमुख शेयरधारक एवं कार्यकारी भागीदार।',
      s1CompanyTitle: 'संस्था / ब्रांड नाम (अवकहड़ा चक्र)',
      s1CompanyLbl: 'कंपनी / संस्था का नाम',
      s1CompanyPh: 'उदा. श्री लक्ष्मी ट्रेडर्स',
      s1CompanyHint: '108 अक्षर अवकहड़ा चक्र से नाम नक्षत्र, पाद एवं राशि हेतु नाम लिखें।',
      s1DetectedSyllable: 'पहचाना गया अक्षर', s1ManualOverride: 'स्वयं चयनित', s1AutoNama: 'स्वतः नाम',
      s1NamaNakManual: 'नाम नक्षत्र (स्वयं परिवर्तन)', s1ResetAuto: 'स्वतः रीसेट करें',
      s2SundayOpt: 'रविवार (शुद्ध हो तो)', s2HideBadCh: 'चन्द्र 6/8/12 छिपाएँ',
      s2Sort: 'क्रम:', s2SortDate: 'तिथि ↑', s2SortTara: 'श्रेष्ठ ताराबल', s2SortChandra: 'श्रेष्ठ चन्द्रबल', s2SortUttara: 'उत्तरायण',
      s2NoDates: 'कोई तिथि नहीं मिली। अवधि बढ़ाएँ या फ़िल्टर बदलें।',
      s2TaraEighth: 'तारा/8वाँ',
      s3From: 'से', s3To: 'तक', s3MinDur: 'न्यूनतम(मि.)',
      s3Diagnostics: 'फ़िल्टर निदान', s3WindowsFound: 'मुहूर्त उपलब्ध', s3Events: 'अवरुद्ध/कटे अंश',
      s3DaytimeScan: 'दिन की जाँच', s3ZeroBlocked: 'इस जाँच में कोई भी अंश अवरुद्ध नहीं हुआ।',
      s3NoWindows: 'मुख्य स्तर-1 जाँच में कोई लग्न उत्तीर्ण नहीं हुआ। अन्य तिथि प्रयास करें।',
      s3AddShortlist: 'सूची में जोड़ें', s3Score: 'अंक', s3Panchaka: 'पञ्चक', s3Rem: 'शेष',
      s3Lagna: 'लग्न', s3Pushkara: 'पुष्कर D9', s3FiveGate: '5-द्वार',
      s4ReorderHint: 'चयनित मुहूर्तों को क्रमबद्ध करें और PDF डाउनलोड करें।',
      s4Yajamana: 'यजमान का नाम', s4Venue: 'स्थान / नगर',
      s4Empty: 'अभी कोई मुहूर्त चयनित नहीं है। चरण 3 में चयन करें।',
      s4Option: 'विकल्प', s4PreferredOpts: 'शुभ विकल्प', s4Mode: 'प्रकार',
      s4BannerSub: 'सम्पूर्ण मुहूर्त इंजन'
    },
    te: {
      modeMuhurthaShort: 'ముహూర్తం', modeHoroscopeShort: 'జాతకం', modePanchangaShort: 'పంచాంగం',
      modeDailyPanchanga: 'దైనందిన పంచాంగం', modeParihara: 'పరిహారం & సూచనలు',
      traySub: 'స్వస్తిశ్రీ PDF పత్రిక కోసం ముహూర్తాలను ఎంచుకోండి',
      dpTitle: 'దైనందిన పంచాంగం',
      dpSubtitle: 'సూర్యోదయ ఆధారిత దినమాన/8 పంచాంగం మరియు నిత్య సంకల్పం.',
      dpPrev: '‹ ముందు', dpToday: 'నేడు', dpNext: 'తరువాత ›', dpDate: 'తేదీ',
      dpLocation: 'స్థలం', dpChangeLocation: 'స్థలం మార్చండి',
      dpSankalpaTitle: 'నేటి సంకల్పం',
      dpSankalpaCompact: 'సంక్షిప్తం', dpSankalpaFull: 'పూర్తి సంప్రదాయ',
      dpCopySankalpa: 'సంకల్పం కాపీ చేయండి',
      dpSunCardTitle: 'సూర్యోదయం & సూర్యాస్తమయం',
      dpAngasTitle: 'పంచాంగ అంగాలు',
      dpKalasTitle: 'అశుభ & విశేష కాలాలు',
      dpShakaKali: 'శాలివాహన శకం / కలియుగం',
      dpEndsAt: 'అంతం', dpRemGv: 'ఘటి-విఘటి',
      dpPreviewWaBtn: 'WhatsApp షేర్ ప్రివ్యూ',
      dpShareWaBtn: 'WhatsApp లో షేర్ చేయండి',
      dpWaModalTitle: 'WhatsApp సందేశ ప్రివ్యూ',
      dpWaCopyText: 'వచనం కాపీ చేయండి',
      dpWaClose: 'మూసివేయండి',
      dpCopied: 'కాపీ అయింది!',
      dpCopyFailed: 'కాపీ విఫలమైంది — దయచేసి స్వయంగా కాపీ చేయండి.',
      dpWaMetaNote: 'WhatsApp లో *బోల్డ్* మరియు _ఇటాలిక్_ ఇదే విధంగా కనిపిస్తుంది.',
      dpTodayLabel: 'నేడు',
      hpDatePlaceholder: 'DD/MM/YYYY',
      hpTimePlaceholder: 'HH:MM',
      hpAm: 'ఉదయం', hpPm: 'మధ్యా/రాత్రి',
      hpErrInvalidDate: 'సరైన తేదీ నమోదు చేయండి (DD/MM/YYYY).',
      hpErrInvalidTime: 'సరైన సమయం నమోదు చేయండి (01–12 గంటలు, 00–59 నిమిషాలు).',
      hpOpenCalendar: 'క్యాలెండర్ తెరవండి',
      hpOpenClock: 'సమయ ఎంపిక తెరవండి',
      hpDateHint: 'DD/MM/YYYY టైప్ చేయండి (స్లాష్ వాటంతట అదే వస్తుంది) లేదా పేస్ట్ చేయండి',
      hpTimeHint: 'HH:MM లేదా 24-గం. ఉదా: 1430 → 02:30 PM',
      hpPrintDialogNote: 'ప్రింట్ / సేవ్ డైలాగ్ తెరవబడింది:',
      hpPrintDialogTip: 'మంచి ఫలితం కోసం A4 పోర్ట్రెయిట్ మరియు బ్యాక్‌గ్రౌండ్ గ్రాఫిక్స్ ఎంచుకోండి.',
      hpParentsLabel: 'తల్లిదండ్రులు', hpNameLabel: 'పేరు',
      hpPlacePlaceholder: 'ఉదా: ఉడుపి, తిరుపతి, హైదరాబాద్, లండన్...',
      hpSearching: 'ప్రపంచవ్యాప్తంగా వెతుకుతోంది…',
      hpNoMatches: 'ఫలితాలు దొరకలేదు. క్రింద అక్షాంశం/రేఖాంశం నమోదు చేయండి.',
      hpOfflineSearch: 'ఆఫ్‌లైన్ — పై నగరాన్ని ఎంచుకోండి లేదా మాన్యువల్‌గా నమోదు చేయండి.',
      locSearchPlaceholder: 'ఏ నగరాన్నైనా వెతకండి (ఉదా: విజయవాడ, లండన్)...',
      locPlaceName: 'స్థలం పేరు', locTzLabel: 'సమయ మండలి', locLat: 'అక్షాంశం (+ఉ)', locLon: 'రేఖాంశం (+తూ)', locUtcOffset: 'UTC తేడా (గం.)',
      astroModalTitle: 'జ్యోతిష్కుడు / పురోహితుల వివరాలు',
      astroModalDesc: 'ఈ పరికరంలో సేవ్ చేయబడి అన్ని PDF పత్రికలలో స్వయంచాలకంగా చేర్చబడుతుంది.',
      astroNameLbl: 'జ్యోతిష్కుడు / పురోహితుల పేరు', astroTitleLbl: 'బిరుదు / అర్హత (ఐచ్ఛికం)',
      astroPhoneLbl: 'ఫోన్ / WhatsApp', astroCityLbl: 'నగరం / చిరునామా (ఐచ్ఛికం)',
      astroClear: 'తొలగించు', astroSave: 'వివరాలు సేవ్ చేయి',
      astroSavedNone: 'డిఫాల్ట్ వివరాలు ఇంకా సేవ్ చేయలేదు. అన్ని PDF ల కోసం ఒకసారి చేర్చండి.',
      astroEditDefault: 'వివరాలు సవరించు', astroIncludeInPdf: 'PDF లో జ్యోతిష్కుల వివరాలు చేర్చు',
      practitionerSignIn: 'అభ్యాసి ప్రవేశం', practitionerSignOut: 'సైన్ అవుట్',
      privacyPolicy: 'గోప్యతా విధానం',
      close: 'మూసివేయి',
      s1DetailsSuffix: 'వివరాలు', s1ModeNak: 'నక్షత్రం', s1ModeBirth: 'జన్మ కుండలి',
      s1NameOpt: 'పేరు (ఐచ్ఛికం)', s1NamePh: 'పూర్తి పేరు నమోదు చేయండి',
      s1FatherOpt: 'తండ్రి పేరు (ఐచ్ఛికం)', s1FatherPh: 'తండ్రి పేరు',
      s1MotherOpt: 'తల్లి పేరు (ఐచ్ఛికం)', s1MotherPh: 'తల్లి పేరు',
      s1BirthPlace: 'జన్మ స్థలం', s1BirthTimePrec: 'పుట్టిన సమయం (1-ని. ఖచ్చితత్వం)',
      s1ChildGender: 'లింగం (పత్రిక కోసం)', s1JanmaNak: 'జన్మ నక్షత్రం', s1DerivedRashi: 'నిర్ధారిత జన్మ రాశి',
      s1AutoCalc: 'స్వయం గణన', s1PreviewPatrikaBtn: 'జన్మ పత్రిక ప్రివ్యూ & PDF',
      s1EnterBirthBtn: 'జన్మ పత్రిక కోసం జనన వివరాలు నమోదు చేయండి',
      s1AvoidAshtama: 'అష్టమ చంద్ర వర్జ్యం (రాశి:', s1NoneNext30: 'రాబోయే 30 రోజుల్లో లేదు',
      s1DashaPrefix: 'దశ',
      s1BizModeTitle: 'వ్యాపార విధానం',
      s1PartnerHint: 'ఇద్దరు ప్రధాన భాగస్వాముల వివరాలు నమోదు చేయండి.',
      s1CompanyTitle: 'సంస్థ / బ్రాండ్ పేరు (అవకహడ చక్రం)',
      s1CompanyLbl: 'కంపెనీ / సంస్థ పేరు',
      s1CompanyPh: 'ఉదా: శ్రీ లక్ష్మీ ట్రేడర్స్',
      s1CompanyHint: '108 అక్షరాల అవకహడ చక్రం ద్వారా నామ నక్షత్రం, పాదం, రాశి కోసం పేరు రాయండి.',
      s1DetectedSyllable: 'గుర్తించిన అక్షరం', s1ManualOverride: 'మాన్యువల్ ఎంపిక', s1AutoNama: 'స్వయం నామం',
      s1NamaNakManual: 'నామ నక్షత్రం (మాన్యువల్)', s1ResetAuto: 'స్వయం రీసెట్',
      s2SundayOpt: 'ఆదివారం (శుద్ధమైతే)', s2HideBadCh: 'చంద్ర 6/8/12 దాచు',
      s2Sort: 'క్రమం:', s2SortDate: 'తేదీ ↑', s2SortTara: 'ఉత్తమ తారాబలం', s2SortChandra: 'ఉత్తమ చంద్రబలం', s2SortUttara: 'ఉత్తరాయణం',
      s2NoDates: 'ఏ తేదీలు దొరకలేదు. పరిధిని పెంచండి లేదా ఫిల్టర్ మార్చండి.',
      s2TaraEighth: 'తార/8వ',
      s3From: 'నుండి', s3To: 'వరకు', s3MinDur: 'కనిష్టం(ని.)',
      s3Diagnostics: 'ఫిల్టర్ విశ్లేషణ', s3WindowsFound: 'ముహూర్తాలు లభ్యం', s3Events: 'నిరోధించిన భాగాలు',
      s3DaytimeScan: 'పగటి శోధన', s3ZeroBlocked: 'ఈ శోధనలో ఏ భాగమూ నిరోధించబడలేదు.',
      s3NoWindows: 'స్థాయి-1 పరీక్షలో ఏ లగ్నమూ అర్హత పొందలేదు. మరో తేదీ ప్రయత్నించండి.',
      s3AddShortlist: 'జాబితాలో చేర్చు', s3Score: 'స్కోరు', s3Panchaka: 'పంచకం', s3Rem: 'శేషం',
      s3Lagna: 'లగ్నం', s3Pushkara: 'పుష్కర D9', s3FiveGate: '5-దశలు',
      s4ReorderHint: 'ఎంచుకున్న ముహూర్తాలను క్రమబద్ధీకరించి PDF డౌన్‌లోడ్ చేయండి.',
      s4Yajamana: 'యజమాని పేరు', s4Venue: 'స్థలం / నగరం',
      s4Empty: 'ఇంకా ముహూర్తాలు ఎంచుకోలేదు. దశ 3 లో ఎంచుకోండి.',
      s4Option: 'ఎంపిక', s4PreferredOpts: 'శుభ ఎంపికలు', s4Mode: 'విధానం',
      s4BannerSub: 'సంపూర్ణ ముహూర్త యంత్రం'
    },
    ta: {
      modeMuhurthaShort: 'முகூர்த்தம்', modeHoroscopeShort: 'ஜாதகம்', modePanchangaShort: 'பஞ்சாங்கம்',
      modeDailyPanchanga: 'தினசரி பஞ்சாங்கம்', modeParihara: 'பரிகாரம் & பரிந்துரை',
      traySub: 'ஸ்வஸ்திஸ்ரீ PDF பத்திரிகைக்கான முகூர்த்தங்களைத் தேர்ந்தெடுக்கவும்',
      dpTitle: 'தினசரி பஞ்சாங்கம்',
      dpSubtitle: 'சூரியோதய அடிப்படையிலான தினமானம்/8 பஞ்சாங்கம் மற்றும் சங்கல்பம்.',
      dpPrev: '‹ முந்தைய', dpToday: 'இன்று', dpNext: 'அடுத்த ›', dpDate: 'தேதி',
      dpLocation: 'இடம்', dpChangeLocation: 'இடம் மாற்று',
      dpSankalpaTitle: 'இன்றைய சங்கல்பம்',
      dpSankalpaCompact: 'சுருக்கம்', dpSankalpaFull: 'முழு பாரம்பரியம்',
      dpCopySankalpa: 'சங்கல்பம் நகலெடு',
      dpSunCardTitle: 'சூரியோதயம் & சூரியாஸ்தமனம்',
      dpAngasTitle: 'பஞ்சாங்க அங்கங்கள்',
      dpKalasTitle: 'அசுப & சிறப்பு காலங்கள்',
      dpShakaKali: 'சாலிவாஹன சகம் / கலியுகம்',
      dpEndsAt: 'முடிவு', dpRemGv: 'கடிகை-விகடிகை',
      dpPreviewWaBtn: 'WhatsApp முன்னோட்டம்',
      dpShareWaBtn: 'WhatsApp இல் பகிர்',
      dpWaModalTitle: 'WhatsApp செய்தி முன்னோட்டம்',
      dpWaCopyText: 'உரையை நகலெடு',
      dpWaClose: 'மூடு',
      dpCopied: 'நகலெடுக்கப்பட்டது!',
      dpCopyFailed: 'நகலெடுக்க முடியவில்லை — கைமுறையாக நகலெடுக்கவும்.',
      dpWaMetaNote: 'WhatsApp இல் *தடித்த* மற்றும் _சாய்ந்த_ எழுத்துக்கள் இவ்வாறு தோன்றும்.',
      dpTodayLabel: 'இன்று',
      hpDatePlaceholder: 'DD/MM/YYYY',
      hpTimePlaceholder: 'HH:MM',
      hpAm: 'காலை', hpPm: 'மாலை/இரவு',
      hpErrInvalidDate: 'சரியான தேதியை உள்ளிடவும் (DD/MM/YYYY).',
      hpErrInvalidTime: 'சரியான நேரத்தை உள்ளிடவும் (01–12 மணி, 00–59 நிமிடம்).',
      hpOpenCalendar: 'நாட்காட்டியைத் திற',
      hpOpenClock: 'நேரத் தேர்வைத் திற',
      hpDateHint: 'DD/MM/YYYY என தட்டச்சு செய்க அல்லது ஒட்டவும்',
      hpTimeHint: 'HH:MM அல்லது 24-மணி எ.கா. 1430 → 02:30 PM',
      hpPrintDialogNote: 'அச்சு / சேமிப்பு சாளரம் திறக்கப்பட்டது:',
      hpPrintDialogTip: 'சிறந்த முடிவிற்கு A4 போர்ட்ரெய்ட் மற்றும் பின்னணி படங்களை இயக்கவும்.',
      hpParentsLabel: 'பெற்றோர்', hpNameLabel: 'பெயர்',
      hpPlacePlaceholder: 'எ.கா: சென்னை, மதுரை, உடுப்பி, லண்டன்...',
      hpSearching: 'உலகம் முழுவதும் தேடுகிறது…',
      hpNoMatches: 'பொருத்தம் இல்லை. கீழே அட்ச/தீர்க்கரேகையை உள்ளிடவும்.',
      hpOfflineSearch: 'ஆஃப்லைன் — மேலே உள்ள நகரைத் தேர்ந்தெடுக்கவும் அல்லது கைமுறையாக உள்ளிடவும்.',
      locSearchPlaceholder: 'எந்த நகரையும் தேடுங்கள் (எ.கா: சென்னை, லண்டன்)...',
      locPlaceName: 'இடத்தின் பெயர்', locTzLabel: 'நேர மண்டலம்', locLat: 'அட்சரேகை (+வ)', locLon: 'தீர்க்கரேகை (+கி)', locUtcOffset: 'UTC வேறுபாடு (மணி)',
      astroModalTitle: 'ஜோதிடர் / புரோகிதர் விவரம்',
      astroModalDesc: 'இக்கருவியில் சேமிக்கப்பட்டு அனைத்து PDF பத்திரிகைகளிலும் தானாக சேர்க்கப்படும்.',
      astroNameLbl: 'ஜோதிடர் / புரோகிதர் பெயர்', astroTitleLbl: 'பட்டம் / தகுதி (விருப்பம்)',
      astroPhoneLbl: 'தொலைபேசி / WhatsApp', astroCityLbl: 'நகரம் / முகவரி (விருப்பம்)',
      astroClear: 'அழி', astroSave: 'சேமி',
      astroSavedNone: 'இயல்பு விவரம் சேமிக்கப்படவில்லை. அனைத்து PDF களுக்கும் ஒருமுறை சேர்க்கவும்.',
      astroEditDefault: 'விவரம் திருத்து', astroIncludeInPdf: 'PDF இல் ஜோதிடர் விவரம் சேர்',
      practitionerSignIn: 'பயிற்சியாளர் உள்நுழைவு', practitionerSignOut: 'வெளியேறு',
      privacyPolicy: 'தனியுரிமைக் கொள்கை',
      close: 'மூடு',
      s1DetailsSuffix: 'விவரங்கள்', s1ModeNak: 'நட்சத்திரம்', s1ModeBirth: 'பிறந்த ஜாதகம்',
      s1NameOpt: 'பெயர் (விருப்பம்)', s1NamePh: 'முழுப் பெயரை உள்ளிடவும்',
      s1FatherOpt: 'தந்தை பெயர் (விருப்பம்)', s1FatherPh: 'தந்தை பெயர்',
      s1MotherOpt: 'தாய் பெயர் (விருப்பம்)', s1MotherPh: 'தாய் பெயர்',
      s1BirthPlace: 'பிறந்த இடம்', s1BirthTimePrec: 'பிறந்த நேரம் (1-நிமி துல்லியம்)',
      s1ChildGender: 'பாலினம் (பத்திரிகைக்கு)', s1JanmaNak: 'ஜன்ம நட்சத்திரம்', s1DerivedRashi: 'ஜன்ம ராசி',
      s1AutoCalc: 'தானியங்கி கணக்கீடு', s1PreviewPatrikaBtn: 'ஜன்ம பத்திரிகை முன்னோட்டம் & PDF',
      s1EnterBirthBtn: 'ஜன்ம பத்திரிகைக்கு பிறப்பு விவரம் உள்ளிடவும்',
      s1AvoidAshtama: 'அஷ்டம சந்திரன் விலக்கு (ராசி:', s1NoneNext30: 'அடுத்த 30 நாட்களில் இல்லை',
      s1DashaPrefix: 'தசை',
      s1BizModeTitle: 'வணிக அமைப்பு முறை',
      s1PartnerHint: 'இரண்டு முக்கிய பங்குதாரர்களின் விவரங்களை உள்ளிடவும்.',
      s1CompanyTitle: 'நிறுவனம் / பிராண்ட் பெயர் (அவகஹட சக்கரம்)',
      s1CompanyLbl: 'நிறுவனத்தின் பெயர்',
      s1CompanyPh: 'எ.கா: ஸ்ரீ லக்ஷ்மி டிரேடர்ஸ்',
      s1CompanyHint: 'நாம நட்சத்திரம், பாதம் மற்றும் ராசியைக் காண பெயரை உள்ளிடவும்.',
      s1DetectedSyllable: 'கண்டறிந்த எழுத்து', s1ManualOverride: 'கைமுறை மாற்றம்', s1AutoNama: 'தானியங்கி நாமம்',
      s1NamaNakManual: 'நாம நட்சத்திரம் (கைமுறை)', s1ResetAuto: 'தானியங்கிக்கு மாற்று',
      s2SundayOpt: 'ஞாயிறு (சுத்தமாக இருப்பின்)', s2HideBadCh: 'சந்திரன் 6/8/12 மறை',
      s2Sort: 'வரிசை:', s2SortDate: 'தேதி ↑', s2SortTara: 'சிறந்த தாராபலம்', s2SortChandra: 'சிறந்த சந்திரபலம்', s2SortUttara: 'உத்தராயணம்',
      s2NoDates: 'தேதிகள் கிடைக்கவில்லை. வரம்பை விரிவாக்கவும்.',
      s2TaraEighth: 'தாரா/8-ஆம்',
      s3From: 'முதல்', s3To: 'வரை', s3MinDur: 'குறைந்தது(நி)',
      s3Diagnostics: 'வடிகட்டி பகுப்பாய்வு', s3WindowsFound: 'முகூர்த்தங்கள் உள்ளன', s3Events: 'தடுக்கப்பட்ட பகுதிகள்',
      s3DaytimeScan: 'பகல் ஆய்வு', s3ZeroBlocked: 'இந்த ஆய்வில் எதுவும் தடுக்கப்படவில்லை.',
      s3NoWindows: 'நிலை-1 ஆய்வில் லக்னங்கள் தேர்வாகவில்லை. வேறு தேதியை முயற்சிக்கவும்.',
      s3AddShortlist: 'பட்டியலில் சேர்', s3Score: 'மதிப்பெண்', s3Panchaka: 'பஞ்சகம்', s3Rem: 'மீதி',
      s3Lagna: 'லக்னம்', s3Pushkara: 'புஷ்கர D9', s3FiveGate: '5-நிலை',
      s4ReorderHint: 'தேர்ந்தெடுத்த முகூர்த்தங்களை வரிசைப்படுத்தி PDF பதிவிறக்கவும்.',
      s4Yajamana: 'யஜமானர் பெயர்', s4Venue: 'இடம் / நகரம்',
      s4Empty: 'முகூர்த்தம் இன்னும் தேர்ந்தெடுக்கப்படவில்லை. நிலை 3 இல் சேர்க்கவும்.',
      s4Option: 'விருப்பம்', s4PreferredOpts: 'சுப விருப்பங்கள்', s4Mode: 'முறை',
      s4BannerSub: 'முழுமையான முகூர்த்த எஞ்சின்'
    },
    sa: {
      modeMuhurthaShort: 'मुहूर्तः', modeHoroscopeShort: 'पत्रिका', modePanchangaShort: 'पञ्चाङ्गम्',
      modeDailyPanchanga: 'दैनिक पञ्चाङ्गम्', modeParihara: 'परिहारः निर्देशश्च',
      traySub: 'स्वस्तिश्री PDF पत्रिकायै शुभमुहूर्तान् चिनुत',
      dpTitle: 'दैनिक पञ्चाङ्गम्',
      dpSubtitle: 'सूर्योदयाधारितं दिनमान/8 पञ्चाङ्गं नित्यसङ्कल्पश्च।',
      dpPrev: '‹ पूर्वम्', dpToday: 'अद्य', dpNext: 'परम् ›', dpDate: 'तिथिः',
      dpLocation: 'स्थानम्', dpChangeLocation: 'स्थानं परिवर्तयतु',
      dpSankalpaTitle: 'अद्यतनः सङ्कल्पः',
      dpSankalpaCompact: 'संक्षिप्तः', dpSankalpaFull: 'पूर्णः पारम्परिकः',
      dpCopySankalpa: 'सङ्कल्पं प्रतिलिख्यतु',
      dpSunCardTitle: 'सूर्योदयः सूर्यास्तश्च',
      dpAngasTitle: 'पञ्चाङ्ग अङ्गानि',
      dpKalasTitle: 'अशुभ विशेषकालाः',
      dpShakaKali: 'शालिवाहन शकः / कलियुगम्',
      dpEndsAt: 'अन्तः', dpRemGv: 'घटी-विघटी',
      dpPreviewWaBtn: 'WhatsApp पूर्वावलोकनम्',
      dpShareWaBtn: 'WhatsApp द्वारा प्रेषयतु',
      dpWaModalTitle: 'WhatsApp सन्देश पूर्वावलोकनम्',
      dpWaCopyText: 'पाठं प्रतिलिख्यतु',
      dpWaClose: 'पिदधातु',
      dpCopied: 'प्रतिलिखितम्!',
      dpCopyFailed: 'प्रतिलिपिः विफला — हस्ततः प्रतिलिख्यतु।',
      dpWaMetaNote: 'WhatsApp मध्ये *स्थूलम्* तथा _तिरस्कृतम्_ एवम् दृश्यते।',
      dpTodayLabel: 'अद्य',
      hpDatePlaceholder: 'DD/MM/YYYY',
      hpTimePlaceholder: 'HH:MM',
      hpAm: 'प्रातः', hpPm: 'सायम्',
      hpErrInvalidDate: 'समीचीनां तिथिं लिखतु (DD/MM/YYYY)।',
      hpErrInvalidTime: 'समीचीनं समयं लिखतु (01–12 हो., 00–59 नि.)।',
      hpOpenCalendar: 'दिनदर्शिकां उद्घाटयतु',
      hpOpenClock: 'समयचयनं उद्घाटयतु',
      hpDateHint: 'DD/MM/YYYY लिखतु अथवा प्रतिलिप्य योजयतु',
      hpTimeHint: 'HH:MM अथवा 24-हो. उदा. 1430 → 02:30 PM',
      hpPrintDialogNote: 'मुद्रण संवादः उद्घाटितः:',
      hpPrintDialogTip: 'उत्तमपरिणामाय A4 ऊर्ध्वपत्रं पृष्ठचित्रं च चिनुत।',
      hpParentsLabel: 'पित्रौ', hpNameLabel: 'नाम',
      hpPlacePlaceholder: 'उदा. उडुपी, वाराणसी, लन्दन...',
      hpSearching: 'विश्वे अन्वेषणम्…',
      hpNoMatches: 'न लब्धम्। अधः अक्षांश/देशान्तरं लिखतु।',
      hpOfflineSearch: 'सम्पर्करहितम् — उपरि नगरं चिनुत अथवा लिखतु।',
      locSearchPlaceholder: 'नगरं अन्वेषयतु...',
      locPlaceName: 'स्थाननाम', locTzLabel: 'समयक्षेत्रम्', locLat: 'अक्षांशः (+उ)', locLon: 'देशान्तरः (+पू)', locUtcOffset: 'UTC अन्तरम् (हो.)',
      astroModalTitle: 'दैवज्ञस्य / पुरोहितस्य विवरणम्',
      astroModalDesc: 'अस्मिन् यन्त्रे रक्षितं सर्वेषु PDF पत्रेषु स्वतः योज्यते।',
      astroNameLbl: 'दैवज्ञस्य नाम', astroTitleLbl: 'उपाधिः (ऐच्छिकम्)',
      astroPhoneLbl: 'दूरवाणी / WhatsApp', astroCityLbl: 'नगरम् / सङ्केतः (ऐच्छिकम्)',
      astroClear: 'मृजतु', astroSave: 'रक्षतु',
      astroSavedNone: 'किमपि विवरणं न रक्षितम्। एकवारं प्रविशतु।',
      astroEditDefault: 'संशोधयतु', astroIncludeInPdf: 'PDF मध्ये दैवज्ञविवरणं योजयतु',
      practitionerSignIn: 'अभ्यासि प्रवेशः', practitionerSignOut: 'निर्गच्छतु',
      privacyPolicy: 'गोपनीयता नीतिः',
      close: 'पिदधातु',
      s1DetailsSuffix: 'विवरणम्', s1ModeNak: 'नक्षत्रम्', s1ModeBirth: 'जन्मकुण्डली',
      s1NameOpt: 'नाम (ऐच्छिकम्)', s1NamePh: 'पूर्णनाम लिखतु',
      s1FatherOpt: 'पितुः नाम (ऐच्छिकम्)', s1FatherPh: 'पितुः नाम',
      s1MotherOpt: 'मातुः नाम (ऐच्छिकम्)', s1MotherPh: 'मातुः नाम',
      s1BirthPlace: 'जन्म स्थानम्', s1BirthTimePrec: 'जन्म समयः (1-नि. सूक्ष्मता)',
      s1ChildGender: 'लिङ्गम्', s1JanmaNak: 'जन्म नक्षत्रम्', s1DerivedRashi: 'निश्चित जन्मराशिः',
      s1AutoCalc: 'स्वतः गणना', s1PreviewPatrikaBtn: 'जन्मपत्रिका पूर्वावलोकनम् PDF',
      s1EnterBirthBtn: 'जन्मपत्रिकायै जन्मविवरणं प्रविशतु',
      s1AvoidAshtama: 'अष्टमचन्द्रः वर्ज्यः (राशिः:', s1NoneNext30: 'आगामिषु 30 दिनेषु नास्ति',
      s1DashaPrefix: 'दशा',
      s1BizModeTitle: 'व्यापार प्रकारः',
      s1PartnerHint: 'द्वयोः प्रमुखयोः सहभागिनोः विवरणं लिखतु।',
      s1CompanyTitle: 'संस्था नाम (अवकहड चक्रम्)',
      s1CompanyLbl: 'संस्थायाः नाम',
      s1CompanyPh: 'उदा. श्री लक्ष्मी आपणाः',
      s1CompanyHint: 'नाम नक्षत्र पाद राशये नाम लिखतु।',
      s1DetectedSyllable: 'दृष्टः अक्षरः', s1ManualOverride: 'स्वयम् परिवर्तितम्', s1AutoNama: 'स्वतः नाम',
      s1NamaNakManual: 'नाम नक्षत्रम् (परिवर्तनम्)', s1ResetAuto: 'पुनः स्थापयतु',
      s2SundayOpt: 'रविवासरः (शुद्धः चेत्)', s2HideBadCh: 'चन्द्र 6/8/12 गोपयतु',
      s2Sort: 'क्रमः:', s2SortDate: 'तिथिः ↑', s2SortTara: 'श्रेष्ठताराबलम्', s2SortChandra: 'श्रेष्ठचन्द्रबलम्', s2SortUttara: 'उत्तरायणम्',
      s2NoDates: 'तिथयः न लब्धाः। अवधिं वर्धयतु।',
      s2TaraEighth: 'तारा/8मः',
      s3From: 'तः', s3To: 'पर्यन्तम्', s3MinDur: 'न्यून(नि.)',
      s3Diagnostics: 'शोधक विवरणम्', s3WindowsFound: 'मुहूर्ताः लब्धाः', s3Events: 'अवरुद्धांशाः',
      s3DaytimeScan: 'दिवसशोधनम्', s3ZeroBlocked: 'कोऽपि अंशः न अवरुद्धः।',
      s3NoWindows: 'कोऽपि लग्नः न उत्तीर्णः। अपरां तिथिं परीक्षतु।',
      s3AddShortlist: 'सूच्यां योजयतु', s3Score: 'अङ्काः', s3Panchaka: 'पञ्चकम्', s3Rem: 'शेषः',
      s3Lagna: 'लग्नम्', s3Pushkara: 'पुष्कर D9', s3FiveGate: '5-द्वार',
      s4ReorderHint: 'चयनितमुहूर्तान् क्रमयित्वा PDF अवतरतु।',
      s4Yajamana: 'यजमान नाम', s4Venue: 'स्थानम् / नगरम्',
      s4Empty: 'न कोऽपि मुहूर्तः चयनितः। चरण 3 मध्ये चिनुत।',
      s4Option: 'विकल्पः', s4PreferredOpts: 'शुभविकल्पाः', s4Mode: 'विधिः',
      s4BannerSub: 'सम्पूर्ण मुहूर्त यन्त्रम्'
    }
  };

  function buildSankalpaCompact(p, lang) {
    switch (lang) {
      case 'kn':
        return `ಶಾಲಿವಾಹನ ಶಕ ${p.gataShali}, ${p.samvatsara} ನಾಮ ಸಂವತ್ಸರೇ, ${p.ayana} ಅಯನೇ, ${p.ritu} ಋತೌ, ${p.masa} ಮಾಸೇ, ${p.paksha} ಪಕ್ಷೇ, ${p.tithi} ತಿಥೌ, ${p.vara} ವಾಸರೇ, ${p.nakshatra} ನಕ್ಷತ್ರೇ, ${p.yoga} ಯೋಗೇ, ${p.karana} ಕರಣೇ`;
      case 'hi':
        return `शालिवाहन शक ${p.gataShali}, ${p.samvatsara} नाम संवत्सरे, ${p.ayana} अयने, ${p.ritu} ऋतौ, ${p.masa} मासे, ${p.paksha} पक्षे, ${p.tithi} तिथौ, ${p.vara} वासरे, ${p.nakshatra} नक्षत्रे, ${p.yoga} योगे, ${p.karana} करणे`;
      case 'te':
        return `శాలివాహన శక ${p.gataShali}, ${p.samvatsara} నామ సంవత్సరే, ${p.ayana} అయనే, ${p.ritu} ఋతౌ, ${p.masa} మాసే, ${p.paksha} పక్షే, ${p.tithi} తిథౌ, ${p.vara} వాసరే, ${p.nakshatra} నక్షత్రే, ${p.yoga} యోగే, ${p.karana} కరణే`;
      case 'ta':
        return `சாலிவாஹன சக ${p.gataShali}, ${p.samvatsara} நாம சம்வத்ஸரே, ${p.ayana} அயனே, ${p.ritu} ருதௌ, ${p.masa} மாஸே, ${p.paksha} பக்ஷே, ${p.tithi} திதௌ, ${p.vara} வாஸரே, ${p.nakshatra} நக்ஷத்ரே, ${p.yoga} யோகே, ${p.karana} கரணே`;
      case 'sa':
        return `शालिवाहन शके ${p.gataShali}, ${p.samvatsara} नाम संवत्सरे, ${p.ayana} अयने, ${p.ritu} ऋतौ, ${p.masa} मासे, ${p.paksha} पक्षे, ${p.tithi} तिथौ, ${p.vara} वासरे, ${p.nakshatra} नक्षत्रे, ${p.yoga} योगे, ${p.karana} करणे`;
      default:
        return `Shalivahana Shaka ${p.gataShali}, ${p.samvatsara} nama samvatsare, ${p.ayana} ayane, ${p.ritu} ritau, ${p.masa} mase, ${p.paksha} pakshe, ${p.tithi} tithau, ${p.vara} vasare, ${p.nakshatra} nakshatre, ${p.yoga} yoge, ${p.karana} karane`;
    }
  }

  function buildSankalpaFull(p, lang) {
    const compact = buildSankalpaCompact(p, lang);
    switch (lang) {
      case 'kn':
        return `ಶುಭೇ ಶೋಭನೇ ಮುಹೂರ್ತೇ, ಆದ್ಯ ಶ್ರೀ ಬ್ರಹ್ಮಣಃ ದ್ವಿತೀಯ ಪರಾರ್ಧೇ, ಶ್ವೇತ ವರಾಹ ಕಲ್ಪೇ, ವೈವಸ್ವತ ಮನ್ವಂತರೇ, ಅಷ್ಟಾವಿಂಶತಿತಮೇ ಕಲಿಯುಗೇ, ಕಲಿ ಪ್ರಥಮ ಚರಣೇ, ಜಂಬೂದ್ವೀಪೇ, ಭಾರತ ಖಂಡೇ, ಭಾರತ ವರ್ಷೇ, ಮೇರೋಃ ದಕ್ಷಿಣೇ ಪಾರ್ಶ್ವೇ, ${p.locationName} ನಗರೇ, ${compact}, ಏವಂ ಗುಣ ವಿಶೇಷಣ ವಿಶಿಷ್ಟಾಯಾಂ ಶುಭತಿಥೌ...`;
      case 'hi':
        return `शुभे शोभने मुहूर्ते, अद्य श्री ब्रह्मणः द्वितीय परार्धे, श्वेत वराह कल्पे, वैवस्वत मन्वन्तरे, अष्टाविंशतितमे कलियुगे, कलि प्रथम चरणे, जम्बूद्वीपे, भरत खण्डे, भरत वर्षे, मेरोः दक्षिणे पार्श्वे, ${p.locationName} नगरे, ${compact}, एवं गुण विशेषण विशिष्टायां शुभतिथौ...`;
      case 'te':
        return `శుభే శోభనే ముహూర్తే, అద్య శ్రీ బ్రహ్మణః ద్వితీయ పరార్ధే, శ్వేత వరాహ కల్పే, వైవస్వత మన్వంతరే, అష్టావింశతితమే కలియుగే, కలి ప్రథమ చరణే, జంబూద్వీపే, భరత ఖండే, భరత వర్షే, మేరోః దక్షిణే పార్శ్వే, ${p.locationName} నగరే, ${compact}, ఏవం గుణ విశేషణ విశిష్టాయాం శుభతిథౌ...`;
      case 'ta':
        return `சுபே சோபனே முகூர்த்தே, அத்ய ஸ்ரீ பிரம்மண: த்விதீய பரார்தே, ஸ்வேத வராஹ கல்பே, வைவஸ்வத மன்வந்தரே, அஷ்டாவிம்சதிதமே கலியுகே, கலி பிரதம சரணே, ஜம்பூத்வீபே, பரத கண்டே, பரத வர்ஷே, மேரோ: தக்ஷிணே பார்ஷ்வே, ${p.locationName} நகரே, ${compact}, ஏவம் குண விசேஷண விசிஷ்டாயாம் சுபதிதௌ...`;
      case 'sa':
        return `शुभे शोभने मुहूर्ते, अद्य श्री ब्रह्मणः द्वितीय परार्धे, श्वेत वराह कल्पे, वैवस्वत मन्वन्तरे, अष्टाविंशतितमे कलियुगे, कलि प्रथम चरणे, जम्बूद्वीपे, भरत खण्डे, भरत वर्षे, मेरोः दक्षिणे पार्श्वे, ${p.locationName} नगरे, ${compact}, एवं गुण विशेषण विशिष्टायां शुभतिथौ...`;
      default:
        return `Shubhe Shobhane Muhurte, Adya Shri Brahmanah dvitiya parardhe, Shveta Varaha kalpe, Vaivasvata manvantare, Ashtavimshatitame Kaliyuge, Kali prathama charane, Jambudvipe, Bharata khande, Bharata varshe, Meroh dakshine parshve, ${p.locationName} nagare, ${compact}, evam guna visheshana vishishtayam shubhatithau...`;
    }
  }

  function mergeInto(JI) {
    if (!JI) return;
    Object.keys(EXTRA_UI).forEach((lang) => {
      if (JI.UI && JI.UI[lang]) {
        Object.assign(JI.UI[lang], EXTRA_UI[lang]);
      }
    });
    JI.SAMVATSARAS = SAMVATSARAS;
    JI.TARABALAS = TARABALAS;
    JI.KOOTAS = KOOTAS;
    JI.KALAS = KALAS;
    JI.TIME_PREFIXES = TIME_PREFIXES;
    JI.VARAS_FULL = VARAS_FULL;
    JI.UNITS = UNITS;
    JI.DIRECTIONS = DIRECTIONS;
    JI.PITRU_UI = PITRU_UI;

    JI.samvatsara = (idx0, lang) => {
      const l = JI.normLang(lang);
      const arr = SAMVATSARAS[l] || SAMVATSARAS.en;
      return arr[((idx0 % 60) + 60) % 60];
    };
    JI.tarabala = (idx1to9, lang) => {
      const l = JI.normLang(lang);
      const arr = TARABALAS[l] || TARABALAS.en;
      return arr[((Math.max(1, Math.floor(idx1to9)) - 1) % 9 + 9) % 9];
    };
    JI.tarabalaByEn = (enName, lang) => {
      const s = String(enName || '').toLowerCase();
      const idx = TARABALAS.en.findIndex((t) => s.includes(t.toLowerCase()));
      return idx >= 0 ? JI.tarabala(idx + 1, lang) : enName;
    };
    JI.koota = (id, lang) => {
      const entry = KOOTAS[String(id || '').toUpperCase()];
      return entry ? (entry[JI.normLang(lang)] || entry.en) : id;
    };
    JI.kala = (id, lang) => {
      const entry = KALAS[String(id || '').toUpperCase()];
      return entry ? (entry[JI.normLang(lang)] || entry.en) : id;
    };
    JI.varaFull = (dow0Sun, lang) => {
      const arr = VARAS_FULL[JI.normLang(lang)] || VARAS_FULL.en;
      return arr[((dow0Sun % 7) + 7) % 7];
    };
    JI.ayanamshaName = (id, lang) => {
      const m = AYANA_SHORT_UI[JI.normLang(lang)] || AYANA_SHORT_UI.en;
      return id === 'KP' ? m.KP : m.LAHIRI;
    };
    JI.timePrefix = (key, lang) => {
      const m = TIME_PREFIXES[JI.normLang(lang)] || TIME_PREFIXES.en;
      return m[key] || '';
    };
    JI.unit = (key, lang) => {
      const m = UNITS[JI.normLang(lang)] || UNITS.en;
      return m[key] || key;
    };
    JI.direction = (key, lang) => {
      const m = DIRECTIONS[JI.normLang(lang)] || DIRECTIONS.en;
      return m[key] || key;
    };
    JI.tithiByAbs = (abs1to30, lang) => {
      const arr = JI.TITHIS[JI.normLang(lang)] || JI.TITHIS.en;
      if (abs1to30 === 15) return arr[14];
      if (abs1to30 === 30) return arr[15];
      const pNum = abs1to30 <= 15 ? abs1to30 : abs1to30 - 15;
      return arr[Math.max(0, Math.min(13, pNum - 1))];
    };
    JI.karanaByHalf = (half1to60, lang) => {
      const arr = JI.KARANAS[JI.normLang(lang)] || JI.KARANAS.en;
      if (half1to60 === 1) return arr[10]; // Kimstughna
      if (half1to60 === 58) return arr[7]; // Shakuni
      if (half1to60 === 59) return arr[8]; // Chatushpada
      if (half1to60 === 60) return arr[9]; // Naga
      return arr[(half1to60 - 2) % 7];
    };
    JI.pitruUi = (lang) => PITRU_UI[JI.normLang(lang)] || PITRU_UI.en;
    JI.buildSankalpaCompact = (p, lang) => buildSankalpaCompact(p, JI.normLang(lang));
    JI.buildSankalpaFull = (p, lang) => buildSankalpaFull(p, JI.normLang(lang));
    JI.localizePitruDosha = (pd, lang) => {
      if (!pd || !pd.detected) return { detected: false, severity: 'NONE', severityLabel: '', summary: '', reasons: [] };
      const l = JI.normLang(lang);
      const U = PITRU_UI[l] || PITRU_UI.en;
      const pName = (pid) => JI.planet(pid, l).full;
      const formatAff = (aff) => {
        const parts = [];
        if (aff.occ && aff.occ.length) parts.push(`${U.conjunct} ${aff.occ.map(pName).join('/')}`);
        if (aff.asp && aff.asp.length) parts.push(`${U.aspectedBy} ${aff.asp.map(pName).join('/')}`);
        if (aff.debilitated) parts.push(U.debilitated);
        if (aff.house) parts.push(U.inHouse(U.houseOrd(aff.house)));
        return parts.join(', ');
      };
      const items = (pd.reasonItems || []).map((it) => {
        switch (it.key) {
          case 'SUN_NODE_TIGHT':
            return U.sunNodeTight(pName(it.node), U.houseOrd(it.house), it.orb);
          case 'SUN_NODE_WIDE':
            return U.sunNodeWide(pName(it.node), U.houseOrd(it.house), it.orb);
          case 'NINTH_HEAVY_AND_LORD':
            return U.ninthHeavyAndLord(it.occ.map(pName).join('/'), pName(it.lord), formatAff(it.aff));
          case 'NINTH_HEAVY_ONLY':
            return U.ninthHeavyOnly(it.occ.map(pName).join('/'));
          case 'NINTH_LORD_AFF_ONLY':
            return U.ninthLordAffOnly(pName(it.lord), formatAff(it.aff));
          case 'SUN_SATURN_DUSTHANA':
            return U.sunSaturnDusthana(U.houseOrd(it.house), it.conj ? U.conjunct : U.aspectedBy);
          case 'PITRU_SHAPA':
            return U.pitruShapa(it.fifthIsHouse ? U.fifthHouse : U.fifthLord(pName(it.fifthLord)));
          case 'MOON_NODE':
            return U.moonNode(pName(it.node), it.orb);
          case 'NINTH_LORD_DUSTHANA':
            return U.ninthLordDusthana(pName(it.lord), U.houseOrd(it.house));
          case 'MITIGATED_BY_JUPITER': {
            const tgts = (it.targets || []).map((t) => {
              if (t.type === 'NINTH_HOUSE') return U.ninthHouse;
              if (t.type === 'NINTH_LORD') return U.ninthLord(pName(t.lord));
              return pName('SUN');
            });
            return U.mitigated(tgts.join(', '));
          }
          default:
            return it.fallback || '';
        }
      }).filter(Boolean);
      const reasons = items.length ? items : (pd.reasons || []);
      const sevMap = { STRONG: U.sevSTRONG, MODERATE: U.sevMODERATE, MILD: U.sevMILD };
      return {
        detected: true,
        severity: pd.severity,
        badgeText: `${U.badgePrefix} — ${sevMap[pd.severity] || pd.severityLabel}`,
        uiOnlyTag: U.uiOnlyTag,
        showDetails: U.showDetails,
        hideDetails: U.hideDetails,
        summary: reasons[0] || pd.summary,
        reasons
      };
    };
  }

  mergeInto(root.ArunodayaJyotishaI18n);
  root.ArunodayaI18nExtended = { mergeInto, EXTRA_UI, SAMVATSARAS, TARABALAS, KOOTAS, KALAS, PITRU_UI };
})(typeof globalThis !== 'undefined' ? globalThis : window);
