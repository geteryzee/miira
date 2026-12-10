# Panduan Rilis — ruviia

Panduan operasional pengelola untuk menyiapkan kunci tanda tangan, mengelola GitHub Actions secrets, memverifikasi aplikasi di Android Developer Console, serta menerbitkan rilis resmi dari tag `vX.Y.Z`.

Rujukan utama kebijakan distribusi ada di [`docs/DISTRIBUTION.md`](./DISTRIBUTION.md) dan [`docs/DECISIONS.md`](./DECISIONS.md) (ADR-008, ADR-013, ADR-015).

---

## 1. Prasyarat sebelum membuat rilis

- [ ] Branch utama bersih dan semua workflow CI reguler (`core.yml`, `android.yml`, `web.yml`, `server.yml`) hijau.
- [ ] Untuk rilis publik pertama: pendaftaran developer terverifikasi di Android Developer Console (`docs/DISTRIBUTION.md` §3, PRD Q5) sudah disiapkan.
- [ ] Keystore rilis permanen sudah dibuat dan dicadangkan offline (Langkah 2).
- [ ] Keempat GitHub Actions secrets sudah diisi (Langkah 3).

---

## 2. Keystore rilis permanen & cadangan offline

> [!CAUTION]
> **Satu kunci untuk selamanya.** Jangan pernah membuat ulang, mengganti, atau menghilangkan keystore rilis. Jika kunci hilang, pengguna tidak dapat memperbarui APK tanpa uninstall. Jangan pernah menaruh file `.jks`/`.keystore`/`.p12` atau password-nya di dalam folder repo.

### 2.1 Membuat keystore (sekali seumur hidup proyek)

Buat folder khusus di luar repo, lalu jalankan `keytool` (bawaan JDK 21):

```bash
mkdir -p ~/.ruviia-keys
chmod 700 ~/.ruviia-keys

keytool -genkeypair -v \
  -keystore ~/.ruviia-keys/ruviia-release.jks \
  -storetype PKCS12 \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -alias ruviia-release

chmod 600 ~/.ruviia-keys/ruviia-release.jks
```

Catatan pengisian X.509: `CN`/`OU`/`O`/`L`/`ST`/`C` menjadi metadata **publik** di dalam sertifikat APK. `L` (kota) dan `ST` (provinsi) boleh dikosongkan bila diinginkan.

### 2.2 Mencetak sidik jari publik (`SHA-1` & `SHA-256`)

```bash
keytool -list -v \
  -keystore ~/.ruviia-keys/ruviia-release.jks \
  -alias ruviia-release
```

Simpan nilai **`SHA1`** (untuk OAuth client Android di M4) dan **`SHA256`** (untuk Android Developer Console dan verifikasi APK).

### 2.3 Cadangan offline di minimal 2 lokasi fisik berbeda

Simpan file asli `ruviia-release.jks`, alias, password keystore, dan catatan `SHA-1`/`SHA-256` di minimal **2 lokasi fisik berbeda** di luar repo (mis. lampiran di password manager terenkripsi + media flashdisk/drive offline terenkripsi). Uji baca ulang setiap salinan dengan `keytool -list -v` agar yakin cadangan tidak korup.

---

## 3. Mengisi GitHub Actions Secrets

Encode keystore menjadi base64 satu baris tanpa newline (`-w 0`):

```bash
# Wayland (langsung ke clipboard)
base64 -w 0 ~/.ruviia-keys/ruviia-release.jks | wl-copy

# Atau X11
base64 -w 0 ~/.ruviia-keys/ruviia-release.jks | xclip -selection clipboard
```

Buka repo GitHub **Settings → Secrets and variables → Actions → Repository secrets → New repository secret**, lalu tambahkan 4 entri dengan nama persis berikut:

| Nama Secret | Isi |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Output teks base64 1 baris dari `ruviia-release.jks` |
| `ANDROID_KEYSTORE_PASSWORD` | Password keystore |
| `ANDROID_KEY_ALIAS` | Alias kunci (mis. `ruviia-release`) |
| `ANDROID_KEY_PASSWORD` | Password kunci (sama dengan `ANDROID_KEYSTORE_PASSWORD` untuk PKCS12) |

Setelah selesai, bersihkan file sementara (jika ada) dan timpa isi clipboard dengan teks biasa.

---

## 4. Pendaftaran Android Developer Console (Indonesia)

Sesuai [`docs/DISTRIBUTION.md`](./DISTRIBUTION.md) §3, sejak 30 September 2026 aplikasi Android di perangkat bersertifikat di Indonesia perlu terdaftar atas nama developer terverifikasi:

1. Daftar dan selesaikan verifikasi identitas di Android Developer Console.
2. Daftarkan package name **`com.eryzee.ruviia`** beserta sidik jari **`SHA-256`** kunci rilis dari Langkah 2.2.
3. Periksa kembali panduan resmi terbaru sebelum rilis publik: <https://developer.android.com/developer-verification/guides>.

---

## 5. Penomoran versi & checklist sinkronisasi

### 5.1 Skema versi dan `versionCode` deterministik

Workflow `.github/workflows/release.yml` membaca versi dari tag `vX.Y.Z` atau `vX.Y.Z-<prerelease>`:

