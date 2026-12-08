# ruviia

> Proyek ini masih dalam tahap awal pengembangan.

**Catat jajan, makan, dan bensin dalam 2 detik. Lihat sisa jatah hari ini. Datamu tetap milikmu.**

ruviia adalah pencatat pengeluaran harian pribadi yang open-source dan local-first:

- **Input cepat berbahasa sehari-hari:** ketik `bakso 15rb`, `parkir 2k`, atau `bensin 30rb`, lalu selesai.
- **Satu angka yang penting:** sisa jatah jajan hari ini, termasuk sisa atau kelebihan dari kemarin.
- **Tunai tetap terhitung:** hitung ulang isi dompet sesekali, dan selisihnya tercatat otomatis.
- **Bensin tanpa odometer:** catat dalam rupiah. Liter dihitung dari harga per liter yang kamu atur.
- **Sinkron lewat Google Drive milikmu sendiri.** Pembuat aplikasi tidak menyimpan datamu.
- **Tanpa iklan, tanpa analytics, tanpa akun.**

## Platform

| Platform | Cara pakai |
|---|---|
| Android | Unduh APK dari [Releases](../../releases). Disarankan memakai [Obtainium](https://github.com/ImranR98/Obtainium) agar update otomatis |
| Laptop / iPhone | Buka web UI di browser. Di iPhone: Safari → Bagikan → Tambahkan ke Layar Utama |

## Status

Lihat [`docs/STATUS.md`](docs/STATUS.md) dan [`docs/ROADMAP.md`](docs/ROADMAP.md).

## Dokumentasi

| Dokumen | Isi |
|---|---|
| [`docs/PRD.md`](docs/PRD.md) | Kebutuhan produk dan fitur |
| [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) | Arsitektur dan struktur repo |
| [`docs/SYNC-FORMAT.md`](docs/SYNC-FORMAT.md) | Format data dan sinkronisasi |
| [`docs/DECISIONS.md`](docs/DECISIONS.md) | Catatan keputusan dan alasannya |
| [`docs/PRIVACY.md`](docs/PRIVACY.md) | Privasi, koneksi jaringan, model ancaman |
| [`docs/DISTRIBUTION.md`](docs/DISTRIBUTION.md) | Rilis, tanda tangan APK, build sendiri |
| [`docs/RELEASING.md`](docs/RELEASING.md) | Panduan langkah rilis pengelola |
| [`CHANGELOG.md`](CHANGELOG.md) | Catatan perubahan tiap versi |

## Struktur repo

```
core/     logika bersama (Kotlin Multiplatform)
android/  aplikasi Android (Kotlin + Jetpack Compose)
web/      web UI (TypeScript)
server/   server web UI & sync opsional (Go)
design/   design token
docs/     dokumentasi
```

## Build sendiri

Lihat [`docs/DISTRIBUTION.md`](docs/DISTRIBUTION.md) §6–7. Build sendiri memerlukan OAuth client Google milikmu sendiri agar fitur sync bisa dipakai.

## Lisensi

[Apache License 2.0](LICENSE) untuk seluruh repo (kode, dokumentasi, dan aset), kecuali ada keterangan lain di file/direktori terkait. Lihat juga `docs/DECISIONS.md` (ADR-013).
