# Arunodaya Darpana — Cloudflare R2 PDF Library Worker

This tiny read-only Worker lets Arunodaya Darpana automatically discover and merge PDFs stored in your Cloudflare R2 bucket—without putting any R2 API keys or secrets in the web or Android app.

## 1. Create the Worker (Cloudflare Dashboard — 2 minutes)
1. Open **Cloudflare Dashboard → Workers & Pages → Create → Create Worker**.
2. Name it e.g. `arunodaya-r2-pdf-library` and click **Deploy**.
3. Click **Edit code**, replace the template with `worker.js`, and click **Deploy**.

## 2. Bind Your Existing R2 Bucket
1. Open your Worker → **Settings → Bindings → Add → R2 bucket**.
2. **Variable name:** `PARIHARA_PDFS` *(exact spelling)*
3. **R2 bucket:** choose the bucket holding your Parihara PDFs.
4. Click **Save / Deploy**.

## 3. Connect It in Arunodaya Darpana
1. Copy your Worker URL (e.g. `https://arunodaya-r2-pdf-library.<your-subdomain>.workers.dev`).
2. Test `https://<your-worker-url>/pdfs` in your browser—you should see JSON listing all `.pdf` files in your bucket.
3. Open **Arunodaya Darpana → Parihara & Prescription → Search & Insert Remedies → Connect R2 PDF Library**, paste your Worker URL, and tap **Sync R2**.

## Folder Naming Tip (Automatic Categories & Titles)
Put PDFs into folders matching your categories:
- `Graha Shanti/Shani_Shanti_Stotra.pdf` → Category: **Graha Shanti**, Title: **Shani Shanti Stotra**
- `Dosha Nivarana/Kuja-Dosha-Guide.pdf` → Category: **Dosha Nivarana**, Title: **Kuja Dosha Guide**
- `Navagraha_Puja.pdf` → Category: **General**, Title: **Navagraha Puja**

You can also set optional R2 custom metadata keys (`title`, `category`, `language`, `tags`) on any object to override the auto-derived values.

## Optional Variables
Under **Worker Settings → Variables and Secrets**:
- `PDF_PREFIX` — Limit listing to one subfolder (e.g. `parihara/`).
- `ALLOWED_ORIGIN` — Restrict CORS to your exact app domain(s), comma-separated (defaults to `*`).
- `PUBLIC_BASE_URL` — Return links using your `https://pub-xxxx.r2.dev` or custom domain instead of proxying through `/files/`. (Keep unset to let the Worker serve PDFs with CORS headers so browser PDF merging works smoothly.)
- `READ_TOKEN` — Optional secret token if you want `/pdfs` restricted.
