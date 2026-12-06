# Privasi & Model Ancaman — ruviia

## 1. Janji privasi

1. Pengelola proyek **tidak menyimpan, menerima, atau melihat** data keuangan pengguna.
2. Tidak ada akun buatan pengelola. Identitas untuk sync = akun Google milik pengguna.
3. Tidak ada analytics, pelacak, iklan, atau crash reporter pihak ketiga.
4. Semua fitur berjalan offline, kecuali sync dan cek update (opsional).

## 2. Daftar koneksi jaringan yang diizinkan

Ini **daftar lengkap**. Kode yang menambah tujuan jaringan baru wajib memperbarui daftar ini dan mencatatnya di `docs/DECISIONS.md`.

| Tujuan | Kapan | Dari |
|---|---|---|
| Google OAuth / Identity | Pengguna menyalakan sync Drive | Android, web |
| Google Drive API | Sync aktif | Android, web |
| Server sync milik pengguna | Pengguna memilih server sendiri (Fase 3) | Android, web |
| GitHub Releases API | Pengguna menyalakan cek update (default mati) | Android |
| Domain web UI | Memuat file statis web UI | Browser |

Tidak ada koneksi lain. Font, ikon, dan library disertakan di dalam bundle (tanpa CDN).

## 3. Izin Android

| Izin | Untuk | Kapan diminta |
|---|---|---|
| Internet | Sync | Hanya bila sync dinyalakan (izin Internet sendiri tidak memunculkan dialog, tapi kodenya tidak membuka koneksi sebelum sync aktif) |
| Notification listener | F10 | Hanya saat pengguna menyalakan fitur baca notifikasi |
| Notifikasi | Pengingat hitung ulang dompet | Saat pengingat dinyalakan |

Tidak meminta: lokasi, kontak, SMS, kamera (screenshot dipilih lewat Share atau pemilih berkas), atau penyimpanan luas.

## 4. Model ancaman (ringkas)

| Ancaman | Mitigasi |
|---|---|
| Pengelola menyalahgunakan data | Pengelola tidak pernah menerima data (arsitektur local-first) |
| JS web UI diganti untuk mencuri data | Open-source, build dari tag via CI, tanpa pihak ketiga, CSP ketat, opsi menjalankan web UI lokal dari zip rilis |
| Akun Google pengguna dibobol | Di luar kendali aplikasi. Enkripsi passphrase opsional (Fase 3) membuat file Drive tidak terbaca |
| HP hilang | Gunakan kunci layar perangkat. Kunci aplikasi (PIN/biometrik) dipertimbangkan di Fase 3 |
| Aplikasi lain membaca data | Data di penyimpanan privat aplikasi. Tidak ada server localhost |
| APK palsu beredar | Checksum di Release, kunci tanda tangan tetap, aplikasi terdaftar atas developer terverifikasi |

## 5. Data notifikasi (Fase 3)

- Hanya notifikasi dari sumber yang dinyalakan pengguna yang dibaca.
- Hanya nominal, merchant/penerima, waktu, dan nomor referensi yang diambil. Teks notifikasi mentah **tidak disimpan**.
- Hasilnya masuk ke layar konfirmasi atau antrean "perlu dicek", bukan langsung tersimpan diam-diam (default).
