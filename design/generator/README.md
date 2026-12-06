# design/generator

Skrip pembuat tema dari `design/tokens.json`.

## Isi

- `generate.mjs` — generator Node ESM tanpa dependency. Menulis:
  - `android/src/main/kotlin/com/eryzee/ruviia/theme/Tokens.kt`
  - `web/src/styles/tokens.css`

## Batasan

- File hasil generate **tidak boleh diedit manual**; ubah `design/tokens.json`.
- Tanpa dependency pihak ketiga dan tanpa jaringan.
- Output harus deterministik supaya CI bisa memeriksa sinkronisasi (`--check`).
