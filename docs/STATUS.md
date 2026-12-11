# Status Proyek — ruviia

> Diperbarui oleh Eryzee (atau disusun coordinator lalu ditempel ulang) setiap kali status berubah. File ini disimpan di repo dan di knowledge Project coordinator.

**Terakhir diperbarui:** 2026-12-10

## Milestone saat ini

| Milestone | Status | Catatan |
|---|---|---|
| Setup paket dokumen & prompt | Selesai | Keputusan dikunci 2026-12-06 |
| Rules & skills (Claude Code) | Belum mulai | `prompts/claude-code/01`, `02` |
| M0 Bootstrap | Selesai | Build/test lokal dan CI core, Android, Web, serta server berhasil |
| M1 Core | Selesai | Parser, perhitungan, event/HLC, JSONL, merge deterministik; test JVM/JS lulus |
| M2 Android offline | Selesai | Pemilik memverifikasi M2 selesai |
| M2.5 Penyempurnaan UI Android | Selesai | Tahap 5a–5f selesai (cakupan ponsel); 20 tes instrumentasi di SM-A515F, `font_scale 1.5`, `:core:allTests`, `web` build/tsc, `generate.mjs --check`, audit Material3 0 temuan, dan `privacy-check` P1–P7 lulus. Layar lebar/tablet (`CmsShell`/`Sidebar`) & `DockedSheet` ditunda (`docs/UI-PARITY-M2.5.md`) |
| M3 Rilis pribadi | Selesai | Pipeline CI `.github/workflows/release.yml`, signing aman di `android/build.gradle.kts`, `CHANGELOG.md`, `docs/RELEASING.md`; rilis `v0.1.0` (`versionCode` `10099`) terbit di GitHub Releases dengan `ruviia-v0.1.0.apk`, `web-ui-v0.1.0.zip`, dan `checksums.txt`, serta terverifikasi `sha256sum` + `apksigner` v2 |
| Pakai sendiri ≥ 2 minggu | Sedang berjalan | Uji harian sejak `v0.0.1-test` & upgrade in-place `v0.1.0` berhasil tanpa uninstall; temuan awal di `#9`–`#16`; patch `v0.1.1` (milestone GitHub `v0.1.1`: `#9`–`#13`, `#18`–`#20`, `#25`–`#28`, `#32`, dan ADR-022) dikerjakan di `fix/v0.1.1-dogfooding` |
| M4–M12 | Belum mulai | |

## Pertanyaan terbuka (PRD §11)

| # | Topik | Status | Keputusan |
|---|---|---|---|
| Q1 | Nama aplikasi & package name | Diputuskan | Nama: **ruviia** (ADR-015, menggantikan ADR-012). Package name Android: **`com.eryzee.ruviia`** (ADR-015) |
| Q2 | Lisensi | Diputuskan | **Apache-2.0** untuk seluruh repo (ADR-013) |
| Q3 | Mesin OCR Android | Terbuka (sebelum M7) | |
| Q4 | Syarat layanan Drive API | Terbuka (sebelum M4) | |
| Q5 | Pendaftaran Android Developer Console | Diputuskan | Akun Android Developer Console terverifikasi; package `com.eryzee.ruviia` dan sidik jari SHA-256 kunci rilis terdaftar & Verified (2026-12-08) |
| Q6 | Cara login Google di web | Terbuka (saat M5) | |

## Tugas manual Eryzee

- [x] Putuskan nama proyek & package name (Q1) — `ruviia` / `com.eryzee.ruviia` (ADR-015)
- [x] Repo GitHub di-rename ke `geteryzee/ruviia` (public)
- [x] Cek nama "ruviia" di pangkalan data merek DJKI
- [x] Buat keystore rilis + cadangan offline (sebelum M3)
- [x] Isi GitHub Actions secrets (sebelum M3)
- [x] Verifikasi di Android Developer Console + daftarkan package (sebelum M3)
- [ ] Project Google Cloud + OAuth client Android (sebelum M4)
- [ ] OAuth client Web untuk domain (sebelum M5)

## Catatan & masalah terbuka

- [x] **Saldo akun negatif:** Pencatatan pengeluaran, transfer antar dompet, maupun pengeditan transaksi yang menyebabkan saldo dompet sumber berkurang menjadi negatif ditolak sebelum event disimpan (`ADR-021`, `#20`; `saldo == nominal` tetap diizinkan dan `EventMerger` tetap toleran replay/sync historis).
- [x] **Pengguna baru buntu di input pertama:** diselesaikan sesuai `ADR-022` — layar Onboarding satu layar saat log event lokal kosong (tunai awal, akun lain opsional, jatah harian opsional, Mulai/Lewati), jaring pengaman saldo kurang di Beranda dan Ubah transaksi Riwayat (**Catat sebagai saldo tak tercatat & simpan** dalam satu transaksi DB, Urungkan menghapus pasangan event), transfer tetap ditolak tanpa penyesuaian, titik mulai carry `allowance.startDate`, serta kategori sistem tersembunyi dari pemilih pengeluaran dan tampil dengan nama terbaca.

