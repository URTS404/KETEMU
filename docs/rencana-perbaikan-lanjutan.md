# Rencana Perbaikan Lanjutan — KETEMU

Dokumen ini adalah titik lanjut untuk sesi berikutnya. Ditulis 4 Desember 2026
setelah sesi panjang yang sudah beberapa kali dipadatkan (context compaction),
supaya pekerjaan tidak bergantung pada ingatan percakapan.

## Kondisi terakhir yang terverifikasi

- Commit terakhir: fakultas wajib (7f9b1a2) + dokumen ini.
- `./gradlew testDebugUnitTest` → **201 test lulus** (39 kelas, 0 gagal);
  `assembleDebug` sukses.
- Dua emulator (RAM 2 GB masing-masing): `emulator-5554` = Indra (mahasiswa),
  `emulator-5556` = Ester (admin), keduanya APK build `7f9b1a2`.
- Migrasi yang SUDAH dijalankan: 0040, 0041, 0042 (ulang setelah fix trigger),
  0043. **0044 belum** (diminta ke user).
- `db/0039_kategori_barang.sql` **sudah dijalankan user** (kolom urutan/aktif
  ada; user menambah kategori "Alat Tulis" saat menguji).
- **Migrasi `db/0040_pengumuman_jadwal.sql` belum dijalankan user.** Tanpa itu
  pengumuman terjadwal tidak bisa dikirim (kolom publish_at belum ada).
- Supabase setelah uji: `categories` 4 baris bawaan, `reports` 2 baris (arsip
  Ester), `claims` 0, `matches` 0.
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

### 4. Halaman Pengembalian (statistik) (#5) — SELESAI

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

**Hasil (a9c4faf)**: paket v1 yang disetujui user dibangun tanpa perubahan
database:
- `ui/feature/admin/AdminPengembalianViewModel.kt` — agregat dari laporan
  aktif+arsip, seluruh klaim, dan profil; fungsi murni `hitungStatistik(...)`
  dapat diuji tanpa coroutine.
- Definisi metrik: **tingkat pemulihan** = laporan hilang `SELESAI_DIKLAIM` ÷
  seluruh laporan hilang; **tingkat penyaluran** = temuan `SELESAI_DIKLAIM` ÷
  temuan terverifikasi; **median** (bukan rata-rata) waktu kembali dari
  `claims.handed_over_at` − `reports.created_at`.
- Layar: filter 30 hari/90 hari/Semua, ekspor CSV via FileProvider
  (`cache/exports/statistik-ketemu.csv`), 6 kartu angka, baris keadaan saat ini
  (di pos / menunggu verifikasi / >7 hari / klaim menunggu), tren batang 6 bulan,
  corong 4 tahap temuan, peringkat fakultas/kategori/lokasi Top 5, dan daftar
  "Perlu tindak lanjut" yang bisa diketuk ke detail laporan.
- Fakultas diambil dari `profiles.fakultas` lewat `ownerId` (opsi a). Laporan
  dari akun tanpa fakultas dilaporkan terpisah di bawah peringkat agar angka
  tidak menyesatkan pembaca.
- Dasbor memakai definisi tingkat pengembalian yang sama; kartu KPI kini
  membuka halaman ini (dulu Moderasi). Menu dasbor + lembar menu juga ditambah.
- Uji: 8 test baru (pemulihan/penyaluran, median genap, median kosong, corong,
  filter periode, tindak lanjut tanpa dobel, fakultas, CSV) → total 173 lulus.
- Teruji di emulator sebagai ADMIN: KPI membuka halaman, chip periode berganti,
  CSV benar dan lembar berbagi terbuka.
- **Catatan desain**: user merasa tampilan v1 belum cocok dan akan meminta
  redesign (Gemini). Struktur data/metrik tetap; kalau desain baru datang,
  cukup ganti `AdminPengembalianScreen.kt` tanpa menyentuh ViewModel/uji.

**Tidak ada migrasi DB pada tugas ini.** Ide lanjutan yang butuh data baru
(dicatat agar tidak hilang): `reports.resolved_at` untuk laporan hilang yang
tuntas tanpa klaim, lokasi terstruktur (gedung) agar statistik lokasi akurat,
`claims.reject_reason`, dan fakultas wajib saat daftar.

