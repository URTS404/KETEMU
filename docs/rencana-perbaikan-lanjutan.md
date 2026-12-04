# Rencana Perbaikan Lanjutan — KETEMU

Dokumen ini adalah titik lanjut untuk sesi berikutnya. Ditulis 4 Desember 2026
setelah sesi panjang yang sudah beberapa kali dipadatkan (context compaction),
supaya pekerjaan tidak bergantung pada ingatan percakapan.

## Kondisi terakhir yang terverifikasi

- Commit terakhir: `16e3c96` (lonceng seragam; tugas 1 selesai).
- `./gradlew testDebugUnitTest` → **163 test lulus** (30 kelas, 0 gagal);
  `assembleDebug` sukses.
- Emulator `emulator-5554` memakai APK build `16e3c96`.
- Supabase: `reports` berisi 2 baris (uji), `profiles` 4, `claims` 0.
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

### 2. Detail notifikasi & aktivitas kosong (#2, #7)

**Gejala**: menekan item notifikasi/aktivitas membuka layar detail tanpa isi.
**Dugaan**: ID laporan tidak diteruskan (`reportId` null) atau layar detail
memakai `getReport(id)` yang mengembalikan null lalu menampilkan state kosong.
**Langkah**: telusuri `NotificationsScreen` → route `REPORT_DETAIL` dan
`MyReportsScreen` → detail; pastikan `reportId` ikut; bila laporan tidak ada,
tampilkan pesan "Laporan sudah dihapus" alih-alih halaman kosong.
**Verifikasi**: ketuk satu notifikasi lama, harus tampil judul/lokasi/status.

### 3. Notifikasi laporan belum disetujui bocor ke semua pengguna (#1)

**Gejala**: notifikasi muncul untuk semua user walau laporan masih `DILAPORKAN`.
**Dugaan**: trigger SQL (kemungkinan `db/0018_auto_match.sql` atau trigger
`notifications` pada insert `reports`) mengirim notifikasi saat insert.
**Langkah**: baca `db/*.sql` yang menyentuh `notifications`; ubah trigger agar
hanya mengirim setelah status berubah dari `DILAPORKAN` (moderasi disetujui).
Butuh migrasi baru `db/0038_notifikasi_moderasi.sql` (user menjalankan di Supabase).
**Verifikasi**: buat laporan baru → tidak ada notifikasi ke akun lain; setelah
admin menyetujui → notifikasi muncul.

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

1. `git log --oneline -5` — pastikan di `cbb69b8` atau setelahnya.
2. Buka `docs/rencana-perbaikan-lanjutan.md` ini.
3. Mulai dari tugas nomor 1; jangan lompat ke tugas bermigrasi DB sebelum
   tugas 1–3 selesai dan teruji di emulator.
