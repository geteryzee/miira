# Distribusi & Rilis — ruviia

Saat ini distribusi **hanya lewat GitHub**: pengguna mengunduh dari Releases, atau build sendiri dari source.

## 1. Isi setiap Release

| File | Isi |
|---|---|
| `ruviia-vX.Y.Z.apk` | APK Android, ditandatangani kunci rilis resmi |
| `web-ui-vX.Y.Z.zip` | Web UI statis untuk self-host atau dijalankan lokal |
| `checksums.txt` | SHA-256 semua file |
| Catatan rilis | Perubahan, perubahan format data (jika ada), tautan panduan |

Semua artefak dibangun GitHub Actions dari tag `vX.Y.Z`, bukan dari laptop pengelola.

## 2. Kunci tanda tangan APK

- **Satu kunci untuk selamanya.** Jika kunci hilang atau berganti, pengguna tidak bisa update tanpa uninstall.
- Simpan keystore + password sebagai GitHub Actions secrets (keystore dalam bentuk base64).
- Simpan cadangan offline (mis. dua lokasi fisik berbeda).
- Pendaftaran aplikasi di Android Developer Console dan OAuth client Android sama-sama terikat ke sidik jari kunci ini.

## 3. Verifikasi developer Android (Indonesia)

Sejak 30 September 2026, aplikasi yang diinstal di perangkat Android bersertifikat di Indonesia harus terdaftar atas nama developer terverifikasi. Aplikasi tidak terdaftar hanya bisa dipasang lewat "advanced flow" yang lebih ribet, atau lewat ADB.

Langkah pengelola:
1. Daftar dan verifikasi identitas di Android Developer Console.
2. Daftarkan package name aplikasi beserta sidik jari kunci rilis.
3. Cek ulang ketentuan terbaru sebelum rilis publik: https://developer.android.com/developer-verification/guides

Build hasil kompilasi sendiri (kunci berbeda) tidak terdaftar. Orang yang build sendiri memasangnya lewat ADB atau advanced flow.

## 4. Update aplikasi

- **Disarankan:** Obtainium, untuk memantau GitHub Releases dan memperbarui APK.
- **Opsional di aplikasi:** cek versi baru via GitHub Releases API. **Default mati**, karena mengaktifkannya berarti HP menghubungi GitHub.

## 5. Web UI

- Versi resmi di-host pengelola di domainnya, dilayani oleh `server/` (Go) dengan header keamanan.
- Web UI selalu versi terbaru. Karena itu format data wajib kompatibel ke belakang (`docs/SYNC-FORMAT.md` §7).

## 6. Build sendiri & OAuth client sendiri

Login Google terikat ke identitas aplikasi:
- **Android:** package name + SHA-1 kunci tanda tangan.
- **Web:** origin (domain) tempat web UI dibuka.

Jadi siapa pun yang build dengan kunci sendiri, atau meng-host web UI di domain lain, harus:
1. Membuat project di Google Cloud Console dan mengaktifkan Google Drive API.
2. Mengatur OAuth consent screen dengan scope `https://www.googleapis.com/auth/drive.file` saja.
3. Membuat OAuth client tipe Android (package + SHA-1) dan/atau Web (origin domain).
4. Mengisi client ID ke konfigurasi build (`local.properties` / `.env`, **tidak di-commit**).

Panduan langkah demi langkah ditulis di `docs/BUILD-YOURSELF.md` saat M4 dikerjakan.

## 7. Prasyarat build dari source

- JDK + Android SDK/NDK (untuk `android/` dan `core/`)
- Node.js (untuk `web/`)
- Go (untuk `server/`)

Versi persis dikunci di file build masing-masing modul.

## 8. iOS

Belum ada distribusi iOS. Pengguna iPhone memakai web UI (Safari → Bagikan → Tambahkan ke Layar Utama).