### 5. Kategori barang bisa diedit admin (#8) — SELESAI (migrasi belum dijalankan)

**Gejala**: daftar kategori tetap (`enum ReportCategory`), admin tidak bisa ubah.
**Rencana**: pindahkan kategori ke `master_opsi` (KATEGORI baru) seperti
FAKULTAS/UNIT_KERJA/POS_SATPAM, lalu `Report.category` menjadi `String`/kode.
Ini perubahan menyentuh model, Room, dan Supabase → **butuh persetujuan user**
karena berisiko pada data lama.

**Hasil (5266770)**: rencana di atas ternyata tidak perlu `master_opsi`; tabel
`public.categories` sudah ada sejak 0001 dan `reports.category_id` memang teks,
jadi yang dibongkar hanya lapisan aplikasi:
- `Report.category` kini `String` berisi `categories.id`; Room & Supabase tidak
  berubah skema. Nilai lama (ELEKTRONIK/DOKUMEN/AKSESORIS/LAINNYA) tetap valid,
  laporan lama tidak disentuh.
- `KategoriRepository` (+ Supabase & lokal), id dibuat dari nama (slug, diberi
  akhiran bila bentrok), dan `KategoriStore` menyimpan nama terakhir untuk
  kartu/filter (`labelKategori()` membaca StateFlow → ganti nama langsung tampil).
- Panel admin punya layar **Kategori barang** (tambah, ubah nama,
  aktif/nonaktif). Hapus sengaja tidak ada karena laporan lama menunjuk id itu.
- Formulir laporan dan chip filter Beranda memakai daftar dinamis; bila tabel
  belum terbaca (offline / migrasi belum jalan) dipakai kategori bawaan.
- `db/0039_kategori_barang.sql` (kolom `urutan`/`aktif`/`updated_at`, indeks nama
  unik, urutan seed, policy tulis admin) — **dijalankan user**: belum.
  Tanpa migrasi: tambah/ubah nama jalan; tombol aktif/nonaktif gagal dengan
  pesan "Jalankan db/0039_kategori_barang.sql dulu".
- Uji: 4 test baru (slug, bentrok nama, id kosong, cache nama) → total **177 lulus**.
- Teruji di emulator sebagai ADMIN: tambah "Kunci Mobil" dari panel → chip
  muncul di formulir → laporan tersimpan dengan `category_id=KUNCI_MOBIL`
  (dicek lewat REST) → ganti nama di server tampil di chip Beranda tanpa
  rebuild. Data uji dan kategori uji sudah dihapus; DB kembali 4 kategori,
  2 laporan arsip.

### 6. Pengumuman tidak muncul + butuh waktu tayang (#3) — SELESAI (migrasi belum dijalankan)

**Gejala**: pengumuman yang dibuat admin tidak tampil di layar mana pun.
**Kebutuhan baru**: kolom `publish_at` — pengumuman otomatis muncul pada waktu
yang ditentukan.
**Langkah**: migrasi `db/0039_pengumuman_jadwal.sql` (`publish_at timestamptz`),
filter `publish_at <= now()` pada query, layar pembaca pengumuman di Beranda
(kartu banner) + halaman daftar. **Perlu desain** untuk kartu pengumuman.

**Hasil (f7380a6)**: akar masalah ada dua — Beranda masih memakai kartu teks
tetap (dummy) dan layar Pengumuman admin **tidak punya jalan masuk** dari
dasbor, jadi pengumuman tersimpan tetapi tidak pernah dibaca.
- `Pengumuman` kini punya `publishAt`/`aktif`; `pengumumanTayang()` menyaring
  waktu tayang + sasaran PERAN/FAKULTAS (RLS tidak bisa membaca role/fakultas
  pembaca, jadi penyaringan sasaran dilakukan di klien dan diuji).
- Beranda: kartu pengumuman terbaru (judul, potongan pesan, "lihat semua") yang
  membuka halaman daftar baru `pengumuman`; tidak ada lagi teks dummy.
