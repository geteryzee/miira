# android

Aplikasi Android ruviia (Kotlin + Jetpack Compose). Logika diambil dari `core/` langsung (Kotlin ke Kotlin).

## Isi

- UI native Android: beranda (sisa jatah + input cepat), riwayat, dompet, bensin, pengaturan.
- Penyimpanan lokal (SQLite di penyimpanan privat aplikasi) dan pemanggilan logika dari `core/`.
- Sinkronisasi Google Drive (saat fitur sync diaktifkan, M4).

Rujukan: `docs/PRD.md` §6, §9–10, `docs/ARCHITECTURE.md` §1–4, §6–7, dan `docs/UI-PORTING.md`.

## Input cepat adalah jalur terpenting

- Dari membuka aplikasi sampai transaksi tersimpan ≤ 2 detik (`docs/PRD.md` F1).
- Simpan ke database lokal dulu dan perbarui UI langsung; tidak pernah menunggu jaringan.
- Perubahan di beranda atau input cepat tidak boleh menambah ketukan atau ketikan tanpa kesepakatan di issue.

## UI

- Jetpack Compose saja (tanpa XML layout untuk layar baru), dengan komponen ruviia, bukan tampilan
  bawaan Material (`docs/UI-PORTING.md`).
- Warna, tipografi, spasi, radius, dan elevasi hanya dari tema hasil generate design token
  (`theme/Tokens.kt`). Tidak ada literal `Color(0x…)`, `.dp`, atau `.sp` untuk nilai yang ada di token.
- `Tokens.kt` hasil generate tidak diedit manual; ubah lewat `design/tokens.json`.
- String UI di `res/values/strings.xml` dalam Bahasa Indonesia, tidak ditulis langsung di Composable.

## Aksesibilitas (`docs/PRD.md` §9)

- Target sentuh ≥ 48dp.
- Kontras teks WCAG AA (dijamin lewat token; jangan menimpa warna).
- Layout tetap terpakai dengan font besar sistem (cek preview dengan `fontScale` besar).
- Elemen interaktif punya `contentDescription` atau label semantik.

## Jaringan, izin, dan data

- Tidak ada koneksi jaringan sebelum pengguna menyalakan sync atau cek update. Tidak ada request
  dari Composable atau ViewModel layar; sync hanya lewat worker (WorkManager, M4).
- Izin hanya yang ada di `docs/PRIVACY.md` §3. Menambah izin berarti memperbarui `docs/PRIVACY.md` dan menulis ADR.
- Tidak ada server HTTP lokal di perangkat (ADR-006).
- Client ID OAuth dan konfigurasi signing di `local.properties` / `keystore.properties`, tidak di-commit.
- Uang `Long`. Event dibentuk oleh `core/`, tidak dirakit manual di `android/`.

## Build dan test

```
./gradlew :android:assembleDebug
./gradlew :android:connectedDebugAndroidTest   # butuh perangkat atau emulator
```

Build butuh `local.properties` berisi `sdk.dir`. Build release dijelaskan di `docs/RELEASING.md` §9.
