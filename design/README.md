# design

Sumber kebenaran visual ruviia untuk Android dan web (`docs/ARCHITECTURE.md` §7).

## Isi

- `tokens.json`: token warna (terang/gelap), tipografi/font, spasi, radius,
  elevasi/shadow, ukuran interaksi, dan motion.
- `brand/`: logo, ikon rilis/beta, splash, dan aturan pakainya (lihat `brand/README.md`).
- `generator/`: skrip pembuat `Tokens.kt` (Compose/Android) dan `web/src/styles/tokens.css` (web).

Rujukan: `docs/ARCHITECTURE.md` §7, `docs/PRD.md` §9, dan `docs/UI-PORTING.md` §2.

## Batasan

- Ubah nilai visual **hanya** lewat `design/tokens.json`, lalu jalankan generator.
- File hasil generate **tidak diedit manual**; commit `tokens.json` dan hasil generate dalam satu commit.
  CI gagal bila hasil generate tidak sinkron dengan `tokens.json`.
- Setiap pasangan warna teks/latar lulus kontras WCAG AA (4.5:1 teks normal, 3:1 teks besar)
  di mode terang dan gelap.
- Pakai nama peran (mis. `onSurface`, `primary`), bukan nama warna mentah.
- Font harus berlisensi terbuka dan di-bundle (tanpa CDN). Berkas font dan salinan lisensinya
  dikelola di direktori aset platform; tidak ada font yang dimuat dari jaringan saat runtime.

## Perintah

```
node design/generator/generate.mjs           # tulis ulang file hasil generate
node design/generator/generate.mjs --check   # cek sinkron (dipakai CI)
```
