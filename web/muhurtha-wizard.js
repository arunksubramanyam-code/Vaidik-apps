/**
 * Arunodaya Darpana — Progressive 4-Step Shastric Muhurtha Wizard
 * Step 1: Choose Category & Event (Quick Access + 5 canonical groups + inline info + ruleTier badges)
 * Step 2: Dynamic Inputs Only (manual text DOB via date-parser.js, Rashi/Nakshatra toggle, Apurva/Sapurva, Disha Shula)
 * Step 3: Candidate Slots (ranked cream-and-gold cards + All | Morning | Abhijit | Weekend filter pills)
 * Step 4: Summary, Sankalpa & Share (rule breakdown, Sankalpa block, Export PDF, WhatsApp Preview + Share)
 */
(function (root) {
  'use strict';

  const E = root.VivahaEphemeris;
  const V = root.VivahaVedic;
  const S = root.ArunodayaSuite;
  const T = root.ArunodayaMuhurthaTaxonomy;
  const AC = root.AvakahadaChakra;
  const JI = root.ArunodayaJyotishaI18n;
  const JP = root.JanmaPatrika;

  function esc(s) {
    return String(s ?? '').replace(/[&<>"']/g, (c) => ({
      '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    }[c]));
  }

  function parseDobSafe(raw) {
    const dp = root.ArunodayaDateParser;
    if (dp && typeof dp.parseFlexibleDate === 'function') {
      return dp.parseFlexibleDate(raw, { rejectFuture: true });
    }
    return { valid: false, empty: !String(raw || '').trim(), iso: '', display: '', error: 'Date parser loading…' };
  }

  function ensureWizardState(state) {
    if (state.wizardInitialized) return;
    state.wizardInitialized = true;
    const draft = T.loadDraft();
    state.selectedCategory = (draft && draft.selectedCategory) || 'sanskaras';
    state.selectedEventId = (draft && draft.selectedEventId) || 'vivaha';
    state.propertyType = (draft && draft.propertyType) || 'APURVA';
    state.travelDirection = (draft && draft.travelDirection) || 'EAST';
    state.slotFilter = 'ALL'; // ALL | MORNING | ABHIJIT | WEEKEND
    state.infoPreviewEventId = null;
    state.activeInfoSheetEventId = null;
    state.candidateSlots = [];
    if (draft && draft.eventId && T.EVENTS.some((e) => e.id === draft.eventId)) {
      state.selectedEventId = draft.eventId;
    }
  }

  function persistDraft(state) {
    T.saveDraft({
      selectedCategory: state.selectedCategory,
      selectedEventId: state.selectedEventId,
      propertyType: state.propertyType,
      travelDirection: state.travelDirection,
      step: state.step
    });
  }

  function activeEvent(state) {
    return T.eventById(state.selectedEventId || 'vivaha');
  }

  function activeProfile(state) {
    return T.resolveRuntimeProfile(activeEvent(state));
  }

  function syncParticipantsForEvent(state, ev) {
    const prof = T.resolveRuntimeProfile(ev);
    state.profileId = prof.id;
    state.participants = S.defaultParticipantsFor(prof, state.businessMode);
    if (prof.id === 'BUSINESS_OPENING' && state.businessMode === 'COMPANY' && state.companyName && AC) {
      state.participants[0].name = state.companyName;
      const m = AC.deriveFromName(state.companyName);
      if (m && !state.companyManualOverride) {
        state.participants[0].nakId = m.nakshatra.id;
        state.participants[0].pada = m.pada || 1;
        state.participants[0].rashiId = V.rashiForNakshatraPada(m.nakshatra.id, m.pada || 1).id;
        state.companyDetectedSyllable = m.matchedSyllable;
      }
    }
    const days = ev.defaultWindowDays || (ev.requiredInputs === 'DAILY' ? 14 : 60);
    const today = E.CivilDate.today(state.location.tzOffsetHours || 5.5);
    state.startDate = today;
    state.endDate = today.plusDays(days);
    state.dateSummary = null;
    state.selectedDate = null;
    state.lagnaReport = null;
    state.candidateSlots = [];
  }

  function buildProgressBarHtml(state) {
    const ev = activeEvent(state);
    const steps = [
      { n: 1, label: 'Event' },
      { n: 2, label: 'Details' },
      { n: 3, label: 'Slots' },
      { n: 4, label: 'Summary' }
    ];
    return `
      <div class="mw-progress-shell no-print" role="region" aria-label="Muhurtha Wizard Progress">
        <div class="mw-progress-top">
          ${state.step > 1 ? `<button type="button" class="mw-back-btn" id="mwBackBtn">← Back</button>` : `<span class="mw-kicker">Śāstric Muhūrtha</span>`}
          <span class="mw-selected-chip" title="${esc(ev.title)}">${esc(ev.shortLabel)}${ev.ruleTier === 'standard' ? ' · Std' : ''}</span>
        </div>
        <div class="mw-steps-row" role="tablist">
          ${steps.map((st) => {
            const cls = state.step === st.n ? 'is-active' : state.step > st.n ? 'is-done' : '';
            const disabled = (st.n === 3 && !state.candidateSlots.length && !state.lagnaReport) || (st.n === 4 && !state.shortlist.length);
            return `<button type="button" class="mw-step-pill ${cls}" data-mw-step="${st.n}" ${disabled ? 'disabled' : ''}>
              <span class="mw-step-num">${st.n}</span>
              <span>${st.label}</span>
            </button>`;
          }).join('')}
        </div>
      </div>
    `;
  }

  function bindProgressBar(el, ctx) {
    const { state, render } = ctx;
    const backBtn = el.querySelector('#mwBackBtn');
    if (backBtn) backBtn.onclick = () => {
      if (state.step > 1) {
        state.step -= 1;
        persistDraft(state);
        render();
      }
    };
    el.querySelectorAll('[data-mw-step]').forEach((btn) => {
      btn.onclick = () => {
        const target = Number(btn.getAttribute('data-mw-step'));
        if (target >= 1 && target <= 4) {
          state.step = target;
          persistDraft(state);
          render();
        }
      };
    });
  }

  function tierBadgeHtml(tier) {
    if (tier === 'full') return `<span class="mw-tier-badge is-full">Full Engine</span>`;
    if (tier === 'standard') return `<span class="mw-tier-badge is-std">Standard Pañca-śuddhi</span>`;
    return `<span class="mw-tier-badge is-info">Reference</span>`;
  }

  function formatSankalpaForEvent(state, win) {
    const ev = activeEvent(state);
    if (!win) return '';
    // Keep core Swastishree Sankalpa intact; substitute exact event title if not mapped to one of the 10 IDs
    const base = S.formatSwastishreeSankalpa(state.lang, win);
    if (!ev.mappedProfileId && ev.fallbackProfile) {
      return base.replace(/—\s*[^()]+/, `— ${ev.title} `);
    }
    return base;
  }

  function buildWhatsappText(state, win) {
    const ev = activeEvent(state);
    const sankalpa = formatSankalpaForEvent(state, win);
    const se = win.shastricEval || { shields: [], activePenalties: [] };
    const lines = [
      `🕉 *Arunodaya Darpana — Śubha Muhūrtha*`,
      `*Event:* ${ev.title}${ev.id === 'gruhapravesha' ? ` (${state.propertyType === 'SAPURVA' ? 'Sapūrva' : 'Apūrva'})` : ''}`,
      `*Date:* ${win.date.formatShort()} (${win.date.varaSanskrit()})`,
      `*Muhūrtha Lagna:* ${win.timeRangeText} ${win.location.tzLabel} (${win.durationMinutes} min)`,
      `*Location:* ${win.location.name}`,
      `*Panchanga:* ${win.tithi.fullLabel} · ${win.nakshatra.displayName} · ${win.fullPanchanga.yoga.en} · ${win.fullPanchanga.karana.en}`,
      `*Lagna / D60:* ${win.lagnaSpanText} · ${win.representativeLagnaD60.name} #${win.representativeLagnaD60.number} · Pañcaka: ${win.panchaka.en}`
    ];
    if (win.dishaStatus && win.dishaStatus.direction) {
      lines.push(`*Diśā Śūla (${win.dishaStatus.direction.label}):* ${win.dishaStatus.note}`);
    }
    if (se.shields && se.shields.length) {
      lines.push(`*Shield:* ${se.shields.join(' · ')}`);
    }
    lines.push('', `*Saṅkalpa:*`, sankalpa);
    if (ev.ruleTier === 'standard') {
      lines.push('', `_Engine: Standard Pañca-śuddhi_`);
    }
    return lines.join('\n');
  }

  // Compute Rahu Kala & Varjya clearance strings for Step 3 slot cards
  function computeClearanceInfo(date, location, winStartMin, winEndMin, nakNumber) {
    const sunTimes = E.computeSunriseSunsetLocalHours(date, location);
    const dayLen = Math.max(8, sunTimes.sunset - sunTimes.sunrise);
    const segLen = dayLen / 8;
    const rahuIdxMap = { 0: 8, 1: 2, 2: 7, 3: 5, 4: 6, 5: 4, 6: 3 };
    const rahuSeg = rahuIdxMap[date.dayOfWeek()] || 8;
    const rahuStartMin = Math.round((sunTimes.sunrise + (rahuSeg - 1) * segLen) * 60);
    const rahuEndMin = Math.round((sunTimes.sunrise + rahuSeg * segLen) * 60);
    const rahuOverlap = winStartMin < rahuEndMin && winEndMin > rahuStartMin;

    // Abhijit window: 8th of 15 muhurtas
    const muhLen = dayLen / 15;
    const abhijitStart = Math.round((sunTimes.sunrise + 7 * muhLen) * 60);
    const abhijitEnd = Math.round((sunTimes.sunrise + 8 * muhLen) * 60);
    const inAbhijit = winStartMin < abhijitEnd && winEndMin > abhijitStart;

    return {
      rahuOverlap,
      rahuText: rahuOverlap
        ? `Overlaps Rāhu Kāla (${E.formatTimeMinutes(rahuStartMin)}–${E.formatTimeMinutes(rahuEndMin)})`
        : `Rāhu Kāla Clear`,
      inAbhijit,
      abhijitRange: `${E.formatTimeMinutes(abhijitStart)}–${E.formatTimeMinutes(abhijitEnd)}`,
      isMorning: winStartMin < 720,
      isWeekend: date.dayOfWeek() === 0 || date.dayOfWeek() === 6
    };
  }

  function scanCandidateSlots(state) {
    const ev = activeEvent(state);
    const profile = activeProfile(state);
    state.readiness = S.evaluateYajamanaReadiness(state.participants, state.startDate, state.location, state.ayanamshaId);
    const dateSummary = S.scanPersonalizedDates(
      profile, state.readiness, state.startDate, state.endDate,
      state.location, state.ayanamshaId, state.masaSystem, state.includeSunday, state.hideBadChandra
    );
    state.dateSummary = dateSummary;

    const bizCtx = profile.id === 'BUSINESS_OPENING' ? {
      mode: state.businessMode,
      companyName: String(state.companyName || '').trim(),
      detectedSyllable: state.companyDetectedSyllable || '',
      isManualOverride: Boolean(state.companyManualOverride)
    } : null;

    // Limit deep Lagna scan to top 12 passing dates for instant responsiveness
    const topDates = S.sortSuiteDates(dateSummary.passingDates, state.sortKey || 'DATE').slice(0, 12);
    const allSlots = [];
    for (const dRes of topDates) {
      const disha = ev.requiredInputs === 'TRAVEL' ? T.checkDishaShula(state.travelDirection, dRes.date.dayOfWeek()) : null;
      const rep = S.scanExactMuhurthaWindows(
        profile, dRes, state.readiness, state.location, state.ayanamshaId,
        state.masaSystem, state.strictPanchaka, state.scanStartHour, state.scanEndHour,
        state.minDuration || 4, !state.useCustomScanBounds, bizCtx
      );
      if (!state.selectedDate) state.selectedDate = dRes;
      if (!state.lagnaReport) state.lagnaReport = rep;
      for (const w of rep.windows) {
        const clr = computeClearanceInfo(dRes.date, state.location, w.startMinuteOfDay, w.endMinuteOfDay, w.nakshatra.number);
        const dishaPenalty = (disha && disha.isBlocked) ? -4 : 0;
        const rahuPenalty = clr.rahuOverlap ? -3 : 0;
        const abhijitBonus = clr.inAbhijit ? 1 : 0;
        const rankScore = (typeof w.compositeScore === 'number' ? w.compositeScore : w.d60Chain.totalScore) + dishaPenalty + rahuPenalty + abhijitBonus;
        allSlots.push({
          ...w,
          eventId: ev.id,
          eventTitle: ev.title,
          ruleTier: ev.ruleTier,
          clearance: clr,
          dishaStatus: disha,
          rankScore
        });
      }
    }
    allSlots.sort((a, b) => b.rankScore - a.rankScore || a.date.formatIso().localeCompare(b.date.formatIso()) || a.startMinuteOfDay - b.startMinuteOfDay);
    state.candidateSlots = allSlots.slice(0, 40);
  }

  // === STEP 1: Choose Category & Event ===
  function renderStep1(el, ctx) {
    ensureWizardState(ctx.state);
    const { state, render } = ctx;
    const quickEvents = T.getQuickAccessEvents();
    const activeCatId = state.selectedCategory || 'sanskaras';
    const activeCat = T.CATEGORIES.find((c) => c.id === activeCatId) || T.CATEGORIES[0];
    const catEvents = T.eventsInCategory(activeCat.id);
    const infoSheetEv = state.activeInfoSheetEventId ? T.eventById(state.activeInfoSheetEventId) : null;

    el.innerHTML = `
      ${buildProgressBarHtml(state)}

      <div class="mw-quick-bar">
        <span class="mw-quick-label">Quick Access</span>
        <div class="mw-quick-row">
          ${quickEvents.map((ev) => `
            <button type="button" class="mw-quick-chip" data-mw-pick="${esc(ev.id)}">
              <span>${esc(ev.shortLabel)}</span>
            </button>
          `).join('')}
        </div>
      </div>

      <div class="mw-cat-tabs" role="tablist" aria-label="Muhurtha Categories">
        ${T.CATEGORIES.map((c) => `
          <button type="button" role="tab" class="mw-cat-tab ${c.id === activeCat.id ? 'active' : ''}" data-mw-cat="${esc(c.id)}" aria-selected="${c.id === activeCat.id ? 'true' : 'false'}">
            <span>${esc(c.shortLabel)}</span>
          </button>
        `).join('')}
      </div>

      <div class="card mw-cat-panel">
        <div class="mw-cat-head">
          <div>
            <h2 style="margin:0;color:var(--maroon);font-size:1.18rem">${esc(activeCat.label)}</h2>
            <p class="muted" style="margin:2px 0 0">${esc(activeCat.subtitle)}</p>
          </div>
          <span class="mw-count-pill">${catEvents.length} rites</span>
        </div>

        ${infoSheetEv && infoSheetEv.ruleTier === 'info' ? `
          <div class="mw-info-sheet" role="region" aria-label="Classical Reference Sheet">
            <div class="row between" style="align-items:flex-start;gap:10px">
              <div>
                <span class="mw-tier-badge is-info">Classical Reference · No Date Finder</span>
                <h3 style="margin:6px 0 4px;color:var(--maroon)">${esc(infoSheetEv.title)}</h3>
                <p style="margin:0;font-size:0.86rem;color:var(--ink)"><strong>Timing:</strong> ${esc(infoSheetEv.infoSheet.timing)}</p>
              </div>
              <button type="button" class="btn-outline" id="mwCloseInfoSheetBtn" style="min-height:40px;padding:4px 10px">Close</button>
            </div>
            <ul class="mw-info-list">
              ${infoSheetEv.infoSheet.keyRites.map((r) => `<li>${esc(r)}</li>`).join('')}
            </ul>
            <p class="muted" style="margin:6px 0 0;font-size:0.82rem">${esc(infoSheetEv.infoSheet.classicalNote)}</p>
          </div>
        ` : ''}

        <div class="mw-event-grid">
          ${catEvents.map((ev) => {
            const isInfoOpen = state.infoPreviewEventId === ev.id;
            const numLabel = activeCat.id === 'sanskaras' && Number.isInteger(ev.sequenceOrder) ? `${ev.sequenceOrder}. ` : '';
            return `
              <div class="mw-event-card ${ev.id === state.selectedEventId ? 'is-selected' : ''} ${ev.ruleTier === 'info' ? 'is-info-card' : ''}">
                <button type="button" class="mw-event-main" data-mw-pick="${esc(ev.id)}">
                  <div class="mw-event-title">${esc(numLabel)}${esc(ev.title)}</div>
                  <div class="mw-event-sub">${esc(ev.subtitle)}</div>
                  <div class="mw-event-badges">
                    ${tierBadgeHtml(ev.ruleTier)}
                    ${ev.linksToParihara ? `<span class="mw-tier-badge is-link">↗ Parihara Log</span>` : ''}
                  </div>
                </button>
                <button type="button" class="mw-event-info-btn" data-mw-info="${esc(ev.id)}" aria-label="View classical rules for ${esc(ev.title)}" aria-expanded="${isInfoOpen ? 'true' : 'false'}" title="Classical rules">ⓘ</button>
                ${isInfoOpen ? `<div class="mw-inline-rule">${esc(ev.ruleNotes)}</div>` : ''}
              </div>
            `;
          }).join('')}
        </div>

        ${activeCat.footnote ? `<p class="mw-footnote">${esc(activeCat.footnote)}</p>` : ''}
      </div>
    `;

    bindProgressBar(el, ctx);
    el.querySelectorAll('[data-mw-cat]').forEach((btn) => {
      btn.onclick = () => {
        state.selectedCategory = btn.getAttribute('data-mw-cat');
        state.infoPreviewEventId = null;
        state.activeInfoSheetEventId = null;
        persistDraft(state);
        render();
      };
    });
    el.querySelectorAll('[data-mw-info]').forEach((btn) => {
      btn.onclick = (evt) => {
        evt.stopPropagation();
        const id = btn.getAttribute('data-mw-info');
        state.infoPreviewEventId = state.infoPreviewEventId === id ? null : id;
        render();
      };
    });
    const closeSheet = el.querySelector('#mwCloseInfoSheetBtn');
    if (closeSheet) closeSheet.onclick = () => { state.activeInfoSheetEventId = null; render(); };

    el.querySelectorAll('[data-mw-pick]').forEach((btn) => {
      btn.onclick = () => {
        const id = btn.getAttribute('data-mw-pick');
        const ev = T.eventById(id);
        state.selectedCategory = ev.categoryGroup;
        state.selectedEventId = ev.id;
        if (ev.ruleTier === 'info') {
          state.activeInfoSheetEventId = ev.id;
          render();
          return;
        }
        state.activeInfoSheetEventId = null;
        syncParticipantsForEvent(state, ev);
        T.recordRecentEvent(ev.id);
        state.step = 2;
        persistDraft(state);
        render();
      };
    });
  }

  // === STEP 2: Dynamic Inputs Only ===
  function renderStep2(el, ctx) {
    ensureWizardState(ctx.state);
    const { state, render, ui } = ctx;
    const ev = activeEvent(state);
    const profile = activeProfile(state);
    const isBusiness = profile.id === 'BUSINESS_OPENING';
    const isCompanyMode = isBusiness && state.businessMode === 'COMPANY';
    const bizMatch = (isCompanyMode && AC) ? AC.deriveFromName(state.companyName) : null;
    const pariharaAuthorized = Boolean(root.ArunodayaParihara && root.ArunodayaParihara.isAuthorized && root.ArunodayaParihara.isAuthorized());

    const participantCards = state.participants.map((p, idx) => {
      const curPada = p.pada || 1;
      const derivedRashi = V.rashiForNakshatraPada(p.nakId, curPada);
      p.rashiId = derivedRashi.id;
      const rawDob = p.rawDob !== undefined ? p.rawDob : (p.birthDateIso && root.ArunodayaDateParser ? root.ArunodayaDateParser.isoToDobDisplay(p.birthDateIso) : '');
      const parsed = p.useBirth ? parseDobSafe(rawDob) : null;

      const nakOpts = V.NAKSHATRAS.map((n) => `<option value="${n.id}" ${n.id === p.nakId ? 'selected' : ''}>${n.number}. ${esc(JI ? JI.nakshatra(n.number - 1, state.lang)[0] : n.displayName)}</option>`).join('');
      const padaOpts = [1, 2, 3, 4].map((num) => {
        const ra = V.rashiForNakshatraPada(p.nakId, num);
        return `<option value="${num}" ${num === curPada ? 'selected' : ''}>Pada ${num} → ${esc(JI ? JI.rashi(ra.number - 1, state.lang) : ra.sanskritName)}</option>`;
      }).join('');

      return `
        <div class="card mw-form-card">
          <div class="row between" style="gap:8px;flex-wrap:wrap">
            <h3 style="margin:0;color:var(--maroon)">${esc(p.role)}</h3>
            <div class="mw-mode-toggle" role="group" aria-label="Entry Mode">
              <button type="button" class="btn-chip ${!p.useBirth ? 'active' : ''}" data-mw-pmode="${idx}:nak">Rāśi / Nakṣatra</button>
              <button type="button" class="btn-chip ${p.useBirth ? 'active' : ''}" data-mw-pmode="${idx}:birth">Manual DOB</button>
            </div>
          </div>

          <div class="grid-2" style="margin-top:10px">
            <label class="field">${esc(p.role)} Name (optional)
              <input class="input" data-mw-pname="${idx}" value="${esc(p.name)}" placeholder="Enter full name" />
            </label>
            ${p.useBirth ? `
              <label class="field">Date of Birth
                <input type="text" inputmode="text" autocomplete="bday" class="input" data-mw-dob="${idx}" value="${esc(rawDob)}" placeholder="e.g. 25/Dec/1980 or 25dec80" />
                <span class="mw-dob-feedback ${parsed && parsed.valid ? 'is-ok' : (parsed && !parsed.empty ? 'is-err' : '')}" id="mwDobFb_${idx}">
                  ${parsed && parsed.valid ? `✓ ${esc(parsed.display)} (${esc(parsed.iso)})` : (parsed && !parsed.empty ? esc(parsed.error) : 'Freely type with /, :, spaces, or no separators')}
                </span>
              </label>
              <label class="field">Birth Time (optional)
                <input type="time" class="input" step="60" data-mw-btime="${idx}" value="${esc(p.birthTime || '06:30')}" />
              </label>
              <label class="field">Birth Place
                <select class="input" data-mw-bplace="${idx}">
                  ${E.LOCATION_PRESETS.map((loc, li) => `<option value="${li}" ${loc.name === (p.birthPlace && p.birthPlace.name) ? 'selected' : ''}>${esc(loc.name)}</option>`).join('')}
                </select>
              </label>
            ` : `
              <label class="field">Janma Nakṣatra
                <select class="input" data-mw-pnak="${idx}">${nakOpts}</select>
              </label>
              <label class="field">Pada &amp; Derived Rāśi
                <select class="input" data-mw-ppada="${idx}">${padaOpts}</select>
              </label>
            `}
          </div>
        </div>
      `;
    }).join('');

    const bizModeHtml = isBusiness ? `
      <div class="card">
        <h3 style="margin:0 0 8px;color:var(--maroon)">Business Structure</h3>
        <div class="row" style="gap:8px;flex-wrap:wrap">
          ${['PROPRIETOR', 'PARTNERSHIP', 'COMPANY'].map((modeId) => `
            <button type="button" class="btn-chip ${state.businessMode === modeId ? 'active' : ''}" data-mw-biz="${modeId}" style="min-height:44px">
              ${esc(AC ? AC.businessModeLabel(modeId, state.lang) : modeId)}
            </button>
          `).join('')}
        </div>
        ${isCompanyMode ? `
          <div style="margin-top:10px">
            <label class="field">Company / Brand Name (Avakahada Chakra)
              <input class="input" id="mwCompanyInput" value="${esc(state.companyName)}" placeholder="e.g., Sri Lakshmi Traders" />
            </label>
            ${bizMatch ? `<p class="muted" style="margin:4px 0 0">Detected syllable: <strong>${esc(bizMatch.matchedSyllable)}</strong> → ${esc(bizMatch.nakshatra.displayName)} P${bizMatch.pada} (${esc(bizMatch.rashi.sanskritName)})</p>` : ''}
          </div>
        ` : ''}
      </div>
    ` : '';

    const specialControlsHtml = `
      ${ev.safetyNotice ? `<div class="mw-safety-banner" role="alert">⚕ ${esc(ev.safetyNotice)}</div>` : ''}
      ${ev.id === 'gruhapravesha' ? `
        <div class="card">
          <h3 style="margin:0 0 8px;color:var(--maroon)">Gṛhapraveśa Type</h3>
          <div class="row" style="gap:8px;flex-wrap:wrap">
            <button type="button" class="btn-chip ${state.propertyType === 'APURVA' ? 'active' : ''}" data-mw-prop="APURVA" style="min-height:44px">Apūrva (New House)</button>
            <button type="button" class="btn-chip ${state.propertyType === 'SAPURVA' ? 'active' : ''}" data-mw-prop="SAPURVA" style="min-height:44px">Sapūrva (Existing / Renovated)</button>
          </div>
        </div>
      ` : ''}
      ${ev.requiredInputs === 'TRAVEL' ? `
        <div class="card">
          <h3 style="margin:0 0 6px;color:var(--maroon)">Travel Direction (Diśā Śūla Check)</h3>
          <p class="muted" style="margin:0 0 8px">Flags directions with classical weekday Diśā Śūla directly inside your candidate slots.</p>
          <div class="row" style="gap:8px;flex-wrap:wrap">
            ${Object.values(T.DISHA_SHULA).map((d) => `
              <button type="button" class="btn-chip ${state.travelDirection === d.id ? 'active' : ''}" data-mw-dir="${d.id}" style="min-height:44px">${esc(d.label)}</button>
            `).join('')}
          </div>
        </div>
      ` : ''}
      ${ev.linksToParihara ? `
        <div class="card card-warm row between" style="flex-wrap:wrap;gap:10px">
          <div>
            <strong style="color:var(--maroon)">Need remedial prescriptions or case records?</strong>
            <div class="muted">${pariharaAuthorized ? 'Jump straight to your Parihara & Case Log workspace.' : 'Sign in as a practitioner to open the Parihara & Case Log tab.'}</div>
          </div>
          ${pariharaAuthorized ? `<button type="button" class="btn-outline" id="mwOpenPariharaBtn" style="min-height:44px">Open Parihara &amp; Case Log →</button>` : ''}
        </div>
      ` : ''}
    `;

    el.innerHTML = `
      ${buildProgressBarHtml(state)}
      <div class="card mw-event-banner">
        <div class="row between" style="gap:8px;flex-wrap:wrap;align-items:flex-start">
          <div>
            <h2 style="margin:0;color:var(--maroon);font-size:1.18rem">${esc(ev.title)}</h2>
            <p class="muted" style="margin:3px 0 0">${esc(ev.ruleNotes)}</p>
          </div>
          ${tierBadgeHtml(ev.ruleTier)}
        </div>
      </div>

      ${specialControlsHtml}
      ${bizModeHtml}
      ${participantCards}

      <div class="card">
        <h3 style="margin:0 0 8px;color:var(--maroon)">City &amp; Date Window</h3>
        <div class="row between" style="gap:8px;flex-wrap:wrap;margin-bottom:10px">
          <span><strong>Location:</strong> ${esc(state.location.name)} (${esc(state.location.tzLabel)})</span>
          <button type="button" class="btn-outline" id="mwChangeLocBtn" style="min-height:44px">Change City</button>
        </div>
        <div class="grid-2">
          <label class="field">Start Date
            <input type="date" id="mwStartDate" class="input" value="${state.startDate.formatIso()}" />
          </label>
          <label class="field">End Date
            <input type="date" id="mwEndDate" class="input" value="${state.endDate.formatIso()}" />
          </label>
        </div>
        <div class="row" style="margin-top:10px;gap:6px;flex-wrap:wrap">
          <button type="button" class="btn-chip" data-mw-span="7">7d</button>
          <button type="button" class="btn-chip" data-mw-span="14">14d</button>
          <button type="button" class="btn-chip" data-mw-span="30">30d</button>
          <button type="button" class="btn-chip" data-mw-span="60">60d</button>
          <button type="button" class="btn-chip" data-mw-span="90">90d</button>
        </div>
      </div>

      <button type="button" class="btn-primary" id="mwFindSlotsBtn" style="width:100%;min-height:50px">Find Auspicious Slots →</button>
    `;

    bindProgressBar(el, ctx);
    el.querySelectorAll('[data-mw-prop]').forEach((b) => b.onclick = () => { state.propertyType = b.getAttribute('data-mw-prop'); persistDraft(state); render(); });
    el.querySelectorAll('[data-mw-dir]').forEach((b) => b.onclick = () => { state.travelDirection = b.getAttribute('data-mw-dir'); persistDraft(state); render(); });
    const pariBtn = el.querySelector('#mwOpenPariharaBtn');
    if (pariBtn) pariBtn.onclick = () => { state.section = 'PARIHARA'; render(); };
    const locBtn = el.querySelector('#mwChangeLocBtn');
    if (locBtn) locBtn.onclick = () => { const h = document.getElementById('locationBtn'); if (h) h.click(); };

    el.querySelectorAll('[data-mw-biz]').forEach((b) => b.onclick = () => {
      state.businessMode = b.getAttribute('data-mw-biz');
      syncParticipantsForEvent(state, ev);
      render();
    });
    const compInp = el.querySelector('#mwCompanyInput');
    if (compInp) compInp.oninput = () => {
      state.companyName = compInp.value;
      if (state.participants[0]) {
        state.participants[0].name = compInp.value;
        const m = AC ? AC.deriveFromName(compInp.value) : null;
        if (m && !state.companyManualOverride) {
          state.participants[0].nakId = m.nakshatra.id;
          state.participants[0].pada = m.pada || 1;
          state.participants[0].rashiId = V.rashiForNakshatraPada(m.nakshatra.id, m.pada || 1).id;
          state.companyDetectedSyllable = m.matchedSyllable;
        }
      }
    };

    el.querySelectorAll('[data-mw-pmode]').forEach((b) => b.onclick = () => {
      const [i, mode] = b.getAttribute('data-mw-pmode').split(':');
      state.participants[Number(i)].useBirth = mode === 'birth';
      render();
    });
    el.querySelectorAll('[data-mw-pname]').forEach((inp) => inp.oninput = () => {
      state.participants[Number(inp.getAttribute('data-mw-pname'))].name = inp.value;
    });
    // Raw DOB text entry: NEVER reformat inside oninput! Parse live into separate parsed state.
    el.querySelectorAll('[data-mw-dob]').forEach((inp) => inp.oninput = () => {
      const idx = Number(inp.getAttribute('data-mw-dob'));
      const p = state.participants[idx];
      p.rawDob = inp.value;
      const parsed = parseDobSafe(inp.value);
      p.birthDateIso = parsed.valid ? parsed.iso : '';
      const fb = el.querySelector(`#mwDobFb_${idx}`);
      if (fb) {
        fb.className = `mw-dob-feedback ${parsed.valid ? 'is-ok' : (!parsed.empty ? 'is-err' : '')}`;
        fb.textContent = parsed.valid ? `✓ ${parsed.display} (${parsed.iso})` : (!parsed.empty ? parsed.error : 'Freely type with /, :, spaces, or no separators');
      }
    });
    el.querySelectorAll('[data-mw-btime]').forEach((inp) => inp.onchange = () => {
      state.participants[Number(inp.getAttribute('data-mw-btime'))].birthTime = inp.value;
    });
    el.querySelectorAll('[data-mw-bplace]').forEach((sel) => sel.onchange = () => {
      state.participants[Number(sel.getAttribute('data-mw-bplace'))].birthPlace = E.LOCATION_PRESETS[Number(sel.value)];
    });
    el.querySelectorAll('[data-mw-pnak]').forEach((sel) => sel.onchange = () => {
      const p = state.participants[Number(sel.getAttribute('data-mw-pnak'))];
      p.nakId = sel.value;
      p.pada = 1;
      p.rashiId = V.rashiForNakshatraPada(p.nakId, 1).id;
      render();
    });
    el.querySelectorAll('[data-mw-ppada]').forEach((sel) => sel.onchange = () => {
      const p = state.participants[Number(sel.getAttribute('data-mw-ppada'))];
      p.pada = Math.max(1, Math.min(4, Number(sel.value) || 1));
      p.rashiId = V.rashiForNakshatraPada(p.nakId, p.pada).id;
      render();
    });
    el.querySelectorAll('[data-mw-span]').forEach((b) => b.onclick = () => {
      const span = Number(b.getAttribute('data-mw-span'));
      state.endDate = state.startDate.plusDays(span);
      const endInp = el.querySelector('#mwEndDate');
      if (endInp) endInp.value = state.endDate.formatIso();
    });
    const sInp = el.querySelector('#mwStartDate');
    if (sInp) sInp.onchange = () => { if (sInp.value) state.startDate = E.CivilDate.fromIso(sInp.value); };
    const eInp = el.querySelector('#mwEndDate');
    if (eInp) eInp.onchange = () => { if (eInp.value) state.endDate = E.CivilDate.fromIso(eInp.value); };

    el.querySelector('#mwFindSlotsBtn').onclick = () => {
      scanCandidateSlots(state);
      state.slotFilter = 'ALL';
      state.step = 3;
      persistDraft(state);
      render();
    };
  }

  // === STEP 3: Ranked Candidate Slots ===
  function renderStep3(el, ctx) {
    ensureWizardState(ctx.state);
    const { state, render } = ctx;
    const ev = activeEvent(state);
    if (!state.candidateSlots.length && !state.dateSummary) {
      scanCandidateSlots(state);
    }
    const all = state.candidateSlots || [];
    const counts = {
      ALL: all.length,
      MORNING: all.filter((w) => w.clearance && w.clearance.isMorning).length,
      ABHIJIT: all.filter((w) => w.clearance && w.clearance.inAbhijit).length,
      WEEKEND: all.filter((w) => w.clearance && w.clearance.isWeekend).length
    };
    const filtered = all.filter((w) => {
      if (state.slotFilter === 'MORNING') return w.clearance && w.clearance.isMorning;
      if (state.slotFilter === 'ABHIJIT') return w.clearance && w.clearance.inAbhijit;
      if (state.slotFilter === 'WEEKEND') return w.clearance && w.clearance.isWeekend;
      return true;
    });
    const shortlistedKeys = new Set(state.shortlist.map((w) => w.shortlistKey));

    el.innerHTML = `
      ${buildProgressBarHtml(state)}
      <div class="card">
        <div class="row between" style="gap:8px;flex-wrap:wrap">
          <div>
            <h2 style="margin:0;color:var(--maroon);font-size:1.15rem">Candidate Muhūrtha Slots</h2>
            <p class="muted" style="margin:2px 0 0">${esc(ev.title)} · ${esc(state.location.name)} · ${state.dateSummary ? `${state.dateSummary.passingDates.length}/${state.dateSummary.totalDaysScanned} days passed` : ''}</p>
          </div>
          ${tierBadgeHtml(ev.ruleTier)}
        </div>
        <div class="mw-filter-pills" role="group" aria-label="Filter candidate slots">
          ${[
            ['ALL', `All (${counts.ALL})`],
            ['MORNING', `Morning (${counts.MORNING})`],
            ['ABHIJIT', `Abhijit (${counts.ABHIJIT})`],
            ['WEEKEND', `Weekend (${counts.WEEKEND})`]
          ].map(([k, lbl]) => `
            <button type="button" class="btn-chip ${state.slotFilter === k ? 'active' : ''}" data-mw-filter="${k}" style="min-height:40px">${lbl}</button>
          `).join('')}
        </div>
      </div>

      ${filtered.length === 0 ? `
        <div class="card"><p class="muted">No candidate slots matched this filter. Try switching to <strong>All</strong> or expanding the date window in Step 2.</p></div>
      ` : filtered.map((w, idx) => {
        const se = w.shastricEval || { shields: [], clearedPenalties: [], activePenalties: [] };
        const checked = shortlistedKeys.has(w.shortlistKey);
        return `
          <div class="mw-slot-card ${checked ? 'is-selected' : ''}">
            <div class="row between" style="gap:8px;flex-wrap:wrap">
              <div>
                <div class="mw-slot-date">${esc(w.date.formatShort())} · ${esc(w.date.varaSanskrit())}</div>
                <div class="mw-slot-time mono">${esc(w.timeRangeText)} ${esc(w.location.tzLabel)} (${w.durationMinutes} min)</div>
              </div>
              <div class="row" style="gap:6px">
                <span class="mw-rank-pill">Rank #${idx + 1}</span>
                <span class="badge badge-ok">Score ${w.rankScore >= 0 ? '+' : ''}${w.rankScore}</span>
              </div>
            </div>
            <div class="mw-slot-grid">
              <div><strong>Tithi:</strong> ${esc(w.tithi.fullLabel)}</div>
              <div><strong>Nakṣatra:</strong> ${esc(w.nakshatra.displayName)}</div>
              <div><strong>Yoga / Karaṇa:</strong> ${esc(w.fullPanchanga.yoga.en)} / ${esc(w.fullPanchanga.karana.en)}</div>
              <div><strong>Lagna:</strong> ${esc(w.lagnaSpanText)} · D60 ${esc(w.representativeLagnaD60.name)}</div>
            </div>
            <div class="mw-slot-badges">
              <span class="badge ${w.clearance.rahuOverlap ? 'badge-warn' : 'badge-ok'}">${w.clearance.rahuOverlap ? '⚠ ' : '✓ '}${esc(w.clearance.rahuText)}</span>
              ${w.clearance.inAbhijit ? `<span class="badge badge-bonus">☀ Abhijit (${esc(w.clearance.abhijitRange)})</span>` : ''}
              ${w.dishaStatus ? `<span class="badge ${w.dishaStatus.isBlocked ? 'badge-bad' : 'badge-ok'}">${esc(w.dishaStatus.note)}</span>` : ''}
              ${(w.evals || []).map((evItem) => `<span class="badge ${evItem.isAshtama || evItem.tara.status === 'INAUSPICIOUS' ? 'badge-bad' : 'badge-ok'}">${esc(evItem.displayLabel)}: T#${evItem.tara.index} · C-H${evItem.chandra.houseFromJanma}</span>`).join('')}
              ${se.shields.map((s) => `<span class="badge badge-shield">🛡 ${esc(s)}</span>`).join('')}
              ${se.clearedPenalties.length ? `<span class="badge badge-cleared">Nullified: ${esc(se.clearedPenalties.join(', '))}</span>` : ''}
            </div>
            <div class="row between" style="margin-top:8px;gap:8px;flex-wrap:wrap">
              <button type="button" class="btn-outline" data-mw-toggle-sl="${esc(w.shortlistKey)}" style="min-height:42px">${checked ? '✓ Shortlisted' : '+ Shortlist'}</button>
              <button type="button" class="btn-primary" data-mw-open-sum="${esc(w.shortlistKey)}" style="min-height:42px">Select &amp; View Summary →</button>
            </div>
          </div>
        `;
      }).join('')}
    `;

    bindProgressBar(el, ctx);
    el.querySelectorAll('[data-mw-filter]').forEach((b) => b.onclick = () => {
      state.slotFilter = b.getAttribute('data-mw-filter');
      render();
    });
    el.querySelectorAll('[data-mw-toggle-sl]').forEach((b) => b.onclick = () => {
      const key = b.getAttribute('data-mw-toggle-sl');
      const slot = all.find((x) => x.shortlistKey === key);
      if (!slot) return;
      const ex = state.shortlist.findIndex((x) => x.shortlistKey === key);
      if (ex >= 0) state.shortlist.splice(ex, 1);
      else state.shortlist.push(slot);
      render();
    });
    el.querySelectorAll('[data-mw-open-sum]').forEach((b) => b.onclick = () => {
      const key = b.getAttribute('data-mw-open-sum');
      const slot = all.find((x) => x.shortlistKey === key);
      if (!slot) return;
      if (!state.shortlist.some((x) => x.shortlistKey === key)) {
        state.shortlist.unshift(slot);
      } else {
        const idx = state.shortlist.findIndex((x) => x.shortlistKey === key);
        const [item] = state.shortlist.splice(idx, 1);
        state.shortlist.unshift(item);
      }
      state.step = 4;
      persistDraft(state);
      render();
    });
  }

  // === STEP 4: Summary, Sankalpa & Share ===
  function renderStep4(el, ctx) {
    ensureWizardState(ctx.state);
    const { state, render, openWaPreviewModal, astroSummaryHtml, openAstroProfileModal, hasAstroProfile, formatAstroSignature } = ctx;
    const ev = activeEvent(state);
    const primary = state.shortlist[0];
    const ap = state.astrologerProfile;
    const showAstroFooter = Boolean(state.meta.includeAstrologer && hasAstroProfile(ap));
    const astroSig = showAstroFooter ? formatAstroSignature(ap) : '';

    if (!primary) {
      el.innerHTML = `${buildProgressBarHtml(state)}<div class="card"><p class="muted">No slot selected yet. Go back to Step 3 and pick a Muhūrtha slot.</p></div>`;
      bindProgressBar(el, ctx);
      return;
    }

    const se = primary.shastricEval || { shields: [], clearedPenalties: [], activePenalties: [] };
    const sankalpaText = formatSankalpaForEvent(state, primary);
    const waText = buildWhatsappText(state, primary);
    const waHref = `https://api.whatsapp.com/send?text=${encodeURIComponent(waText)}`;

    el.innerHTML = `
      ${buildProgressBarHtml(state)}
      <div class="card no-print">
        <div class="row between" style="gap:10px;flex-wrap:wrap">
          <div>
            <h2 style="margin:0;color:var(--maroon)">Summary, Saṅkalpa &amp; Share</h2>
            <p class="muted" style="margin:2px 0 0">${esc(ev.title)} · ${state.shortlist.length} option(s) shortlisted</p>
          </div>
          <div class="row" style="gap:8px;flex-wrap:wrap">
            <button type="button" class="btn-outline" id="mwPreviewWaBtn" style="min-height:44px">Preview WhatsApp</button>
            <a class="dp-btn-wa-primary" href="${esc(waHref)}" target="_blank" rel="noopener noreferrer" style="min-height:44px;padding:0 14px;display:inline-flex;align-items:center">Share WhatsApp</a>
            <button type="button" class="btn-primary" id="mwExportPdfBtn" style="min-height:44px">Export PDF</button>
          </div>
        </div>
        <div class="grid-2" style="margin-top:12px">
          <label class="field">Yajamāna Name<input class="input" id="mwMetaName" value="${esc(state.meta.yajamanaName)}" placeholder="Enter full name" /></label>
          <label class="field">Gotra<input class="input" id="mwMetaGotra" value="${esc(state.meta.gotra)}" placeholder="Gotra" /></label>
          <label class="field">Venue / City<input class="input" id="mwMetaVenue" value="${esc(state.meta.venueCity || state.location.name)}" /></label>
        </div>
        <div style="margin-top:10px">${astroSummaryHtml('mwIncludeAstro', state.meta.includeAstrologer, 'mwEditAstroBtn')}</div>
      </div>

      <div class="patrika-sheet">
        <div class="patrika-banner">
          <div class="kicker">Arunodaya Darpana · Śubha Muhūrtha Patrika</div>
          <h2>${esc(ev.title)}${ev.id === 'gruhapravesha' ? ` (${state.propertyType === 'SAPURVA' ? 'Sapūrva' : 'Apūrva'})` : ''}</h2>
          <div style="font-size:0.84rem;color:#F7E6C4">${esc(primary.date.formatShort())} · ${esc(primary.timeRangeText)} ${esc(primary.location.tzLabel)} · ${esc(T.ruleTierLabel(ev.ruleTier))}</div>
        </div>

        <section class="dp-sankalpa-card" style="margin-top:10px">
          <div class="dp-sankalpa-head">
            <h3 class="dp-sankalpa-title">Saṅkalpa for the Muhūrtha</h3>
          </div>
          <p class="dp-sankalpa-text">${esc(sankalpaText)}</p>
        </section>

        <div class="patrika-option" style="margin-top:10px">
          <h3 style="margin:0 0 6px;color:var(--maroon)">Full Rule Breakdown</h3>
          <div class="mw-slot-grid">
            <div><strong>Tithi:</strong> ${esc(primary.tithi.fullLabel)}</div>
            <div><strong>Nakṣatra:</strong> ${esc(primary.nakshatra.displayName)}</div>
            <div><strong>Vāra:</strong> ${esc(primary.date.varaSanskrit())}</div>
            <div><strong>Yoga / Karaṇa:</strong> ${esc(primary.fullPanchanga.yoga.en)} / ${esc(primary.fullPanchanga.karana.en)}</div>
            <div><strong>Lagna / D60:</strong> ${esc(primary.lagnaSpanText)} · ${esc(primary.representativeLagnaD60.name)} #${primary.representativeLagnaD60.number}</div>
            <div><strong>Pañcaka:</strong> ${esc(primary.panchaka.en)}</div>
            <div><strong>KP Cusp ${primary.targetCusp} CSL:</strong> ${esc(primary.targetCsl.displayName)} → H[${primary.matchedHouses.join(',')}]</div>
            <div><strong>Rāhu Kāla / Abhijit:</strong> ${primary.clearance ? esc(primary.clearance.rahuText) : 'Clear'}</div>
          </div>
          <div class="mw-slot-badges" style="margin-top:8px">
            <span class="badge badge-ok">✓ Tier 1 Hard Blocks Passed</span>
            ${se.shields.map((s) => `<span class="badge badge-shield">🛡 ${esc(s)}</span>`).join('')}
            ${se.clearedPenalties.map((p) => `<span class="badge badge-cleared">Nullified: ${esc(p)}</span>`).join('')}
            ${se.activePenalties.map((p) => `<span class="badge badge-warn">Tier 2: ${esc(p)}</span>`).join('')}
            ${primary.dishaStatus ? `<span class="badge ${primary.dishaStatus.isBlocked ? 'badge-bad' : 'badge-ok'}">${esc(primary.dishaStatus.note)}</span>` : ''}
          </div>
        </div>

        <div style="display:flex;justify-content:space-between;flex-wrap:wrap;gap:6px;border-top:1px solid var(--gold);padding-top:10px;font-size:0.78rem;color:var(--muted);margin-top:8px">
          <span>Arunodaya Darpana — Śāstric Muhūrtha Engine</span>
          ${astroSig ? `<span style="color:var(--ink);font-weight:600">${esc(astroSig)}</span>` : ''}
        </div>
      </div>
    `;

    bindProgressBar(el, ctx);
    const bindMeta = (id, key) => {
      const inp = el.querySelector(`#${id}`);
      if (inp) inp.oninput = () => { state.meta[key] = inp.value; };
    };
    bindMeta('mwMetaName', 'yajamanaName');
    bindMeta('mwMetaGotra', 'gotra');
    bindMeta('mwMetaVenue', 'venueCity');
    const inc = el.querySelector('#mwIncludeAstro');
    if (inc) inc.onchange = () => { state.meta.includeAstrologer = inc.checked; render(); };
    const editAstro = el.querySelector('#mwEditAstroBtn');
    if (editAstro) editAstro.onclick = () => openAstroProfileModal();
    const pdfBtn = el.querySelector('#mwExportPdfBtn');
    if (pdfBtn) pdfBtn.onclick = () => window.print();
    const waBtn = el.querySelector('#mwPreviewWaBtn');
    if (waBtn) waBtn.onclick = () => openWaPreviewModal(waText, `${ev.shortLabel} · ${T.ruleTierLabel(ev.ruleTier)}`);
  }

  root.ArunodayaMuhurthaWizard = {
    renderStep1,
    renderStep2,
    renderStep3,
    renderStep4,
    scanCandidateSlots,
    buildWhatsappText,
    formatSankalpaForEvent
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
