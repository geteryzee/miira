# core

Modul logika bersama ruviia (Kotlin Multiplatform, target JVM/Android dan JS; iOS nanti).

## Isi

- Parser input cepat (nominal rupiah, token khusus) dan tebakan kategori.
- Model event, HLC, merge deterministik, snapshot.
- Perhitungan jatah harian + carry, saldo dompet, tunai & hitung ulang, bensin.

Rujukan: `docs/ARCHITECTURE.md` §2, §4–6 dan `docs/SYNC-FORMAT.md`.

## Batasan

- **Hanya logika murni.** Dilarang: I/O file, jaringan, database, akses jam/zona waktu sistem
  secara langsung, UI, atau logging platform. Dengan begitu hasilnya sama persis di Android dan web.
- Waktu/ID/sumber non-deterministik masuk lewat parameter atau interface (mis. `Clock`,
  `IdGenerator`) yang diisi oleh `android/` atau `web/`.
- Dependency hanya library multiplatform tanpa I/O jaringan (sebutkan alasan, lisensi, ukuran di PR).
- Tidak ada kode logika baru tanpa test.

## Uang dan waktu

- Uang selalu `Long` rupiah. Tidak ada `Float`/`Double` di jalur uang, termasuk perhitungan antara.
  Pembagian (mis. liter = nominal ÷ harga per liter) menghasilkan nilai perkiraan yang ditandai
  `litersEstimated`; nominalnya tetap `Long`.
- `occurredAt` memakai ISO 8601 dengan offset. Offset tidak boleh dibuang saat parse atau serialisasi.

## Parser (`docs/ARCHITECTURE.md` §5)

- Test berbasis tabel memuat **setiap baris** tabel §5, ditambah kasus negatif.
- Input ambigu (mis. `1,5` tanpa sufiks) menghasilkan error atau permintaan konfirmasi, tidak ditebak.
- Token khusus: `#tag`, `@akun`, `odo <angka>`, `<angka>L`, `penuh`.

## Event dan merge (`docs/SYNC-FORMAT.md`)

- Merge deterministik: himpunan event yang sama menghasilkan state yang sama, apa pun urutan
  masuknya. Test wajib mengacak urutan event (beberapa seed) dan membandingkan state akhir.
- Urutan: `hlc`, lalu `dev`, lalu `seq` (§5). Dedup berdasarkan `id`.
- Field tidak dikenal diabaikan tanpa error; event dengan `type` tidak dikenal disimpan tetapi
  dilewati saat menghitung state (§7).

## API untuk JS/TypeScript

- Yang diekspor ke JS (`@JsExport`) harus menghasilkan `.d.ts` yang langsung bisa dipakai: hindari
  `Long` mentah, sealed class kompleks, dan koleksi Kotlin di permukaan API; pakai string, number
  bulat tervalidasi, array, dan objek data sederhana.
- Permukaan API JS dibuat kecil dan stabil. Perubahan di sana memengaruhi `web/`, jadi sebutkan di PR.

## Build dan test

```
./gradlew :core:allTests                        # test JVM + JS
./gradlew :core:jsProductionLibraryDistribution # build library JS untuk web/
```
