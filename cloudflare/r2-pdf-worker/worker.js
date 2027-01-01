/**
 * Arunodaya Darpana — Read-Only Cloudflare R2 PDF Library Worker
 *
 * Exposes two endpoints using a native R2 bucket binding (NO API keys required):
 *   GET /pdfs          -> Lists all .pdf objects in the bound R2 bucket as JSON
 *   GET /files/<key>   -> Streams a PDF directly from R2 with CORS headers
 *
 * Binding name expected in Cloudflare Dashboard -> Settings -> Bindings:
 *   Variable name: PARIHARA_PDFS   (Type: R2 Bucket)
 *
 * Optional Environment Variables (Settings -> Variables and Secrets):
 *   ALLOWED_ORIGIN   -> e.g. "https://ais-dev-...run.app" (defaults to "*")
 *   PDF_PREFIX       -> Optional folder prefix filter, e.g. "parihara/"
 *   PUBLIC_BASE_URL  -> Optional public domain/r2.dev URL if you prefer not to proxy /files/
 *   READ_TOKEN       -> Optional secret token required on GET /pdfs (via Bearer or X-R2-Token)
 */

function corsHeaders(env, originHeader) {
  const configured = String(env.ALLOWED_ORIGIN || '*').trim();
  let allowOrigin = '*';
  if (configured && configured !== '*') {
    const allowedList = configured.split(',').map((s) => s.trim()).filter(Boolean);
    if (originHeader && allowedList.includes(originHeader)) {
      allowOrigin = originHeader;
    } else if (allowedList.length > 0) {
      allowOrigin = allowedList[0];
    }
  }
  return {
    'Access-Control-Allow-Origin': allowOrigin,
    'Access-Control-Allow-Methods': 'GET, HEAD, OPTIONS',
    'Access-Control-Allow-Headers': 'Content-Type, Authorization, X-R2-Token',
    'Access-Control-Max-Age': '86400',
    'Vary': 'Origin'
  };
}

function jsonResponse(body, status, headers) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      ...headers,
      'Content-Type': 'application/json; charset=utf-8',
      'Cache-Control': status === 200 ? 'public, max-age=60' : 'no-store'
    }
  });
}

function encodeR2KeyForUrl(key) {
  return String(key || '')
    .split('/')
    .map((segment) => encodeURIComponent(segment))
    .join('/');
}

function humanizeTitleFromKey(key) {
  const filename = String(key || '').split('/').pop() || key;
  return filename
    .replace(/\.pdf$/i, '')
    .replace(/[_-]+/g, ' ')
    .replace(/\s+/g, ' ')
    .trim() || 'Untitled PDF';
}

function inferCategoryFromKey(key) {
  const parts = String(key || '').split('/').filter(Boolean);
  if (parts.length < 2) return 'General';
  return parts[0]
    .replace(/[_-]+/g, ' ')
    .replace(/\s+/g, ' ')
    .trim() || 'General';
}

function isSafePdfKey(key) {
  if (!key || key.includes('..') || key.includes('\\') || key.startsWith('/')) return false;
  return /\.pdf$/i.test(key);
}

