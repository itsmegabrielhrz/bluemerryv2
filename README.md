# BlueMerry Messenger — Android Native Jetpack Compose (v9 / v2.9.4)

Aplikasi Android **100% Native Jetpack Compose** untuk BlueMerry (`https://bluemerry.my.id`) dengan dukungan build otomatis via GitHub Actions, update APK langsung tanpa bentrok, serta sinkronisasi notifikasi yang akurat.

## Pembaruan Utama v9 (v2.9.4)
1. **Update APK Langsung Tanpa Bentrok Paket:**
   - Konfigurasi **Release Signing konsisten** (v1 + v2 signing, auto-resolve path keystore root/app, dan log verifikasi SHA-256 sertifikat pada GitHub Actions).
   - Dilengkapi skrip pembuat keystore permanen 1-perintah (`scripts/generate-keystore.ps1` untuk Windows & `scripts/generate-keystore.sh` untuk Linux/macOS).
   - **Direct In-App APK Updater** via `FileProvider` dengan progress bar unduhan langsung di dialog, izin `REQUEST_INSTALL_PACKAGES`, dan pembersihan cache APK lama otomatis agar tidak bentrok nama berkas.
2. **Perbaikan Notifikasi Sudah Dibaca Tidak Muncul Kembali:**
   - Penyimpanan watermark terpusat & thread-safe (`NotifStateStore`) yang dibagikan antara foreground polling (`BlueMerryViewModel`) dan background worker (`BackgroundNotifWorker`).
   - Cold-boot baseline sync agar membuka ulang APK tidak mengulang notifikasi chat/PING lama.
   - Membaca pesan di PC/Web atau membuka chat di APK langsung menyinkronkan status `is_read` dan menghapus notifikasi di status bar Android (`cancelConversationNotifications`).
   - Ketuk notifikasi satuan di layar Notifikasi untuk langsung menandai sudah dibaca.
3. **Peningkatan Responsivitas Layar (HP Kecil, Landscape & Tablet):**
   - Lebar bubble chat dinamis menyesuaikan lebar layar (`ChatDetailScreen`), batas lebar kartu login (`AuthScreen`), scroll komentar `UpdatesScreen`, `imePadding()` pada form input, serta scroll horizontal pada baris chip filter.
   - Header Tema Klasik BBM Old kini konsisten hingga layar Notifikasi & Digital Shop.
