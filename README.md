# BillingWaw

BillingWaw adalah aplikasi manajemen *billing* dan *Kiosk Mode* yang dirancang khusus untuk perangkat Android (seperti tablet persewaan game atau warnet). Aplikasi ini memungkinkan pemilik perangkat (Admin) untuk menyewakan perangkatnya dalam batasan waktu tertentu dengan sistem paket, serta membatasi aplikasi apa saja yang dapat diakses oleh pengguna/penyewa.

## Fitur Utama

- **Kiosk Mode (Lock Task Mode):** Memanfaatkan fitur `DevicePolicyManager` dari Android untuk mengunci layar hanya pada aplikasi ini dan aplikasi-aplikasi lain yang diizinkan (*whitelisted*). Pengguna tidak dapat keluar dari aplikasi tanpa PIN Admin.
- **Sistem Billing & Paket Waktu:** Admin dapat membuat daftar paket sewa waktu (contoh: 1 Jam = Rp 3.000). Penyewa cukup memilih paket, dan penghitungan mundur (*countdown*) akan langsung dimulai.
- **Overlay Timer Transparan:** Selama waktu berjalan, sebuah *timer* transparan akan melayang di atas semua aplikasi (meskipun pengguna sedang membuka game). *Timer* ini bisa digeser letaknya dan tidak bisa ditutup secara sepihak.
- **Penghentian Sesi Otomatis:** Ketika waktu habis, aplikasi yang sedang dibuka akan langsung tertutup dan perangkat akan kembali terkunci di layar utama BillingWaw, menunggu sesi/pembayaran berikutnya.
- **Whitelist Aplikasi:** Admin dapat mengatur secara spesifik aplikasi atau game apa saja yang boleh muncul di halaman *Home* dan dapat dimainkan oleh pengguna.
- **Keamanan PIN Admin:** Pengaturan (*Settings*), penambahan aplikasi, pengubahan paket, dan fitur untuk menonaktifkan mode Kiosk semuanya diproteksi oleh PIN otentikasi.

## Arsitektur Teknis & Teknologi

Aplikasi ini dikembangkan menggunakan tumpukan teknologi Android modern:
- **Kotlin:** Bahasa pemrograman utama.
- **Jetpack Compose:** Digunakan 100% untuk membangun seluruh antarmuka pengguna (UI), dari layar *Home* hingga *Overlay Service*.
- **Room Database:** Digunakan untuk penyimpanan lokal (menyimpan pengaturan PIN, daftar aplikasi yang diizinkan, akhir sesi aktif, dan daftar paket billing).
- **DevicePolicyManager (DPM):** Mengatur perangkat sebagai *Device Owner* agar dapat mengakses `LockTaskMode` secara mandiri tanpa perlu disematkan (*screen pinning*) secara manual.
- **WindowManager & Foreground Service:** Digunakan oleh `BillingService` untuk menampilkan status *timer* melayang di atas aplikasi lain dan menjaga aplikasi tetap berjalan stabil di *background*.
- **Jetpack Navigation:** Menangani perpindahan antar layar (seperti *Onboarding*, Home, Settings, Pemilihan Paket).

## Cara Instalasi & Menjadikan Device Owner

Agar fitur Kiosk (penguncian perangkat) dapat bekerja dengan baik, aplikasi **HARUS** di-set sebagai *Device Owner*. 

1. **Persiapan:** Pastikan perangkat Anda tidak memiliki akun Google yang login (jika ada, harus dihapus sementara) dan belum ada aplikasi Device Owner lainnya.
2. **Build APK:** Lakukan proses *Build* APK (`.\gradlew assembleDebug` atau `assembleRelease`) dan instal di perangkat Anda.
3. **Set Device Owner via ADB:** Hubungkan perangkat ke komputer, buka terminal/CMD, dan jalankan perintah ADB berikut:
   ```bash
   adb shell dpm set-device-owner net.rcdevgames.billingwaw/.DeviceAdminReceiver
   ```
4. Buka aplikasi BillingWaw. Jika perintah di atas berhasil, aplikasi akan mendeteksi status "Kiosk Aktif" dan akan memandu Anda untuk mengatur PIN Admin pada saat awal peluncuran (Onboarding).

## Izin (Permissions) yang Digunakan

Aplikasi akan meminta izin berikut secara *runtime*:
- `SYSTEM_ALERT_WINDOW` (Tampilkan di Atas Aplikasi Lain): Diperlukan agar *timer countdown* dapat melayang di atas layar.
- `POST_NOTIFICATIONS` (Pemberitahuan): Diperlukan untuk Android 13+ agar `Foreground Service` (timer) dapat berjalan di latar belakang.

## Alur Penggunaan (User Flow)

1. **Admin / Pemilik:**
   - Membuka aplikasi pertama kali, mengatur PIN Admin.
   - Mengatur daftar paket *billing* (durasi dan harga) di menu Pengaturan.
   - Memilih aplikasi/game mana saja yang boleh dimainkan (Whitelist App) di menu Pengaturan.
   - Menyerahkan tablet ke penyewa di halaman Pemilihan Paket.
2. **Pengguna / Penyewa:**
   - Melihat layar "Pilih Paket" dan memilih durasi yang ingin dimainkan (atau Admin yang membukakannya).
   - Layar akan beralih ke *Home Screen*, menampilkan jam, tanggal, dan aplikasi game yang diizinkan.
   - Penyewa membuka game, *timer overlay* akan muncul melayang di pojok layar.
   - Penyewa dapat mengklik *Stop Bermain* jika ingin mengakhiri sesi lebih awal.
   - Jika waktu habis, sistem memotong akses game dan melempar pengguna kembali ke layar pilih paket/home.

## Penghentian Kiosk (Uninstall Aplikasi)

Karena aplikasi adalah *Device Owner*, Anda tidak dapat langsung menghapusnya seperti aplikasi biasa. Untuk melakukan *uninstall*:
1. Buka aplikasi BillingWaw, klik Settings (Masukkan PIN Admin).
2. Klik tombol **Keluar Kiosk Mode (Revoke Admin)**.
3. Aplikasi akan melepaskan hak *Device Owner*-nya, setelah itu aplikasi dapat di-*uninstall* seperti biasa dari pengaturan HP Anda.

---
**Catatan Penting:** Pembuatan aplikasi ini menargetkan penggunaan pada Android API Level 26 ke atas dan telah disesuaikan dengan transisi Compose UI terbaru.
