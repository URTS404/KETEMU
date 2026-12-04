# Rencana Perbaikan Lanjutan — KETEMU

Dokumen ini adalah titik lanjut untuk sesi berikutnya. Ditulis 4 Desember 2026
setelah sesi panjang yang sudah beberapa kali dipadatkan (context compaction),
supaya pekerjaan tidak bergantung pada ingatan percakapan.

## Kondisi terakhir yang terverifikasi

- Commit terakhir: dokumen ini (tugas 1–3 selesai; kode terakhir `c84d644`).
  Migrasi `db/0038_notifikasi_moderasi.sql` **sudah dijalankan** user di Supabase
  dan teruji end-to-end (lihat tugas 3).
- `./gradlew testDebugUnitTest` → **165 test lulus** (30 kelas, 0 gagal);
  `assembleDebug` sukses.
- Emulator `emulator-5554` memakai APK `c84d644` (`dist/KETEMU-c84d644.apk`),
  login Indra, cache dibersihkan (`pm clear`) sehingga data uji tidak tersisa.
- Supabase setelah uji: `reports` 2 baris (keduanya arsip milik Ester),
  `profiles` 5, `claims` 0, `notifications` 4 (semua milik Ester), `matches` 0.
- Akun uji: `ester.lumba@umn.ac.id` (ADMIN), `indra.rizky@student.umn.ac.id`,
  `joko.anwar@student.umn.ac.id`, satpam kode `tvq7n4rq5z` — sandi `Ketemu#2026`.
- Folder `dist/` hanya berisi satu APK per commit (nama = short hash).

## Aturan kerja yang disepakati

- **Satu item → satu commit**; build + unit test sebelum commit.
- **Uji di emulator** sebelum menyatakan selesai (user: "jangan berhalusinasi").
- Kerja **berurutan**, bukan worker paralel (6 worker paralel pernah merusak build).
- Jangan menambah fitur rekaan desain Gemini tanpa persetujuan.
- Tidak boleh ada data dummy/otomatis di aplikasi produksi (fixture hanya di `src/test`).

## Daftar tugas (urut cepat → berat)

### 1. Lonceng notifikasi tidak konsisten di Beranda, Aktivitas, Pesan (#6) — SELESAI

**Gejala**: posisi, ukuran, dan bentuk tombol lonceng berbeda antar tab.
**Dugaan**: tiap layar menyusun header sendiri; lembar `BerandaHero.kt` punya
`NotificationBell` sendiri, layar lain memakai komponen berbeda.
**Langkah**: cari semua komponen lonceng (`grep -rn "bell\|Lonceng\|Notifications" ui/feature`),
jadikan satu komponen bersama di `ui/components/`, pakai di tiga layar.
**Verifikasi**: buka ketiga tab di emulator, potret, bandingkan.

**Hasil (16e3c96)**: `ui/components/LoncengNotifikasi.kt` kini satu-satunya
lonceng (kotak teal 42dp, badge oranye, sasaran sentuh 48dp). `BerandaHeader`
memakainya; `NotificationButton` mati di `HomeScreen` dihapus; `TopAppBar`
Aktivitas/Pesan diberi 12dp ekstra agar tepi kanan sama (16dp). Terukur di
emulator: bbox lonceng 126×126 px identik di tiga tab (x 1161–1286), badge "1"
tampil sama saat notifikasi di-set belum dibaca, dan ketuk lonceng dari Pesan
tetap membuka layar Notifikasi.

**Susulan (`71d5584`)**: lonceng Beranda ternyata 4dp lebih turun daripada dua
tab lain (header hero lebih pendek dari TopAppBar). Digeser `offset(y = -4.dp)`;
bbox ketiga tab kini identik juga secara vertikal (x 1161–1286, y 192–317 px).

### 2. Detail notifikasi & aktivitas kosong (#2, #7) — SELESAI

**Gejala**: menekan item notifikasi/aktivitas membuka layar detail tanpa isi.
**Dugaan**: ID laporan tidak diteruskan (`reportId` null) atau layar detail
memakai `getReport(id)` yang mengembalikan null lalu menampilkan state kosong.
**Langkah**: telusuri `NotificationsScreen` → route `REPORT_DETAIL` dan
`MyReportsScreen` → detail; pastikan `reportId` ikut; bila laporan tidak ada,
tampilkan pesan "Laporan sudah dihapus" alih-alih halaman kosong.
**Verifikasi**: ketuk satu notifikasi lama, harus tampil judul/lokasi/status.

**Hasil (467e133)**: akar masalahnya bukan `reportId` (ID selalu diteruskan),
melainkan `ReportDetailViewModel` hanya membaca `observeReports()` yang
menyaring laporan **berarsip**. `observeMyReports()` (Aktivitas) tidak
menyaringnya, jadi baris berarsip membuka detail kosong; notifikasi lama yang
menunjuk laporan terhapus/berarsip juga kosong. Perbaikan: uiState menggabungkan
`observeReports()` + `observeArchivedReports()`, lalu `getReport()` (yang punya
`tarikSatu` ke server) hanya bila tak ada di cache. Keadaan kosong kini
"Laporan tidak ditemukan" + tombol Kembali; detail berarsip diberi catatan
"diarsipkan petugas". Teruji di emulator dengan laporan uji (dibuat via REST
sebagai Indra, diarsipkan sebagai Ester, lalu dihapus lagi): laporan berarsip
tetap terbuka lengkap dari Aktivitas, notifikasi "kursi" menampilkan pesan
tidak ditemukan, tombol Kembali berfungsi.

### 3. Notifikasi laporan belum disetujui bocor ke semua pengguna (#1) — SELESAI & TERUJI