- Panel admin: menu Pengumuman ditambahkan ke dasbor, ada pemilih tanggal+jam
  tayang (default "sekarang"), riwayat menampilkan Tayang/Dijadwalkan.
- `db/0040_pengumuman_jadwal.sql`: kolom `publish_at` (backfill created_at),
  indeks, policy baca `(aktif and publish_at <= now()) or is_admin()` —
  **dijalankan user**: belum. Sebelum migrasi, mengirim pengumuman akan gagal
  karena kolom publish_at belum ada.
- Uji: 5 test baru (jadwal, nonaktif, peran/fakultas, akun tanpa fakultas,
  urutan & batas waktu) → total **182 lulus**.
- Teruji di emulator pada data nyata: kartu "testing1" tampil di Beranda
  (mahasiswa dan admin), halaman daftar terbuka, layar admin menampilkan
  pemilih jadwal dan riwayat bertanggal benar (bukan 1970).

**Susulan pop-up (6ad1e37, permintaan user)**: pengumuman baru muncul sebagai
**pop-up sekali** saat aplikasi dibuka, di tengah layar, dengan tombol
"Mengerti". Dapat dimatikan di **Akun → Pengaturan → Pop-up pengumuman**
(sakelar terpisah dari notifikasi luar aplikasi; banner Beranda tetap tampil).
- `core/pref/PengaturanPengumuman.kt`: sakelar per perangkat + id yang sudah
  pernah tampil **per akun** (SharedPreferences, maks 200 id) sehingga akun lain
  di HP yang sama tetap melihat pengumumannya sendiri.
- Teruji di emulator: muncul sekali lalu tidak lagi setelah dibuka ulang;
  pengumuman baru memicu pop-up baru; dengan sakelar mati pengumuman baru tetap
  masuk banner tetapi tidak memunculkan pop-up. Total **183 test lulus**.

**Redesign pop-up (f54ca7a, gambar referensi Gemini)**: dialog mengikuti
referensi — header gradien teal + ikon perisai, lencana `PENGUMUMAN`, baris
sasaran ("Untuk: Semua Pengguna" / "Satpam" / "Fakultas ..."), meta waktu
("Baru saja • Admin KETEMU"), judul besar, isi, kotak **Waktu tayang**, centang
"Jangan tampilkan lagi hari ini", dan **satu** tombol "Tutup / Mengerti"
(tombol "Lihat Lokasi Pos Alternatif" tidak dipakai).
- Waktu tayang memakai `publish_at`; bila kolom belum ada/belum dijalankan
  (`db/0040`) dipakai `created_at`, jadi tidak pernah tampil 1 Jan 1970.
- Istilah "sivitas" sengaja tidak dipakai di pop-up (label sasaran memakai
  "pengguna"/nama peran/fakultas).
- Centang **"Jangan tampilkan lagi hari ini"** = tunda sampai tengah malam
  perangkat (`tunda_sampai`): sakelar di Akun tampak mati hari itu dan menyala
  sendiri besok. Mematikan lewat Pengaturan tetap permanen (tidak ditimpa
  penundaan), dan menyalakan sakelar manual membatalkan penundaan. Tidak ada
  hitung mundur yang ditampilkan ke pengguna.
- Menutup pop-up menandai **semua** pengumuman yang sedang tampil, sehingga
  pengumuman lama tidak muncul beruntun satu per satu di pembukaan berikutnya;
  isinya tetap ada di banner dan halaman daftar.
- Diuji pada **2 emulator** (masing-masing RAM 2 GB): mahasiswa `Indra` dan
  admin `Ester`. Hasil: pop-up tampil sekali → tidak muncul saat dibuka ulang →
  muncul lagi saat simulasi hari baru → tidak muncul bila sakelar dimatikan
  manual. Total **186 test lulus**.

**Revisi sasaran (fe1730b, permintaan user)**: pilihan **peran dan fakultas
memakai dropdown**, bukan isian bebas — salah satu huruf salah membuat
pengumuman tidak pernah cocok dengan profil pengguna.
- Peran diambil dari `UserRole` (nilai `USER/DOSEN/STAFF/SATPAM/ADMIN`, label
  "Mahasiswa/Dosen/Staf/Satpam/Admin"); fakultas dari `PilihanProfil.FAKULTAS`
  — daftar yang sama dengan formulir pendaftaran (4 fakultas).
