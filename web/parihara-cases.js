/**
 * Arunodaya Darpana — Practitioner Case Management (Firestore Layer)
 * Collections:
 *   - parihara_cases/{caseDocId}
 *   - parihara_cases/{caseDocId}/revisions/{versionKey}  (append-only immutable snapshots)
 *   - case_key_counters/{RAW_SLUG}-{OPEN_YYYYMM}        (transactional collision counter)
 */

import {
  applyCollisionSuffix,
  formatBaseCaseKey,
  formatDisplayId,
  formatVersionKey,
  isoToDdMmYyyy,
  isoToYm,
  sanitizePart1Override,
  sanitizePhoneLast4
} from './case-id.js';
import { detectSourceScript } from './script-converter.js';

export const CASES_COL = 'parihara_cases';
export const REVISIONS_SUBCOL = 'revisions';
export const COUNTERS_COL = 'case_key_counters';
export const CASES_PAGE_SIZE = 25;

export const CASE_STATUSES = [
  { id: 'active', label: 'Active' },
  { id: 'follow_up', label: 'Follow-up' },
  { id: 'completed', label: 'Completed' },
  { id: 'archived', label: 'Archived' }
];

export function caseStatusLabel(status) {
  const found = CASE_STATUSES.find((s) => s.id === status);
  return found ? found.label : 'Active';
}

export function buildRevisionItemsSnapshot(textItems = [], pdfItems = []) {
  const out = [];
  for (const it of textItems) {
    const rawSrc = it.sourceContent !== undefined ? String(it.sourceContent) : String(it.text_content || '');
    const contentSnapshot = (it.customContent !== null && it.customContent !== undefined)
      ? String(it.customContent)
      : rawSrc;
    const detected = detectSourceScript(contentSnapshot);
    const sourceScript = String(it.sourceScript || it.language || detected || 'en').trim() || 'en';
    out.push({
      remedyId: String(it.sourceId || ''),
      title: String(it.title || 'Parihara').trim(),
      category: String(it.category || 'General').trim(),
      type: 'text',
      sourceScript,
      contentSnapshot,
      customJapa: String(it.repetitions || '').trim(),
      durationDays: String(it.durationDays || '').trim(),
      itemNotes: String(it.notes || '').trim()
    });
  }
  for (const p of pdfItems) {
    out.push({
      remedyId: String(p.sourceId || ''),
      title: String(p.title || 'Attached PDF').trim(),
      category: String(p.category || 'General').trim(),
      type: 'pdf',
      sourceScript: String(p.language || 'en').trim(),
      contentSnapshot: String(p.pdf_url || '').trim(),
      customJapa: '',
      durationDays: '',
      itemNotes: ''
    });
  }
  return out;
}

function buildSummaryTitles(items) {
  return items
    .map((it) => String(it.title || '').trim())
    .filter(Boolean)
    .slice(0, 5);
}

/**
 * Saves either a NEW case (transactional collision-safe counter) or an AMENDMENT
 * (immutable revision snapshot V{N+1}_{REV_YYYYMM} under existing caseDocId).
 */
