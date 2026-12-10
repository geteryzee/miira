# server

Server ruviia berbasis Go. Dua peran (ADR-006):

1. **M6:** server statis untuk web UI + header keamanan dan halaman privasi.
2. **Fase 3/M11 (opsional):** server sync untuk pengguna yang punya VPS, dengan tata letak data
   yang sama seperti `docs/SYNC-FORMAT.md`.

Rujukan: `docs/ARCHITECTURE.md` §1–2, §8; ADR-004, ADR-006; `docs/PRIVACY.md`.

## Batasan

- Utamakan Go standard library (`net/http`, `embed`, `log/slog`). Dependency luar perlu alasan,
  lisensi, dan ukuran di PR.
- Server web UI hanya melayani file statis + header keamanan: tidak ada endpoint data, tidak ada
  database, dan tidak ada logging isi permintaan yang bisa memuat data pengguna.
- Header keamanan minimal: `Content-Security-Policy`, `Strict-Transport-Security`,
  `X-Content-Type-Options: nosniff`, `Referrer-Policy`, `Permissions-Policy`. CSP hanya
  mengizinkan tujuan di `docs/PRIVACY.md` §2.
- Server sync (Fase 3) memakai tata letak dan format file `docs/SYNC-FORMAT.md` §2–3, menyimpan
  file apa adanya, dan tidak membaca atau mendekripsi isi data terenkripsi (§8).
- Tanpa analytics atau pelaporan ke pihak ketiga.
- Tidak ada server HTTP lokal di HP; Go hanya ada di `server/`.

## Test

Handler diuji dengan `net/http/httptest`, termasuk pengecekan setiap header keamanan.

## Menjalankan

```
cd server
go build ./...
go test ./...
go run . -addr :8080 -dir ../web/dist   # build web UI dulu: cd web && pnpm build
```
