# Format Data & Sync — ruviia

Status: **DRAF v1, TERKUNCI SECARA PRINSIP.** Detail field boleh disempurnakan sebelum rilis publik pertama. Setelah rilis publik, setiap perubahan wajib mengikuti §7 (aturan kompatibilitas).

## 1. Prinsip

1. **Event-sourced, append-only.** Data tidak pernah diubah di tempat. Edit dan hapus juga dicatat sebagai event.
2. **Satu penulis per file.** Setiap perangkat hanya menulis file miliknya sendiri. Tidak ada dua perangkat yang menimpa file yang sama.
3. **Merge deterministik.** Semua perangkat yang memegang himpunan event yang sama harus menghasilkan state yang sama.
4. **Format sama di semua tujuan sync:** Google Drive, server Go opsional, dan ekspor manual.

## 2. Tata letak file

```
/ruviia/                               ← folder yang dibuat aplikasi (izin drive.file)
├── meta/
│   ├── format.json                   ← { "formatVersion": 1, "createdAt": "..." }
│   ├── crypto.json                   ← hanya bila enkripsi aktif (salt, parameter KDF)
│   └── devices/<deviceId>.json       ← nama perangkat, platform, lastSeenAt
├── events/
│   └── <deviceId>/<YYYY-MM>.jsonl    ← satu event per baris, urut seq
└── snapshots/
    └── <YYYY-MM>.json                ← cache state per bulan (boleh dihapus kapan saja)
```

- `deviceId`: ULID yang dibuat sekali saat instalasi pertama.
- Bulan file ditentukan dari waktu **pembuatan event**, bukan waktu transaksi. Transaksi bulan lalu yang diinput hari ini masuk file bulan ini.
- Drive tidak mendukung append, jadi perangkat menulis ulang file bulan berjalan miliknya. File tetap kecil karena dipecah per bulan per perangkat.

## 3. Bentuk event

```json
{
  "v": 1,
  "id": "01JEXAMPLE0000000000000000",
  "dev": "01JDEVICE00000000000000000",
  "seq": 42,
  "hlc": "2026-12-06T12:30:15.123Z-0003-01JDEVICE00000000000000000",
  "type": "tx.created",
  "data": { }
}
```

| Field | Arti |
|---|---|
| `v` | versi skema event |
| `id` | ULID unik event |
| `dev` | perangkat penulis |
| `seq` | nomor urut per perangkat, naik tanpa celah |
| `hlc` | hybrid logical clock untuk urutan global dan last-writer-wins |
| `type` | jenis event (§4) |
| `data` | isi sesuai jenis |

Uang selalu **bilangan bulat rupiah**. Waktu transaksi memakai ISO 8601 dengan offset zona waktu (mis. `2026-12-06T12:30:00+07:00`).
HLC ditulis sebagai timestamp UTC milidetik, counter logis, lalu device ID:
`2026-12-06T12:30:15.123Z-0003-<deviceId>`. Event di file JSONL dibaca/ditulis satu event per
baris; `seq` positif dan naik per perangkat.

## 4. Jenis event (v1)

| `type` | `data` utama |
|---|---|
| `tx.created` | `txId`, `amount` (rupiah integer positif), `kind` (`expense`/`income`), `account`, `category`, `note`, `tags[]`, `occurredAt`, `source` (`manual`/`quick`/`screenshot`/`notification`/`recount`), `sourceRef?`, `fuel?` (`liters?` angka desimal, `litersEstimated`, `odometer?` km, `full?`). Core menyimpan liter sebagai mililiter integer. |
| `tx.updated` | `txId`, field transaksi yang berubah saja; aturan LWW berlaku per field |
| `tx.deleted` | `txId` |
| `transfer.created` | `transferId`, `from`, `to`, `amount`, `occurredAt`, `note?` |
| `cash.recounted` | `account`, `countedAmount`, `recordedAmount`, `diffTxId` (transaksi "tunai tak tercatat" yang dibuat), `occurredAt?` |
| `setting.changed` | `key`, `value` (mis. `allowance.daily`, `allowance.startDate` (`YYYY-MM-DD`), `fuel.pricePerLiter` dengan `effectiveFrom`, `account.default`) |
| `category.upserted` | `categoryId`, `name`, `keywords[]`, `daily` (masuk jatah harian?) |
| `account.upserted` | `accountId`, `name`, `kind` (`cash`/`bank`/`ewallet`/`other`), `aliases[]` |
| `account.deleted` | `accountId` |
| `route.upserted` | `routeId`, `name`, `km` |

