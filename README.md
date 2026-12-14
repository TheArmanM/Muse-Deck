# Muse Deck Android — MVP

Aplikasi Android untuk membuka beberapa akun Muse dalam satu aplikasi, masing-masing dengan nama agent dan sesi login terpisah.

Contoh:

- **Piko** — Akun utama / SapaCare
- **Muse 2** — Riset
- **Muse 3** — Coding

Navbar kayu di bawah berisi Kapal, Kru, tombol Rekrut Kru, Monitor (Bounty Board), dan Peta. Tema One Piece "Grand Line Edition": tiap agent memilih Jolly Roger karakter One Piece sebagai avatarnya (Kru Topi Jerami, Yonko & Legenda, Shichibukai & Supernova), agent aktif tampil sebagai poster WANTED, estimasi token ditampilkan sebagai bounty Berry, dan status VPN tampil sebagai Log Pose. Tidak perlu logout-login setiap kali berganti akun.

## Cara kerja

Setiap akun memakai profil WebView AndroidX yang berbeda. Profil tersebut mempunyai cookies dan web storage sendiri, sehingga sesi login satu akun tidak menimpa akun lain.

Login pertama tiap akun tetap dilakukan di halaman resmi `muse.ai` di dalam aplikasi. Muse Deck tidak meminta, melihat, atau menyimpan password.

## Fitur

- Tambah akun Muse sebanyak yang dibutuhkan
- Edit nama agent, peran/catatan, dan warna
- Hapus akun dari Muse Deck sekaligus membersihkan sesi lokalnya
- Cari agent berdasarkan nama atau peran
- Keterangan terakhir dibuka
- Maksimal empat halaman WebView dipertahankan hidup sekaligus untuk menghemat memori; sesi akun lain tetap tersimpan di profilnya
- Upload file dari halaman Muse
- Permintaan izin mikrofon/kamera diteruskan hanya untuk origin Muse
- Jendela popup login ditangani di dalam aplikasi
- Beranda perkamen East Blue (terang) / Grand Line malam (gelap) dengan navbar kayu melayang dan jarak aman dari poni/status bar
- Avatar agent berupa medali Jolly Roger karakter pilihan; foto akun Muse asli tampil sebagai stempel kecil di pojok medali
- Tema Terang/Sistem/Gelap dan warna aksen bebas (preset, slider RGB, atau kode hex)
- Kartu hero poster WANTED menampilkan Jolly Roger agent aktif dan bounty-nya; foto akun diambil dari halaman Muse bila tersedia, atau bisa dipasang manual dari galeri lewat menu edit kru
- Kartu Log Pose status VPN (hanya menampilkan status, negara/kota lokasi IP, dan IP tersamar; VPN-nya sendiri tetap aplikasi VPN pengguna)
- Bounty Board: peringkat status Bekerja/Idle/Belum login dan bounty estimasi token tiap kru (estimasi dari aktivitas yang terlihat, bukan sisa kuota resmi Muse)

## Install APK

1. Download file `muse-deck-android.apk`.
2. Buka file tersebut di HP Android.
3. Jika Android meminta izin, izinkan instalasi dari aplikasi yang dipakai untuk membuka APK.
4. Buka **Muse Deck**.
5. Login ke akun pertama, lalu pakai tab Agent di navbar bawah untuk pindah dan login ke akun berikutnya.

APK MVP ini adalah build debug untuk pengujian pribadi, bukan aplikasi resmi Meta/Muse dan belum diterbitkan di Play Store.

## Build dari source

Prasyarat: JDK 17 dan Android SDK platform 35.

Buka folder ini di Android Studio lalu jalankan konfigurasi `app`, atau dari terminal:

```bash
gradle assembleDebug
```

APK hasil build berada di:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Batasan yang perlu dites di HP

- Android System WebView/Chrome di HP harus mendukung fitur `MULTI_PROFILE`. Jika tidak, aplikasi menampilkan layar penjelasan dan tombol update, bukan mencampur sesi akun.
- Ini membuka versi web Muse, jadi notifikasi push dari aplikasi Muse resmi tidak otomatis masuk ke Muse Deck.
- Fitur suara, upload, dan alur login tertentu perlu diuji langsung karena perilaku halaman web di WebView bisa berbeda dari aplikasi resmi/browser.
- Sesi masih bisa kedaluwarsa mengikuti kebijakan Muse/Meta.
- Memori tiap agent tetap terpisah; aplikasi ini hanya mengatur akses dan identitas visualnya.

## Update otomatis

Mulai versi 0.3.0, Muse Deck mengecek `update.json` di repository ini setiap dibuka.
Jika ada versi lebih baru, kartu update muncul di Beranda; ketuk **Update** untuk
mengunduh dan menginstallnya (Android tetap meminta satu konfirmasi install).
File APK dirilis sebagai `releases/muse-deck.apk.b64` dan diverifikasi dengan SHA-256
yang tercantum di `update.json` sebelum installer dibuka.
