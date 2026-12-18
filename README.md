# Ketemu - Mobile Application Project (UAS)
**Mata Kuliah:** IF570L Lab Mobile Application Programming
**Universitas Multimedia Nusantara**

## A. Brief Description of the App
Ketemu adalah aplikasi Android bertema *lost & found* untuk lingkungan kampus Universitas Multimedia Nusantara (*closed ecosystem*). Aplikasi membantu mahasiswa, dosen, dan petugas kampus melaporkan barang hilang atau temuan, menelusuri perjalanan barang dari laporan sampai serah terima, serta mengklaim barangnya dengan bukti yang tercatat. Data disimpan di Supabase (PostgreSQL + Auth + Storage + Realtime) dan dicerminkan ke basis data lokal Room agar aplikasi tetap dapat dipakai saat offline.

Fitur utama meliputi:
- **Autentikasi multi-peran:** Login/daftar memakai email kampus (fakultas wajib untuk mahasiswa/dosen), pendaftaran Satpam memakai kode pendaftaran dari Admin, akun yang diblokir admin tidak dapat masuk, sesi tersimpan.
- **Lapor barang hilang/temuan:** foto dari kamera (CameraX) atau galeri dengan kompresi otomatis, kategori, lokasi (pilihan master + titik koordinat dari peta OpenStreetMap), dan pos titipan barang.
- **Beranda & penelusuran:** daftar laporan dengan pencarian judul, filter Hilang/Ditemukan/kategori/pos, penanda laporan sendiri, serta *auto-match* laporan hilang–temuan yang judulnya mirip (trigger database).
- **Detail laporan:** perjalanan barang (*Dilaporkan → Diserahkan ke Pos → Siap Diambil → Selesai Diklaim*), zoom foto, chat penemu–pemilik (teks/gambar, Realtime, antrean offline), hapus laporan milik sendiri.
- **Klaim barang:** pengajuan klaim dengan jawaban verifikasi, keputusan petugas, kode pengambilan 6 karakter otomatis, serah terima (cocokkan kode / periksa KTM), dan pengajuan "barang sudah ketemu" lengkap dengan foto bukti.
- **Panel petugas (SATPAM & ADMIN):** moderasi laporan, verifikasi klaim, resolusi, arsip beralasan + pemulihan, master data (kategori, lokasi, fakultas, unit kerja, pos), manajemen pengguna, kode Satpam, pengumuman, dan log audit.
- **Notifikasi:** kotak masuk terpadu (notifikasi + pengumuman), pop-up pengumuman bertanggal tayang, kartu notifikasi Android beserta kanal chat, sinkronisasi latar via WorkManager, dan pengingat pengambilan terjadwal (`pg_cron`).
- **Offline-first:** layar membaca cache SQLite (Room); aksi tulis masuk antrean *outbox* lalu dikirim otomatis saat jaringan tersedia.
- **Tema:** Material 3 kustom dengan mode terang dan gelap (palet teal–emas).

## B. Full Names of All Group Members
1. **Brilliant Hafizd Hermawan - 00000130613**
2. **Kevin Ivan Setiadi Phang - 00000131636**
3. **Indra Rizky Raharja - 00000133155**
4. **Awang Raditya Pratama - 00000133275**

## C. Explanation of How Tasks Were Divided & Working System
Pengerjaan proyek memakai metodologi **Agile (Iterative Development)** dengan pembagian tugas berbasis alur kerja (workstream): desain produk & alur, rekayasa perangkat lunak & UI, QA/debugging, serta koordinasi & review. Kontrol versi memakai **Git dan GitHub**.

- Setiap anggota menangani modul berkas masing-masing berdasarkan fitur agar tidak saling menimpa; hasilnya diintegrasikan bertahap ke satu basis kode.
- Komponen UI dibuat sebagai *reusable composable* (tombol, kartu laporan, dock navigasi, dialog, field form) mengikuti satu *design system*, sehingga tampilan konsisten di semua layar.
- Setiap fitur ditinjau silang anggota lain sebelum digabungkan: konsistensi tampilan, kelengkapan state (memuat/kosong/galat/offline), dan kerapian kode.
- Sebelum build APK final, alur utama diuji ulang di empat emulator dengan peran berbeda (Admin, Satpam, dua Mahasiswa) ditambah 244 unit test (`./gradlew testDebugUnitTest`).
- Keputusan teknis serta pembagian tugas dicatat sebagai bahan presentasi dan penilaian.

## D. Specific Task/Contribution of Each Individual Member

### 1. Brilliant Hafizd Hermawan (Product & Flow Design)
- Merumuskan ide dan *value proposition* Ketemu sebagai pusat layanan *lost & found* kampus dalam satu ekosistem terpusat.
- Menyusun alur pengguna *end-to-end*: daftar/masuk → lapor barang → moderasi petugas → perjalanan barang → klaim → serah terima.
- Menetapkan empat tahap status barang (Dilaporkan, Diserahkan ke Pos, Siap Diambil, Selesai Diklaim) beserta aturan visibilitas laporan (temuan tampil setelah diverifikasi petugas, detail pribadi pemilik hanya untuk pemilik/petugas).
- Menetapkan prioritas fitur dan ruang lingkup pekerjaan mengacu proposal serta rubrik penilaian; menyiapkan skenario demo.

