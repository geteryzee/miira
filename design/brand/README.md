# brand

Aset dan aturan pakai logo ruviia. Logo adalah huruf "r" miring yang solid: batang miring di
kiri, bilah atas yang meruncing ke kanan, lengkung turun ke kaki yang dipotong datar.

Aset ini terpisah dari `design/tokens.json`. Tokens mengatur UI di dalam aplikasi; berkas di sini
mengatur ikon, splash, dan identitas. Berkas di sini bukan hasil generate, jadi boleh diedit
langsung (lihat "Mengubah logo").

## Cerita logo

Satu cerita utama dengan dua pendukung. Jangan menambah makna lain.

1. **Gerak maju.** Kemiringan memberi kesan cepat, selaras dengan input ≤ 2 detik (PRD §4).
2. **Jalan terbuka.** Celah putih di tengah dibaca sebagai ruang yang masih lapang di depan.
3. **Pijakan.** Kaki yang dipotong datar membuat bentuknya berdiri mantap.

Hindari narasi "jatah yang tergerus": maknanya negatif dan bertentangan dengan tujuan produk.

## Warna

| Peran | Hex | Dipakai untuk |
|---|---|---|
| Espresso | `#3E2C22` | Latar ikon rilis dan splash |
| Krem | `#F1E6D3` | Glif ikon rilis dan splash |
| Kobalt | `#1F3FD6` | Latar ikon beta |
| Garis blueprint | `#F4F1EA` | Outline glif, grid, dan panduan di ikon beta |

Kontras krem di atas espresso 10,7:1. Warna merek tidak dipakai sebagai warna status
(aman/waspada/habis) dan tidak menggantikan token UI di `design/tokens.json`.

## Berkas

Semua di `svg/`, kanvas 2000×2000 kecuali disebut lain.

| Berkas | Kegunaan |
|---|---|
| `ruviia-release.svg` | Ikon rilis lengkap: latar espresso + glif krem. Sumber PNG 512 px Play Store dan favicon. |
| `ruviia-release-foreground.svg` | Lapisan depan adaptive icon rilis (transparan). Latar adaptive icon: warna `#3E2C22`. |
| `ruviia-beta.svg` | Ikon beta lengkap: latar kobalt, grid blueprint, glif outline, titik anchor. |
| `ruviia-beta-background.svg` | Lapisan belakang adaptive icon beta (kobalt + grid + panduan). |
| `ruviia-beta-foreground.svg` | Lapisan depan adaptive icon beta (glif outline + titik anchor). |
| `ruviia-mono.svg` | Siluet satu warna untuk `monochrome` adaptive icon (ikon bertema Android 13+). |
| `ruviia-notification.svg` | Siluet untuk ikon status bar, kanvas 24×24 dp, glif 20 dp. |
| `ruviia-splash-icon.svg` | Ikon splash, kanvas 288×288 dp, glif krem di dalam lingkaran 192 dp. |
| `ruviia-splash-preview.svg` | Pratinjau splash layar penuh (360×800 dp). Hanya acuan, bukan aset yang dikirim. |

`source/ruviia-original.svg` adalah gambar asli dari desainer sebelum disetel (glif lebih besar
dan tidak mengikuti zona aman). Pakai hanya sebagai rujukan bentuk.

## Aturan pakai

**Ikon peluncur (adaptive icon).** Lapisan 108×108 dp. Glif sudah diskalakan agar seluruh
bentuknya berada dalam lingkaran 33 dp dari pusat, di dalam zona aman 66 dp
([panduan Android](https://developer.android.com/develop/ui/views/launch/icon_design_adaptive)).
Jangan memperbesar glif di lapisan depan.

**Rilis dan beta berbeda ikon.** Hanya ikon peluncur dan splash yang membedakan keduanya. Ikon
notifikasi dan favicon memakai siluet solid yang sama.

**Ukuran minimum.**
- Rilis: terbaca sampai 36 dp; di 24 dp celah tengah mulai menutup (hanya terbaca sebagai bentuk padat).
- Beta (outline): jangan dipakai di bawah 48 dp sebagai ikon utama. Di ukuran kecil, grid dan titik anchor
  praktis hilang; pembeda yang bertahan hanya warna kobalt.
- Notifikasi: selalu siluet solid, tidak pernah outline.

**Ruang bebas.** Di luar ikon (mis. di README, situs, kartu), beri jarak sekurang-kurangnya
setengah lebar glif di semua sisi.

**Jangan:**
- memutar, membalik, atau menarik glif tidak proporsional;
- menambah bayangan, gradasi, atau lencana ke glif;
- menaruh glif krem di atas latar terang (kontras hilang);
- memakai warna kobalt untuk rilis atau espresso untuk beta.

## Splash screen

Layar penuh espresso `#3E2C22` dengan glif krem di tengah, tanpa kotak atau wadah di sekitarnya.

Untuk Android 12+ pakai API `androidx.core:core-splashscreen`:

- `windowSplashScreenBackground` = `#3E2C22`
- `windowSplashScreenAnimatedIcon` = ikon dari `ruviia-splash-icon.svg`
- jangan setel `windowSplashScreenIconBackgroundColor` (tanpa latar ikon)

Ikon splash tanpa latar ikon berukuran 288×288 dp dan isinya harus muat di lingkaran 192 dp;
sisanya dipotong oleh sistem ([panduan splash screen](https://developer.android.com/develop/ui/views/launch/splash-screen)).
`ruviia-splash-icon.svg` sudah memenuhi aturan itu. Beta memakai splash yang sama dengan rilis,
kecuali tim memutuskan lain.

## Mengubah logo

1. Ubah SVG di sini. Pertahankan glif di dalam lingkaran 33 dp dari pusat pada kanvas 108 dp.
2. Jalankan ulang uji keterbacaan di 48, 36, dan 24 dp sebelum menggabung.
3. Perubahan warna merek atau pembeda rilis/beta dicatat di `docs/DECISIONS.md`.

## Catatan teknis

Beberapa SVG di folder ini membawa blok `<metadata>` C2PA (kredensial konten yang ditambahkan
alat pembuat). Blok itu tidak memengaruhi tampilan dan boleh diabaikan atau dibuang saat
mengonversi ke vector drawable Android.
