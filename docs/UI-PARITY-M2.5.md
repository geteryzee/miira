# Pemetaan dan status paritas UI M2.5

Status: **M2.5a–M2.5f selesai (cakupan ponsel); dukungan layar lebar/tablet dan `DockedSheet` ditunda dengan persetujuan pengelola**
Tanggal: 2026-12-08

Audit membandingkan UI Android ruviia pada branch `feat/m2.5-android-ui` dengan komponen dan stories di repo lokal `sphyx-studio-ui`. Repo referensi hanya dibaca, tidak diubah. Tujuannya memetakan bentuk, state, perilaku, dan gap untuk tahap M2.5b–M2.5f.

## Matriks komponen

| Area | Kontrak referensi Sphyx Studio | Kondisi ruviia saat ini | Gap dan pemetaan |
|---|---|---|---|
| Shell dan permukaan | `CmsShell` menempatkan sidebar di atas canvas, halaman dalam `Island`, sidebar menjadi BottomNav di ponsel, dan dapat menjadi rail/floating pada tablet. `Island` terpisah 8px pada layar lebar dan mengisi layar pada ponsel. | [`RuviiaApp.kt`](../android/src/main/kotlin/com/eryzee/ruviia/ui/RuviiaApp.kt) memakai `Scaffold` Material 3. [`LedgerScreens.kt`](../android/src/main/kotlin/com/eryzee/ruviia/ui/LedgerScreens.kt) menyusun konten dalam satu kolom `LazyColumn` dan `OutlinedCard`; belum ada shell responsif/sidebar. | Petakan pola shell dan canvas ke ukuran jendela Android, tanpa mengubah tujuan/isi layar. Ponsel memakai empat tujuan utama dan `More`; layar lebar memakai navigasi samping. |
| Navigasi ponsel | `BottomNav` menampilkan empat tujuan dan `More`. Tile aktif berwarna Laurel meluncur di antara item; bar mendukung swipe untuk memilih. `More` membuka sidebar dalam `Sheet` resizable. | Enam tujuan ditampilkan langsung lewat `NavigationBar` dan `NavigationBarItem` Material 3; tidak ada indikator geser atau `More`. | Empat tujuan utama yang dipilih: Beranda, Pemasukan, Riwayat, Dompet. Bensin dan Pengaturan berada di `More`. Target sentuh Android tetap ≥48dp, meskipun referensi memakai 44px. |
| Tombol | `Button` memiliki varian primary, secondary, ghost, danger; ukuran sm/md/lg; bentuk default/pill; state disabled; hover dan pressed mengubah warna/shadow. Pressed bergerak 1px. Ikon dapat berada di awal/akhir. | Banyak pemakaian `Button`, `OutlinedButton`, dan `TextButton` Material 3 langsung; belum ada komponen varian reusable yang mengikuti state referensi. | Definisikan satu API Compose dengan varian, ukuran, bentuk, ikon, dan state yang setara. Pemetaan tombol tindakan vs pilihan harus mempertahankan makna dan jumlah tap saat ini. |
| Input dan validasi | `Input` memiliki ukuran/bentuk, ikon/slot, numeric font, disabled, invalid, hover, dan ring fokus di tepi. `TextField` menghubungkan label, hint atau error; error menandai input invalid dan menggantikan hint. | `OutlinedTextField` Material 3 dipakai untuk input cepat, nominal, catatan, akun, kategori, dan pengaturan. Beberapa form menampilkan pesan error terpisah; `parseError` di beranda dan error form memiliki pola lokal berbeda. | Buat field bersama yang tetap menerima aturan validasi serta transformasi nominal yang sudah ada. Tampilkan hint/error secara konsisten dan tandai state invalid secara semantik; jangan ubah parser atau aturan bisnis. |
| Pilihan pendek dan pill | `SegmentedControl` adalah pilihan tunggal dengan tray pill dan indikator terangkat yang meluncur/meregang tanpa bounce; dapat dipilih dengan tap atau swipe/drag untuk seluruh pengguna termasuk tray kategori cepat horizontal. `Chip` hanya konten/tag, bukan kontrol. `FilterChips` memilih beberapa filter sekaligus. | Kebijakan carry dan pilihan akun/kategori cepat dibuat sebagai deretan `Button`/`OutlinedButton`; pilihan jenis akun juga berupa tombol. | Kebijakan carry (3 opsi) cocok langsung menjadi segmented control. Jenis akun (4 opsi) juga pilihan tunggal pendek. Kategori cepat bersifat tunggal dan kini memakai `SegmentedControl` dengan scroll horizontal bila melebihi lebar layar. |
| Select dan menu | `Select` tampil seperti field, membuka popup selebar field, menandai pilihan dengan check, mendukung grup/deskripsi/disabled, keyboard up/down, Home/End, type-ahead, Enter dan Esc. `Menu` punya highlight, item berbahaya, pilihan radio/checkbox dan submenu. | `AccountDropdown` memakai `OutlinedButton` dan `DropdownMenu` Material 3; dipakai untuk akun pemasukan serta sumber/tujuan transfer. | Ganti tampilan field/menu dengan komponen token custom dan pertahankan akses keyboard/fokus. Pilihan akun saat ini satu nilai, sehingga memakai Select, bukan menu checkbox. |
| Checkbox, switch, radio | Checkbox punya unchecked/checked/indeterminate; switch menerapkan on/off langsung dengan thumb memanjang saat bergerak; radio untuk satu pilihan dalam grup. Label/hit area dan state disabled menjadi bagian kontrak. | Checkbox Material 3 hanya tampak pada pengaturan kategori harian. Tidak ditemukan pemakaian switch atau radio di layar M2. | Terapkan checkbox custom pada kategori harian. Jangan menambah switch/radio sebagai fitur baru; komponen bersama dapat dibuat hanya bila dibutuhkan layar yang sudah ada. |
| Dialog | Dialog referensi memakai scrim, surface raised, radius besar, fade + rise; fokus masuk, tertahan di dialog, Esc membatalkan, lalu fokus kembali ke pemicu. Konfirmasi destruktif memprioritaskan aksi aman/batal. | `AlertDialog` dipakai untuk hapus transaksi, edit transaksi, dan edit/tambah akun. | Konfirmasi hapus tetap dialog dan berlabel destructive. Form panjang lebih cocok dievaluasi sebagai modal sheet; jangan menyamakan semua dialog dengan form sheet. |
| Bottom sheet | `Sheet` modal punya scrim, handle, close lewat scrim/Esc/geser, scroll yang tidak berebut dengan swipe sheet, serta opsi medium/full detent. `DockedSheet` tanpa scrim menjaga konten di belakang tetap terlihat, punya peek/half/full, bisa dinaikkan saat field fokus, dan mengoordinasikan scroll dengan drag. | Tidak ditemukan bottom sheet; form akun/transaksi memakai dialog dan `More` belum ada. | Kedua pola masuk cakupan, dipilih per alur. Modal sheet cocok untuk `More` dan form yang mengambil fokus penuh; docked hanya jika konteks di belakang memang perlu tetap tampak/terjangkau. Interaksi drag harus tetap memenuhi target sentuh Android. |
| Toast dan feedback | Toast punya tone neutral/success/warning/danger, judul/detail, tampil sekurangnya 6 detik, tidak mengambil fokus, dapat ditutup/di-swipe, dan boleh punya satu aksi seperti Undo. Error penting diumumkan segera; pesan biasa diumumkan dengan sopan. | Tidak ada host Toast/Snackbar di Android. `submit` pada `RuviiaApp` memperbarui snapshot dan menjalankan callback sukses tanpa pesan; kegagalan disimpan sebagai `error` dan ditampilkan inline di atas layar. | Buat satu host in-app dan kirim feedback setelah mutasi lokal berhasil/gagal. Sukses tidak boleh diumumkan sebelum operasi lokal selesai. Sediakan Undo jika aksi memang reversible. Bukan push notification OS dan tidak menambah jaringan. |
| Token, tipografi, motion | Referensi punya role untuk control face/hover/pressed, line, focus, banyak shadow, font families, typographic scale, kontrol, target sentuh, dan easing/duration. Font teks, display, dan angka memiliki keluarga berbeda. | [`tokens.json`](../design/tokens.json) dan generator kini mencakup state kontrol, shadow, motion, ukuran interaksi, typography, dan font families. | Token dibedakan per peran; CSS mempertahankan shadow berlapis. Android memakai rendering shadow per lapis di `RuviiaShadow.kt` (`dropShadow` dengan `BlurMaskFilter`, `spread`, `offset`, dan urutan lapis CSS; `insetShadow` terpisah, dengan polesan `insetShadow` ber-blur/sudut membulat dan urutan modifier dicatat untuk dituntaskan sebelum gate M2.5f). |

