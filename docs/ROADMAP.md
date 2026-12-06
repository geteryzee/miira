# Roadmap — ruviia

Perkiraan total MVP sampai web UI: **3–4 bulan untuk satu orang**. Setiap milestone punya prompt implementasi di `prompts/opencode/`.

| Milestone | Isi | Fase | Selesai bila |
|---|---|---|---|
| **M0** Bootstrap | Monorepo, build Gradle (core + android), Vite (web), Go module (server), design token + generator, CI dasar | — | Semua CI hijau dengan "hello" di setiap modul |
| **M1** Core | Parser nominal, tebakan kategori, model event, jatah harian + carry, tunai & hitung ulang, bensin, merge, HLC | 1 | Test tabel parser lulus. Merge deterministik teruji (urutan event acak → state sama) |
| **M2** Android offline | Beranda (sisa jatah + input cepat), riwayat, dompet, bensin, pengaturan, SQLite | 1 | Developer bisa mencatat seharian penuh tanpa jaringan. Input ≤ 2 detik |
| **M2.5** Penyempurnaan UI Android | Terapkan bahasa desain Sphyx Studio pada shell, navigasi, kontrol, form, overlay, dan feedback aksi yang esensial; tanpa menambah fitur atau mengubah logika/data | 1 | Shell responsif, navigasi, kedua pola bottom sheet, kontrol/form esensial, dan feedback operasi lokal konsisten dengan referensi. Semua layar M2 mendukung font besar, target sentuh ≥ 48dp, kontras WCAG AA, dan input→simpan ≤ 2 detik |
| **M3** Rilis pribadi | Workflow rilis: APK bertanda tangan, checksum, Release GitHub | 1 | Tag `v0.1.0` menghasilkan APK yang terpasang mulus di HP developer |
| — | **Dipakai sendiri ≥ 2 minggu**, catat masalah | — | Daftar perbaikan masuk issue |
| **M4** Sync Drive (Android) | OAuth, folder `drive.file`, upload/download log, snapshot, worker background | 2 | Dua HP/emulator sinkron, termasuk skenario offline lalu online |
| **M5** Web UI | Login Google di browser, baca/tulis Drive, IndexedDB, service worker, input cepat, dashboard | 2 | Laptop dan HP menampilkan angka yang sama. Web bisa dipasang sebagai PWA di iPhone |
| **M6** Server web (Go) | Server statis + CSP + halaman privasi | 2 | Lulus cek header keamanan. Tanpa request ke pihak ketiga |
| **M7** Screenshot OCR | Share target Android, upload web, OCR di perangkat, template e-wallet, layar konfirmasi | 2 | ≥ 3 aplikasi e-wallet/bank terbaca dengan benar pada screenshot uji |
| **M8** Tombol cepat & rute | Tombol cepat otomatis, rute rutin | 2 | Tombol muncul dari 5 transaksi tersering |
| **M9** Notifikasi + duplikat | NotificationListener per sumber (default mati), deteksi duplikat | 3 | Notifikasi dan screenshot transaksi yang sama terdeteksi sebagai kandidat duplikat |
| **M10** Tag klien | `#tag`, ringkasan per tag | 3 | Ringkasan per tag bisa diekspor CSV |
| **M11** Sync server (Go) | Server sync opsional, format sama dengan Drive | 3 | Bisa memilih Drive atau server sendiri di pengaturan |
| **M12** Enkripsi | Passphrase E2E untuk Drive/server | 3 | File di Drive tidak terbaca tanpa passphrase |

## Sub-roadmap M2.5 — Paritas UI esensial sebelum M3

Polesan visual dan token awal M2.5 sudah selesai. Sub-roadmap ini melanjutkan M2.5 agar bentuk dan perilaku komponen esensial mengikuti referensi Sphyx Studio sebelum M3. Acuan shell adalah `CmsShell`; kedua pola sheet dipakai sesuai kebutuhan alur.

| Tahap | Cakupan | Selesai bila |
|---|---|---|
| **M2.5a Pemetaan referensi** | Catat ukuran, token, state, perilaku, dan layar pemakai untuk shell, navigasi, tombol, field, segmented control, pilihan, toggle, dialog, sheet, dan toast. | Selesai: matriks dan gap Android tercatat di [`UI-PARITY-M2.5.md`](./UI-PARITY-M2.5.md), termasuk state terang/gelap serta pengecualian platform dan aksesibilitas. |
| **M2.5b Token dan aset** | Lengkapi token untuk state kontrol, fokus, shadow, motion, dan tipografi; verifikasi sumber serta lisensi font/ikon sebelum membundel aset. | Android dan web memakai hasil generator yang sinkron; aset runtime dibundel dan lisensinya jelas; kontras WCAG AA lulus. |
| **M2.5c Komponen inti** | Buat komponen Compose khusus untuk varian tombol, field dan error, segmented/pill, select/menu, checkbox/switch, serta dialog konfirmasi. | Komponen tidak bergantung pada tampilan default Material; state dan semantiknya dapat diuji dan tampil konsisten di tema terang/gelap. |
| **M2.5d Shell, navigasi, dan sheet** | Adaptasi `CmsShell`: sidebar pada layar lebar dan BottomNav pada ponsel. Navigasi ponsel menampilkan Beranda, Pemasukan, Riwayat, Dompet; Bensin dan Pengaturan ada di `More`. Implementasikan modal `Sheet` dan `DockedSheet` untuk alur yang sesuai. | Navigasi aktif, `More`, sidebar/rail responsif, scrim, tutup, drag, scroll, detent, dan fokus/keyboard pada sheet berfungsi serta dapat diakses. |
| **M2.5e Migrasi layar dan feedback** | Migrasikan kontrol Material pada layar M2 ke komponen bersama. Tampilkan toast in-app setelah mutasi data lokal berhasil atau gagal; sediakan Undo bila aksi mendukungnya. | Feedback muncul untuk simpan, edit, hapus, undo, transfer, hitung ulang, serta perubahan akun/pengaturan; tidak muncul untuk navigasi atau ketikan biasa. Error validasi tetap terlihat di field. Tidak ada push notification OS atau koneksi jaringan baru. |
| **M2.5f Verifikasi gate M3** | Uji tampilan dan interaksi lintas layar serta bandingkan screenshot dengan referensi. | Test UI/build Android lulus; preview/test mencakup state kontrol, shell, kedua sheet, toast, tema terang/gelap, font scale ≥ 1.5, target sentuh ≥ 48dp, TalkBack, dan input→simpan ≤ 2 detik. |

Catatan:
- Widget layar utama Android boleh masuk M2 atau M8, tergantung waktu.
- iOS native tidak masuk roadmap ini.
