# Catatan Keputusan (ADR) — ruviia

Setiap keputusan yang mengubah arah proyek dicatat di sini. Format: konteks → keputusan → alternatif yang ditolak → konsekuensi. Keputusan berstatus **Terkunci** tidak boleh diubah tanpa entri baru yang menggantikannya.

---

## ADR-001 — Fokus produk: pengeluaran harian pribadi
**Status:** Terkunci (2026-12-06)
**Konteks:** Beberapa ide dieksplorasi lebih dulu (monitor tender, pemindai lisensi font, pustaka CMF, sinkron clipboard). Ide-ide itu terasa terlalu segmented atau korporat, atau sudah punya banyak alternatif gratis (clipboard: PairDrop, RealtimeClipboard, dll.).
**Keputusan:** Pencatat pengeluaran harian pribadi. Diferensiasinya: input super cepat berbahasa Indonesia, angka "sisa jatah hari ini", dukungan tunai, bensin tanpa odometer, dan konteks e-wallet Indonesia.
**Konsekuensi:** Fitur dinilai dari dampaknya terhadap jumlah ketikan atau tap. Project tracker penuh ditolak (terlalu kompleks).

## ADR-002 — Local-first, data milik pengguna
**Status:** Terkunci
**Keputusan:** Data disimpan di perangkat pengguna dan disinkronkan lewat penyimpanan milik pengguna. Eryzee tidak menyimpan data siapa pun dan tidak menyediakan akun.
**Alternatif ditolak:** Web app dengan server pusat (Eryzee memegang data, atau pengguna harus bisa deploy).

## ADR-003 — Sync lewat Google Drive pengguna, izin `drive.file`
**Status:** Terkunci
**Keputusan:** Izin `drive.file` (non-sensitive). File dibuat aplikasi dan **terlihat** di Drive pengguna.
**Alternatif ditolak:** `drive.appdata` (folder tersembunyi, kurang transparan bagi pengguna); izin `drive` penuh (restricted, butuh audit keamanan, dan melanggar prinsip akses minimum).
**Catatan:** Syarat layanan Drive API dibaca ulang sebelum mengerjakan sync (PRD Q4).

## ADR-004 — Web UI statis di domain Eryzee, tanpa data
**Status:** Terkunci
**Keputusan:** Eryzee meng-host file statis. Browser login Google dan berbicara langsung ke Drive pengguna. Tanpa script pihak ketiga, dengan CSP ketat. Web UI juga dirilis sebagai zip untuk self-host atau dijalankan lokal.
**Konsekuensi:** Pengguna tetap harus percaya pada JS yang dikirim. Mitigasinya: kode open-source, build dari tag rilis, tanpa pihak ketiga, dan opsi menjalankan lokal.
**Terbuka:** cara login Google di web (PRD Q6). Bila library Google Identity Services dipakai, itu dicatat sebagai satu-satunya pengecualian script pihak ketiga lewat ADR baru.

## ADR-005 — UI native per platform + inti logika bersama di Kotlin Multiplatform
**Status:** Terkunci
**Keputusan:** Android memakai Kotlin + Jetpack Compose. Web memakai TypeScript. iOS nanti memakai SwiftUI. Logika bersama ada di `core/` (KMP, hanya logika).
**Alternatif ditolak:**
- *Tauri 2:* UI berbasis webview, tidak native. Dukungan mobile masih kurang matang.
- *Flutter:* menggambar UI sendiri, bukan native. Web berbasis canvas.
- *Electron:* tidak mendukung mobile.
- *Inti di Rust (UniFFI + WASM):* WASM-nya paling kecil, tapi menambah bahasa ketiga. Dipertimbangkan ulang hanya bila load pertama web UI menjadi masalah nyata.
- *Inti di Go:* butuh jembatan di setiap platform (gomobile ditolak Eryzee; JNI manual lebih berat), dan WASM Go berukuran beberapa MB.
- *Compose Multiplatform untuk web:* masih Beta. Web UI tetap TypeScript.