## Log perubahan status

- 2026-12-10: `ADR-022` di Android selesai di `fix/v0.1.1-lanjutan`: layar Onboarding satu layar (penanda `Lewati` di `metadata` lokal, `allowance.startDate` hanya ditulis bila jatah diisi), jaring pengaman saldo kurang (**Catat sebagai saldo tak tercatat & simpan**) di Beranda dan `EditTransactionDialog` Riwayat dengan 2 event dalam 1 transaksi SQLite, Urungkan menghapus kedua transaksi, transfer tetap ditolak tanpa jaring pengaman, serta kategori sistem disembunyikan dari pemilih pengeluaran, ditolak di editor kategori, dan tampil terbaca di Riwayat. Verifikasi: `:core:allTests`, `:android:assembleDebug`, 40 tes `:android:connectedDebugAndroidTest` di `SM-A515F`, dan bukti visual terang/gelap/`font_scale 1.5` lulus.

- 2026-12-10: `#32` (butir 1–2): toast simpan di Beranda menyebut sumber dana ("Dari <dompet>") dengan aksi "Ganti dompet" yang membuka sheet pemilih dompet; perubahan disimpan sebagai `tx.updated` setelah tombol konfirmasi dan ditolak bila saldo kurang (`ADR-021`). Urungkan tetap lewat tombol di Beranda; jumlah ketukan jalur input normal tidak bertambah.

- 2026-12-10: `#28` jatah harian: perhitungan carry dipindah ke `core` (`dailyAllowance`), rantai carry diperbaiki menjadi `carry = sisa hari sebelumnya` (PRD F2; sebelumnya `sisa − jatah`), titik mulai `allowance.startDate` diisi sekali saat jatah pertama kali disimpan (`ADR-022`), tanggal aktif diperbarui saat aplikasi dibuka kembali dan lewat tengah malam, serta keterangan carry di Beranda. `#25` dan `#27` selesai di `fix/v0.1.1-lanjutan`.

- 2026-12-09: `ADR-022` (onboarding saldo awal dan penyesuaian saat saldo kurang) disetujui pengelola dan berstatus Terkunci; PRD F2, F3, dan §10 diperbarui. Cakupan rilis `v0.1.1` ditetapkan: seluruh issue milestone `v0.1.1` (`#9`–`#13`, `#18`–`#20`, `#25`–`#28`, `#32`) plus implementasi `ADR-022`.

- 2026-12-08: Perbaikan pra-rilis `v0.1.1` (`#18`, `#19`, `#20`): pemilih `Combobox` Sumber dana & Kategori di Ubah transaksi, penanganan IME/edge-to-edge modal `Dialog`/`Sheet`, dan validasi saldo dompet tidak boleh negatif (`ADR-021`) di `fix/v0.1.1-dogfooding`.

- 2026-12-08: Evaluasi pasca-M3 & `v0.1.0`: aset GitHub Release (`checksums.txt`, `apksigner` v2, manifest & bundle web), CI hijau, serta upgrade in-place APK rilis tanpa uninstall/hilang data terverifikasi; pengerjaan perbaikan `v0.1.1` (`#9`–`#13`) dimulai di `fix/v0.1.1-dogfooding`.