## M2.5b — token dan aset

Status: **selesai**. Sumber token tetap [`design/tokens.json`](../design/tokens.json);
[`generate.mjs`](../design/generator/generate.mjs) menghasilkan token Android dan web.

- Ditambahkan token state kontrol, fokus, scrim, shadow, ukuran kontrol, target sentuh,
  motion, tipografi, spacing, dan radius.
- Android memakai Funnel Display dan Schibsted Grotesk variable TTF, serta Lato Regular
  dan Bold TTF. Total aset font mentah **1.542.616 byte**.
- Web memakai subset WOFF2 Latin dan Latin-Ext untuk ketiga keluarga; total
  **152.704 byte**. Font dipaketkan lokal melalui CSS, bukan CDN.
- Ketiga keluarga berlisensi SIL OFL 1.1. Lisensi ikut dibundel di Android
  (`src/main/assets/fonts/`) dan web (`/licenses/`). Fontsource 5.3.0 adalah sumber
  subset web; TTF Android berasal dari repositori Google Fonts.
- IBM Plex Mono tidak dibundel karena perannya di referensi hanya kode, yang tidak
  dipakai UI ruviia. Lisensi Iconoir MIT sudah diverifikasi, tetapi tidak ada ikon atau
  dependency ikon yang ditambahkan pada tahap ini.
