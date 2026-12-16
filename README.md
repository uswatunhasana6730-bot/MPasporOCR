# M-Paspor OCR (Prototype Android Studio)

Prototype Android native berbasis Kotlin untuk demonstrasi usulan OCR pada tahap pengisian data identitas setelah foto KTP diunggah.

## Fitur
- Memilih foto KTP dari galeri Android.
- Membaca teks menggunakan Google ML Kit Text Recognition (Latin).
- Mencoba mengisi NIK, nama lengkap, tempat lahir, dan tanggal lahir secara otomatis.
- Semua kolom dapat diedit untuk pemeriksaan/koreksi pemohon.
- Tombol konfirmasi hanya memvalidasi data secara lokal; tidak terhubung ke server M-Paspor.

## Membuka dan membuat APK
1. Ekstrak ZIP ini.
2. Buka Android Studio → Open → pilih folder `MPasporOCR`.
3. Tunggu Gradle Sync selesai dan pastikan koneksi internet tersedia saat pertama kali mengunduh dependency.
4. Pilih Build → Build Bundle(s) / APK(s) → Build APK(s).
5. APK debug biasanya berada di `app/build/outputs/apk/debug/app-debug.apk`.

## Catatan
- Gunakan foto KTP uji milik sendiri atau data dummy. Jangan membagikan foto KTP asli sembarangan.
- Akurasi OCR dipengaruhi fokus, pencahayaan, kemiringan, dan tata letak dokumen.
- Pemetaan nama/tempat/tanggal lahir masih berupa heuristik prototype dan wajib diperiksa manual.
- Ini bukan aplikasi resmi Ditjen Imigrasi dan tidak mengirim atau menyimpan data ke server.

**LINK APK ANDROID : **
https://drive.google.com/file/d/1B8NzKAd3Av8pqL9rRCs0jTGGj3mnaKo_/view?usp=sharing
