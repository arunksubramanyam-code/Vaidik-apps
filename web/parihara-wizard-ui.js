/**
 * Arunodaya Darpana — Parihara & Advice 4-Step Wizard UI Builders
 * Pure HTML template helpers reused by web/parihara.js.
 * Reuses Muhurtha's maroon-and-gold .mw-progress-shell tokens verbatim.
 */

export function renderTopSwitchHtml({ activeTab, isAdmin, caseCount }) {
  const isConsult = activeTab === 'consult';
  const isHistory = activeTab === 'history';
  const isRepo = activeTab === 'repository' && isAdmin;
  return `
    <div class="rx-subview-switch" role="tablist" aria-label="Parihara workspace views">
      <button type="button" role="tab" id="rxTabConsult" class="rx-subview-btn ${isConsult ? 'is-active' : ''}" aria-selected="${isConsult}">Consult</button>
      <button type="button" role="tab" id="rxTabHistory" class="rx-subview-btn ${isHistory ? 'is-active' : ''}" aria-selected="${isHistory}">Case Log${caseCount ? ` (${caseCount})` : ''}</button>
      ${isAdmin ? `<button type="button" role="tab" id="rxTabRepository" class="rx-subview-btn ${isRepo ? 'is-active' : ''}" aria-selected="${isRepo}">Repository</button>` : ''}
    </div>
  `;
}

export function renderProgressShellHtml({ state, idInfo, esc }) {
  const isAmend = state.consultMode === 'amend' && Boolean(state.loadedCase && state.loadedCase.id);
  const yajName = (state.caseForm.yajamanaName || state.prescription.prichakaName || '').trim();
  const hasChip = Boolean(yajName || isAmend);
  const chipLabel = hasChip
    ? `${yajName || (state.loadedCase && state.loadedCase.yajamanaName) || 'Case'} · ${idInfo.previewId}`
    : (isAmend ? idInfo.previewId : 'New Consultation');

  const steps = [
    { n: 1, label: 'Start' },
    { n: 2, label: 'Yajamāna' },
    { n: 3, label: 'Remedies' },
    { n: 4, label: 'Export' }
  ];

  return `
    <div class="mw-progress-shell rx-progress-shell no-print" role="region" aria-label="Parihara Consultation Progress">
      <div class="mw-progress-top">
        <div class="row" style="gap:6px;align-items:center;min-width:0;flex:1">
          ${state.consultStep > 1
            ? `<button type="button" class="mw-back-btn" id="rxStepBackTopBtn">← Back</button>`
            : `<span class="mw-kicker">Śāstric Parihara</span>`}
          <span class="mw-selected-chip" title="${esc(chipLabel)}">${esc(chipLabel)}</span>
        </div>
        <button type="button" class="rx-clear-draft-btn" id="rxClearDraftBtn" title="Clear draft and start fresh">Start Fresh</button>
      </div>
      <div class="mw-steps-row" role="tablist" aria-label="Consultation Steps">
        ${steps.map((st) => {
          const isActive = state.consultStep === st.n;
          const isDone = state.consultStep > st.n;
          const cls = isActive ? 'is-active' : isDone ? 'is-done' : '';
          // In amend mode, allow tapping ANY step (1–4) directly.
          const disabled = !isAmend && st.n > state.consultMaxStep && st.n > 2;
          return `<button type="button" role="tab" class="mw-step-pill ${cls}" data-rx-step="${st.n}" aria-selected="${isActive}" ${disabled ? 'disabled' : ''}>
            <span class="mw-step-num">${st.n}</span>
            <span>${st.label}</span>
          </button>`;
        }).join('')}
      </div>
    </div>
  `;
}

