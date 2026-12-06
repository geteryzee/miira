# .github/workflows

CI dasar untuk M0. Setiap workflow memakai filter path (ADR-007).

| Workflow | Menjalankan |
|---|---|
| `core.yml` | `./gradlew :core:allTests` (test JVM + JS) |
| `android.yml` | `./gradlew :android:assembleDebug` + unggah APK debug |
| `web.yml` | cek token sinkron, pnpm install, typecheck + build web |
| `server.yml` | `go vet`, `go test`, `go build` |

## Batasan

- Hanya build/test; belum ada penandatanganan APK atau rilis (M3).
- Tidak ada deployment otomatis; web UI di-deploy manual (M6).
