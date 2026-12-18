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
Pengerjaan proyek memakai metodologi **Agile (Iterative Development)** dengan pembagian tugas berbasis peran: manajemen produk & Scrum, desain UX/UI, rekayasa perangkat lunak (mobile & backend), QA & otomasi. Kontrol versi memakai **Git dan GitHub**.

- Setiap anggota menangani modul berkas masing-masing berdasarkan fitur agar tidak saling menimpa; hasilnya diintegrasikan bertahap ke satu basis kode.
- Komponen UI dibuat sebagai *reusable composable* (tombol, kartu laporan, dock navigasi, dialog, field form) mengikuti satu *design system*, sehingga tampilan konsisten di semua layar.
- Setiap fitur ditinjau silang anggota lain sebelum digabungkan: konsistensi tampilan, kelengkapan state (memuat/kosong/galat/offline), dan kerapian kode.
- Sebelum build APK final, alur utama diuji ulang di empat emulator dengan peran berbeda (Admin, Satpam, dua Mahasiswa) ditambah 244 unit test (`./gradlew testDebugUnitTest`).
- Keputusan teknis serta pembagian tugas dicatat sebagai bahan presentasi dan penilaian.

## D. Specific Task/Contribution of Each Individual Member

### 1. Brilliant Hafizd Hermawan (Product Manager, Scrum Master, Frontend Developer, DevOps Engineer, Solution / Software Architect, Technical Writer)
- **Product Manager** — Merumuskan ide dan *value proposition* Ketemu sebagai pusat layanan *lost & found* kampus dalam satu ekosistem terpusat; menetapkan prioritas fitur dan ruang lingkup mengacu proposal serta rubrik penilaian; menyiapkan skenario demo.
- **Scrum Master** — Menjalankan ritme kerja Agile iteratif: memecah backlog per fitur, memimpin sinkronisasi rutin dan review silang, mencatat hambatan, serta menjaga *definition of done* (konsistensi tampilan, kelengkapan state, kerapian kode) sebelum rilis.
- **Solution / Software Architect** — Merancang arsitektur solusi *end-to-end*: lapisan MVVM (`ui / domain / data / core`), alur offline-first Room + *outbox* ke Supabase (Auth, Postgres, Storage, Realtime), serta aturan domain: empat tahap status barang (Dilaporkan → Diserahkan ke Pos → Siap Diambil → Selesai Diklaim), aturan visibilitas laporan (temuan tampil setelah diverifikasi petugas, detail privat hanya pemilik/petugas), dan alur klaim → kode pengambilan → serah terima untuk tiap peran.
- **Frontend Developer** — Mengimplementasikan tampilan di Jetpack Compose: alur layar Beranda (pencarian, filter Hilang/Ditemukan, kartu laporan) dan layar autentikasi, komponen form/daftar/dialog, serta state tiap layar (memuat, kosong, galat, offline) melalui ViewModel dan StateFlow.
- **DevOps Engineer** — Menangani build dan rilis: konfigurasi Gradle, pembuatan APK debug, pemasangan ke empat emulator per peran, pengelolaan konfigurasi rahasia (`local.properties` di luar repositori), operasi Supabase (menjalankan migrasi SQL, bucket Storage, jadwal `pg_cron`), serta pemeliharaan repositori GitHub (branch, commit, tag, rilis).
- **Technical Writer** — Menyusun README (deskripsi aplikasi, daftar fitur, cara menjalankan, konfigurasi server), dokumentasi teknis pendukung, dan naskah/label untuk video demo.

