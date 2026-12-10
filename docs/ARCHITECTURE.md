# Arsitektur — ruviia

Status: **TERKUNCI** per 6 Desember 2026. Alasan setiap keputusan ada di `docs/DECISIONS.md`.

## 1. Gambaran besar

```
┌──────────── HP Android ────────────┐        ┌──── Google Drive milik pengguna ────┐
│ UI: Kotlin + Jetpack Compose       │        │ /ruviia/                             │
│ Inti: modul core (Kotlin MP, JVM)  │  sync  │   events/<deviceId>/<YYYY-MM>.jsonl │
│ Data: SQLite (Room/SQLDelight)     │ ─────► │   snapshots/<YYYY-MM>.json          │
│ Sync worker di background          │        │   meta/...                          │
└────────────────────────────────────┘        └──────────────▲──────────────────────┘
                                                              │ sync (dari browser)
┌──────────── Browser (laptop / iPhone) ─────┐                │
│ Web UI statis (TypeScript)                 │ ───────────────┘
│ Inti: modul core (Kotlin MP → JS)          │
│ Data: IndexedDB + service worker (cache)   │
└────────────────────────────────────────────┘
        ▲ file statis saja (HTML/CSS/JS)
┌───────┴────────────────────────────┐   ┌───────── Opsional (Fase 3) ─────────┐
│ server/ (Go): web UI server        │   │ server/ (Go): sync server pribadi   │
│ di domain Eryzee, tanpa data       │   │ untuk pengguna yang punya VPS       │
└────────────────────────────────────┘   └─────────────────────────────────────┘
```

Tidak ada backend pusat. Semua logika berjalan di perangkat pengguna.

## 2. Teknologi per bagian

| Bagian | Teknologi | Catatan |
|---|---|---|
| `core/` | Kotlin Multiplatform, **hanya logika** (target JVM/Android dan JS; iOS nanti) | Parser, jatah harian, bensin, model event, merge, format sync. Tanpa UI, tanpa I/O platform |
| `android/` | Kotlin + Jetpack Compose | UI native, SQLite, WorkManager untuk sync, NotificationListenerService (Fase 3) |
| `web/` | TypeScript + bundler modern (mis. Vite). Framework UI dipilih saat bootstrap; preferensi ringan | Memanggil `core` hasil kompilasi JS (dengan definisi TypeScript). IndexedDB, service worker |
| `server/` | Go | (1) server statis web UI + header keamanan; (2) Fase 3: server sync opsional |
| `ios/` | SwiftUI + framework dari `core` | Belum dikerjakan |
| `design/` | Design token JSON → generator tema Compose + variabel CSS | Satu sumber kebenaran visual |

Versi toolchain: gunakan versi stabil terbaru saat bootstrap, lalu kunci di file build (Gradle version catalog, `package.json` lockfile, `go.mod`).

## 3. Struktur monorepo

```
ruviia/
├── AGENTS.md                # aturan untuk agen AI (dibuat lewat prompts/01)
├── README.md
├── docs/                    # PRD, arsitektur, format sync, keputusan, roadmap, dst.
├── core/                    # Kotlin Multiplatform (logika bersama) + test
├── android/                 # aplikasi Android
├── web/                     # web UI
├── server/                  # Go
├── ios/                     # nanti
├── design/
│   ├── tokens.json
│   └── generator/           # skrip pembuat tema Compose & CSS
├── .claude/skills/          # skills (dibaca Claude Code dan opencode)
└── .github/workflows/
    ├── core.yml             # test core (filter path)
    ├── android.yml          # build + sign APK saat tag rilis
    ├── web.yml              # build web UI + zip rilis
    └── server.yml           # test + build Go
```

Satu tag rilis (`vX.Y.Z`) menghasilkan APK dan web UI dengan nomor versi yang sama.

## 4. Aliran data

1. Pengguna menyimpan transaksi → `core` memvalidasi dan membuat **event**.
2. Event ditulis ke penyimpanan lokal (SQLite/IndexedDB) **secara sinkron**, lalu UI langsung diperbarui.
3. Event ditandai "belum disinkronkan".
4. Sync worker (debounce beberapa detik, atau saat aplikasi ditutup/terhubung) mengunggah file log bulan berjalan milik perangkat ini, lalu mengunduh log perangkat lain yang berubah.
5. `core` menggabungkan event dari semua perangkat secara deterministik (lihat `docs/SYNC-FORMAT.md`) dan memperbarui tampilan.