export function renderStep1Html({ state, esc, caseStatusLabel, isoToDobReadable }) {
  const ch = state.caseHistory;
  const recentCases = (ch.cases || []).slice(0, 5);
  return `
    <div class="rx-start-grid">
      <button type="button" class="rx-start-card is-primary" id="rxStartNewConsultBtn">
        <span class="rx-start-icon" aria-hidden="true">✦</span>
        <span class="rx-start-title">New Consultation</span>
        <span class="rx-start-sub">Begin a fresh Yajamāna consultation, assign a new Case ID, prescribe remedies &amp; export PDF.</span>
      </button>
      <button type="button" class="rx-start-card" id="rxOpenCaseLogBtn">
        <span class="rx-start-icon" aria-hidden="true">↺</span>
        <span class="rx-start-title">Recall / Amend Existing Case</span>
        <span class="rx-start-sub">Open the searchable Case Log to inspect history, filter by status, or amend any prior case.</span>
      </button>
    </div>

    <div class="card" style="margin-top:12px">
      <div class="row between" style="gap:8px;margin-bottom:8px;flex-wrap:wrap">
        <h3 style="margin:0;color:var(--maroon)">Recent Cases (1-Tap Recall)</h3>
        <button type="button" class="link-btn" id="rxSeeAllCasesLink">View all in Case Log →</button>
      </div>
      ${ch.loading && !recentCases.length
        ? '<p class="muted" style="margin:0">Loading recent cases…</p>'
        : ch.error && !recentCases.length
          ? `<div class="parihara-alert is-error">${esc(ch.error)}</div>`
          : recentCases.length
            ? `<div class="rx-recent-list">
                ${recentCases.map((c) => `
                  <button type="button" class="rx-recent-row" data-rx-recall-case="${esc(c.id)}">
                    <div class="rx-recent-main">
                      <div class="row" style="gap:6px;flex-wrap:wrap;align-items:center">
                        <span class="case-id-pill">${esc(c.latestDisplayId || c.baseCaseKey)}</span>
                        <span class="case-status-badge status-${esc(c.status)}">${esc(caseStatusLabel(c.status))}</span>
                      </div>
                      <div class="rx-recent-name">${esc(c.yajamanaName)}</div>
                      <div class="muted" style="font-size:0.76rem">Visit: ${esc(isoToDobReadable(c.lastVisitDate) || c.lastVisitDate)} · ${c.remedyCount} remed${c.remedyCount === 1 ? 'y' : 'ies'}</div>
                    </div>
                    <span class="rx-recent-arrow" aria-hidden="true">Amend →</span>
                  </button>
                `).join('')}
              </div>`
            : '<p class="muted" style="margin:0">No saved cases yet. Choose <strong>New Consultation</strong> above to create your first case.</p>'}
    </div>
  `;
}

