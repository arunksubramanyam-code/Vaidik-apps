/**
 * Arunodaya Darpana — Classical Parashari Ashtakavarga (BAV & SAV) Engine
 * Exact BPHS Bindu Matrices (7 Grahas + Lagna -> 337 total SAV bindus)
 * Plus high-DPI A4 HTML5 Canvas renderers for:
 *  - Ashtakavarga (SAV South Indian Grid + 12-Rashi BAV Table + House Insights)
 *  - One-Page Horoscope (for seamless zero-dependency pdf-lib merging)
 */
(function (root) {
  'use strict';

  const PLANET_ORDER = ['SUN', 'MOON', 'MARS', 'MERCURY', 'JUPITER', 'VENUS', 'SATURN'];
  const CONTRIB_ORDER = ['SUN', 'MOON', 'MARS', 'MERCURY', 'JUPITER', 'VENUS', 'SATURN', 'LAGNA'];

  // Classical BPHS auspicious house offsets (1-based inclusive from contributor's Rashi)
  const BPHS_BINDUS = {
    SUN: {
      SUN: [1, 2, 4, 7, 8, 9, 10, 11],
      MOON: [3, 6, 10, 11],
      MARS: [1, 2, 4, 7, 8, 9, 10, 11],
      MERCURY: [3, 5, 6, 9, 10, 11, 12],
      JUPITER: [5, 6, 9, 11],
      VENUS: [6, 7, 12],
      SATURN: [1, 2, 4, 7, 8, 9, 10, 11],
      LAGNA: [3, 4, 6, 10, 11, 12]
    },
    MOON: {
      SUN: [3, 6, 7, 8, 10, 11],
      MOON: [1, 3, 6, 7, 10, 11],
      MARS: [2, 3, 5, 6, 9, 10, 11],
      MERCURY: [1, 3, 4, 5, 7, 8, 10, 11],
      JUPITER: [1, 4, 7, 8, 10, 11, 12],
      VENUS: [3, 4, 5, 7, 9, 10, 11],
      SATURN: [3, 5, 6, 11],
      LAGNA: [3, 6, 10, 11]
    },
    MARS: {
      SUN: [3, 5, 6, 10, 11],
      MOON: [3, 6, 11],
      MARS: [1, 2, 4, 7, 8, 10, 11],
      MERCURY: [3, 5, 6, 11],
      JUPITER: [6, 10, 11, 12],
      VENUS: [6, 8, 11, 12],
      SATURN: [1, 4, 7, 8, 9, 10, 11],
      LAGNA: [1, 3, 6, 10, 11]
    },
    MERCURY: {
      SUN: [5, 6, 9, 11, 12],
      MOON: [2, 4, 6, 8, 10, 11],
      MARS: [1, 2, 4, 7, 8, 9, 10, 11],
      MERCURY: [1, 3, 5, 6, 9, 10, 11, 12],
      JUPITER: [6, 8, 11, 12],
      VENUS: [1, 2, 3, 4, 5, 8, 9, 11],
      SATURN: [1, 2, 4, 7, 8, 9, 10, 11],
      LAGNA: [1, 2, 4, 6, 8, 10, 11]
    },
    JUPITER: {
      SUN: [1, 2, 3, 4, 7, 8, 9, 10, 11],
      MOON: [2, 5, 7, 9, 11],
      MARS: [1, 2, 4, 7, 8, 10, 11],
      MERCURY: [1, 2, 4, 5, 6, 9, 10, 11],
      JUPITER: [1, 2, 3, 4, 7, 8, 10, 11],
      VENUS: [2, 5, 6, 9, 10, 11],
      SATURN: [3, 5, 6, 12],
      LAGNA: [1, 2, 4, 5, 6, 7, 9, 10, 11]
    },
    VENUS: {
      SUN: [8, 11, 12],
      MOON: [1, 2, 3, 4, 5, 8, 9, 11, 12],
      MARS: [3, 5, 6, 9, 11, 12],
      MERCURY: [3, 5, 6, 9, 11],
      JUPITER: [5, 8, 9, 10, 11],
      VENUS: [1, 2, 3, 4, 5, 8, 9, 10, 11],
      SATURN: [3, 4, 5, 8, 9, 10, 11],
      LAGNA: [1, 2, 3, 4, 5, 8, 9, 11]
    },
    SATURN: {
      SUN: [1, 2, 4, 7, 8, 10, 11],
      MOON: [3, 6, 11],
      MARS: [3, 5, 6, 10, 11, 12],
      MERCURY: [6, 8, 9, 10, 11, 12],
      JUPITER: [5, 6, 11, 12],
      VENUS: [6, 11, 12],
      SATURN: [3, 5, 6, 11],
      LAGNA: [1, 3, 4, 6, 10, 11]
    }
  };

  const EXPECTED_TOTALS = {
    SUN: 48, MOON: 49, MARS: 39, MERCURY: 54, JUPITER: 56, VENUS: 52, SATURN: 39
  };

  const AV_LABELS = {
    en: {
      title: 'Ashtakavarga Chakra (SAV & BAV)',
      subtitle: 'Classical Parashari Bindu Analysis',
      savGridTitle: 'Sarvashtakavarga (SAV) — South Indian Rashi & House Totals',
      bavTitle: 'Bhinnashtakavarga (BAV) — 7 Grahas across 12 Rashis',
      insightsTitle: 'House-wise Bindu Summary (from Lagna)',
      colGraha: 'Graha',
      colTotal: 'Total',
      rowSav: 'SAV Total',
      highLabel: 'Strong (≥ 30)',
      avgLabel: 'Average (25–29)',
      lowLabel: 'Low (< 25)',
      grandTotal: 'Grand Total',
      housePrefix: 'H',
      lblName: 'Name',
      lblDob: 'Birth Date & Time',
      lblPlace: 'Place',
      lblLagna: 'Lagna',
      lblRashi: 'Janma Rashi',
      footer: 'Arunodaya Darpana · Classical BPHS Ashtakavarga'
    },
    kn: {
      title: 'ಅಷ್ಟಕವರ್ಗ ಚಕ್ರ (SAV & BAV)',
      subtitle: 'ಪಾರಾಶರೀಯ ಬಿಂದು ವಿಶ್ಲೇಷಣೆ',
      savGridTitle: 'ಸರ್ವಾಷ್ಟಕವರ್ಗ (SAV) — ರಾಶಿ ಮತ್ತು ಭಾವ ಬಿಂದುಗಳು',
      bavTitle: 'ಭಿನ್ನಾಷ್ಟಕವರ್ಗ (BAV) — 7 ಗ್ರಹಗಳ 12 ರಾಶಿ ಬಿಂದುಗಳು',
      insightsTitle: 'ಲಗ್ನದಿಂದ ಭಾವಾವಾರು ಬಿಂದು ಸಾರಾಂಶ',
      colGraha: 'ಗ್ರಹ',
      colTotal: 'ಒಟ್ಟು',
      rowSav: 'ಸರ್ವಾಷ್ಟಕ ಒಟ್ಟು',
      highLabel: 'ಬಲಯುತ (≥ 30)',
      avgLabel: 'ಮಧ್ಯಮ (25–29)',
      lowLabel: 'ಅಲ್ಪ (< 25)',
      grandTotal: 'ಒಟ್ಟು ಬಿಂದುಗಳು',
      housePrefix: 'ಭಾ',
      lblName: 'ನಾಮ',
      lblDob: 'ಜನನ ತಾ. & ಸಮಯ',
      lblPlace: 'ಜನ್ಮ ಸ್ಥಳ',
      lblLagna: 'ಲಗ್ನ',
      lblRashi: 'ಜನ್ಮ ರಾಶಿ',
      footer: 'ಅರುಣೋದಯ ದರ್ಪಣ · ಪಾರಾಶರೀಯ ಅಷ್ಟಕವರ್ಗ'
    },
    hi: {
      title: 'अष्टकवर्ग चक्र (SAV & BAV)',
      subtitle: 'पाराशरीय बिन्दु विश्लेषण',
      savGridTitle: 'सर्वाष्टकवर्ग (SAV) — राशि एवं भाव बिन्दु',
      bavTitle: 'भिन्नाष्टकवर्ग (BAV) — 7 ग्रहों के 12 राशि बिन्दु',
      insightsTitle: 'लग्न से भावानुसार बिन्दु सारांश',
      colGraha: 'ग्रह',
      colTotal: 'योग',
      rowSav: 'सर्वाष्टक योग',
      highLabel: 'शुभ / बली (≥ 30)',
      avgLabel: 'मध्यम (25–29)',
      lowLabel: 'न्यून (< 25)',
      grandTotal: 'कुल बिन्दु',
      housePrefix: 'भा',
      lblName: 'नाम',
      lblDob: 'जन्म तिथि व समय',
      lblPlace: 'जन्म स्थान',
      lblLagna: 'लग्न',
      lblRashi: 'जन्म राशि',
      footer: 'अरुणोदय दर्पण · पाराशरीय अष्टकवर्ग'
    },
    te: {
      title: 'అష్టకవర్గ చక్రం (SAV & BAV)',
      subtitle: 'పారాశరీయ బిందు విశ్లేషణ',
      savGridTitle: 'సర్వాష్టకవర్గం (SAV) — రాశి & భావ బిందువులు',
      bavTitle: 'భిన్నాష్టకవర్గం (BAV) — 7 గ్రహాల 12 రాశి బిందువులు',
      insightsTitle: 'లగ్నం నుండి భావాల వారీగా బిందు సారాంశం',
      colGraha: 'గ్రహం',
      colTotal: 'మొత్తం',
      rowSav: 'సర్వాష్టక మొత్తం',
      highLabel: 'బలమైనవి (≥ 30)',
      avgLabel: 'మధ్యమం (25–29)',
      lowLabel: 'తక్కువ (< 25)',
      grandTotal: 'మొత్తం బిందువులు',
      housePrefix: 'భా',
      lblName: 'పేరు',
      lblDob: 'జనన తేదీ & సమయం',
      lblPlace: 'జన్మ స్థలం',
      lblLagna: 'లగ్నం',
      lblRashi: 'జన్మ రాశి',
      footer: 'అరుణోదయ దర్పణ · పారాశరీయ అష్టకవర్గం'
    },
    ta: {
      title: 'அஷ்டகவர்க்க சக்கரம் (SAV & BAV)',
      subtitle: 'பராசரர் பரல் (பிந்து) பகுப்பாய்வு',
      savGridTitle: 'சர்வாஷ்டகவர்க்கம் (SAV) — ராசி & பாவ பரல்கள்',
      bavTitle: 'பின்னாஷ்டகவர்க்கம் (BAV) — 7 கிரகங்களின் 12 ராசி பரல்கள்',
      insightsTitle: 'லக்னத்திலிருந்து பாவ வாரியான பரல் சுருக்கம்',
      colGraha: 'கிரகம்',
      colTotal: 'மொத்தம்',
      rowSav: 'சர்வாஷ்டக மொத்தம்',
      highLabel: 'பலம் (≥ 30)',
      avgLabel: 'சராசரி (25–29)',
      lowLabel: 'குறைவு (< 25)',
      grandTotal: 'மொத்த பரல்கள்',
      housePrefix: 'பா',
      lblName: 'பெயர்',
      lblDob: 'பிறந்த தேதி & நேரம்',
      lblPlace: 'பிறந்த இடம்',
      lblLagna: 'லக்னம்',
      lblRashi: 'ஜென்ம ராசி',
      footer: 'அருணோதய தர்ப்பணம் · பராசரர் அஷ்டகவர்க்கம்'
    },
    sa: {
      title: 'अष्टकवर्गचक्रम् (SAV & BAV)',
      subtitle: 'पाराशरीय बिन्दु विश्लेषणम्',
      savGridTitle: 'सर्वाष्टकवर्गः (SAV) — राशिभावबिन्दवः',
      bavTitle: 'भिन्नाष्टकवर्गः (BAV) — सप्तग्रहाणां द्वादशराशिबिन्दवः',
      insightsTitle: 'लग्नात् भावानुसार बिन्दुसारांशः',
      colGraha: 'ग्रहः',
      colTotal: 'योगः',
      rowSav: 'सर्वाष्टकयोगः',
      highLabel: 'बलयुक्तम् (≥ 30)',
      avgLabel: 'मध्यमम् (25–29)',
      lowLabel: 'अल्पम् (< 25)',
      grandTotal: 'सकलबिन्दवः',
      housePrefix: 'भा',
      lblName: 'नाम',
      lblDob: 'जन्मतिथिः समयश्च',
      lblPlace: 'जन्मस्थानम्',
      lblLagna: 'लग्नम्',
      lblRashi: 'जन्मराशिः',
      footer: 'अरुणोदयदर्पणः · पाराशरीय अष्टकवर्गः'
    }
  };

  function getAvLabels(lang) {
    return AV_LABELS[lang] || AV_LABELS.en;
  }

  function normSignIndex(oneBasedOrZeroBased, isOneBased) {
    const raw = isOneBased ? Number(oneBasedOrZeroBased) - 1 : Number(oneBasedOrZeroBased);
    return ((Math.floor(raw) % 12) + 12) % 12;
  }

  /**
   * Pure Ashtakavarga calculation from 0-based Rashi indices (0=Mesha..11=Meena).
   * @param {{SUN:number,MOON:number,MARS:number,MERCURY:number,JUPITER:number,VENUS:number,SATURN:number,LAGNA:number}} positions
   */
  function calculateFromIndices(positions) {
    const lagnaIdx = normSignIndex(positions.LAGNA, false);
    const bavByPlanet = {};
    const savByRashi = new Array(12).fill(0);

    for (const target of PLANET_ORDER) {
      const counts = new Array(12).fill(0);
      const matrix = BPHS_BINDUS[target];
      for (const contrib of CONTRIB_ORDER) {
        const contribIdx = normSignIndex(positions[contrib], false);
        const houses = matrix[contrib];
        for (const h of houses) {
          const signIdx = (contribIdx + h - 1) % 12;
          counts[signIdx] += 1;
        }
      }
      const total = counts.reduce((a, b) => a + b, 0);
      bavByPlanet[target] = {
        planetId: target,
        bindus: counts,
        total,
        expectedTotal: EXPECTED_TOTALS[target]
      };
      for (let s = 0; s < 12; s++) {
        savByRashi[s] += counts[s];
      }
    }

    const savTotal = savByRashi.reduce((a, b) => a + b, 0);
    const byHouse = [];
    for (let h = 1; h <= 12; h++) {
      const rashiIdx = (lagnaIdx + h - 1) % 12;
      const bindus = savByRashi[rashiIdx];
      byHouse.push({
        house: h,
        rashiIdx,
        bindus,
        tier: bindus >= 30 ? 'high' : bindus < 25 ? 'low' : 'avg'
      });
    }

    return {
      lagnaRashiIndex: lagnaIdx,
      bavByPlanet,
      savByRashi,
      savTotal,
      byHouse,
      highHouses: byHouse.filter((x) => x.tier === 'high'),
      avgHouses: byHouse.filter((x) => x.tier === 'avg'),
      lowHouses: byHouse.filter((x) => x.tier === 'low')
    };
  }

  /**
   * Computes Ashtakavarga directly from a JanmaPatrika.generate() result object.
   */
  function calculateFromPatrika(data) {
    const positions = {
      LAGNA: normSignIndex(data.lagnaRashiNumber, true)
    };
    (data.planetRows || []).forEach((row) => {
      if (PLANET_ORDER.includes(row.planetId)) {
        positions[row.planetId] = normSignIndex(row.rashiNumber, true);
      }
    });
    return calculateFromIndices(positions);
  }

  // ---------- Shared Canvas Helpers ----------
  function canvasFont(bold, sizePx) {
    return `${bold ? '700' : '400'} ${sizePx}px 'Plus Jakarta Sans', 'Noto Sans Kannada', 'Noto Sans Devanagari', 'Noto Sans Telugu', 'Noto Sans Tamil', sans-serif`;
  }

  function canvasSerif(bold, sizePx) {
    return `${bold ? '700' : '600'} ${sizePx}px 'Playfair Display', 'Noto Serif', 'Noto Serif Kannada', 'Noto Serif Devanagari', 'Noto Serif Telugu', 'Noto Serif Tamil', Georgia, serif`;
  }

  function createA4Canvas() {
    const canvas = document.createElement('canvas');
    canvas.width = 1240;  // 210mm @ 150 DPI
    canvas.height = 1754; // 297mm @ 150 DPI
    return canvas;
  }

  function wrapLines(ctx, text, maxWidth) {
    const paras = String(text || '').replace(/\r\n/g, '\n').split('\n');
    const out = [];
    for (const para of paras) {
      const words = para.trim().split(/\s+/).filter(Boolean);
      if (!words.length) { out.push(''); continue; }
      let line = '';
      for (const word of words) {
        const next = line ? `${line} ${word}` : word;
        if (ctx.measureText(next).width <= maxWidth) {
          line = next;
        } else {
          if (line) out.push(line);
          line = word;
        }
      }
      if (line) out.push(line);
    }
    return out;
  }

  function drawFrame(ctx, w, h, footerText, pageLabel, bgHex) {
    ctx.fillStyle = bgHex || '#FFFDF8';
    ctx.fillRect(0, 0, w, h);

    ctx.strokeStyle = '#4D1514';
    ctx.lineWidth = 6;
    ctx.strokeRect(40, 40, w - 80, h - 80);

    ctx.strokeStyle = '#C79A3B';
    ctx.lineWidth = 2;
    ctx.strokeRect(52, 52, w - 104, h - 104);

    // Corner diamonds
    ctx.fillStyle = '#C79A3B';
    [[52, 52], [w - 52, 52], [52, h - 52], [w - 52, h - 52]].forEach(([cx, cy]) => {
      ctx.beginPath();
      ctx.moveTo(cx, cy - 8);
      ctx.lineTo(cx + 8, cy);
      ctx.lineTo(cx, cy + 8);
      ctx.lineTo(cx - 8, cy);
      ctx.closePath();
      ctx.fill();
    });

    ctx.strokeStyle = '#DECBB5';
    ctx.lineWidth = 1.5;
    ctx.beginPath();
    ctx.moveTo(80, h - 98);
    ctx.lineTo(w - 80, h - 98);
    ctx.stroke();

    ctx.fillStyle = '#62534A';
    ctx.font = canvasFont(false, 18);
    ctx.textAlign = 'left';
    ctx.fillText(footerText || 'Arunodaya Darpana', 80, h - 68);
    if (pageLabel) {
      ctx.textAlign = 'right';
      ctx.fillText(pageLabel, w - 80, h - 68);
      ctx.textAlign = 'left';
    }
  }

  function rashiShort(rashiIdx, lang, JI) {
    const full = JI ? JI.rashi(rashiIdx, lang) : [
      'Mesha', 'Vrishabha', 'Mithuna', 'Karkataka', 'Simha', 'Kanya',
      'Tula', 'Vrishchika', 'Dhanu', 'Makara', 'Kumbha', 'Meena'
    ][rashiIdx];
    if (lang === 'en') {
      return ['Me', 'Vr', 'Mi', 'Ka', 'Si', 'Kn', 'Tu', 'Vs', 'Dh', 'Mk', 'Ku', 'Mn'][rashiIdx];
    }
    return full.length > 4 ? full.slice(0, 3) : full;
  }

  /**
   * Renders the Ashtakavarga A4 Portrait Page to a 1240×1754 Canvas.
   */
  async function renderAshtakavargaCanvas(patrikaData, avData, opts = {}) {
    if (document.fonts && document.fonts.ready) {
      try { await document.fonts.ready; } catch { /* ignore */ }
    }
    const lang = opts.lang || patrikaData.lang || 'en';
    const JI = root.ArunodayaJyotishaI18n;
    const lbl = getAvLabels(lang);
    const L = patrikaData.localized || {};
    const useParchment = opts.useParchment !== false;
    const bgHex = useParchment ? '#FAF6EE' : '#FFFFFF';
    const pageLabel = opts.pageLabel || '';

    const canvas = createA4Canvas();
    const ctx = canvas.getContext('2d');
    const W = canvas.width;
    const H = canvas.height;
    const mx = 80;
    const cw = W - mx * 2;

    drawFrame(ctx, W, H, lbl.footer, pageLabel, bgHex);

    // Header
    let y = 104;
    ctx.textAlign = 'center';
    ctx.fillStyle = '#8B2320';
    ctx.font = canvasSerif(true, 22);
    ctx.fillText('॥ ಶ್ರೀ ॥  ARUNODAYA DARPANA  ॥ श्री ॥', W / 2, y);

    y += 42;
    ctx.fillStyle = '#4D1514';
    ctx.font = canvasSerif(true, 34);
    ctx.fillText(lbl.title, W / 2, y);

    y += 28;
    ctx.fillStyle = '#62534A';
    ctx.font = canvasFont(false, 20);
    ctx.fillText(lbl.subtitle, W / 2, y);

    y += 18;
    ctx.strokeStyle = '#C79A3B';
    ctx.lineWidth = 2.2;
    ctx.beginPath();
    ctx.moveTo(mx, y);
    ctx.lineTo(W - mx, y);
    ctx.stroke();
    y += 18;

    // Birth summary box
    const boxH = 86;
    ctx.fillStyle = '#F5EDE0';
    ctx.strokeStyle = '#DECBB5';
    ctx.lineWidth = 1.6;
    ctx.fillRect(mx, y, cw, boxH);
    ctx.strokeRect(mx, y, cw, boxH);

    ctx.textAlign = 'left';
    const drawKv = (k, val, x, vy) => {
      ctx.fillStyle = '#8B2320';
      ctx.font = canvasFont(true, 17);
      ctx.fillText(`${k}: `, x, vy);
      const kw = ctx.measureText(`${k}: `).width;
      ctx.fillStyle = '#201A17';
      ctx.font = canvasFont(true, 18);
      ctx.fillText(String(val || '—'), x + kw, vy);
    };
    drawKv(lbl.lblName, patrikaData.name, mx + 18, y + 30);
    drawKv(lbl.lblDob, patrikaData.dobAndTimeDisplay, mx + cw * 0.48, y + 30);
    drawKv(lbl.lblPlace, patrikaData.birthPlace, mx + 18, y + 64);
    drawKv(lbl.lblLagna, `${L.lagna || patrikaData.lagnaKn}`, mx + cw * 0.48, y + 64);
    drawKv(lbl.lblRashi, `${L.janmaRashi || patrikaData.janmaRashiKn}`, mx + cw * 0.74, y + 64);

    y += boxH + 30;

    // Section 1: SAV South Indian Grid
    ctx.textAlign = 'left';
    ctx.fillStyle = '#4D1514';
    ctx.font = canvasSerif(true, 23);
    ctx.fillText(lbl.savGridTitle, mx, y);
    y += 16;

    const gridW = 680;
    const gridH = 440;
    const gx = (W - gridW) / 2;
    const cellW = gridW / 4;
    const cellH = gridH / 4;

    const southCells = [
      [0, 0, 11], [0, 1, 0], [0, 2, 1], [0, 3, 2],
      [1, 0, 10],                       [1, 3, 3],
      [2, 0, 9],                        [2, 3, 4],
      [3, 0, 8],  [3, 1, 7], [3, 2, 6], [3, 3, 5]
    ];

    southCells.forEach(([row, col, rIdx]) => {
      const cx = gx + col * cellW;
      const cy = y + row * cellH;
      const bindus = avData.savByRashi[rIdx];
      const houseNum = ((rIdx - avData.lagnaRashiIndex + 12) % 12) + 1;
      const isHigh = bindus >= 30;
      const isLow = bindus < 25;

      ctx.fillStyle = isHigh ? '#E2F2E8' : isLow ? '#FBE6E5' : '#FFFDF9';
      ctx.fillRect(cx, cy, cellW, cellH);
      ctx.strokeStyle = isHigh ? '#4E8F69' : isLow ? '#C25B56' : '#8A735E';
      ctx.lineWidth = isHigh || isLow ? 2.4 : 1.5;
      ctx.strokeRect(cx, cy, cellW, cellH);

      // Rashi name top-left
      const rName = JI ? JI.rashi(rIdx, lang) : [
        'Mesha', 'Vrishabha', 'Mithuna', 'Karkataka', 'Simha', 'Kanya',
        'Tula', 'Vrishchika', 'Dhanu', 'Makara', 'Kumbha', 'Meena'
      ][rIdx];
      ctx.fillStyle = '#4D1514';
      ctx.font = canvasFont(true, 16);
      ctx.textAlign = 'left';
      ctx.fillText(rName, cx + 10, cy + 23);

      // House badge top-right
      ctx.fillStyle = houseNum === 1 ? '#8B2320' : '#62534A';
      ctx.font = canvasFont(houseNum === 1, 15);
      ctx.textAlign = 'right';
      ctx.fillText(`${lbl.housePrefix}${houseNum}`, cx + cellW - 10, cy + 23);

      // Big bindu count center
      ctx.textAlign = 'center';
      ctx.fillStyle = isHigh ? '#145A32' : isLow ? '#922B21' : '#201A17';
      ctx.font = canvasSerif(true, 40);
      ctx.fillText(String(bindus), cx + cellW / 2, cy + cellH / 2 + 20);

      // Tier dot / label bottom
      if (isHigh || isLow) {
        ctx.font = canvasFont(true, 13);
        ctx.fillStyle = isHigh ? '#1D6F42' : '#A93226';
        ctx.fillText(isHigh ? '≥ 30 ★' : '< 25 ▼', cx + cellW / 2, cy + cellH - 10);
      }
    });

    // Center box of South Indian chart
    ctx.fillStyle = '#FAF3E6';
    ctx.fillRect(gx + cellW, y + cellH, cellW * 2, cellH * 2);
    ctx.strokeStyle = '#8A735E';
    ctx.lineWidth = 1.6;
    ctx.strokeRect(gx + cellW, y + cellH, cellW * 2, cellH * 2);
    ctx.textAlign = 'center';
    ctx.fillStyle = '#4D1514';
    ctx.font = canvasSerif(true, 28);
    ctx.fillText('SAV', gx + gridW / 2, y + gridH / 2 - 14);
    ctx.fillStyle = '#201A17';
    ctx.font = canvasFont(true, 24);
    ctx.fillText(`${lbl.grandTotal}: ${avData.savTotal}`, gx + gridW / 2, y + gridH / 2 + 24);
    ctx.fillStyle = '#62534A';
    ctx.font = canvasFont(false, 16);
    ctx.fillText(`(${lbl.lblLagna}: ${L.lagna || patrikaData.lagnaKn})`, gx + gridW / 2, y + gridH / 2 + 54);

    y += gridH + 18;

    // Color legend strip
    const drawLegendPill = (x, colorBg, colorBorder, colorText, text) => {
      ctx.font = canvasFont(true, 16);
      const pw = ctx.measureText(text).width + 30;
      ctx.fillStyle = colorBg;
      ctx.strokeStyle = colorBorder;
      ctx.lineWidth = 1.5;
      ctx.fillRect(x, y, pw, 30);
      ctx.strokeRect(x, y, pw, 30);
      ctx.fillStyle = colorText;
      ctx.textAlign = 'center';
      ctx.fillText(text, x + pw / 2, y + 21);
      return pw;
    };
    const l1w = drawLegendPill(mx + 140, '#E2F2E8', '#4E8F69', '#145A32', lbl.highLabel);
    const l2w = drawLegendPill(mx + 140 + l1w + 26, '#FFFDF9', '#DECBB5', '#201A17', lbl.avgLabel);
    drawLegendPill(mx + 140 + l1w + 26 + l2w + 26, '#FBE6E5', '#C25B56', '#922B21', lbl.lowLabel);
    y += 58;

    // Section 2: SAV Horizontal Bar Chart (compact visual strength comparison)
    const barBoxH = 148;
    const barInnerX = mx + 20;
    const barInnerW = cw - 40;
    const colStep = barInnerW / 12;
    const maxBarH = 78;

    ctx.fillStyle = '#FFFDF9';
    ctx.strokeStyle = '#DECBB5';
    ctx.lineWidth = 1.4;
    ctx.fillRect(mx, y, cw, barBoxH);
    ctx.strokeRect(mx, y, cw, barBoxH);

    const baselineY = y + 108;
    for (let r = 0; r < 12; r++) {
      const bindus = avData.savByRashi[r];
      const bh = Math.max(10, Math.min(maxBarH, (bindus / 44) * maxBarH));
      const bx = barInnerX + r * colStep + colStep * 0.2;
      const bw = colStep * 0.6;
      const isHigh = bindus >= 30;
      const isLow = bindus < 25;

      ctx.fillStyle = isHigh ? '#2E7D52' : isLow ? '#B03A2E' : '#B89456';
      ctx.fillRect(bx, baselineY - bh, bw, bh);

      ctx.textAlign = 'center';
      ctx.fillStyle = isHigh ? '#145A32' : isLow ? '#922B21' : '#201A17';
      ctx.font = canvasFont(true, 16);
      ctx.fillText(String(bindus), bx + bw / 2, baselineY - bh - 7);

      ctx.fillStyle = '#4D1514';
      ctx.font = canvasFont(true, 15);
      ctx.fillText(rashiShort(r, lang, JI), bx + bw / 2, baselineY + 22);
    }
    // Reference dashed line at 28
    const ref28Y = baselineY - (28 / 44) * maxBarH;
    ctx.save();
    ctx.setLineDash([5, 5]);
    ctx.strokeStyle = '#7A6855';
    ctx.lineWidth = 1.2;
    ctx.beginPath();
    ctx.moveTo(mx + 14, ref28Y);
    ctx.lineTo(W - mx - 14, ref28Y);
    ctx.stroke();
    ctx.restore();

    y += barBoxH + 34;

    // Section 3: BAV Table (7 planets × 12 Rashis + Total)
    ctx.textAlign = 'left';
    ctx.fillStyle = '#4D1514';
    ctx.font = canvasSerif(true, 23);
    ctx.fillText(lbl.bavTitle, mx, y);
    y += 14;

    const firstColW = 148;
    const totalColW = 92;
    const rColW = (cw - firstColW - totalColW) / 12;
    const rowH = 44;
    const headerH = 46;

    // Header row
    ctx.fillStyle = '#4D1514';
    ctx.fillRect(mx, y, cw, headerH);
    ctx.fillStyle = '#FFFDF8';
    ctx.font = canvasFont(true, 17);
    ctx.textAlign = 'left';
    ctx.fillText(lbl.colGraha, mx + 12, y + 29);
    ctx.textAlign = 'center';
    for (let r = 0; r < 12; r++) {
      ctx.fillText(rashiShort(r, lang, JI), mx + firstColW + r * rColW + rColW / 2, y + 29);
    }
    ctx.fillText(lbl.colTotal, mx + firstColW + 12 * rColW + totalColW / 2, y + 29);
    y += headerH;

    // Planet rows
    PLANET_ORDER.forEach((pid, pIdx) => {
      const entry = avData.bavByPlanet[pid];
      const pName = JI ? JI.planet(pid, lang).full : pid;
      ctx.fillStyle = pIdx % 2 === 0 ? '#FFFDF9' : '#FAF3E6';
      ctx.fillRect(mx, y, cw, rowH);
      ctx.strokeStyle = '#DECBB5';
      ctx.lineWidth = 1;
      ctx.strokeRect(mx, y, cw, rowH);

      ctx.textAlign = 'left';
      ctx.fillStyle = '#4D1514';
      ctx.font = canvasFont(true, 17);
      ctx.fillText(pName, mx + 12, y + 28);

      ctx.textAlign = 'center';
      for (let r = 0; r < 12; r++) {
        const val = entry.bindus[r];
        const cellX = mx + firstColW + r * rColW;
        if (val >= 5) {
          ctx.fillStyle = '#E8F4EC';
          ctx.fillRect(cellX + 1, y + 1, rColW - 2, rowH - 2);
          ctx.fillStyle = '#145A32';
          ctx.font = canvasFont(true, 18);
        } else if (val <= 2) {
          ctx.fillStyle = '#FCEBEA';
          ctx.fillRect(cellX + 1, y + 1, rColW - 2, rowH - 2);
          ctx.fillStyle = '#922B21';
          ctx.font = canvasFont(true, 18);
        } else {
          ctx.fillStyle = '#201A17';
          ctx.font = canvasFont(false, 18);
        }
        ctx.fillText(String(val), cellX + rColW / 2, y + 28);
        ctx.strokeStyle = '#E7D8C5';
        ctx.beginPath();
        ctx.moveTo(cellX, y);
        ctx.lineTo(cellX, y + rowH);
        ctx.stroke();
      }

      const totX = mx + firstColW + 12 * rColW;
      ctx.strokeStyle = '#DECBB5';
      ctx.beginPath();
      ctx.moveTo(totX, y);
      ctx.lineTo(totX, y + rowH);
      ctx.stroke();
      ctx.fillStyle = '#4D1514';
      ctx.font = canvasFont(true, 18);
      ctx.fillText(String(entry.total), totX + totalColW / 2, y + 28);
      y += rowH;
    });

    // SAV Total Row
    ctx.fillStyle = '#EFE3CF';
    ctx.fillRect(mx, y, cw, rowH + 6);
    ctx.strokeStyle = '#4D1514';
    ctx.lineWidth = 2;
    ctx.strokeRect(mx, y, cw, rowH + 6);
    ctx.textAlign = 'left';
    ctx.fillStyle = '#4D1514';
    ctx.font = canvasFont(true, 17);
    ctx.fillText(lbl.rowSav, mx + 12, y + 32);

    ctx.textAlign = 'center';
    for (let r = 0; r < 12; r++) {
      const val = avData.savByRashi[r];
      const cellX = mx + firstColW + r * rColW;
      const isHigh = val >= 30;
      const isLow = val < 25;
      if (isHigh || isLow) {
        ctx.fillStyle = isHigh ? '#D3ECD9' : '#F6D7D5';
        ctx.fillRect(cellX + 1, y + 1, rColW - 2, rowH + 4);
      }
      ctx.fillStyle = isHigh ? '#145A32' : isLow ? '#922B21' : '#201A17';
      ctx.font = canvasFont(true, 19);
      ctx.fillText(String(val), cellX + rColW / 2, y + 32);
    }
    const totX = mx + firstColW + 12 * rColW;
    ctx.fillStyle = '#4D1514';
    ctx.font = canvasFont(true, 20);
    ctx.fillText(String(avData.savTotal), totX + totalColW / 2, y + 32);

    y += rowH + 44;

    // Section 4: House-wise Insights grouped
    ctx.textAlign = 'left';
    ctx.fillStyle = '#4D1514';
    ctx.font = canvasSerif(true, 22);
    ctx.fillText(lbl.insightsTitle, mx, y);
    y += 14;

    const fmtGroup = (arr) => arr.length
      ? arr.map((h) => {
        const rn = JI ? JI.rashi(h.rashiIdx, lang) : '';
        return `${lbl.housePrefix}${h.house} (${rn}: ${h.bindus})`;
      }).join('   ·   ')
      : '—';

    const drawInsightBox = (title, text, bg, border, titleColor) => {
      ctx.font = canvasFont(false, 17);
      const lines = wrapLines(ctx, text, cw - 36);
      const bh = 42 + lines.length * 25;
      ctx.fillStyle = bg;
      ctx.strokeStyle = border;
      ctx.lineWidth = 1.5;
      ctx.fillRect(mx, y, cw, bh);
      ctx.strokeRect(mx, y, cw, bh);
      ctx.fillStyle = titleColor;
      ctx.font = canvasFont(true, 17);
      ctx.fillText(title, mx + 18, y + 26);
      ctx.fillStyle = '#201A17';
      ctx.font = canvasFont(false, 17);
      lines.forEach((ln, idx) => {
        ctx.fillText(ln, mx + 18, y + 54 + idx * 25);
      });
      y += bh + 12;
    };

    drawInsightBox(lbl.highLabel, fmtGroup(avData.highHouses), '#EBF6EE', '#7AB592', '#145A32');
    drawInsightBox(lbl.avgLabel, fmtGroup(avData.avgHouses), '#FFFDF9', '#DECBB5', '#62534A');
    drawInsightBox(lbl.lowLabel, fmtGroup(avData.lowHouses), '#FDEEEE', '#D98A85', '#922B21');

    return canvas;
  }

  /**
   * Renders the One-Page Horoscope (Janma Patrika) directly to an A4 Canvas
   * for seamless offline embedding into pdf-lib without html2canvas dependencies.
   */
  async function renderHoroscopeCanvas(data, opts = {}) {
    if (document.fonts && document.fonts.ready) {
      try { await document.fonts.ready; } catch { /* ignore */ }
    }
    const lang = opts.lang || data.lang || 'kn';
    const JI = root.ArunodayaJyotishaI18n;
    const lbl = JI ? JI.jpLabels(lang) : {
      topShree: '॥ ಶ್ರೀಃ ॥', title: 'ಜನ್ಮ ಪತ್ರಿಕಾ',
      shloka: '', lblName: 'Name:', lblNak: 'Nakshatra:', lblPlace: 'Place:', lblDob: 'DOB:',
      tableTitle: 'Planetary Positions', rowNak: 'Nakshatra', rowPada: 'Pada', rowGraha: 'Graha',
      rashiChart: 'Rashi', navamshaChart: 'Navamsha', closing: '॥ ಶ್ರೀರಸ್ತು ॥',
      brandFooter: 'Arunodaya Darpana · Vedic Matchmaking & Muhurtha Suite'
    };
    const mMeta = JI ? JI.markers(lang) : { r: 'r', c: 'c', retroLabel: 'Retrograde', combustLabel: 'Combust' };
    const L = data.localized || {};
    const useParchment = opts.useParchment !== false;
    const bgHex = useParchment ? '#FAF6EE' : '#FFFFFF';
    const inkNavy = '#2B3452';

    const canvas = createA4Canvas();
    const ctx = canvas.getContext('2d');
    const W = canvas.width;
    const H = canvas.height;
    const mx = 74;
    const cw = W - mx * 2;

    // Background + Double navy border
    ctx.fillStyle = bgHex;
    ctx.fillRect(0, 0, W, H);
    ctx.strokeStyle = inkNavy;
    ctx.lineWidth = 4;
    ctx.strokeRect(26, 26, W - 52, H - 52);
    ctx.strokeStyle = '#546082';
    ctx.lineWidth = 2;
    ctx.strokeRect(42, 42, W - 84, H - 84);
    ctx.fillStyle = inkNavy;
    [[34, 34], [W - 34, 34], [34, H - 34], [W - 34, H - 34]].forEach(([cx, cy]) => {
      ctx.beginPath(); ctx.arc(cx, cy, 8, 0, Math.PI * 2); ctx.fill();
    });

    let y = 96;
    ctx.textAlign = 'center';
    ctx.fillStyle = inkNavy;
    ctx.font = canvasSerif(true, 26);
    ctx.fillText(lbl.topShree, W / 2, y);

    // Header 3 columns: Left meta, Center Om sunburst, Right meta
    const omCx = W / 2;
    const omCy = y + 72;
    for (let i = 0; i < 24; i++) {
      const a = (i * Math.PI * 2) / 24;
      const r1 = 34;
      const r2 = i % 2 === 0 ? 54 : 44;
      ctx.strokeStyle = inkNavy;
      ctx.lineWidth = 2;
      ctx.beginPath();
      ctx.moveTo(omCx + Math.cos(a) * r1, omCy + Math.sin(a) * r1);
      ctx.lineTo(omCx + Math.cos(a) * r2, omCy + Math.sin(a) * r2);
      ctx.stroke();
    }
    ctx.fillStyle = inkNavy;
    ctx.beginPath(); ctx.arc(omCx, omCy, 34, 0, Math.PI * 2); ctx.fill();
    ctx.strokeStyle = bgHex; ctx.lineWidth = 2;
    ctx.beginPath(); ctx.arc(omCx, omCy, 28, 0, Math.PI * 2); ctx.stroke();
    ctx.fillStyle = bgHex;
    ctx.font = canvasSerif(true, 38);
    ctx.fillText('ॐ', omCx, omCy + 14);

    ctx.textAlign = 'left';
    const drawMeta = (k, val, x, my) => {
      ctx.fillStyle = inkNavy;
      ctx.font = canvasFont(true, 18);
      ctx.fillText(`${k} `, x, my);
      const kw = ctx.measureText(`${k} `).width;
      ctx.fillStyle = '#1E1A18';
      ctx.font = canvasFont(true, 18);
      ctx.fillText(String(val || '—').slice(0, 32), x + kw, my);
    };
    drawMeta(lbl.lblName, data.name, mx, y + 58);
    drawMeta(lbl.lblNak, L.janmaNakshatra || data.janmaNakshatraKn, mx, y + 98);
    drawMeta(lbl.lblPlace, data.birthPlace, W / 2 + 78, y + 58);
    drawMeta(lbl.lblDob, data.dobAndTimeDisplay, W / 2 + 78, y + 98);

    y += 168;
    ctx.textAlign = 'center';
    ctx.fillStyle = inkNavy;
    ctx.font = canvasSerif(true, 38);
    ctx.fillText(lbl.title, W / 2, y);
    y += 34;

    if (lbl.shloka) {
      ctx.fillStyle = '#546082';
      ctx.font = canvasFont(false, 17);
      wrapLines(ctx, lbl.shloka, cw - 60).forEach((ln) => {
        ctx.fillText(ln, W / 2, y);
        y += 24;
      });
    }
    y += 14;

    // Plain-text Panchanga / Shadvarga summary paragraph
    const rawPara = JI
      ? JI.buildParagraphHtml(data, (t) => t, lang).replace(/<[^>]+>/g, ' ').replace(/\s+/g, ' ').trim()
      : `${data.shakaYear} ${data.samvatsaraKn} ${data.masaKn} ${data.pakshaKn} ${data.tithiKn} ${data.vasaraKn}`;
    ctx.textAlign = 'left';
    ctx.fillStyle = '#1E1A18';
    ctx.font = canvasFont(false, 20);
    const pLines = wrapLines(ctx, rawPara, cw - 20);
    pLines.forEach((ln) => {
      ctx.fillText(ln, mx + 10, y);
      y += 31;
    });

    y += 24;
    ctx.textAlign = 'center';
    ctx.fillStyle = inkNavy;
    ctx.font = canvasSerif(true, 26);
    ctx.fillText(lbl.tableTitle, W / 2, y);
    y += 18;

    // 9-planet table
    const pHeadW = 132;
    const pColW = (cw - pHeadW) / 9;
    const pRowH = 48;
    const drawTableRow = (label, cells, isGrahaRow) => {
      ctx.fillStyle = '#EAE5DA';
      ctx.fillRect(mx, y, pHeadW, pRowH);
      ctx.strokeStyle = inkNavy;
      ctx.lineWidth = 1.4;
      ctx.strokeRect(mx, y, pHeadW, pRowH);
      ctx.fillStyle = inkNavy;
      ctx.font = canvasFont(true, 18);
      ctx.textAlign = 'center';
      ctx.fillText(label, mx + pHeadW / 2, y + 30);

      cells.forEach((c, idx) => {
        const cx = mx + pHeadW + idx * pColW;
        ctx.fillStyle = '#FFFFFF';
        ctx.fillRect(cx, y, pColW, pRowH);
        ctx.strokeStyle = inkNavy;
        ctx.lineWidth = 1.2;
        ctx.strokeRect(cx, y, pColW, pRowH);
        ctx.textAlign = 'center';
        if (isGrahaRow) {
          ctx.fillStyle = '#1E1A18';
          ctx.font = canvasFont(true, 17);
          const tag = (c.isRetrograde && c.isCombust)
            ? `(${mMeta.r},${mMeta.c})`
            : c.isRetrograde ? `(${mMeta.r})` : c.isCombust ? `(${mMeta.c})` : '';
          ctx.fillText(c.text, cx + pColW / 2, y + (tag ? 22 : 30));
          if (tag) {
            ctx.font = canvasFont(true, 13);
            ctx.fillStyle = c.isRetrograde && !c.isCombust ? '#3949AB' : '#B71C1C';
            ctx.fillText(tag, cx + pColW / 2, y + 40);
          }
        } else {
          ctx.fillStyle = '#1E1A18';
          ctx.font = canvasFont(c.bold, 17);
          ctx.fillText(c.text, cx + pColW / 2, y + 30);
        }
      });
      y += pRowH;
    };

    const rows = data.planetRows || [];
    drawTableRow(lbl.rowNak, rows.map((r) => ({ text: r.locNakShort || r.nakshatraKnShort, bold: false })), false);
    drawTableRow(lbl.rowPada, rows.map((r) => ({ text: String(r.pada), bold: true })), false);
    drawTableRow(lbl.rowGraha, rows.map((r) => ({
      text: r.locHeader || r.kannadaHeader,
      isRetrograde: r.isRetrograde,
      isCombust: r.isCombust
    })), true);

    if (rows.some((r) => r.isRetrograde || r.isCombust)) {
      y += 22;
      ctx.textAlign = 'center';
      ctx.font = canvasFont(false, 15);
      ctx.fillStyle = '#3949AB';
      ctx.fillText(`(${mMeta.r}) = ${mMeta.retroLabel}   ·   (${mMeta.c}) = ${mMeta.combustLabel}`, W / 2, y);
      y += 16;
    } else {
      y += 26;
    }

    // Side-by-side D1 Rashi & D9 Navamsha South Indian Charts
    const chartSize = 468;
    const gap = (cw - chartSize * 2) / 3;
    const drawMiniChart = (title, entriesMap, startX, startY) => {
      const cell = chartSize / 4;
      ctx.fillStyle = '#FFFFFF';
      ctx.fillRect(startX, startY, chartSize, chartSize);
      const mapCoords = [
        [0, 0, 12], [0, 1, 1], [0, 2, 2], [0, 3, 3],
        [1, 0, 11],                       [1, 3, 4],
        [2, 0, 10],                       [2, 3, 5],
        [3, 0, 9],  [3, 1, 8], [3, 2, 7], [3, 3, 6]
      ];
      mapCoords.forEach(([r, c, rNum]) => {
        const cx = startX + c * cell;
        const cy = startY + r * cell;
        ctx.strokeStyle = inkNavy;
        ctx.lineWidth = 1.6;
        ctx.strokeRect(cx, cy, cell, cell);
        const list = (entriesMap && entriesMap[rNum]) || [];
        const lines = [];
        for (let i = 0; i < list.length; i += 2) {
          lines.push(list.slice(i, i + 2).map((e) => {
            const mk = (e.isRetrograde && e.isCombust) ? `(${mMeta.r},${mMeta.c})`
              : e.isRetrograde ? `(${mMeta.r})` : e.isCombust ? `(${mMeta.c})` : '';
            return `${e.symbol}${mk}`;
          }).join(' '));
        }
        ctx.textAlign = 'center';
        ctx.fillStyle = '#1E1A18';
        ctx.font = canvasFont(true, 17);
        const topOffset = cy + cell / 2 - ((lines.length - 1) * 12) + 6;
        lines.forEach((ln, li) => ctx.fillText(ln, cx + cell / 2, topOffset + li * 24));
      });
      ctx.fillStyle = bgHex;
      ctx.fillRect(startX + cell, startY + cell, cell * 2, cell * 2);
      ctx.strokeStyle = inkNavy;
      ctx.lineWidth = 1.8;
      ctx.strokeRect(startX + cell, startY + cell, cell * 2, cell * 2);
      ctx.textAlign = 'center';
      ctx.fillStyle = inkNavy;
      ctx.font = canvasSerif(true, 24);
      ctx.fillText(title, startX + chartSize / 2, startY + chartSize / 2 + 8);
    };

    const chartStartY = y + 18;
    drawMiniChart(lbl.rashiChart, data.rashiChartEntriesLoc || data.rashiChartEntries, mx + gap, chartStartY);
    drawMiniChart(lbl.navamshaChart, data.navamshaChartEntriesLoc || data.navamshaChartEntries, mx + gap * 2 + chartSize, chartStartY);
    y = chartStartY + chartSize + 44;

    // Dasha balance lines
    const rawDasha = JI
      ? JI.buildDashaBlockHtml(data, (t) => t, lang)
        .replace(/<\/p>/gi, '\n')
        .replace(/<[^>]+>/g, ' ')
        .replace(/&nbsp;/gi, ' ')
        .trim()
      : '';
    if (rawDasha) {
      ctx.textAlign = 'center';
      ctx.fillStyle = '#1E1A18';
      ctx.font = canvasFont(false, 19);
      rawDasha.split('\n').map((s) => s.replace(/\s+/g, ' ').trim()).filter(Boolean).forEach((ln) => {
        wrapLines(ctx, ln, cw - 40).forEach((wl) => {
          ctx.fillText(wl, W / 2, y);
          y += 28;
        });
      });
    }

    y += 18;
    ctx.textAlign = 'center';
    ctx.fillStyle = inkNavy;
    ctx.font = canvasSerif(true, 26);
    ctx.fillText(lbl.closing, W / 2, Math.min(y, H - 150));

    // Footer + optional astrologer details
    const footY = H - 104;
    ctx.strokeStyle = '#C7C1B2';
    ctx.lineWidth = 1.2;
    ctx.beginPath();
    ctx.moveTo(mx, footY - 24);
    ctx.lineTo(W - mx, footY - 24);
    ctx.stroke();

    const hasAstro = Boolean((data.astrologerName || '').trim() || (data.astrologerTitle || '').trim() || (data.astrologerContact || '').trim());
    if (hasAstro) {
      const aLine = [
        [data.astrologerName, data.astrologerTitle].filter(Boolean).join(', '),
        data.astrologerContact
      ].filter(Boolean).join('  ·  ');
      ctx.fillStyle = '#201A17';
      ctx.font = canvasFont(true, 17);
      ctx.fillText(aLine, W / 2, footY);
    }
    ctx.fillStyle = '#546082';
    ctx.font = canvasFont(false, 16);
    ctx.fillText(lbl.brandFooter, W / 2, footY + (hasAstro ? 26 : 6));
    ctx.fillStyle = '#7A7268';
    ctx.font = canvasFont(false, 13);
    ctx.fillText('Calculated via High-Precision VSOP87D / ELP-2000 / Lahiri & KP Ephemeris', W / 2, footY + (hasAstro ? 46 : 28));

    return canvas;
  }

  root.ArunodayaAshtakavarga = {
    PLANET_ORDER,
    CONTRIB_ORDER,
    BPHS_BINDUS,
    EXPECTED_TOTALS,
    getAvLabels,
    calculateFromIndices,
    calculateFromPatrika,
    renderAshtakavargaCanvas,
    renderHoroscopeCanvas
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
