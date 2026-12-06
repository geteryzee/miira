# android

Aplikasi Android ruviia (Kotlin + Jetpack Compose).

## Isi

- UI native Android: beranda (sisa jatah + input cepat), riwayat, dompet, bensin, pengaturan.
- Penyimpanan lokal (SQLite) dan pemanggilan logika dari `core/`.
- Sinkronisasi Google Drive (saat fitur sync diaktifkan).

Rujukan: `docs/PRD.md` §6, §9–10 dan `docs/ARCHITECTURE.md` §1–4.

## Batasan

- Tidak ada server HTTP lokal di perangkat.
- Tidak ada koneksi jaringan sebelum pengguna menyalakan sync/cek update (default mati).
- String UI di resource (`strings.xml`), bukan hardcode. Gaya lewat design token.
- Tidak menambah izin/dependency/tujuan jaringan di luar yang tercantum di `docs/PRIVACY.md`.
