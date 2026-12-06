# gradle

Konfigurasi Gradle untuk seluruh monorepo.

## Isi

- `libs.versions.toml` — version catalog: versi Gradle, Kotlin, AGP, Compose, dan dependency.
- `wrapper/` — Gradle wrapper yang di-commit supaya build memakai versi Gradle yang sama.

## Batasan

- Versi toolchain hanya diubah di `libs.versions.toml` (dan `gradle-wrapper.properties`).
- Jangan meng-commit `local.properties` (berisi path SDK mesin lokal).