export function renderStep2Html({
  state,
  idInfo,
  astroSummary,
  statusOptionsHtml,
  hasRxBirthDetails,
  isoToDobDisplay,
  isoToDobReadable,
  esc
}) {
  const cf = state.caseForm;
  const rx = state.prescription;
  const isAmend = idInfo.isAmend;
  return `
    <div class="card">
      <div class="row between" style="margin-bottom:8px;flex-wrap:wrap;gap:8px">
        <h3 style="margin:0;color:var(--maroon)">Step 2 · Yajamāna &amp; Birth Details</h3>
        <button type="button" id="rxEditAstroBtn" class="link-btn">Edit Astrologer Header</button>
      </div>

      ${isAmend ? `
        <div class="case-amend-banner">
          <div>
            <strong>Amending ${esc(idInfo.baseKey)}</strong>
            <div style="font-size:0.82rem">Immutable opening ID fields (<code>baseCaseKey</code>, <code>yajamanaSlug</code>, <code>openYm</code>) are locked. Saving creates <strong>${esc(idInfo.nextVersionKey)}</strong> (${esc(idInfo.previewId)}).</div>
          </div>
          <button type="button" id="rxDetachCaseBtn" class="btn-outline parihara-sm-btn">Detach to New Case</button>
        </div>
      ` : ''}

      ${state.step2Error ? `<div class="parihara-alert is-error rx-step2-error" role="alert">${esc(state.step2Error)}</div>` : ''}

      <div class="case-id-preview-row" style="margin-bottom:10px">
        <span class="case-id-chip" id="rxCaseIdPreview">ID Preview: <strong>${esc(idInfo.previewId)}</strong></span>
        ${!isAmend ? `
          <label class="case-slug-override-wrap">
            <span class="muted" style="font-size:0.74rem">Part 1 Override:</span>
            <input type="text" id="rxCaseSlugOverride" class="input case-slug-override-input" maxlength="12" value="${esc(cf.slugOverride)}" placeholder="${esc(idInfo.slug)}" aria-label="Case ID Part 1 override" />
          </label>
        ` : `<span class="muted" style="font-size:0.76rem">Opening key locked · status editable below</span>`}
      </div>

      <div class="grid-2">
        <label class="field">Yajamāna Name *
          <input type="text" id="rxYajamanaName" class="input" value="${esc(cf.yajamanaName || rx.prichakaName)}" placeholder="Enter Yajamāna name (EN, KN, TE, or DEVA)" />
        </label>
        <label class="field">Date of Birth (optional)
          <input type="text" id="rxCaseDob" class="input" inputmode="text" autocomplete="bday" value="${esc(cf.dobDisplay)}" placeholder="e.g. 25/Dec/1980, 25:dec:80, 25dec80" />
          <span id="rxCaseDobHint" class="dob-hint ${cf.dobError ? 'is-err' : (cf.dobIso ? 'is-ok' : '')}">${esc(cf.dobError || (cf.dobIso ? `Parsed: ${isoToDobReadable(cf.dobIso)}` : ''))}</span>
        </label>
        <label class="field">Visit Date
          <input type="text" id="rxVisitDate" class="input" inputmode="text" value="${esc(cf.visitDateDisplay)}" placeholder="e.g. 25/Dec/2026 or 25dec26" />
          <span id="rxVisitDateHint" class="dob-hint ${cf.visitDateError ? 'is-err' : (cf.visitDateIso ? 'is-ok' : '')}">${esc(cf.visitDateError || (cf.visitDateIso ? `Parsed: ${isoToDobReadable(cf.visitDateIso)}` : ''))}</span>
        </label>
        <label class="field">Prucchaka Name (optional, if different)
          <input type="text" id="rxPrucchakaName" class="input" value="${esc(cf.prucchakaName)}" placeholder="Leave blank if same as Yajamāna" />
        </label>
        <label class="field">Janma Nakṣatra / Rāśi (optional)
          <input type="text" id="rxNakshatraRashi" class="input" value="${esc(rx.nakshatraRashi)}" placeholder="e.g. Rohiṇī / Vṛṣabha" />
        </label>
        <label class="field">Phone Last 4 (optional)
          <input type="text" id="rxPhoneLast4" class="input" inputmode="numeric" maxlength="4" value="${esc(cf.phoneLast4)}" placeholder="e.g. 4821" />
        </label>
        ${isAmend ? `
          <label class="field">Case Status
            <select id="rxCaseStatus" class="input">${statusOptionsHtml(cf.status)}</select>
          </label>
          <label class="field">Amendment Reason
            <input type="text" id="rxAmendReason" class="input" value="${esc(cf.amendReason)}" placeholder="e.g. Follow-up after 48 days japa" />
          </label>
        ` : ''}
      </div>

      <label class="field" style="margin-top:8px">Short Consultation Notes (optional)
        <textarea id="rxGeneralNotes" class="input parihara-textarea" rows="2" placeholder="Overall consultation summary or guidance shown on the cover page...">${esc(rx.generalNotes)}</textarea>
      </label>

      <div class="rx-birth-box">
        <div class="rx-birth-header">
          <div>
            <strong style="color:var(--maroon);font-size:0.88rem">Optional Birth Time &amp; Place</strong>
            <div class="muted" style="font-size:0.77rem">Needed only for Single-Page Horoscope / Ashtakavarga PDF pages.${hasRxBirthDetails(rx) ? ` <strong>Ready:</strong> ${esc(isoToDobReadable(rx.birthDateIso) || rx.birthDateIso)} · ${esc(rx.birthTime)} · ${esc(rx.birthPlace.name)}` : ''}</div>
          </div>
          <button type="button" id="rxLoadHoroscopeBtn" class="btn-outline parihara-sm-btn">Load Active Horoscope</button>
        </div>
        <div class="grid-2">
          <label class="field">Birth Date (optional)
            <input type="text" id="rxBirthDate" class="input" inputmode="text" autocomplete="bday" value="${esc(rx.birthDateDisplay || (rx.birthDateIso ? isoToDobDisplay(rx.birthDateIso) : ''))}" placeholder="e.g. 25/Dec/1980 or 25dec80" />
            <span id="rxBirthDateHint" class="dob-hint ${rx.birthDateError ? 'is-err' : (rx.birthDateIso ? 'is-ok' : '')}">${esc(rx.birthDateError || (rx.birthDateIso ? `Parsed: ${isoToDobReadable(rx.birthDateIso)}` : ''))}</span>
          </label>
          <label class="field">Birth Time (1-min precision)
            <input type="time" id="rxBirthTime" class="input" step="60" value="${esc(rx.birthTime || '06:30')}" />
          </label>
        </div>
        <div class="loc-combobox" style="margin-top:8px">
          <label class="field">Birth Place (search city/town worldwide)
            <input type="text" id="rxPlaceSearch" class="input" autocomplete="off" value="${esc(rx.birthPlace ? rx.birthPlace.name : '')}" placeholder="Search e.g. Bengaluru, Udupi, Tirupati, London..." />
          </label>
          ${rx.birthPlace ? `<div class="muted" style="font-size:0.76rem;margin-top:4px">${esc(rx.birthPlace.name)} (${esc(Number(rx.birthPlace.latitude).toFixed(4))}, ${esc(Number(rx.birthPlace.longitude).toFixed(4))}, UTC${Number(rx.birthPlace.tzOffsetHours) >= 0 ? '+' : ''}${esc(rx.birthPlace.tzOffsetHours)})</div>` : ''}
          <div id="rxPlaceResults" class="loc-suggestions"></div>
        </div>
      </div>

      <div class="parihara-astro-box" style="margin-top:10px">
        <span>${esc(astroSummary)}</span>
        <label class="row" style="gap:8px;margin-top:6px;font-weight:500;cursor:pointer">
          <input type="checkbox" id="rxIncludeAstro" ${rx.includeAstrologer ? 'checked' : ''} />
          Include Astrologer Details in PDF header
        </label>
      </div>
    </div>
  `;
}