## ADR-006 — Go untuk server saja
**Status:** Terkunci
**Keputusan:** Go dipakai di `server/` untuk (1) server statis web UI dengan header keamanan, dan (2) server sync opsional untuk pengguna dengan VPS (Fase 3).
**Alternatif ditolak:** Go sebagai server HTTP lokal di dalam HP. Alasannya: pembatasan eksekusi binary di Android, siklus hidup proses yang rumit, port localhost bisa diakses aplikasi lain, dan lapisan HTTP yang tidak perlu.

## ADR-007 — Monorepo
**Status:** Terkunci
**Keputusan:** Satu repo dengan `core/`, `android/`, `web/`, `server/`, `ios/`, `design/`, dan `docs/`. CI memakai filter path.
**Alasan:** Satu pengembang, satu tag rilis untuk semua artefak, dan perubahan lintas lapisan dalam satu commit.

## ADR-008 — Distribusi hanya lewat GitHub (saat ini)
**Status:** Terkunci
**Keputusan:** APK dan zip web UI dirilis di GitHub Releases, dibangun oleh GitHub Actions dari tag. APK ditandatangani kunci tetap. Eryzee mendaftar sebagai developer terverifikasi di Android Developer Console, karena aturan verifikasi developer Android sudah berlaku di Indonesia sejak 30 September 2026. Update dianjurkan lewat Obtainium.
**Konsekuensi:** Pengguna iOS memakai web UI. Orang yang build sendiri perlu membuat OAuth client sendiri (lihat `docs/DISTRIBUTION.md`).

## ADR-009 — Prinsip latency
**Status:** Terkunci
**Keputusan:** Tulis lokal dulu; debounce/batch sync; log per perangkat per bulan; snapshot sebagai cache; service worker + IndexedDB di web. Pilihan bahasa dianggap bukan faktor latency utama untuk volume data aplikasi ini.

## ADR-010 — Input dari screenshot dan notifikasi bersifat opsional
**Status:** Terkunci
**Keputusan:** Screenshot (Fase 2) dan notifikasi (Fase 3, Android saja) adalah jalur input tambahan. Notifikasi bisa dinyalakan atau dimatikan per sumber dan default-nya mati. Selalu ada layar konfirmasi. Input manual harus sudah nyaman lebih dulu.

## ADR-011 — Bensin tanpa odometer
**Status:** Terkunci
**Keputusan:** Bensin dicatat dalam rupiah. Liter dihitung sebagai perkiraan dari harga per liter yang diatur pengguna (dengan riwayat). Odometer opsional dengan metode isi penuh ke isi penuh. Rute rutin dipakai untuk perkiraan jarak. GPS ditolak, karena browser menghentikan akses lokasi di background dan pelacakan lokasi butuh aplikasi native khusus.

## ADR-012 — Nama aplikasi dan proyek: ruviia
**Status:** Digantikan oleh ADR-015 (2026-12-06)
**Keputusan:** Nama aplikasi dan proyek adalah **ruviia** (lowercase). Berlaku untuk nama aplikasi/proyek, nama folder Drive (`/ruviia/`), nama artefak rilis (`ruviia-vX.Y.Z.apk`), dan nama repo. Nama kerja awal "Dompet Harian" sudah tidak dipakai.
**Catatan:** Keputusan ini diperbarui oleh ADR-015 (ganti nama proyek ke `ruviia`, semua lowercase) atas permintaan Eryzee sebelum rilis publik. Cek ketersediaan nama/ merek tetap jadi tugas manual Eryzee.

