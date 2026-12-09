# Aturan porting UI dari Sphyx Studio (1:1)

Sumber kebenaran visual: repo referensi desain Sphyx Studio yang dikelola pengelola (`src/components/**`, `src/styles/tokens.css`).
Repo itu hanya dibaca, tidak diubah. Kontributor yang butuh komponen baru mengusulkannya lewat issue (lihat `CONTRIBUTING.md` §7). Aturan ini berlaku untuk `android/` dan `web/`.
Bila aturan ini bertentangan dengan `docs/PRD.md`, `docs/PRIVACY.md`, atau ADR, dokumen itu menang.

## 1. Porting = terjemahan, bukan interpretasi

1. Satu komponen referensi → satu komponen ruviia dengan **nama yang sama** (`Button`, `TextField`,
   `SegmentedControl`, `Select`, `Sheet`, `DockedSheet`, `Toast`, `BottomNav`, `CmsShell`, …).
   Jangan memakai nama Material (`OutlinedButton`, `TextButton`, `OutlinedTextField`) sebagai alias.
2. API mengikuti props referensi: nama varian, ukuran, dan **default** sama persis
   (contoh `Button`: `variant = secondary`, `size = md`, `shape = default`). Jangan mengganti default.
3. Sebelum menulis komponen, buka `*.tsx`, `*.module.css`, dan `*.stories.tsx` referensinya.
   Setiap deklarasi CSS (ukuran, padding, gap, radius, font, warna per state, shadow, transform,
   transisi) wajib punya padanan di kode atau tercatat sebagai pengecualian (§4).
4. Setiap story referensi menjadi satu `@Preview` (Android) / satu contoh (web) dengan nama story yang sama,
   dalam tema terang dan gelap. Story inilah daftar state yang harus ada.
5. Kode komponen menyertakan komentar satu baris: `// Port: components/atoms/Button (Button.module.css)`.

## 2. Token: nilai referensi, satu sumber

1. Semua nilai berasal dari `design/tokens.json`, yang nilainya **disalin** dari `tokens.css` referensi
   (nama token dipertahankan, mis. `shadow-control`, `color-control-face`). Tidak ada nilai visual literal di komponen.
2. Komponen Android membaca token ruviia (`Tokens.*` / tema ruviia), bukan `MaterialTheme.colorScheme`
   (`primary`, `error`, `surfaceVariant`, …). Material3 hanya boleh dipakai untuk `Text` dasar dan
   infrastruktur (mis. `LocalContentColor`), tidak untuk tampilan kontrol, kartu, dialog, navigasi, atau shell.
3. Shadow berlapis CSS (inset + beberapa drop shadow) **digambar ulang lapis demi lapis**
   (`drawBehind`/`drawWithContent`: offset, blur, spread, warna, inset), bukan diganti satu `Modifier.shadow(dp)`
   atau elevasi Material.
4. Perilaku state wajib sama: hover, pressed (termasuk `translateY(1px)`), focus ring, disabled, invalid,
   dan durasi/easing transisi dari token motion.

## 3. Layar

1. Layar disusun dari komponen hasil port saja. Tidak ada `Scaffold`, `NavigationBar`, `OutlinedCard`,
   `AlertDialog`, `DropdownMenu`, `OutlinedTextField`, `Checkbox` Material di `android/src/main`.
2. Pola halaman mengikuti referensi: `CmsShell` + `Island`, `PageHeader`, `SettingsGroup`/`ListRow`,
   `StatTile`, `EmptyState`. Pilih pola referensi terdekat dan sebutkan di PR sebelum membuat pola baru.
3. Isi, alur, jumlah tap, dan logika tidak berubah karena porting. Angka "sisa jatah hari ini" tetap elemen utama beranda.

## 4. Pengecualian yang diizinkan (hanya ini)

| Pengecualian | Alasan |
|---|---|
| Target sentuh Android ≥ 48dp (referensi 44px) | Aksesibilitas Android; area sentuh diperluas tanpa mengubah ukuran visual kontrol |
| Hover tidak relevan di layar sentuh | Tetap diimplementasikan untuk mouse/stylus |
| Ikon: dibundel lokal (Iconoir MIT), tanpa dependency runtime/CDN | `docs/PRIVACY.md` |
| Font dibundel lokal | `docs/PRIVACY.md` |
| Kontras dinaikkan bila pasangan token gagal WCAG AA | `docs/PRD.md` §10 |
| Teks UI Bahasa Indonesia di resource | `AGENTS.md` |

Pengecualian lain wajib dicatat di tabel `docs/UI-PARITY-M2.5.md` beserta alasan, dan disetujui pengelola.

## 5. Bukti paritas (wajib per komponen/layar)

1. Tabel checklist properti CSS → padanan (atau pengecualian) di PR.
2. Screenshot berdampingan referensi (Storybook `pnpm storybook` di repo referensi) vs ruviia,
   pada state default/pressed/focus/disabled/invalid, terang dan gelap, ukuran ponsel.
3. `grep -nE "androidx\.compose\.material3\.(Button|OutlinedButton|TextButton|OutlinedTextField|OutlinedCard|AlertDialog|DropdownMenu|Checkbox|NavigationBar|Scaffold)" -r android/src/main`
   kosong sebelum M2.5 dinyatakan selesai.