export function renderStep3Html({
  state,
  combinedCatalog,
  typeCounts,
  filtered,
  catChips,
  r2LibraryBarHtml,
  r2BasePromptHtml,
  resultsHtml,
  textItemsHtml,
  pdfItemsHtml,
  esc
}) {
  const rx = state.prescription;
  const totalSelected = rx.textItems.length + rx.pdfItems.length;
  const hasBirth = Boolean(rx.birthDateIso && rx.birthTime && rx.birthPlace);
  return `
    <div class="card">
      <div class="row between" style="margin-bottom:8px;flex-wrap:wrap;gap:6px">
        <div>
          <h3 style="margin:0;color:var(--maroon)">Step 3 · Select Remedies &amp; PDFs</h3>
          <div class="muted" style="font-size:0.78rem">Showing ${filtered.length} of ${combinedCatalog.length} catalog entries (all Text &amp; PDF items, no limit)</div>
        </div>
        <div class="row" style="gap:6px">
          <button type="button" id="rxAddCustomBtn" class="btn-outline parihara-sm-btn">+ Custom Remedy</button>
          <button type="button" id="rxBuilderRefreshBtn" class="btn-outline parihara-sm-btn" ${(state.repoLoading || state.r2Library.loading) ? 'disabled' : ''}>${(state.repoLoading || state.r2Library.loading) ? 'Loading…' : 'Refresh'}</button>
        </div>
      </div>

      <div class="rx-type-pills" role="group" aria-label="Filter remedies by type">
        <button type="button" class="rx-type-pill ${state.typeFilter === 'ALL' ? 'is-active' : ''}" data-rx-type="ALL">All (${typeCounts.all})</button>
        <button type="button" class="rx-type-pill ${state.typeFilter === 'text' ? 'is-active' : ''}" data-rx-type="text">Text (${typeCounts.text})</button>
        <button type="button" class="rx-type-pill ${state.typeFilter === 'pdf' ? 'is-active' : ''}" data-rx-type="pdf">PDF (${typeCounts.pdf})</button>
      </div>

      ${r2LibraryBarHtml}
      ${r2BasePromptHtml}

      <input type="search" id="rxSearchInput" class="input" style="margin-top:8px" value="${esc(state.searchQuery)}" placeholder="Search by title, category, or tag (e.g. Shani, Health, Rohini)..." />
      <div class="preset-row" style="margin-top:8px">${catChips}</div>
      <div id="rxSearchResults" class="parihara-results">${resultsHtml}</div>
    </div>

    ${state.zeroRemedyWarning ? `
      <div class="parihara-alert is-warn rx-zero-warn" role="alert">
        <div><strong>No remedies selected yet.</strong> Select at least one Text remedy or PDF above, or proceed if you only want ${hasBirth ? 'Horoscope / Ashtakavarga pages' : 'a blank cover sheet'}.</div>
        <div class="row" style="gap:8px;margin-top:8px;flex-wrap:wrap">
          <button type="button" id="rxProceedZeroBtn" class="btn-outline parihara-sm-btn">Proceed to Export anyway →</button>
          <button type="button" id="rxDismissZeroBtn" class="link-btn">Stay and pick remedies</button>
        </div>
      </div>
    ` : ''}

    <div class="rx-tray-drawer ${state.trayExpanded ? 'is-open' : ''}" id="rxSelectedTray">
      <button type="button" class="rx-tray-header" id="rxTrayToggleBtn" aria-expanded="${state.trayExpanded ? 'true' : 'false'}">
        <span class="row" style="gap:8px;align-items:center">
          <span class="rx-tray-dot ${totalSelected ? 'has-items' : ''}" aria-hidden="true"></span>
          <strong>Selected Tray (${rx.textItems.length} Text · ${rx.pdfItems.length} PDF)</strong>
        </span>
        <span class="rx-tray-caret">${state.trayExpanded ? 'Hide ▾' : 'Edit & Reorder ▴'}</span>
      </button>
      ${state.trayExpanded ? `
        <div class="rx-tray-body">
          ${rx.textItems.length ? `
            <div class="rx-tray-section-title">Text Remedies (${rx.textItems.length})</div>
            ${textItemsHtml}
          ` : ''}
          ${rx.pdfItems.length ? `
            <div class="rx-tray-section-title" style="margin-top:${rx.textItems.length ? '10px' : '0'}">Attached PDFs (${rx.pdfItems.length})</div>
            ${pdfItemsHtml}
          ` : ''}
          ${totalSelected === 0 ? '<p class="muted" style="margin:0">No items selected yet. Tap <strong>Add</strong> on any remedy or PDF above to customize Japa counts, Vidhi, and notes here.</p>' : ''}
        </div>
      ` : ''}
    </div>
  `;
}