- Tidak ada dependency runtime atau tujuan jaringan baru.

Kontras WCAG 2.x untuk pasangan token kontrol yang digunakan (teks normal ≥4,5:1;
ring fokus ≥3:1):

| Pasangan teks / latar | Mode | Rasio | Hasil |
|---|---|---:|---|
| Teks utama / control face | Terang | 18,34:1 | Lulus |
| Teks utama / control hover | Terang | 16,75:1 | Lulus |
| Teks utama / control pressed | Terang | 14,96:1 | Lulus |
| Teks tombol / accent | Terang | 5,23:1 | Lulus |
| Teks tombol / accent hover | Terang | 6,40:1 | Lulus |
| Teks tombol / accent pressed | Terang | 6,95:1 | Lulus |
| Ring fokus / surface | Terang | 5,07:1 | Lulus |
| Teks utama / control face | Gelap | 13,05:1 | Lulus |
| Teks utama / control hover | Gelap | 11,43:1 | Lulus |
| Teks utama / control pressed | Gelap | 15,08:1 | Lulus |
| Teks tombol / accent | Gelap | 10,20:1 | Lulus |
| Teks tombol / accent hover | Gelap | 11,38:1 | Lulus |
| Teks tombol / accent pressed | Gelap | 7,91:1 | Lulus |
| Ring fokus / surface | Gelap | 9,27:1 | Lulus |

Target sentuh web tetap 44px sesuai referensi; Android ditetapkan **48dp** sesuai
persyaratan aksesibilitas ruviia. Nilai kontrol 28/36/44, radius, dan typography
menyimpan metrik referensi; konversi lintas platform tetap perlu diuji di perangkat.

## M2.5c — komponen inti

Seluruh komponen inti M2.5c telah di-port 1:1 ke [`RuviiaComponents.kt`](../android/src/main/kotlin/com/eryzee/ruviia/ui/RuviiaComponents.kt) dengan **90 `@Preview`** (terang dan gelap) serta shadow per lapis di [`RuviiaShadow.kt`](../android/src/main/kotlin/com/eryzee/ruviia/ui/RuviiaShadow.kt), dan diverifikasi di perangkat SM-A515F (Sesi 5a–5c).