## ADR-013 — Lisensi: Apache-2.0 untuk seluruh repo
**Status:** Terkunci (2026-12-06)
**Konteks:** Q2 (PRD §11) membutuhkan keputusan lisensi sebelum repo publik. ruviia adalah proyek open-source (ADR-002, ADR-008) yang akan menerima kontribusi dan didistribusikan sebagai APK/zip/web. Eryzee menginginkan lisensi yang mengizinkan penggunaan, modifikasi, dan distribusi ulang termasuk dalam bentuk sumber tertutup, selama atribusi tetap ada.
**Keputusan:** Seluruh repo (kode `core/`, `android/`, `web/`, `server/`, `design/`, dokumentasi `docs/`, dan file root) dilisensikan di bawah **Apache License 2.0**. File kanonis: `LICENSE` di root. README mencantumkan lisensi dan pointer ke ADR ini.
**Alternatif ditolak:**
- *GPL-3.0-or-later (default) + AGPL-3.0-or-later (server):* copyleft kuat; turunan yang dibagikan/jasa jaringan (AGPL) wajib tetap open source. Tidak dipilih karena Eryzee ingin mengizinkan fork/redistribusi sumber tertutup dengan atribusi.
- *MIT / BSD / ISC:* permisif dan sederhana, tetapi tidak menyertakan *patent grant* eksplisit. Apache-2.0 dipilih karena tetap permisif (atribusi saja) sekaligus memberi perlindungan paten yang lebih jelas.
- *Pemisahan lisensi kode vs dokumentasi (mis. CC BY-SA untuk docs):* menambah kerumitan; untuk saat ini satu lisensi Apache-2.0 untuk seluruh repo lebih sederhana.
**Konsekuensi:** Pihak lain boleh memakai, memodifikasi, dan merilis ulang (termasuk komersial/sumber tertutup) dengan syarat menyertakan NOTICE/lisensi dan menyatakan perubahan. Dependency baru harus punya lisensi yang kompatibel dengan Apache-2.0 (dicatat saat menambah dependency, sesuai AGENTS). Kontribusi ke repo ini mengikuti lisensi repo kecuali dinyatakan lain.

## ADR-014 — Package name Android: `com.eryzee.ruviia`
**Status:** Digantikan oleh ADR-015 (2026-12-06)
**Konteks:** Q1 (PRD §11) menyisakan package name Android setelah nama aplikasi diputuskan (ADR-012/015).
**Keputusan:** Package name Android adalah **`com.eryzee.ruviia`**.
**Alternatif ditolak:** Namespace berbasis domain terbalik yang tidak dikendalikan Eryzee, atau nama placeholder. Dipilih namespace `com.eryzee.*` karena konsisten dengan identitas Eryzee (`geteryzee`/Eryzee).
**Konsekuensi:** Semua konfigurasi Android (Gradle `applicationId`/`namespace`, package Kotlin, manifest) wajib memakai `com.eryzee.ruviia`. Perubahan setelah rilis publik tidak didukung.

## ADR-015 — Ganti nama proyek ke `ruviia` (lowercase)
**Status:** Terkunci (2026-12-06)
**Konteks:** Setelah ADR-012/014, Eryzee menemukan nama sebelumnya sudah banyak dipakai dan memutuskan mengganti nama proyek sebelum rilis publik. Repo GitHub juga akan diganti namanya.
**Keputusan:** Nama aplikasi/proyek adalah **`ruviia`** (semua lowercase). Nama folder Drive `/ruviia/`, artefak rilis `ruviia-vX.Y.Z.apk` / `web-ui-vX.Y.Z.zip`, dan package name Android **`com.eryzee.ruviia`**. ADR ini menggantikan ADR-012 dan ADR-014.
**Alternatif ditolak:** Mempertahankan nama sebelumnya (bentrok pemakaian). Memakai huruf kapital campuran (tidak dipilih; Eryzee memilih lowercase).
**Konsekuensi:** Seluruh dokumen/kode/config harus memakai `ruviia`/`com.eryzee.ruviia`. History git ditulis ulang agar bersih dari nama lama, dan repo GitHub di-rename. Karena belum ada rilis publik, tidak ada kewajiban kompatibilitas nama lama.