export function renderStep4Html({
  state,
  idInfo,
  hasBirth,
  orderSteps,
  statusOptionsHtml,
  exportName,
  isoToDobReadable,
  esc
}) {
  const cf = state.caseForm;
  const rx = state.prescription;
  const yaj = (cf.yajamanaName || rx.prichakaName || '').trim() || 'Unnamed Yajamāna';
  const visitReadable = isoToDobReadable(cf.visitDateIso) || cf.visitDateIso || '';

  return `
    <div class="card">
      <div class="row between" style="gap:8px;margin-bottom:10px;flex-wrap:wrap">
        <h3 style="margin:0;color:var(--maroon)">Step 4 · Review, PDF Options &amp; Export</h3>
        <span class="case-id-chip">${esc(idInfo.previewId)}</span>
      </div>

      <div class="rx-summary-grid">
        <div class="rx-summary-box">
          <div class="row between" style="gap:6px">
            <span class="rx-summary-label">Yajamāna</span>
            <button type="button" class="link-btn" data-rx-jump-step="2">Edit</button>
          </div>
          <strong>${esc(yaj)}</strong>
          <div class="muted" style="font-size:0.78rem">
            ${idInfo.isAmend ? `Amend ${esc(idInfo.baseKey)} → ${esc(idInfo.nextVersionKey)}` : 'New V01 Case'}
            ${visitReadable ? ` · Visit ${esc(visitReadable)}` : ''}
          </div>
        </div>
        <div class="rx-summary-box">
          <div class="row between" style="gap:6px">
            <span class="rx-summary-label">Selected Remedies</span>
            <button type="button" class="link-btn" data-rx-jump-step="3">Edit</button>
          </div>
          <strong>${rx.textItems.length} Text · ${rx.pdfItems.length} PDF</strong>
          <div class="muted" style="font-size:0.78rem">${hasBirth ? `Birth chart linked (${esc(rx.birthPlace.name)})` : 'No birth chart linked'}</div>
        </div>
      </div>

      ${(idInfo.isAmend || state.loadedCase) ? `
        <label class="field" style="margin-top:10px">Case Status
          <select id="rxCaseStatus" class="input">${statusOptionsHtml(cf.status)}</select>
        </label>
      ` : ''}

      <div class="rx-include-box" style="margin-top:12px">
        <label class="rx-include-row ${!hasBirth ? 'is-disabled' : ''}">
          <input type="checkbox" id="rxIncludeHoroscope" ${rx.includeHoroscope && hasBirth ? 'checked' : ''} ${!hasBirth ? 'disabled' : ''} />
          <span>Include Single-Page Horoscope
            <span class="rx-include-sub">${hasBirth ? `Ready: ${esc(isoToDobReadable(rx.birthDateIso) || rx.birthDateIso)} · ${esc(rx.birthTime)} · ${esc(rx.birthPlace.name)}` : 'Add Birth Date, Time, and Place on Step 2 to enable.'}</span>
          </span>
        </label>
        <label class="rx-include-row ${!hasBirth ? 'is-disabled' : ''}">
          <input type="checkbox" id="rxIncludeAshtakavarga" ${rx.includeAshtakavarga && hasBirth ? 'checked' : ''} ${!hasBirth ? 'disabled' : ''} />
          <span>Include Ashtakavarga (SAV &amp; BAV)
            <span class="rx-include-sub">${hasBirth ? 'Dedicated A4 page highlighting SAV bindus and 7-planet BAV table.' : 'Add Birth Date, Time, and Place on Step 2 to enable.'}</span>
          </span>
        </label>
        <label class="rx-include-row">
          <input type="checkbox" id="rxSaveToCaseLog" ${cf.saveOnPdfExport ? 'checked' : ''} />
          <span>Save to Case Log on PDF export
            <span class="rx-include-sub">Decoupled: if Firestore save fails, a warning appears while the PDF still downloads.</span>
          </span>
        </label>
        <div class="rx-order-pills" id="rxPdfOrderStrip">
          <span>PDF Order:</span>
          ${orderSteps.map((label, idx) => `${idx > 0 ? '<span class="rx-order-arrow">→</span>' : ''}<span class="rx-order-pill">${idx + 1}. ${esc(label)}</span>`).join('')}
        </div>
      </div>

      ${state.pdfStatus ? `<div class="parihara-alert ${state.pdfStatusTone === 'error' ? 'is-error' : state.pdfStatusTone === 'ok' ? 'is-ok' : ''}" role="${state.pdfStatusTone === 'error' ? 'alert' : 'status'}" style="margin-bottom:10px">${esc(state.pdfStatus)}</div>` : ''}

      <div class="row between" style="gap:10px;flex-wrap:wrap;align-items:center">
        <div class="muted" style="font-size:0.8rem">Exports as <strong>${esc(exportName)}</strong></div>
        <div class="row" style="gap:8px;flex-wrap:wrap">
          <button type="button" id="rxWhatsAppBtn" class="btn-outline parihara-sm-btn">WhatsApp Preview</button>
          <button type="button" id="rxSaveCaseBtn" class="btn-primary" ${state.caseSaving ? 'disabled' : ''}>${state.caseSaving ? 'Saving…' : (idInfo.isAmend ? 'Save Amendment' : 'Save Case')}</button>
          <button type="button" id="rxGeneratePdfBtn" class="btn-gold" ${state.generatingPdf ? 'disabled' : ''}>${state.generatingPdf ? 'Generating PDF…' : 'Generate Prescription PDF'}</button>
        </div>
      </div>

      ${state.resetPromptVisible ? `
        <div class="rx-reset-prompt">
          <span>Saved/exported! Ready to start a fresh consultation?</span>
          <button type="button" id="rxConfirmResetBtn" class="btn-outline parihara-sm-btn">Reset Draft &amp; Start Fresh</button>
        </div>
      ` : ''}
    </div>
  `;
}

