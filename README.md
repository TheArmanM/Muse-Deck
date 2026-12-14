# Muse Deck

**Satu aplikasi Android untuk banyak akun Muse — tanpa logout-login.**

Muse Deck adalah aplikasi Android tidak resmi yang memungkinkan beberapa akun
Muse dibuka dalam satu aplikasi. Setiap akun tampil sebagai "agent" dengan nama,
peran, warna, dan avatarnya sendiri, serta sesi login yang benar-benar terpisah.
Berpindah akun cukup satu ketukan, tanpa keluar dari akun sebelumnya.

Sejak versi 0.4.0, Muse Deck hadir dengan tema **Grand Line Edition** yang
terinspirasi One Piece: setiap agent memilih Jolly Roger karakternya sendiri,
agent aktif tampil sebagai poster **WANTED**, estimasi token ditampilkan sebagai
**bounty** dalam Berry, dan status VPN tampil sebagai **Log Pose**.

> **Catatan:** Muse Deck adalah proyek pribadi dan tidak berafiliasi dengan
> Meta. Login tetap dilakukan di halaman resmi `muse.ai` di dalam aplikasi;
> Muse Deck tidak pernah meminta, melihat, atau menyimpan password pengguna.

---

## Fitur Utama

### Multi-akun tanpa logout

- Tambah akun Muse sebanyak yang dibutuhkan, masing-masing dengan nama agent,
  peran/catatan, dan warna sendiri.
- Setiap akun memakai profil WebView AndroidX yang berbeda, sehingga cookies
  dan web storage tiap akun terpisah dan sesi login tidak saling menimpa.
- Berpindah akun tidak mengeluarkan akun lain; maksimal empat halaman WebView
  dipertahankan hidup sekaligus untuk menghemat memori, sementara sesi akun
  lain tetap tersimpan di profilnya.
- Cari agent berdasarkan nama, peran, atau Jolly Roger.
- Keterangan terakhir dibuka untuk setiap agent.
- Hapus agent dari Muse Deck sekaligus membersihkan sesi lokalnya, tanpa
  menghapus akun Muse itu sendiri.

### Grand Line Edition

- **Jolly Roger sebagai avatar** — 27 medali karakter yang digambar langsung
  di dalam aplikasi: Kru Topi Jerami lengkap (Luffy sampai Jinbe), Yonko &
  Legenda (Shanks, Whitebeard, Roger, Kaido, Big Mom, Teach, Rayleigh, Ace,
  Sabo), serta Shichibukai & Supernova (Hancock, Mihawk, Law, Kid, Buggy,
  Doflamingo, Crocodile, Kuma). Satu bendera hanya dipakai satu agent agar
  tidak tertukar.
- Foto avatar akun Muse yang sebenarnya tetap tampil sebagai stempel kecil di
  pojok medali; foto diambil dari halaman Muse bila tersedia, atau dapat
  dipasang manual dari galeri lewat menu edit agent.
- **Kapal** — beranda dengan header yang tetap di tempat (sticky), poster
  WANTED untuk agent aktif, dan daftar Kru Kamu yang dapat digeser.
- **Pilih Kru** — daftar seluruh agent dengan status dan terakhir dibuka,
  lengkap dengan pencarian dan tombol kembali.
- **Bounty Board** — peringkat agent berdasarkan bounty, yaitu estimasi token
  dari aktivitas yang terlihat di aplikasi, beserta status
  Bekerja/Idle/Belum login dan total bounty seluruh kru.
- **Log Pose** — kartu status VPN yang hanya menampilkan status koneksi,
  negara/kota lokasi IP, dan IP tersamar. VPN-nya sendiri tetap aplikasi VPN
  pengguna; Muse Deck tidak menyediakan server VPN.
- **Peta** — pengaturan tema East Blue (terang), Grand Line malam (gelap),
  atau mengikuti sistem, plus warna aksen bebas melalui preset, slider RGB,
  atau kode hex.
- Navbar kayu melayang di bagian bawah (Kapal, Kru, tombol Rekrut Kru,
  Monitor, Peta) dengan jarak aman dari poni/status bar dan gesture bar.

### Update otomatis

- Aplikasi mengecek `update.json` di repository ini saat dibuka dan saat
  kembali dari latar belakang (maksimal sekali per menit).
- Jika ada versi lebih baru, kartu update muncul di beranda; ketuk **Update**
  untuk mengunduh dan memasangnya. Android tetap meminta satu konfirmasi
  install, dan data serta sesi login tetap aman karena update menimpa versi
  lama.