## ADR-016 — Aturan pencatatan top-up
**Status:** Terkunci (2026-12-06)
**Konteks:** Top-up e-wallet dan kartu uang elektronik dapat merupakan pemindahan saldo milik sendiri atau pembayaran kepada pihak lain. Mencatat semuanya dengan cara yang sama akan membuat saldo akun atau total pengeluaran tidak akurat.
**Keputusan:** Top-up ke e-wallet milik sendiri dicatat sebagai transfer ke akun e-wallet yang sudah terdaftar. Top-up ke e-wallet orang lain dicatat sebagai satu pengeluaran biasa dari akun sumber. Top-up kartu uang elektronik seperti Flazz, e-money, Brizzi, dan e-toll juga dicatat sebagai satu pengeluaran biasa; saldo kartu tidak dilacak. Transfer hanya boleh memakai akun terdaftar (akun tunai bawaan tetap tersedia), dan input ID/nama/alias disimpan sebagai ID akun kanonis.
**Alternatif ditolak:** Mencatat seluruh top-up sebagai pengeluaran (top-up e-wallet sendiri akan dihitung ganda ketika pembelian berikutnya dicatat); melacak saldo kartu uang elektronik (menambah akun dan kompleksitas yang tidak dibutuhkan).
**Konsekuensi:** Transfer ke e-wallet sendiri tidak menambah pengeluaran harian; pembelian berikutnya dicatat sebagai pengeluaran dari e-wallet. Top-up ke orang lain atau kartu uang elektronik memakai alur pengeluaran biasa. Tidak ada jenis event sync baru: aturan memakai event transfer dan transaksi yang sudah ada.

## ADR-017 — Pemasukan dan saldo awal per akun
**Status:** Terkunci (2026-12-06)
**Konteks:** Pengguna perlu memasukkan saldo awal ke setiap dompet, serta mencatat pemasukan yang diterima melalui tunai, bank, atau e-wallet.
**Keputusan:** Sediakan menu Pemasukan untuk mencatat nominal ke satu akun yang terdaftar. Setiap penyimpanan menjadi transaksi berjenis pemasukan; transaksi yang sama dapat dipakai untuk mencatat saldo awal dan pemasukan berikutnya. Pemasukan menambah saldo akun dan tidak dihitung sebagai pengeluaran harian.
**Alternatif ditolak:** Mengubah saldo langsung tanpa event (mengurangi keterlacakan dan konsistensi sync); memakai transfer sebagai pemasukan (transfer harus selalu punya akun asal dan tujuan).
**Konsekuensi:** Riwayat mencatat pemasukan sebagai transaksi biasa dengan jenis `income`; format event yang ada sudah mendukungnya, sehingga tidak ada perubahan skema sync.

## ADR-018 — Pemilihan akun melalui dropdown
**Status:** Terkunci (2026-12-06)
**Konteks:** Input teks bebas untuk akun transfer mudah salah ketik dan tidak membantu pengguna melihat akun yang tersedia.
**Keputusan:** Pemilihan akun tujuan pemasukan serta akun sumber dan tujuan transfer dilakukan melalui dropdown yang diisi dari akun terdaftar di Dompet, termasuk akun Tunai bawaan. Akun historis yang belum didaftarkan tidak ditawarkan. Guard penghapusan akun yang sudah dipakai atau saldonya tidak nol tetap berlaku.
**Alternatif ditolak:** Mempertahankan teks bebas (rawan salah ketik); membuat akun otomatis dari teks (berisiko mencatat saldo ke akun yang tidak dimaksud).
**Konsekuensi:** Untuk memakai akun historis yang belum didefinisikan pada transfer/pemasukan, pengguna perlu mendaftarkannya di Dompet terlebih dahulu. Bentuk event dan aturan merge tidak berubah.