## 5. Spesifikasi parser nominal (`core`)

Hasil selalu bilangan bulat rupiah.

| Input | Hasil | Aturan |
|---|---|---|
| `15000` | 15000 | angka polos |
| `15.000` | 15000 | titik = pemisah ribuan bila diikuti tepat 3 digit |
| `15rb`, `15 rb`, `15ribu`, `15k`, `15K` | 15000 | sufiks ribu |
| `1,5jt`, `1.5jt`, `1,5 juta` | 1500000 | koma/titik desimal sebelum sufiks juta |
| `2jt500`, `2jt 500rb` | 2500000 | gabungan juta + sisa (ribu) |
| `500` | 500 | tanpa sufiks = rupiah |
| `1,5` (tanpa sufiks) | error/tanya | ambigu → jangan menebak |
| `Rp 15.000`, `Rp15rb` | 15000 | prefiks Rp diabaikan |

Token lain dari input menjadi catatan dan kata kunci kategori. Token khusus: `#tag`, `@akun` (mis. `@gopay`), `odo 12450`, `3,2L`, `penuh`. Alias `@akun` harus terdaftar pada akun di Dompet; alias tidak dikenal ditolak.

Wajib ada test berbasis tabel untuk semua baris di atas, plus kasus negatif.

`QuickEntryParser` memisahkan nominal, catatan, `@akun`, `#tag`, odometer, dan liter. Akun
default dapat dipilih pengguna (awal `tunai`); pilihan sumber di Beranda berlaku bila input tidak
memuat `@akun`. Letakkan alias terdaftar di akhir input, misalnya `kopi 25rb @gopay`; alias setelah
`@` mengesampingkan pilihan untuk transaksi itu, mengunci pemilih sumber, dan dihapus dari catatan.
Alias tidak dikenal menghasilkan error. Angka setelah `odo`, angka dengan akhiran `L`, dan angka/pecahan
kuantitas dengan satuan non-rupiah (mis. `500gr`, `5kg`, `3 ikat`, `1/2 kg`, `2pcs`, `2x`) tetap masuk
catatan dan tidak dihitung sebagai nominal. Variasi prefiks `Rp.` / spasi sufiks (`rp 15 k`, `rp. 5000`,
`1 jt`) serta desimal/pecahan dengan sufiks (`0.5 jt`, `1/2 jt`, `1,5 rb`) didukung selama habis dibagi
bilangan bulat rupiah.
Nominal ambigu/invalid ditolak. Input bensin tanpa liter aktual menghasilkan perkiraan hanya jika
harga per liter diberikan dari riwayat setting; harga tidak pernah ditanam di kode.

Kategori bawaan yang ikut jatah harian: `makan`, `jajan`, `transport`, `bensin`, `parkir`, dan `kopi`.
Kategori `produk-digital`, `langganan-subskripsi`, dan `lain-lain` tidak ikut jatah harian secara
default. Tebakan memakai kata kunci kategori, dan memilih kata kunci paling awal di catatan. Liter
disimpan di core sebagai bilangan bulat mililiter agar perhitungan deterministik.

## 6. Prinsip latency & efisiensi

1. Tulis lokal dulu, sync di background.
2. Debounce dan batch unggahan ke Drive.
3. File log dipecah per perangkat **dan** per bulan.
4. Snapshot bulanan sebagai cache. Selalu bisa dibangun ulang dari event.
5. Web UI di-cache oleh service worker. Data di-cache di IndexedDB.
6. Tidak ada server HTTP lokal di HP. Android memanggil `core` langsung (Kotlin ke Kotlin, tanpa jembatan).

## 7. Design token

- Sumber tunggal: `design/tokens.json` (warna peran terang/gelap, tipografi, spasi, radius, elevasi).
- Generator menghasilkan `android/.../theme/Tokens.kt` dan `web/src/styles/tokens.css`.
- File hasil generate tidak diedit manual. CI gagal jika hasil generate tidak sinkron dengan `tokens.json`.

## 8. Keamanan & privasi

Lihat `docs/PRIVACY.md`. Ringkasnya:
- Izin Google Drive yang dipakai hanya `drive.file`.
- Web UI tanpa script pihak ketiga, dengan Content Security Policy yang membatasi koneksi ke API Google (dan server sync opsional milik pengguna).
- Tidak ada analytics, crash reporter pihak ketiga, atau iklan.
