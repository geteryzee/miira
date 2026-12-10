# Berkontribusi ke ruviia

Terima kasih sudah mau membantu. Dokumen ini berisi aturan baku pengembangan ruviia: apa yang
dijaga, alasannya, dan cara memastikan perubahanmu siap di-review. Aturan khusus tiap modul ada di
`README.md` modul tersebut (`core/`, `android/`, `web/`, `server/`, `design/`).

Bila dokumen ini bertentangan dengan `docs/`, yang berlaku adalah `docs/`. Tolong laporkan
pertentangannya lewat issue.

## 1. Sebelum mulai

- Baca [`README.md`](README.md) dan prinsip produk di [`docs/PRD.md`](docs/PRD.md) §4. Setiap
  perubahan dinilai dari dampaknya pada input ≤ 2 detik dan angka "sisa jatah hari ini".
- Cek [issue](../../issues) yang sudah ada. Untuk fitur baru, perubahan UI, atau perubahan yang
  menyentuh lebih dari satu modul, buka issue dulu dan tunggu kesepakatan arah sebelum menulis kode.
- Hal yang memang tidak akan dikerjakan tercantum di [`docs/PRD.md`](docs/PRD.md) §7 (bukan tujuan).

## 2. Prinsip yang tidak bisa ditawar

ruviia menjanjikan bahwa data keuangan pengguna tidak pernah keluar dari kendali mereka.
Karena itu, perubahan yang melanggar butir berikut tidak akan diterima:

- **Tanpa pelacak.** Tidak ada analytics, iklan, atau crash reporter pihak ketiga.
- **Tanpa aset jarak jauh.** Font, ikon, script, dan library di-bundle. Tidak ada CDN atau SDK
  yang dimuat saat runtime.
- **Jaringan hanya ke tujuan yang terdaftar** di [`docs/PRIVACY.md`](docs/PRIVACY.md) §2, dan baru
  terjadi setelah pengguna menyalakan sync atau cek update. Menambah tujuan baru berarti
  memperbarui `docs/PRIVACY.md` §2 dan menulis ADR baru.
- **Izin Android hanya yang ada** di `docs/PRIVACY.md` §3.
- **Rahasia tidak pernah di-commit.** Client ID OAuth, keystore, dan password disimpan di
  `local.properties`, `keystore.properties`, `.env`, atau GitHub secrets.

## 3. Menyiapkan lingkungan

| Alat | Versi | Sumber versi |
|---|---|---|
| JDK | 21 | `.github/workflows/*.yml` |
| Gradle | 9.9.3 (wrapper, tidak perlu dipasang) | `gradle/wrapper/gradle-wrapper.properties` |
| Android SDK | platform 37.1, build-tools 37.0.0 | `android/build.gradle.kts`, `.github/workflows/android.yml` |
| Node.js | 26.14.0 | `web/.nvmrc` |
| pnpm | 12.15.0 | `web/package.json` (`packageManager`) |
| Go | 1.27.4 | `server/go.mod` |

Build Android butuh `local.properties` berisi `sdk.dir=<lokasi Android SDK>`. File ini tidak di-commit.

## 4. Build dan test

Jalankan test untuk setiap modul yang kamu ubah sebelum membuka PR.

| Modul | Build | Test |
|---|---|---|
| core | `./gradlew :core:jsProductionLibraryDistribution` | `./gradlew :core:allTests` |
| android | `./gradlew :android:assembleDebug` | `./gradlew :android:connectedDebugAndroidTest` (butuh perangkat/emulator) |
| web | `cd web && pnpm build` | `cd web && pnpm exec tsc --noEmit` |
| server | `cd server && go build ./...` | `cd server && go test ./...` |
| design | `node design/generator/generate.mjs` | `node design/generator/generate.mjs --check` |

CI menjalankan perintah yang sama dengan filter path (lihat `.github/workflows/README.md`).

## 5. Aturan data

Aturan ini menjaga agar data pengguna tetap benar setelah bertahun-tahun dan di banyak perangkat.