- Berganti jenis sasaran mengosongkan nilai lama ("SATPAM" tidak terbawa ke
  Fakultas). Label pop-up tidak lagi menggandakan kata "Fakultas".
- Teruji di 2 emulator: dropdown peran 5 pilihan, fakultas 4 pilihan; kirim ke
  Fakultas Teknik & Informatika tersimpan `target_nilai` persis dan pop-up
  mahasiswa FTI menampilkan "Untuk: Fakultas Teknik & Informatika".
  Total **187 test lulus**. Data uji dihapus.

`db/0040_pengumuman_jadwal.sql` **sudah dijalankan user** (5 Des 2026); baris
lama ter-backfill dan `publish_at` sekarang terisi saat admin memilih jadwal.

### 7. Tombol "Sudah ketemu" harus diverifikasi petugas (#9) — SELESAI

**Gejala**: pemilik laporan bisa menutup laporannya sendiri (policy
`reports_update` mengizinkan owner mengubah semua kolom, termasuk status),
sehingga laporan palsu / klaim berulang tidak terkendali.

**Keputusan user (4 Des 2026)**: penanda selesai tidak boleh sepihak. Pemilik
menekan "Barang sudah ketemu" → **satpam/admin wajib ACC** dan **meminta bukti
lewat chat** sebelum laporan dianggap tuntas.

**Hasil** (`63209fb`, chat `eb27da9`, migrasi `db/0041_resolusi_ketemu.sql`):
- Tabel `report_resolutions` + `reports.resolved_at`; satu pengajuan aktif per
  laporan (unique index parsial) sehingga tidak bisa di-spam.
- **Penjaga di database**: trigger `reports_guard_status` menolak perubahan
  status laporan oleh selain petugas — menutup celah PATCH langsung.
- Trigger ACC menutup laporan (`SELESAI_DIKLAIM` + `resolved_at`) dan mengirim
  notifikasi ke pemilik; trigger insert memberi tahu SATPAM/ADMIN.
- Sisi pemilik: tombol "Barang sudah ketemu" + dialog penjelasan, kartu
  "Menunggu verifikasi petugas", kartu merah berisi **alasan penolakan** +
  "Ajukan lagi".
- Sisi petugas: menu **"Verifikasi sudah ketemu"** di panel, kartu antrean
  dengan **"Chat dengan pemilik (minta bukti)"**, lalu Setujui/Tolak (alasan
  wajib saat menolak). Chat dibuka tanpa pindah tab.
