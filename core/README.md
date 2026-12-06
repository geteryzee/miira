# core

Modul logika bersama ruviia (Kotlin Multiplatform, target JVM/Android dan JS; iOS nanti).

## Isi

- Parser input cepat (nominal rupiah, token khusus).
- Model event, HLC, merge deterministik, snapshot.
- Perhitungan jatah harian + carry, tunai & hitung ulang, bensin.

Rujukan: `docs/ARCHITECTURE.md` §2, §4–6 dan `docs/SYNC-FORMAT.md`.

## Batasan

- **Hanya logika murni.** Dilarang: I/O file, jaringan, database, akses jam/zona waktu sistem
  secara langsung, UI, atau logging platform.
- Waktu/ID/sumber non-deterministik masuk lewat parameter atau interface (mis. `Clock`,
  `IdGenerator`) yang diisi oleh `android/` atau `web/`.
- Uang selalu `Long` rupiah (bukan float). Waktu transaksi ISO 8601 dengan offset.
- Tidak ada kode logika baru tanpa test.
