/**
 * Arunodaya Darpana — Inline Vector SVG Icons for Kāladarśaka Wall Calendar
 *
 * - 100% offline inline SVGs (viewBox="0 0 32 32"), zero emojis, zero external assets.
 * - Bold silhouettes & thick strokes designed to stay crisp at 24px (mobile) and 32–36px (desktop).
 * - Supports `inverted` mode for dark Amāvāsyā (#2B1B1E) cells.
 * - Keyed strictly by festivalId / eventType (never translated text) so switching scripts never breaks matching.
 */
(function (root) {
  'use strict';

  function palette(opts) {
    const o = opts || {};
    const inv = Boolean(o.inverted);
    return {
      fg: o.color || (inv ? '#FDE68A' : '#4A1219'),
      accent: o.accent || (inv ? '#FFF8EC' : '#C79A3B'),
      soft: inv ? '#3E262A' : '#FFFDF7',
      flame: inv ? '#FCD34D' : '#D97706',
      leaf: inv ? '#A7F3D0' : '#2D6A4F',
      crimson: inv ? '#FCA5A5' : '#8B2320',
      rice: inv ? '#FFF8EC' : '#FFFFFF'
    };
  }

  function svgWrap(inner, size, className, title, label) {
    const sz = Number(size) || 28;
    const cls = className ? ` class="${className}"` : '';
    const aria = label
      ? ` role="img" aria-label="${String(label).replace(/"/g, '&quot;')}"`
      : ' aria-hidden="true"';
    const titleTag = title ? `<title>${String(title).replace(/</g, '&lt;')}</title>` : '';
    return `<svg viewBox="0 0 32 32" width="${sz}" height="${sz}" fill="none" xmlns="http://www.w3.org/2000/svg"${cls}${aria}>${titleTag}${inner}</svg>`;
  }

  // Gaṇeśa silhouette: crown/mukuta, broad ears, curved trunk, subtle tilak, optional Saṅkaṣṭahara crescent
  function GaneshaIcon(opts) {
    const p = palette(opts);
    const o = opts || {};
    const crescent = o.sankashtahara
      ? `<path d="M26.5 4.2a3.6 3.6 0 1 0 2.6 5.8 2.8 2.8 0 0 1-2.6-5.8Z" fill="${p.accent}" stroke="${p.fg}" stroke-width="0.9"/>`
      : '';
    const inner = `
      <!-- Crown (mukuta) -->
      <path d="M12.2 10.2L16 3.5l3.8 6.7H12.2Z" fill="${p.accent}" stroke="${p.fg}" stroke-width="1.5" stroke-linejoin="round"/>
      <!-- Broad ears -->
      <ellipse cx="7.4" cy="15.8" rx="4.2" ry="5.5" transform="rotate(-12 7.4 15.8)" fill="${p.fg}"/>
      <ellipse cx="24.6" cy="15.8" rx="4.2" ry="5.5" transform="rotate(12 24.6 15.8)" fill="${p.fg}"/>
      <!-- Head -->
      <circle cx="16" cy="15" r="6.4" fill="${p.fg}"/>
      <!-- Curved trunk turning left -->
      <path d="M14.2 18.2c0 3.4-.5 6.4 1.6 8.3 2 1.8 5.2 1.5 6.2-.8.5-1.1.1-2.4-.9-2.8-1-.4-2.1.1-2.4 1.1" stroke="${p.fg}" stroke-width="3.6" stroke-linecap="round" stroke-linejoin="round"/>
      <!-- Tilak line -->
      <path d="M16 11.4v3" stroke="${p.accent}" stroke-width="1.6" stroke-linecap="round"/>
      <circle cx="13.4" cy="15.2" r="1.05" fill="${p.soft}"/>
      <circle cx="18.6" cy="15.2" r="1.05" fill="${p.soft}"/>
      ${crescent}
    `;
    return svgWrap(inner, o.size, o.className, o.title, o.label);
  }

  // Classic Śiva Liṅga: tiered āvuḍaiyār pedestal + rounded vertical liṅga + 3 tripuṇḍra lines
  function ShivaLingaIcon(opts) {
    const p = palette(opts);
    const o = opts || {};
    const inner = `
      <!-- Rounded vertical linga -->
      <path d="M10.5 21V11.2a5.5 5.5 0 0 1 11 0V21H10.5Z" fill="${p.fg}"/>
      <!-- Three tripuṇḍra lines -->
      <path d="M12.5 11.2h7M12.5 13.7h7M12.5 16.2h7" stroke="${p.accent}" stroke-width="1.5" stroke-linecap="round"/>
      <circle cx="16" cy="13.7" r="1.15" fill="${p.soft}"/>
      <!-- Tiered āvuḍaiyār pedestal with spout -->
      <path d="M4.5 20.5h21.5l2.5-1.2v3l-2.5 1.2H4.5v-3Z" fill="${p.fg}" stroke="${p.fg}" stroke-width="0.6" stroke-linejoin="round"/>
      <rect x="7.5" y="23.5" width="17" height="3.2" rx="1.4" fill="${p.accent}" stroke="${p.fg}" stroke-width="1.3"/>
      <path d="M5.5 28h21" stroke="${p.fg}" stroke-width="2.2" stroke-linecap="round"/>
    `;
    return svgWrap(inner, o.size, o.className, o.title, o.label);
  }

  // Śiva Liṅga with a crisp 3-lobed Bilva leaf accent (Mahāśivarātri)
  function BilvaLingaIcon(opts) {
    const p = palette(opts);
    const o = opts || {};
    const inner = `
      <!-- Vertical linga -->
      <path d="M9.5 21V11.6a5.2 5.2 0 0 1 10.4 0V21H9.5Z" fill="${p.fg}"/>
      <path d="M11.6 11.6h6.2M11.6 14h6.2M11.6 16.4h6.2" stroke="${p.accent}" stroke-width="1.35" stroke-linecap="round"/>
      <!-- Pedestal -->
      <path d="M3.5 20.8h20.5l2.2-1v2.8l-2.2 1H3.5v-2.8Z" fill="${p.fg}"/>
      <rect x="6.5" y="23.6" width="16" height="3" rx="1.2" fill="${p.accent}" stroke="${p.fg}" stroke-width="1.2"/>
      <path d="M4.8 28h19.6" stroke="${p.fg}" stroke-width="2" stroke-linecap="round"/>
      <!-- 3-lobed Bilva leaf accent -->
      <g transform="translate(18.5, 2.5)">
        <ellipse cx="6" cy="3.6" rx="2.1" ry="3.2" fill="${p.leaf}" stroke="${p.fg}" stroke-width="0.9"/>
        <ellipse cx="3" cy="6.6" rx="2.5" ry="1.8" transform="rotate(-28 3 6.6)" fill="${p.leaf}" stroke="${p.fg}" stroke-width="0.9"/>
        <ellipse cx="9" cy="6.6" rx="2.5" ry="1.8" transform="rotate(28 9 6.6)" fill="${p.leaf}" stroke="${p.fg}" stroke-width="0.9"/>
        <path d="M6 6.8v3.6" stroke="${p.leaf}" stroke-width="1.4" stroke-linecap="round"/>
      </g>
    `;
    return svgWrap(inner, o.size, o.className, o.title, o.label);
  }

  // Clay Pongal pot overflowing with rice/foam + two diagonal sugarcane stalks
  function PongalPotIcon(opts) {
    const p = palette(opts);
    const o = opts || {};
    const inner = `
      <!-- Two diagonal sugarcane stalks -->
      <path d="M4 27L10.5 4.5" stroke="${p.leaf}" stroke-width="3" stroke-linecap="round"/>
      <path d="M5.4 20.5l3.2.8M7 14l3.2.8M8.6 8.5l2.8.7" stroke="${p.accent}" stroke-width="1.1" stroke-linecap="round"/>
      <path d="M28 27L21.5 4.5" stroke="${p.leaf}" stroke-width="3" stroke-linecap="round"/>
      <path d="M26.6 20.5l-3.2.8M25 14l-3.2.8M23.4 8.5l-2.8.7" stroke="${p.accent}" stroke-width="1.1" stroke-linecap="round"/>
      <!-- Overflowing rice/foam -->
      <path d="M10.2 12.2c0-2.6 2.2-4.6 5.8-4.6s5.8 2 5.8 4.6c1.5.5 2.1 2 1.2 3.3-.6.9-1.9 1.2-2.9.8-.8 1.2-2.5 1.7-4.1 1.7s-3.3-.5-4.1-1.7c-1 .4-2.3.1-2.9-.8-.9-1.3-.3-2.8 1.2-3.3Z" fill="${p.rice}" stroke="${p.fg}" stroke-width="1.5" stroke-linejoin="round"/>
      <!-- Clay pot body -->
      <path d="M8.8 16.5c-1.8 2.4-2.2 5.8-.5 8.5 1.5 2.4 4.3 3.6 7.7 3.6s6.2-1.2 7.7-3.6c1.7-2.7 1.3-6.1-.5-8.5H8.8Z" fill="${p.crimson}" stroke="${p.fg}" stroke-width="1.6" stroke-linejoin="round"/>
      <!-- Neck / flared rim band -->
      <rect x="9.6" y="13.8" width="12.8" height="2.8" rx="1.4" fill="${p.accent}" stroke="${p.fg}" stroke-width="1.4"/>
      <!-- Decorative pot garland dots -->
      <path d="M10.8 22.2c3.2 1.8 7.2 1.8 10.4 0" stroke="${p.accent}" stroke-width="1.6" stroke-linecap="round"/>
    `;
    return svgWrap(inner, o.size, o.className, o.title, o.label);
  }

  // Pūrṇa Kalaśa: pot + mango leaves + coconut (Ugadi / general maṅgala festivals)
  function KalashaIcon(opts) {
    const p = palette(opts);
    const o = opts || {};
    const inner = `
      <!-- Mango leaves -->
      <path d="M16 12.2L8.2 7.2c1.2 3.8 3.6 5.8 7.8 6.2Z" fill="${p.leaf}" stroke="${p.fg}" stroke-width="1.1" stroke-linejoin="round"/>
      <path d="M16 12.2l7.8-5c-1.2 3.8-3.6 5.8-7.8 6.2Z" fill="${p.leaf}" stroke="${p.fg}" stroke-width="1.1" stroke-linejoin="round"/>
      <!-- Coconut -->
      <path d="M11.6 11.4c0-3.5 2.2-7.2 4.4-8.4 2.2 1.2 4.4 4.9 4.4 8.4H11.6Z" fill="${p.crimson}" stroke="${p.fg}" stroke-width="1.5" stroke-linejoin="round"/>
      <!-- Rim -->
      <rect x="10.4" y="11.6" width="11.2" height="2.8" rx="1.3" fill="${p.accent}" stroke="${p.fg}" stroke-width="1.4"/>
      <!-- Brass pot body -->
      <path d="M10.8 14.4c-3.2 2.2-4 6.8-1.6 10.4 1.6 2.4 4 3.4 6.8 3.4s5.2-1 6.8-3.4c2.4-3.6 1.6-8.2-1.6-10.4H10.8Z" fill="${p.accent}" stroke="${p.fg}" stroke-width="1.6" stroke-linejoin="round"/>
      <!-- Sacred swastika / dot mark -->
      <circle cx="16" cy="21" r="2.2" fill="${p.fg}"/>
    `;
    return svgWrap(inner, o.size, o.className, o.title, o.label);
  }

  // Traditional glowing oil lamp (Dīpa) for Dīpāvalī & fallback festivals
  function DiyaIcon(opts) {
    const p = palette(opts);
    const o = opts || {};
    const inner = `
      <!-- Outer flame halo -->
      <path d="M16 3.5c2.9 3.6 4.8 6.8 4.8 9.4a4.8 4.8 0 0 1-9.6 0c0-2.6 1.9-5.8 4.8-9.4Z" fill="${p.flame}" stroke="${p.fg}" stroke-width="1.4" stroke-linejoin="round"/>
      <!-- Bright inner flame core -->
      <path d="M16 9c1.2 1.6 2 3 2 4.2a2 2 0 0 1-4 0c0-1.2.8-2.6 2-4.2Z" fill="${p.rice}"/>
      <!-- Clay lamp bowl -->
      <path d="M4.2 19.2c3.5-1.4 8.2-2 11.8-2s8.3.6 11.8 2c-1 5.6-5.2 8.8-11.8 8.8S5.2 24.8 4.2 19.2Z" fill="${p.crimson}" stroke="${p.fg}" stroke-width="1.6" stroke-linejoin="round"/>
      <!-- Oil surface rim -->
      <ellipse cx="16" cy="19.2" rx="10.2" ry="2.2" fill="${p.accent}" stroke="${p.fg}" stroke-width="1.2"/>
    `;
    return svgWrap(inner, o.size, o.className, o.title, o.label);
  }

  // Horizontal flute with peacock feather tip (Sri Krishna Janmashtami)
  function FluteFeatherIcon(opts) {
    const p = palette(opts);
    const o = opts || {};
    const inner = `
      <!-- Peacock feather stem -->
      <path d="M22.5 14c1.2-3.5 2.4-6.2 2.4-7.6" stroke="${p.leaf}" stroke-width="1.8" stroke-linecap="round"/>
      <!-- Peacock feather oval -->
      <ellipse cx="23.8" cy="7.5" rx="4.2" ry="5" transform="rotate(24 23.8 7.5)" fill="${p.leaf}" stroke="${p.fg}" stroke-width="1.2"/>
      <ellipse cx="23.8" cy="7.5" rx="2.2" ry="2.8" transform="rotate(24 23.8 7.5)" fill="${p.accent}"/>
      <circle cx="23.8" cy="7.8" r="1.2" fill="${p.fg}"/>
      <!-- Diagonal bamboo flute -->
      <rect x="2.8" y="18.2" width="26.4" height="4.8" rx="2.4" transform="rotate(-14 16 20.6)" fill="${p.accent}" stroke="${p.fg}" stroke-width="1.6"/>
      <!-- Finger holes -->
      <circle cx="10.5" cy="22" r="1.15" fill="${p.fg}"/>
      <circle cx="14.6" cy="21" r="1.15" fill="${p.fg}"/>
      <circle cx="18.7" cy="20" r="1.15" fill="${p.fg}"/>
      <circle cx="22.8" cy="19" r="1.15" fill="${p.fg}"/>
    `;
    return svgWrap(inner, o.size, o.className, o.title, o.label);
  }

  // Tulasī leaf pair silhouette (Ekādaśī)
  function TulasiIcon(opts) {
    const p = palette(opts);
    const o = opts || {};
    const inner = `
      <!-- Central stem -->
      <path d="M16 28.5V10.5" stroke="${p.fg}" stroke-width="2" stroke-linecap="round"/>
      <!-- Top leaf -->
      <path d="M16 3.5c3.8 3.2 4.6 7.4 0 11.4-4.6-4-3.8-8.2 0-11.4Z" fill="${p.leaf}" stroke="${p.fg}" stroke-width="1.5" stroke-linejoin="round"/>
      <!-- Left leaf -->
      <path d="M4.2 14.5c4.5-.8 8.8 1.5 11.2 6.8-5.4 1.6-9.8-.6-11.2-6.8Z" fill="${p.leaf}" stroke="${p.fg}" stroke-width="1.5" stroke-linejoin="round"/>
      <!-- Right leaf -->
      <path d="M27.8 14.5c-4.5-.8-8.8 1.5-11.2 6.8 5.4 1.6 9.8-.6 11.2-6.8Z" fill="${p.leaf}" stroke="${p.fg}" stroke-width="1.5" stroke-linejoin="round"/>
      <!-- Subtle midribs -->
      <path d="M16 7.5v5.5M9.5 17l4.2 2.8M22.5 17l-4.2 2.8" stroke="${p.accent}" stroke-width="1.2" stroke-linecap="round"/>
    `;
    return svgWrap(inner, o.size, o.className, o.title, o.label);
  }

  // Bow & arrow (Rāmanavamī / Vijayadaśamī)
  function BowArrowIcon(opts) {
    const p = palette(opts);
    const o = opts || {};
    const inner = `
      <!-- Curved bow -->
      <path d="M10.5 4.2C22 8.2 22 23.8 10.5 27.8" stroke="${p.fg}" stroke-width="3.2" stroke-linecap="round"/>
      <!-- Bowstring -->
      <path d="M10.5 4.8L10.5 27.2" stroke="${p.accent}" stroke-width="1.5" stroke-linecap="round"/>
      <!-- Arrow shaft -->
      <path d="M5 16h21.5" stroke="${p.crimson}" stroke-width="2.4" stroke-linecap="round"/>
      <!-- Arrowhead -->
      <path d="M22.8 12l4.8 4-4.8 4" fill="${p.accent}" stroke="${p.fg}" stroke-width="1.4" stroke-linejoin="round"/>
      <!-- Fletching -->
      <path d="M5.2 16l3.2-2.6M5.2 16l3.2 2.6" stroke="${p.fg}" stroke-width="1.6" stroke-linecap="round"/>
    `;
    return svgWrap(inner, o.size, o.className, o.title, o.label);
  }

  // Radiating solar disc (non-Makara monthly Sūrya Saṅkrānti)
  function SankrantiSunIcon(opts) {
    const p = palette(opts);
    const o = opts || {};
    const inner = `
      <circle cx="16" cy="16" r="6.4" fill="${p.accent}" stroke="${p.fg}" stroke-width="1.8"/>
      <path d="M16 3v4.2M16 24.8V29M3 16h4.2M24.8 16H29M6.8 6.8l3 3M22.2 22.2l3 3M25.2 6.8l-3 3M9.8 22.2l-3 3" stroke="${p.flame}" stroke-width="2.6" stroke-linecap="round"/>
    `;
    return svgWrap(inner, o.size, o.className, o.title, o.label);
  }

  // Subtle moon disc accent for Legend tiles
  function SmallMoonDiscIcon(opts) {
    const p = palette(opts);
    const o = opts || {};
    const isNew = Boolean(o.newMoon);
    const inner = isNew
      ? `<circle cx="16" cy="16" r="10.5" fill="#2B1B1E" stroke="#EBC86E" stroke-width="2"/>`
      : `<circle cx="16" cy="16" r="10.5" fill="#FDE9A8" stroke="#4A1219" stroke-width="2"/>`;
    return svgWrap(inner, o.size, o.className, o.title, o.label);
  }

  const ICON_BUILDERS = {
    ganesha: GaneshaIcon,
    shiva_linga: ShivaLingaIcon,
    bilva_linga: BilvaLingaIcon,
    pongal_pot: PongalPotIcon,
    kalasha: KalashaIcon,
    diya: DiyaIcon,
    flute_feather: FluteFeatherIcon,
    tulasi: TulasiIcon,
    bow_arrow: BowArrowIcon,
    sankranti_sun: SankrantiSunIcon,
    moon_disc: SmallMoonDiscIcon
  };

  /**
   * Look up icon key strictly by festival ID / event type (NEVER translated text).
   */
  function getFestivalIconKey(festivalId, eventType) {
    const id = String(festivalId || '').toLowerCase();
    const type = String(eventType || '').toLowerCase();
    if (id === 'makara_sankranti' || id === 'pongal' || type === 'makara_sankranti') return 'pongal_pot';
    if (id === 'ugadi' || id === 'navaratri_start') return 'kalasha';
    if (id === 'deepavali' || id === 'kartika_purnima') return 'diya';
    if (id === 'janmashtami') return 'flute_feather';
    if (id === 'mahashivaratri') return 'bilva_linga';
    if (id === 'vijayadashami' || id === 'ramanavami') return 'bow_arrow';
    if (id === 'sankashtahara' || id === 'angaraka_sankashtahara' || id === 'shukla_chaturthi' || id === 'ganesha_chaturthi') return 'ganesha';
    if (id === 'pradosha' || id === 'masa_shivaratri') return 'shiva_linga';
    if (id === 'ekadashi_shukla' || id === 'ekadashi_krishna' || id === 'ekadashi') return 'tulasi';
    if (id === 'sankranti' || type === 'sankranti') return 'sankranti_sun';
    if (id === 'purnima' || id === 'amavasya') return 'moon_disc';
    if (type === 'major' || type === 'festival') return 'diya';
    return 'kalasha';
  }

  function getFestivalIcon(festivalId, eventType, opts) {
    const key = getFestivalIconKey(festivalId, eventType);
    const builder = ICON_BUILDERS[key] || DiyaIcon;
    const isSankashtahara = festivalId === 'sankashtahara' || festivalId === 'angaraka_sankashtahara';
    const isNewMoon = festivalId === 'amavasya';
    return builder(Object.assign({}, opts || {}, {
      sankashtahara: isSankashtahara,
      newMoon: isNewMoon
    }));
  }

  /**
   * Computes priority-ordered icon list for a calendar day cell.
   * Priority:
   *   1. Major Annual Festivals (Makara Saṅkrānti / Pongal, Dīpāvalī, Ugadi, Janmashtami, Mahāśivarātri, Navaratri, Vijayadaśamī)
   *   2. Gaṇeśa Caturthī / Saṅkaṣṭahara Caturthī (and Śukla Caturthī)
   *   3. Pradoṣa / Māsa Śivarātri
   *   4. Ekādaśī
   *   5. Monthly Sūrya Saṅkrānti (non-Makara)
   */
  function resolveCellIcons(day) {
    if (!day) return { primary: null, all: [], extraCount: 0 };
    const entries = [];
    const seen = new Set();
    const push = (priority, id, eventType, label) => {
      if (seen.has(id)) return;
      seen.add(id);
      entries.push({ priority, id, eventType, label });
    };

    const fests = Array.isArray(day.festivals) ? day.festivals : [];
    for (const f of fests) {
      const fid = String(f.id || '').toLowerCase();
      const label = f.title || f.fullEn || f.titleEn || fid;
      if (fid === 'ugadi' || fid === 'janmashtami' || fid === 'navaratri_start' ||
          fid === 'vijayadashami' || fid === 'deepavali' || fid === 'mahashivaratri' ||
          fid === 'ramanavami' || fid === 'ganesha_chaturthi') {
        push(1, fid, 'major', label);
      } else if (fid === 'sankashtahara' || fid === 'angaraka_sankashtahara') {
        push(2, fid, 'vrata', label);
      } else if (fid === 'pradosha' || fid === 'masa_shivaratri') {
        push(3, fid, 'vrata', label);
      } else if (fid === 'ekadashi_shukla' || fid === 'ekadashi_krishna') {
        push(4, fid, 'vrata', label);
      } else if (f.tier === 1) {
        push(1, fid, 'major', label);
      }
    }

    // Makara Saṅkrānti / Pongal (Sun leaving Dhanu [8] into Makara [9])
    if (day.isSankranti) {
      if (day.sunSign === 8) {
        push(1, 'makara_sankranti', 'makara_sankranti', 'Makara Saṅkrānti / Pongal');
      } else {
        push(5, 'sankranti', 'sankranti', 'Sūrya Saṅkrānti');
      }
    }

    // Plain Śukla Caturthī (Vināyaka Caturthī) when sunrise tithi === 4
    if (day.tithiSunrise === 4 && !seen.has('ganesha_chaturthi')) {
      push(2, 'shukla_chaturthi', 'vrata', 'Śukla Caturthī');
    }

    entries.sort((a, b) => a.priority - b.priority);
    return {
      primary: entries[0] || null,
      all: entries,
      extraCount: Math.max(0, entries.length - 1)
    };
  }

  root.ArunodayaPanchangaIcons = {
    GaneshaIcon,
    ShivaLingaIcon,
    BilvaLingaIcon,
    PongalPotIcon,
    KalashaIcon,
    DiyaIcon,
    FluteFeatherIcon,
    TulasiIcon,
    BowArrowIcon,
    SankrantiSunIcon,
    SmallMoonDiscIcon,
    getFestivalIconKey,
    getFestivalIcon,
    resolveCellIcons
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
