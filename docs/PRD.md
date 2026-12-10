# PRD — ruviia

> Status: **TERKUNCI** per 6 Desember 2026. Perubahan pada isi dokumen ini wajib dicatat di `docs/DECISIONS.md`.

## 1. Ringkasan

ruviia adalah aplikasi pencatat pengeluaran harian pribadi yang **open-source** dan **local-first**. Fokusnya bukan fitur akuntansi, melainkan **menghilangkan rasa malas mencatat** dan **mencegah overbudget jajan, makan, dan transport**.

Data sepenuhnya milik pengguna. Data disimpan di perangkat pengguna dan disinkronkan lewat Google Drive milik pengguna sendiri. Pengelola proyek **tidak menyimpan data siapa pun**.

## 2. Masalah

1. Pengeluaran kecil harian (jajan, makan, parkir, bensin, ojol) sering tidak tercatat, sehingga overbudget baru disadari belakangan.
2. Aplikasi keuangan yang ada terasa berat untuk diisi. Spreadsheet sinkron antar perangkat, tapi tidak praktis untuk input cepat di HP.
3. Pengeluaran tunai tidak bisa dicatat otomatis.
4. Biaya bensin dan transport tidak pernah terpantau. Odometer motor bisa rusak atau tidak dipakai.
5. Tool sejenis yang bisa sinkron biasanya menyimpan data pengguna di server pihak lain.

## 3. Target pengguna

- **Utama:** individu di Indonesia dengan banyak transaksi kecil harian (tunai, e-wallet, QRIS) yang ingin kontrol jatah harian tanpa ribet.
- **Kedua:** freelancer yang ingin menandai biaya transport atau makan per klien untuk ditagihkan.
- **Bukan target:** bisnis, tim, akuntan, investor.

Asumsi: mayoritas pengguna memakai Android dan punya akun Google. Pengguna iPhone dilayani lewat web UI.

## 4. Prinsip produk (urutan prioritas)

1. **Input ≤ 2 detik.** Setiap fitur dinilai dari "apakah mengurangi ketikan atau tap".
2. **Satu angka utama:** "Sisa jatah hari ini". Grafik adalah fitur sekunder.
3. **Tulis lokal dulu, sync belakangan.** Pengguna tidak pernah menunggu jaringan.
4. **Data milik pengguna.** Tanpa akun buatan kita, tanpa analytics, tanpa server yang memegang data.
5. **Lupa mencatat tidak dihukum.** Selisih tunai dicatat sebagai "tunai tak tercatat", bukan dibiarkan jadi error.

## 5. Platform

| Platform | Bentuk | Status |
|---|---|---|
| Android | Aplikasi native (Kotlin + Jetpack Compose) | MVP |
| Web | Web UI statis di domain pengelola, bisa dipasang sebagai PWA | MVP (setelah Android) |
| iOS | SwiftUI | Nanti. Saat ini pengguna iPhone memakai web UI |

## 6. Fitur

### 6.1 MVP (Fase 1)

**F1. Input cepat berbahasa sehari-hari**
- Satu kotak teks. Contoh input: `bakso 15rb`, `parkir 2k`, `makan siang 25.000`, `bensin 30rb`, `bensin 50rb 3,2L odo 12450 penuh`.
- Parser nominal Indonesia: `rb`, `ribu`, `k`, `jt`, `juta`, desimal koma (`1,5jt`), pemisah ribuan titik (`15.000`). Aturan lengkap di `docs/ARCHITECTURE.md` §5.
- Kategori ditebak dari kata kunci, dan bisa dikoreksi dengan satu tap.
- Kategori bawaan: Makan, Jajan, Transport, Bensin, Parkir, Kopi, Produk Digital, Langganan & Subskripsi, dan Lain-lain.
- Dari Pengaturan, pengguna dapat mengubah nama, kata kunci, dan status jatah harian kategori bawaan maupun kategori buatan sendiri. Perubahan nama mempertahankan ID kategori agar transaksi lama tetap tertaut.
- Akun sumber dana: default `tunai`, bisa diganti (mis. `gopay`, `bca`).
- Kriteria terima: dari membuka aplikasi sampai transaksi tersimpan ≤ 2 detik pada input umum.