export async function saveCaseRevision({
  fb,
  practitionerEmail,
  practitionerUid,
  loadedCase,      // null for new case, or header object when amending
  rawSlug,         // Part 1 slug (auto or practitioner override for new case)
  yajamanaName,
  prucchakaName,
  nakshatraRashi,
  dobIso,
  phoneLast4,
  visitDateIso,
  status,
  amendReason,
  deliveredLanguage,
  generalNotes,
  textItems,
  pdfItems,
  parentCaseId
}) {
  const { db, fsMod } = fb;
  const email = String(practitionerEmail || '').trim().toLowerCase();
  const uid = String(practitionerUid || '').trim();
  const trimmedName = String(yajamanaName || '').trim();
  if (!email) throw new Error('Practitioner access is restricted');
  if (!trimmedName) throw new Error('Please enter Yajamana Name to save this case.');

  const trimmedPrucchaka = String(prucchakaName || '').trim();
  const cleanPhone4 = sanitizePhoneLast4(phoneLast4);
  const safeVisitDate = /^\d{4}-\d{2}-\d{2}$/.test(String(visitDateIso || '').trim())
    ? String(visitDateIso).trim()
    : new Date().toISOString().slice(0, 10);
  const revYm = isoToYm(safeVisitDate);
  const items = buildRevisionItemsSnapshot(textItems, pdfItems);
  const summaryTitles = buildSummaryTitles(items);
  const validStatus = CASE_STATUSES.some((s) => s.id === status) ? status : 'active';
  const safeLang = String(deliveredLanguage || 'en').trim() || 'en';

  if (loadedCase && loadedCase.id) {
    // AMEND existing case: never touch case_key_counters; keep baseCaseKey & openYm locked
    const caseRef = fsMod.doc(db, CASES_COL, loadedCase.id);
    const result = await fsMod.runTransaction(db, async (tx) => {
      const snap = await tx.get(caseRef);
      if (!snap.exists()) {
        throw new Error('Case record was not found. Use "Start Fresh Case" to save a new record.');
      }
      const existing = snap.data() || {};
      const lockedSlug = existing.yajamanaSlug || loadedCase.yajamanaSlug;
      const lockedOpenYm = existing.openYm || loadedCase.openYm;
      const lockedBaseKey = existing.baseCaseKey || formatBaseCaseKey(lockedSlug, lockedOpenYm);
      const nextVersion = Math.max(1, Number(existing.currentVersion || loadedCase.currentVersion || 1)) + 1;
      const versionKey = formatVersionKey(nextVersion, revYm);
      const displayId = formatDisplayId(lockedSlug, lockedOpenYm, nextVersion, revYm);
      const revRef = fsMod.doc(db, CASES_COL, loadedCase.id, REVISIONS_SUBCOL, versionKey);
      const nowTs = fsMod.serverTimestamp();

      tx.set(revRef, {
        displayId,
        version: nextVersion,
        visitDate: safeVisitDate,
        revYm,
        amendReason: String(amendReason || '').trim(),
        deliveredLanguage: safeLang,
        nakshatraRashi: String(nakshatraRashi || '').trim(),
        notes: String(generalNotes || '').trim(),
        createdByEmail: email,
        createdAt: nowTs,
        items
      });

      const headerUpdate = {
        baseCaseKey: lockedBaseKey,
        yajamanaSlug: lockedSlug,
        openYm: lockedOpenYm,
        latestDisplayId: displayId,
        currentVersion: nextVersion,
        yajamanaName: trimmedName,
        yajamanaNameLower: trimmedName.toLowerCase(),
        prucchakaName: trimmedPrucchaka,
        prucchakaNameLower: trimmedPrucchaka.toLowerCase(),
        nakshatraRashi: String(nakshatraRashi || '').trim(),
        dob: String(dobIso || '').trim(),
        phoneLast4: cleanPhone4,
        status: validStatus,
        lastVisitDate: safeVisitDate,
        updatedAt: nowTs,
        practitionerEmail: email,
        practitionerUid: uid,
        remedyCount: items.length,
        summaryTitles
      };
      tx.update(caseRef, headerUpdate);

      return {
        caseDocId: loadedCase.id,
        baseCaseKey: lockedBaseKey,
        yajamanaSlug: lockedSlug,
        openYm: lockedOpenYm,
        currentVersion: nextVersion,
        versionKey,
        displayId,
        isAmendment: true
      };
    });
    return result;
  }

  // NEW case: transactional collision counter on case_key_counters/{RAW_SLUG}-{OPEN_YYYYMM}
  const cleanRawSlug = sanitizePart1Override(rawSlug) || 'YAJAMANA';
  const openYm = revYm;
  const counterKey = formatBaseCaseKey(cleanRawSlug, openYm);
  const counterRef = fsMod.doc(db, COUNTERS_COL, counterKey);
  const casesColRef = fsMod.collection(db, CASES_COL);
  const newCaseRef = fsMod.doc(casesColRef);

  const result = await fsMod.runTransaction(db, async (tx) => {
    const counterSnap = await tx.get(counterRef);
    const prevSeq = counterSnap.exists() ? Number(counterSnap.data().lastSeq || 0) : 0;
    const nextSeq = prevSeq + 1;
    const finalSlug = applyCollisionSuffix(cleanRawSlug, nextSeq);
    const baseCaseKey = formatBaseCaseKey(finalSlug, openYm);
    const versionKey = formatVersionKey(1, revYm);
    const displayId = formatDisplayId(finalSlug, openYm, 1, revYm);
    const revRef = fsMod.doc(db, CASES_COL, newCaseRef.id, REVISIONS_SUBCOL, versionKey);
    const nowTs = fsMod.serverTimestamp();

    tx.set(counterRef, {
      lastSeq: nextSeq,
      rawSlug: cleanRawSlug,
      openYm,
      updatedAt: nowTs
    }, { merge: true });

    const headerDoc = {
      baseCaseKey,
      yajamanaSlug: finalSlug,
      openYm,
      latestDisplayId: displayId,
      currentVersion: 1,
      yajamanaName: trimmedName,
      yajamanaNameLower: trimmedName.toLowerCase(),
      prucchakaName: trimmedPrucchaka,
      prucchakaNameLower: trimmedPrucchaka.toLowerCase(),
      nakshatraRashi: String(nakshatraRashi || '').trim(),
      dob: String(dobIso || '').trim(),
      phoneLast4: cleanPhone4,
      status: validStatus,
      lastVisitDate: safeVisitDate,
      createdAt: nowTs,
      updatedAt: nowTs,
      practitionerEmail: email,
      practitionerUid: uid,
      parentCaseId: String(parentCaseId || '').trim(),
      remedyCount: items.length,
      summaryTitles
    };

    tx.set(newCaseRef, headerDoc);
    tx.set(revRef, {
      displayId,
      version: 1,
      visitDate: safeVisitDate,
      revYm,
      amendReason: String(amendReason || '').trim() || 'Initial consultation',
      deliveredLanguage: safeLang,
      nakshatraRashi: String(nakshatraRashi || '').trim(),
      notes: String(generalNotes || '').trim(),
      createdByEmail: email,
      createdAt: nowTs,
      items
    });

    return {
      caseDocId: newCaseRef.id,
      baseCaseKey,
      yajamanaSlug: finalSlug,
      openYm,
      currentVersion: 1,
      versionKey,
      displayId,
      isAmendment: false
    };
  });
  return result;
}

