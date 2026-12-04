# BlueMerry Messenger — Android Native Jetpack Compose (v10 / v2.9.5)

Aplikasi Android **100% Native Jetpack Compose** untuk BlueMerry (`https://bluemerry.my.id`) dengan interaksi modern, Voice Note (VN), shimmer loading skeleton, iPhone blur pinch-to-zoom, swipe navigation, serta auto-update APK langsung tanpa bentrok.

## Pembaruan Utama v10 (v2.9.5)
1. **Navigasi Swipe Antar Tab Bottom Bar (`HorizontalPager`):**
   - Geser layar ke kiri/kanan untuk berpindah antar tab (*Chats, Kontak, Grup, Updates, Menu*) — klik tab tetap berjalan dengan animasi halus.
2. **Fitur Voice Note (VN) + Long-Press Tombol Kirim → VN:**
   - Tahan lama (long-press) tombol **Kirim (➤)** untuk langsung berubah animasi menjadi ikon **Mic (🎙️ VN)** dan mulai merekam audio `.m4a` lengkap dengan waveform bergerak, timer live, tombol batal & kirim.
   - Pemutar Voice Note native langsung di dalam bubble chat dengan progress bar & durasi.
3. **Shimmer Loading Skeleton:**
   - Efek animasi skeleton shimmer di daftar Chats, isi obrolan, Kontak, Grup, Updates, dan Digital Shop.
4. **Collapsible Profile Parallax + Swipe-Up Ikon Profil:**
   - Geser ke atas (swipe up) pada ikon/kartu profil di *Chats* atau *Menu* untuk langsung membuka halaman **Profil Saya** tanpa perlu klik.
   - Halaman Profil kini memiliki header parallax yang otomatis mengecil dan menempel rapi saat di-scroll.
5. **iPhone / Instagram Vibes — Long-Press Blur Fullscreen & Pinch-to-Zoom:**
   - Tekan lama (atau ketuk) foto di Chat, Updates, Profil, atau QRIS untuk membukanya layar penuh dengan latar blur ala iPhone, lengkap dengan *pinch-to-zoom* (1x–5x), ketuk 2x zoom, dan geser ke bawah untuk menutup.
6. **Perbaikan Toggle ON/OFF Aktivitas Realtime:**
   - Memperbaiki bug parsing boolean JSON (`share_activity` & `auto_post_activity`) + update optimistik sehingga tombol ON/OFF langsung bekerja normal.
7. **Izin Instal APK & Auto-Deteksi Update dari Web:**
   - Mendukung `REQUEST_INSTALL_PACKAGES` + panel status izin instal otomatis di menu *Pembaruan Aplikasi* + auto-deteksi URL update dari server Web `/api/auth/me` dan cek otomatis saat aplikasi dibuka kembali.