### 2. Kevin Ivan Setiadi Phang (Lead Engineer & UI Designer)
- Membangun arsitektur MVVM berlapis (`ui / domain / data / core`), navigation graph multi-peran, serta perakitan dependensi (`AppContainer`, `ViewModelFactories`).
- Merancang design system dan Custom Material 3 theme (palet teal–emas, mode terang/gelap, tipografi, shape) beserta logo, ikon peluncur, dan splash screen.
- Membangun layar Beranda, Detail Laporan, Buat Laporan, Pesan/Percakapan, Profil, dan layar autentikasi; juga komponen bersama seperti `BottomDock`, `FotoZoomDialog`, `LayarAdaptif`, dan `PhotoPickerField`.
- Mengimplementasikan fitur native: kamera (CameraX), lokasi GPS + peta OpenStreetMap, notifikasi sistem, dan pencarian barang dengan foto.
- Menyiapkan backend Supabase: skema dan migrasi SQL `db/0001`–`0061` (tabel, enum, RLS, trigger, fungsi RPC, bucket Storage, jadwal `pg_cron`) serta integrasi Auth, Postgres, Storage, dan Realtime.

### 3. Indra Rizky Raharja (Quality Assurance & Debugging)
- Melakukan pengujian fungsional pada setiap layar dan alur navigasi, termasuk pengiriman argumen `reportId` dari daftar ke detail serta state yang bergantung pada data server.
- Menelusuri dan memperbaiki defect pada layout, state yang tidak ter-update, validasi form, serta kasus tepi saat offline/sinkronisasi.
- Menyusun dan memutakhirkan unit test ViewModel/domain (klaim, arsip beralasan, perjalanan barang, jadwal pengumuman, kode Satpam, dll) hingga 244 test hijau.
- Memverifikasi build APK dan memasangnya di empat emulator per peran sebelum penyerahan.

### 4. Awang Raditya Pratama (Project Coordinator & Reviewer)
- Mengelola jadwal kerja, memantau progres, dan memastikan hasil kerja selaras dengan proposal serta rubrik penilaian.
- Melakukan review silang terhadap pekerjaan anggota: konsistensi tampilan, kelengkapan fitur, dan kerapian struktur kode.
- Mengoordinasikan kelengkapan deliverables (source code, APK, README, video demo, dan dokumen HKI).

## E. Demo Video
Demo video dapat diakses melalui tautan Google Drive berikut:
🔗 **https://drive.google.com/drive/folders/1BP7CzenI_dhrEroAjbEsLtUyX5RVTKtC?usp=sharing**

## F. How to Run
1. Unduh/ekstrak folder proyek (atau `git clone https://github.com/URTS404/KETEMU.git`).
2. Untuk mencoba langsung di HP Android, pasang berkas APK dari folder pengumpulan (APK tidak di-commit ke repositori), lalu aktifkan izin "Install unknown apps" bila diminta.
3. Untuk melihat source code-nya, buka **Android Studio**, pilih `File` → `Open`, lalu arahkan ke folder proyek. Biarkan Gradle Sync selesai, lalu jalankan dari emulator/perangkat (minSdk 26). Dari terminal: `./gradlew assembleDebug`.
4. Akun demo yang terdaftar di server demo:
   - **Admin:** `ester.lumba@umn.ac.id`
   - **Mahasiswa:** `mahasiswa1@student.umn.ac.id`, `mahasiswa2@student.umn.ac.id`
   - **Satpam:** `d3f747pjvw@satpam.umn.ac.id`

   Sandi akun demo disertakan pada berkas pengumpulan (tidak ditulis di repositori publik). Akun baru juga dapat dibuat dari layar **Daftar**: mahasiswa/dosen memakai email kampus, sedangkan akun Satpam memerlukan kode pendaftaran yang dibuat Admin di Panel → Kunci & Kode.

## G. Konfigurasi Server (wajib untuk build dari source)

Aplikasi berbicara langsung ke Supabase, jadi build dari source membutuhkan kredensial lokal:

1. Buat `local.properties` di root proyek (file ini **tidak** ikut GitHub).
2. Isi baris berikut dengan nilai proyek Anda (Supabase → Project Settings → API):

   ```
   sdk.dir=<path SDK Android Anda>
   SUPABASE_URL=https://<project-ref>.supabase.co
   SUPABASE_PUBLISHABLE_KEY=<publishable key>
   ```

   (kunci `SUPABASE_ANON_KEY` juga diterima sebagai nama alternatif pada konfigurasi build).
3. Jalankan skrip SQL di folder `db/` secara berurutan di SQL Editor Supabase: `0001_schema.sql` sampai `0061_alasan_arsip.sql`. Skrip tersebut menyiapkan tabel, enum, Row Level Security, trigger, fungsi RPC, bucket Storage, dan jadwal pengingat (`pg_cron`). Daftar lengkap per berkas ada di `db/README.md`.

Tanpa `SUPABASE_URL` dan kunci publik, aplikasi tetap terpasang tetapi layar login menampilkan pesan koneksi server belum disiapkan dan tidak ada data contoh yang diambil dari server. Kunci `service_role`/secret tidak boleh dimasukkan ke aplikasi maupun repositori.