| Komponen | Cakupan M2.5c | `@Preview` | Status paritas & catatan |
|---|---|---|---|
| `Button` | Varian, ukuran, `:disabled`, `fullWidth`, focus ring | 16 | Selesai (`146198b`); urutan modifier `.insetShadow` dan `clip` selaras |
| `Input` / `TextField` | Single/multiline, placeholder, `:disabled`, error/focus ring | 22 | Selesai (`146198b`, `7430375`); placeholder dalam `decorationBox`, `LocalFieldSurfaceRaised`, dan semantik `contentDescription`/`error` |
| `SegmentedControl` | Tray pill, tap + swipe/drag, scroll horizontal | 10 | Selesai (`146198b`); tray `fullWidth = false` diukur lewat `matchParentSize()`, stretch `90ms`, haptic scrub |
| `Select` | Menu popup `menuSideOffset` 6dp, focus ring, Iconoir `Chevron`/`CheckIcon` | 12 | Selesai (`146198b`); `insetShadow` trigger/menu selaras + `testTag` opsi |
| `Checkbox` / `TriStateCheckbox` | Target 48dp, box 18dp, `indeterminate`, `:disabled`, focus ring | 12 | Selesai & terverifikasi di A515F (Atur) |
| `Switch` | Track 36×20dp, target 48dp, stretch thumb `200ms` + delay `90ms` | 8 | Selesai; tersedia sebagai komponen inti |
| `Dialog` / `DialogContent` / `ConfirmDialog` | `PlatformDialog` (`usePlatformDefaultWidth = false`, dim 0), head/body/foot hairline, fokus Cancel | 10 | Selesai (`146198b`, `7430375`); `LocalFieldSurfaceRaised` pada form dialog dan tombol aksi konsisten |

### Penyelesaian M2.5d–M2.5f & pengecualian disetujui