**F2. Sisa jatah hari ini**
- Pengguna mengatur jatah harian untuk kategori "harian" (default: makan, jajan, transport, bensin, parkir, kopi). Produk Digital, Langganan & Subskripsi, dan Lain-lain tidak masuk jatah harian secara default.
- Rumus: `sisa_hari_ini = jatah_dasar + carry_kemarin − terpakai_hari_ini`.
- Carry boleh positif (hemat kemarin) atau negatif (overbudget kemarin). Ada opsi untuk mematikan carry atau membatasinya.
- Carry dihitung mulai tanggal mulai jatah (`allowance.startDate`), yang diisi saat onboarding atau saat jatah harian pertama kali disimpan di Pengaturan. Data lama tanpa tanggal mulai tetap dihitung sejak transaksi pertama (ADR-022).
- Tampilan di layar utama menjelaskan asal angka sisa jatah: jatah dasar, carry kemarin, dan terpakai hari ini.
- Ditampilkan besar di layar utama. Tersedia widget layar utama Android (boleh menyusul di Fase 2 kalau memperlambat MVP).

**F3. Dompet tunai + hitung ulang isi dompet**
- Menu Pemasukan mencatat pemasukan atau saldo awal ke akun tunai, bank, atau e-wallet yang terdaftar. Pemasukan menambah saldo akun dan tidak mengurangi jatah harian.
- Saldo dompet tidak boleh negatif (ADR-021). Saldo awal bisa diisi di layar Onboarding saat aplikasi pertama dibuka (ADR-022).
- Jaring pengaman saldo kurang: bila pengeluaran baru atau perubahan transaksi membuat saldo dompet negatif, aplikasi menyebut kekurangannya dan menawarkan satu aksi **Catat sebagai saldo tak tercatat & simpan**. Aksi ini mencatat pemasukan penyesuaian sebesar kekurangan (kategori `tunai-tak-tercatat` untuk tunai, `penyesuaian-saldo` untuk akun lain) lalu menyimpan pengeluarannya. Transfer dari akun yang saldonya kurang tetap ditolak tanpa aksi ini (ADR-022).
- Tarik tunai dicatat sebagai **transfer** (rekening → tunai), bukan pengeluaran.
- Transfer hanya memakai akun yang terdaftar di Dompet (akun tunai bawaan tetap tersedia); ID, nama, atau alias akun dikenali.
- Pemilihan akun untuk pemasukan dan kedua sisi transfer memakai dropdown dari daftar akun yang dikelola di Dompet.
- Top-up e-wallet milik sendiri dicatat sebagai transfer ke akun e-wallet terdaftar, bukan pengeluaran. Top-up e-wallet orang lain dan kartu uang elektronik (mis. Flazz, e-money, Brizzi, e-toll) dicatat sebagai satu pengeluaran; saldo kartu tidak dilacak.
- "Hitung ulang dompet": pengguna mengetik jumlah uang tunai saat ini. Selisih dengan saldo tercatat otomatis dicatat sebagai transaksi kategori **tunai tak tercatat**.
- Pengingat opsional (mis. tiap malam) untuk hitung ulang.

**F4. Bensin dalam rupiah**
- `bensin 30rb` → perkiraan liter = nominal ÷ harga per liter.
- Harga per liter diatur pengguna dan punya riwayat berlaku sejak tanggal tertentu. **Tidak ditanam di kode.**
- Odometer opsional. Jika ada dua pengisian bertanda `penuh` dengan odometer, hitung km/liter dengan metode isi penuh ke isi penuh.
- Laporan: biaya bensin per minggu/bulan dan rata-rata interval pengisian.

**F5. Riwayat & koreksi**
- Daftar transaksi per hari, bisa diedit atau dihapus (sebagai event, lihat `docs/SYNC-FORMAT.md`).
- Undo cepat setelah simpan.

### 6.2 Fase 2

- **F6. Input dari screenshot transaksi.** Android: Share → aplikasi. Web: upload. OCR di perangkat, lalu parser template per aplikasi (GoPay, OVO, DANA, ShopeePay, m-banking/QRIS). **Layar konfirmasi wajib** sebelum simpan.
- **F7. Tombol cepat otomatis** dari transaksi yang paling sering (mis. `parkir 2rb`).
- **F8. Rute rutin** untuk perkiraan jarak tanpa odometer (mis. "Rumah ↔ Kantor = 12 km"). Hasilnya ditandai sebagai perkiraan.
- **F9. Sync Google Drive + web UI** (bisa dimulai di Fase 2 kalau Fase 1 sudah dipakai sendiri ≥ 2 minggu).