function constantTimeEquals(a, b) {
  if (typeof a !== 'string' || typeof b !== 'string' || a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i += 1) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

function isAuthorizedRead(request, env) {
  const required = String(env.READ_TOKEN || '').trim();
  if (!required) return true;
  const authHeader = request.headers.get('Authorization') || '';
  const bearer = authHeader.toLowerCase().startsWith('bearer ') ? authHeader.slice(7).trim() : '';
  const tokenHeader = (request.headers.get('X-R2-Token') || '').trim();
  return (bearer && constantTimeEquals(bearer, required)) ||
    (tokenHeader && constantTimeEquals(tokenHeader, required));
}

async function listAllPdfs(bucket, prefix, baseOrigin, publicBaseOverride) {
  const items = [];
  let cursor;
  const normalizedOverride = String(publicBaseOverride || '').trim().replace(/\/+$/, '');

  do {
    const listed = await bucket.list({
      prefix: prefix || undefined,
      cursor,
      limit: 1000
    });
    for (const obj of listed.objects || []) {
      const key = String(obj.key || '');
      if (!isSafePdfKey(key)) continue;
      const encoded = encodeR2KeyForUrl(key);
      const url = normalizedOverride
        ? `${normalizedOverride}/${encoded}`
        : `${baseOrigin}/files/${encoded}`;
      const category = inferCategoryFromKey(key);
      const customMeta = obj.customMetadata || {};
      items.push({
        key,
        title: String(customMeta.title || '').trim() || humanizeTitleFromKey(key),
        category: String(customMeta.category || '').trim() || category,
        language: String(customMeta.language || '').trim() || 'en',
        tags: customMeta.tags
          ? String(customMeta.tags).split(',').map((t) => t.trim().toLowerCase()).filter(Boolean)
          : [],
        url,
        size: Number(obj.size || 0),
        uploadedAt: obj.uploaded ? new Date(obj.uploaded).toISOString() : ''
      });
    }
    cursor = listed.truncated ? listed.cursor : undefined;
  } while (cursor);

  items.sort((a, b) => a.title.localeCompare(b.title));
  return items;
}

export default {
  async fetch(request, env) {
    const originHeader = request.headers.get('Origin') || '';
    const cors = corsHeaders(env, originHeader);
    const url = new URL(request.url);
    const pathname = url.pathname;

    if (request.method === 'OPTIONS') {
      return new Response(null, { status: 204, headers: cors });
    }

    if (request.method !== 'GET' && request.method !== 'HEAD') {
      return jsonResponse({ ok: false, error: 'Method not allowed' }, 405, cors);
    }

    if (!env.PARIHARA_PDFS) {
      return jsonResponse(
        { ok: false, error: 'R2 binding PARIHARA_PDFS is missing. Add it under Worker Settings -> Bindings.' },
        500,
        cors
      );
    }

    if (pathname === '/' || pathname === '/health') {
      return jsonResponse({ ok: true, service: 'arunodaya-r2-pdf-library', endpoints: ['/pdfs', '/files/<key>'] }, 200, cors);
    }

    if (pathname === '/pdfs') {
      if (!isAuthorizedRead(request, env)) {
        return jsonResponse({ ok: false, error: 'Unauthorized' }, 401, cors);
      }
      try {
        const prefix = String(url.searchParams.get('prefix') || env.PDF_PREFIX || '').trim().replace(/^\/+/, '');
        const items = await listAllPdfs(env.PARIHARA_PDFS, prefix, url.origin, env.PUBLIC_BASE_URL);
        return jsonResponse(
          {
            ok: true,
            count: items.length,
            prefix,
            baseUrl: String(env.PUBLIC_BASE_URL || `${url.origin}/files`).replace(/\/+$/, ''),
            items
          },
          200,
          cors
        );
      } catch (err) {
        return jsonResponse(
          { ok: false, error: err && err.message ? err.message : 'Failed to list R2 bucket' },
          500,
          cors
        );
      }
    }

    if (pathname.startsWith('/files/')) {
      const encodedKey = pathname.slice('/files/'.length);
      let key;
      try {
        key = decodeURIComponent(encodedKey);
      } catch {
        return jsonResponse({ ok: false, error: 'Invalid PDF key encoding' }, 400, cors);
      }
      if (!isSafePdfKey(key)) {
        return jsonResponse({ ok: false, error: 'Invalid PDF key' }, 400, cors);
      }
      const object = request.method === 'HEAD'
        ? await env.PARIHARA_PDFS.head(key)
        : await env.PARIHARA_PDFS.get(key);
      if (!object) {
        return jsonResponse({ ok: false, error: `PDF not found: ${key}` }, 404, cors);
      }
      const headers = new Headers(cors);
      headers.set('Content-Type', 'application/pdf');
      headers.set('Cache-Control', 'public, max-age=3600');
      headers.set('Content-Disposition', `inline; filename="${key.split('/').pop().replace(/["\r\n]/g, '')}"`);
      if (object.httpEtag) headers.set('ETag', object.httpEtag);
      if (typeof object.size === 'number') headers.set('Content-Length', String(object.size));
      return new Response(request.method === 'HEAD' ? null : object.body, { status: 200, headers });
    }

    return jsonResponse({ ok: false, error: 'Not found' }, 404, cors);
  }
};