export function renderStickyFooterHtml({ state, idInfo, esc }) {
  if (state.consultStep >= 4) return '';
  const rx = state.prescription;
  const totalSel = rx.textItems.length + rx.pdfItems.length;
  let hint = '';
  let nextLabel = 'Next →';
  if (state.consultStep === 1) {
    hint = state.caseHistory.cases.length ? `${state.caseHistory.cases.length} saved cases` : 'Choose Start or Recall';
    nextLabel = 'Next: Yajamāna →';
  } else if (state.consultStep === 2) {
    hint = (state.caseForm.yajamanaName || rx.prichakaName || '').trim() ? idInfo.previewId : 'Enter Yajamāna Name';
    nextLabel = 'Next: Remedies →';
  } else if (state.consultStep === 3) {
    hint = totalSel > 0 ? `${totalSel} selected (${rx.textItems.length}T · ${rx.pdfItems.length}P)` : '0 selected';
    nextLabel = 'Next: Export →';
  }

  return `
    <div class="rx-sticky-footer no-print" role="region" aria-label="Wizard navigation">
      <button type="button" class="btn-outline rx-footer-btn" id="rxFooterBackBtn" ${state.consultStep <= 1 ? 'disabled' : ''}>← Back</button>
      <span class="rx-footer-hint" title="${esc(hint)}">${esc(hint)}</span>
      <button type="button" class="btn-gold rx-footer-btn" id="rxFooterNextBtn">${esc(nextLabel)}</button>
    </div>
  `;
}