### 6.3 Fase 3

- **F10. Baca notifikasi e-wallet/bank (Android).** Bisa dinyalakan atau dimatikan per sumber. Default: mati.
- **F11. Deteksi duplikat** antara notifikasi, screenshot, dan input manual.
- **F12. Tag proyek/klien** (`#klienA`) dan ringkasan biaya per tag. Ini hanya tag, **bukan** project tracker.
- **F13. Server sync opsional (Go)** untuk pengguna yang punya VPS.
- **F14. Enkripsi passphrase end-to-end** untuk file di Drive/server.

## 7. Bukan tujuan (non-goals)

- Akuntansi, pembukuan bisnis, pajak, investasi, kripto.
- Scraping internet banking atau memakai kredensial bank.
- Pelacakan jarak otomatis via GPS.
- Membagikan data antar pengguna atau dompet bersama.
- Project tracker penuh.
- Distribusi iOS native pada tahap ini.
- Akun pengguna, login buatan sendiri, atau database milik pengelola.

## 8. Metrik keberhasilan (dipakai sendiri dulu)

- Pengelola memakai aplikasi ≥ 14 hari berturut-turut tanpa kembali ke spreadsheet.
- ≥ 90% pengeluaran harian tercatat (dicek dengan hitung ulang dompet: porsi "tunai tak tercatat" < 10%).
- Waktu input median ≤ 2 detik.
- Nol permintaan jaringan selain yang tercantum di `docs/PRIVACY.md`.

## 9. Kebutuhan non-fungsional

- **Offline penuh** untuk semua fitur kecuali sync dan cek update.
- **Uang disimpan sebagai bilangan bulat rupiah** (`Long`/`bigint`), tidak pernah float.
- **Bahasa UI:** Indonesia (default), dengan string di resource agar bisa diterjemahkan.
- **Aksesibilitas:** ukuran sentuh ≥ 48dp, kontras WCAG AA, mendukung font besar sistem.
- **Kompatibilitas data:** versi lama aplikasi tidak boleh rusak saat membaca data dari versi baru (lihat `docs/SYNC-FORMAT.md`).

## 10. Layar utama (untuk desain)

1. **Beranda:** angka besar sisa jatah hari ini, kotak input cepat, tombol cepat, 5 transaksi terakhir.
2. **Konfirmasi:** dipakai untuk input dari screenshot/notifikasi (nominal, kategori, akun, catatan, Simpan/Ubah).
3. **Riwayat:** per hari, dengan total.
4. **Bensin:** biaya per periode, liter perkiraan, km/liter (jika ada data odometer).
5. **Dompet:** saldo per akun, hitung ulang tunai, transfer.
6. **Pengaturan:** jatah harian, carry, kategori, harga bensin, rute rutin, sync, sumber notifikasi, enkripsi, cek update.
7. **Onboarding:** satu layar saat aplikasi pertama dibuka (log event lokal kosong): uang tunai sekarang, akun lain beserta saldo (opsional), jatah harian (opsional), tombol **Mulai** dan **Lewati** (ADR-022).

## 11. Pertanyaan terbuka

| # | Pertanyaan | Catatan |
|---|---|---|
| Q1 | Nama aplikasi/proyek: **`ruviia`** (lowercase), package name Android **`com.eryzee.ruviia`** (diputuskan 2026-12-06, ADR-015; menggantikan ADR-012/014) | Tidak bisa diganti setelah rilis publik |
| Q2 | Lisensi | **Diputuskan (2026-12-06): Apache-2.0 untuk seluruh repo** (ADR-013). Lisensi permisif: boleh dipakai/diubah/dibagikan termasuk sumber tertutup, dengan syarat atribusi & pemberitahuan lisensi tetap disertakan |
| Q3 | Mesin OCR Android | Tesseract (open-source penuh) vs ML Kit on-device (lebih akurat, tapi library proprietary) |
| Q4 | Kepatuhan syarat layanan Drive API untuk sync | Baca ulang syarat layanan sebelum mengerjakan F9 |
| Q5 | Detail & biaya pendaftaran Android Developer Console | Pengelola akan mendaftar. Cek langsung di konsol |
| Q6 | Cara login Google di web UI | (a) Redirect OAuth tanpa memuat script Google, sesuai aturan tanpa pihak ketiga; atau (b) library Google Identity Services dari server Google, sebagai pengecualian yang dicatat di ADR. Putuskan di M5 |