- 2026-12-08: M3 selesai: pipeline rilis CI (`release.yml`, PR #6/#7) dan rilis perdana `v0.1.0` terbit di GitHub Releases (`ruviia-v0.1.0.apk`, `web-ui-v0.1.0.zip`, `checksums.txt`) dengan `sha256sum -c` & `apksigner verify` v2 lulus (`SHA-256` kunci rilis permanen `1389c121...084c`); pendaftaran Android Developer Console untuk `com.eryzee.ruviia` (Q5) terdaftar dan terverifikasi.
- 2026-12-08: M2.5 selesai (`5a–5f`) di `feat/m2.5-android-ui` untuk cakupan ponsel: `RuviiaShellComponents.kt` (`BottomNav` 5 slot, modal `Sheet`, `ToastBanner` dengan aksi `Urungkan`, `Island`/`GroupedList`/`StatTile`/`EmptyState`/`InboxList`), relayout 6 layar di `LedgerScreens.kt` tanpa komponen visual Material 3, perbaikan semantik & `RuviiaComponentsTest.kt`. Verifikasi: `./gradlew :android:connectedDebugAndroidTest` (`20` tes lulus di `SM-A515F - 13`), audit XML `font_scale 1.5`, `:core:allTests`, `web` build/tsc, `generate.mjs --check`, audit Material 3 (`0` temuan), dan `privacy-check` P1–P7 **Lulus**. Layar lebar/tablet (`CmsShell`/`Sidebar`) dan `DockedSheet` ditunda atas persetujuan pengelola (dicatat di `docs/UI-PARITY-M2.5.md`).
- 2026-12-08: M2.5c komponen inti selesai (`Button`, `Input`/`TextField`, `SegmentedControl`, `Select`, `Checkbox`, `Switch`, `Dialog`/`ConfirmDialog`, 90 `@Preview`, shadow per lapis, verifikasi A515F 5a–5c). Sisa M2.5d/e/f dan catatan polesan komponen/layar tercatat di `docs/UI-PARITY-M2.5.md`.
- 2026-12-07: Cakupan M2.5 diperluas sebagai gate sebelum M3. Acuan shell `CmsShell`; ponsel memakai Beranda, Pemasukan, Riwayat, Dompet + `More`; kedua pola bottom sheet dan toast in-app untuk mutasi data lokal masuk sub-roadmap. M2.5 dibuka kembali; belum ada perubahan kode.
- 2026-12-07: M2.5a selesai sebagai audit baca-saja. Matriks acuan Sphyx Studio → Android dan gap komponen dicatat di `docs/UI-PARITY-M2.5.md`; belum ada implementasi UI.
- 2026-12-07: M2.5b token/aset selesai. Generator menghasilkan token warna/state, shadow, motion, ukuran interaksi, tipografi, dan font families untuk Android/web. Tiga keluarga font lokal berlisensi OFL dibundel; generator sinkron dan kontras kontrol/fokus AA lulus.
- 2026-12-07: M2.5 selesai. Palet, permukaan, radius, hierarki komponen, dan navigasi Android diselaraskan dengan Eryzee Studio; logika/data tidak berubah. Tes Android dan build/typecheck web lulus.
- 2026-12-07: Pemilik memverifikasi M2 selesai. Ditambahkan M2.5 untuk penyempurnaan UI Android sebelum M3.
- 2026-12-06: Audit M0 dijalankan. Core test, Android assembleDebug, Web build/typecheck, Go test/build/vet, dan sinkron design token berhasil; CI GitHub belum dijalankan.
- 2026-12-06: M0 selesai setelah CI core, Android, Web, dan server berhasil. Workflow Web diperbaiki agar pnpm dipasang sebelum digunakan.
- 2026-12-06: M1 Core selesai: parser nominal/kategori, jatah dan carry, dompet/recount, bensin, model event/HLC, codec JSONL, merge deterministik, dan snapshot. `:core:allTests` serta distribusi JS produksi berhasil.
- 2026-12-06: M2 dikerjakan di branch `feat/m2-android-offline`: penyimpanan SQLite berbasis event dan layar Android offline. Core test, build APK aplikasi/tes, serta dua tes instrumen jalur input cepat, hitung ulang, dan persistensi lulus. Input→simpan setelah beranda siap lulus batas 2 detik; cold launch debug di Samsung A515F (Android 13) terukur 4,7 detik, jadi target latency penuh M2 belum terpenuhi.
- 2026-12-06: Pemilik menerima kompromi cold-launch debug sebagai lulus untuk M2 setelah pengukuran manual `am start -W` pada Samsung A515F menghasilkan 2,062 detik. Pengukuran sebelumnya bervariasi hingga 4,7 detik; pemakaian seharian offline dan catatan uji manual tetap belum divalidasi.
- 2026-12-06: Dokumen awal, ADR-001–011, dan prompt dibuat.
- 2026-12-06: Nama aplikasi & proyek ditetapkan: ruviia (ADR-012).
- 2026-12-06: Lisensi diputuskan: Apache-2.0 untuk seluruh repo (ADR-013, Q2).
- 2026-12-06: Package name Android diputuskan: `com.eryzee.ruviia` (ADR-014, Q1 selesai). Repo dijadikan public.
- 2026-12-06: Nama proyek diganti ke `ruviia` (lowercase) dan package name ke `com.eryzee.ruviia` (ADR-015, menggantikan ADR-012/014). History git ditulis ulang; repo di-rename ke `geteryzee/ruviia`.
