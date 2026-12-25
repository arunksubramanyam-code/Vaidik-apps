/**
 * Arunodaya Studio — Complete Muhurtha Engine UI Strings (EN / KN / SA)
 */
(function (root) {
  'use strict';

  const STRINGS = {
    en: {
      brand: 'Arunodaya Studio',
      subtitle: 'Complete Muhurtha Engine · Vedic · KP · D60',
      modeMuhurtha: 'Muhurtha Suite',
      modeHoroscope: 'One Page Horoscope',
      steps: ['1. Profile', '2. Dates', '3. Lagna', '4. Patrika'],
      patrikaTitle: 'Shubha Muhurtha Patrika',
      selectedTitle: 'Selected Auspicious Muhurtha Options',
      step1Title: 'Step 1 · Muhurtha Profile & Yajamana Evaluation',
      step2Title: 'Step 2 · Personalized Date Range Scanner',
      step3Title: 'Step 3 · Exact Lagna & Panchaka Rahita Scanner',
      step4Title: 'Step 4 · Multi-Select Dates & Swastishree Patrika'
    },
    kn: {
      brand: 'ಅರುಣೋದಯ ಸ್ಟುಡಿಯೋ',
      subtitle: 'ಸಂಪೂರ್ಣ ಮುಹೂರ್ತ ಎಂಜಿನ್ · ವೈದಿಕ · KP · D60',
      modeMuhurtha: 'ಮುಹೂರ್ತ ಸೂಟ್',
      modeHoroscope: 'ಒನ್ ಪೇಜ್ ಜಾತಕ',
      steps: ['1. ಪ್ರೊಫೈಲ್', '2. ದಿನಾಂಕ', '3. ಲಗ್ನ', '4. ಪತ್ರಿಕಾ'],
      patrikaTitle: 'ಶುಭ ಮುಹೂರ್ತ ಪತ್ರಿಕಾ',
      selectedTitle: 'ಆಯ್ಕೆ ಮಾಡಿದ ಶುಭ ಮುಹೂರ್ತಗಳು',
      step1Title: 'ಹಂತ 1 · ಮುಹೂರ್ತ ಆಯ್ಕೆ ಮತ್ತು ಯಜಮಾನ ವಿವರ',
      step2Title: 'ಹಂತ 2 · ಶುಭ ದಿನಾಂಕ ಶೋಧಕ',
      step3Title: 'ಹಂತ 3 · ನಿಖರ ಲಗ್ನ ಮತ್ತು ಪಂಚಕ ರಹಿತ ಶೋಧಕ',
      step4Title: 'ಹಂತ 4 · ಸ್ವಸ್ತಿಶ್ರೀ ಮುಹೂರ್ತ ಪತ್ರಿಕಾ'
    },
    sa: {
      brand: 'अरुणोदय स्टूडियो',
      subtitle: 'सम्पूर्ण मुहूर्त यन्त्रम् · वैदिक · KP · D60',
      modeMuhurtha: 'मुहूर्त सूट',
      modeHoroscope: 'एकपृष्ठ जन्मपत्रिका',
      steps: ['1. चयनम्', '2. तिथयः', '3. लग्नम्', '4. पत्रिका'],
      patrikaTitle: 'शुभ मुहूर्त पत्रिका',
      selectedTitle: 'चयनित शुभ मुहूर्ताः',
      step1Title: 'चरणम् 1 · मुहूर्त चयनम् यजमान मूल्याङ्कनम् च',
      step2Title: 'चरणम् 2 · व्यक्तिगत तिथि अन्वेषकः',
      step3Title: 'चरणम् 3 · सूक्ष्म लग्न पञ्चक-रहित अन्वेषकः',
      step4Title: 'चरणम् 4 · स्वस्तिश्री मुहूर्त पत्रिका'
    }
  };

  root.ArunodayaI18n = {
    STRINGS,
    t(lang) {
      return STRINGS[lang] || STRINGS.en;
    }
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
