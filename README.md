# Kasir Warung Android

Aplikasi Android WebView untuk membuka website Kasir Warung. Source code, aset, dan konfigurasi Android berada langsung di root repository agar GitHub Actions dapat membangun APK debug.

## Website

Aplikasi membuka `https://kasirwarung-id.netlify.app/`. Navigasi Beranda, Kasir, dan Info, tampilan offline, unggah/unduh file, serta logo Kasir Warung tetap tersedia.

## Build APK

Workflow **Build Android APK** dapat dijalankan manual dari tab **Actions** dan berjalan pada setiap push ke `main`. GitHub Actions menyiapkan Java 17 dan Android SDK Platform 35, lalu mengunggah APK debug sebagai artifact `kasir-warung-debug-apk`.

Build lokal menggunakan Gradle Wrapper:

```sh
./gradlew assembleDebug
```

Pastikan Java 17 dan Android SDK Platform 35 tersedia. APK debug dihasilkan di `app/build/outputs/apk/debug/app-debug.apk`.

## Identitas aplikasi dan logo

Namespace dan application ID yang digunakan adalah `id.kasirwarung.app`. Logo utama tersedia di `assets/logo-kasir-warung.png`, dan ikon launcher beserta ikon adaptif untuk seluruh kepadatan layar berada di `app/src/main/res/`.

Repository ini berisi aplikasi Android pembungkus, bukan source website yang di-host di Netlify. APK debug tidak ditandatangani sebagai rilis produksi.
