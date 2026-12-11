# ROKORI EXECUTOR 3.0 — Build APK hanya dengan HP

## Isi versi 3.0
- Antarmuka hitam/neon hijau.
- Beberapa tab script Lua.
- Editor kode.
- Execute dan Stop (best-effort).
- Console output dan clear console.
- Open dan Save file melalui pemilih file Android.
- Runtime Lua lokal tertanam.

## Penting
Aplikasi ini menjalankan Lua di sandbox miliknya sendiri. Ini **bukan** executor yang menyuntikkan kode ke Rokori, memodifikasi game, atau mengakses akun. APK Rokori yang diberikan belum membuktikan adanya API/SDK scripting resmi. Integrasi game hanya dapat dilakukan melalui API/SDK resmi dengan izin pengembang.

## Cara build APK dari HP Android saja (GitHub Actions)
Kamu tidak perlu memasang Android Studio di HP. Build dilakukan oleh server GitHub.

1. Buka https://github.com/ lewat Chrome dan buat akun / login.
2. Tekan tombol **+** lalu pilih **New repository**.
3. Isi nama repository: `RokoriExecutor3`, pilih **Public** atau **Private**, lalu buat repository.
4. Download ZIP project ini dan ekstrak menggunakan ZArchiver atau pengelola file.
5. Upload seluruh ISI folder `RokoriExecutor3` ke repository GitHub. Pastikan folder `.github/workflows/build-apk.yml` ikut ter-upload. Di GitHub web, gunakan **Add file > Upload files**; file tersembunyi `.github` kadang tidak ikut saat memilih banyak file. Jika tidak terlihat, buat folder/file workflow secara manual dengan path `.github/workflows/build-apk.yml` dan salin isi file dari ZIP.
6. Buka tab **Actions** pada repository.
7. Jika diminta, pilih **I understand my workflows, go ahead and enable them**.
8. Pilih workflow **Build Android APK**, lalu tekan **Run workflow**.
9. Tunggu proses selesai dengan tanda hijau. Buka hasil run tersebut.
10. Di bagian **Artifacts**, download `rokori-executor-3.0-debug-apk`.
11. Ekstrak ZIP artifact, lalu instal `app-debug.apk` di HP. Izinkan instalasi dari Chrome/file manager bila Android memintanya.

## Jika build gagal
- Pastikan seluruh file dan folder ter-upload dengan struktur yang sama.
- Pastikan workflow ada di `.github/workflows/build-apk.yml`.
- Buka run yang gagal dan lihat bagian log merah.
- Project menggunakan JDK 17, Android Gradle Plugin 8.7.3, Gradle 8.x, Android SDK 35.

## Catatan teknis
- Tombol Stop meminta pembatalan thread; script yang tidak merespons interrupt mungkin tidak berhenti seketika.
- Jangan menjalankan script dari sumber tidak tepercaya.
- Tidak meminta izin jaringan atau aksesibilitas.