**Kategori sistem** (ADR-022): `saldo-awal` (saldo awal dari onboarding), `penyesuaian-saldo`
(penyesuaian saat saldo akun non-tunai kurang), dan `tunai-tak-tercatat` (hitung ulang tunai atau
penyesuaian saat saldo tunai kurang). Ketiganya hanya nilai `category` pada `tx.created` berjenis
`income` dengan `source` `manual` (atau `recount` untuk hitung ulang); bukan jenis event atau field
baru. Kategori sistem tidak pernah masuk jatah harian dan tidak dibuat lewat `category.upserted`.

## 5. Aturan merge

1. Kumpulkan semua event dari semua perangkat dan buang duplikat berdasarkan `id`.
2. Urutkan berdasarkan `hlc`, lalu `dev`, lalu `seq`.
3. Terapkan berurutan:
   - `tx.updated` memakai last-writer-wins per field berdasarkan urutan event tersebut.
   - `tx.deleted` membuat tombstone; transaksi dihapus dan update atau create susulan dengan
     `txId` sama tidak menghidupkannya kembali.
   - `setting.changed` → last-writer-wins per `key`.
   - `account.upserted` dan `account.deleted` → last-writer-wins per `accountId`; tombstone akun
     mencegah upsert yang lebih lama menghidupkan kembali definisi akun.
   - `cash.recounted` membuat transaksi koreksi bernilai selisih jika selisih tidak nol.
4. Event dengan `type` yang tidak dikenal **dipertahankan di JSONL tapi diabaikan saat menghitung
   state** (lihat §7).

## 6. Snapshot

- Berisi state ringkas per bulan (saldo akun, total per kategori, daftar transaksi) plus `basedOn: { "<deviceId>": <seq terakhir> }`.
- State cache mencakup versi field/tombstone yang dibutuhkan agar event susulan menghasilkan state
  yang sama dengan merge dari seluruh event.
- Boleh ditulis oleh perangkat mana pun. Saat membaca, pilih snapshot yang `basedOn`-nya paling lengkap, lalu terapkan event setelahnya.
- Snapshot adalah **cache**. Jika rusak atau bertentangan, buang dan bangun ulang dari event.

## 7. Aturan kompatibilitas (wajib setelah rilis publik)

Web UI selalu versi terbaru, sementara APK di HP bisa tertinggal beberapa versi.

1. Pembaca **mengabaikan field yang tidak dikenal** dan tidak error.
2. Pembaca **mempertahankan event bertipe tidak dikenal** (tidak dihapus dari log) dan melewatinya saat menghitung state.
3. Menambah field opsional atau jenis event baru **tidak** menaikkan `v`.
4. Mengubah arti atau tipe field yang sudah ada = perubahan pemutus. Ini menaikkan `formatVersion` dan butuh catatan migrasi di `docs/DECISIONS.md`.
5. Aplikasi yang menemukan `formatVersion` lebih tinggi dari yang ia pahami masuk **mode baca-saja** dan meminta pengguna memperbarui aplikasi.

## 8. Enkripsi opsional (Fase 3)

- Kunci diturunkan dari passphrase memakai **PBKDF2-HMAC-SHA256** (iterasi tinggi, salt di `meta/crypto.json`). Dipilih karena tersedia native di Web Crypto API dan di Android.
- Setiap file dienkripsi utuh dengan **AES-256-GCM** (nonce acak per penulisan).
- Passphrase tidak pernah disimpan di Drive. Lupa passphrase = data di Drive tidak bisa dibuka (data lokal tetap ada).

## 9. Deteksi duplikat (Fase 3)

Dua transaksi dianggap kandidat duplikat bila nominal sama, akun sama, dan selisih `occurredAt` ≤ 5 menit, atau bila `sourceRef` (nomor referensi) sama. Kandidat duplikat **ditampilkan untuk dikonfirmasi**, tidak dihapus otomatis.
