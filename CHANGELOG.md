# Catatan Perubahan — ruviia

Format mengacu pada [Keep a Changelog](https://keepachangelog.com/id-ID/1.1.0/) dan penomoran versi mengacu pada [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Ringkasan per modul

- **android:**
  - Ikon peluncur adaptif Kobalt (`design/brand/svg/ruviia-beta-*.svg` + `monochrome` Android 13+) untuk fase pra-1.0.

### Perubahan format data

- Tidak ada.

## [0.1.1] — Perbaikan harian, validasi saldo, dan onboarding

Rilis patch hasil pemakaian harian pasca-`v0.1.0`: perbaikan parser input cepat, jatah harian dan carry, navigasi/keyboard Android, validasi saldo dompet tidak boleh negatif (`ADR-021`), serta layar onboarding saldo awal dan jaring pengaman saldo kurang (`ADR-022`).

### Ringkasan per modul

- **core:**
  - Parser input cepat mengenali satuan kuantitas non-rupiah (mis. `500gr`, `3 ikat`), spasi/prefiks `Rp.`, serta desimal dan pecahan nominal (`#9`).
  - Perhitungan total saldo gabungan lintas akun (`calculateTotalBalance`, `#13`).
  - Validasi saldo dompet tidak boleh negatif untuk pengeluaran, transfer, dan ubah transaksi (`ADR-021`, `#20`).
  - Perhitungan jatah harian dan rantai carry dipusatkan di `core/` dengan dukungan titik mulai carry `allowance.startDate` (`#28`, `ADR-022`).
  - Kategori sistem (`saldo-awal`, `penyesuaian-saldo`, `tunai-tak-tercatat`) dan perhitungan penyesuaian kekurangan saldo (`ADR-022`).
- **android:**
  - Layar **Onboarding** satu layar saat data lokal kosong: saldo tunai awal, akun lain opsional beserta saldo awal, jatah harian opsional (`allowance.startDate` hanya ditulis bila jatah diisi), serta tombol **Mulai** dan **Lewati** (`ADR-022`).
  - Jaring pengaman saldo kurang di Beranda dan dialog Ubah transaksi Riwayat dengan pesan kekurangan dan aksi **Catat sebagai saldo tak tercatat & simpan** (dua event dalam satu transaksi SQLite); **Urungkan** menghapus keduanya; transfer tetap ditolak tanpa penyesuaian (`ADR-021`, `ADR-022`, `#20`).
  - Toast simpan di Beranda menyebut sumber dana (`Dari <dompet>`) dengan aksi **Ganti dompet** yang membuka sheet pemilih dompet berkonfirmasi (`#32`).
  - Penjelasan asal carry di Beranda serta pembaruan otomatis tanggal aktif saat aplikasi dibuka kembali dan lewat tengah malam (`#28`).
  - Header tanggal berbahasa Indonesia dan jam transaksi di Riwayat (`#10`), dropdown terdaftar untuk Sumber dana dan Kategori di dialog Ubah transaksi (`#18`, `#27`), serta total saldo gabungan di Dompet (`#13`).
  - Perbaikan tata letak keyboard/IME di layar utama (`#25`) dan modal `Dialog`/`Sheet` (`#11`, `#19`), lepas fokus saat mengetuk di luar form (`#12`), fokus kotak input Beranda tanpa memunculkan keyboard otomatis, pemisahan package debug (`com.eryzee.ruviia.debug`), serta tampilan versi aplikasi di layar Atur (`#26`).
  - Kategori sistem disembunyikan dari pemilih pengeluaran, ditolak di editor kategori, dan tampil dengan nama terbaca di Riwayat (`ADR-022`).
- **docs:**
  - Tambah `CONTRIBUTING.md` dan `README.md` per modul, kunci `ADR-021` dan `ADR-022`, serta perbarui `docs/PRD.md`, `docs/ARCHITECTURE.md`, dan `docs/STATUS.md`.

### Perubahan format data

- Tidak ada perubahan `formatVersion` (tetap `v1`), tidak ada jenis event baru, dan tidak ada perubahan arti atau tipe field pada `docs/SYNC-FORMAT.md`.
- Penambahan hanya berupa key setting opsional `allowance.startDate` serta ID kategori sistem `saldo-awal` dan `penyesuaian-saldo` (selain `tunai-tak-tercatat` yang sudah ada). Aplikasi versi lama tetap dapat membaca data dari `v0.1.1` tanpa error (`ADR-022`).

### Panduan & verifikasi

- **Verifikasi unduhan:** jalankan `sha256sum -c checksums.txt` di folder berisi `ruviia-v0.1.1.apk` dan `web-ui-v0.1.1.zip`.
- **Update otomatis Android:** disarankan memakai [Obtainium](https://github.com/ImranR98/Obtainium) untuk memantau GitHub Releases. APK `v0.1.1` dapat dipasang langsung di atas `v0.1.0` tanpa uninstall.
- **Build sendiri:** lihat [docs/DISTRIBUTION.md](docs/DISTRIBUTION.md) §6–7 (memerlukan OAuth client sendiri bila nanti memakai sync).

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

[Unreleased]: https://github.com/geteryzee/ruviia/compare/v0.1.1...HEAD
[0.1.1]: https://github.com/geteryzee/ruviia/compare/v0.1.0...v0.1.1
[0.1.0]: https://github.com/geteryzee/ruviia/releases/tag/v0.1.0
