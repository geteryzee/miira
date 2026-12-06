# Roadmap — ruviia

Perkiraan total MVP sampai web UI: **3–4 bulan untuk satu orang**. Setiap milestone punya prompt implementasi di `prompts/opencode/`.

| Milestone | Isi | Fase | Selesai bila |
|---|---|---|---|
| **M0** Bootstrap | Monorepo, build Gradle (core + android), Vite (web), Go module (server), design token + generator, CI dasar | — | Semua CI hijau dengan "hello" di setiap modul |
| **M1** Core | Parser nominal, tebakan kategori, model event, jatah harian + carry, tunai & hitung ulang, bensin, merge, HLC | 1 | Test tabel parser lulus. Merge deterministik teruji (urutan event acak → state sama) |
| **M2** Android offline | Beranda (sisa jatah + input cepat), riwayat, dompet, bensin, pengaturan, SQLite | 1 | Developer bisa mencatat seharian penuh tanpa jaringan. Input ≤ 2 detik |
| **M2.5** Penyempurnaan UI Android | Rapikan hierarki visual, jarak, tipografi, dan keadaan komponen pada layar M2 dengan mengikuti design token yang ada; tanpa menambah fitur atau mengubah logika/data | 1 | Semua layar M2 konsisten dan nyaman dipakai, mendukung font besar, ukuran sentuh ≥ 48dp dan kontras WCAG AA. Sisa jatah tetap paling menonjol di beranda dan input→simpan tetap ≤ 2 detik |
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

Catatan:
- Widget layar utama Android boleh masuk M2 atau M8, tergantung waktu.
- iOS native tidak masuk roadmap ini.
