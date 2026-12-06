# web

Web UI statis ruviia (TypeScript), dipakai di laptop dan iPhone (PWA).

## Isi

- UI web yang memanggil logika dari `core/` (hasil kompilasi JS).
- Penyimpanan lokal IndexedDB + cache offline lewat service worker.
- Login Google di browser dan sync ke Google Drive milik pengguna.

Rujukan: `docs/PRD.md` §6, §9–10 dan `docs/ARCHITECTURE.md` §1–4.

## Batasan

- Web UI bersifat statis: tanpa backend data milik pengelola.
- Tanpa analytics/pelacak/script/font/ikon/CDN pihak ketiga saat runtime; aset di-bundle.
- Koneksi jaringan hanya ke tujuan yang diizinkan (`docs/PRIVACY.md` §2) dan patuh CSP.
- String UI lewat file terjemahan, bukan hardcode. Gaya lewat design token.
