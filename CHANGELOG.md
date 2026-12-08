# Catatan Perubahan — ruviia

Format mengacu pada [Keep a Changelog](https://keepachangelog.com/id-ID/1.1.0/) dan penomoran versi mengacu pada [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Perubahan format data

- Tidak ada.

## [0.1.0] — Rilis pribadi pertama (offline)

Rilis awal untuk pemakaian pribadi harian Android secara offline (`M0`–`M3`), disertai artefak web UI statis dasar dan pipeline rilis CI. Sinkronisasi Google Drive belum diaktifkan pada versi ini.

### Ringkasan per modul

- **core:** parser input cepat nominal rupiah dan token khusus (`#tag`, `@akun`, bensin `odo`/`L`/`penuh`), tebakan kategori, perhitungan jatah harian + carry, hitung ulang tunai, model event append-only, HLC, codec JSONL, merge deterministik, dan snapshot (`APP_VERSION` `0.1.0`).
- **android:** aplikasi Android offline-first dengan penyimpanan SQLite lokal (`com.eryzee.ruviia`), layar Beranda (sisa jatah + input cepat), Pemasukan, Riwayat, Dompet, Bensin, Pengaturan, serta sistem komponen UI Sphyx Studio (`BottomNav`, modal `Sheet`, `ToastBanner` dengan aksi Urungkan, dialog konfirmasi, dukungan font besar dan tema terang/gelap).
- **web:** kerangka awal web UI statis (TypeScript + Preact + Vite) yang memanggil `@ruviia/core` hasil kompilasi KMP→JS.
- **design:** `design/tokens.json` serta generator token sinkron untuk Compose (`Tokens.kt`) dan CSS (`tokens.css`) dengan font lokal berlisensi OFL.
- **server:** modul Go dasar (`server/`) untuk menyajikan file statis web UI.
- **ci:** workflow CI per modul (`core.yml`, `android.yml`, `web.yml`, `server.yml`) dan workflow rilis otomatis dari tag `v*` (`release.yml`) dengan penandatanganan APK, pengemasan `web-ui` zip, dan `checksums.txt`.
- **docs:** PRD, arsitektur, format sync v1, ADR (`ADR-001`–`ADR-020`), privasi, distribusi, dan panduan rilis (`docs/RELEASING.md`).

### Perubahan format data

- Tidak ada — format data v1 awal sesuai `docs/SYNC-FORMAT.md`; sinkronisasi Google Drive belum diaktifkan pada rilis offline ini.

### Panduan & verifikasi

- **Verifikasi unduhan:** jalankan `sha256sum -c checksums.txt` di folder berisi `ruviia-v0.1.0.apk` dan `web-ui-v0.1.0.zip`.
- **Update otomatis Android:** disarankan memakai [Obtainium](https://github.com/ImranR98/Obtainium) untuk memantau GitHub Releases.
- **Build sendiri:** lihat [docs/DISTRIBUTION.md](docs/DISTRIBUTION.md) §6–7 (memerlukan OAuth client sendiri bila nanti memakai sync).

[Unreleased]: https://github.com/geteryzee/ruviia/compare/v0.1.0...HEAD
[0.1.0]: https://github.com/geteryzee/ruviia/releases/tag/v0.1.0