- **Uang selalu bilangan bulat rupiah.** Di Kotlin pakai `Long`; di TypeScript pakai `bigint`, atau
  `number` yang divalidasi dengan `Number.isSafeInteger`. Jangan pernah memakai `Float`, `Double`, atau
  float JS untuk menyimpan atau menghitung uang, karena pembulatannya bisa menggeser saldo.
- **Waktu transaksi memakai ISO 8601 lengkap dengan offset**, misalnya `2026-12-06T12:30:00+07:00`.
  Tanpa offset, urutan dan tanggal transaksi bisa salah saat pengguna berpindah zona waktu.
- **ID memakai ULID** (`deviceId`, `id` event). Lihat `docs/SYNC-FORMAT.md` §2–3.
- **Data hanya berubah lewat event append-only.** Edit dan hapus dicatat sebagai event baru, tidak
  mengubah baris lama. Inilah yang membuat sync antar perangkat bisa di-merge secara deterministik.
- **Harga bensin per liter tidak ditanam di kode** (`docs/PRD.md` F4). Harga selalu diatur pengguna.
- **Perubahan bentuk event, file sync, aturan merge, atau snapshot** wajib mengikuti
  `docs/SYNC-FORMAT.md` §7. Perubahan yang mengubah arti atau tipe field menaikkan `formatVersion`
  dan butuh catatan migrasi di `docs/DECISIONS.md`. Aplikasi lama di HP pengguna harus tetap bisa
  membaca data dari versi baru.

## 6. Pembagian modul

- **`core/`: hanya logika murni** (parser, jatah harian, saldo, bensin, event, merge). Tidak boleh ada
  I/O, database, jaringan, UI, atau pembacaan jam sistem secara langsung; waktu dan ID masuk lewat
  parameter. Logika yang dipakai lebih dari satu platform harus tinggal di sini, bukan di `android/`
  atau `web/`, supaya Android dan web selalu menghitung hal yang sama.
- **Setiap kode logika baru di `core/` disertai test.** Parser memakai test berbasis tabel yang
  memuat setiap baris tabel `docs/ARCHITECTURE.md` §5, ditambah kasus negatif. Merge diuji dengan
  urutan event yang diacak.
- **`android/` dan `web/`** berisi UI dan penyimpanan lokal, lalu memanggil `core/`. Event dibentuk
  oleh `core/`, tidak dirakit manual.
- **`server/`** (Go) hanya untuk server statis web UI dan server sync opsional. Tidak ada server
  HTTP lokal di HP (ADR-006).

Detail tiap modul ada di `README.md` masing-masing. Setiap direktori baru yang masuk repo juga
disertai `README.md` singkat berisi tujuan, isi penting, dan batasannya (pengecualian: direktori
hasil build yang diabaikan git).

## 7. UI dan desain

- **Nilai visual hanya dari design token.** Warna, tipografi, spasi, radius, dan elevasi diambil
  dari `design/tokens.json` lewat generator. File hasil generate (mis. `android/.../theme/Tokens.kt`,
  `web/src/styles/tokens.css`) tidak diedit manual; ubah `tokens.json`, lalu jalankan generator.
- **Tampilan mengikuti sistem komponen ruviia**, bukan tampilan bawaan Material. Pakai komponen
  yang sudah ada dulu; aturan lengkapnya di [`docs/UI-PORTING.md`](docs/UI-PORTING.md). Untuk
  komponen yang benar-benar baru, ajukan usulan lewat issue terlebih dahulu.
- **String UI tidak ditulis langsung di kode.** Android memakai `res/values/strings.xml`; web
  memakai file string terjemahan.
- **Aksesibilitas** (`docs/PRD.md` §9): target sentuh ≥ 48dp, kontras WCAG AA, tetap terpakai
  dengan font besar sistem, dan setiap elemen interaktif punya label.
- **Beranda tetap berpusat pada satu angka**, yaitu "sisa jatah hari ini". Perubahan pada alur
  input cepat tidak boleh menambah ketukan atau ketikan tanpa kesepakatan di issue.

