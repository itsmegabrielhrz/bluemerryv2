# Panduan Update BlueMerry Web (v2.9.2) & Android Native APK (v9 / v2.9.4)

Lihat juga `scripts/generate-keystore.ps1` (Windows) dan `scripts/generate-keystore.sh` (Linux/macOS) untuk membuat keystore permanen dalam 1 perintah.

## 1. Setup Keystore Permanen (Wajib 1 Kali Agar Update APK Tidak Bentrok)
1. Jalankan skrip generator keystore di komputer Anda:
   - Windows PowerShell: `.\scripts\generate-keystore.ps1`
   - Linux/macOS: `bash scripts/generate-keystore.sh`
2. Simpan backup file `keystore/bluemerry-release.jks` di tempat aman (JANGAN commit ke repository publik).
3. Tambahkan 4 GitHub Repository Secrets (**Settings -> Secrets and variables -> Actions**):
   - `KEYSTORE_BASE64`: isi lengkap `keystore/KEYSTORE_BASE64.txt`
   - `KEYSTORE_PASSWORD`: password keystore Anda
   - `KEY_ALIAS`: `bluemerry`
   - `KEY_PASSWORD`: password keystore Anda

## 2. Build & Rilis APK via GitHub Actions
1. Push seluruh isi paket `bluemerry-android-native-compose-v9.zip` ke repository GitHub Anda.
2. Buka tab **Actions -> Build & Release BlueMerry Native APK -> Run workflow**, isi `release_version` = `2.9.4` (atau push tag `v2.9.4`).
3. Pastikan di log muncul `✅ Release keystore berhasil didekode` dan sidik jari `APK Signing SHA-256`.

## 3. Pasang & Update Langsung di HP Android
- **Migrasi pertama dari v8 lama (jika v8 dulu memakai debug key acak):** uninstall v8 lama **1 kali saja**, lalu instal `BlueMerry-v2.9.4.apk`.
- **Semua update berikutnya (`v2.9.5`, `v2.9.6`, dst.):** cukup naikkan nomor versi saat rilis dengan keystore yang sama -> pengguna cukup ketuk **⬇️ Perbarui Langsung** di aplikasi -> langsung menimpa tanpa bentrok paket & sesi login tetap tersimpan.
