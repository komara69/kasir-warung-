# Pembungkus Android Kasir Warung

Proyek Android WebView untuk membuka website Kasir Warung. APK dibangun otomatis melalui GitHub Actions.

## URL website

Alamat awal saat ini disetel ke `https://kasirwarung-id.netlify.app/` pada `app/src/main/java/id/kasirwarung/app/MainActivity.java`. Jika alamat publik Netlify berbeda, ubah `BASE_URL`, `PRIMARY_DOMAIN`, dan host pada fungsi `isTrustedHost()` ke domain Netlify yang benar sebelum build.

## Upload ke GitHub melalui HP

1. Buat/pilih repository GitHub untuk aplikasi Android (misalnya `kasir-warung-android`).
2. Ekstrak ZIP ini.
3. Upload seluruh file proyek langsung ke root repository; jangan masukkan file-file tersebut ke dalam folder `kasir-warung-android`. Pastikan `app/`, `build.gradle`, `settings.gradle`, `gradle.properties`, dan `.github/` terlihat langsung di halaman utama repository.
4. Buka tab **Actions** dan aktifkan workflow bila diminta.
5. Pilih **Build Android APK** lalu tekan **Run workflow**.
6. Setelah proses selesai dengan tanda hijau, buka hasil workflow dan unduh artifact `kasir-warung-debug-apk`.

Workflow juga berjalan otomatis ketika ada perubahan yang di-push ke branch `main` atau `master`.

## Catatan

Repository ini khusus sumber aplikasi Android pembungkus (WebView), bukan sumber website untuk Netlify. Website harus tetap memiliki file HTML, JavaScript, CSS, dan asetnya di repository website tersendiri. APK release dari workflow belum ditandatangani dengan kunci rilis pribadi.

## Logo aplikasi

Logo resmi Kasir Warung sudah dipasang pada ikon aplikasi Android (semua kepadatan layar), ikon adaptif, serta logo di dalam aplikasi. File master tersedia di `assets/logo-kasir-warung.png`.
