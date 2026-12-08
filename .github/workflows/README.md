# .github/workflows

CI dasar dan pipeline rilis. Setiap workflow CI memakai filter path (ADR-007), sedangkan `release.yml` berjalan pada tag `v*` (ADR-008).

| Workflow | Menjalankan |
|---|---|
| `core.yml` | `./gradlew :core:allTests` (test JVM + JS) |
| `android.yml` | `./gradlew :android:assembleDebug` + unggah APK debug |
| `web.yml` | cek token sinkron, pnpm install, typecheck + build web |
| `server.yml` | `go vet`, `go test`, `go build` |
| `release.yml` | validasi tag/versi & `:core:allTests`, build + sign APK release, kemas `web-ui` zip, hitung `checksums.txt`, dan terbitkan GitHub Release |

## Batasan

- Workflow CI reguler (`core.yml`, `android.yml`, `web.yml`, `server.yml`) hanya menjalankan build/test tanpa penandatanganan rilis.
- Penandatanganan APK resmi hanya berjalan di `release.yml` menggunakan GitHub Actions secrets milik pengelola.
- Tidak ada deployment otomatis server web; web UI di-deploy manual (M6).
