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
const PRACTITIONER_COL = 'authorized_practitioners';
const REPOSITORY_COL = 'parihara_repository';

const RESTRICTED_MSG = 'Practitioner access is restricted';

const state = {
  firebaseReady: false,
  firebaseInitPromise: null,
  fb: null, // { app, auth, db, authMod, fsMod }
  authorized: false,
  authBusy: false,
  authMessage: '',
  authMessageTone: 'muted', // 'muted' | 'ok' | 'error'
  userEmail: '',
  userName: '',
  repoLoading: false,
  repoError: '',
  repository: [],
  searchQuery: '',
  categoryFilter: 'ALL',
  prescription: {
    prichakaName: '',
    nakshatraRashi: '',
    consultationDate: new Date().toISOString().slice(0, 10),
    includeAstrologer: true,
    generalNotes: '',
    textItems: [], // { uid, sourceId, title, category, language, text_content, repetitions, durationDays, notes }
    pdfItems: [],  // { uid, sourceId, title, category, language, pdf_url }
    // Optional birth details link for One-Page Horoscope & Ashtakavarga
    birthDateIso: '',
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

function filterRepository(items, queryText, categoryFilter) {
  const q = String(queryText || '').trim().toLowerCase();
  const cat = String(categoryFilter || 'ALL');
  return (Array.isArray(items) ? items : []).filter((item) => {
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

function getAllCategories() {
  const set = new Set(CATEGORIES);
  for (const item of state.repository) {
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
          state.userName = '';
          state.repository = [];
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
      state.authorized = true;
      state.userEmail = normalizedEmail;
      state.userName = String(user.displayName || '').trim();
      state.authMessage = showErrorPopup ? 'Practitioner access unlocked.' : '';
      state.authMessageTone = 'ok';
      notifyAuthChanged();
      await loadRepository();
      return true;
    }
    // Document does not exist -> sign out immediately and deny access.
    await fb.authMod.signOut(fb.auth).catch(() => {});
    state.authorized = false;
    state.userEmail = '';
    state.userName = '';
    state.repository = [];
    state.authMessage = RESTRICTED_MSG;
    state.authMessageTone = 'error';
    notifyAuthChanged();
    return false;
  } catch (err) {
    // Fail closed on missing permissions or read errors.
    await fb.authMod.signOut(fb.auth).catch(() => {});
    state.authorized = false;
    state.userEmail = '';
    state.userName = '';
    state.repository = [];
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
    let snap;
    try {
      const q = fb.fsMod.query(colRef, fb.fsMod.orderBy('title'));
      snap = await fb.fsMod.getDocs(q);
    } catch {
      snap = await fb.fsMod.getDocs(colRef);
    }
    const list = [];
    snap.forEach((docSnap) => {
      const d = docSnap.data() || {};
      list.push({
        id: docSnap.id,
        title: String(d.title || 'Untitled Parihara'),
        category: CATEGORIES.includes(d.category) ? d.category : String(d.category || 'General'),
        tags: parseTags(d.tags),
        language: String(d.language || 'en'),
        type: d.type === 'pdf' ? 'pdf' : 'text',
        text_content: String(d.text_content || ''),
        pdf_url: String(d.pdf_url || '')
      });
    });
    list.sort((a, b) => a.title.localeCompare(b.title));
    state.repository = list;
  } catch (err) {
    state.repoError = err && err.message ? err.message : 'Unable to load Parihara repository.';
  } finally {
    state.repoLoading = false;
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
  if (item.type === 'pdf') {
    if (!isSafePdfUrl(item.pdf_url)) {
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
        pdf_url: item.pdf_url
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
  ctx.font = canvasFontStack(false, 20);
  ctx.textAlign = 'left';
  ctx.fillText('Arunodaya Darpana · Parihara Prescription', 86, h - 76);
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
  ctx.font = canvasFontStack(true, 21);
  ctx.fillText('PRICHAKA (CONSULTANT)', boxX + 22, y + 32);

  ctx.fillStyle = '#201A17';
  ctx.font = canvasFontStack(true, 26);
  ctx.fillText(rx.prichakaName.trim() || '—', boxX + 22, y + 66);

  ctx.fillStyle = '#62534A';
  ctx.font = canvasFontStack(false, 20);
  const nakStr = rx.nakshatraRashi.trim() ? `Janma Nakshatra / Rashi: ${rx.nakshatraRashi.trim()}` : 'Janma Nakshatra / Rashi: —';
  ctx.fillText(nakStr, boxX + 22, y + 98);

  ctx.textAlign = 'right';
  ctx.fillStyle = '#4D1514';
  ctx.font = canvasFontStack(true, 20);
  ctx.fillText('DATE', boxX + boxW - 22, y + 32);
  ctx.fillStyle = '#201A17';
  ctx.font = canvasFontStack(true, 24);
  ctx.fillText(rx.consultationDate || new Date().toISOString().slice(0, 10), boxX + boxW - 22, y + 64);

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

  const activeLang = getActiveAppLang();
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
  if (h.name && h.name.trim()) rx.prichakaName = h.name.trim();
  if (h.nakshatraRashiSummary) rx.nakshatraRashi = h.nakshatraRashiSummary;
  rx.fatherName = h.fatherName || '';
  rx.motherName = h.motherName || '';
  rx.gotra = h.gotra || '';
  rx.genderId = h.genderId || 'UNSPECIFIED';
  rx.birthDateIso = h.birthDateIso || new Date().toISOString().slice(0, 10);
  rx.birthTime = h.birthTime || '06:30';
  rx.birthPlace = h.birthPlace ? { ...h.birthPlace } : getEffectiveRxLocation(rx);
  rx.useParchment = h.useParchment !== false;
  // Auto-enable One-Page Horoscope when birth details are loaded
  rx.includeHoroscope = true;
  state.pdfStatus = `Loaded birth chart for ${rx.prichakaName || 'Prichaka'} (${rx.birthDateIso} · ${rx.birthTime} · ${rx.birthPlace.name}). One-Page Horoscope enabled.`;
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

async function generatePrescriptionPdf() {
  if (!state.authorized || state.generatingPdf) return;
  const rx = state.prescription;
  const hasBirth = hasRxBirthDetails(rx);
  const wantHoroscope = Boolean(rx.includeHoroscope);
  const wantAshtakavarga = Boolean(rx.includeAshtakavarga);

  if ((wantHoroscope || wantAshtakavarga) && !hasBirth) {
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

  try {
    const [{ PDFDocument }] = await Promise.all([import(PDF_LIB_CDN)]);
    const merged = await PDFDocument.create();
    const A4_W = 595.28;
    const A4_H = 841.89;
    const activeLang = (window.ArunodayaAppBridge && window.ArunodayaAppBridge.getLang()) || 'en';
    const avMod = window.ArunodayaAshtakavarga;

    let patrikaData = null;
    if (wantHoroscope || wantAshtakavarga) {
      patrikaData = buildRxPatrikaData();
    }

    // 1. One-Page Horoscope (if checked)
    if (wantHoroscope && patrikaData) {
      if (!avMod || typeof avMod.renderHoroscopeCanvas !== 'function') {
        throw new Error('Horoscope canvas renderer is not loaded.');
      }
      state.pdfStatus = 'Rendering 1/4: One-Page Horoscope...';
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

    // 2. Ashtakavarga Page (SAV & BAV) (if checked)
    if (wantAshtakavarga && patrikaData) {
      if (!avMod || typeof avMod.calculateFromPatrika !== 'function' || typeof avMod.renderAshtakavargaCanvas !== 'function') {
        throw new Error('Ashtakavarga module is not loaded.');
      }
      state.pdfStatus = 'Rendering 2/4: Ashtakavarga (SAV & BAV)...';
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

    // 3. Parihara Prescription & Text Remedies
    state.pdfStatus = 'Rendering 3/4: Parihara Prescription pages...';
    rerenderIfActive();
    const coverPngs = await renderCoverPagesAsPngBytes();
    for (const pngBytes of coverPngs) {
      const img = await merged.embedPng(pngBytes);
      const page = merged.addPage([A4_W, A4_H]);
      page.drawImage(img, { x: 0, y: 0, width: A4_W, height: A4_H });
    }

    // 4. Attached R2-hosted Parihara PDFs
    const failedAttachments = [];
    for (let i = 0; i < rx.pdfItems.length; i += 1) {
      const att = rx.pdfItems[i];
      if (!isSafePdfUrl(att.pdf_url)) {
        failedAttachments.push(`${att.title} (invalid URL)`);
        continue;
      }
      state.pdfStatus = `Merging attached PDF ${i + 1} of ${rx.pdfItems.length}: ${att.title}...`;
      rerenderIfActive();

      try {
        const resp = await fetch(att.pdf_url, { mode: 'cors' });
        if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
        const bytes = await resp.arrayBuffer();
        const srcDoc = await PDFDocument.load(bytes, { ignoreEncryption: false });
        const copied = await merged.copyPages(srcDoc, srcDoc.getPageIndices());
        copied.forEach((p) => merged.addPage(p));
      } catch (err) {
        failedAttachments.push(`${att.title} (${err && err.message ? err.message : 'CORS / fetch failed'})`);
      }
    }

    merged.setTitle(sanitizeFilename(rx.prichakaName).replace(/\.pdf$/i, ''));
    merged.setCreator('Arunodaya Darpana');
    merged.setProducer('Arunodaya Darpana');

    const finalBytes = await merged.save();
    const filename = sanitizeFilename(rx.prichakaName);
    const blob = new Blob([finalBytes], { type: 'application/pdf' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = filename;
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 10000);

    if (failedAttachments.length) {
      state.pdfStatus = `Downloaded ${filename} (${merged.getPageCount()} pages), but could not merge: ${failedAttachments.join('; ')}. (Verify Cloudflare R2 CORS allows GET.)`;
      state.pdfStatusTone = 'error';
    } else {
      state.pdfStatus = `Generated and downloaded ${filename} (${merged.getPageCount()} pages).`;
      state.pdfStatusTone = 'ok';
    }
  } catch (err) {
    state.pdfStatus = `PDF generation failed: ${err && err.message ? err.message : 'Unknown error'}`;
    state.pdfStatusTone = 'error';
  } finally {
    state.generatingPdf = false;
    rerenderIfActive();
  }
}

// ---------- UI Rendering ----------
function renderDrawerHtml() {
  if (!state.drawerOpen) return '';
  const f = state.drawerForm;
  const csv = state.csvImport;
  const allCats = getAllCategories();
  const catOptions = allCats.map((c) => `<option value="${esc(c)}" ${f.category === c ? 'selected' : ''}>${esc(c)}</option>`).join('');
  const langOptions = LANGUAGES.map((l) => `<option value="${esc(l.code)}" ${f.language === l.code ? 'selected' : ''}>${esc(l.label)}</option>`).join('');

  const rows = state.repository.map((item) => `
    <div class="parihara-manage-row">
      <div class="parihara-manage-meta">
        <strong>${esc(item.title)}</strong>
        <div class="row" style="gap:6px;flex-wrap:wrap;margin-top:4px">
          <span class="badge ${item.type === 'pdf' ? 'badge-warn' : 'badge-ok'}">${item.type === 'pdf' ? 'PDF' : 'Text'}</span>
          <span class="tag-chip">${esc(item.category)}</span>
          <span class="tag-chip">${esc(langLabel(item.language))}</span>
          ${item.tags.slice(0, 4).map((t) => `<span class="tag-chip tag-muted">#${esc(t)}</span>`).join('')}
        </div>
      </div>
      <div class="row" style="gap:6px">
        <button type="button" class="btn-outline parihara-sm-btn" data-rx-edit="${esc(item.id)}">Edit</button>
        <button type="button" class="btn-outline parihara-sm-btn parihara-danger-btn" data-rx-delete="${esc(item.id)}">Delete</button>
      </div>
    </div>
  `).join('');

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
          <div class="row between" style="margin-bottom:6px">
            <strong>Saved Remedies (${state.repository.length})</strong>
            <button type="button" id="rxRefreshRepo" class="btn-outline parihara-sm-btn">Refresh</button>
          </div>
          ${state.repoLoading ? '<p class="muted">Loading repository...</p>' : (rows || '<p class="muted">No Parihara entries yet. Add your first remedy above.</p>')}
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
  const filtered = filterRepository(state.repository, state.searchQuery, state.categoryFilter);

  const catChips = ['ALL', ...getAllCategories()].map((cat) => `
    <button type="button" class="btn-chip ${state.categoryFilter === cat ? 'active-chip' : ''}" data-rx-cat="${esc(cat)}">${cat === 'ALL' ? 'All' : esc(cat)}</button>
  `).join('');

  const resultsHtml = state.repoLoading
    ? '<p class="muted">Loading Parihara repository...</p>'
    : state.repoError
      ? `<div class="parihara-alert is-error">${esc(state.repoError)}</div>`
      : filtered.length
        ? filtered.map((item) => {
          const previewConverted = item.type === 'text' && item.text_content
            ? convertPariharaText(item.text_content, item.language, activeLang)
            : '';
          const convBadge = item.type === 'text'
            ? getConversionBadgeText(item.text_content, item.language, activeLang)
            : '';
          return `
          <div class="parihara-item">
            <div class="parihara-item-main">
              <div class="row" style="gap:6px;flex-wrap:wrap">
                <strong>${esc(item.title)}</strong>
                <span class="badge ${item.type === 'pdf' ? 'badge-warn' : 'badge-ok'}">${item.type === 'pdf' ? 'PDF' : 'Text'}</span>
                ${convBadge ? `<span class="tag-chip">${esc(convBadge)}</span>` : ''}
              </div>
              <div class="row" style="gap:6px;flex-wrap:wrap;margin-top:4px">
                <span class="tag-chip">${esc(item.category)}</span>
                <span class="tag-chip">${esc(langLabel(item.language))}</span>
                ${item.tags.map((t) => `<span class="tag-chip tag-muted">#${esc(t)}</span>`).join('')}
              </div>
              ${previewConverted ? `<p class="parihara-snippet">${esc(previewConverted.slice(0, 140))}${previewConverted.length > 140 ? '…' : ''}</p>` : ''}
            </div>
            <div class="parihara-item-actions">
              ${item.type === 'pdf' && isSafePdfUrl(item.pdf_url) ? `<button type="button" class="btn-outline parihara-sm-btn" data-rx-preview="${esc(item.pdf_url)}">Preview</button>` : ''}
              <button type="button" class="btn-primary parihara-sm-btn" data-rx-insert="${esc(item.id)}">Insert</button>
            </div>
          </div>
        `;
        }).join('')
        : '<p class="muted">No matching remedies found. Try another search or add a new Parihara.</p>';

  const textItemsHtml = rx.textItems.map((it, idx) => {
    const isManual = it.customContent !== null && it.customContent !== undefined;
    const rawSrc = it.sourceContent !== undefined ? it.sourceContent : (it.text_content || '');
    const srcScript = it.sourceScript || it.language || 'en';
    const displayText = getPrescribedDisplayText(it, activeLang);
    const convBadge = !isManual ? getConversionBadgeText(rawSrc, srcScript, activeLang) : '';
    const canReset = Boolean(rawSrc);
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
        <div class="row between" style="gap:8px;align-items:center">
          <span class="row" style="gap:6px;flex-wrap:wrap">
            <span>Remedy Instructions</span>
            ${convBadge ? `<span class="tag-chip">${esc(convBadge)}</span>` : ''}
            <span class="tag-chip tag-muted ${isManual && canReset ? '' : 'hidden'}" data-rx-custom-badge="${esc(it.uid)}">Custom edit</span>
          </span>
          ${canReset ? `<button type="button" class="link-btn ${isManual ? '' : 'hidden'}" data-rx-treset="${esc(it.uid)}">Reset to app language</button>` : ''}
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

  container.innerHTML = `
    <div class="card">
      <div class="row between" style="gap:10px;align-items:flex-start">
        <div>
          <h2 style="margin:0 0 4px">Parihara Repository &amp; Prescription</h2>
          <div class="muted">Authorized practitioner workspace · ${esc(state.userEmail)}</div>
        </div>
        <div class="row" style="gap:8px">
          <button type="button" id="rxOpenDrawerBtn" class="btn-primary">Add / Manage Parihara</button>
        </div>
      </div>
    </div>

    <div class="card">
      <div class="row between" style="margin-bottom:8px">
        <h3 style="margin:0">Prichaka Prescription Details</h3>
        <button type="button" id="rxEditAstroBtn" class="link-btn">Edit Default Details</button>
      </div>
      <div class="grid-2">
        <label class="field">Prichaka Name
          <input type="text" id="rxPrichakaName" class="input" value="${esc(rx.prichakaName)}" placeholder="Enter consultant name" />
        </label>
        <label class="field">Janma Nakshatra / Rashi (optional)
          <input type="text" id="rxNakshatraRashi" class="input" value="${esc(rx.nakshatraRashi)}" placeholder="e.g. Rohini / Vrishabha" />
        </label>
        <label class="field">Consultation Date
          <input type="date" id="rxDate" class="input" value="${esc(rx.consultationDate)}" />
        </label>
        <div class="field">
          <span>Astrologer Header</span>
          <div class="parihara-astro-box">
            <span>${esc(astroSummary)}</span>
            <label class="row" style="gap:8px;margin-top:6px;font-weight:500;cursor:pointer">
              <input type="checkbox" id="rxIncludeAstro" ${rx.includeAstrologer ? 'checked' : ''} />
              Include Astrologer Details in PDF
            </label>
          </div>
        </div>
      </div>

      <div class="rx-birth-box">
        <div class="rx-birth-header">
          <div>
            <strong style="color:var(--maroon);font-size:0.88rem">Optional Birth Chart Link (for Horoscope &amp; Ashtakavarga)</strong>
            <div class="muted" style="font-size:0.77rem">${hasRxBirthDetails(rx) ? `Linked: ${esc(rx.birthDateIso)} · ${esc(rx.birthTime)} · ${esc(rx.birthPlace.name)}` : 'Load your active horoscope or enter birth details below.'}</div>
          </div>
          <button type="button" id="rxLoadHoroscopeBtn" class="btn-outline parihara-sm-btn">Load from Active Horoscope</button>
        </div>
        <div class="grid-2">
          <label class="field">Birth Date (optional)
            <input type="date" id="rxBirthDate" class="input" value="${esc(rx.birthDateIso)}" />
          </label>
          <label class="field">Birth Time (1-min precision)
            <input type="time" id="rxBirthTime" class="input" step="60" value="${esc(rx.birthTime || '06:30')}" />
          </label>
        </div>
        <div class="loc-combobox" style="margin-top:8px">
          <label class="field">Birth Location (search city/town worldwide)
            <input type="text" id="rxPlaceSearch" class="input" autocomplete="off" value="${esc(rx.birthPlace ? rx.birthPlace.name : '')}" placeholder="Search e.g. Bengaluru, Udupi, Tirupati, London..." />
          </label>
          ${rx.birthPlace ? `<div class="muted" style="font-size:0.76rem;margin-top:4px">📍 ${esc(rx.birthPlace.name)} (${esc(Number(rx.birthPlace.latitude).toFixed(4))}, ${esc(Number(rx.birthPlace.longitude).toFixed(4))}, UTC${Number(rx.birthPlace.tzOffsetHours) >= 0 ? '+' : ''}${esc(rx.birthPlace.tzOffsetHours)})</div>` : ''}
          <div id="rxPlaceResults" class="loc-suggestions"></div>
        </div>
      </div>
    </div>

    <div class="card">
      <div class="row between" style="margin-bottom:8px">
        <h3 style="margin:0">Search &amp; Insert Remedies</h3>
        <span class="muted">${filtered.length} of ${state.repository.length}</span>
      </div>
      <input type="search" id="rxSearchInput" class="input" value="${esc(state.searchQuery)}" placeholder="Search by title, category, or tag (e.g. Shani, Health, Rohini)..." />
      <div class="preset-row" style="margin-top:8px">${catChips}</div>
      <div id="rxSearchResults" class="parihara-results">${resultsHtml}</div>
    </div>

    <div class="card">
      <div class="row between" style="margin-bottom:8px">
        <h3 style="margin:0">Prescribed Text Remedies (${rx.textItems.length})</h3>
        <button type="button" id="rxAddCustomBtn" class="btn-outline parihara-sm-btn">+ Custom Remedy</button>
      </div>
      ${textItemsHtml || '<p class="muted">Click <strong>Insert</strong> on any text remedy above to add and customize it here.</p>'}
      <label class="field" style="margin-top:10px">General Guidance / Closing Note (optional)
        <textarea id="rxGeneralNotes" class="input parihara-textarea" rows="2" placeholder="Optional overall advice shown on the prescription cover page...">${esc(rx.generalNotes)}</textarea>
      </label>
    </div>

    <div class="card">
      <h3 style="margin:0 0 8px">Attached Parihara PDFs (${rx.pdfItems.length})</h3>
      ${pdfItemsHtml || '<p class="muted">Click <strong>Insert</strong> on any PDF remedy above to merge its pages after the A4 cover sheet.</p>'}
    </div>

    <div class="card">
      <div class="rx-include-box">
        <label class="rx-include-row">
          <input type="checkbox" id="rxIncludeHoroscope" ${rx.includeHoroscope ? 'checked' : ''} />
          <span>Include One-Page Horoscope
            <span class="rx-include-sub">${hasRxBirthDetails(rx) ? `Ready: ${esc(rx.birthDateIso)} · ${esc(rx.birthTime)} · ${esc(rx.birthPlace.name)}` : 'Auto-enabled when you load or enter birth details above.'}</span>
          </span>
        </label>
        <label class="rx-include-row">
          <input type="checkbox" id="rxIncludeAshtakavarga" ${rx.includeAshtakavarga ? 'checked' : ''} />
          <span>Include Ashtakavarga (SAV &amp; BAV)
            <span class="rx-include-sub">Dedicated A4 page highlighting high-bindu houses (≥ 30) and low-bindu houses (&lt; 25) plus 7-planet BAV table.</span>
          </span>
        </label>
        <div class="rx-order-pills">
          <span>PDF Order:</span>
          ${rx.includeHoroscope ? '<span class="rx-order-pill">1. Horoscope</span>' : ''}
          ${rx.includeAshtakavarga ? '<span class="rx-order-pill">2. Ashtakavarga</span>' : ''}
          <span class="rx-order-pill">Prescription</span>
          ${rx.pdfItems.length ? `<span class="rx-order-pill">${rx.pdfItems.length} Attached PDF${rx.pdfItems.length > 1 ? 's' : ''}</span>` : ''}
        </div>
      </div>
      ${state.pdfStatus ? `<div class="parihara-alert ${state.pdfStatusTone === 'error' ? 'is-error' : state.pdfStatusTone === 'ok' ? 'is-ok' : ''}" style="margin-bottom:10px">${esc(state.pdfStatus)}</div>` : ''}
      <div class="row between" style="gap:10px">
        <div class="muted">Exports as <strong>${esc(sanitizeFilename(rx.prichakaName))}</strong></div>
        <button type="button" id="rxGeneratePdfBtn" class="btn-gold" ${state.generatingPdf ? 'disabled' : ''}>${state.generatingPdf ? 'Generating PDF…' : 'Generate Prescription PDF'}</button>
      </div>
    </div>

    ${renderDrawerHtml()}
    ${renderCsvPreviewModalHtml()}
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

  const bindText = (id, setter) => {
    const el = container.querySelector(id);
    if (el) el.oninput = () => setter(el.value);
  };
  bindText('#rxPrichakaName', (v) => { state.prescription.prichakaName = v; });
  bindText('#rxNakshatraRashi', (v) => { state.prescription.nakshatraRashi = v; });
  bindText('#rxDate', (v) => { state.prescription.consultationDate = v; });
  bindText('#rxGeneralNotes', (v) => { state.prescription.generalNotes = v; });

  const incAstro = container.querySelector('#rxIncludeAstro');
  if (incAstro) incAstro.onchange = () => { state.prescription.includeAstrologer = incAstro.checked; };

  const loadHpBtn = container.querySelector('#rxLoadHoroscopeBtn');
  if (loadHpBtn) loadHpBtn.onclick = loadFromActiveHoroscope;

  const birthDateEl = container.querySelector('#rxBirthDate');
  if (birthDateEl) birthDateEl.onchange = () => {
    state.prescription.birthDateIso = birthDateEl.value;
    if (birthDateEl.value && !state.prescription.birthPlace) {
      state.prescription.birthPlace = getEffectiveRxLocation(state.prescription);
    }
    if (hasRxBirthDetails(state.prescription)) {
      state.prescription.includeHoroscope = true;
    }
    renderView(container);
  };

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

  container.querySelectorAll('[data-rx-cat]').forEach((btn) => {
    btn.onclick = () => {
      state.categoryFilter = btn.dataset.rxCat || 'ALL';
      renderView(container);
    };
  });

  container.querySelectorAll('[data-rx-insert]').forEach((btn) => {
    btn.onclick = () => {
      const item = state.repository.find((r) => r.id === btn.dataset.rxInsert);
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
    };
  });

  container.querySelectorAll('[data-rx-treset]').forEach((btn) => {
    btn.onclick = () => {
      const uid = btn.dataset.rxTreset;
      const item = state.prescription.textItems.find((t) => t.uid === uid);
      if (item) {
        item.customContent = null;
        renderView(container);
      }
    };
  });

  container.querySelectorAll('[data-rx-tremove]').forEach((btn) => {
    btn.onclick = () => {
      state.prescription.textItems = state.prescription.textItems.filter((t) => t.uid !== btn.dataset.rxTremove);
      renderView(container);
    };
  });

  container.querySelectorAll('[data-rx-tmove]').forEach((btn) => {
    btn.onclick = () => {
      moveItem(state.prescription.textItems, Number(btn.dataset.rxIdx), Number(btn.dataset.rxTmove));
      renderView(container);
    };
  });

  container.querySelectorAll('[data-rx-premove]').forEach((btn) => {
    btn.onclick = () => {
      state.prescription.pdfItems = state.prescription.pdfItems.filter((p) => p.uid !== btn.dataset.rxPremove);
      renderView(container);
    };
  });

  container.querySelectorAll('[data-rx-pmove]').forEach((btn) => {
    btn.onclick = () => {
      moveItem(state.prescription.pdfItems, Number(btn.dataset.rxIdx), Number(btn.dataset.rxPmove));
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

wireModalButtons();
// Quietly restore an existing signed-in practitioner session if online.
// Makes zero Firestore reads when no user is signed in.
ensureFirebase().catch(() => { /* stay safely locked when offline */ });