- **`versionName`:** tag tanpa awalan `v` (contoh: `v0.1.0` → `0.1.0`, `v0.1.0-rc.1` → `0.1.0-rc.1`).
- **`versionCode`:** dihitung deterministik dengan batas `major <= 2000`, `minor <= 99`, `patch <= 99`:

```text
versionCode = major * 1_000_000 + minor * 10_000 + patch * 100 + offset
```

- Rilis stabil (`vX.Y.Z`): `offset = 99`.
- Prarilis (`vX.Y.Z-<prerelease>`): `offset = N` (`0`–`98`) dari angka akhiran prarilis (mis. `-rc.1` → `1`, `-test` → `0`).
- Contoh urutan naik: `v0.0.1-test` (`100`) < `v0.0.1` (`199`) < `v0.1.0-rc.1` (`10001`) < `v0.1.0` (`10099`) < `v0.1.1` (`10199`) < `v1.0.0` (`1000099`).

### 5.2 Checklist sebelum membuat tag stabil `vX.Y.Z`

Job `validate` di `release.yml` akan **gagal cepat** untuk tag stabil jika file berikut belum selaras dengan `X.Y.Z`:

1. [`core/src/commonMain/kotlin/com/eryzee/ruviia/core/Version.kt`](../core/src/commonMain/kotlin/com/eryzee/ruviia/core/Version.kt) → `const val APP_VERSION: String = "X.Y.Z"`.
2. [`web/package.json`](../web/package.json) → `"version": "X.Y.Z"`.
3. [`android/build.gradle.kts`](../android/build.gradle.kts) → nilai fallback `versionName` (`?: "X.Y.Z"`).
4. [`CHANGELOG.md`](../CHANGELOG.md) → seksi `## [X.Y.Z]` sudah diisi, wajib menyertakan subbagian **`### Perubahan format data`** dan tautan panduan.

---

## 6. Uji pipeline sebelum rilis resmi

1. **Dry-run tanpa membuat Release publik:**
   Jalankan workflow **`release`** secara manual dari tab **Actions → Run workflow** (`workflow_dispatch`). Job akan memvalidasi tag uji (default `v0.1.0-dryrun`), menjalankan `generate.mjs --check`, `:core:allTests`, build Android (bertanda tangan bila secrets sudah diisi, atau unsigned-dryrun bila belum), dan mengemas zip web UI tanpa menerbitkan GitHub Release.
2. **Uji tag prarilis penuh (opsional, mis. `v0.0.1-test`):**
   ```bash
   git tag -a v0.0.1-test -m "Uji pipeline rilis"
   git push origin v0.0.1-test
   ```
   Tag dengan sufiks `-test` otomatis diterbitkan sebagai **Pre-release** dan tidak menuntut perubahan versi `0.1.0` di source.
   Setelah verifikasi selesai, bersihkan tag/prerelease uji:
   ```bash
   gh release delete v0.0.1-test --yes --cleanup-tag
   git tag -d v0.0.1-test
   ```

---

## 7. Menerbitkan rilis resmi (`vX.Y.Z`)

Setelah commit persiapan versi berada di branch utama dan CI hijau:

```bash
git tag -a v0.1.0 -m "Rilis ruviia v0.1.0"
git push origin v0.1.0
```

Pantau tab **Actions → release** hingga seluruh job (`validate`, `build-android`, `build-web`, `publish-release`) selesai hijau.

---

## 8. Verifikasi pasca-rilis

Unduh ketiga aset dari halaman GitHub Release (`ruviia-vX.Y.Z.apk`, `web-ui-vX.Y.Z.zip`, `checksums.txt`), lalu jalankan:

```bash
# 1. Cocokkan integritas SHA-256 semua aset
sha256sum -c checksums.txt

# 2. Verifikasi tanda tangan & cocokkan sidik jari sertifikat dengan Langkah 2.2
"$ANDROID_HOME/build-tools/37.0.0/apksigner" verify --verbose --print-certs ruviia-vX.Y.Z.apk
```

Pastikan sidik jari `SHA-256` sertifikat pada APK identik dengan keystore rilis Anda (dan sama dengan rilis sebelumnya). Pasang APK di perangkat uji (mis. di atas versi rilis sebelumnya via `adb install -r` atau installer perangkat tanpa uninstall) untuk memastikan upgrade berjalan mulus.

---

## 9. Catatan build release lokal (untuk kontributor / build sendiri)

- `:android:assembleDebug` dan `:android:connectedDebugAndroidTest` berjalan tanpa keystore atau secrets.
- Build debug memakai package `com.eryzee.ruviia.debug` dan `versionName` berakhiran `-debug`, sehingga terpasang berdampingan dengan APK rilis (`com.eryzee.ruviia`) tanpa menimpa atau menghapus datanya. Versi yang berjalan tampil di bagian bawah layar **Atur**.
- `:android:assembleRelease` secara bawaan **gagal cepat** bila kredensial signing tidak lengkap, agar APK rilis tidak pernah terbit tanpa tanda tangan secara tidak sengaja.
- Untuk build release bertanda tangan sendiri secara lokal, salin kredensial ke file `keystore.properties` di root repo (sudah di-gitignore; **jangan di-commit**) berisi `storeFile`, `storePassword`, `keyAlias`, dan `keyPassword`.
- Untuk sekadar menguji kompilasi release lokal tanpa menandatangani APK:
  ```bash
  ./gradlew :android:assembleRelease -PruviiaAllowUnsignedRelease=true
  ```
