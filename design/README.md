# design

Sumber kebenaran visual ruviia.

## Isi

- `tokens.json`: token warna (terang/gelap), tipografi/font, spasi, radius,
  elevasi/shadow, ukuran interaksi, dan motion.
- `generator/`: skrip pembuat `Tokens.kt` (Compose/Android) dan `tokens.css` (web).

Rujukan: `docs/ARCHITECTURE.md` §7 dan `docs/PRD.md` §9.

## Batasan

- Ubah nilai visual **hanya** lewat `design/tokens.json`, lalu jalankan generator.
- File hasil generate **tidak diedit manual**; commit `tokens.json` dan hasil generate bersama.
- Pakai nama peran (mis. `onSurface`, `primary`), bukan nama warna mentah.
- Font harus berlisensi terbuka dan di-bundle (tanpa CDN).
- Berkas font dan salinan lisensinya dikelola di direktori aset platform; tidak
  ada font yang dimuat dari jaringan saat runtime.