### 2. Kevin Ivan Setiadi Phang (UI Designer, UX Designer, UX Researcher, Product Designer, Graphic / Brand Designer)
- **UX Researcher** — Menggali kebutuhan pengguna kampus (mahasiswa, dosen, Satpam, Admin) seputar barang hilang/temuan; hasilnya menjadi dasar pemilihan fitur: lapor dengan foto, pos titipan, klaim berkode, chat penemu–pemilik.
- **UX Designer** — Merancang alur pengguna dan navigasi antar layar (*user flow*, *wireframe*, prototipe): daftar/masuk → Beranda → Detail Laporan → Klaim → Serah Terima → Pesan, serta alur khusus peran (petugas memverifikasi, mengarsip, menyerahkan barang).
- **UI Designer** — Merancang tampilan setiap layar: layout, hierarki tipografi, ikon, chip filter, kartu laporan, dialog, dan mode terang/gelap; menetapkan komponen bersama (`BottomDock`, `FotoZoomDialog`, `LayarAdaptif`, `PhotoPickerField`) agar konsisten di seluruh aplikasi.
- **Product Designer** — Menyatukan hasil riset, alur, dan tampilan menjadi pengalaman utuh; meninjau hasil build di emulator lalu mengusulkan perbaikan (zoom foto barang, arsip dengan alasan, navbar adaptif tablet, penyederhanaan form laporan).
- **Graphic / Brand Designer** — Membuat identitas visual Ketemu: logo, ikon peluncur, splash screen, palet warna teal–emas termasuk remodel warna terang/gelap, ikon fitur (menu admin, pengumuman), dan aset presentasi/dokumen HKI.

### 3. Indra Rizky Raharja (Engineering Manager / Tech Lead, Software Engineer, Mobile Developer, Backend Developer, Database Administrator)
- **Engineering Manager / Tech Lead** — Memimpin keputusan teknis, menetapkan standar kode dan gaya arsitektur MVVM, meninjau pekerjaan anggota, serta menjaga kualitas build dan 244 unit test hijau.
- **Software Engineer** — Membangun fitur inti: model domain, kontrak repository, dan logika ViewModel/StateFlow — termasuk klaim & verifikasi, arsip beralasan, perjalanan barang, pengumuman terjadwal, kode Satpam, serta pencocokan awal laporan.
- **Mobile Developer** — Mengembangkan aplikasi Android (Kotlin + Jetpack Compose): navigation graph multi-peran, state layar, fitur native (kamera CameraX, GPS + peta OpenStreetMap, notifikasi sistem, pencarian barang dengan foto), dan dukungan offline-first (Room, WorkManager, antrean sinkron).
- **Backend Developer** — Mengembangkan backend Supabase: skema dan migrasi SQL (tabel, enum, RLS, policy), trigger dan fungsi RPC (klaim, serah terima, auto-match, pengingat pengambilan), bucket Storage (foto laporan, chat, bukti klaim/resolusi), Realtime, dan pengaturan Auth.
- **Database Administrator** — Memelihara PostgreSQL: merancang indeks dan constraint, menjaga integritas data melalui trigger/guard kolom, mengelola seed data demo, serta memantau kinerja fungsi RPC.

### 4. Awang Raditya Pratama (QA Engineer / Software Tester (Manual), QA Automation Engineer / SDET)
- **QA Engineer / Software Tester (Manual)** — Menyusun skenario uji dan menjalankan pengujian fungsional setiap layar/alur di empat emulator per peran (Admin, Satpam, dua Mahasiswa): lapor barang, moderasi, klaim, serah terima, chat, arsip, serta kondisi offline/sinkronisasi; mencatat dan memverifikasi perbaikan defect (layout, state tidak ter-update, validasi form).
- **QA Automation Engineer / SDET** — Menulis dan memelihara pengujian otomatis: 244 unit test JUnit untuk ViewModel dan aturan domain (klaim, arsip beralasan, perjalanan barang, jadwal pengumuman, kode Satpam, dsb), *fake repository* untuk pengujian ganda, serta verifikasi build APK sebelum penyerahan.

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
3. Skrip SQL Supabase (`0001_schema.sql` sampai `0061_alasan_arsip.sql`) **tidak disertakan di repositori** — berkasnya ada pada arsip pengumpulan. Jalankan berurutan di SQL Editor Supabase untuk menyiapkan tabel, enum, Row Level Security, trigger, fungsi RPC, bucket Storage, dan jadwal pengingat (`pg_cron`).

Tanpa `SUPABASE_URL` dan kunci publik, aplikasi tetap terpasang tetapi layar login menampilkan pesan koneksi server belum disiapkan dan tidak ada data contoh yang diambil dari server. Kunci `service_role`/secret tidak boleh dimasukkan ke aplikasi maupun repositori.