**Gejala**: notifikasi muncul untuk semua user walau laporan masih `DILAPORKAN`.
**Dugaan**: trigger SQL (kemungkinan `db/0018_auto_match.sql` atau trigger
`notifications` pada insert `reports`) mengirim notifikasi saat insert.
**Langkah**: baca `db/*.sql` yang menyentuh `notifications`; ubah trigger agar
hanya mengirim setelah status berubah dari `DILAPORKAN` (moderasi disetujui).
Butuh migrasi baru `db/0038_notifikasi_moderasi.sql` (user menjalankan di Supabase).
**Verifikasi**: buat laporan baru → tidak ada notifikasi ke akun lain; setelah
admin menyetujui → notifikasi muncul.

**Hasil**: `db/0038_notifikasi_moderasi.sql` sudah ditulis dan **dijalankan user**
di Supabase. Isinya:
1. `notify_found_report()` (insert) hanya mengirim konfirmasi ke pengunggah —
   siaran `NEW_FOUND_ITEM` ke semua orang dihapus dari trigger insert.
2. Trigger baru `reports_notify_published` pada `update of status`: saat status
   keluar dari `DILAPORKAN` (alur `confirmHandover` → `DISERAHKAN_KE_POS`),
   barulah siaran `NEW_FOUND_ITEM` dibuat, plus `POSSIBLE_MATCH` untuk pemilik
   laporan hilang yang pasangannya sudah tercatat di `matches`. Pakai `not
   exists` agar tidak dobel bila status sempat dimundurkan.
3. `match_opposite_reports()` tetap mencatat `matches` saat insert (pasangan
   tidak hilang selama moderasi) tetapi menahan notifikasi: `POSSIBLE_MATCH`
   tidak dikirim untuk laporan temuan `DILAPORKAN`, dan kandidat temuan yang
   belum disetujui tidak diberi tahu.
4. Pembersihan: siaran lama `NEW_FOUND_ITEM`/`POSSIBLE_MATCH` yang menunjuk
   laporan temuan yang masih `DILAPORKAN`/diarsipkan/dihapus dihapus dari
   `notifications`. Terbukti: siaran "kursi" yang dulu ada di kotak masuk Indra
   hilang setelah migrasi.

**Uji 3 akun di emulator (Indra = A, Joko = B, Ester = ADMIN)** — laporan uji
"payung biru uji 0038" (Aksesoris, perpustakaan), dibuat lewat formulir app:
| Tahap | Indra (A) | Joko (B) | Catatan |
|---|---|---|---|
| B buat laporan LOST "payung biru" | – | 0 notif | insert LOST tidak menyiarkan |
| A unggah FOUND lewat app | 1 konfirmasi `FOUND_REPORT_CREATED` | **0 notif** → tidak bocor | `matches` sudah tercatat (LOST↔FOUND) |
| Ester verifikasi di panel admin → Pos Basement | + `REPORT_STATUS_CHANGED` | `NEW_FOUND_ITEM` + `POSSIBLE_MATCH` | barulah siaran terkirim |
| B buka lonceng → ketuk notifikasi | – | detail laporan tampil lengkap (foto, "Diserahkan ke Pos", timeline) | badge "2" |
Data uji dihapus setelahnya (laporan lewat pemilik via REST, cache app dibersihkan
`pm clear`); DB kembali 2 laporan arsip + 4 notifikasi milik Ester.

### 4. Halaman Pengembalian (statistik) (#5)

**Gejala**: KPI "Tingkat pengembalian" membuka Moderasi; tidak ada halaman.
**Isi yang diminta user**: total barang hilang, fakultas yang paling sering
kehilangan, pos tempat barang sering dititipkan, plus ringkasan tingkat
pengembalian.
**Catatan data**: `Report` belum menyimpan fakultas pemilik. Pilihan:
(a) join `profiles.fakultas` lewat `ownerId` saat membangun ringkasan, atau
(b) kirim `ownerFakultas` saat membuat laporan. Opsi (a) tidak mengubah skema.
**Langkah**: `AdminPengembalianViewModel` menghitung agregat dari
`observeReports()` + peta profil; layar berisi kartu angka + daftar peringkat.
**Verifikasi**: dengan data uji 2 laporan, angka harus cocok manual.

### 5. Kategori barang bisa diedit admin (#8)

**Gejala**: daftar kategori tetap (`enum ReportCategory`), admin tidak bisa ubah.
**Rencana**: pindahkan kategori ke `master_opsi` (KATEGORI baru) seperti
FAKULTAS/UNIT_KERJA/POS_SATPAM, lalu `Report.category` menjadi `String`/kode.
Ini perubahan menyentuh model, Room, dan Supabase → **butuh persetujuan user**
karena berisiko pada data lama.

### 6. Pengumuman tidak muncul + butuh waktu tayang (#3)

**Gejala**: pengumuman yang dibuat admin tidak tampil di layar mana pun.
**Kebutuhan baru**: kolom `publish_at` — pengumuman otomatis muncul pada waktu
yang ditentukan.
**Langkah**: migrasi `db/0039_pengumuman_jadwal.sql` (`publish_at timestamptz`),
filter `publish_at <= now()` pada query, layar pembaca pengumuman di Beranda
(kartu banner) + halaman daftar. **Perlu desain** untuk kartu pengumuman.

## Cara memulai sesi baru

1. `git log --oneline -5` — pastikan di `c84d644` atau setelahnya.
2. Buka `docs/rencana-perbaikan-lanjutan.md` ini.
3. Tugas 1–3 selesai dan teruji. Lanjut tugas 4 (halaman Pengembalian /
   statistik tingkat pengembalian).
