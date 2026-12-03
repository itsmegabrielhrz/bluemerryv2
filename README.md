# BlueMerry Messenger — Android Native Jetpack Compose (v7 / v2.9.2)

Aplikasi Android **100% Native Jetpack Compose** untuk BlueMerry (`https://bluemerry.my.id`), bebas izin sensitif Play Protect dan mendukung build otomatis via GitHub Actions.

## Pembaruan Utama v7 (v2.9.2)
1. **Menu Terpisah & Rapi:**
   - **Menu → Profil Saya** dipisahkan dari **Akses Aktivitas Realtime** dan **Updates**.
   - Di dalam **Profil Saya** tersedia 3 tab: **👤 Profil**, **🔑 PIN & QR**, dan **⚙️ Setting**.
2. **QR Code Asli (ISO/IEC 18004) & Pemindai Kamera + Galeri:**
   - QR Code profil di-render lokal dengan ZXing Core (tampil tajam & 100% bisa di-scan).
   - Pemindai QR tersedia via kamera langsung (`ScanContract`) maupun dari gambar/screenshot galeri di tab Kontak dan PIN & QR.
3. **Login & Register via Google (Android Credential Manager):**
   - Mendukung **Masuk dengan Google** dan **Daftar Cepat dengan Google** ke endpoint `POST /api/auth/google` pada BlueMerry Web v2.9.
   - Isi `GOOGLE_WEB_CLIENT_ID` di `gradle.properties` (sama dengan Client ID di Admin Panel Web) atau atur langsung dari dialog **Server & Google OAuth** di halaman login.
4. **Captcha Gambar (Image Captcha):**
   - Verifikasi pendaftaran kini menampilkan **Captcha Gambar** lengkap dengan tombol refresh.
5. **Tema Klasik BBM Old (`bbm_classic`):**
   - Pilih **Modern Terang**, **Modern Gelap**, atau **📟 Klasik BBM Old** di **Menu → Profil → Tab Setting** (tersinkron ke server Web).