/**
 * Fetches a paginated page of `parihara_cases` sorted by `updatedAt DESC`.
 * Optional `statusFilter` ('ALL' or one of active/follow_up/completed/archived).
 */
export async function fetchCasesPage({ fb, statusFilter = 'ALL', lastDoc = null, pageSize = CASES_PAGE_SIZE }) {
  const { db, fsMod } = fb;
  const colRef = fsMod.collection(db, CASES_COL);
  const constraints = [];
  if (statusFilter && statusFilter !== 'ALL') {
    constraints.push(fsMod.where('status', '==', statusFilter));
  }
  constraints.push(fsMod.orderBy('updatedAt', 'desc'));
  if (lastDoc) {
    constraints.push(fsMod.startAfter(lastDoc));
  }
  constraints.push(fsMod.limit(pageSize));
  const q = fsMod.query(colRef, ...constraints);
  const snap = await fsMod.getDocs(q);
  const cases = [];
  snap.forEach((docSnap) => {
    const d = docSnap.data() || {};
    cases.push({
      id: docSnap.id,
      baseCaseKey: String(d.baseCaseKey || ''),
      yajamanaSlug: String(d.yajamanaSlug || ''),
      openYm: String(d.openYm || ''),
      latestDisplayId: String(d.latestDisplayId || ''),
      currentVersion: Number(d.currentVersion || 1),
      yajamanaName: String(d.yajamanaName || ''),
      yajamanaNameLower: String(d.yajamanaNameLower || ''),
      prucchakaName: String(d.prucchakaName || ''),
      prucchakaNameLower: String(d.prucchakaNameLower || ''),
      nakshatraRashi: String(d.nakshatraRashi || ''),
      dob: String(d.dob || ''),
      phoneLast4: String(d.phoneLast4 || ''),
      status: String(d.status || 'active'),
      lastVisitDate: String(d.lastVisitDate || ''),
      updatedAtMillis: d.updatedAt && typeof d.updatedAt.toMillis === 'function' ? d.updatedAt.toMillis() : 0,
      practitionerEmail: String(d.practitionerEmail || ''),
      practitionerUid: String(d.practitionerUid || ''),
      parentCaseId: String(d.parentCaseId || ''),
      remedyCount: Number(d.remedyCount || 0),
      summaryTitles: Array.isArray(d.summaryTitles) ? d.summaryTitles.map(String) : []
    });
  });
  const nextCursor = snap.docs.length === pageSize ? snap.docs[snap.docs.length - 1] : null;
  return { cases, nextCursor, hasMore: snap.docs.length === pageSize };
}