## ADR-019 — Kategori bawaan pengeluaran
**Status:** Terkunci (2026-12-06)
**Konteks:** Kategori bawaan perlu mencakup penggunaan kopi, produk digital, langganan, dan pengeluaran lain-lain tanpa menghilangkan kategori Transport yang sudah ada.
**Keputusan:** Pertahankan kategori harian Makan, Jajan, Transport, Bensin, dan Parkir; pindahkan kata kunci `kopi` dari Makan ke kategori Kopi yang juga termasuk jatah harian. Tambahkan Produk Digital, Langganan & Subskripsi, dan Lain-lain sebagai kategori yang tidak masuk jatah harian secara default.
**Alternatif ditolak:** Menghapus Transport (akan mengubah pilihan kategori transaksi lama); menggabungkan kopi ke Makan (tidak memberi pilihan kategori terpisah); memasukkan kategori non-harian ke jatah harian secara default.
**Konsekuensi:** Tebakan kata kunci dapat memilih kategori baru, tetapi kategori tidak mengubah bentuk event atau aturan merge. Pengguna tetap dapat mengoreksi tebakan kategori saat mencatat transaksi.

## ADR-020 — Pengeditan kategori
**Status:** Terkunci (2026-12-06)
**Konteks:** Kata kunci bawaan belum tentu sesuai dengan istilah yang dipakai setiap pengguna, dan kategori yang namanya diubah harus tetap cocok dengan transaksi historis.
**Keputusan:** Pengguna dapat mengubah nama, kata kunci, dan status jatah harian kategori bawaan maupun kategori buatan sendiri. Saat kategori diubah, ID-nya tetap; penambahan kategori tetap tersedia. Penghapusan kategori tidak termasuk cakupan ini.
**Alternatif ditolak:** Membuat ID baru ketika nama berubah (transaksi lama menjadi terpisah dari nama kategori yang baru); hanya mengizinkan kategori tambahan (kategori bawaan tetap tidak dapat dipersonalisasi).
**Konsekuensi:** Perubahan disimpan melalui event `category.upserted` yang sudah ada, sehingga format sync tidak berubah. Semua transaksi yang memakai ID tersebut mengikuti nama dan aturan kategori terbaru.

## ADR-021 — Validasi saldo dompet tidak boleh negatif
**Status:** Terkunci (2026-12-08)
**Konteks:** Sebelumnya hanya transfer yang direncanakan mencegah saldo sumber menjadi negatif, sementara pengeluaran dari Beranda masih dapat disimpan saat saldo dompet kurang atau nol sehingga saldo menjadi minus. Hasil pemakaian harian membutuhkan perlindungan agar baik pengeluaran, transfer, maupun pengeditan transaksi tidak pernah membuat saldo dompet menjadi negatif.
**Keputusan:** Pencatatan pengeluaran baru, transfer antar dompet, serta perubahan nominal/akun transaksi di UI dan repository ditolak sebelum event ditulis bila saldo dompet terdampak akan berkurang menjadi negatif. Batas pas (`saldo == nominal`, menghasilkan sisa `Rp 0`) tetap diizinkan. Untuk pengeditan pengeluaran lama atau data historis yang sudah bersaldo negatif, perubahan yang tidak memperburuk defisit saldo (misalnya koreksi kategori/catatan atau mengecilkan nominal pada akun yang sama) tetap diizinkan. `EventMerger` tetap toleran saat memutar ulang event historis atau menggabungkan sinkronisasi antarperangkat agar tidak ada data tersimpan yang hilang.
**Alternatif ditolak:** Tetap membiarkan pengeluaran menghasilkan saldo minus (menyembunyikan lupa input saldo awal/pemasukan dan membuat saldo dompet tidak akurat); memblokir replay event saat `EventMerger.merge()` (berisiko merusak kompatibilitas data historis dan merge deterministik multi-perangkat).
**Konsekuensi:** Pengguna perlu mencatat saldo awal atau pemasukan terlebih dahulu (lewat layar Pemasukan) atau memilih dompet lain yang saldonya mencukupi sebelum mencatat pengeluaran atau transfer. Tidak ada perubahan bentuk event atau `formatVersion` di `docs/SYNC-FORMAT.md`.
