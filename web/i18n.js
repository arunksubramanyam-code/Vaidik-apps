/**
 * Arunodaya Darpana — Complete Muhurtha Engine UI Strings (EN / KN / HI / TE / TA / SA)
 * Delegates to ArunodayaJyotishaI18n when loaded.
 */
(function (root) {
  'use strict';

  const JI = root.ArunodayaJyotishaI18n;
  const STRINGS = JI ? JI.UI : {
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
      step4Title: 'Step 4 · Multi-Select Dates & Swastishree Patrika'
    }
  };

  root.ArunodayaI18n = {
    STRINGS,
    t(lang) {
      if (JI) return JI.t(lang);
      return STRINGS[lang] || STRINGS.en;
    }
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