- **M2.5d (shell, navigasi, sheet, toast):** komponen shell di-port ke [`RuviiaShellComponents.kt`](../android/src/main/kotlin/com/eryzee/ruviia/ui/RuviiaShellComponents.kt) (`BottomNav` tepat 5 slot: Beranda, Pemasukan, Riwayat, Dompet + `Lainnya`, `Sheet`, `NavItem`, `Island`, `GroupedList`, `ListRow`, `PageHeader`, `Spinner`, `ToastBanner` dengan aksi `Urungkan`). [`RuviiaApp.kt`](../android/src/main/kotlin/com/eryzee/ruviia/ui/RuviiaApp.kt) meninggalkan `Scaffold`/`NavigationBar` Material 3.
- **M2.5e (relayout layar):** [`LedgerScreens.kt`](../android/src/main/kotlin/com/eryzee/ruviia/ui/LedgerScreens.kt) dimigrasikan penuh ke komponen Sphyx (`StatTile`, `EmptyState`, `InboxList`, `SegmentedControl` carry, aksi Dompet/Riwayat rapi, `LocalFieldSurfaceRaised` di dialog/sheet, tanpa `OutlinedCard`/`MaterialTheme`).
- **M2.5f (verifikasi & gate M3):**
  - `node design/generator/generate.mjs --check` sinkron (`Tokens.kt` & `tokens.css`).
  - Audit [`UI-PORTING.md` §5.3](./UI-PORTING.md#L60): `0` impor Material3 terlarang dan `0` warna hex literal di `ui/`.
  - `:core:allTests`, `pnpm --dir web exec tsc --noEmit`, dan `pnpm --dir web build` lulus.
  - `./gradlew :android:connectedDebugAndroidTest` di `SM-A515F` (Android 13): `20` tes lulus (`0` failure, `0` skipped; `OfflineFlowsTest` 13 tes termasuk `readyHomeToQuickSaveMeetsTwoSecondTarget`, `RuviiaComponentsTest` 7 tes).
  - Audit visual + XML `font_scale 1.5` di `SM-A515F`: target sentuh interaktif `>= 48dp` (`126px`), tanpa overlap teks; `privacy-check` P1–P7 **Lulus**.

#### Tabel pengecualian disetujui (`docs/UI-PORTING.md` §4)

| Komponen / area referensi | Status di M2.5 Android | Alasan & persetujuan |
|---|---|---|
| `CmsShell` + `Sidebar` / rail tablet (layar lebar) | Ditunda | Disetujui pengelola (2026-12-08) agar Android fase M2.5 berfokus pada ponsel (`BottomNav` 4 tujuan utama + `Lainnya` → `Sheet`); dukungan layar lebar dikerjakan pada milestone lanjutan. |
| `DockedSheet` (non-modal sheet) | Ditunda | Disetujui pengelola (2026-12-08) karena belum ada alur M2.5 yang membutuhkan sheet non-modal; seluruh dialog dan panel tambahan memakai `Dialog` dan modal `Sheet`. |

## Matriks state dan interaksi referensi

| Komponen | State dan perilaku yang teramati |
|---|---|
| Button | Default secondary/md; varian primary/secondary/ghost/danger; sm/md/lg dan default/pill. Hover mengubah surface/ink; pressed mengubah surface/shadow dan turun 1px; disabled menghapus shadow dan gerakan. Ikon awal/akhir serta full-width tersedia. |
| Input/TextField | Ukuran sm/md/lg; field punya hover border, ring fokus 2px pada tepi, error border/ring danger, disabled, dan slot ikon/trailing. TextField menampilkan label lalu hint atau error; error menandai input invalid dan menggantikan hint. |
| SegmentedControl | Pilihan tunggal: item terpilih terangkat di tray sunken; indikator bergerak dengan tepi memimpin lalu meregang, tanpa overshoot. Mendukung ukuran, full-width, ikon saja, vertikal, serta swipe/drag. Reduced motion menghilangkan transisi indikator. |
| Select/Menu | Select: placeholder/value, invalid, disabled, open, highlighted, selected; chevron berputar, opsi terpilih mendapat check. Popup dibatasi ruang layar dan mendukung type-ahead serta tombol panah/Home/End/Enter/Esc. Menu juga memiliki item danger, choice, checkbox, separator, deskripsi dan submenu. |
| Checkbox/Switch/Radio | Checkbox: unchecked/checked/indeterminate/disabled; tanda check/dash tergambar masuk. Switch: off/on/disabled, thumb memanjang saat berpindah dan tidak bounce. Radio: socket unchecked/checked/disabled; grup mendukung navigasi tombol panah. |
| Dialog | Open memakai scrim dan fade + rise tanpa scale; fokus masuk dan tetap di dialog, Esc membatalkan, fokus kembali ke pemicu. Tombol Cancel menjadi fokus aman untuk konfirmasi destructive. |
| Sheet | Modal: scrim; isi dapat scroll; handle tap/drag; scrim/Esc/geser turun untuk menutup. Resizable dimulai pada 60%, dapat naik mendekati penuh; swipe pada isi hanya menggerakkan sheet saat scroller di atas. |
| DockedSheet | Tidak memakai scrim; detent peek/half/full; tap/drag pada head dan swipe konten mengubah tinggi, scroll isi tetap bekerja. Fokus input dapat menaikkan sheet agar field punya ruang di atas keyboard. |
| Toast | Tone neutral/success/warning/danger; minimal 6 detik; tidak merebut fokus; close button/swipe kanan; timer berhenti saat hover/focus; satu action seperti Undo. Danger diumumkan segera, lainnya dengan prioritas rendah. |
| CmsShell/BottomNav | Lebar penuh memakai sidebar; tablet dapat memakai rail atau sidebar floating; ponsel memakai empat item + More. Item aktif mendapat ground, BottomNav memakai tile bergerak dan swipe-to-select. |

Dimensi referensi yang relevan: control sm/md/lg **28/36/44px**, target sentuh **44px**, radius md/lg **8/12px**, focus ring **2px**, feedback/move/arrival **120/200/320ms**, dan stretch **90ms**. Ini adalah ukuran CSS referensi, bukan nilai untuk disalin mentah ke dp.

## Jejak sumber

Sumber dibaca di `sphyx-studio-ui`:

- Shell dan navigasi: `src/components/templates/CmsShell/`, `src/components/organisms/Sidebar/`, `src/components/organisms/BottomNav/`, `src/components/atoms/Island/`.
- Kontrol: `src/components/atoms/Button/`, `Input/`, `FieldButton/`, `Checkbox/`, `Switch/`, `Radio/`, `Chip/`; `src/components/molecules/TextField/`, `SegmentedControl/`, `Select/`, `FilterChips/`, `RadioField/`, `Menu/`.
- Overlay dan feedback: `src/components/atoms/Dialog/`, `Sheet/`, `DockedSheet/`; `src/components/molecules/ConfirmDialog/`, `Toast/`.
- Token/state global: `src/styles/tokens.css` dan story tiap komponen (`*.stories.tsx`).

Baseline Android yang dibandingkan:

- Shell dan aksi async: [`RuviiaApp.kt`](../android/src/main/kotlin/com/eryzee/ruviia/ui/RuviiaApp.kt).
- Layar, form, dialog, preview: [`LedgerScreens.kt`](../android/src/main/kotlin/com/eryzee/ruviia/ui/LedgerScreens.kt).
- Theme/token: `android/src/main/kotlin/com/eryzee/ruviia/theme/RuviiaTheme.kt`, `android/src/main/kotlin/com/eryzee/ruviia/theme/Tokens.kt`, dan [`tokens.json`](../design/tokens.json).
- Uji alur offline/input cepat: [`OfflineFlowsTest.kt`](../android/src/androidTest/kotlin/com/eryzee/ruviia/OfflineFlowsTest.kt).

## Pemetaan per layar

| Layar | Pemakaian saat ini | Komponen acuan utama |
|---|---|---|
| Beranda | Input cepat, pilihan akun/kategori, simpan, Undo, riwayat singkat | TextField dengan parse error, pilihan tunggal bergaya pill, primary/ghost button, toast sukses/gagal |
| Pemasukan | Pilih akun, input nominal/catatan, simpan, Undo | Select, TextField numeric, primary/ghost button, inline validation, toast |
| Riwayat | Menu aksi transaksi, edit, konfirmasi hapus | Menu/action menu, form edit (sheet atau dialog sesuai panjang), destructive confirm dialog, Undo bila tersedia |
| Dompet | Akun, transfer, hitung ulang tunai, tambah/edit akun | Select, TextField numeric, button, modal sheet untuk form bila sesuai, toast |
| Bensin | Ringkasan baca-saja | Shell, Island/surface, tipografi nominal |
| Pengaturan | Jatah, kebijakan carry, kategori, harga bensin | TextField numeric, segmented control carry, checkbox kategori, button, inline validation, toast |

## Batas platform dan bukti yang ada

- Referensi mengukur CSS dalam px; Compose memakai dp dan metrik font Android. Kesetaraan visual harus diuji pada viewport/perangkat yang setara, bukan menyalin angka px mentah.
- Target sentuh Sphyx 44px tidak boleh menurunkan persyaratan ruviia: hit target interaktif tetap ≥48dp. Siluet visual dapat dipertahankan dengan hit area yang diperluas jika tidak mengganggu kontrol berdekatan.
- Android sudah memiliki preview layar terang, gelap, dan font scale 1.5 di `LedgerScreens.kt`, serta instrumentasi alur offline/input cepat di `OfflineFlowsTest.kt`. Belum ada matriks preview/test state visual untuk komponen custom atau perbandingan screenshot.
- Error validasi field dan kegagalan operasi berbeda: validasi tetap melekat ke field; kegagalan operasi dilaporkan melalui toast in-app. Navigasi, fokus, dan ketikan tidak menghasilkan toast.

## Keputusan untuk tahap berikut

1. **5b selesai:** token, generator, font lokal, lisensi, dan kontras dicatat di atas.
2. **5c selesai:** komponen inti di-port ke `RuviiaComponents.kt` + shadow per lapis di `RuviiaShadow.kt`, dan polesan `insetShadow`, `SegmentedControl`, serta `LocalFieldSurfaceRaised` selesai.
3. **5d–5e selesai:** shell, `BottomNav` 5 slot, modal `Sheet`, `ToastBanner` + `Urungkan`, `InboxList`, serta relayout 6 layar di-port ke komponen Sphyx; dukungan tablet/`CmsShell` dan `DockedSheet` ditunda dengan persetujuan pengelola.
4. **5f selesai (siap gate M3):** 20 tes instrumentasi Android di `SM-A515F`, audit `font_scale 1.5`, `:core:allTests`, `web` build/tsc, `generate.mjs --check`, audit Material3, dan `privacy-check` P1–P7 lulus.
