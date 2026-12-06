# server

Server ruviia berbasis Go.

## Isi

- **M6 (peran 1):** server statis untuk web UI + header keamanan (CSP ketat, HSTS, dll.) dan halaman privasi.
- **Fase 3/M11 (peran 2, opsional):** server sync untuk pengguna yang punya VPS, dengan tata letak data yang sama seperti `docs/SYNC-FORMAT.md`.

Rujukan: `docs/ARCHITECTURE.md` §1–2, §8; ADR-004, ADR-006; `docs/PRIVACY.md`.

## Batasan

- Tidak menyimpan atau membaca data keuangan pengguna (peran statis tidak memegang data).
- Tanpa backend pusat untuk pengguna umum; peran sync hanya opsional/self-host.
- Tanpa analytics/pelacak/log isi permintaan. Hanya `net/http` standard library kecuali ada alasan kuat.
- Tidak ada server HTTP lokal di HP (Go hanya di `server/`).

## Menjalankan (M0)

```
cd server
go run . -addr :8080 -dir ../web/dist
```

Build web UI dulu (`cd web && pnpm build`). Test: `go test ./...`.