export function renderRepositoryViewHtml({
  state,
  counts,
  drawerFiltered,
  allCats,
  LANGUAGES,
  r2LibraryBarHtml,
  isPdfRemedy,
  getPdfUrl,
  isSafePdfUrl,
  langLabel,
  esc
}) {
  const f = state.drawerForm;
  const catOptions = allCats.map((c) => `<option value="${esc(c)}" ${f.category === c ? 'selected' : ''}>${esc(c)}</option>`).join('');
  const langOptions = LANGUAGES.map((l) => `<option value="${esc(l.code)}" ${f.language === l.code ? 'selected' : ''}>${esc(l.label)}</option>`).join('');
  const activeTab = state.drawerTab === 'bulk' ? 'bulk' : 'single';

  const rows = drawerFiltered.map((item) => {
    const itemIsPdf = isPdfRemedy(item);
    const pdfUrl = itemIsPdf ? getPdfUrl(item) : '';
    return `
      <div class="parihara-manage-row">
        <div class="parihara-manage-meta">
          <strong>${esc(item.title)}</strong>
          <div class="row" style="gap:6px;flex-wrap:wrap;margin-top:4px">
            <span class="badge ${itemIsPdf ? 'pdf-type-badge' : 'badge-ok'}">${itemIsPdf ? 'PDF' : 'Text'}</span>
            <span class="tag-chip">${esc(item.category)}</span>
            <span class="tag-chip">${esc(langLabel(item.language))}</span>
            ${(item.tags || []).slice(0, 4).map((t) => `<span class="tag-chip tag-muted">#${esc(t)}</span>`).join('')}
          </div>
        </div>
        <div class="row" style="gap:6px;flex-wrap:wrap">
          ${itemIsPdf && isSafePdfUrl(pdfUrl) ? `<a class="btn-outline parihara-sm-btn" href="${esc(pdfUrl)}" target="_blank" rel="noopener noreferrer">Open PDF</a>` : ''}
          <button type="button" class="btn-outline parihara-sm-btn" data-rx-edit="${esc(item.id)}">Edit</button>
          <button type="button" class="btn-outline parihara-sm-btn parihara-danger-btn" data-rx-delete="${esc(item.id)}">Delete</button>
        </div>
      </div>
    `;
  }).join('');

  return `
    <div class="card">
      <div class="row between" style="gap:8px;flex-wrap:wrap;align-items:center;margin-bottom:10px">
        <div>
          <h3 style="margin:0;color:var(--maroon)">Repository &amp; Catalog Admin</h3>
          <div class="muted" style="font-size:0.78rem">Firestore Audit: <strong>${counts.all}</strong> total · ${counts.text} Text · ${counts.pdf} PDF</div>
        </div>
        <div class="row" style="gap:6px;flex-wrap:wrap">
          <button type="button" id="rxExportCsvBackupBtn" class="btn-outline parihara-sm-btn">Export CSV Backup</button>
          <button type="button" id="rxRefreshRepo" class="btn-outline parihara-sm-btn" ${state.repoLoading ? 'disabled' : ''}>${state.repoLoading ? 'Loading…' : 'Refresh'}</button>
        </div>
      </div>

      <div class="parihara-mode-toggle" role="tablist" aria-label="Entry Mode">
        <button type="button" role="tab" id="rxTabSingle" class="parihara-mode-tab ${activeTab === 'single' ? 'is-active' : ''}" aria-selected="${activeTab === 'single'}">${state.editingId ? 'Edit Remedy' : 'Add Text / PDF Link'}</button>
        <button type="button" role="tab" id="rxTabBulk" class="parihara-mode-tab ${activeTab === 'bulk' ? 'is-active' : ''}" aria-selected="${activeTab === 'bulk'}">Import CSV (Upsert)</button>
      </div>

      ${activeTab === 'single' ? `
        <div class="parihara-form-box" style="margin-top:10px">
          <div class="grid-2">
            <label class="field">Title
              <input type="text" id="rxFormTitle" class="input" value="${esc(f.title)}" placeholder="e.g. Navagraha Shanti Japa" />
            </label>
            <label class="field">Category
              <select id="rxFormCategory" class="input">${catOptions}</select>
            </label>
            <label class="field">Language
              <select id="rxFormLanguage" class="input">${langOptions}</select>
            </label>
            <label class="field">Type
              <select id="rxFormType" class="input">
                <option value="text" ${f.type === 'text' ? 'selected' : ''}>Text Remedy</option>
                <option value="pdf" ${f.type === 'pdf' ? 'selected' : ''}>PDF Link (Cloudflare R2)</option>
              </select>
            </label>
          </div>
          <label class="field">Searchable Tags (comma-separated)
            <input type="text" id="rxFormTags" class="input" value="${esc(f.tagsInput)}" placeholder="e.g. shani, sade sati, Saturday, sesame" />
          </label>
          ${f.type === 'text' ? `
            <label class="field">Remedy Text Content
              <textarea id="rxFormText" class="input parihara-textarea" rows="4" placeholder="Enter mantra, japa count, procedure, or guidance...">${esc(f.text_content)}</textarea>
            </label>
          ` : `
            <label class="field">HTTPS PDF URL (Cloudflare R2)
              <input type="url" id="rxFormPdfUrl" class="input" value="${esc(f.pdf_url)}" placeholder="https://files.arunodayadarpana.com/parihara/shani-shanti.pdf" />
            </label>
          `}
          ${state.drawerError ? `<div class="parihara-alert is-error">${esc(state.drawerError)}</div>` : ''}
          ${state.drawerSuccess ? `<div class="parihara-alert is-ok">${esc(state.drawerSuccess)}</div>` : ''}
          <div class="row between" style="margin-top:8px">
            <button type="button" id="rxFormReset" class="btn-outline">${state.editingId ? 'Cancel Edit' : 'Clear Form'}</button>
            <button type="button" id="rxFormSave" class="btn-primary" ${state.drawerSaving ? 'disabled' : ''}>${state.drawerSaving ? 'Saving...' : (state.editingId ? 'Update Parihara' : 'Add Parihara')}</button>
          </div>
        </div>
      ` : `
        <div class="parihara-bulk-panel" id="rxBulkPanel" style="margin-top:10px">
          <div class="parihara-bulk-title">Upsert-Only CSV Import</div>
          <p class="parihara-bulk-desc">Upload a UTF-8 CSV with columns: <strong>id, title, category, language, type, tags, content</strong>. Preview, map categories, and check scripts before importing.</p>
          ${state.drawerSuccess ? `<div class="csv-alert-dark">${esc(state.drawerSuccess)}</div>` : ''}
          ${state.drawerError ? `<div class="csv-alert-dark is-error">${esc(state.drawerError)}</div>` : ''}
          <input type="file" id="rxCsvFileInput" accept=".csv,text/csv,text/plain" class="parihara-csv-file-hidden" />
          <div class="parihara-bulk-actions">
            <button type="button" id="rxCsvImportBtn" class="parihara-csv-btn">Import CSV</button>
            <button type="button" id="rxCsvTemplateBtn" class="parihara-csv-template-link">Download Template</button>
          </div>
        </div>
      `}

      ${r2LibraryBarHtml}
    </div>

    <div class="card" style="margin-top:12px">
      <div class="row between" style="margin-bottom:8px;flex-wrap:wrap;gap:6px">
        <strong>Catalog Audit (${drawerFiltered.length} of ${counts.all})</strong>
        <div class="rx-type-pills" role="group" aria-label="Filter catalog by type">
          <button type="button" class="rx-type-pill ${state.drawerTypeFilter === 'ALL' ? 'is-active' : ''}" data-rx-drawer-type="ALL">All (${counts.all})</button>
          <button type="button" class="rx-type-pill ${state.drawerTypeFilter === 'text' ? 'is-active' : ''}" data-rx-drawer-type="text">Text (${counts.text})</button>
          <button type="button" class="rx-type-pill ${state.drawerTypeFilter === 'pdf' ? 'is-active' : ''}" data-rx-drawer-type="pdf">PDF (${counts.pdf})</button>
        </div>
      </div>
      <input type="search" id="rxRepoSearchInput" class="input" style="margin-bottom:8px" value="${esc(state.repoSearchQuery || '')}" placeholder="Filter catalog audit by title, category, or tag..." />
      <div class="parihara-manage-list">
        ${state.repoLoading
          ? '<p class="muted">Loading repository...</p>'
          : state.repoError
            ? `<div class="parihara-alert is-error" role="alert"><strong>Failed to load repository:</strong> ${esc(state.repoError)}<div style="margin-top:6px"><button type="button" id="rxDrawerRetryBtn" class="btn-outline parihara-sm-btn">Retry</button></div></div>`
            : (rows || '<p class="muted">No matching Parihara entries for this filter.</p>')}
      </div>
    </div>
  `;
}
