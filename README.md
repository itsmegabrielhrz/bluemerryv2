# BlueMerry Messenger — 100% Native Android (Jetpack Compose)

Aplikasi Android **100% Native tanpa WebView** yang dibangun dengan **Kotlin + Jetpack Compose + Material 3**, terhubung langsung ke REST API server BlueMerry Anda (kompatibel langsung dengan `bluemerry-v2.6.zip` tanpa perlu ubah backend).

## Fitur Utama
- **100% Native UI (Jetpack Compose Material 3)**: Tanpa WebView sama sekali — navigasi cepat, animasi halus, dukungan Dark/Light Mode, dan keyboard handling natif.
- **Persistent Session + Auto-CSRF (`OkHttp3`)**: Cookie sesi login PHP dan token CSRF (`X-CSRF-Token`) dikelola otomatis di belakang layar.
- **Chat Lengkap + Stiker Transparan SVG + PING!**: Render stiker SVG transparan langsung lewat **Coil-SVG**, upload foto/file multipart, reaksi pesan, tarik pesan, indikator **D/R**, serta getaran & nada natif saat mengirim/menerima **⚡ PING!**.
- **Digital Shop, Pembayaran QRIS & Upload Bukti Transfer**: Katalog paket Premium/Stiker/Badge, modal QRIS dengan **Simpan QRIS ke Galeri**, **Salin Nominal Persis (Kode Unik 3 Digit)**, pilih screenshot bukti transfer dari Galeri dengan pratinjau langsung, dan riwayat status pesanan.
- **Verified Badge (Centang Biru) & Premium Custom PIN (👑)**: Lencana centang biru + label, mahkota emas, cek & simpan Custom PIN langsung dari tab Menu.
- **Aktivitas Realtime + Native Android Auto-Detector (`ActivityMonitorService`)**: Mendeteksi otomatis aplikasi yang sedang dibuka di HP (Roblox, Mobile Legends, Free Fire, PUBG, Genshin Impact, Spotify, YouTube Music, Netflix, YouTube, Bstation, TikTok, dll.) dan langsung memposting ke Linimasa BlueMerry.
- **Updates/Linimasa, Kontak, Grup & Clear Notif**: Posting status, suka & komentar, tambah kontak via PIN, gabung grup, serta tombol **Clear Notif** di tab Notifikasi.
- **OneSignal Native Android SDK v5**: Push notification native otomatis terhubung ke `bm_user_<id>`.

---

## Cara Build File `.apk`

### Cara 1: Build Otomatis di Cloud via GitHub (Tanpa Install Android Studio)
1. Ekstrak `bluemerry-android-native-compose-v2.zip`.
2. Edit `gradle.properties` untuk mengisi URL server BlueMerry dan OneSignal App ID (opsional):
   ```properties
   BLUEMERRY_URL=https://domain-anda.com
   ONESIGNAL_APP_ID=isi-app-id-onesignal-anda
   ```
3. Unggah seluruh isi folder ke repository GitHub baru (boleh Private).
4. Buka tab **Actions** -> pilih **Build BlueMerry Native Compose APK** -> klik **Run workflow**.
5. Setelah selesai (~3 menit), unduh **BlueMerry-Native-APK** di bagian **Artifacts**, lalu install `app-release.apk` di HP Android Anda.

### Cara 2: Build di PC dengan Android Studio
1. Buka **Android Studio** -> **Open** -> pilih folder hasil ekstrak zip ini.
2. Sesuaikan `gradle.properties`, tunggu Gradle Sync selesai.
3. Klik **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**.
