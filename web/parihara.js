/**
 * Arunodaya Darpana — Parihara Repository & Prichaka Prescription Module
 * Live Firebase Auth (Google Sign-In) + Firestore + Unified A4 PDF Merge (pdf-lib)
 *
 * Connected to live project: arunodayadarpana
 * Hidden inner-circle gate: unlocks ONLY when signed-in user's exact lowercase
 * email exists as a document ID in Firestore collection `authorized_practitioners`.
 */

const FIREBASE_CDN = 'https://www.gstatic.com/firebasejs/11.0.2';
const PDF_LIB_CDN = 'https://cdn.jsdelivr.net/npm/pdf-lib@1.17.1/+esm';

import {
  BATCH_LIMIT,
  loadPapaParse,
  parseCsvWithPapa,
  validateAndBuildPreview,
  buildFirestorePayload,
  resolveFinalCategory,
  generateTemplateCsv
} from './parihara-csv.js';
import {
  convertPariharaText,
  detectSourceScript,
  normalizeScriptCode,
  scriptShortLabel
} from './script-converter.js';
import {
  buildYajamanaSlug,
  formatBaseCaseKey,
  formatDisplayId,
  isoToYm,
  sanitizePart1Override,
  sanitizePhoneLast4
} from './case-id.js';
import {
  parseFlexibleDate,
  isoToDobDisplay,
  isoToDobReadable,
  todayLocalIso
} from './date-parser.js';
import {
  CASE_STATUSES,
  caseStatusLabel,
  saveCaseRevision,
  fetchCasesPage,
  fetchCaseRevisions,
  updateCaseStatus,
  filterCasesLocally,
  buildWhatsAppCaseSummary
} from './parihara-cases.js';
import {
  renderTopSwitchHtml,
  renderProgressShellHtml,
  renderStep1Html,
  renderStep2Html,
  renderStep3Html,
  renderStep4Html,
  renderStickyFooterHtml,
  renderRepositoryViewHtml
} from './parihara-wizard-ui.js';

const firebaseConfig = {
  apiKey: "AIzaSyBzblW3NqaskodiGma_8SmGvHIJ28XpYoA",
  authDomain: "arunodayadarpana.firebaseapp.com",
  projectId: "arunodayadarpana",
  storageBucket: "arunodayadarpana.firebasestorage.app",
  messagingSenderId: "638445287455",
  appId: "1:638445287455:web:44eee2a42b3afd76dcbd2a",
  measurementId: "G-NJZ9HVJG0P"
};

const CATEGORIES = [
  'Graha Shanti',
  'Dosha Nivarana',
  'Nakshatra',
  'Health',
  'Vivaha',
  'General'
];

const LANGUAGES = [
  { code: 'en', label: 'English' },
  { code: 'kn', label: 'ಕನ್ನಡ (Kannada)' },
  { code: 'hi', label: 'हिन्दी (Hindi)' },
  { code: 'te', label: 'తెలుగు (Telugu)' },
  { code: 'ta', label: 'தமிழ் (Tamil)' },
  { code: 'sa', label: 'संस्कृतम् (Sanskrit)' }
];

const ASTRO_PROFILE_KEY = 'arunodaya_astrologer_profile';
const R2_BASE_URL_KEY = 'arunodaya_r2_base_url';
const R2_WORKER_URL_KEY = 'arunodaya_r2_worker_url';
const CONSULT_DRAFT_KEY = 'arunodaya_parihara_consult_draft_v1';
const PRACTITIONER_COL = 'authorized_practitioners';
const REPOSITORY_COL = 'parihara_repository';

const RESTRICTED_MSG = 'Practitioner access is restricted';

function readStoredR2BaseUrl() {
  try {
    return String(localStorage.getItem(R2_BASE_URL_KEY) || '').trim().replace(/\/+$/, '');
  } catch {
    return '';
  }
}

function saveStoredR2BaseUrl(raw) {
  const cleaned = String(raw || '').trim().replace(/\/+$/, '');
  try {
    if (cleaned) localStorage.setItem(R2_BASE_URL_KEY, cleaned);
    else localStorage.removeItem(R2_BASE_URL_KEY);
  } catch { /* ignore storage restrictions */ }
  return cleaned;
}

function normalizeR2WorkerUrl(raw) {
  let cleaned = String(raw || '').trim().replace(/\/+$/, '');
  if (/\/pdfs$/i.test(cleaned)) {
    cleaned = cleaned.replace(/\/pdfs$/i, '').replace(/\/+$/, '');
  }
  return cleaned;
}

function readStoredR2WorkerUrl() {
  try {
    return normalizeR2WorkerUrl(localStorage.getItem(R2_WORKER_URL_KEY) || '');
  } catch {
    return '';
  }
}

function saveStoredR2WorkerUrl(raw) {
  const cleaned = normalizeR2WorkerUrl(raw);
  try {
    if (cleaned) localStorage.setItem(R2_WORKER_URL_KEY, cleaned);
    else localStorage.removeItem(R2_WORKER_URL_KEY);
  } catch { /* ignore storage restrictions */ }
  return cleaned;
}

const state = {
  firebaseReady: false,
  firebaseInitPromise: null,
  fb: null, // { app, auth, db, authMod, fsMod }
  authorized: false,
  isAdmin: false,
  authBusy: false,
  authMessage: '',
  authMessageTone: 'muted', // 'muted' | 'ok' | 'error'
  userEmail: '',
  userUid: '',
  userName: '',
  workspaceTab: 'consult', // 'consult' | 'history' | 'repository'
  consultStep: 1, // 1..4
  consultMaxStep: 1,
  consultMode: 'new', // 'new' | 'amend'
  trayExpanded: false,
  zeroRemedyWarning: false,
  step2Error: '',
  resetPromptVisible: false,
  repoSearchQuery: '',
  repoLoading: false,
  repoLoadedOnce: false,
  repoError: '',
  repoRawCount: 0,
  r2BaseUrl: readStoredR2BaseUrl(),
  r2Library: {
    workerUrl: readStoredR2WorkerUrl(),
    panelOpen: false,
    loading: false,
    loadedOnce: false,
    error: '',
    items: []
  },
  repository: [],
  searchQuery: '',
  categoryFilter: 'ALL',
  typeFilter: 'ALL', // 'ALL' | 'text' | 'pdf'
  drawerTypeFilter: 'ALL', // 'ALL' | 'text' | 'pdf'
  loadedCase: null, // header object when amending an existing case
  caseSaving: false,
  caseForm: {
    yajamanaName: '',
    prucchakaName: '',
    slugOverride: '',
    dobDisplay: '',
    dobIso: '',
    dobError: '',
    phoneLast4: '',
    visitDateDisplay: isoToDobDisplay(todayLocalIso()),
    visitDateIso: todayLocalIso(),
    visitDateError: '',
    status: 'active',
    amendReason: '',
    parentCaseId: '',
    saveOnPdfExport: true
  },
  caseHistory: {
    loadedOnce: false,
    loading: false,
    loadingMore: false,
    error: '',
    cases: [],
    nextCursor: null,
    hasMore: false,
    searchQuery: '',
    statusFilter: 'ALL',
    revModalOpen: false,
    revModalCase: null,
    revLoading: false,
    revError: '',
    revisions: [],
    revLangOverride: ''
  },
  waModalOpen: false,
  waPreviewText: '',
  prescription: {
    prichakaName: '',
    nakshatraRashi: '',
    consultationDate: todayLocalIso(),
    includeAstrologer: true,
    generalNotes: '',
    textItems: [], // { uid, sourceId, title, category, language, text_content, repetitions, durationDays, notes }
    pdfItems: [],  // { uid, sourceId, title, category, language, pdf_url }
    // Optional birth details link for One-Page Horoscope & Ashtakavarga
    birthDateIso: '',
    birthDateDisplay: '',
    birthDateError: '',
    birthTime: '06:30',
    birthPlace: null, // { name, latitude, longitude, tzOffsetHours, tzLabel }
    fatherName: '',
    motherName: '',
    gotra: '',
    genderId: 'UNSPECIFIED',
    useParchment: true,
    includeHoroscope: false,
    includeAshtakavarga: false
  },
  drawerOpen: false,
  drawerTab: 'single', // 'single' | 'bulk'
  editingId: null,
  drawerForm: {
    title: '',
    category: 'Graha Shanti',
    tagsInput: '',
    language: 'en',
    type: 'text',
    text_content: '',
    pdf_url: ''
  },
  drawerSaving: false,
  drawerError: '',
  drawerSuccess: '',
  generatingPdf: false,
  pdfStatus: '',
  pdfStatusTone: 'muted',
  csvImport: {
    stripOpen: true,
    open: false,
    fileName: '',
    loading: false,
    error: '',
    parseErrors: [],
    preview: null,
    categoryMap: {},
    mergeExisting: true,
    showAllRows: false,
    importing: false,
    progressText: ''
  }
};

let uidCounter = 1;
function nextUid() {
  uidCounter += 1;
  return `rx_${Date.now()}_${uidCounter}`;
}