## 8. Dependency baru

Saat mengusulkan dependency baru, sebutkan di PR:

1. Alasan dibutuhkan dan alternatif yang sudah dipertimbangkan.
2. Lisensi, yang harus kompatibel dengan Apache-2.0.
3. Perkiraan tambahan ukuran APK atau bundle.

Dependency yang membuka koneksi jaringan saat runtime ditolak, kecuali tujuannya tercantum di
`docs/PRIVACY.md` §2. Versi dikunci di file build (Gradle version catalog, `pnpm-lock.yaml`,
`go.mod`); jangan memakai versi dinamis.

## 9. Keputusan proyek

- Keputusan arah proyek dicatat sebagai ADR di [`docs/DECISIONS.md`](docs/DECISIONS.md). ADR
  berstatus **Terkunci** hanya bisa diubah oleh ADR baru yang menggantikannya, dengan format
  konteks → keputusan → alternatif yang ditolak → konsekuensi.
- Bila perubahanmu tampak menuntut perubahan keputusan, tulis draf ADR di issue atau PR. Keputusan
  akhir ada di pengelola.
- Pertanyaan terbuka di `docs/PRD.md` §11 diputuskan oleh pengelola. Silakan memberi masukan di
  issue, tapi jangan mengimplementasikan salah satu jawaban sebelum diputuskan.

## 10. Alur Git dan pull request

- **Branch:** `feat/<ringkas>` untuk fitur, `fix/<ringkas>` untuk perbaikan,
  `docs/<ringkas>` untuk dokumen.
- **Commit:** [Conventional Commits](https://www.conventionalcommits.org/) dalam Bahasa Indonesia,
  `<type>(<scope>): <ringkasan>`, misalnya `feat(core): parse sufiks jt`. `scope` salah satu dari
  `core`, `android`, `web`, `server`, `design`, `docs`, `ci`. Perubahan lintas modul boleh satu
  commit dengan scope modul utama.
- **Satu PR untuk satu topik.** Tautkan issue dengan `Closes #<nomor>` di deskripsi PR, supaya
  issue tertutup otomatis saat PR di-merge.
- **Usulan di luar topik PR** (fitur tambahan, refactor besar) dibuka sebagai issue terpisah, tidak
  diselipkan ke PR yang sedang berjalan.
- **Keystore rilis dan proses rilis** hanya ditangani pengelola (`docs/RELEASING.md`).

### Checklist sebelum minta review

- [ ] Test semua modul yang diubah lulus (§4). Tempel ringkasan hasilnya di PR.
- [ ] Logika baru di `core/` punya test.
- [ ] Tidak ada nilai visual literal, string UI yang ditulis langsung, atau tampilan Material bawaan.
- [ ] Tidak ada koneksi jaringan, izin, atau dependency baru di luar `docs/PRIVACY.md`.
- [ ] Untuk perubahan UI: screenshot tema terang dan gelap, serta dengan font besar.
- [ ] Dokumen terkait (`docs/`, README modul, `CHANGELOG.md`) ikut diperbarui bila perilaku berubah.

## 11. Bahasa

- Dokumen, pesan commit, deskripsi PR, dan string UI: **Bahasa Indonesia**.
- Identifier kode (nama kelas, fungsi, variabel, field JSON): **Bahasa Inggris**.

## 12. Melaporkan bug

Sertakan:

- Versi aplikasi (nama file APK atau tag rilis).
- Perangkat dan versi Android, atau browser untuk web UI.
- Langkah reproduksi, perilaku yang terjadi, dan perilaku yang diharapkan.
- Screenshot bila menyangkut tampilan.

Jangan menyertakan data keuangan pribadi yang asli; ganti dengan contoh.

## 13. Lisensi

Dengan mengirim kontribusi, kamu setuju kontribusimu dilisensikan di bawah
[Apache License 2.0](LICENSE), sama seperti seluruh repo (ADR-013).