/**
 * Fetches all immutable revisions for a given case, ordered newest version first.
 */
export async function fetchCaseRevisions({ fb, caseDocId }) {
  const { db, fsMod } = fb;
  const revCol = fsMod.collection(db, CASES_COL, caseDocId, REVISIONS_SUBCOL);
  const q = fsMod.query(revCol, fsMod.orderBy('version', 'desc'));
  const snap = await fsMod.getDocs(q);
  const revisions = [];
  snap.forEach((docSnap) => {
    const d = docSnap.data() || {};
    revisions.push({
      versionKey: docSnap.id,
      displayId: String(d.displayId || ''),
      version: Number(d.version || 1),
      visitDate: String(d.visitDate || ''),
      revYm: String(d.revYm || ''),
      amendReason: String(d.amendReason || ''),
      deliveredLanguage: String(d.deliveredLanguage || 'en'),
      nakshatraRashi: String(d.nakshatraRashi || ''),
      notes: String(d.notes || ''),
      createdByEmail: String(d.createdByEmail || ''),
      createdAtMillis: d.createdAt && typeof d.createdAt.toMillis === 'function' ? d.createdAt.toMillis() : 0,
      items: Array.isArray(d.items) ? d.items.map((it) => ({
        remedyId: String(it.remedyId || ''),
        title: String(it.title || 'Parihara'),
        category: String(it.category || 'General'),
        type: String(it.type || 'text'),
        sourceScript: String(it.sourceScript || 'en'),
        contentSnapshot: String(it.contentSnapshot || ''),
        customJapa: String(it.customJapa || ''),
        durationDays: String(it.durationDays || ''),
        itemNotes: String(it.itemNotes || '')
      })) : []
    });
  });
  return revisions;
}

export async function updateCaseStatus({ fb, caseDocId, newStatus }) {
  const { db, fsMod } = fb;
  const validStatus = CASE_STATUSES.some((s) => s.id === newStatus) ? newStatus : 'active';
  const ref = fsMod.doc(db, CASES_COL, caseDocId);
  await fsMod.updateDoc(ref, {
    status: validStatus,
    updatedAt: fsMod.serverTimestamp()
  });
  return validStatus;
}

/**
 * Client-side filter matching baseCaseKey, latestDisplayId, yajamanaNameLower,
 * prucchakaNameLower, openYm, or phoneLast4.
 */
export function filterCasesLocally(cases, query) {
  const q = String(query || '').trim().toLowerCase();
  if (!q) return cases;
  return cases.filter((c) => (
    c.baseCaseKey.toLowerCase().includes(q)
    || c.latestDisplayId.toLowerCase().includes(q)
    || c.yajamanaNameLower.includes(q)
    || c.prucchakaNameLower.includes(q)
    || c.openYm.includes(q)
    || c.phoneLast4.includes(q)
    || c.summaryTitles.some((t) => t.toLowerCase().includes(q))
  ));
}

/**
 * Builds a privacy-safe WhatsApp share message stamped with displayId & visitDate.
 * Never includes DOB, phone digits, or private practitioner notes unless entered in general notes.
 */
export function buildWhatsAppCaseSummary({
  displayId,
  yajamanaName,
  visitDateIso,
  nakshatraRashi,
  items = [],
  generalNotes = ''
}) {
  const lines = ['*Arunodaya Darpana — Parihara Prescription*'];
  if (displayId) lines.push(`Case ID: *${displayId}*`);
  if (yajamanaName) lines.push(`Yajamana: ${yajamanaName}`);
  if (visitDateIso) lines.push(`Visit Date: ${isoToDdMmYyyy(visitDateIso)}`);
  if (nakshatraRashi) lines.push(`Nakshatra / Rashi: ${nakshatraRashi}`);
  if (items.length) {
    lines.push('');
    lines.push('*Prescribed Remedies:*');
    items.forEach((it, idx) => {
      const meta = [it.customJapa || it.repetitions, it.durationDays].filter(Boolean).join(' · ');
      lines.push(`${idx + 1}. ${it.title}${meta ? ` (${meta})` : ''}`);
    });
  }
  if (generalNotes && generalNotes.trim()) {
    lines.push('');
    lines.push(generalNotes.trim());
  }
  lines.push('');
  lines.push('— Arunodaya Darpana');
  return lines.join('\n');
}