function esc(val) {
  return String(val == null ? '' : val)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function parseTags(raw) {
  if (Array.isArray(raw)) {
    return Array.from(new Set(raw.map((t) => String(t || '').trim()).filter(Boolean)));
  }
  return Array.from(
    new Set(
      String(raw || '')
        .split(',')
        .map((t) => t.trim())
        .filter(Boolean)
    )
  );
}

function isPrivateOrLoopbackHost(hostname) {
  const h = String(hostname || '').toLowerCase().trim();
  if (!h) return true;
  if (h === 'localhost' || h.endsWith('.localhost') || h.endsWith('.local') || h === '::1' || h === '[::1]') {
    return true;
  }
  // IPv4 literal check
  const ipv4 = h.match(/^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$/);
  if (ipv4) {
    const a = Number(ipv4[1]);
    const b = Number(ipv4[2]);
    if (a === 0 || a === 10 || a === 127) return true;
    if (a === 169 && b === 254) return true;
    if (a === 172 && b >= 16 && b <= 31) return true;
    if (a === 192 && b === 168) return true;
    if (a >= 224) return true;
  }
  // IPv6 private/link-local check
  const unbracketed = h.replace(/^\[|\]$/g, '');
  if (unbracketed.includes(':')) {
    if (
      unbracketed.startsWith('fc') ||
      unbracketed.startsWith('fd') ||
      unbracketed.startsWith('fe80') ||
      unbracketed.startsWith('::ffff:127.') ||
      unbracketed.startsWith('::ffff:10.') ||
      unbracketed.startsWith('::ffff:192.168.') ||
      unbracketed.startsWith('::ffff:169.254.')
    ) {
      return true;
    }
  }
  return false;
}

const PDF_URL_EXT_RE = /^https?:\/\/.+\.pdf([?#].*)?$/i;
const R2_URL_RE = /^https?:\/\/[^/]*\.(?:r2\.dev|r2\.cloudflarestorage\.com)\/.+/i;
const HTTP_URL_RE = /^https?:\/\//i;
const PDF_TYPE_SET = new Set([
  'pdf',
  'pdf link',
  'pdf link (r2)',
  'pdf link (cloudflare r2)',
  'pdf_link',
  'r2',
  'r2 pdf',
  'r2_pdf',
  'cloudflare r2',
  'document',
  'application/pdf'
]);
const PDF_FIELD_ALIASES = [
  'pdfUrl',
  'pdf_url',
  'fileUrl',
  'file_url',
  'url',
  'pdfLink',
  'pdf_link',
  'link',
  'href',
  'r2Url',
  'r2_url',
  'downloadUrl',
  'download_url',
  'storageUrl',
  'storage_url',
  'r2Key',
  'r2_key',
  'objectKey',
  'object_key',
  'storagePath',
  'storage_path',
  'filePath',
  'file_path',
  'fileName',
  'filename',
  'key',
  'path',
  'content',
  'text_content'
];

function isPdfTypeValue(rawType) {
  const s = String(rawType ?? '').trim().toLowerCase().replace(/\s+/g, ' ');
  if (!s) return false;
  if (PDF_TYPE_SET.has(s)) return true;
  return /\bpdf\b/.test(s);
}

function isPdfUrlLike(raw) {
  const s = String(raw ?? '').trim();
  if (!s) return false;
  return PDF_URL_EXT_RE.test(s) || R2_URL_RE.test(s);
}

function isBarePdfKey(raw) {
  const s = String(raw ?? '').trim();
  if (!s || /\s/.test(s)) return false;
  if (/^[a-zA-Z][a-zA-Z0-9+.-]*:/.test(s)) return false; // reject schemes (http:, javascript:, data:, etc.)
  if (s.includes('..') || s.includes('\\')) return false;
  return /\.pdf([?#].*)?$/i.test(s);
}

function resolveR2BaseUrl(explicitBase = '', items = []) {
  const candidate = String(explicitBase || '').trim().replace(/\/+$/, '');
  if (candidate && isSafePdfUrl(candidate)) return candidate;
  for (const it of (Array.isArray(items) ? items : [])) {
    const rawUrl = String((it && (it.pdf_url || it.pdfUrl)) || '').trim();
    if (R2_URL_RE.test(rawUrl) && isSafePdfUrl(rawUrl)) {
      try {
        return new URL(rawUrl).origin;
      } catch { /* ignore */ }
    }
  }
  return '';
}

function joinR2Key(baseUrl, rawKey) {
  const cleanBase = String(baseUrl || '').trim().replace(/\/+$/, '');
  const cleanKey = String(rawKey || '').trim().replace(/^\/+/, '');
  if (!cleanBase || !cleanKey || !isSafePdfUrl(cleanBase)) return '';
  if (cleanKey.includes('..') || cleanKey.includes('\\')) return '';
  return `${cleanBase}/${cleanKey}`;
}

function getRawPdfKey(r) {
  if (!r || typeof r !== 'object') return '';
  const rawStored = String(r.rawPdfKey ?? '').trim();
  if (rawStored && isBarePdfKey(rawStored)) return rawStored;
  for (const k of PDF_FIELD_ALIASES) {
    const s = String(r[k] ?? '').trim();
    if (s && isBarePdfKey(s)) return s;
  }
  return '';
}

function getPdfUrl(r, r2BaseUrl = '') {
  if (!r || typeof r !== 'object') return '';
  const typeIsPdf = isPdfTypeValue(r.type)
    || r.isPdf === true
    || String(r.mimeType ?? r.contentType ?? '').trim().toLowerCase() === 'application/pdf';
  const effectiveBase = r2BaseUrl || (typeof state !== 'undefined' && state ? state.r2BaseUrl : '');

  for (const k of PDF_FIELD_ALIASES) {
    const s = String(r[k] ?? '').trim();
    if (!s) continue;
    if (isPdfUrlLike(s) || (typeIsPdf && HTTP_URL_RE.test(s))) {
      return s;
    }
  }
  const bareKey = getRawPdfKey(r);
  if (bareKey && effectiveBase) {
    return joinR2Key(effectiveBase, bareKey);
  }
  return '';
}

function isPdfRemedy(r) {
  if (!r || typeof r !== 'object') return false;
  if (isPdfTypeValue(r.type)) return true;
  if (r.isPdf === true) return true;
  if (String(r.mimeType ?? r.contentType ?? '').trim().toLowerCase() === 'application/pdf') return true;
  if (isPdfUrlLike(getPdfUrl(r))) return true;
  if (getRawPdfKey(r)) return true;
  return false;
}

function countRemedyTypes(items) {
  const arr = Array.isArray(items) ? items : [];
  let pdf = 0;
  let text = 0;
  for (const item of arr) {
    if (isPdfRemedy(item)) pdf += 1;
    else text += 1;
  }
  return { all: arr.length, text, pdf };
}

function isSafePdfUrl(raw) {
  const s = String(raw || '').trim();
  if (!s) return false;
  let parsed;
  try {
    parsed = new URL(s);
  } catch {
    return false;
  }
  if (parsed.protocol !== 'https:') return false;
  if (parsed.username || parsed.password) return false;
  if (isPrivateOrLoopbackHost(parsed.hostname)) return false;
  return true;
}

function sanitizeFilename(rawName) {
  const cleaned = String(rawName || '')
    .trim()
    .replace(/[\\/:*?"<>|\u0000-\u001F]+/g, ' ')
    .replace(/\s+/g, '_')
    .replace(/^_+|_+$/g, '')
    .slice(0, 60);
  return cleaned ? `Parihara_${cleaned}.pdf` : 'Parihara_Prescription.pdf';
}

function filterRepository(items, queryText, categoryFilter, typeFilter = 'ALL') {
  const q = String(queryText || '').trim().toLowerCase();
  const cat = String(categoryFilter || 'ALL');
  const tf = String(typeFilter || 'ALL').toLowerCase();
  return (Array.isArray(items) ? items : []).filter((item) => {
    const itemIsPdf = isPdfRemedy(item);
    if (tf === 'pdf' && !itemIsPdf) return false;
    if (tf === 'text' && itemIsPdf) return false;
    if (cat !== 'ALL' && item.category !== cat) return false;
    if (!q) return true;
    const title = String(item.title || '').toLowerCase();
    const category = String(item.category || '').toLowerCase();
    const lang = String(item.language || '').toLowerCase();
    const tags = Array.isArray(item.tags) ? item.tags.join(' ').toLowerCase() : '';
    return title.includes(q) || category.includes(q) || tags.includes(q) || lang.includes(q);
  });
}

function readAstroProfile() {
  if (window.ArunodayaAppBridge && typeof window.ArunodayaAppBridge.getAstroProfile === 'function') {
    return window.ArunodayaAppBridge.getAstroProfile();
  }
  try {
    const raw = localStorage.getItem(ASTRO_PROFILE_KEY);
    if (raw) {
      const p = JSON.parse(raw);
      return {
        name: String(p.name || '').trim(),
        title: String(p.title || '').trim(),
        phone: String(p.phone || '').trim(),
        city: String(p.city || '').trim()
      };
    }
  } catch { /* ignore */ }
  return { name: '', title: '', phone: '', city: '' };
}

function langLabel(code) {
  const found = LANGUAGES.find((l) => l.code === code);
  return found ? found.label.split(' ')[0] : String(code || 'en').toUpperCase();
}

function getActiveAppLang() {
  return (window.ArunodayaAppBridge && typeof window.ArunodayaAppBridge.getLang === 'function')
    ? window.ArunodayaAppBridge.getLang()
    : 'en';
}

function getPrescribedDisplayText(item, appLang) {
  if (!item) return '';
  if (item.customContent !== null && item.customContent !== undefined) {
    return item.customContent;
  }
  const raw = item.sourceContent !== undefined ? item.sourceContent : (item.text_content || '');
  const srcScript = item.sourceScript || item.language || detectSourceScript(raw) || 'en';
  return convertPariharaText(raw, srcScript, appLang);
}

function getConversionBadgeText(sourceContent, sourceScript, appLang) {
  const detected = detectSourceScript(sourceContent);
  const srcNorm = detected || normalizeScriptCode(sourceScript);
  const tgtNorm = normalizeScriptCode(appLang) || 'iso15919';
  if (!srcNorm || srcNorm === 'iso15919' || srcNorm === tgtNorm) return '';
  return `${scriptShortLabel(srcNorm)} → ${scriptShortLabel(tgtNorm)}`;
}

function getCombinedCatalog() {
  const fsItems = Array.isArray(state.repository) ? state.repository : [];
  const r2Items = (state.r2Library && Array.isArray(state.r2Library.items)) ? state.r2Library.items : [];
  if (!r2Items.length) return fsItems;
  const seenUrls = new Set();
  for (const it of fsItems) {
    if (isPdfRemedy(it)) {
      const u = getPdfUrl(it).toLowerCase();
      if (u) seenUrls.add(u);
    }
  }
  const merged = [...fsItems];
  for (const r2 of r2Items) {
    const u = getPdfUrl(r2).toLowerCase();
    if (u && seenUrls.has(u)) continue;
    merged.push(r2);
  }
  return merged;
}

function getAllCategories() {
  const set = new Set(CATEGORIES);
  for (const item of getCombinedCatalog()) {
    const c = String(item && item.category ? item.category : '').trim();
    if (c) set.add(c);
  }
  return Array.from(set);
}

let csvToastTimer = null;
function showCsvToast(message) {
  if (typeof document === 'undefined' || !document.body) return;
  let el = document.getElementById('rxCsvToast');
  if (!el) {
    el = document.createElement('div');
    el.id = 'rxCsvToast';
    el.className = 'csv-toast no-print';
    el.setAttribute('role', 'status');
    el.setAttribute('aria-live', 'polite');
    document.body.appendChild(el);
  }
  el.textContent = String(message || '');
  clearTimeout(csvToastTimer);
  csvToastTimer = setTimeout(() => {
    if (el && el.parentNode) el.parentNode.removeChild(el);
  }, 3800);
}

function downloadCsvTemplate() {
  const csvContent = generateTemplateCsv();
  const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = 'parihara_import_template.csv';
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

function escapeCsvCell(val) {
  const s = String(val === null || val === undefined ? '' : val);
  if (/[",\r\n]/.test(s)) {
    return `"${s.replace(/"/g, '""')}"`;
  }
  return s;
}

function exportRepositoryCsvBackup() {
  const items = Array.isArray(state.repository) ? state.repository : [];
  if (!items.length) {
    state.drawerError = 'No Firestore repository documents loaded to export.';
    rerenderIfActive();
    return;
  }
  const headers = ['id', 'title', 'category', 'language', 'type', 'tags', 'content'];
  const lines = [headers.join(',')];
  for (const item of items) {
    const itemIsPdf = isPdfRemedy(item);
    const content = itemIsPdf
      ? (item.pdf_url || item.rawPdfKey || '')
      : (item.text_content || '');
    const tagsStr = Array.isArray(item.tags) ? item.tags.join('; ') : '';
    const row = [
      item.id || '',
      item.title || '',
      item.category || 'General',
      item.language || 'en',
      itemIsPdf ? 'pdf' : 'text',
      tagsStr,
      content
    ].map(escapeCsvCell);
    lines.push(row.join(','));
  }
  const bom = '\uFEFF';
  const blob = new Blob([bom + lines.join('\r\n')], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const stamp = todayLocalIso().replace(/-/g, '');
  const a = document.createElement('a');
  a.href = url;
  a.download = `parihara_repository_backup_${stamp}.csv`;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  setTimeout(() => URL.revokeObjectURL(url), 1000);
  state.drawerError = '';
  state.drawerSuccess = `Exported ${items.length} Firestore repository entr${items.length === 1 ? 'y' : 'ies'} to CSV backup.`;
  showCsvToast(`Exported ${items.length} remedies to CSV backup`);
  rerenderIfActive();
}

function saveConsultDraft() {
  try {
    const payload = {
      v: 1,
      savedAt: Date.now(),
      consultStep: state.consultStep,
      consultMaxStep: state.consultMaxStep,
      consultMode: state.consultMode,
      loadedCase: state.loadedCase ? { ...state.loadedCase } : null,
      caseForm: { ...state.caseForm },
      prescription: { ...state.prescription }
    };
    localStorage.setItem(CONSULT_DRAFT_KEY, JSON.stringify(payload));
  } catch { /* ignore storage quota/privacy mode */ }
}

function loadConsultDraft() {
  try {
    const raw = localStorage.getItem(CONSULT_DRAFT_KEY);
    if (!raw) return false;
    const parsed = JSON.parse(raw);
    if (!parsed || typeof parsed !== 'object') return false;
    const step = Number(parsed.consultStep);
    state.consultStep = step >= 1 && step <= 4 ? step : 1;
    const maxStep = Number(parsed.consultMaxStep);
    state.consultMaxStep = maxStep >= state.consultStep && maxStep <= 4 ? maxStep : state.consultStep;
    state.consultMode = parsed.consultMode === 'amend' && parsed.loadedCase && parsed.loadedCase.id ? 'amend' : 'new';
    state.loadedCase = (state.consultMode === 'amend' && parsed.loadedCase) ? { ...parsed.loadedCase } : null;
    if (parsed.caseForm && typeof parsed.caseForm === 'object') {
      state.caseForm = { ...state.caseForm, ...parsed.caseForm };
    }
    if (parsed.prescription && typeof parsed.prescription === 'object') {
      state.prescription = {
        ...state.prescription,
        ...parsed.prescription,
        textItems: Array.isArray(parsed.prescription.textItems) ? parsed.prescription.textItems : [],
        pdfItems: Array.isArray(parsed.prescription.pdfItems) ? parsed.prescription.pdfItems : []
      };
    }
    return true;
  } catch {
    return false;
  }
}

function clearConsultDraft(targetStep = 1) {
  try {
    localStorage.removeItem(CONSULT_DRAFT_KEY);
  } catch { /* ignore */ }
  const todayIso = todayLocalIso();
  state.loadedCase = null;
  state.consultMode = 'new';
  state.consultStep = targetStep;
  state.consultMaxStep = targetStep;
  state.trayExpanded = false;
  state.zeroRemedyWarning = false;
  state.step2Error = '';
  state.resetPromptVisible = false;
  state.pdfStatus = '';
  state.pdfStatusTone = 'muted';
  state.caseForm = {
    yajamanaName: '',
    prucchakaName: '',
    slugOverride: '',
    dobDisplay: '',
    dobIso: '',
    dobError: '',
    phoneLast4: '',
    visitDateDisplay: isoToDobDisplay(todayIso),
    visitDateIso: todayIso,
    visitDateError: '',
    status: 'active',
    amendReason: '',
    parentCaseId: '',
    saveOnPdfExport: true
  };
  state.prescription = {
    prichakaName: '',
    nakshatraRashi: '',
    consultationDate: todayIso,
    includeAstrologer: true,
    generalNotes: '',
    textItems: [],
    pdfItems: [],
    birthDateIso: '',
    birthDateDisplay: '',
    birthDateError: '',
    birthTime: '06:30',
    birthPlace: null,
    fatherName: '',
    motherName: '',
    gotra: '',
    genderId: 'UNSPECIFIED',
    useParchment: true,
    includeHoroscope: false,
    includeAshtakavarga: false
  };
}

function hasActiveConsultDraft() {
  const cf = state.caseForm;
  const rx = state.prescription;
  return Boolean(
    state.loadedCase ||
    (cf.yajamanaName || '').trim() ||
    (cf.dobDisplay || '').trim() ||
    (rx.generalNotes || '').trim() ||
    rx.textItems.length ||
    rx.pdfItems.length
  );
}

function validateStep2() {
  const cf = state.caseForm;
  const yaj = (cf.yajamanaName || state.prescription.prichakaName || '').trim();
  if (cf.dobDisplay && cf.dobDisplay.trim()) {
    const dobRes = parseFlexibleDate(cf.dobDisplay, { rejectFuture: true });
    if (!dobRes.valid) {
      cf.dobError = dobRes.error || 'Invalid DOB — try 25/Dec/1980, 25:dec:80, or 25dec80.';
      state.step2Error = cf.dobError;
      return false;
    }
    cf.dobIso = dobRes.iso;
    cf.dobDisplay = dobRes.slashDisplay;
    cf.dobError = '';
  }
  if (cf.visitDateDisplay && cf.visitDateDisplay.trim()) {
    const vRes = parseFlexibleDate(cf.visitDateDisplay, { rejectFuture: false });
    if (!vRes.valid) {
      cf.visitDateError = vRes.error || 'Invalid Visit Date — try 25/Dec/2026.';
      state.step2Error = cf.visitDateError;
      return false;
    }
    cf.visitDateIso = vRes.iso;
    cf.visitDateDisplay = vRes.slashDisplay;
    cf.visitDateError = '';
    state.prescription.consultationDate = vRes.iso;
  }
  if (cf.saveOnPdfExport && !yaj) {
    state.step2Error = 'Please enter Yajamāna Name to generate a Case ID and save to Case Log (or uncheck "Save to Case Log on PDF export" on Step 4).';
    return false;
  }
  state.step2Error = '';
  return true;
}

function goToConsultStep(targetStep) {
  const n = Math.max(1, Math.min(4, Number(targetStep) || 1));
  if (n === state.consultStep) return;
  const isAmend = state.consultMode === 'amend' && Boolean(state.loadedCase && state.loadedCase.id);
  // Forward validation when moving past Step 2 in new mode
  if (!isAmend && state.consultStep === 2 && n > 2) {
    if (!validateStep2()) {
      rerenderIfActive();
      return;
    }
  }
  // Gentle non-blocking warning when advancing from Step 3 with 0 remedies
  if (!isAmend && state.consultStep === 3 && n === 4) {
    const totalSel = state.prescription.textItems.length + state.prescription.pdfItems.length;
    if (totalSel === 0 && !state.zeroRemedyWarning) {
      state.zeroRemedyWarning = true;
      rerenderIfActive();
      return;
    }
  }
  state.zeroRemedyWarning = false;
  state.step2Error = '';
  state.consultStep = n;
  if (n > state.consultMaxStep) state.consultMaxStep = n;
  saveConsultDraft();
  rerenderIfActive();
}

async function handleCsvFileSelected(file, inputEl) {
  if (!state.authorized || !file) return;
  const csv = state.csvImport;
  csv.open = true;
  csv.stripOpen = true;
  csv.loading = true;
  csv.error = '';
  csv.parseErrors = [];
  csv.preview = null;
  csv.categoryMap = {};
  csv.showAllRows = false;
  csv.importing = false;
  csv.progressText = '';
  csv.fileName = file.name || 'remedies.csv';
  rerenderIfActive();

  try {
    const text = await file.text();
    const Papa = await loadPapaParse();
    const { fields, data, parseErrors } = parseCsvWithPapa(Papa, text);
    csv.parseErrors = parseErrors.slice(0, 5).map((e) => {
      const rowRef = typeof e.row === 'number' ? `Row ${e.row + 2}: ` : '';
      return `${rowRef}${e.message || 'CSV parse error'}`;
    });

    const missingCols = ['title', 'content'].filter((col) => !fields.includes(col));
    if (missingCols.length) {
      csv.error = `Missing required column(s): ${missingCols.join(', ')}. Expected header: id,title,category,language,type,tags,content`;
      return;
    }

    if (!data.length) {
      csv.error = 'No remedy rows were found in this CSV file.';
      return;
    }

    const preview = validateAndBuildPreview(data, getAllCategories(), isSafePdfUrl);
    csv.preview = preview;
    const catMap = {};
    for (const cat of preview.unmappedCategories) {
      catMap[cat] = '__KEEP__';
    }
    csv.categoryMap = catMap;
  } catch (err) {
    csv.error = err && err.message ? err.message : 'Unable to read or parse CSV file.';
  } finally {
    csv.loading = false;
    if (inputEl) inputEl.value = '';
    rerenderIfActive();
  }
}

function getCsvImportTargets() {
  const csv = state.csvImport;
  if (!csv.preview) return { toWrite: [], skippedCount: 0, existingMatches: 0 };
  const existingIds = new Set(state.repository.map((r) => r.id));
  const toWrite = [];
  let skippedCount = 0;
  let existingMatches = 0;
  for (const row of csv.preview.rows) {
    if (!row.isValid) {
      skippedCount += 1;
      continue;
    }
    const isExisting = Boolean(row.id && existingIds.has(row.id));
    if (isExisting) existingMatches += 1;
    if (isExisting && !csv.mergeExisting) {
      skippedCount += 1;
      continue;
    }
    toWrite.push({ row, isExisting });
  }
  return { toWrite, skippedCount, existingMatches };
}

async function commitCsvImport() {
  const csv = state.csvImport;
  if (!state.authorized || csv.importing || !csv.preview) return;
  const { toWrite, skippedCount } = getCsvImportTargets();
  if (!toWrite.length) {
    csv.error = 'No valid remedies are ready to import.';
    rerenderIfActive();
    return;
  }

  csv.importing = true;
  csv.error = '';
  const totalBatches = Math.ceil(toWrite.length / BATCH_LIMIT);
  csv.progressText = `Preparing ${toWrite.length} remedies (${totalBatches} batch${totalBatches > 1 ? 'es' : ''})…`;
  rerenderIfActive();

  let importedCount = 0;
  let failedBatches = 0;
  let lastErrorMsg = '';

  try {
    const fb = await ensureFirebase();
    for (let i = 0; i < toWrite.length; i += BATCH_LIMIT) {
      const chunk = toWrite.slice(i, i + BATCH_LIMIT);
      const batchIdx = Math.floor(i / BATCH_LIMIT) + 1;
      csv.progressText = `Importing batch ${batchIdx} of ${totalBatches} (${importedCount}/${toWrite.length})…`;
      rerenderIfActive();

      try {
        const batch = fb.fsMod.writeBatch(fb.db);
        for (const { row, isExisting } of chunk) {
          const payload = buildFirestorePayload(
            row,
            csv.categoryMap,
            fb.fsMod.serverTimestamp,
            state.userEmail,
            isExisting
          );
          const ref = fb.fsMod.doc(fb.db, REPOSITORY_COL, row.id);
          if (csv.mergeExisting) {
            batch.set(ref, payload, { merge: true });
          } else {
            batch.set(ref, payload);
          }
        }
        await batch.commit();
        importedCount += chunk.length;
      } catch (batchErr) {
        failedBatches += 1;
        lastErrorMsg = batchErr && batchErr.message ? batchErr.message : 'Batch commit failed.';
      }
    }

    await loadRepository();
    if (failedBatches > 0) {
      csv.error = `Imported/Updated ${importedCount} remedies, but ${failedBatches} batch(es) failed: ${lastErrorMsg}`;
      showCsvToast(`Imported/Updated ${importedCount}, Skipped ${skippedCount} (${failedBatches} batch error)`);
    } else {
      csv.open = false;
      csv.preview = null;
      csv.fileName = '';
      csv.parseErrors = [];
      csv.categoryMap = {};
      state.drawerSuccess = `Bulk import complete: ${importedCount} saved, ${skippedCount} skipped.`;
      showCsvToast(`Imported/Updated ${importedCount}, Skipped ${skippedCount}`);
    }
  } catch (err) {
    csv.error = err && err.message ? err.message : 'CSV import failed.';
  } finally {
    csv.importing = false;
    csv.progressText = '';
    rerenderIfActive();
  }
}

function notifyAuthChanged() {
  syncAuthModalUi();
  if (window.ArunodayaAppBridge && typeof window.ArunodayaAppBridge.onPariharaAuthChanged === 'function') {
    window.ArunodayaAppBridge.onPariharaAuthChanged(state.authorized);
  }
}

function rerenderIfActive() {
  const container = document.getElementById('pariharaView');
  if (container && container.classList.contains('active')) {
    renderView(container);
  }
}

async function ensureFirebase() {
  if (state.firebaseReady && state.fb) return state.fb;
  if (state.firebaseInitPromise) return state.firebaseInitPromise;
  state.firebaseInitPromise = (async () => {
    const [appMod, authMod, fsMod] = await Promise.all([
      import(`${FIREBASE_CDN}/firebase-app.js`),
      import(`${FIREBASE_CDN}/firebase-auth.js`),
      import(`${FIREBASE_CDN}/firebase-firestore.js`)
    ]);
    const existing = appMod.getApps ? appMod.getApps() : [];
    const app = existing.length ? existing[0] : appMod.initializeApp(firebaseConfig);
    const auth = authMod.getAuth(app);
    const db = fsMod.getFirestore(app);
    state.fb = { app, auth, db, authMod, fsMod };
    state.firebaseReady = true;

    authMod.onAuthStateChanged(auth, async (user) => {
      if (!user || !user.email) {
        if (state.authorized || state.userEmail) {
          state.authorized = false;
          state.userEmail = '';
          state.userUid = '';
          state.userName = '';
          state.repository = [];
          state.loadedCase = null;
          state.caseHistory.cases = [];
          state.caseHistory.loadedOnce = false;
          notifyAuthChanged();
        } else {
          syncAuthModalUi();
        }
        return;
      }
      // Always verify against Firestore authorized_practitioners on reload/change.
      if (state.authBusy) return;
      await verifyAndUnlockUser(user, false);
    });

    return state.fb;
  })();

  try {
    return await state.firebaseInitPromise;
  } catch (err) {
    state.firebaseInitPromise = null;
    throw err;
  }
}

async function verifyAndUnlockUser(user, showErrorPopup) {
  const fb = await ensureFirebase();
  const normalizedEmail = String(user && user.email ? user.email : '').trim().toLowerCase();
  if (!normalizedEmail) {
    await fb.authMod.signOut(fb.auth).catch(() => {});
    state.authorized = false;
    state.userEmail = '';
    state.userUid = '';
    state.userName = '';
    state.authMessage = RESTRICTED_MSG;
    state.authMessageTone = 'error';
    notifyAuthChanged();
    return false;
  }

  try {
    const ref = fb.fsMod.doc(fb.db, PRACTITIONER_COL, normalizedEmail);
    const snap = await fb.fsMod.getDoc(ref);
    if (snap && snap.exists()) {
      const pData = (typeof snap.data === 'function' ? snap.data() : null) || {};
      state.authorized = true;
      // Read-only admin detection without modifying Firestore rules or schema.
      // Explicitly non-admin docs (isAdmin: false or role !== 'admin') see only Consult | Case Log.
      state.isAdmin = pData.isAdmin === true || String(pData.role || '').toLowerCase() === 'admin' || (!('role' in pData) && !('isAdmin' in pData));
      state.userEmail = normalizedEmail;
      state.userUid = String(user.uid || '').trim();
      state.userName = String(user.displayName || '').trim();
      state.authMessage = showErrorPopup ? 'Practitioner access unlocked.' : '';
      state.authMessageTone = 'ok';
      notifyAuthChanged();
      await loadRepository();
      if (state.r2Library.workerUrl) {
        loadR2PdfLibrary();
      }
      if (!state.caseHistory.loadedOnce && !state.caseHistory.loading) {
        loadCaseHistory(true);
      }
      return true;
    }
    // Document does not exist -> sign out immediately and deny access.
    await fb.authMod.signOut(fb.auth).catch(() => {});
    state.authorized = false;
    state.isAdmin = false;
    state.userEmail = '';
    state.userUid = '';
    state.userName = '';
    state.repository = [];
    state.loadedCase = null;
    state.caseHistory.cases = [];
    state.caseHistory.loadedOnce = false;
    state.authMessage = RESTRICTED_MSG;
    state.authMessageTone = 'error';
    notifyAuthChanged();
    return false;
  } catch (err) {
    // Fail closed on missing permissions or read errors.
    await fb.authMod.signOut(fb.auth).catch(() => {});
    state.authorized = false;
    state.isAdmin = false;
    state.userEmail = '';
    state.userUid = '';
    state.userName = '';
    state.repository = [];
    state.loadedCase = null;
    state.caseHistory.cases = [];
    state.caseHistory.loadedOnce = false;
    state.authMessage = err && err.code === 'permission-denied'
      ? RESTRICTED_MSG
      : `Could not verify access: ${err && err.message ? err.message : 'Network error'}`;
    state.authMessageTone = 'error';
    notifyAuthChanged();
    return false;
  }
}

async function signIn() {
  if (state.authBusy) return;
  state.authBusy = true;
  state.authMessage = 'Opening Google Sign-In...';
  state.authMessageTone = 'muted';
  syncAuthModalUi();

  try {
    const fb = await ensureFirebase();
    const provider = new fb.authMod.GoogleAuthProvider();
    provider.setCustomParameters({ prompt: 'select_account' });
    const cred = await fb.authMod.signInWithPopup(fb.auth, provider);
    state.authMessage = 'Verifying practitioner access...';
    syncAuthModalUi();
    await verifyAndUnlockUser(cred.user, true);
  } catch (err) {
    const code = err && err.code ? err.code : '';
    if (code === 'auth/popup-closed-by-user' || code === 'auth/cancelled-popup-request') {
      state.authMessage = 'Sign-in cancelled.';
      state.authMessageTone = 'muted';
    } else if (code === 'auth/popup-blocked') {
      state.authMessage = 'Please allow pop-ups in your browser to sign in with Google.';
      state.authMessageTone = 'error';
    } else {
      state.authMessage = err && err.message ? err.message : 'Unable to sign in right now.';
      state.authMessageTone = 'error';
    }
  } finally {
    state.authBusy = false;
    syncAuthModalUi();
  }
}

async function signOutUser() {
  if (state.authBusy) return;
  state.authBusy = true;
  syncAuthModalUi();
  try {
    if (state.fb) {
      await state.fb.authMod.signOut(state.fb.auth);
    }
  } catch { /* ignore */ }
  state.authorized = false;
  state.userEmail = '';
  state.userName = '';
  state.repository = [];
  state.drawerOpen = false;
  state.authMessage = 'Signed out.';
  state.authMessageTone = 'muted';
  state.authBusy = false;
  notifyAuthChanged();
}

async function loadRepository() {
  if (!state.authorized) return;
  state.repoLoading = true;
  state.repoError = '';
  rerenderIfActive();
  try {
    const fb = await ensureFirebase();
    const colRef = fb.fsMod.collection(fb.db, REPOSITORY_COL);
    // Query the full collection without .limit(), .where(), or .orderBy('title')
    // (Firestore orderBy silently excludes documents that lack the ordered field).
    const snap = await fb.fsMod.getDocs(colRef);
    const rawDocs = [];
    snap.forEach((docSnap) => {
      rawDocs.push({ id: docSnap.id, data: docSnap.data() || {} });
    });

    const tempUrls = rawDocs.map(({ data }) => ({ pdf_url: getPdfUrl(data, state.r2BaseUrl) }));
    const effectiveBase = resolveR2BaseUrl(state.r2BaseUrl, tempUrls);

    const list = rawDocs.map(({ id, data: d }) => {
      const itemIsPdf = isPdfRemedy(d);
      const rawPdfKey = itemIsPdf ? getRawPdfKey(d) : '';
      const resolvedPdfUrl = itemIsPdf ? getPdfUrl(d, effectiveBase) : '';
      const fallbackTitle = String(
        d.title || d.name || d.label || d.docTitle || d.filename || d.fileName || rawPdfKey || id || 'Untitled Parihara'
      ).trim();
      return {
        id,
        title: fallbackTitle || 'Untitled Parihara',
        category: CATEGORIES.includes(d.category) ? d.category : String(d.category || 'General'),
        tags: parseTags(d.tags),
        language: String(d.language || d.lang || d.sourceScript || 'en'),
        type: itemIsPdf ? 'pdf' : 'text',
        text_content: itemIsPdf ? '' : String(d.text_content ?? d.content ?? ''),
        pdf_url: resolvedPdfUrl,
        rawPdfKey
      };
    });
    list.sort((a, b) => a.title.localeCompare(b.title));
    state.repoRawCount = snap.size;
    state.repoLoadedOnce = true;
    state.repository = list;
  } catch (err) {
    const code = err && err.code ? `[${err.code}] ` : '';
    const msg = err && err.message ? err.message : 'Unable to load Parihara repository.';
    state.repoError = `${code}${msg}`;
    state.repoLoadedOnce = true;
    console.error('[ArunodayaParihara] Failed to load parihara_repository:', err);
  } finally {
    state.repoLoading = false;
    rerenderIfActive();
  }
}

function humanizePdfTitle(key) {
  const file = String(key || '').split('/').pop().split('?')[0].split('#')[0];
  return file.replace(/\.pdf$/i, '').replace(/[_-]+/g, ' ').replace(/\s+/g, ' ').trim() || 'Untitled PDF';
}

function inferPdfCategory(key) {
  const parts = String(key || '').split('/').filter(Boolean);
  if (parts.length < 2) return 'General';
  return parts[0].replace(/[_-]+/g, ' ').replace(/\s+/g, ' ').trim() || 'General';
}

function parseR2WorkerPayload(payload, workerBaseUrl) {
  let list = [];
  let fallbackBase = `${workerBaseUrl}/files`;
  if (Array.isArray(payload)) {
    list = payload;
  } else if (payload && typeof payload === 'object') {
    if (payload.ok === false) {
      throw new Error(String(payload.error || 'Worker returned ok=false'));
    }
    list = Array.isArray(payload.items) ? payload.items
      : Array.isArray(payload.pdfs) ? payload.pdfs
        : Array.isArray(payload.files) ? payload.files : [];
    if (payload.baseUrl) fallbackBase = String(payload.baseUrl).trim().replace(/\/+$/, '');
  }
  const items = [];
  for (const obj of list) {
    if (!obj || typeof obj !== 'object') continue;
    const key = String(obj.key || obj.name || '').trim();
    const explicitUrl = String(obj.url || obj.pdfUrl || obj.pdf_url || obj.downloadUrl || '').trim();
    const pdfUrl = explicitUrl || (key && isBarePdfKey(key) ? joinR2Key(fallbackBase, key) : '');
    if (!pdfUrl && !key) continue;
    items.push({
      id: `r2:${key || pdfUrl}`,
      title: String(obj.title || '').trim() || humanizePdfTitle(key || pdfUrl),
      category: String(obj.category || '').trim() || inferPdfCategory(key),
      tags: parseTags(obj.tags),
      language: String(obj.language || 'en').trim() || 'en',
      type: 'pdf',
      text_content: '',
      pdf_url: pdfUrl,
      rawPdfKey: key,
      source: 'r2',
      size: Number(obj.size || 0),
      uploadedAt: String(obj.uploadedAt || '')
    });
  }
  items.sort((a, b) => a.title.localeCompare(b.title));
  return items;
}

async function loadR2PdfLibrary() {
  const r2 = state.r2Library;
  const baseUrl = normalizeR2WorkerUrl(r2.workerUrl);
  if (!baseUrl) {
    r2.items = [];
    r2.error = '';
    r2.loadedOnce = false;
    rerenderIfActive();
    return;
  }
  if (!isSafePdfUrl(baseUrl)) {
    r2.error = 'R2 Worker URL must be a valid public https:// URL (e.g. https://arunodaya-r2-pdf-library.workers.dev).';
    r2.loadedOnce = true;
    rerenderIfActive();
    return;
  }
  r2.loading = true;
  r2.error = '';
  rerenderIfActive();
  try {
    const resp = await fetch(`${baseUrl}/pdfs`, { mode: 'cors', headers: { Accept: 'application/json' } });
    if (!resp.ok) {
      let detail = '';
      try {
        const errJson = await resp.json();
        detail = errJson && errJson.error ? `: ${errJson.error}` : '';
      } catch { /* ignore non-json error body */ }
      throw new Error(`HTTP ${resp.status}${detail}`);
    }
    const payload = await resp.json();
    r2.items = parseR2WorkerPayload(payload, baseUrl);
    r2.loadedOnce = true;
  } catch (err) {
    const msg = err && err.message ? err.message : 'Unable to fetch R2 PDF list.';
    r2.error = `${msg} (Check Worker URL, PARIHARA_PDFS binding, and CORS.)`;
    r2.loadedOnce = true;
    console.error('[ArunodayaParihara] Failed to load R2 PDF library:', err);
  } finally {
    r2.loading = false;
    rerenderIfActive();
  }
}

async function saveRepositoryEntry() {
  if (!state.authorized || state.drawerSaving) return;
  const f = state.drawerForm;
  const title = String(f.title || '').trim();
  const category = String(f.category || '').trim() || 'General';
  const tags = parseTags(f.tagsInput);
  const language = String(f.language || 'en');
  const type = f.type === 'pdf' ? 'pdf' : 'text';
  const text_content = type === 'text' ? String(f.text_content || '').trim() : '';
  const pdf_url = type === 'pdf' ? String(f.pdf_url || '').trim() : '';

  if (!title) {
    state.drawerError = 'Please enter a title for this Parihara.';
    rerenderIfActive();
    return;
  }
  if (type === 'text' && !text_content) {
    state.drawerError = 'Please enter the remedy text content.';
    rerenderIfActive();
    return;
  }
  if (type === 'pdf' && !isSafePdfUrl(pdf_url)) {
    state.drawerError = 'Please enter a valid public https:// PDF link.';
    rerenderIfActive();
    return;
  }

  state.drawerSaving = true;
  state.drawerError = '';
  state.drawerSuccess = '';
  rerenderIfActive();

  try {
    const fb = await ensureFirebase();
    const payload = {
      title,
      category,
      tags,
      language,
      type,
      text_content,
      pdf_url,
      updatedAt: fb.fsMod.serverTimestamp(),
      updatedBy: state.userEmail
    };
    if (state.editingId) {
      await fb.fsMod.updateDoc(fb.fsMod.doc(fb.db, REPOSITORY_COL, state.editingId), payload);
      state.drawerSuccess = 'Parihara updated.';
    } else {
      payload.createdAt = fb.fsMod.serverTimestamp();
      payload.createdBy = state.userEmail;
      await fb.fsMod.addDoc(fb.fsMod.collection(fb.db, REPOSITORY_COL), payload);
      state.drawerSuccess = 'Parihara added to repository.';
    }
    resetDrawerForm();
    await loadRepository();
  } catch (err) {
    state.drawerError = err && err.message ? err.message : 'Failed to save Parihara.';
  } finally {
    state.drawerSaving = false;
    rerenderIfActive();
  }
}

async function deleteRepositoryEntry(docId) {
  if (!state.authorized || !docId) return;
  const target = state.repository.find((r) => r.id === docId);
  const label = target ? target.title : 'this entry';
  if (!window.confirm(`Delete "${label}" from the Parihara Repository?`)) return;

  state.drawerError = '';
  state.drawerSuccess = '';
  try {
    const fb = await ensureFirebase();
    await fb.fsMod.deleteDoc(fb.fsMod.doc(fb.db, REPOSITORY_COL, docId));
    if (state.editingId === docId) resetDrawerForm();
    state.drawerSuccess = 'Parihara deleted.';
    await loadRepository();
  } catch (err) {
    state.drawerError = err && err.message ? err.message : 'Failed to delete Parihara.';
    rerenderIfActive();
  }
}

function resetDrawerForm() {
  state.editingId = null;
  state.drawerForm = {
    title: '',
    category: 'Graha Shanti',
    tagsInput: '',
    language: 'en',
    type: 'text',
    text_content: '',
    pdf_url: ''
  };
}

function startEditingEntry(item) {
  state.drawerTab = 'single';
  state.editingId = item.id;
  state.drawerError = '';
  state.drawerSuccess = '';
  state.drawerForm = {
    title: item.title || '',
    category: String(item.category || '').trim() || 'General',
    tagsInput: (item.tags || []).join(', '),
    language: item.language || 'en',
    type: item.type === 'pdf' ? 'pdf' : 'text',
    text_content: item.text_content || '',
    pdf_url: item.pdf_url || ''
  };
  rerenderIfActive();
}

function insertRepositoryItem(item) {
  if (!item) return;
  if (isPdfRemedy(item)) {
    const pdfUrl = getPdfUrl(item);
    if (!isSafePdfUrl(pdfUrl)) {
      state.pdfStatus = `Skipped "${item.title}" because its link is not a valid https:// URL.`;
      state.pdfStatusTone = 'error';
      rerenderIfActive();
      return;
    }
    const already = state.prescription.pdfItems.some((p) => p.sourceId === item.id);
    if (!already) {
      state.prescription.pdfItems.push({
        uid: nextUid(),
        sourceId: item.id,
        title: item.title,
        category: item.category,
        language: item.language,
        pdf_url: pdfUrl
      });
    }
    state.pdfStatus = already
      ? `"${item.title}" is already attached.`
      : `Attached PDF: ${item.title}`;
    state.pdfStatusTone = 'ok';
  } else {
    const rawContent = item.text_content || '';
    const srcScript = item.language || detectSourceScript(rawContent) || 'en';
    state.prescription.textItems.push({
      uid: nextUid(),
      sourceId: item.id,
      title: item.title,
      category: item.category,
      language: item.language,
      sourceScript: srcScript,
      sourceContent: rawContent,
      customContent: null,
      text_content: rawContent,
      repetitions: '',
      durationDays: '',
      notes: ''
    });
    state.pdfStatus = `Inserted text remedy: ${item.title}`;
    state.pdfStatusTone = 'ok';
  }
  state.zeroRemedyWarning = false;
  saveConsultDraft();
  rerenderIfActive();
}

function addCustomTextRemedy() {
  const activeLang = getActiveAppLang();
  state.prescription.textItems.push({
    uid: nextUid(),
    sourceId: null,
    title: 'Custom Parihara',
    category: 'General',
    language: activeLang,
    sourceScript: activeLang,
    sourceContent: '',
    customContent: '',
    text_content: '',
    repetitions: '',
    durationDays: '',
    notes: ''
  });
  state.trayExpanded = true;
  state.zeroRemedyWarning = false;
  saveConsultDraft();
  rerenderIfActive();
}

function moveItem(arr, index, delta) {
  const next = index + delta;
  if (index < 0 || next < 0 || index >= arr.length || next >= arr.length) return;
  const tmp = arr[index];
  arr[index] = arr[next];
  arr[next] = tmp;
}

function syncAuthModalUi() {
  const signInBtn = document.getElementById('practitionerSignInBtn');
  const signOutBtn = document.getElementById('practitionerSignOutBtn');
  const emailLabel = document.getElementById('practitionerEmailLabel');
  const msgEl = document.getElementById('practitionerAuthMsg');
  if (!signInBtn || !signOutBtn) return;

  if (state.authorized) {
    signInBtn.classList.add('hidden');
    signOutBtn.classList.remove('hidden');
    signOutBtn.disabled = state.authBusy;
    if (emailLabel) {
      emailLabel.textContent = state.userEmail ? `Signed in: ${state.userEmail}` : 'Practitioner verified';
      emailLabel.classList.remove('hidden');
    }
  } else {
    signInBtn.classList.remove('hidden');
    signInBtn.disabled = state.authBusy;
    signOutBtn.classList.add('hidden');
    if (emailLabel) {
      emailLabel.textContent = '';
      emailLabel.classList.add('hidden');
    }
  }
  if (msgEl) {
    msgEl.textContent = state.authMessage || '';
    msgEl.className = `practitioner-msg ${state.authMessageTone === 'error' ? 'is-error' : state.authMessageTone === 'ok' ? 'is-ok' : ''}`;
    msgEl.classList.toggle('hidden', !state.authMessage);
  }
}

// ---------- Canvas-based Unicode-Safe A4 Prescription Cover Page ----------
function canvasFontStack(bold, sizePx) {
  const weight = bold ? '700' : '400';
  return `${weight} ${sizePx}px 'Plus Jakarta Sans', 'Noto Sans Kannada', 'Noto Sans Devanagari', 'Noto Sans Telugu', 'Noto Sans Tamil', sans-serif`;
}

function canvasSerifStack(bold, sizePx) {
  const weight = bold ? '700' : '600';
  return `${weight} ${sizePx}px 'Playfair Display', 'Noto Serif', 'Noto Serif Kannada', 'Noto Serif Devanagari', 'Noto Serif Telugu', 'Noto Serif Tamil', Georgia, serif`;
}

function wrapCanvasText(ctx, text, maxWidth) {
  const paragraphs = String(text || '').replace(/\r\n/g, '\n').split('\n');
  const lines = [];
  for (const para of paragraphs) {
    const trimmed = para.trimEnd();
    if (!trimmed) {
      lines.push('');
      continue;
    }
    const words = trimmed.split(/\s+/);
    let current = '';
    for (const word of words) {
      const candidate = current ? `${current} ${word}` : word;
      if (ctx.measureText(candidate).width <= maxWidth) {
        current = candidate;
      } else {
        if (current) lines.push(current);
        // Handle unusually long unbroken tokens
        if (ctx.measureText(word).width > maxWidth) {
          let chunk = '';
          for (const ch of word) {
            if (ctx.measureText(chunk + ch).width > maxWidth && chunk) {
              lines.push(chunk);
              chunk = ch;
            } else {
              chunk += ch;
            }
          }
          current = chunk;
        } else {
          current = word;
        }
      }
    }
    if (current) lines.push(current);
  }
  return lines;
}

function createA4Canvas() {
  const canvas = document.createElement('canvas');
  canvas.width = 1240;  // 210mm @ ~150 DPI
  canvas.height = 1754; // 297mm @ ~150 DPI
  return canvas;
}

function drawPageFrame(ctx, w, h, pageNum) {
  // Subtle parchment background
  ctx.fillStyle = '#FFFDF8';
  ctx.fillRect(0, 0, w, h);

  // Outer maroon double border
  ctx.strokeStyle = '#4D1514';
  ctx.lineWidth = 6;
  ctx.strokeRect(42, 42, w - 84, h - 84);

  ctx.strokeStyle = '#C79A3B';
  ctx.lineWidth = 2;
  ctx.strokeRect(54, 54, w - 108, h - 108);

  // Corner diamonds
  const corners = [
    [54, 54],
    [w - 54, 54],
    [54, h - 54],
    [w - 54, h - 54]
  ];
  ctx.fillStyle = '#C79A3B';
  for (const [cx, cy] of corners) {
    ctx.beginPath();
    ctx.moveTo(cx, cy - 8);
    ctx.lineTo(cx + 8, cy);
    ctx.lineTo(cx, cy + 8);
    ctx.lineTo(cx - 8, cy);
    ctx.closePath();
    ctx.fill();
  }

  // Footer
  ctx.strokeStyle = '#DECBB5';
  ctx.lineWidth = 1.5;
  ctx.beginPath();
  ctx.moveTo(86, h - 108);
  ctx.lineTo(w - 86, h - 108);
  ctx.stroke();

  ctx.fillStyle = '#62534A';
  ctx.font = canvasFontStack(false, 19);
  ctx.textAlign = 'left';
  const footLeft = state._pdfCaseDisplayId
    ? `Arunodaya Darpana · Case ${state._pdfCaseDisplayId}`
    : 'Arunodaya Darpana · Parihara Prescription';
  ctx.fillText(footLeft, 86, h - 76);
  ctx.textAlign = 'right';
  ctx.fillText(`Page ${pageNum}`, w - 86, h - 76);
  ctx.textAlign = 'left';
}

function drawCoverHeader(ctx, w, astro, rx, includeAstro) {
  let y = 104;
  ctx.textAlign = 'center';
  ctx.fillStyle = '#8B2320';
  ctx.font = canvasSerifStack(true, 26);
  ctx.fillText('॥ ಶ್ರೀ ॥  ARUNODAYA DARPANA  ॥ श्री ॥', w / 2, y);

  y += 42;
  ctx.fillStyle = '#4D1514';
  ctx.font = canvasSerifStack(true, 38);
  ctx.fillText('Parihara Prescription Patrika', w / 2, y);

  if (includeAstro && astro && (astro.name || astro.title || astro.phone || astro.city)) {
    y += 32;
    const headline = [astro.name, astro.title].filter(Boolean).join(', ');
    if (headline) {
      ctx.fillStyle = '#201A17';
      ctx.font = canvasFontStack(true, 23);
      ctx.fillText(headline, w / 2, y);
      y += 28;
    }
    const contact = [astro.phone, astro.city].filter(Boolean).join('  ·  ');
    if (contact) {
      ctx.fillStyle = '#62534A';
      ctx.font = canvasFontStack(false, 20);
      ctx.fillText(contact, w / 2, y);
      y += 22;
    }
  } else {
    y += 16;
  }

  // Divider
  ctx.strokeStyle = '#C79A3B';
  ctx.lineWidth = 2.5;
  ctx.beginPath();
  ctx.moveTo(86, y);
  ctx.lineTo(w - 86, y);
  ctx.stroke();
  y += 22;

  // Prichaka Details box
  const boxX = 86;
  const boxW = w - 172;
  const boxH = 114;
  ctx.fillStyle = '#FAF3E6';
  ctx.strokeStyle = '#DECBB5';
  ctx.lineWidth = 1.8;
  ctx.fillRect(boxX, y, boxW, boxH);
  ctx.strokeRect(boxX, y, boxW, boxH);

  ctx.textAlign = 'left';
  ctx.fillStyle = '#4D1514';
  ctx.font = canvasFontStack(true, 19);
  ctx.fillText('YAJAMANA (CONSULTANT)', boxX + 22, y + 30);

  ctx.fillStyle = '#201A17';
  ctx.font = canvasFontStack(true, 26);
  const yajName = (rx.prichakaName || state.caseForm.yajamanaName || '').trim();
  ctx.fillText(yajName || '—', boxX + 22, y + 63);

  ctx.fillStyle = '#62534A';
  ctx.font = canvasFontStack(false, 19);
  const nakStr = rx.nakshatraRashi.trim() ? `Janma Nakshatra / Rashi: ${rx.nakshatraRashi.trim()}` : 'Janma Nakshatra / Rashi: —';
  ctx.fillText(nakStr, boxX + 22, y + 96);

  ctx.textAlign = 'right';
  ctx.fillStyle = '#4D1514';
  ctx.font = canvasFontStack(true, 18);
  ctx.fillText(state._pdfCaseDisplayId ? 'CASE ID & VISIT DATE' : 'VISIT DATE', boxX + boxW - 22, y + 29);
  ctx.fillStyle = '#201A17';
  ctx.font = canvasFontStack(true, 22);
  ctx.fillText(isoToDobDisplay(rx.consultationDate || todayLocalIso()), boxX + boxW - 22, y + 60);
  if (state._pdfCaseDisplayId) {
    ctx.fillStyle = '#8B2320';
    ctx.font = canvasFontStack(true, 18);
    ctx.fillText(state._pdfCaseDisplayId, boxX + boxW - 22, y + 94);
  }

  ctx.textAlign = 'left';
  return y + boxH + 34;
}

async function renderCoverPagesAsPngBytes() {
  if (document.fonts && document.fonts.ready) {
    try { await document.fonts.ready; } catch { /* ignore */ }
  }
  const rx = state.prescription;
  const astro = readAstroProfile();
  const includeAstro = Boolean(rx.includeAstrologer);
  const canvases = [];
  const marginX = 86;
  const bottomLimit = 1754 - 134;
  const contentW = 1240 - marginX * 2;

  let canvas = createA4Canvas();
  let ctx = canvas.getContext('2d');
  drawPageFrame(ctx, canvas.width, canvas.height, 1);
  let y = drawCoverHeader(ctx, canvas.width, astro, rx, includeAstro);

  const startNewPage = () => {
    canvases.push(canvas);
    canvas = createA4Canvas();
    ctx = canvas.getContext('2d');
    drawPageFrame(ctx, canvas.width, canvas.height, canvases.length + 1);
    y = 104;
    ctx.fillStyle = '#4D1514';
    ctx.font = canvasSerifStack(true, 28);
    ctx.fillText(`Parihara Prescription (Continued) — ${rx.prichakaName.trim() || ''}`, marginX, y);
    y += 18;
    ctx.strokeStyle = '#C79A3B';
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.moveTo(marginX, y);
    ctx.lineTo(1240 - marginX, y);
    ctx.stroke();
    y += 30;
  };

  // Prescribed Text Remedies section
  ctx.fillStyle = '#4D1514';
  ctx.font = canvasSerifStack(true, 26);
  ctx.fillText('Prescribed Remedies (Parihara)', marginX, y);
  y += 14;
  ctx.strokeStyle = '#DECBB5';
  ctx.lineWidth = 1.5;
  ctx.beginPath();
  ctx.moveTo(marginX, y);
  ctx.lineTo(1240 - marginX, y);
  ctx.stroke();
  y += 28;

  const activeLang = state._snapshotLangOverride || getActiveAppLang();
  if (!rx.textItems.length) {
    ctx.fillStyle = '#62534A';
    ctx.font = canvasFontStack(false, 21);
    ctx.fillText('See the attached Parihara reference PDF document(s) following this cover sheet.', marginX, y + 8);
    y += 46;
  } else {
    rx.textItems.forEach((item, idx) => {
      ctx.font = canvasFontStack(false, 21);
      const resolvedText = getPrescribedDisplayText(item, activeLang);
      const bodyLines = wrapCanvasText(ctx, resolvedText, contentW - 36);
      const metaParts = [];
      if (item.category) metaParts.push(item.category);
      if (item.repetitions && item.repetitions.trim()) metaParts.push(`Count: ${item.repetitions.trim()}`);
      if (item.durationDays && item.durationDays.trim()) metaParts.push(`Duration: ${item.durationDays.trim()}`);
      const noteLines = item.notes && item.notes.trim()
        ? wrapCanvasText(ctx, `Notes: ${item.notes.trim()}`, contentW - 36)
        : [];

      const estHeight = 42 + (metaParts.length ? 26 : 0) + (bodyLines.length * 30) + (noteLines.length ? noteLines.length * 26 + 14 : 0) + 28;
      if (y + Math.min(estHeight, 260) > bottomLimit) startNewPage();

      // Title line
      ctx.fillStyle = '#4D1514';
      ctx.font = canvasFontStack(true, 24);
      const titleText = `${idx + 1}. ${item.title || 'Parihara'}`;
      const titleLines = wrapCanvasText(ctx, titleText, contentW - 12);
      for (const tl of titleLines) {
        if (y + 30 > bottomLimit) startNewPage();
        ctx.fillText(tl, marginX, y);
        y += 30;
      }

      if (metaParts.length) {
        if (y + 26 > bottomLimit) startNewPage();
        ctx.fillStyle = '#8B2320';
        ctx.font = canvasFontStack(true, 19);
        ctx.fillText(metaParts.join('   ·   '), marginX + 18, y);
        y += 26;
      }

      // Left accent bar while drawing body lines
      ctx.fillStyle = '#201A17';
      ctx.font = canvasFontStack(false, 21);
      for (const line of bodyLines) {
        if (y + 30 > bottomLimit) {
          startNewPage();
          ctx.fillStyle = '#201A17';
          ctx.font = canvasFontStack(false, 21);
        }
        ctx.fillStyle = '#C79A3B';
        ctx.fillRect(marginX + 6, y - 20, 4, 24);
        ctx.fillStyle = '#201A17';
        ctx.fillText(line, marginX + 22, y);
        y += 30;
      }

      if (noteLines.length) {
        y += 6;
        ctx.font = canvasFontStack(false, 19);
        for (const nl of noteLines) {
          if (y + 26 > bottomLimit) {
            startNewPage();
            ctx.font = canvasFontStack(false, 19);
          }
          ctx.fillStyle = '#62534A';
          ctx.fillText(nl, marginX + 22, y);
          y += 26;
        }
      }

      y += 20;
      if (idx < rx.textItems.length - 1) {
        ctx.strokeStyle = '#EAE0D2';
        ctx.lineWidth = 1.2;
        ctx.beginPath();
        ctx.moveTo(marginX, y - 8);
        ctx.lineTo(1240 - marginX, y - 8);
        ctx.stroke();
        y += 10;
      }
    });
  }

  // General Notes
  if (rx.generalNotes && rx.generalNotes.trim()) {
    if (y + 90 > bottomLimit) startNewPage();
    y += 10;
    ctx.fillStyle = '#4D1514';
    ctx.font = canvasSerifStack(true, 23);
    ctx.fillText('General Guidance', marginX, y);
    y += 28;
    ctx.fillStyle = '#201A17';
    ctx.font = canvasFontStack(false, 20);
    const gLines = wrapCanvasText(ctx, rx.generalNotes.trim(), contentW);
    for (const gl of gLines) {
      if (y + 28 > bottomLimit) startNewPage();
      ctx.fillText(gl, marginX, y);
      y += 28;
    }
  }

  // Attached PDFs Index
  if (rx.pdfItems.length) {
    if (y + 84 + rx.pdfItems.length * 28 > bottomLimit) startNewPage();
    y += 18;
    ctx.fillStyle = '#FAF3E6';
    ctx.strokeStyle = '#DECBB5';
    ctx.lineWidth = 1.5;
    const boxH = 54 + rx.pdfItems.length * 29;
    ctx.fillRect(marginX, y, contentW, boxH);
    ctx.strokeRect(marginX, y, contentW, boxH);

    ctx.fillStyle = '#4D1514';
    ctx.font = canvasFontStack(true, 21);
    ctx.fillText('Attached Parihara Reference Documents', marginX + 20, y + 32);

    ctx.fillStyle = '#201A17';
    ctx.font = canvasFontStack(false, 19);
    rx.pdfItems.forEach((p, idx) => {
      ctx.fillText(`${idx + 1}. ${p.title}${p.category ? ` (${p.category})` : ''}`, marginX + 24, y + 64 + idx * 29);
    });
    y += boxH + 16;
  }

  canvases.push(canvas);

  const pngBytesList = [];
  for (const c of canvases) {
    const blob = await new Promise((resolve) => c.toBlob(resolve, 'image/png'));
    const buf = await blob.arrayBuffer();
    pngBytesList.push(new Uint8Array(buf));
  }
  return pngBytesList;
}

function hasRxBirthDetails(rx) {
  return Boolean(rx && String(rx.birthDateIso || '').trim() && String(rx.birthTime || '').trim() && rx.birthPlace && Number.isFinite(Number(rx.birthPlace.latitude)) && Number.isFinite(Number(rx.birthPlace.longitude)));
}

function getEffectiveRxLocation(rx) {
  if (rx && rx.birthPlace && Number.isFinite(Number(rx.birthPlace.latitude))) {
    return rx.birthPlace;
  }
  if (window.ArunodayaAppBridge && typeof window.ArunodayaAppBridge.getDefaultLocation === 'function') {
    return window.ArunodayaAppBridge.getDefaultLocation();
  }
  return { name: 'Bengaluru', latitude: 12.9716, longitude: 77.5946, tzOffsetHours: 5.5, tzLabel: 'IST' };
}

function loadFromActiveHoroscope() {
  const bridge = window.ArunodayaAppBridge;
  if (!bridge || typeof bridge.getActiveHoroscope !== 'function') {
    state.pdfStatus = 'Could not read the active horoscope right now.';
    state.pdfStatusTone = 'error';
    rerenderIfActive();
    return;
  }
  const h = bridge.getActiveHoroscope();
  const rx = state.prescription;
  if (h.name && h.name.trim()) {
    rx.prichakaName = h.name.trim();
    if (!state.loadedCase) state.caseForm.yajamanaName = h.name.trim();
  }
  if (h.nakshatraRashiSummary) rx.nakshatraRashi = h.nakshatraRashiSummary;
  rx.fatherName = h.fatherName || '';
  rx.motherName = h.motherName || '';
  rx.gotra = h.gotra || '';
  rx.genderId = h.genderId || 'UNSPECIFIED';
  rx.birthDateIso = h.birthDateIso || todayLocalIso();
  rx.birthDateDisplay = isoToDobDisplay(rx.birthDateIso);
  rx.birthDateError = '';
  if (rx.birthDateIso && !state.caseForm.dobIso) {
    state.caseForm.dobIso = rx.birthDateIso;
    state.caseForm.dobDisplay = isoToDobDisplay(rx.birthDateIso);
    state.caseForm.dobError = '';
  }
  rx.birthTime = h.birthTime || '06:30';
  rx.birthPlace = h.birthPlace ? { ...h.birthPlace } : getEffectiveRxLocation(rx);
  rx.useParchment = h.useParchment !== false;
  // Auto-enable One-Page Horoscope when birth details are loaded
  rx.includeHoroscope = true;
  state.pdfStatus = `Loaded birth chart for ${rx.prichakaName || 'Prichaka'} (${isoToDobReadable(rx.birthDateIso) || rx.birthDateIso} · ${rx.birthTime} · ${rx.birthPlace.name}). One-Page Horoscope enabled.`;
  state.pdfStatusTone = 'ok';
  rerenderIfActive();
}

async function canvasToPngBytes(canvas) {
  const blob = await new Promise((resolve) => canvas.toBlob(resolve, 'image/png'));
  const buf = await blob.arrayBuffer();
  return new Uint8Array(buf);
}

function buildRxPatrikaData() {
  const rx = state.prescription;
  const bridge = window.ArunodayaAppBridge;
  if (!bridge || typeof bridge.generatePatrika !== 'function') {
    throw new Error('Horoscope engine is not ready.');
  }
  const loc = getEffectiveRxLocation(rx);
  return bridge.generatePatrika({
    name: rx.prichakaName || 'Prichaka',
    fatherName: rx.fatherName || '',
    motherName: rx.motherName || '',
    gotra: rx.gotra || '',
    genderId: rx.genderId || 'UNSPECIFIED',
    birthDateIso: rx.birthDateIso,
    birthTime: rx.birthTime || '06:30',
    birthPlace: loc,
    includeAstrologer: Boolean(rx.includeAstrologer)
  });
}

function sanitizePdfWinAnsi(str) {
  return String(str || '').replace(/[^\x20-\x7E]/g, ' ').replace(/\s+/g, ' ').trim();
}

function wrapMonoText(text, maxChars) {
  const s = String(text || '');
  const out = [];
  for (let i = 0; i < s.length; i += maxChars) {
    out.push(s.slice(i, i + maxChars));
  }
  return out.length ? out : [''];
}

/**
 * Appends a clean A4 "Attached PDF Links" fallback page with clickable URI link
 * annotations when one or more remote R2 PDFs cannot be merged (e.g., CORS).
 */
async function appendFallbackPdfLinksPage(merged, pdfLib, failedItems) {
  if (!failedItems || !failedItems.length) return;
  const { StandardFonts, rgb, PDFName, PDFString } = pdfLib;
  const A4_W = 595.28;
  const A4_H = 841.89;
  const font = await merged.embedFont(StandardFonts.Helvetica);
  const fontBold = await merged.embedFont(StandardFonts.HelveticaBold);

  const createPage = () => {
    const p = merged.addPage([A4_W, A4_H]);
    p.drawRectangle({ x: 24, y: 24, width: A4_W - 48, height: A4_H - 48, borderColor: rgb(0.3, 0.08, 0.08), borderWidth: 2 });
    p.drawRectangle({ x: 30, y: 30, width: A4_W - 60, height: A4_H - 60, borderColor: rgb(0.78, 0.6, 0.23), borderWidth: 0.75 });
    p.drawText('Attached PDF Links', { x: 48, y: A4_H - 68, size: 18, font: fontBold, color: rgb(0.3, 0.08, 0.08) });
    p.drawText('These external PDF documents could not be merged automatically (CORS / network).', {
      x: 48, y: A4_H - 88, size: 9.5, font, color: rgb(0.38, 0.32, 0.29)
    });
    p.drawText('Click any link below or copy the URL into your browser to view or download:', {
      x: 48, y: A4_H - 102, size: 9.5, font, color: rgb(0.38, 0.32, 0.29)
    });
    return p;
  };

  let page = createPage();
  let y = A4_H - 134;

  for (let idx = 0; idx < failedItems.length; idx += 1) {
    const fi = failedItems[idx];
    const safeUrl = String(fi.url || '').trim();
    const titleSafe = sanitizePdfWinAnsi(fi.title || 'Attached PDF');
    const reasonSafe = sanitizePdfWinAnsi(fi.reason || 'Could not fetch PDF');
    const urlLines = wrapMonoText(safeUrl, 74);
    const blockH = 44 + urlLines.length * 13;

    if (y - blockH < 64) {
      page = createPage();
      y = A4_H - 134;
    }

    page.drawRectangle({
      x: 48,
      y: y - blockH + 14,
      width: A4_W - 96,
      height: blockH - 6,
      color: rgb(0.98, 0.95, 0.9),
      borderColor: rgb(0.87, 0.8, 0.71),
      borderWidth: 0.75
    });

    page.drawText(`${idx + 1}. ${titleSafe}`, {
      x: 58, y: y - 4, size: 11, font: fontBold, color: rgb(0.3, 0.08, 0.08)
    });
    page.drawText(`Note: ${reasonSafe}`, {
      x: 58, y: y - 18, size: 8.5, font, color: rgb(0.55, 0.25, 0.05)
    });

    const linkTop = y - 24;
    let urlY = y - 34;
    for (const uLine of urlLines) {
      page.drawText(sanitizePdfWinAnsi(uLine), {
        x: 58, y: urlY, size: 8.5, font, color: rgb(0.08, 0.34, 0.65)
      });
      urlY -= 13;
    }

    if (isSafePdfUrl(safeUrl)) {
      const linkAnnot = merged.context.obj({
        Type: 'Annot',
        Subtype: 'Link',
        Rect: [56, urlY + 10, A4_W - 56, linkTop],
        Border: [0, 0, 0],
        A: {
          Type: 'Action',
          S: 'URI',
          URI: PDFString.of(safeUrl)
        }
      });
      const annotRef = merged.context.register(linkAnnot);
      const existingAnnots = page.node.lookup(PDFName.of('Annots'));
      if (existingAnnots && typeof existingAnnots.push === 'function') {
        existingAnnots.push(annotRef);
      } else {
        page.node.set(PDFName.of('Annots'), merged.context.obj([annotRef]));
      }
    }

    y -= blockH + 10;
  }
}

async function generatePrescriptionPdf() {
  if (!state.authorized || state.generatingPdf) return;
  const rx = state.prescription;
  const hasBirth = hasRxBirthDetails(rx);
  const wantHoroscope = Boolean(rx.includeHoroscope) && hasBirth;
  const wantAshtakavarga = Boolean(rx.includeAshtakavarga) && hasBirth;

  if ((rx.includeHoroscope || rx.includeAshtakavarga) && !hasBirth) {
    state.pdfStatus = 'Load from Active Horoscope or enter Birth Date, Time, and Location to include Horoscope / Ashtakavarga.';
    state.pdfStatusTone = 'error';
    rerenderIfActive();
    return;
  }

  const hasPrescriptionContent = rx.textItems.length > 0 || rx.pdfItems.length > 0 || (rx.generalNotes && rx.generalNotes.trim().length > 0);
  if (!wantHoroscope && !wantAshtakavarga && !hasPrescriptionContent) {
    state.pdfStatus = 'Insert at least one Text remedy, attach a Parihara PDF, or enable Horoscope / Ashtakavarga first.';
    state.pdfStatusTone = 'error';
    rerenderIfActive();
    return;
  }

  state.generatingPdf = true;
  state.pdfStatus = 'Preparing unified A4 PDF...';
  state.pdfStatusTone = 'muted';
  rerenderIfActive();

  const warnings = [];

  try {
    // Decoupled optional case snapshot save: Firestore errors NEVER block PDF download
    let exportedDisplayId = state.loadedCase ? state.loadedCase.latestDisplayId : '';
    const yajName = (state.caseForm.yajamanaName || rx.prichakaName || '').trim();
    if (state.caseForm.saveOnPdfExport && yajName && hasPrescriptionContent) {
      state.pdfStatus = 'Saving case snapshot...';
      rerenderIfActive();
      try {
        const saved = await performSaveCase(true);
        if (saved && saved.displayId) exportedDisplayId = saved.displayId;
        state.resetPromptVisible = true;
      } catch (saveErr) {
        const errCode = saveErr && saveErr.code ? `${saveErr.code} · ` : '';
        const errMsg = saveErr && saveErr.message ? saveErr.message : 'write failed';
        warnings.push(`Case Log save failed [${errCode}parihara_cases]: ${errMsg}`);
      }
    }

    state._pdfCaseDisplayId = exportedDisplayId;
    const pdfLib = await import(PDF_LIB_CDN);
    const { PDFDocument } = pdfLib;
    const merged = await PDFDocument.create();
    const A4_W = 595.28;
    const A4_H = 841.89;
    const activeLang = (window.ArunodayaAppBridge && window.ArunodayaAppBridge.getLang()) || 'en';
    const avMod = window.ArunodayaAshtakavarga;

    let patrikaData = null;
    if (wantHoroscope || wantAshtakavarga) {
      patrikaData = buildRxPatrikaData();
    }

    // 1. Prescribed Parihara (ALWAYS FIRST)
    state.pdfStatus = 'Rendering 1: Prescribed Parihara pages...';
    rerenderIfActive();
    const coverPngs = await renderCoverPagesAsPngBytes();
    for (const pngBytes of coverPngs) {
      const img = await merged.embedPng(pngBytes);
      const page = merged.addPage([A4_W, A4_H]);
      page.drawImage(img, { x: 0, y: 0, width: A4_W, height: A4_H });
    }

    // 2. Single-Page Horoscope (if checked & birth details present)
    if (wantHoroscope && patrikaData) {
      if (!avMod || typeof avMod.renderHoroscopeCanvas !== 'function') {
        warnings.push('Horoscope canvas renderer not loaded');
      } else {
        state.pdfStatus = 'Rendering 2: Single-Page Horoscope...';
        rerenderIfActive();
        const hpCanvas = await avMod.renderHoroscopeCanvas(patrikaData, {
          lang: activeLang,
          useParchment: rx.useParchment !== false
        });
        const hpPng = await canvasToPngBytes(hpCanvas);
        const img = await merged.embedPng(hpPng);
        const page = merged.addPage([A4_W, A4_H]);
        page.drawImage(img, { x: 0, y: 0, width: A4_W, height: A4_H });
      }
    }

    // 3. Ashtakavarga (SAV & BAV) (if checked & birth details present)
    if (wantAshtakavarga && patrikaData) {
      if (!avMod || typeof avMod.calculateFromPatrika !== 'function' || typeof avMod.renderAshtakavargaCanvas !== 'function') {
        warnings.push('Ashtakavarga module not loaded');
      } else {
        state.pdfStatus = 'Rendering 3: Ashtakavarga (SAV & BAV)...';
        rerenderIfActive();
        const avData = avMod.calculateFromPatrika(patrikaData);
        const avCanvas = await avMod.renderAshtakavargaCanvas(patrikaData, avData, {
          lang: activeLang,
          useParchment: rx.useParchment !== false,
          pageLabel: `Ashtakavarga · SAV ${avData.savTotal}`
        });
        const avPng = await canvasToPngBytes(avCanvas);
        const img = await merged.embedPng(avPng);
        const page = merged.addPage([A4_W, A4_H]);
        page.drawImage(img, { x: 0, y: 0, width: A4_W, height: A4_H });
      }
    }

    // 4. Selected Attached PDFs (merged via copyPages; fallback links page on CORS/fetch errors)
    const failedAttachments = [];
    for (let i = 0; i < rx.pdfItems.length; i += 1) {
      const att = rx.pdfItems[i];
      const pdfUrl = getPdfUrl(att);
      if (!isSafePdfUrl(pdfUrl)) {
        failedAttachments.push({ title: att.title, url: pdfUrl, reason: 'Invalid or non-HTTPS URL' });
        continue;
      }
      state.pdfStatus = `Merging PDF ${i + 1} of ${rx.pdfItems.length}: ${att.title}...`;
      rerenderIfActive();

      try {
        const resp = await fetch(pdfUrl, { mode: 'cors' });
        if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
        const bytes = await resp.arrayBuffer();
        const srcDoc = await PDFDocument.load(bytes, { ignoreEncryption: false });
        const copied = await merged.copyPages(srcDoc, srcDoc.getPageIndices());
        copied.forEach((p) => merged.addPage(p));
      } catch (err) {
        failedAttachments.push({
          title: att.title,
          url: pdfUrl,
          reason: err && err.message ? `${err.message} (check R2 CORS / download directly)` : 'CORS / fetch failed'
        });
      }
    }

    if (failedAttachments.length) {
      await appendFallbackPdfLinksPage(merged, pdfLib, failedAttachments);
      warnings.push(
        `Could not merge (links appended on last page): ${failedAttachments.map((f) => f.title).join(', ')}`
      );
    }

    const exportStem = state._pdfCaseDisplayId
      ? `Parihara_${state._pdfCaseDisplayId}`
      : 'Parihara_Prescription';
    const filename = `${exportStem.replace(/[^A-Za-z0-9_-]+/g, '_')}.pdf`;
    merged.setTitle(exportStem);
    merged.setCreator('Arunodaya Darpana');
    merged.setProducer('Arunodaya Darpana');

    const finalBytes = await merged.save();
    const blob = new Blob([finalBytes], { type: 'application/pdf' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = filename;
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 10000);

    if (warnings.length) {
      state.pdfStatus = `Downloaded ${filename} (${merged.getPageCount()} pages). ⚠ ${warnings.join(' · ')}`;
      state.pdfStatusTone = 'error';
    } else {
      state.pdfStatus = `Generated and downloaded ${filename} (${merged.getPageCount()} pages).`;
      state.pdfStatusTone = 'ok';
    }
  } catch (err) {
    state.pdfStatus = `PDF generation failed: ${err && err.message ? err.message : 'Unknown error'}`;
    state.pdfStatusTone = 'error';
  } finally {
    state._pdfCaseDisplayId = '';
    state.generatingPdf = false;
    rerenderIfActive();
  }
}

// ---------- Case Management Helpers ----------
function getEffectiveCaseRawSlug() {
  const cf = state.caseForm;
  if (cf.slugOverride && cf.slugOverride.trim()) {
    return sanitizePart1Override(cf.slugOverride) || 'YAJAMANA';
  }
  return buildYajamanaSlug(cf.yajamanaName || state.prescription.prichakaName || '');
}

function getPreviewCaseIdInfo() {
  const cf = state.caseForm;
  const visitIso = cf.visitDateIso || state.prescription.consultationDate || todayLocalIso();
  const revYm = isoToYm(visitIso);
  if (state.loadedCase && state.loadedCase.id) {
    const nextVer = Math.max(1, Number(state.loadedCase.currentVersion || 1)) + 1;
    return {
      isAmend: true,
      baseKey: state.loadedCase.baseCaseKey || formatBaseCaseKey(state.loadedCase.yajamanaSlug, state.loadedCase.openYm),
      previewId: formatDisplayId(state.loadedCase.yajamanaSlug, state.loadedCase.openYm, nextVer, revYm),
      nextVersionKey: `V${String(nextVer).padStart(2, '0')}_${revYm}`
    };
  }
  const slug = getEffectiveCaseRawSlug();
  return {
    isAmend: false,
    slug,
    baseKey: formatBaseCaseKey(slug, revYm),
    previewId: formatDisplayId(slug, revYm, 1, revYm)
  };
}

function getPrivacySafeExportName() {
  if (state.loadedCase && state.loadedCase.latestDisplayId) {
    return `Parihara_${state.loadedCase.latestDisplayId}.pdf`;
  }
  const yaj = (state.caseForm.yajamanaName || state.prescription.prichakaName || '').trim();
  if (state.caseForm.saveOnPdfExport && yaj) {
    return `Parihara_${getPreviewCaseIdInfo().previewId}.pdf`;
  }
  return 'Parihara_Prescription.pdf';
}

async function performSaveCase(silent = false) {
  if (!state.authorized || !state.fb) {
    throw new Error(RESTRICTED_MSG);
  }
  const cf = state.caseForm;
  const rx = state.prescription;
  const yajName = (cf.yajamanaName || rx.prichakaName || '').trim();
  if (!yajName) {
    throw new Error('Please enter Yajamana Name to save this case.');
  }
  const visitRes = parseFlexibleDate(cf.visitDateDisplay, { rejectFuture: false });
  if (cf.visitDateDisplay.trim() && !visitRes.valid) {
    throw new Error('Invalid Visit Date — try 25/Dec/2026, 25:dec:26, or 251226.');
  }
  const parsedVisit = (visitRes.valid ? visitRes.iso : '') || cf.visitDateIso || rx.consultationDate || todayLocalIso();
  cf.visitDateIso = parsedVisit;
  cf.visitDateDisplay = isoToDobDisplay(parsedVisit);
  cf.visitDateError = '';
  rx.consultationDate = parsedVisit;

  let parsedDob = '';
  if (cf.dobDisplay.trim()) {
    const dobRes = parseFlexibleDate(cf.dobDisplay, { rejectFuture: true });
    if (!dobRes.valid) {
      throw new Error(dobRes.error || 'Invalid DOB — try 25/Dec/1980, 25:dec:80, or 25dec80.');
    }
    parsedDob = dobRes.iso;
    cf.dobDisplay = dobRes.slashDisplay;
    cf.dobError = '';
  }
  cf.dobIso = parsedDob;

  const activeLang = getActiveAppLang();
  const saved = await saveCaseRevision({
    fb: state.fb,
    practitionerEmail: state.userEmail,
    practitionerUid: state.userUid,
    loadedCase: state.loadedCase,
    rawSlug: getEffectiveCaseRawSlug(),
    yajamanaName: yajName,
    prucchakaName: cf.prucchakaName,
    nakshatraRashi: rx.nakshatraRashi,
    dobIso: cf.dobIso,
    phoneLast4: sanitizePhoneLast4(cf.phoneLast4),
    visitDateIso: parsedVisit,
    status: cf.status,
    amendReason: cf.amendReason,
    deliveredLanguage: activeLang,
    generalNotes: rx.generalNotes,
    textItems: rx.textItems,
    pdfItems: rx.pdfItems,
    parentCaseId: cf.parentCaseId
  });

  state.loadedCase = {
    id: saved.caseDocId,
    baseCaseKey: saved.baseCaseKey,
    yajamanaSlug: saved.yajamanaSlug,
    openYm: saved.openYm,
    latestDisplayId: saved.displayId,
    currentVersion: saved.currentVersion,
    yajamanaName: yajName,
    yajamanaNameLower: yajName.toLowerCase(),
    prucchakaName: cf.prucchakaName.trim(),
    prucchakaNameLower: cf.prucchakaName.trim().toLowerCase(),
    nakshatraRashi: rx.nakshatraRashi.trim(),
    dob: cf.dobIso,
    phoneLast4: sanitizePhoneLast4(cf.phoneLast4),
    status: cf.status,
    lastVisitDate: parsedVisit
  };
  cf.amendReason = '';
  cf.parentCaseId = '';
  cf.slugOverride = saved.yajamanaSlug;
  rx.prichakaName = yajName;
  state.caseHistory.loadedOnce = false; // refresh next time Case Log opens
  state.resetPromptVisible = true;
  saveConsultDraft();
  if (!silent) {
    state.pdfStatus = saved.isAmendment
      ? `Saved amendment ${saved.displayId}.`
      : `Saved new case ${saved.displayId}.`;
    state.pdfStatusTone = 'ok';
    rerenderIfActive();
  }
  return saved;
}

async function handleSaveCaseClick() {
  if (state.caseSaving) return;
  state.caseSaving = true;
  state.pdfStatus = 'Saving case revision...';
  state.pdfStatusTone = 'muted';
  rerenderIfActive();
  try {
    await performSaveCase(false);
  } catch (err) {
    state.pdfStatus = err && err.message ? err.message : 'Failed to save case.';
    state.pdfStatusTone = 'error';
  } finally {
    state.caseSaving = false;
    rerenderIfActive();
  }
}

function detachToFreshCase() {
  state.loadedCase = null;
  state.consultMode = 'new';
  state.caseForm.amendReason = '';
  state.caseForm.parentCaseId = '';
  state.caseForm.slugOverride = '';
  const todayIso = todayLocalIso();
  state.caseForm.visitDateIso = todayIso;
  state.caseForm.visitDateDisplay = isoToDobDisplay(todayIso);
  state.caseForm.visitDateError = '';
  state.prescription.consultationDate = todayIso;
  state.pdfStatus = 'Detached. Saving will create a fresh V01 case.';
  state.pdfStatusTone = 'ok';
  saveConsultDraft();
  rerenderIfActive();
}

async function loadCaseHistory(reset = true) {
  if (!state.authorized || !state.fb) return;
  const ch = state.caseHistory;
  if (reset) {
    ch.loading = true;
    ch.error = '';
    ch.nextCursor = null;
  } else {
    if (!ch.hasMore || ch.loadingMore) return;
    ch.loadingMore = true;
  }
  rerenderIfActive();
  try {
    const page = await fetchCasesPage({
      fb: state.fb,
      statusFilter: ch.statusFilter,
      lastDoc: reset ? null : ch.nextCursor
    });
    ch.cases = reset ? page.cases : [...ch.cases, ...page.cases];
    ch.nextCursor = page.nextCursor;
    ch.hasMore = page.hasMore;
    ch.loadedOnce = true;
    ch.error = '';
  } catch (err) {
    ch.error = err && err.message ? err.message : 'Failed to load Case History.';
  } finally {
    ch.loading = false;
    ch.loadingMore = false;
    rerenderIfActive();
  }
}

async function openRevisionsModal(caseHeader) {
  const ch = state.caseHistory;
  ch.revModalOpen = true;
  ch.revModalCase = caseHeader;
  ch.revLoading = true;
  ch.revError = '';
  ch.revisions = [];
  ch.revLangOverride = '';
  rerenderIfActive();
  try {
    ch.revisions = await fetchCaseRevisions({ fb: state.fb, caseDocId: caseHeader.id });
    if (ch.revisions.length && ch.revisions[0].deliveredLanguage) {
      ch.revLangOverride = ch.revisions[0].deliveredLanguage;
    }
  } catch (err) {
    ch.revError = err && err.message ? err.message : 'Failed to load revisions.';
  } finally {
    ch.revLoading = false;
    rerenderIfActive();
  }
}

function hydrateBuilderFromRevision(caseHeader, rev, cloneAsNew = false) {
  const rx = state.prescription;
  const cf = state.caseForm;
  cf.yajamanaName = caseHeader.yajamanaName || '';
  cf.prucchakaName = caseHeader.prucchakaName || '';
  cf.dobIso = caseHeader.dob || '';
  cf.dobDisplay = caseHeader.dob ? isoToDobDisplay(caseHeader.dob) : '';
  cf.dobError = '';
  if (cf.dobIso) {
    rx.birthDateIso = cf.dobIso;
    rx.birthDateDisplay = isoToDobDisplay(cf.dobIso);
    rx.birthDateError = '';
  }
  cf.phoneLast4 = caseHeader.phoneLast4 || '';
  cf.status = cloneAsNew ? 'active' : (caseHeader.status || 'active');
  cf.amendReason = '';
  const todayIso = todayLocalIso();
  cf.visitDateIso = todayIso;
  cf.visitDateDisplay = isoToDobDisplay(todayIso);
  cf.visitDateError = '';
  rx.consultationDate = todayIso;
  rx.prichakaName = caseHeader.yajamanaName || '';
  rx.nakshatraRashi = rev.nakshatraRashi || caseHeader.nakshatraRashi || '';
  rx.generalNotes = rev.notes || '';
  rx.textItems = [];
  rx.pdfItems = [];

  for (const it of (rev.items || [])) {
    if (isPdfRemedy(it)) {
      rx.pdfItems.push({
        uid: nextUid(),
        sourceId: it.remedyId || null,
        title: it.title || 'Attached PDF',
        category: it.category || 'General',
        language: it.sourceScript || 'en',
        pdf_url: getPdfUrl(it) || it.contentSnapshot || ''
      });
    } else {
      rx.textItems.push({
        uid: nextUid(),
        sourceId: it.remedyId || null,
        title: it.title || 'Parihara',
        category: it.category || 'General',
        language: it.sourceScript || 'en',
        text_content: it.contentSnapshot || '',
        sourceContent: it.contentSnapshot || '',
        sourceScript: it.sourceScript || 'en',
        customContent: null,
        repetitions: it.customJapa || '',
        durationDays: it.durationDays || '',
        notes: it.itemNotes || ''
      });
    }
  }

  if (cloneAsNew) {
    state.loadedCase = null;
    state.consultMode = 'new';
    cf.parentCaseId = caseHeader.id;
    cf.slugOverride = '';
    state.pdfStatus = `Cloned from ${caseHeader.latestDisplayId}. Saving will create a new V01 case.`;
    state.consultStep = 2;
    state.consultMaxStep = 4;
  } else {
    // Preserve immutable opening identity fields (baseCaseKey, yajamanaSlug, openYm, createdAt)
    state.loadedCase = { ...caseHeader };
    state.consultMode = 'amend';
    cf.parentCaseId = '';
    cf.slugOverride = caseHeader.yajamanaSlug || '';
    state.pdfStatus = `Loaded ${caseHeader.baseCaseKey} (${rev.displayId}) in Amend mode.`;
    state.consultStep = 2;
    state.consultMaxStep = 4;
  }
  state.pdfStatusTone = 'ok';
  state.zeroRemedyWarning = false;
  state.step2Error = '';
  state.caseHistory.revModalOpen = false;
  state.workspaceTab = 'consult';
  saveConsultDraft();
  rerenderIfActive();
}

async function handleLoadCaseForAmend(caseHeader, cloneAsNew = false) {
  if (!state.authorized || !state.fb) return;
  try {
    state.pdfStatus = 'Loading latest revision...';
    state.pdfStatusTone = 'muted';
    const revs = await fetchCaseRevisions({ fb: state.fb, caseDocId: caseHeader.id });
    if (!revs.length) throw new Error('No revision snapshots found for this case.');
    hydrateBuilderFromRevision(caseHeader, revs[0], cloneAsNew);
  } catch (err) {
    state.caseHistory.error = err && err.message ? err.message : 'Could not load case revision.';
    rerenderIfActive();
  }
}

async function reexportSnapshotPdf(caseHeader, rev, overrideLang) {
  if (state.generatingPdf) return;
  state.generatingPdf = true;
  state.pdfStatus = `Re-exporting snapshot ${rev.displayId}...`;
  state.pdfStatusTone = 'muted';
  rerenderIfActive();
  const prevRx = { ...state.prescription };
  const prevCaseDisplay = state._pdfCaseDisplayId;
  const targetLang = overrideLang || rev.deliveredLanguage || getActiveAppLang();
  try {
    const pdfLib = await import(PDF_LIB_CDN);
    const { PDFDocument } = pdfLib;
    const merged = await PDFDocument.create();
    const A4_W = 595.28;
    const A4_H = 841.89;

    // Temporarily swap prescription fields to render immutable snapshot faithfully
    const snapTextItems = (rev.items || []).filter((i) => !isPdfRemedy(i)).map((i) => ({
      title: i.title,
      category: i.category,
      language: i.sourceScript || 'en',
      sourceScript: i.sourceScript || 'en',
      sourceContent: i.contentSnapshot || '',
      customContent: null,
      text_content: i.contentSnapshot || '',
      repetitions: i.customJapa || '',
      durationDays: i.durationDays || '',
      notes: i.itemNotes || ''
    }));
    const snapPdfItems = (rev.items || []).filter((i) => isPdfRemedy(i)).map((i) => ({
      title: i.title,
      category: i.category,
      language: i.sourceScript || 'en',
      pdf_url: getPdfUrl(i) || i.contentSnapshot || ''
    }));

    state.prescription = {
      ...prevRx,
      prichakaName: caseHeader.yajamanaName || '',
      nakshatraRashi: rev.nakshatraRashi || caseHeader.nakshatraRashi || '',
      consultationDate: rev.visitDate || caseHeader.lastVisitDate || '',
      generalNotes: rev.notes || '',
      textItems: snapTextItems,
      pdfItems: snapPdfItems
    };
    state._pdfCaseDisplayId = rev.displayId;
    const prevOverrideLang = state._snapshotLangOverride;
    state._snapshotLangOverride = targetLang;
    let coverPngs;
    try {
      coverPngs = await renderCoverPagesAsPngBytes();
    } finally {
      state._snapshotLangOverride = prevOverrideLang;
    }

    for (const pngBytes of coverPngs) {
      const img = await merged.embedPng(pngBytes);
      const page = merged.addPage([A4_W, A4_H]);
      page.drawImage(img, { x: 0, y: 0, width: A4_W, height: A4_H });
    }
    const failedSnapPdfs = [];
    for (const att of snapPdfItems) {
      if (!isSafePdfUrl(att.pdf_url)) {
        failedSnapPdfs.push({ title: att.title, url: att.pdf_url, reason: 'Invalid or non-HTTPS URL' });
        continue;
      }
      try {
        const resp = await fetch(att.pdf_url, { mode: 'cors' });
        if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
        const bytes = await resp.arrayBuffer();
        const srcDoc = await PDFDocument.load(bytes, { ignoreEncryption: false });
        const copied = await merged.copyPages(srcDoc, srcDoc.getPageIndices());
        copied.forEach((p) => merged.addPage(p));
      } catch (err) {
        failedSnapPdfs.push({ title: att.title, url: att.pdf_url, reason: err && err.message ? err.message : 'CORS / fetch failed' });
      }
    }
    if (failedSnapPdfs.length) {
      await appendFallbackPdfLinksPage(merged, pdfLib, failedSnapPdfs);
    }
    const stem = `Parihara_${rev.displayId}`.replace(/[^A-Za-z0-9_-]+/g, '_');
    merged.setTitle(stem);
    merged.setCreator('Arunodaya Darpana');
    const finalBytes = await merged.save();
    const blob = new Blob([finalBytes], { type: 'application/pdf' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `${stem}.pdf`;
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 10000);
    state.pdfStatus = `Re-exported ${stem}.pdf (${merged.getPageCount()} pages).`;
    state.pdfStatusTone = 'ok';
  } catch (err) {
    state.pdfStatus = `Re-export failed: ${err && err.message ? err.message : 'Unknown error'}`;
    state.pdfStatusTone = 'error';
  } finally {
    state.prescription = prevRx;
    state._pdfCaseDisplayId = prevCaseDisplay;
    state.generatingPdf = false;
    rerenderIfActive();
  }
}

function openWhatsAppModal() {
  const rx = state.prescription;
  const cf = state.caseForm;
  const displayId = state.loadedCase ? state.loadedCase.latestDisplayId : '';
  const items = rx.textItems.map((it) => ({
    title: it.title,
    customJapa: it.repetitions,
    durationDays: it.durationDays
  })).concat(rx.pdfItems.map((p) => ({ title: `${p.title} (PDF)`, customJapa: '', durationDays: '' })));
  state.waPreviewText = buildWhatsAppCaseSummary({
    displayId,
    yajamanaName: (cf.yajamanaName || rx.prichakaName || '').trim(),
    visitDateIso: cf.visitDateIso || rx.consultationDate,
    nakshatraRashi: rx.nakshatraRashi,
    items,
    generalNotes: rx.generalNotes
  });
  state.waModalOpen = true;
  rerenderIfActive();
}

// ---------- UI Rendering ----------
function renderDrawerHtml() {
  if (!state.drawerOpen) return '';
  const f = state.drawerForm;
  const csv = state.csvImport;
  const allCats = getAllCategories();
  const catOptions = allCats.map((c) => `<option value="${esc(c)}" ${f.category === c ? 'selected' : ''}>${esc(c)}</option>`).join('');
  const langOptions = LANGUAGES.map((l) => `<option value="${esc(l.code)}" ${f.language === l.code ? 'selected' : ''}>${esc(l.label)}</option>`).join('');

  const counts = countRemedyTypes(state.repository);
  const drawerFiltered = filterRepository(state.repository, '', 'ALL', state.drawerTypeFilter);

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
          ${item.tags.slice(0, 4).map((t) => `<span class="tag-chip tag-muted">#${esc(t)}</span>`).join('')}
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

  const activeTab = state.drawerTab === 'bulk' ? 'bulk' : 'single';

  return `
    <div class="modal-backdrop no-print" id="pariharaDrawerBackdrop" role="dialog" aria-modal="true" aria-label="Add or Manage Parihara">
      <div class="modal-card parihara-drawer-card">
        <div class="row between">
          <h3 style="margin:0">${state.editingId ? 'Edit Parihara' : 'Add / Manage Parihara'}</h3>
          <button type="button" id="rxCloseDrawer" class="btn-outline parihara-sm-btn" aria-label="Close drawer">✕</button>
        </div>

        <div class="parihara-mode-toggle" role="tablist" aria-label="Entry Mode">
          <button type="button" role="tab" id="rxTabSingle" class="parihara-mode-tab ${activeTab === 'single' ? 'is-active' : ''}" aria-selected="${activeTab === 'single'}">Single Entry</button>
          <button type="button" role="tab" id="rxTabBulk" class="parihara-mode-tab ${activeTab === 'bulk' ? 'is-active' : ''}" aria-selected="${activeTab === 'bulk'}">Bulk Upload (CSV)</button>
        </div>

        ${activeTab === 'single' ? `
          <div class="parihara-form-box">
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
                <input type="url" id="rxFormPdfUrl" class="input" value="${esc(f.pdf_url)}" placeholder="https://pub-xxxx.r2.dev/parihara/shani-shanti.pdf" />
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
          <div class="parihara-bulk-panel" id="rxBulkPanel">
            <div class="parihara-bulk-title">Bulk Upload Remedies (CSV)</div>
            <p class="parihara-bulk-desc">Upload a UTF-8 CSV file with columns: <strong>id, title, category, language, type, tags, content</strong>. Preview, map categories, and check scripts before importing.</p>
            ${state.drawerSuccess ? `<div class="csv-alert-dark">${esc(state.drawerSuccess)}</div>` : ''}
            ${state.drawerError ? `<div class="csv-alert-dark is-error">${esc(state.drawerError)}</div>` : ''}
            <input type="file" id="rxCsvFileInput" accept=".csv,text/csv,text/plain" class="parihara-csv-file-hidden" />
            <div class="parihara-bulk-actions">
              <button type="button" id="rxCsvImportBtn" class="parihara-csv-btn">Import CSV</button>
              <button type="button" id="rxCsvTemplateBtn" class="parihara-csv-template-link">Download Template</button>
            </div>
          </div>
        `}

        <div class="parihara-manage-list">
          <div class="row between" style="margin-bottom:6px;flex-wrap:wrap;gap:6px">
            <strong>Saved Remedies (${counts.all} · ${counts.text} Text, ${counts.pdf} PDF)</strong>
            <button type="button" id="rxRefreshRepo" class="btn-outline parihara-sm-btn">Refresh</button>
          </div>
          <div class="rx-type-pills" style="margin-bottom:8px" role="group" aria-label="Filter saved remedies by type">
            <button type="button" class="rx-type-pill ${state.drawerTypeFilter === 'ALL' ? 'is-active' : ''}" data-rx-drawer-type="ALL">All (${counts.all})</button>
            <button type="button" class="rx-type-pill ${state.drawerTypeFilter === 'text' ? 'is-active' : ''}" data-rx-drawer-type="text">Text (${counts.text})</button>
            <button type="button" class="rx-type-pill ${state.drawerTypeFilter === 'pdf' ? 'is-active' : ''}" data-rx-drawer-type="pdf">PDF (${counts.pdf})</button>
          </div>
          ${state.repoLoading
            ? '<p class="muted">Loading repository...</p>'
            : state.repoError
              ? `<div class="parihara-alert is-error" role="alert"><strong>Failed to load repository:</strong> ${esc(state.repoError)}<div style="margin-top:6px"><button type="button" id="rxDrawerRetryBtn" class="btn-outline parihara-sm-btn">Retry</button></div></div>`
              : (rows || '<p class="muted">No matching Parihara entries for this filter.</p>')}
        </div>
      </div>
    </div>
  `;
}

function renderCsvPreviewModalHtml() {
  const csv = state.csvImport;
  if (!csv.open) return '';

  const preview = csv.preview;
  const allCats = getAllCategories();
  const { toWrite, skippedCount, existingMatches } = getCsvImportTargets();

  let bodyHtml = '';
  if (csv.loading) {
    bodyHtml = `<div class="csv-alert-dark">Parsing <strong>${esc(csv.fileName)}</strong>…</div>`;
  } else {
    const parseErrHtml = csv.parseErrors.length
      ? `<div class="csv-alert-dark is-warn"><strong>CSV Syntax Notes:</strong> ${csv.parseErrors.map((e) => esc(e)).join(' · ')}</div>`
      : '';
    const errHtml = csv.error
      ? `<div class="csv-alert-dark is-error">${esc(csv.error)}</div>`
      : '';

    if (preview) {
      const { summary, unmappedCategories, rows } = preview;
      const pillsHtml = `
        <div class="csv-pills-row">
          <span class="csv-pill">Total Parsed: ${summary.total}</span>
          <span class="csv-pill is-valid">Valid: ${summary.valid}</span>
          <span class="csv-pill is-error">Errors / Skipped: ${summary.errors}</span>
          <span class="csv-pill is-warn">Warnings: ${summary.warnings}</span>
        </div>
      `;

      const catMapHtml = unmappedCategories.length
        ? `
          <div class="csv-section-box">
            <h4 class="csv-section-title">Map New Categories</h4>
            ${unmappedCategories.map((cat) => {
              const selected = csv.categoryMap[cat] || '__KEEP__';
              const options = [
                `<option value="__KEEP__" ${selected === '__KEEP__' ? 'selected' : ''}>Keep as new category (${esc(cat)})</option>`,
                ...allCats.map((ex) => `<option value="${esc(ex)}" ${selected === ex ? 'selected' : ''}>Remap to ${esc(ex)}</option>`)
              ].join('');
              return `
                <div class="csv-catmap-row">
                  <span class="csv-catmap-name">${esc(cat)}</span>
                  <select class="csv-catmap-select" data-rx-csv-catmap="${esc(cat)}" aria-label="Map category ${esc(cat)}">${options}</select>
                </div>
              `;
            }).join('')}
          </div>
        `
        : '';

      const mergeLabel = existingMatches > 0
        ? `Update existing remedies if ID matches (merge) — ${existingMatches} match${existingMatches > 1 ? 'es' : ''} found`
        : 'Update existing remedies if ID matches (merge)';

      const visibleRows = csv.showAllRows ? rows : rows.slice(0, 10);
      const tableRowsHtml = visibleRows.map((row) => {
        const finalCat = resolveFinalCategory(row, csv.categoryMap);
        const rowClass = !row.isValid ? 'is-row-error' : (row.warnings.length ? 'is-row-warn' : '');
        const notesHtml = [
          ...row.errors.map((er) => `<span class="csv-note-err">✕ Row ${row.rowNumber}: ${esc(er)}</span>`),
          ...row.warnings.map((wn) => `<span class="csv-note-warn">⚠ ${esc(wn)}</span>`)
        ].join('');
        return `
          <tr class="${rowClass}">
            <td>${row.rowNumber}</td>
            <td><strong>${esc(row.id || '—')}</strong></td>
            <td>${esc(row.title || '—')}${notesHtml}</td>
            <td>${esc(finalCat)}</td>
            <td>${esc(row.language)}</td>
            <td>${esc(row.type)}</td>
            <td class="csv-snippet-cell" title="${esc(row.snippet)}">${esc(row.snippet || '—')}</td>
          </tr>
        `;
      }).join('');

      const toggleMoreHtml = rows.length > 10
        ? `<button type="button" id="rxCsvToggleAllRows" class="parihara-csv-template-link">${csv.showAllRows ? 'Show first 10 rows' : `Show all ${rows.length} rows`}</button>`
        : '';

      bodyHtml = `
        ${errHtml}
        ${parseErrHtml}
        ${pillsHtml}
        ${catMapHtml}
        <label class="csv-merge-row">
          <input type="checkbox" id="rxCsvMergeToggle" ${csv.mergeExisting ? 'checked' : ''} ${csv.importing ? 'disabled' : ''} />
          <span>${esc(mergeLabel)}</span>
        </label>
        <div class="csv-table-wrap">
          <table class="csv-preview-table">
            <thead>
              <tr>
                <th>#</th>
                <th>ID</th>
                <th>Title &amp; Status</th>
                <th>Category</th>
                <th>Lang</th>
                <th>Type</th>
                <th>Content</th>
              </tr>
            </thead>
            <tbody>${tableRowsHtml}</tbody>
          </table>
        </div>
        ${toggleMoreHtml}
        ${csv.progressText ? `<div class="csv-alert-dark is-warn">${esc(csv.progressText)}</div>` : ''}
      `;
    } else {
      bodyHtml = `${errHtml}${parseErrHtml}`;
    }
  }

  const commitCount = toWrite.length;
  const commitLabel = csv.importing
    ? (csv.progressText || 'Importing…')
    : `Import ${commitCount} Valid Remed${commitCount === 1 ? 'y' : 'ies'}`;

  return `
    <div class="modal-backdrop csv-preview-backdrop no-print" id="rxCsvPreviewBackdrop" role="dialog" aria-modal="true" aria-label="CSV Import Preview">
      <div class="csv-preview-card">
        <div class="csv-preview-header">
          <div>
            <h3>CSV Import Preview</h3>
            <p class="csv-preview-sub">${esc(csv.fileName)}${preview ? ` · ${skippedCount} will be skipped` : ''}</p>
          </div>
          <button type="button" id="rxCsvClosePreview" class="csv-preview-close" aria-label="Close CSV preview" ${csv.importing ? 'disabled' : ''}>✕</button>
        </div>
        <div class="csv-preview-scroll">${bodyHtml}</div>
        <div class="csv-preview-footer">
          <button type="button" id="rxCsvCancelPreview" class="btn-outline" ${csv.importing ? 'disabled' : ''}>Cancel</button>
          <button type="button" id="rxCsvCommitBtn" class="csv-import-commit-btn" ${(!preview || commitCount === 0 || csv.loading || csv.importing) ? 'disabled' : ''}>${esc(commitLabel)}</button>
        </div>
      </div>
    </div>
  `;
}

function renderView(container) {
  if (!container) return;
  if (!state.authorized) {
    container.innerHTML = '';
    return;
  }

  const rx = state.prescription;
  const activeLang = getActiveAppLang();
  const astro = readAstroProfile();
  const hasAstro = Boolean(astro && (astro.name || astro.title || astro.phone || astro.city));
  const combinedCatalog = getCombinedCatalog();
  const typeCounts = countRemedyTypes(combinedCatalog);
  const filtered = filterRepository(combinedCatalog, state.searchQuery, state.categoryFilter, state.typeFilter);

  const catChips = ['ALL', ...getAllCategories()].map((cat) => `
    <button type="button" class="btn-chip ${state.categoryFilter === cat ? 'active-chip' : ''}" data-rx-cat="${esc(cat)}">${cat === 'ALL' ? 'All' : esc(cat)}</button>
  `).join('');

  const typeFilterPills = `
    <div class="rx-type-pills" role="group" aria-label="Filter remedies by type">
      <button type="button" class="rx-type-pill ${state.typeFilter === 'ALL' ? 'is-active' : ''}" data-rx-type="ALL">All (${typeCounts.all})</button>
      <button type="button" class="rx-type-pill ${state.typeFilter === 'text' ? 'is-active' : ''}" data-rx-type="text">Text (${typeCounts.text})</button>
      <button type="button" class="rx-type-pill ${state.typeFilter === 'pdf' ? 'is-active' : ''}" data-rx-type="pdf">PDF (${typeCounts.pdf})</button>
    </div>
  `;

  const r2 = state.r2Library;
  const showR2Panel = Boolean(r2.panelOpen || r2.error || (state.typeFilter === 'pdf' && !r2.workerUrl));
  const r2StatusText = r2.loading
    ? 'Syncing R2 PDFs…'
    : r2.workerUrl
      ? `R2 Library: ${r2.items.length} live PDF(s)`
      : 'R2 Library: Not connected';
  const r2LibraryBarHtml = `
    <div style="margin-top:8px;padding:8px 10px;border-radius:10px;border:1px solid var(--border);background:var(--surface-2,rgba(255,248,236,0.5))">
      <div class="row between" style="gap:8px;flex-wrap:wrap;align-items:center">
        <span style="font-size:0.8rem"><strong>${esc(r2StatusText)}</strong></span>
        <div class="row" style="gap:6px;flex-wrap:wrap">
          ${r2.workerUrl ? `<button type="button" id="rxR2SyncBtn" class="btn-outline parihara-sm-btn" ${r2.loading ? 'disabled' : ''}>${r2.loading ? 'Syncing…' : 'Sync R2'}</button>` : ''}
          <button type="button" id="rxR2ToggleBtn" class="link-btn" style="font-size:0.78rem">${showR2Panel ? 'Hide R2 Setup' : (r2.workerUrl ? 'R2 Settings' : 'Connect R2 PDF Library')}</button>
        </div>
      </div>
      ${r2.error ? `<div class="parihara-alert is-error" role="alert" style="margin-top:6px"><strong>R2 PDF Library error:</strong> ${esc(r2.error)}</div>` : ''}
      ${showR2Panel ? `
        <div style="margin-top:8px">
          <div class="muted" style="font-size:0.76rem;margin-bottom:6px">Paste your read-only Cloudflare Worker URL (from <code>cloudflare/r2-pdf-worker/worker.js</code>) to auto-list all PDFs straight from R2—separate from Firestore text remedies.</div>
          <div class="row" style="gap:6px;flex-wrap:wrap">
            <input type="url" id="rxR2WorkerInput" class="input" style="flex:1;min-width:210px" value="${esc(r2.workerUrl)}" placeholder="https://arunodaya-r2-pdf-library.<subdomain>.workers.dev" aria-label="Cloudflare R2 Worker URL" />
            <button type="button" id="rxR2WorkerSaveBtn" class="btn-primary parihara-sm-btn" ${r2.loading ? 'disabled' : ''}>Save &amp; Sync</button>
          </div>
        </div>
      ` : ''}
    </div>
  `;

  const unresolvedBarePdfs = combinedCatalog.filter((item) => isPdfRemedy(item) && !isSafePdfUrl(getPdfUrl(item)) && Boolean(item.rawPdfKey));
  const r2BasePromptHtml = unresolvedBarePdfs.length ? `
    <div class="parihara-alert is-warn" style="margin-top:8px">
      <div><strong>${unresolvedBarePdfs.length} PDF document(s) store a relative R2 key</strong> without a full <code>https://</code> base URL. Enter your Cloudflare R2 public URL below to resolve them:</div>
      <div class="row" style="gap:6px;margin-top:6px;flex-wrap:wrap">
        <input type="url" id="rxR2BaseInput" class="input" style="flex:1;min-width:200px" value="${esc(state.r2BaseUrl)}" placeholder="https://pub-xxxx.r2.dev" aria-label="Cloudflare R2 public base URL" />
        <button type="button" id="rxR2BaseSaveBtn" class="btn-outline parihara-sm-btn">Apply R2 URL</button>
      </div>
    </div>
  ` : '';

  const resultsHtml = (state.repoLoading && !filtered.length)
    ? '<p class="muted">Loading Parihara repository...</p>'
    : (state.repoError && !filtered.length)
      ? `<div class="parihara-alert is-error" role="alert"><strong>Could not load documents from Firestore (${esc(REPOSITORY_COL)}):</strong> ${esc(state.repoError)}<div style="margin-top:6px"><button type="button" id="rxBuilderRetryBtn" class="btn-outline parihara-sm-btn">Retry</button></div></div>`
      : filtered.length
        ? `${state.repoError ? `<div class="parihara-alert is-error" role="alert" style="margin-bottom:8px"><strong>Firestore error:</strong> ${esc(state.repoError)} <button type="button" id="rxBuilderRetryBtn" class="btn-outline parihara-sm-btn">Retry</button></div>` : ''}` + filtered.map((item) => {
          const itemIsPdf = isPdfRemedy(item);
          const isFromR2 = item.source === 'r2';
          const pdfUrl = itemIsPdf ? getPdfUrl(item) : '';
          const hasSafeUrl = itemIsPdf && isSafePdfUrl(pdfUrl);
          const isAdded = itemIsPdf
            ? rx.pdfItems.some((p) => p.sourceId === item.id)
            : rx.textItems.some((t) => t.sourceId === item.id);
          const previewConverted = !itemIsPdf && item.text_content
            ? convertPariharaText(item.text_content, item.language, activeLang)
            : '';
          const convBadge = !itemIsPdf
            ? getConversionBadgeText(item.text_content, item.language, activeLang)
            : '';
          return `
          <div class="parihara-item ${itemIsPdf ? 'is-pdf-item' : ''} ${isAdded ? 'is-selected-item' : ''}">
            <div class="parihara-item-main">
              <div class="row" style="gap:6px;flex-wrap:wrap;align-items:center">
                <span class="badge ${itemIsPdf ? 'pdf-type-badge' : 'badge-ok'}">${itemIsPdf ? 'PDF' : 'Text'}</span>
                ${isFromR2 ? `<span class="tag-chip">R2</span>` : ''}
                <strong>${esc(item.title)}</strong>
                ${convBadge ? `<span class="tag-chip">${esc(convBadge)}</span>` : ''}
                ${itemIsPdf && !hasSafeUrl ? `<span class="badge badge-warn">Needs R2 URL</span>` : ''}
              </div>
              <div class="row" style="gap:6px;flex-wrap:wrap;margin-top:4px">
                <span class="tag-chip">${esc(item.category)}</span>
                <span class="tag-chip">${esc(langLabel(item.language))}</span>
                ${item.tags.map((t) => `<span class="tag-chip tag-muted">#${esc(t)}</span>`).join('')}
              </div>
              ${itemIsPdf && !hasSafeUrl && item.rawPdfKey ? `<p class="parihara-snippet">R2 key: <code>${esc(item.rawPdfKey)}</code></p>` : ''}
              ${previewConverted ? `<p class="parihara-snippet">${esc(previewConverted.slice(0, 140))}${previewConverted.length > 140 ? '…' : ''}</p>` : ''}
            </div>
            <div class="parihara-item-actions">
              ${hasSafeUrl ? `<a class="btn-outline parihara-sm-btn" href="${esc(pdfUrl)}" target="_blank" rel="noopener noreferrer">Open PDF</a>` : ''}
              <button type="button" class="${isAdded && itemIsPdf ? 'btn-outline rx-added-btn' : 'btn-primary'} parihara-sm-btn" data-rx-insert="${esc(item.id)}" ${itemIsPdf ? `data-rx-pdf-added="${isAdded ? '1' : '0'}"` : ''}>${itemIsPdf ? (isAdded ? '✓ Added' : 'Add') : (isAdded ? '+ Add Again' : 'Insert')}</button>
            </div>
          </div>
        `;
        }).join('')
        : (state.typeFilter === 'pdf' && state.repoLoadedOnce && typeCounts.pdf === 0
          ? `<p class="muted">0 PDF entries loaded yet (${state.repoRawCount} text/Firestore doc(s) in <code>${esc(REPOSITORY_COL)}</code>). Connect your <strong>R2 PDF Library</strong> above to auto-load all PDFs directly from Cloudflare R2${state.isAdmin ? ', or add one under the <strong>Repository</strong> tab' : ''}.</p>`
          : '<p class="muted">No matching remedies found. Try another search.</p>');

  const textItemsHtml = rx.textItems.map((it, idx) => {
    const isManual = it.customContent !== null && it.customContent !== undefined;
    const rawSrc = it.sourceContent !== undefined ? it.sourceContent : (it.text_content || '');
    const srcScript = it.sourceScript || it.language || 'en';
    const displayText = getPrescribedDisplayText(it, activeLang);
    const convBadge = !isManual ? getConversionBadgeText(rawSrc, srcScript, activeLang) : '';
    const canReset = Boolean(rawSrc);
    const masterMatch = it.sourceId ? state.repository.find((r) => r.id === it.sourceId && r.type === 'text') : null;
    const masterDiffers = Boolean(masterMatch && (masterMatch.text_content || '') !== rawSrc);
    const showRefreshMaster = Boolean(masterMatch && (state.loadedCase || masterDiffers));
    return `
    <div class="prescribed-card" data-rx-text-card="${esc(it.uid)}">
      <div class="row between" style="gap:8px;align-items:flex-start">
        <input type="text" class="input prescribed-title-input" data-rx-tfield="title" data-rx-uid="${esc(it.uid)}" value="${esc(it.title)}" aria-label="Remedy title" />
        <div class="row" style="gap:4px">
          <button type="button" class="btn-outline parihara-icon-btn" data-rx-tmove="-1" data-rx-idx="${idx}" ${idx === 0 ? 'disabled' : ''} aria-label="Move up">↑</button>
          <button type="button" class="btn-outline parihara-icon-btn" data-rx-tmove="1" data-rx-idx="${idx}" ${idx === rx.textItems.length - 1 ? 'disabled' : ''} aria-label="Move down">↓</button>
          <button type="button" class="btn-outline parihara-icon-btn parihara-danger-btn" data-rx-tremove="${esc(it.uid)}" aria-label="Remove remedy">✕</button>
        </div>
      </div>
      <div class="grid-2" style="margin-top:8px">
        <label class="field">Repetition Count (optional)
          <input type="text" class="input" data-rx-tfield="repetitions" data-rx-uid="${esc(it.uid)}" value="${esc(it.repetitions)}" placeholder="e.g. 108 times / 11,000 Japa" />
        </label>
        <label class="field">Duration / Days (optional)
          <input type="text" class="input" data-rx-tfield="durationDays" data-rx-uid="${esc(it.uid)}" value="${esc(it.durationDays)}" placeholder="e.g. 48 days / 9 Saturdays" />
        </label>
      </div>
      <div class="field" style="margin-top:8px">
        <div class="row between" style="gap:8px;align-items:center;flex-wrap:wrap">
          <span class="row" style="gap:6px;flex-wrap:wrap">
            <span>Remedy Instructions</span>
            ${convBadge ? `<span class="tag-chip">${esc(convBadge)}</span>` : ''}
            <span class="tag-chip tag-muted ${isManual && canReset ? '' : 'hidden'}" data-rx-custom-badge="${esc(it.uid)}">Custom edit</span>
          </span>
          <span class="row" style="gap:10px;flex-wrap:wrap">
            ${showRefreshMaster ? `<button type="button" class="link-btn" data-rx-trefresh-master="${esc(it.uid)}">Refresh text from master catalog</button>` : ''}
            ${canReset ? `<button type="button" class="link-btn ${isManual ? '' : 'hidden'}" data-rx-treset="${esc(it.uid)}">Reset to app language</button>` : ''}
          </span>
        </div>
        <textarea class="input parihara-textarea" rows="3" data-rx-tfield="text_content" data-rx-uid="${esc(it.uid)}" aria-label="Remedy Instructions">${esc(displayText)}</textarea>
      </div>
      <label class="field" style="margin-top:6px">Custom Note for Prichaka (optional)
        <input type="text" class="input" data-rx-tfield="notes" data-rx-uid="${esc(it.uid)}" value="${esc(it.notes)}" placeholder="e.g. Light sesame lamp facing west after sunset" />
      </label>
    </div>
  `;
  }).join('');

  const pdfItemsHtml = rx.pdfItems.map((p, idx) => `
    <div class="pdf-attach-row">
      <div class="parihara-item-main">
        <strong>${idx + 1}. ${esc(p.title)}</strong>
        <div class="muted" style="font-size:0.78rem">${esc(p.category)} · ${esc(langLabel(p.language))}</div>
      </div>
      <div class="row" style="gap:4px;flex-wrap:wrap">
        <button type="button" class="btn-outline parihara-icon-btn" data-rx-pmove="-1" data-rx-idx="${idx}" ${idx === 0 ? 'disabled' : ''} aria-label="Move PDF up">↑</button>
        <button type="button" class="btn-outline parihara-icon-btn" data-rx-pmove="1" data-rx-idx="${idx}" ${idx === rx.pdfItems.length - 1 ? 'disabled' : ''} aria-label="Move PDF down">↓</button>
        <button type="button" class="btn-outline parihara-sm-btn" data-rx-preview="${esc(p.pdf_url)}">Preview</button>
        <button type="button" class="btn-outline parihara-sm-btn parihara-danger-btn" data-rx-premove="${esc(p.uid)}">Remove</button>
      </div>
    </div>
  `).join('');

  const astroSummary = hasAstro
    ? [astro.name, astro.title, astro.phone, astro.city].filter(Boolean).join(' · ')
    : 'No Astrologer Profile saved yet.';

  const cf = state.caseForm;
  const ch = state.caseHistory;
  const idInfo = getPreviewCaseIdInfo();
  const isHistoryTab = state.workspaceTab === 'history';
  const filteredCases = filterCasesLocally(ch.cases, ch.searchQuery);
  const statusOptionsHtml = (selected) => CASE_STATUSES.map(
    (s) => `<option value="${esc(s.id)}" ${selected === s.id ? 'selected' : ''}>${esc(s.label)}</option>`
  ).join('');

  const caseHistoryBodyHtml = `
    <div class="card">
      <div class="row between" style="gap:10px;margin-bottom:10px;flex-wrap:wrap">
        <h3 style="margin:0">Case History</h3>
        <button type="button" id="rxCaseRefreshBtn" class="btn-outline parihara-sm-btn" ${ch.loading ? 'disabled' : ''}>${ch.loading ? 'Loading…' : 'Refresh'}</button>
      </div>
      <input type="search" id="rxCaseSearchInput" class="input" value="${esc(ch.searchQuery)}" placeholder="Search by Case ID, Yajamana name, YYYYMM, or phone last 4..." />
      <div class="preset-row" style="margin-top:8px">
        <button type="button" class="preset-chip ${ch.statusFilter === 'ALL' ? 'is-active' : ''}" data-case-status-filter="ALL">All</button>
        ${CASE_STATUSES.map((s) => `<button type="button" class="preset-chip ${ch.statusFilter === s.id ? 'is-active' : ''}" data-case-status-filter="${esc(s.id)}">${esc(s.label)}</button>`).join('')}
      </div>
      ${ch.error ? `<div class="parihara-alert is-error" style="margin-top:10px">${esc(ch.error)}</div>` : ''}
      <div class="case-list" style="margin-top:12px">
        ${ch.loading && !ch.cases.length
          ? '<p class="muted">Loading practitioner cases…</p>'
          : filteredCases.length
            ? filteredCases.map((c) => {
              const initial = (c.practitionerEmail || 'P').slice(0, 1).toUpperCase();
              return `
                <div class="case-card">
                  <div class="row between" style="gap:8px;align-items:flex-start;flex-wrap:wrap">
                    <div>
                      <div class="row" style="gap:8px;flex-wrap:wrap;align-items:center">
                        <span class="case-id-pill">${esc(c.latestDisplayId || c.baseCaseKey)}</span>
                        <span class="case-status-badge status-${esc(c.status)}">${esc(caseStatusLabel(c.status))}</span>
                      </div>
                      <div class="case-card-name">${esc(c.yajamanaName)}${c.prucchakaName && c.prucchakaName.toLowerCase() !== c.yajamanaName.toLowerCase() ? ` <span class="muted" style="font-weight:400;font-size:0.84rem">(Prucchaka: ${esc(c.prucchakaName)})</span>` : ''}</div>
                      <div class="muted" style="font-size:0.8rem">Visit: ${esc(isoToDobReadable(c.lastVisitDate) || c.lastVisitDate)} · ${c.remedyCount} remed${c.remedyCount === 1 ? 'y' : 'ies'} · V${String(c.currentVersion || 1).padStart(2, '0')}</div>
                      ${c.summaryTitles.length ? `<div class="case-summary-titles">${c.summaryTitles.map((t) => `<span class="tag-chip tag-muted">${esc(t)}</span>`).join('')}</div>` : ''}
                    </div>
                    <div class="case-practitioner-initial" title="${esc(c.practitionerEmail)}">${esc(initial)}</div>
                  </div>
                  <div class="case-card-actions">
                    <button type="button" class="btn-outline parihara-sm-btn" data-case-history="${esc(c.id)}">View History / Revisions</button>
                    <button type="button" class="btn-primary parihara-sm-btn" data-case-amend="${esc(c.id)}">Load &amp; Amend</button>
                    <button type="button" class="btn-outline parihara-sm-btn" data-case-clone="${esc(c.id)}">Clone as New</button>
                    <select class="input case-status-select" data-case-status-set="${esc(c.id)}" aria-label="Change case status">${statusOptionsHtml(c.status)}</select>
                  </div>
                </div>
              `;
            }).join('')
            : '<p class="muted">No matching cases found. Save a prescription from the Builder tab to start your Case Log.</p>'}
      </div>
      ${ch.hasMore ? `<div style="margin-top:12px;text-align:center"><button type="button" id="rxCaseLoadMoreBtn" class="btn-outline" ${ch.loadingMore ? 'disabled' : ''}>${ch.loadingMore ? 'Loading…' : 'Load more cases'}</button></div>` : ''}
    </div>
  `;

  const revModalHtml = ch.revModalOpen && ch.revModalCase ? `
    <div class="modal-backdrop no-print" id="rxRevModalBackdrop" role="dialog" aria-modal="true" aria-label="Case Revision History">
      <div class="modal-card case-rev-modal-card">
        <div class="row between" style="gap:8px;align-items:flex-start">
          <div>
            <h3 style="margin:0">${esc(ch.revModalCase.yajamanaName)}</h3>
            <div class="muted" style="font-size:0.82rem">${esc(ch.revModalCase.baseCaseKey)} · Immutable Revision Timeline</div>
          </div>
          <button type="button" id="rxCloseRevModal" class="btn-outline parihara-icon-btn" aria-label="Close revisions">✕</button>
        </div>
        <div class="row between" style="gap:8px;flex-wrap:wrap;margin-top:10px">
          <label class="field" style="flex:1;min-width:180px">Re-export PDF Language
            <select id="rxRevLangSelect" class="input">
              ${LANGUAGES.map((l) => `<option value="${esc(l.code)}" ${(ch.revLangOverride || '') === l.code ? 'selected' : ''}>${esc(l.label)}</option>`).join('')}
            </select>
          </label>
        </div>
        ${ch.revError ? `<div class="parihara-alert is-error">${esc(ch.revError)}</div>` : ''}
        <div class="case-rev-list">
          ${ch.revLoading
            ? '<p class="muted">Loading immutable snapshots…</p>'
            : ch.revisions.length
              ? ch.revisions.map((r) => `
                <div class="case-rev-row">
                  <div class="row between" style="gap:8px;flex-wrap:wrap">
                    <span class="case-id-pill">${esc(r.displayId || r.versionKey)}</span>
                    <span class="muted" style="font-size:0.78rem">${esc(isoToDobReadable(r.visitDate) || r.visitDate)} · ${esc(langLabel(r.deliveredLanguage))}</span>
                  </div>
                  <div class="muted" style="font-size:0.78rem;margin-top:4px">${esc(r.amendReason || 'Saved revision')} · ${esc(r.createdByEmail)}</div>
                  <div style="margin-top:6px;font-size:0.82rem">
                    ${(r.items || []).map((it) => `<div>• <strong>${esc(it.title)}</strong>${it.customJapa ? ` (${esc(it.customJapa)})` : ''} <span class="muted">[${esc(isPdfRemedy(it) ? 'PDF' : scriptShortLabel(it.sourceScript))}]</span></div>`).join('') || '<span class="muted">No remedies in this revision.</span>'}
                  </div>
                  <div class="row" style="gap:8px;margin-top:8px;flex-wrap:wrap">
                    <button type="button" class="btn-primary parihara-sm-btn" data-rev-reexport="${esc(r.versionKey)}" ${state.generatingPdf ? 'disabled' : ''}>Re-export PDF</button>
                    <button type="button" class="btn-outline parihara-sm-btn" data-rev-load="${esc(r.versionKey)}">Load &amp; Amend from this</button>
                  </div>
                </div>
              `).join('')
              : '<p class="muted">No revisions found.</p>'}
        </div>
      </div>
    </div>
  ` : '';

  const waModalHtml = state.waModalOpen ? `
    <div class="modal-backdrop no-print" id="rxWaModalBackdrop" role="dialog" aria-modal="true" aria-label="WhatsApp Share Preview">
      <div class="modal-card case-rev-modal-card">
        <div class="row between" style="gap:8px">
          <h3 style="margin:0">WhatsApp Share Preview</h3>
          <button type="button" id="rxCloseWaModal" class="btn-outline parihara-icon-btn" aria-label="Close WhatsApp preview">✕</button>
        </div>
        <textarea id="rxWaTextArea" class="input parihara-textarea" rows="10" readonly>${esc(state.waPreviewText)}</textarea>
        <div class="row" style="gap:8px;margin-top:10px;justify-content:flex-end;flex-wrap:wrap">
          <button type="button" id="rxWaCopyBtn" class="btn-outline">Copy Text</button>
          <a class="btn-whatsapp" id="rxWaOpenLink" target="_blank" rel="noopener noreferrer" href="https://wa.me/?text=${encodeURIComponent(state.waPreviewText)}">Open in WhatsApp</a>
        </div>
      </div>
    </div>
  ` : '';

  // Normalize legacy 'builder' value and enforce admin gating for 'repository'
  if (state.workspaceTab === 'builder') state.workspaceTab = 'consult';
  if (state.workspaceTab === 'repository' && !state.isAdmin) state.workspaceTab = 'consult';
  const activeTab = state.workspaceTab;

  const hasBirth = hasRxBirthDetails(rx);
  const orderSteps = ['Prescribed Parihara'];
  if (rx.includeHoroscope && hasBirth) orderSteps.push('Horoscope');
  if (rx.includeAshtakavarga && hasBirth) orderSteps.push('Ashtakavarga');
  if (rx.pdfItems.length) orderSteps.push(`Attached PDF${rx.pdfItems.length > 1 ? 's' : ''} (${rx.pdfItems.length})`);

  let mainBodyHtml = '';
  if (activeTab === 'history') {
    mainBodyHtml = caseHistoryBodyHtml;
  } else if (activeTab === 'repository' && state.isAdmin) {
    const repoCounts = countRemedyTypes(state.repository);
    const repoFiltered = filterRepository(state.repository, state.repoSearchQuery || '', 'ALL', state.drawerTypeFilter);
    mainBodyHtml = renderRepositoryViewHtml({
      state,
      counts: repoCounts,
      drawerFiltered: repoFiltered,
      allCats: getAllCategories(),
      LANGUAGES,
      r2LibraryBarHtml,
      isPdfRemedy,
      getPdfUrl,
      isSafePdfUrl,
      langLabel,
      esc
    });
  } else {
    let stepHtml = '';
    if (state.consultStep === 1) {
      stepHtml = renderStep1Html({ state, esc, caseStatusLabel, isoToDobReadable });
    } else if (state.consultStep === 2) {
      stepHtml = renderStep2Html({
        state,
        idInfo,
        astroSummary,
        statusOptionsHtml,
        hasRxBirthDetails,
        isoToDobDisplay,
        isoToDobReadable,
        esc
      });
    } else if (state.consultStep === 3) {
      stepHtml = renderStep3Html({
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
      });
    } else {
      stepHtml = renderStep4Html({
        state,
        idInfo,
        hasBirth,
        orderSteps,
        statusOptionsHtml,
        exportName: getPrivacySafeExportName(),
        isoToDobReadable,
        esc
      });
    }
    mainBodyHtml = `
      <div class="rx-consult-wrap ${state.consultStep < 4 ? 'has-sticky-footer' : ''}">
        ${renderProgressShellHtml({ state, idInfo, esc })}
        ${stepHtml}
        ${renderStickyFooterHtml({ state, idInfo, esc })}
      </div>
    `;
  }

  container.innerHTML = `
    <div class="card rx-workspace-header">
      <div class="row between" style="gap:10px;align-items:center;flex-wrap:wrap">
        <div>
          <h2 style="margin:0 0 2px">Parihara &amp; Advice</h2>
          <div class="muted" style="font-size:0.8rem">${esc(state.userEmail)}${state.isAdmin ? ' · Admin' : ' · Practitioner'}</div>
        </div>
        ${renderTopSwitchHtml({ activeTab, isAdmin: state.isAdmin, caseCount: ch.cases.length })}
      </div>
    </div>

    ${mainBodyHtml}

    ${renderCsvPreviewModalHtml()}
    ${revModalHtml}
    ${waModalHtml}
  `;

  bindViewEvents(container);
}

function bindViewEvents(container) {
  const openDrawerBtn = container.querySelector('#rxOpenDrawerBtn');
  if (openDrawerBtn) openDrawerBtn.onclick = () => {
    state.drawerOpen = true;
    state.drawerError = '';
    state.drawerSuccess = '';
    renderView(container);
  };

  const editAstroBtn = container.querySelector('#rxEditAstroBtn');
  if (editAstroBtn) editAstroBtn.onclick = () => {
    if (window.ArunodayaAppBridge && typeof window.ArunodayaAppBridge.openAstroProfileModal === 'function') {
      window.ArunodayaAppBridge.openAstroProfileModal();
    }
  };

  // Top Sub-View Switch (Consult | Case Log | Repository)
  const tabConsult = container.querySelector('#rxTabConsult');
  const tabHistory = container.querySelector('#rxTabHistory');
  const tabRepo = container.querySelector('#rxTabRepository');
  if (tabConsult) tabConsult.onclick = () => { state.workspaceTab = 'consult'; renderView(container); };
  if (tabHistory) tabHistory.onclick = () => {
    state.workspaceTab = 'history';
    renderView(container);
    if (!state.caseHistory.loadedOnce && !state.caseHistory.loading) loadCaseHistory(true);
  };
  if (tabRepo && state.isAdmin) tabRepo.onclick = () => {
    state.workspaceTab = 'repository';
    state.drawerError = '';
    state.drawerSuccess = '';
    renderView(container);
  };

  // Consult Wizard Progress & Step Navigation
  const stepBackTop = container.querySelector('#rxStepBackTopBtn');
  if (stepBackTop) stepBackTop.onclick = () => goToConsultStep(state.consultStep - 1);
  const footerBack = container.querySelector('#rxFooterBackBtn');
  if (footerBack) footerBack.onclick = () => goToConsultStep(state.consultStep - 1);
  const footerNext = container.querySelector('#rxFooterNextBtn');
  if (footerNext) footerNext.onclick = () => goToConsultStep(state.consultStep + 1);
  container.querySelectorAll('[data-rx-step]').forEach((btn) => {
    btn.onclick = () => goToConsultStep(Number(btn.dataset.rxStep));
  });
  container.querySelectorAll('[data-rx-jump-step]').forEach((btn) => {
    btn.onclick = () => {
      const target = Number(btn.dataset.rxJumpStep);
      state.zeroRemedyWarning = false;
      state.step2Error = '';
      state.consultStep = target;
      saveConsultDraft();
      renderView(container);
    };
  });

  // Start Fresh / Clear Draft
  const clearDraftBtn = container.querySelector('#rxClearDraftBtn');
  if (clearDraftBtn) clearDraftBtn.onclick = () => {
    if (hasActiveConsultDraft() && !window.confirm('Clear the current consultation draft and start fresh?')) return;
    clearConsultDraft(1);
    renderView(container);
  };
  const confirmResetBtn = container.querySelector('#rxConfirmResetBtn');
  if (confirmResetBtn) confirmResetBtn.onclick = () => {
    clearConsultDraft(1);
    renderView(container);
  };

  // Step 1 Cards & 1-Tap Recent Case Recall
  const startNewBtn = container.querySelector('#rxStartNewConsultBtn');
  if (startNewBtn) startNewBtn.onclick = () => {
    state.consultMode = 'new';
    state.step2Error = '';
    state.consultStep = 2;
    state.consultMaxStep = Math.max(state.consultMaxStep, 2);
    saveConsultDraft();
    renderView(container);
  };
  const openCaseLog = () => {
    state.workspaceTab = 'history';
    renderView(container);
    if (!state.caseHistory.loadedOnce && !state.caseHistory.loading) loadCaseHistory(true);
  };
  const openCaseLogBtn = container.querySelector('#rxOpenCaseLogBtn');
  if (openCaseLogBtn) openCaseLogBtn.onclick = openCaseLog;
  const seeAllCasesLink = container.querySelector('#rxSeeAllCasesLink');
  if (seeAllCasesLink) seeAllCasesLink.onclick = openCaseLog;
  container.querySelectorAll('[data-rx-recall-case]').forEach((btn) => {
    btn.onclick = () => {
      const c = state.caseHistory.cases.find((x) => x.id === btn.dataset.rxRecallCase);
      if (c) handleLoadCaseForAmend(c, false);
    };
  });

  // Step 3 Selected Tray & Zero-Remedy Confirmation
  const trayToggleBtn = container.querySelector('#rxTrayToggleBtn');
  if (trayToggleBtn) trayToggleBtn.onclick = () => {
    state.trayExpanded = !state.trayExpanded;
    renderView(container);
  };
  const proceedZeroBtn = container.querySelector('#rxProceedZeroBtn');
  if (proceedZeroBtn) proceedZeroBtn.onclick = () => {
    state.zeroRemedyWarning = false;
    state.consultStep = 4;
    state.consultMaxStep = 4;
    saveConsultDraft();
    renderView(container);
  };
  const dismissZeroBtn = container.querySelector('#rxDismissZeroBtn');
  if (dismissZeroBtn) dismissZeroBtn.onclick = () => {
    state.zeroRemedyWarning = false;
    renderView(container);
  };

  // Repository Tab: Export CSV Backup & Search
  const exportBackupBtn = container.querySelector('#rxExportCsvBackupBtn');
  if (exportBackupBtn) exportBackupBtn.onclick = exportRepositoryCsvBackup;
  const repoSearchInput = container.querySelector('#rxRepoSearchInput');
  if (repoSearchInput) repoSearchInput.oninput = () => {
    state.repoSearchQuery = repoSearchInput.value;
    const start = repoSearchInput.selectionStart;
    const end = repoSearchInput.selectionEnd;
    renderView(container);
    const nextEl = container.querySelector('#rxRepoSearchInput');
    if (nextEl) {
      nextEl.focus();
      try { nextEl.setSelectionRange(start, end); } catch { /* ignore */ }
    }
  };

  const refreshIdPreview = () => {
    const el = container.querySelector('#rxCaseIdPreview');
    if (el) el.innerHTML = `ID Preview: <strong>${esc(getPreviewCaseIdInfo().previewId)}</strong>`;
  };

  const bindText = (id, setter) => {
    const el = container.querySelector(id);
    if (el) el.oninput = () => {
      setter(el.value);
      saveConsultDraft();
    };
  };
  bindText('#rxYajamanaName', (v) => {
    state.caseForm.yajamanaName = v;
    state.prescription.prichakaName = v;
    refreshIdPreview();
  });
  bindText('#rxPrucchakaName', (v) => { state.caseForm.prucchakaName = v; });
  bindText('#rxCaseSlugOverride', (v) => {
    state.caseForm.slugOverride = v;
    refreshIdPreview();
  });
  const setHint = (selector, text, tone) => {
    const el = container.querySelector(selector);
    if (!el) return;
    el.textContent = text || '';
    el.className = `dob-hint${tone === 'ok' ? ' is-ok' : tone === 'err' ? ' is-err' : ''}`;
  };

  const syncBirthCheckboxes = () => {
    const hasBirth = hasRxBirthDetails(state.prescription);
    const hp = container.querySelector('#rxIncludeHoroscope');
    const av = container.querySelector('#rxIncludeAshtakavarga');
    if (hp) hp.disabled = !hasBirth;
    if (av) av.disabled = !hasBirth;
  };

  const visitDateEl = container.querySelector('#rxVisitDate');
  if (visitDateEl) {
    visitDateEl.oninput = () => {
      const raw = visitDateEl.value;
      state.caseForm.visitDateDisplay = raw;
      const res = parseFlexibleDate(raw, { rejectFuture: false });
      if (res.empty) {
        state.caseForm.visitDateError = '';
        setHint('#rxVisitDateHint', '', '');
      } else if (res.valid) {
        state.caseForm.visitDateIso = res.iso;
        state.caseForm.visitDateError = '';
        state.prescription.consultationDate = res.iso;
        setHint('#rxVisitDateHint', `Parsed: ${res.display}`, 'ok');
        refreshIdPreview();
      } else {
        state.caseForm.visitDateError = res.error;
        setHint('#rxVisitDateHint', res.error, 'err');
      }
    };
    visitDateEl.onblur = () => {
      const res = parseFlexibleDate(visitDateEl.value, { rejectFuture: false });
      if (res.valid) {
        visitDateEl.value = res.slashDisplay;
        state.caseForm.visitDateDisplay = res.slashDisplay;
        state.caseForm.visitDateIso = res.iso;
        state.caseForm.visitDateError = '';
        state.prescription.consultationDate = res.iso;
        setHint('#rxVisitDateHint', `Parsed: ${res.display}`, 'ok');
        refreshIdPreview();
      }
    };
  }

  const caseDobEl = container.querySelector('#rxCaseDob');
  if (caseDobEl) {
    caseDobEl.oninput = () => {
      const raw = caseDobEl.value;
      state.caseForm.dobDisplay = raw;
      const res = parseFlexibleDate(raw, { rejectFuture: true });
      if (res.empty) {
        state.caseForm.dobIso = '';
        state.caseForm.dobError = '';
        setHint('#rxCaseDobHint', '', '');
      } else if (res.valid) {
        state.caseForm.dobIso = res.iso;
        state.caseForm.dobError = '';
        setHint('#rxCaseDobHint', `Parsed: ${res.display}`, 'ok');
        // Keep optional birth date in sync when user hasn't set a different one
        if (!state.prescription.birthDateDisplay) {
          state.prescription.birthDateIso = res.iso;
          state.prescription.birthDateError = '';
          const bdEl = container.querySelector('#rxBirthDate');
          if (bdEl && !bdEl.value) setHint('#rxBirthDateHint', `Parsed: ${res.display}`, 'ok');
          syncBirthCheckboxes();
        }
      } else {
        state.caseForm.dobIso = '';
        state.caseForm.dobError = res.error;
        setHint('#rxCaseDobHint', res.error, 'err');
      }
    };
    caseDobEl.onblur = () => {
      const res = parseFlexibleDate(caseDobEl.value, { rejectFuture: true });
      if (res.valid) {
        caseDobEl.value = res.slashDisplay;
        state.caseForm.dobDisplay = res.slashDisplay;
        state.caseForm.dobIso = res.iso;
        state.caseForm.dobError = '';
        setHint('#rxCaseDobHint', `Parsed: ${res.display}`, 'ok');
      }
    };
  }

  bindText('#rxPhoneLast4', (v) => {
    state.caseForm.phoneLast4 = sanitizePhoneLast4(v);
  });
  const caseStatusEl = container.querySelector('#rxCaseStatus');
  if (caseStatusEl) caseStatusEl.onchange = () => { state.caseForm.status = caseStatusEl.value; };
  bindText('#rxAmendReason', (v) => { state.caseForm.amendReason = v; });
  bindText('#rxNakshatraRashi', (v) => { state.prescription.nakshatraRashi = v; });
  bindText('#rxGeneralNotes', (v) => { state.prescription.generalNotes = v; });

  const detachBtn = container.querySelector('#rxDetachCaseBtn');
  if (detachBtn) detachBtn.onclick = detachToFreshCase;

  const saveCaseBtn = container.querySelector('#rxSaveCaseBtn');
  if (saveCaseBtn) saveCaseBtn.onclick = handleSaveCaseClick;

  const waBtn = container.querySelector('#rxWhatsAppBtn');
  if (waBtn) waBtn.onclick = openWhatsAppModal;

  const saveOnPdfEl = container.querySelector('#rxSaveToCaseLog');
  if (saveOnPdfEl) saveOnPdfEl.onchange = () => {
    state.caseForm.saveOnPdfExport = saveOnPdfEl.checked;
    renderView(container);
  };

  // Case History controls
  const caseRefreshBtn = container.querySelector('#rxCaseRefreshBtn');
  if (caseRefreshBtn) caseRefreshBtn.onclick = () => loadCaseHistory(true);
  const caseLoadMoreBtn = container.querySelector('#rxCaseLoadMoreBtn');
  if (caseLoadMoreBtn) caseLoadMoreBtn.onclick = () => loadCaseHistory(false);
  const caseSearchInput = container.querySelector('#rxCaseSearchInput');
  if (caseSearchInput) {
    caseSearchInput.oninput = () => {
      state.caseHistory.searchQuery = caseSearchInput.value;
      const start = caseSearchInput.selectionStart;
      const end = caseSearchInput.selectionEnd;
      renderView(container);
      const next = container.querySelector('#rxCaseSearchInput');
      if (next) {
        next.focus();
        try { next.setSelectionRange(start, end); } catch { /* ignore */ }
      }
    };
  }
  container.querySelectorAll('[data-case-status-filter]').forEach((btn) => {
    btn.onclick = () => {
      state.caseHistory.statusFilter = btn.dataset.caseStatusFilter || 'ALL';
      loadCaseHistory(true);
    };
  });
  container.querySelectorAll('[data-case-history]').forEach((btn) => {
    btn.onclick = () => {
      const c = state.caseHistory.cases.find((x) => x.id === btn.dataset.caseHistory);
      if (c) openRevisionsModal(c);
    };
  });
  container.querySelectorAll('[data-case-amend]').forEach((btn) => {
    btn.onclick = () => {
      const c = state.caseHistory.cases.find((x) => x.id === btn.dataset.caseAmend);
      if (c) handleLoadCaseForAmend(c, false);
    };
  });
  container.querySelectorAll('[data-case-clone]').forEach((btn) => {
    btn.onclick = () => {
      const c = state.caseHistory.cases.find((x) => x.id === btn.dataset.caseClone);
      if (c) handleLoadCaseForAmend(c, true);
    };
  });
  container.querySelectorAll('[data-case-status-set]').forEach((sel) => {
    sel.onchange = async () => {
      const cid = sel.dataset.caseStatusSet;
      const newSt = sel.value;
      try {
        await updateCaseStatus({ fb: state.fb, caseDocId: cid, newStatus: newSt });
        const found = state.caseHistory.cases.find((x) => x.id === cid);
        if (found) found.status = newSt;
        if (state.loadedCase && state.loadedCase.id === cid) {
          state.loadedCase.status = newSt;
          state.caseForm.status = newSt;
        }
        renderView(container);
      } catch (err) {
        state.caseHistory.error = err && err.message ? err.message : 'Status update failed.';
        renderView(container);
      }
    };
  });

  // Revision Timeline modal
  const closeRevModal = () => { state.caseHistory.revModalOpen = false; renderView(container); };
  const closeRevBtn = container.querySelector('#rxCloseRevModal');
  if (closeRevBtn) closeRevBtn.onclick = closeRevModal;
  const revBackdrop = container.querySelector('#rxRevModalBackdrop');
  if (revBackdrop) revBackdrop.onclick = (ev) => { if (ev.target === revBackdrop) closeRevModal(); };
  const revLangSel = container.querySelector('#rxRevLangSelect');
  if (revLangSel) revLangSel.onchange = () => { state.caseHistory.revLangOverride = revLangSel.value; };
  container.querySelectorAll('[data-rev-reexport]').forEach((btn) => {
    btn.onclick = () => {
      const r = state.caseHistory.revisions.find((x) => x.versionKey === btn.dataset.revReexport);
      if (r && state.caseHistory.revModalCase) {
        reexportSnapshotPdf(state.caseHistory.revModalCase, r, state.caseHistory.revLangOverride || r.deliveredLanguage);
      }
    };
  });
  container.querySelectorAll('[data-rev-load]').forEach((btn) => {
    btn.onclick = () => {
      const r = state.caseHistory.revisions.find((x) => x.versionKey === btn.dataset.revLoad);
      if (r && state.caseHistory.revModalCase) hydrateBuilderFromRevision(state.caseHistory.revModalCase, r, false);
    };
  });

  // WhatsApp Preview modal
  const closeWa = () => { state.waModalOpen = false; renderView(container); };
  const closeWaBtn = container.querySelector('#rxCloseWaModal');
  if (closeWaBtn) closeWaBtn.onclick = closeWa;
  const waBackdrop = container.querySelector('#rxWaModalBackdrop');
  if (waBackdrop) waBackdrop.onclick = (ev) => { if (ev.target === waBackdrop) closeWa(); };
  const waCopyBtn = container.querySelector('#rxWaCopyBtn');
  if (waCopyBtn) waCopyBtn.onclick = async () => {
    try {
      await navigator.clipboard.writeText(state.waPreviewText);
      waCopyBtn.textContent = 'Copied!';
      setTimeout(() => { waCopyBtn.textContent = 'Copy Text'; }, 1600);
    } catch {
      const ta = container.querySelector('#rxWaTextArea');
      if (ta) { ta.select(); document.execCommand('copy'); }
    }
  };

  const incAstro = container.querySelector('#rxIncludeAstro');
  if (incAstro) incAstro.onchange = () => { state.prescription.includeAstrologer = incAstro.checked; };

  const loadHpBtn = container.querySelector('#rxLoadHoroscopeBtn');
  if (loadHpBtn) loadHpBtn.onclick = loadFromActiveHoroscope;

  const birthDateEl = container.querySelector('#rxBirthDate');
  if (birthDateEl) {
    birthDateEl.oninput = () => {
      const raw = birthDateEl.value;
      state.prescription.birthDateDisplay = raw;
      const res = parseFlexibleDate(raw, { rejectFuture: true });
      if (res.empty) {
        state.prescription.birthDateIso = '';
        state.prescription.birthDateError = '';
        setHint('#rxBirthDateHint', '', '');
        syncBirthCheckboxes();
      } else if (res.valid) {
        state.prescription.birthDateIso = res.iso;
        state.prescription.birthDateError = '';
        if (!state.prescription.birthPlace) {
          state.prescription.birthPlace = getEffectiveRxLocation(state.prescription);
        }
        setHint('#rxBirthDateHint', `Parsed: ${res.display}`, 'ok');
        syncBirthCheckboxes();
      } else {
        state.prescription.birthDateIso = '';
        state.prescription.birthDateError = res.error;
        setHint('#rxBirthDateHint', res.error, 'err');
        syncBirthCheckboxes();
      }
    };
    birthDateEl.onblur = () => {
      const res = parseFlexibleDate(birthDateEl.value, { rejectFuture: true });
      if (res.valid) {
        birthDateEl.value = res.slashDisplay;
        state.prescription.birthDateDisplay = res.slashDisplay;
        state.prescription.birthDateIso = res.iso;
        state.prescription.birthDateError = '';
        if (!state.prescription.birthPlace) {
          state.prescription.birthPlace = getEffectiveRxLocation(state.prescription);
        }
        renderView(container);
      }
    };
  }

  const birthTimeEl = container.querySelector('#rxBirthTime');
  if (birthTimeEl) birthTimeEl.oninput = () => {
    state.prescription.birthTime = birthTimeEl.value || '06:30';
  };

  const incHp = container.querySelector('#rxIncludeHoroscope');
  if (incHp) incHp.onchange = () => {
    state.prescription.includeHoroscope = incHp.checked;
    renderView(container);
  };

  const incAv = container.querySelector('#rxIncludeAshtakavarga');
  if (incAv) incAv.onchange = () => {
    state.prescription.includeAshtakavarga = incAv.checked;
    renderView(container);
  };

  const rxPlaceSearch = container.querySelector('#rxPlaceSearch');
  const rxPlaceResults = container.querySelector('#rxPlaceResults');
  if (rxPlaceSearch && rxPlaceResults) {
    let placeTimer = null;
    let placeSeq = 0;
    const renderPlaceSuggestions = (items) => {
      if (!items || !items.length) { rxPlaceResults.innerHTML = ''; return; }
      rxPlaceResults.innerHTML = items.map((it, idx) => `
        <button type="button" class="loc-option" data-rx-place-idx="${idx}">
          <strong>${esc(it.name)}</strong>
          <span class="muted">${esc(Number(it.latitude).toFixed(3))}, ${esc(Number(it.longitude).toFixed(3))} · ${esc(it.tzLabel || '')}</span>
        </button>
      `).join('');
      rxPlaceResults.querySelectorAll('[data-rx-place-idx]').forEach((btn) => {
        btn.onclick = () => {
          const picked = items[Number(btn.dataset.rxPlaceIdx)];
          if (!picked) return;
          state.prescription.birthPlace = { ...picked };
          if (hasRxBirthDetails(state.prescription)) {
            state.prescription.includeHoroscope = true;
          }
          renderView(container);
        };
      });
    };
    rxPlaceSearch.onfocus = () => {
      const bridge = window.ArunodayaAppBridge;
      if (bridge && typeof bridge.filterLocalCities === 'function') {
        renderPlaceSuggestions(bridge.filterLocalCities(rxPlaceSearch.value.trim(), 6));
      }
    };
    rxPlaceSearch.oninput = () => {
      clearTimeout(placeTimer);
      const q = rxPlaceSearch.value.trim();
      const bridge = window.ArunodayaAppBridge;
      if (!bridge) return;
      renderPlaceSuggestions(bridge.filterLocalCities ? bridge.filterLocalCities(q, 6) : []);
      if (q.length < 2 || typeof bridge.searchNominatimPlaces !== 'function') return;
      const mySeq = ++placeSeq;
      placeTimer = setTimeout(async () => {
        try {
          const remote = await bridge.searchNominatimPlaces(q);
          if (mySeq !== placeSeq) return;
          if (remote && remote.length) renderPlaceSuggestions(remote);
        } catch { /* keep offline presets */ }
      }, 400);
    };
  }

  const searchInput = container.querySelector('#rxSearchInput');
  if (searchInput) {
    searchInput.oninput = () => {
      state.searchQuery = searchInput.value;
      const start = searchInput.selectionStart;
      const end = searchInput.selectionEnd;
      renderView(container);
      const nextInput = container.querySelector('#rxSearchInput');
      if (nextInput) {
        nextInput.focus();
        try { nextInput.setSelectionRange(start, end); } catch { /* ignore */ }
      }
    };
  }

  container.querySelectorAll('[data-rx-type]').forEach((btn) => {
    btn.onclick = () => {
      state.typeFilter = btn.dataset.rxType || 'ALL';
      renderView(container);
    };
  });

  container.querySelectorAll('[data-rx-cat]').forEach((btn) => {
    btn.onclick = () => {
      state.categoryFilter = btn.dataset.rxCat || 'ALL';
      renderView(container);
    };
  });

  container.querySelectorAll('[data-rx-insert]').forEach((btn) => {
    btn.onclick = () => {
      const item = getCombinedCatalog().find((r) => r.id === btn.dataset.rxInsert);
      if (!item) return;
      if (isPdfRemedy(item) && btn.dataset.rxPdfAdded === '1') {
        state.prescription.pdfItems = state.prescription.pdfItems.filter((p) => p.sourceId !== item.id);
        state.pdfStatus = `Removed PDF: ${item.title}`;
        state.pdfStatusTone = 'muted';
        saveConsultDraft();
        renderView(container);
        return;
      }
      insertRepositoryItem(item);
    };
  });

  container.querySelectorAll('[data-rx-preview]').forEach((btn) => {
    btn.onclick = () => {
      const url = btn.dataset.rxPreview || '';
      if (!isSafePdfUrl(url)) {
        state.pdfStatus = 'Cannot open link: only public https:// URLs are allowed.';
        state.pdfStatusTone = 'error';
        renderView(container);
        return;
      }
      window.open(url, '_blank', 'noopener,noreferrer');
    };
  });

  const addCustomBtn = container.querySelector('#rxAddCustomBtn');
  if (addCustomBtn) addCustomBtn.onclick = addCustomTextRemedy;

  // Text remedy live edits (without full rerender so cursor stays put)
  container.querySelectorAll('[data-rx-tfield]').forEach((el) => {
    el.oninput = () => {
      const uid = el.dataset.rxUid;
      const field = el.dataset.rxTfield;
      const item = state.prescription.textItems.find((t) => t.uid === uid);
      if (!item || !field) return;
      if (field === 'text_content') {
        item.customContent = el.value;
        item.text_content = el.value;
        const resetBtn = container.querySelector(`[data-rx-treset="${CSS.escape(uid)}"]`);
        if (resetBtn) resetBtn.classList.remove('hidden');
        const customBadge = container.querySelector(`[data-rx-custom-badge="${CSS.escape(uid)}"]`);
        if (customBadge) customBadge.classList.remove('hidden');
      } else {
        item[field] = el.value;
      }
      saveConsultDraft();
    };
  });

  container.querySelectorAll('[data-rx-treset]').forEach((btn) => {
    btn.onclick = () => {
      const uid = btn.dataset.rxTreset;
      const item = state.prescription.textItems.find((t) => t.uid === uid);
      if (item) {
        item.customContent = null;
        saveConsultDraft();
        renderView(container);
      }
    };
  });

  container.querySelectorAll('[data-rx-trefresh-master]').forEach((btn) => {
    btn.onclick = () => {
      const uid = btn.dataset.rxTrefreshMaster;
      const item = state.prescription.textItems.find((t) => t.uid === uid);
      if (!item || !item.sourceId) return;
      const master = state.repository.find((r) => r.id === item.sourceId && r.type === 'text');
      if (!master) return;
      item.sourceContent = master.text_content || '';
      item.text_content = master.text_content || '';
      item.sourceScript = master.language || detectSourceScript(master.text_content) || 'en';
      item.language = item.sourceScript;
      item.customContent = null;
      state.pdfStatus = `Refreshed "${item.title}" from master catalog.`;
      state.pdfStatusTone = 'ok';
      saveConsultDraft();
      renderView(container);
    };
  });

  container.querySelectorAll('[data-rx-tremove]').forEach((btn) => {
    btn.onclick = () => {
      state.prescription.textItems = state.prescription.textItems.filter((t) => t.uid !== btn.dataset.rxTremove);
      saveConsultDraft();
      renderView(container);
    };
  });

  container.querySelectorAll('[data-rx-tmove]').forEach((btn) => {
    btn.onclick = () => {
      moveItem(state.prescription.textItems, Number(btn.dataset.rxIdx), Number(btn.dataset.rxTmove));
      saveConsultDraft();
      renderView(container);
    };
  });

  container.querySelectorAll('[data-rx-premove]').forEach((btn) => {
    btn.onclick = () => {
      state.prescription.pdfItems = state.prescription.pdfItems.filter((p) => p.uid !== btn.dataset.rxPremove);
      saveConsultDraft();
      renderView(container);
    };
  });

  container.querySelectorAll('[data-rx-pmove]').forEach((btn) => {
    btn.onclick = () => {
      moveItem(state.prescription.pdfItems, Number(btn.dataset.rxIdx), Number(btn.dataset.rxPmove));
      saveConsultDraft();
      renderView(container);
    };
  });

  const genBtn = container.querySelector('#rxGeneratePdfBtn');
  if (genBtn) genBtn.onclick = generatePrescriptionPdf;

  // Drawer controls
  const closeDrawer = container.querySelector('#rxCloseDrawer');
  if (closeDrawer) closeDrawer.onclick = () => {
    state.drawerOpen = false;
    renderView(container);
  };
  const backdrop = container.querySelector('#pariharaDrawerBackdrop');
  if (backdrop) {
    backdrop.onclick = (ev) => {
      if (ev.target === backdrop) {
        state.drawerOpen = false;
        renderView(container);
      }
    };
  }

  const bindDrawerField = (id, key, rerender = false) => {
    const el = container.querySelector(id);
    if (!el) return;
    el.addEventListener(el.tagName === 'SELECT' ? 'change' : 'input', () => {
      state.drawerForm[key] = el.value;
      if (rerender) renderView(container);
    });
  };
  bindDrawerField('#rxFormTitle', 'title');
  bindDrawerField('#rxFormCategory', 'category');
  bindDrawerField('#rxFormLanguage', 'language');
  bindDrawerField('#rxFormType', 'type', true);
  bindDrawerField('#rxFormTags', 'tagsInput');
  bindDrawerField('#rxFormText', 'text_content');
  bindDrawerField('#rxFormPdfUrl', 'pdf_url');

  const resetBtn = container.querySelector('#rxFormReset');
  if (resetBtn) resetBtn.onclick = () => {
    resetDrawerForm();
    state.drawerError = '';
    state.drawerSuccess = '';
    renderView(container);
  };
  const saveBtn = container.querySelector('#rxFormSave');
  if (saveBtn) saveBtn.onclick = saveRepositoryEntry;

  const refreshBtn = container.querySelector('#rxRefreshRepo');
  if (refreshBtn) refreshBtn.onclick = loadRepository;
  const builderRefreshBtn = container.querySelector('#rxBuilderRefreshBtn');
  if (builderRefreshBtn) builderRefreshBtn.onclick = () => {
    loadRepository();
    if (state.r2Library.workerUrl) loadR2PdfLibrary();
  };
  const r2SyncBtn = container.querySelector('#rxR2SyncBtn');
  if (r2SyncBtn) r2SyncBtn.onclick = loadR2PdfLibrary;
  const r2ToggleBtn = container.querySelector('#rxR2ToggleBtn');
  if (r2ToggleBtn) r2ToggleBtn.onclick = () => {
    state.r2Library.panelOpen = !state.r2Library.panelOpen;
    renderView(container);
  };
  const r2WorkerSaveBtn = container.querySelector('#rxR2WorkerSaveBtn');
  const r2WorkerInput = container.querySelector('#rxR2WorkerInput');
  if (r2WorkerSaveBtn && r2WorkerInput) {
    r2WorkerSaveBtn.onclick = () => {
      const raw = normalizeR2WorkerUrl(r2WorkerInput.value);
      if (raw && !isSafePdfUrl(raw)) {
        state.r2Library.error = 'R2 Worker URL must be a valid public https:// URL (e.g. https://arunodaya-r2-pdf-library.workers.dev).';
        renderView(container);
        return;
      }
      state.r2Library.workerUrl = saveStoredR2WorkerUrl(raw);
      state.r2Library.panelOpen = !state.r2Library.workerUrl;
      loadR2PdfLibrary();
    };
  }
  const builderRetryBtn = container.querySelector('#rxBuilderRetryBtn');
  if (builderRetryBtn) builderRetryBtn.onclick = loadRepository;
  const drawerRetryBtn = container.querySelector('#rxDrawerRetryBtn');
  if (drawerRetryBtn) drawerRetryBtn.onclick = loadRepository;

  const r2BaseSaveBtn = container.querySelector('#rxR2BaseSaveBtn');
  const r2BaseInput = container.querySelector('#rxR2BaseInput');
  if (r2BaseSaveBtn && r2BaseInput) {
    r2BaseSaveBtn.onclick = () => {
      const raw = String(r2BaseInput.value || '').trim().replace(/\/+$/, '');
      if (raw && !isSafePdfUrl(raw)) {
        state.pdfStatus = 'R2 public base URL must be a valid public https:// URL (e.g. https://pub-xxxx.r2.dev).';
        state.pdfStatusTone = 'error';
        renderView(container);
        return;
      }
      state.r2BaseUrl = saveStoredR2BaseUrl(raw);
      state.pdfStatus = state.r2BaseUrl ? `Saved R2 base URL: ${state.r2BaseUrl}` : 'Cleared R2 base URL.';
      state.pdfStatusTone = 'ok';
      loadRepository();
    };
  }

  container.querySelectorAll('[data-rx-drawer-type]').forEach((btn) => {
    btn.onclick = () => {
      state.drawerTypeFilter = btn.dataset.rxDrawerType || 'ALL';
      renderView(container);
    };
  });

  container.querySelectorAll('[data-rx-edit]').forEach((btn) => {
    btn.onclick = () => {
      const item = state.repository.find((r) => r.id === btn.dataset.rxEdit);
      if (item) startEditingEntry(item);
    };
  });
  container.querySelectorAll('[data-rx-delete]').forEach((btn) => {
    btn.onclick = () => deleteRepositoryEntry(btn.dataset.rxDelete);
  });

  // Segmented toggle: Single Entry vs Bulk Upload (CSV)
  const tabSingle = container.querySelector('#rxTabSingle');
  const tabBulk = container.querySelector('#rxTabBulk');
  if (tabSingle) {
    tabSingle.onclick = () => {
      state.drawerTab = 'single';
      renderView(container);
    };
  }
  if (tabBulk) {
    tabBulk.onclick = () => {
      state.drawerTab = 'bulk';
      renderView(container);
    };
  }

  // Bulk CSV Import & preview modal controls
  const csvImportBtn = container.querySelector('#rxCsvImportBtn');
  const csvFileInput = container.querySelector('#rxCsvFileInput');
  if (csvImportBtn && csvFileInput) {
    csvImportBtn.onclick = () => csvFileInput.click();
  }
  if (csvFileInput) {
    csvFileInput.onchange = () => {
      const file = csvFileInput.files && csvFileInput.files[0];
      if (file) handleCsvFileSelected(file, csvFileInput);
    };
  }
  const csvTemplateBtn = container.querySelector('#rxCsvTemplateBtn');
  if (csvTemplateBtn) csvTemplateBtn.onclick = downloadCsvTemplate;

  const closeCsvPreview = () => {
    if (state.csvImport.importing) return;
    state.csvImport.open = false;
    renderView(container);
  };
  const csvCloseBtn = container.querySelector('#rxCsvClosePreview');
  if (csvCloseBtn) csvCloseBtn.onclick = closeCsvPreview;
  const csvCancelBtn = container.querySelector('#rxCsvCancelPreview');
  if (csvCancelBtn) csvCancelBtn.onclick = closeCsvPreview;
  const csvBackdrop = container.querySelector('#rxCsvPreviewBackdrop');
  if (csvBackdrop) {
    csvBackdrop.onclick = (ev) => {
      if (ev.target === csvBackdrop) closeCsvPreview();
    };
  }
  const csvMergeToggle = container.querySelector('#rxCsvMergeToggle');
  if (csvMergeToggle) {
    csvMergeToggle.onchange = () => {
      state.csvImport.mergeExisting = csvMergeToggle.checked;
      renderView(container);
    };
  }
  container.querySelectorAll('[data-rx-csv-catmap]').forEach((sel) => {
    sel.onchange = () => {
      const rawCat = sel.dataset.rxCsvCatmap;
      if (rawCat) {
        state.csvImport.categoryMap[rawCat] = sel.value;
        renderView(container);
      }
    };
  });
  const csvToggleAllBtn = container.querySelector('#rxCsvToggleAllRows');
  if (csvToggleAllBtn) {
    csvToggleAllBtn.onclick = () => {
      state.csvImport.showAllRows = !state.csvImport.showAllRows;
      renderView(container);
    };
  }
  const csvCommitBtn = container.querySelector('#rxCsvCommitBtn');
  if (csvCommitBtn) csvCommitBtn.onclick = commitCsvImport;
}

function wireModalButtons() {
  const signInBtn = document.getElementById('practitionerSignInBtn');
  const signOutBtn = document.getElementById('practitionerSignOutBtn');
  if (signInBtn) signInBtn.onclick = signIn;
  if (signOutBtn) signOutBtn.onclick = signOutUser;
  syncAuthModalUi();
}

// Public API exposed for app.js
window.ArunodayaParihara = {
  isAuthorized: () => Boolean(state.authorized),
  getEmail: () => state.userEmail,
  signIn,
  signOut: signOutUser,
  renderView,
  syncAuthModalUi,
  loadRepository,
  // Pure helpers exposed for testing
  _helpers: {
    isPdfTypeValue,
    isPdfUrlLike,
    isBarePdfKey,
    isPdfRemedy,
    getPdfUrl,
    getRawPdfKey,
    resolveR2BaseUrl,
    joinR2Key,
    parseR2WorkerPayload,
    normalizeR2WorkerUrl,
    countRemedyTypes,
    isSafePdfUrl,
    parseTags,
    filterRepository,
    sanitizeFilename,
    esc,
    convertPariharaText,
    detectSourceScript,
    getPrescribedDisplayText
  }
};

loadConsultDraft();
wireModalButtons();
// Quietly restore an existing signed-in practitioner session if online.
// Makes zero Firestore reads when no user is signed in.
ensureFirebase().catch(() => { /* stay safely locked when offline */ });
