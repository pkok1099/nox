# B-01/B-02 — Verifikasi manual stacked sub-sheet

Catatan ini menutup celah test perilaku untuk perubahan `f841d04` (touch barrier B-01 dan
clip + backdrop B-02) yang belum bisa diuji otomatis tanpa menambah ketergantungan Compose UI
test. **Dokumen ini adalah prosedur verifikasi manual yang belum dieksekusi**; tidak ada hasil
pengukuran perangkat nyata di dalamnya. Status B-01/B-02: **pending verifikasi manual**.
Semua angka di bawah adalah target atau ekspektasi yang diturunkan dari rumus/spesifikasi,
bukan hasil pengukuran. Jalankan prosedur ini dan catat observasi nyata sebelum menyatakan
B-01/B-02 lulus; jangan menggantinya dengan "terlihat benar".

## Alat dan persiapan

- APK debug dari commit ini (`assembleDebug`, Colab/QA). Pasang di perangkat arm64-v8a, API ≥ 31.
- Catat `adb shell wm density` (mis. 440 dpi ⇒ 1 dp = 2,75 px) dan resolusi layar.
- Aktifkan Developer Options → **Pointer location** untuk membaca koordinat sentuh.
- Siapkan perekaman layar 60 fps (`adb shell screenrecord --time-limit 20 /sdcard/stack.mp4`)
  dan ekstrak frame dengan `ffmpeg` untuk memeriksa tengah animasi.
- Jalur stack yang dipakai: buka **Settings** (root dock) lalu buka sub-sheet non-root, misalnya
  **Toolbars** (Settings → Toolbars) atau **Advanced** (Settings → Advanced). Settings harus
  tetap menjadi lembar di bawah; jangan memakai Menu → Settings karena Settings adalah root dock
  tab dan memang tidak menumpuk.

## B-02a — Backdrop: hanya Solid yang mengecat badan kartu

Ulangi untuk gaya backdrop **Blur**, **Solid**, dan **Transparan**
(Settings → Customization → Advanced → "Efek blur (navbar & sheet)").

1. Buka Settings → Toolbars, tunggu animasi selesai penuh (fraksi stack = 1).
2. Ambil screenshot. Periksa area kartu Toolbars di bawah strip 16 dp:
   - **Solid**: badan kartu opak; tidak ada teks/kontrol Settings yang tampak menembus kartu.
   - **Blur**: latar buram terlihat di dalam kartu; tidak ada baris Settings yang terbaca.
   - **Transparan**: latar halaman terlihat di dalam kartu; tidak ada baris Settings yang terbaca.
3. Jika ada baris/toggle Settings yang terlihat di dalam kartu (di bawah strip 16 dp), catat
   posisi (x, y) dan gaya backdrop; itu regresi B-02.

## B-02b — Clip lembar bawah hanya strip 16 dp

1. Rekam layar saat Settings → Toolbars dibuka (push) dan ditutup (pop).
2. Pada frame tengah animasi (fraksi ≈ 0,5), ukur tinggi pita Settings yang terlihat di atas
   tepi atas kartu, lalu bandingkan dengan target. Rumus target: `tinggi = 16 dp × fraksi × density`.
   Contoh target untuk 440 dpi, fraksi 0,5: `16 × 0,5 × 2,75 = 22 px` (≈ 8 dp). Target pada
   stack penuh: 44 px.
3. Toleransi ±2 px untuk anti-alias batas clip. Pita harus tumbuh/menyusut mulus mengikuti
   kartu; tidak boleh ada lompatan dan tidak boleh ada isi Settings di bawah batas pita.
4. Ulangi untuk ketiga gaya backdrop. Pada Blur/Transparan isi Settings di bawah batas clip
   tidak boleh terlihat menembus kartu (ghosting) di frame mana pun.

## B-01 — Touch barrier lembar bawah

Gunakan Settings → **Toolbars** karena konten Toolbars pendek sehingga bagian bawah kartu
kosong, sementara daftar Settings di bawahnya berisi baris interaktif di y yang sama.

1. Sebelum stack, screenshot Settings dan catat koordinat salah satu baris/toggle Settings yang
   berada di sepertiga bawah panel (mis. y = y_toggle). Ini hanya untuk pembanding.
2. Buka Settings → Toolbars dan tunggu stack penuh.
3. **Tap area kosong kartu**: `adb shell input tap x y_toggle` (x = tengah layar). Ulangi 5×.
   Ekspektasi: nilai toggle Settings *tidak* berubah, stack tetap Settings → Toolbars, dan
   tidak ada navigasi baru. Bandingkan screenshot sebelum/sesudah; selisih hanya boleh berasal
   dari efek ripple kartu, bukan dari kontrol Settings.
4. **Tap strip**: hitung `y_strip = y_panel_top + 8 dp × density` (mis. 440 dpi ⇒ +22 px dari
   tepi atas panel) dan `x = lebar/2`. Tap 5×. Ekspektasi: tidak ada aksi Settings yang terpanggil
   dan stack tidak berubah. Jika barrier hilang, sentuhan bisa diteruskan ke lapisan Settings
   (terlihat sebagai perubahan fokus/ripple/scroll di pita 16 dp).
5. **Drag di strip**: `adb shell input swipe x y_strip x (y_strip + 150) 300`. Bandingkan crop
   pita 16 dp pada screenshot sebelum dan sesudah; harus identik (tidak ada scroll Settings).
6. **Drag di area kosong kartu**: swipe vertikal di area kosong kartu (bukan pada daftar
   Toolbars). Daftar Settings tidak boleh bergulir; jika bergulir, baris Settings akan bergeser
   dan crop pita berubah — catat offset sebelum/sesudah.
7. Ulangi langkah 3–6 untuk backdrop Solid, Blur, dan Transparan.

Kriteria lulus: tidak ada perubahan state Settings (toggle/scroll/navigasi) dari sentuhan yang
tidak diklaim konten kartu, pada ketiga gaya backdrop, di semua koordinat yang diuji.

## Kenapa tidak ada test Compose UI otomatis

Task ini melarang menjalankan Gradle, sehingga penambahan `androidx.compose.ui:ui-test-junit4`,
`ui-test-manifest`, platform BOM untuk konfigurasi test, dan aturan Robolectric Compose tidak
bisa dikompilasi/diverifikasi di sini. Menambahkannya tanpa verifikasi berisiko memerahkan
`compileDebugUnitTestKotlin`/`testDebugUnitTest` untuk seluruh branch. Test logika yang ada
(`MorphStackedSheetTest`) mengunci aturan murni yang diuji: hanya backdrop Solid yang mengecat
badan kartu, tinggi clip dibagi skala lembar bawah, clamp fraksi stack, dan fraksi tertutup.
Verifikasi B-01/B-02 masih **pending verifikasi manual** dan harus dilakukan sesuai langkah di
atas sampai lingkungan bisa menjalankan Compose UI test dengan aman.
