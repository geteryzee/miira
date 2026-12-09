# web

Web UI statis ruviia (TypeScript), dipakai di laptop dan iPhone (PWA). Memanggil `core/` hasil
kompilasi Kotlin→JS lewat definisi TypeScript.

## Isi

- UI web yang memanggil logika dari `core/`.
- Penyimpanan lokal IndexedDB + cache offline lewat service worker.
- Login Google di browser dan sync ke Google Drive milik pengguna (M5).

Rujukan: `docs/PRD.md` §6, §9–10, `docs/ARCHITECTURE.md` §1–4, §6, dan ADR-004.

## Tanpa pihak ketiga (CSP ketat)

- Tidak ada CDN, `<script>` inline, `eval`/`new Function`, atau style inline yang butuh `unsafe-inline`.
- Semua font, ikon, dan library di-bundle. Tidak ada import dari URL eksternal.
- Koneksi jaringan hanya ke tujuan di `docs/PRIVACY.md` §2.
- Cara login Google belum diputuskan (`docs/PRD.md` Q6). Library Google Identity Services tidak dimuat tanpa ADR baru.

## Tanpa backend

- Tidak ada backend milik pengelola. Browser berbicara langsung ke Drive pengguna.
- Scope OAuth hanya `https://www.googleapis.com/auth/drive.file`.
- Client ID OAuth dari `.env` (tidak di-commit).

## Data dan offline

- Data di IndexedDB. Tulis lokal dulu, sync belakangan.
- Service worker meng-cache aset aplikasi agar web UI berjalan offline.
- Uang: `bigint`, atau `number` yang divalidasi `Number.isSafeInteger`; tidak pernah pecahan.
- Logika bisnis (parser, jatah, saldo, merge) tidak ditulis ulang di TypeScript; panggil `core/`.

## Gaya

- Nilai visual hanya dari `src/styles/tokens.css` hasil generate (tidak diedit manual).
- String UI dalam Bahasa Indonesia di file terjemahan (`src/strings.ts`), tidak tersebar di komponen.

## Build dan test

```
cd web
pnpm install --frozen-lockfile
pnpm build
pnpm exec tsc --noEmit
```