- Pesan galat jelas bila migrasi belum dijalankan ("Jalankan
  db/0041_resolusi_ketemu.sql di Supabase"), bukan "coba lagi".
- Uji: 6 test aturan (`bolehAjukanResolusi`, alasan penolakan) → **193 lulus**.

**Teruji end-to-end di 2 emulator** (masing-masing 2 GB): Indra mengajukan →
antrean Ester menampilkan pengajuan → **Tolak** dengan alasan "Bukti foto kurang
jelas" → pemilik melihat alasan dan mengajukan ulang → **Setujui** → DB
`reports.status = SELESAI_DIKLAIM`, `resolved_at` terisi, notifikasi
"Pengajuan disetujui" diterima pemilik, timeline detail selesai. Data uji
tambahan dihapus.

### 8. Lokasi barang dari dropdown + usulan lokasi oleh user (#10) — SELESAI

**Keputusan user**: saat membuat laporan (temuan maupun hilang) lokasi dipilih
dari **dropdown** yang sama, bukan teks bebas. Bila lokasi belum ada, user boleh
**mengusulkan lokasi baru**; usulan itu masuk antrean dan **hanya admin** yang
boleh menambah/menyetujui (satpam tidak).

**Hasil** (`9d933eb`, ubah/hapus `fe30efc`, migrasi `db/0042_lokasi_kampus.sql`):
- Tabel `locations` (id slug, nama, gedung, aktif) + `location_suggestions`;
  seed awal dari lokasi teks lama; unique satu usulan aktif per nama.
- Formulir: `LokasiField` dropdown dari master + opsi "+ Usulkan lokasi baru…"
  (dialog nama/gedung). Nilai yang disimpan tetap **nama** lokasi supaya laporan
  lama dan statistik tetap terbaca.
- Panel admin "Lokasi barang": antrean usulan (Setujui/Tolak + alasan), daftar
  lokasi dengan **ubah** (nama/gedung) dan **hapus** (dengan penjelasan bahwa
  laporan lama tidak ikut terhapus), serta sakelar aktif dan tombol tambah.
- RLS: baca semua, tulis/hapus/putuskan hanya ADMIN.
- Uji 4 aturan usulan → total **199 test lulus**.
- **Terbukti di 2 emulator**: Indra mengusulkan "Parkiran Gedung F" (tersimpan
  MENUNGGU) → antrean Ester → Setujui → muncul di `locations`
  (`PARKIRAN_GEDUNG_F`) dan di dropdown dengan label "· Depan Gedung F" →
  laporan uji tersimpan dengan `last_seen_location = "Parkiran Gedung F"`.
  Rename "gedung c"→"Gedung C" dan hapus "gedung c 1010" juga terverifikasi.
  Data uji (laporan) dihapus; lokasi "Parkiran Gedung F" sengaja dibiarkan.

### 9. Alasan penolakan klaim terlihat user (#11) — SELESAI

**Keputusan user**: setuju tanpa masukan tambahan.
**Rencana**: kode alasan tetap + catatan bebas, dialog tolak memilih alasan, dan
detail klaim sisi user menampilkan alasan apa adanya.

**Hasil** (`285e6cc`, migrasi `db/0043_alasan_tolak_klaim.sql`):
- Kolom `claims.reject_code`; `decision_note` tetap untuk penjelasan tambahan.
- Dialog tolak di panel: dropdown alasan (bukti kurang / bukan pemilik / barang
  belum di pos / duplikat / lainnya) + catatan opsional.
- Kartu klaim pemilik: terjemahan kode + catatan apa adanya; kode lama/tak
  dikenal tetap ditampilkan.
- Bila 0043 belum dijalankan, keputusan tetap tersimpan tanpa kode (fallback).
- Uji label alasan (2 test) → total **199 test lulus**.
- **Terbukti di 2 emulator**: klaim Indra atas barang temuan ditolak Ester
  dengan kode `BUKAN_PEMILIK` (DB terverifikasi) → detail laporan Indra
  menampilkan "Ditolak — Data pemilik tidak cocok" + jawaban klaimnya.
  Data uji (laporan + klaim) dihapus lewat pemilik laporan.

### 10. Fakultas wajib saat daftar (#12) — SELESAI (kode), migrasi belum dijalankan

**Keputusan user**: ternyata belum wajib; setuju diimplementasikan.

**Hasil** (`7f9b1a2`, migrasi `db/0044_fakultas_wajib.sql`):
- Formulir Daftar sudah memblokir tombol Daftar tanpa fakultas (mahasiswa/dosen)
  dan menampilkan error; terverifikasi di emulator.
- DB: constraint `profiles_fakultas_wajib` untuk USER/DOSEN, dipasang NOT VALID
  supaya akun lama tidak memblokir migrasi — baris baru/update tetap diperiksa.
- Akun lama tanpa fakultas diminta lewat **dialog wajib "Lengkapi data akun"**
  saat login (dropdown fakultas, tidak bisa dilewati, ada opsi keluar akun),
  disimpan lewat RLS profil sendiri (`UserRepository.updateFakultas`).
- Teks "KARTU SIVITAS KETEMU" diganti "KARTU ANGGOTA KETEMU".
- Uji 2 aturan → total **201 test lulus**.
- Terbukti di emulator: fakultas Indra dikosongkan → dialog muncul → pilih
  Fakultas Teknik & Informatika → DB terisi lagi.
- **`db/0044` belum dijalankan user**; setelah dijalankan, pendaftaran baru
  tanpa fakultas akan ditolak server.

### 11. Layar sambutan: hapus tombol ke form daftar + turunkan konten — SELESAI

**Hasil** (`ec0b98d`): tombol "Kembali ke Form Daftar" dihapus beserta parameter
`onGantiAkun`; konten memakai `statusBarsPadding` + padding atas 32dp supaya
logo/judul tidak tertutup kamera depan/poni. Teruji login Indra di emulator-5554.

### 12. Ubah nomor HP & kata sandi dari layar Akun — SELESAI

**Hasil** (`f08878c`): kartu "Keamanan akun" berisi dua dialog. Nomor HP divalidasi
9–15 digit (boleh +62) dan disimpan ke `profiles.phone` lewat RLS sendiri; kata
sandi lama diverifikasi dengan login ulang sebelum `auth.updateUser`. Teruji:
nomor 081234567890 tersimpan dan tampil tanpa perlu login ulang.

### 13. Blokir akun dengan alasan + layar merah — SELESAI (kode), migrasi belum

**Hasil** (`31243e0`, migrasi `db/0045_alasan_blokir.sql`):
- Kolom `banned_reason/banned_at/banned_by`; trigger 0011 dikunci juga untuk
  kolom baru; RPC `my_account_status()` mengembalikan status milik pemanggil.
- Dialog admin mewajibkan alasan; unban menghapus alasan.
- Layar merah "Akun Kamu Diblokir" menampilkan alasan + hanya tombol Kembali.
- Sebelum 0045 dijalankan, blokir tetap menyimpan `is_banned` (fallback) dan
  login menampilkan pesan tanpa alasan. **0045 belum dijalankan user.**

### 14. Tiga status akun + verifikasi otomatis + audit chat — SELESAI (kode)

**Keputusan user**: semua akun baru auto-verifikasi; admin boleh menurunkan
status bila anomali, mengaudit lewat chat, lalu memulihkan atau memblokir.
Akun belum verifikasi dilarang membuat laporan DAN mengajukan klaim; membaca
serta chat tetap boleh.

**Hasil** (`19325d2`, migrasi `db/0046_auto_verifikasi.sql` + `db/0047_chat_audit.sql`):
- Akun baru `is_verified = true` (handle_new_user), akun lama yang belum
  terverifikasi ikut diselaraskan kecuali yang diblokir.
- Trigger server menolak laporan/klaim dari USER/DOSEN belum verifikasi;
  aplikasi menahan tombol lapor dengan dialog dan klaim dengan pesan.
- Percakapan audit: `conversations.report_id` boleh null + `jenis`, RPC
  `start_audit_conversation` (ADMIN saja), view memberi judul "Audit akun";
  tombol "Chat audit" ada di setiap kartu layar Pengguna.
- **Temuan saat uji 5 Des:** pendaftaran baru gagal 500 karena trigger daftar
  tidak menyalin fakultas sehingga melanggar constraint 0044. Perbaikan ada di
  `db/0048_perbaikan_trigger_daftar.sql` (salin phone/fakultas/pekerjaan, peran
  hanya USER/DOSEN/STAFF). **0048 belum dijalankan user.**
- Layar Akun menampilkan status terverifikasi/belum; blokir hanya tampil di
  admin dan di layar merah saat login. **0046 & 0047 belum dijalankan user.**

### 15. "Ingat saya" (email + sandi otomatis) — SELESAI

**Hasil** (`59eb268`): checkbox di formulir Masuk. Data disimpan di prefs privat
dan dienkripsi AES-GCM dengan kunci Android Keystore (bukan plaintext, bukan
cache yang bisa dibersihkan sistem). Default mati; mematikan centang menghapus
simpanan. Batasnya: perangkat yang sudah terbuka dan di-root tetap bisa membaca
autofill lokal — karena itu fitur ini opt-in.

### 16. Auto-logout setelah aplikasi ditinggal — SELESAI

**Hasil** (`c8c3b0a`, tanpa migrasi baru):
- `Pengaturan.idleLogoutMenit` (default 5, 1–60) ditambahkan ke `app_settings`
  dan bisa diubah admin di layar Pengaturan.
- `MainActivity.onStop` mencatat waktu ditinggal; saat aplikasi dibuka lagi
  (atau sesi dipulihkan setelah proses mati) sesi diputus bila melewati batas.
- Nilai batas di-cache lokal dan disegarkan dari server saat aplikasi mulai.

### Uji akhir 5 Des (setelah 0044-0048 dijalankan)

- Akun **testing1@student.umn.ac.id** (Testing Satu, mahasiswa FTI) dibuat lewat
  formulir: tersimpan `is_verified=true`, fakultas, dan nomor HP; lencana
  TERVERIFIKASI tampil. Pendaftaran sempat 500 sebelum 0048.
- Ubah nomor HP & kata sandi (Indra): ganti ke `Testing#2026` berhasil, lalu
  dikembalikan ke `Ketemu#2026`; nomor tersimpan.
- Cabut verifikasi oleh admin -> tombol Lapor Hilang menampilkan dialog
  "Akun belum diverifikasi"; verifikasi dipulihkan.
- Blokir Indra dengan alasan -> DB `is_banned=true` + alasan; login menampilkan
  layar merah "Akun Kamu Diblokir" berisi alasan; buka blokir menghapus alasan.
- Chat audit admin -> Testing Satu dan Indra terbuka sebagai "Audit akun".
- Ingat saya + auto-logout idle sudah diuji sebelumnya.
- Label banner chat audit dirapikan menjadi "Percakapan audit admin".

### Perbaikan logika 7 Des (dari teman penguji)

1. **Beranda** — laporan HILANG milik sendiri tidak lagi berlabel "Saya Melihat
   Barang Ini"; sekarang "Lihat Laporan Saya". Barang temuan orang lain memakai
   label "Ini Barang Saya". Setelah pengajuan "barang sudah ketemu" disetujui,
   detail menampilkan kartu hijau "Barang sudah ketemu" (sebelumnya hilang).
2. **Pos titipan laporan temuan** — formulir TEMUAN wajib memilih pos tempat
   barang dititipkan (`PosCatalog`); tersimpan di `reports.pos_id`. Laporan
   HILANG tidak memilih pos. Petugas (SATPAM/STAFF/ADMIN) dapat mengoreksi
   lewat tombol "Ubah pos titipan" di detail (outbox UBAH_POS).
3. **Kode satpam** — tombol "Buat 1 kode satpam" dihapus; tombol "Buat 10
   kunci baru" sekarang sekaligus membuat 1 kode satpam 10 karakter. `db/0049` memulihkan validasi kode SATPAM yang
   hilang di 0048, memperbaiki RPC `buat_kode_satpam` (error 42702 "code
   ambiguous"), dan membuat kunci staf 10 karakter.
4. **Mode gelap** — warna status "Diserahkan ke Pos" dibuat lebih terang
   (`#6FE3EF`), latar/border badge status dinaikkan kontrasnya.

Status uji 7 Des: label Beranda, pos tersimpan (`pos-gedung-b`), koreksi pos
(`pos-gedung-c`), kartu "Barang sudah ketemu" sudah terbukti di emulator.
Pendaftaran satpam belum diuji karena menunggu `db/0049` dijalankan user.


### PRIORITAS BARU 7 Des — keamanan klaim

Dosen menyoroti alur klaim masih "trust me bro". Audit lengkap, temuan server,
dan rencana fase perbaikan ada di **`docs/handoff-keamanan-klaim.md`**. Jangan
mulai fitur lain sebelum lubang INSERT `claims` ditutup dan desainnya disetujui
user.


## Cara memulai sesi baru

1. `git log --oneline -5` — pastikan di `a09d5af` atau setelahnya.
2. Buka `docs/rencana-perbaikan-lanjutan.md` ini.
3. Tugas 1–16 selesai di kode. **Migrasi yang belum dijalankan user:**
   `db/0044_fakultas_wajib.sql`, `db/0045_alasan_blokir.sql`,
   `db/0046_auto_verifikasi.sql`, `db/0047_chat_audit.sql` (urut).
4. Setelah keempatnya jalan: uji ulang login akun diblokir (alasan tampil),
   pendaftaran baru (langsung terverifikasi), dan Chat audit dari layar Pengguna.