- File APK dirilis sebagai berkas `.b64` di folder `releases/` dan
  diverifikasi dengan SHA-256 yang tercantum di `update.json` sebelum
  installer dibuka.

### Lainnya

- Upload file dari halaman Muse.
- Permintaan izin mikrofon/kamera diteruskan hanya untuk origin Muse.
- Jendela popup login ditangani di dalam aplikasi.

---

## Cara Kerja

Setiap agent mendapatkan profil WebView AndroidX (`MULTI_PROFILE`) tersendiri.
Profil tersebut memiliki cookies dan web storage sendiri, sehingga login ke
satu akun tidak memengaruhi akun lain. Muse Deck hanya mengatur akses,
identitas visual, dan pemantauan status agent; memori dan percakapan tiap akun
tetap terpisah di sisi Muse.

Status Bekerja/Idle dan bounty adalah **estimasi** dari aktivitas yang
terlihat di dalam Muse Deck, bukan sisa kuota resmi Muse.

---

## Instalasi

Prasyarat: Android 8.0 (API 26) atau lebih baru, dengan Android System
WebView/Chrome yang mendukung fitur `MULTI_PROFILE`.

1. Unduh APK versi terbaru dari folder [`releases/`](releases/) atau dari
   kartu update di dalam aplikasi bila sudah terpasang.
2. Buka berkas APK di HP Android.
3. Jika Android meminta izin, izinkan instalasi dari aplikasi yang dipakai
   untuk membuka APK.
4. Buka **Muse Deck**, login ke akun pertama di halaman resmi Muse.
5. Gunakan tombol **+** (Rekrut Kru) untuk menambah akun berikutnya dan
   memilih Jolly Roger-nya, lalu tab **Kru** untuk berpindah akun.

Untuk memperbarui, pasang versi baru menimpa versi lama — **jangan uninstall
terlebih dahulu**, agar data agent dan sesi login tetap tersimpan.

APK yang dirilis adalah build untuk pengujian pribadi dan belum diterbitkan
di Google Play Store.

---

## Build dari Source

Prasyarat: JDK 17 dan Android SDK platform 35.

Buka folder ini di Android Studio lalu jalankan konfigurasi `app`, atau dari
terminal:

```bash
gradle assembleDebug
```

APK hasil build berada di:

```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## Struktur Repository

```text
.
├── app/
│   └── src/main/
│       ├── java/ai/musedeck/MainActivity.java   # seluruh logika aplikasi
│       ├── res/                                 # ikon dan tema
│       └── AndroidManifest.xml
├── releases/                                    # APK rilis (.b64) untuk updater
├── update.json                                  # metadata update otomatis
├── build.gradle
└── settings.gradle
```

---

## Privasi & Keamanan

- Password tidak pernah diminta, dilihat, atau disimpan oleh Muse Deck;
  login terjadi di halaman resmi `muse.ai`.
- Sesi login tersimpan lokal di profil WebView masing-masing akun di perangkat
  pengguna.
- Status Log Pose membaca status VPN perangkat dan lokasi IP publik melalui
  layanan `ipapi.co`; alamat IP yang ditampilkan disamarkan.
- Berkas update diverifikasi dengan SHA-256 sebelum installer dibuka.

---

## Batasan

- Android System WebView/Chrome di perangkat harus mendukung `MULTI_PROFILE`.
  Jika tidak, aplikasi menampilkan layar penjelasan alih-alih mencampur sesi
  akun.
- Muse Deck membuka versi web Muse, sehingga notifikasi push dari aplikasi
  Muse resmi tidak otomatis masuk ke Muse Deck. Disarankan tetap memasang
  aplikasi resmi sebagai pendamping.
- Fitur suara, upload, dan alur login tertentu bergantung pada perilaku
  halaman web di WebView dan dapat berbeda dari aplikasi resmi.
- Sesi login masih dapat kedaluwarsa mengikuti kebijakan Muse/Meta.

---

## Disclaimer

Muse Deck adalah proyek penggemar (fan project) untuk penggunaan pribadi dan
tidak berafiliasi dengan Meta maupun pemilik hak One Piece. Nama Muse adalah
merek dagang Meta; One Piece dan seluruh nama karakter adalah milik Eiichiro
Oda/Shueisha/Toei Animation. Medali Jolly Roger di aplikasi adalah gambar
stilasi yang digambar sendiri, bukan karya resmi.
