# Audit Rubrik UAS IF570L — KETEMU (Kelompok 5)

Berkas ini memetakan **setiap butir rubrik** `Soal_UAS_IF570_LAB_GSL2026-27.pdf` ke
keadaan project sebenarnya. Semua klaim di bawah diperiksa langsung ke kode/berkas,
bukan dikutip dari `docs/status-tugas.md`.

**Tanggal audit:** 1 Desember 2026
**Commit terakhir yang diperiksa:** `657630d`
**Bukti pengujian yang dijalankan saat audit:** `./gradlew testDebugUnitTest` →
**118 tes, 0 gagal, 0 error** (22 berkas tes).

---

## 0. Ringkasan skor perkiraan

> Catatan penting soal rubrik dosen: tabel bobot memakai **12/8/10/15/8/7**
> (jumlah 60) untuk teknis dan **20/15/5** (jumlah 40) untuk non-teknis, tetapi
> tabel level di halaman 4–8 selalu memakai skala **0/2/6/9/12** untuk SEMUA
> kriteria. Artinya pada kriteria berbobot 8 atau 7, level "Excellent 12" secara
> aritmetika tidak mungkin dicapai. Perkiraan di bawah memakai **rasio level**
> (mis. "Good 9/12" pada kriteria bobot 8 ≈ 6 poin dari 8), dan itu justru
> menguntungkan bila dosen memakai skala level apa adanya.

| No | Kriteria | Bobot | Perkiraan sekarang | Target realistis |
|---|---|---|---|---|
| 1 | Feature Completeness & Functionality | 12 | **9/12 (Good)** | 12 (Excellent) |
| 2 | Native Device Feature Integration | 8 | **7–8/8** (Excellent, syarat "kritik dampak" belum ada) | 8 |
| 3 | Online Database (CRUD & Remote) | 10 | **9–10/10** | 10 |
| 4 | Offline-First & Automatic Sync | 15 | **11–13/15** (Excellent, tapi hapus-laporan butuh internet) | 15 |
| 5 | Architecture & Code Quality (MVVM) | 8 | **8/8** | 8 |
| 6 | UI/UX Quality & Robustness | 7 | **5–6/7** (Good) | 7 |
| **Teknis** | | **60** | **≈ 49–52** | 60 |
| 7 | Showcase Video | 20 | **0** (belum ada berkas) | 18–20 |
| 8 | HKI Document Completeness | 15 | **0** (belum ada berkas) | 13–15 |
| 9 | Demo Video & Submission Completeness | 5 | **0–2** (APK lama, belum ada video & zip) | 5 |
| **Non-teknis** | | **40** | **≈ 0–2** | 36–40 |
| **TOTAL** | | **100** | **≈ 50–54** | 96–100 |

**Kesimpulan satu baris:** bagian teknis sudah mendekati Excellent (±85%),
tetapi **35 poin non-teknis (video + HKI) masih nol**, dan paket penyerahan
(APK baru + zip bernama benar) belum siap.

---

## 1. Feature Completeness & Functionality — bobot 12

**Status: ⚠️ Hampir selesai (Good 9), bisa jadi Excellent 12 dengan 2 perbaikan kecil.**

### Sudah sesuai

Semua layar yang dijanjikan sudah punya alur UI → ViewModel → data layer, tidak ada layar dummy:

| Fitur | Bukti |
|---|---|
| Beranda (daftar + cari + filter Hilang/Ditemukan) | `ui/feature/home/HomeScreen.kt`, `HomeFilters.kt` |
| Aktivitas / Laporan Saya | `ui/feature/myreports/MyReportsScreen.kt` |
| Detail laporan + timeline 4 tahap | `ui/feature/detail/ReportDetailScreen.kt` |
| Buat laporan (jenis, foto, kategori, lokasi peta) | `ui/feature/create/CreateReportScreen.kt` |
| Login / Daftar / Lupa kata sandi (email kampus wajib) | `ui/feature/auth/*`, `db/0034_email_kampus.sql` |
| Klaim barang + kode pengambilan + serah terima | `db/0001_schema.sql:219`, `db/0028_serah_terima.sql`, `ui/feature/admin/AdminClaimsScreen.kt` |
| Pesan/percakapan (teks + foto, hapus, indikator mengetik) | `db/0019`–`0027`, `ui/feature/message/*` |
| Notifikasi (in-app + panel sistem) | `db/0016`, `ui/feature/notification/*`, `data/sync/NotifikasiSyncWorker.kt` |
| Panel STAFF/ADMIN (moderasi, klaim, audit, pengguna, kunci staf) | `ui/feature/admin/*` (5 layar) |
| "Lens" cari-dengan-foto (MobileNetV3 TFLite **on-device**) | `assets/mobilenet_v3_small.tflite`, `core/visual/PencariVisual.kt`, `HomeScreen.kt:363` |
| Hapus laporan sendiri | `ui/feature/detail/ReportDetailScreen.kt` (menu titik-tiga) + `db/0031_hapus_laporan.sql` |
| Navigasi tanpa jalan buntu (bar bawah selalu tampil) | commit `6ea8730` |

Catatan: `docs/status-tugas.md:37` masih menulis fitur Lens "⚠️ Sebagian — tidak ada
model visi di repo". **Dokumen itu sudah basi** — model TFLite ada di
`app/src/main/assets/` dan sudah dipakai di Beranda. Perbarui dokumennya, kalau
tidak dosen/penguji membaca status yang salah dan menganggap fitur belum jadi.

### Yang kurang / perlu diperbaiki

1. **`db/0031_hapus_laporan.sql` sudah dijalankan** (diverifikasi 1 Des 2026: DELETE
   laporan milik sendiri berhasil lewat PostgREST). Catatan lama di
   `docs/status-tugas.md:62` yang menyebut "belum dijalankan" sudah dikoreksi.
2. **`db/0029_claim_resubmit.sql` belum dijalankan.** Klaim yang ditolak tidak bisa
   diajukan ulang — terlihat seperti bug saat demo.
3. **`README.md` masih versi UTS.** Judulnya "Mid Exam (UTS) 2026/2027"
   (`README.md:3`) dan bagian 6 "RINGKASAN FITUR YANG SUDAH DIBUAT" masih
   menyebut "Dummy data", "pengambilan foto memakai ActivityResultContracts.TakePicture"
   padahal sekarang CameraX, dan belum menyebut Supabase/Room/WorkManager/chat/Lens.
   Ini bertentangan dengan isi kode → nilai "konsistensi dokumen" bisa dipotong.
4. Tidak ada daftar fitur-vs-proposal. Rubrik menilai "features promised in your
   **proposal**". Siapkan tabel pendek di README: *fitur proposal → layar → status*.

---

## 2. Native Device Feature Integration — bobot 8

**Status: ✅ Sesuai (Excellent), satu syarat administratif belum dipenuhi.**

### Sudah sesuai

| Fitur native | Integrasi nyata | Penanganan izin |
|---|---|---|
| **Kamera** | CameraX in-app (`core/camera` via `KameraAmbilFoto.kt`), bukan intent sistem | `PhotoPickerField.kt:86-92` minta CAMERA saat dibutuhkan; izin ditolak → pesan + alur laporan tetap lanjut |
| **GPS + Peta** | `core/location/LocationProvider.kt`, OpenStreetMap `osmdroid` (`LocationPickerField.kt`) | Izin diminta saat tombol "Gunakan lokasi saya" ditekan; ditolak → `create_location_permission_denied`, peta tetap bisa diketuk manual |
| **Notifikasi sistem** | `core/notification/AndroidSystemNotifier.kt`, kanal notifikasi, `NotifikasiSyncWorker` | `POST_NOTIFICATIONS` diminta lewat `components/NotificationPermissionEffect.kt`; ditolak → notifikasi hanya in-app, aplikasi tidak rusak |

Ketiganya punya peran **sungguhan** dalam use case (foto barang, titik lokasi
temuan, notifikasi klaim), bukan dekorasi. Penanganan penolakan izin ada di
ketiganya — ini yang membedakan Good (9) dan Excellent (12).

### Yang kurang

1. **Level Excellent mensyaratkan "the group can critique their impact on
   performance/battery/UX".** Ini **tidak ada di repo maupun dokumen mana pun**.
   Buat satu bagian singkat (boleh di README atau naskah video demo) berisi:
   - CameraX: `ImageCapture` + kompresi (`core/image/ImageCompressor.kt`) supaya
     foto 12 MP tidak memakan RAM/kuota; dampak baterai kecil karena hanya aktif
     saat layar kamera terbuka.
   - GPS: memakai `ACCESS_COARSE`/`FINE` hanya saat dipicu pengguna (bukan
     `requestLocationUpdates` terus-menerus) → hemat baterai; peta OSM memakai
     tile cache sehingga hemat kuota.
   - Notifikasi: `WorkManager` 15 menit + `NetworkType.CONNECTED` (bukan polling
     sendiri) → OS yang mengatur wake-up, hemat baterai; batasnya bukan push
     seketika (butuh FCM).
2. Tidak ada penanganan "izin ditolak permanen" (tombol "Buka Pengaturan").
   Nilainya kecil, tapi memperkuat narasi "permission/denial handled correctly".

---

## 3. Online Database (CRUD & Remote Integration) — bobot 10

**Status: ✅ Sesuai (Excellent 10/10), dengan satu syarat build.**

### Sudah sesuai

- **Supabase (PostgreSQL + PostgREST + Storage + Realtime)**, 34 migrasi di `db/`.
- CRUD penuh untuk entitas utama **laporan**: `data/remote/SupabaseReportRepository.kt`
  (insert, select, update status, delete dengan verifikasi baris benar-benar terhapus
  — `:291-306`).
- Entitas lain juga punya remote data source sendiri: klaim, chat, notifikasi,
  audit log, pencocokan, kunci staf (`data/remote/Supabase*Repository.kt`, 11 berkas).
- **DTO mapping + serialization** rapi: `ReportRow.kt`, `ClaimRow.kt`, `ProfileDto.kt`
  + `kotlinx.serialization` (`app/build.gradle.kts` plugin serialization).
- **Error/loading handling**: `runCatching` + pesan galat Indonesia, `UiState.Loading/Empty/Error`.
- **Keamanan**: RLS lengkap di `db/0002_rls.sql` (pengguna biasa hanya laporan publik +
  miliknya; STAFF/ADMIN boleh moderasi; peran tidak bisa dinaikkan sendiri).
  Kunci dibaca dari `local.properties` yang **tidak di-commit** (`.gitignore`,
  `git ls-files` bersih — tidak ada `local.properties`/`*.apk`/`build/` terlacak),
  dan tidak ada kunci hardcoded (`grep eyJhbGciOi` → kosong).

### Yang kurang / RISIKO BESAR untuk penilaian

1. **`local.properties` di mesin ini berisi kunci KOSONG**
   (`SUPABASE_URL=`, `SUPABASE_ANON_KEY=`, dst). APK terakhir yang dibangun
   (`app/build/outputs/apk/debug/app-debug.apk`, 21 Nov 18:56) karenanya berjalan
   **mode demo lokal** — tanpa Supabase sama sekali. Kalau APK ini yang diserahkan,
   kriteria 3 dan 4 (25 poin) otomatis jatuh menjadi 0 saat demo.
   → **Isi kunci non-produksi di `local.properties`, rebuild, uji login online.**
2. Sebutkan di README bahwa anon key memang publik menurut desain Supabase dan
   proteksi sebenarnya ada di RLS (dosen sering bertanya "kok kunci ada di APK?").

---

## 4. Offline-First & Automatic Sync — bobot 15

**Status: ⚠️ Mendekati Excellent (11–13/15). Satu celah CRUD offline.**

### Sudah sesuai

- **Room sebagai single source of truth**: UI membaca `observeReports()` dari
  `data/repository/RoomReportRepository.kt` (610 baris), bukan dari Supabase.
  Entitas: `ReportEntity`, `OutboxEntity`; DAO: `ReportDao`, `OutboxDao`;
  skema JSON ter-commit di `app/schemas/`; migrasi eksplisit (tanpa
  `fallbackToDestructiveMigration`).
- **CRUD offline lengkap untuk laporan** (kecuali hapus, lihat di bawah):
  `CREATE_REPORT`, `UPDATE_STATUS`, `ARCHIVE`, `HANDOVER` masuk antrean `outbox`
  dalam **satu transaksi** dengan cache lokal (`OutboxKind`, `OutboxEntity.kt`).
- **Sinkron otomatis tanpa tombol**:
  - pendengar jaringan: `RoomReportRepository.kt:96-97`
    (`networkMonitor.isOnline.collect { daring -> if (daring) sinkronkan() }`);
  - timer 20 detik selama aplikasi hidup (`:89-92`);
  - `WorkManager` berkala 15 menit + sekali saat aplikasi dibuka
    (`data/sync/SinkronLaporan.kt`, `LaporanSyncWorker.kt`) sehingga antrean tetap
    terkirim walau aplikasi ditutup;
  - constraint `NetworkType.CONNECTED` + validasi `NET_CAPABILITY_VALIDATED`
    (`core/network/NetworkMonitor.kt`) supaya Wi-Fi kampus tanpa internet tidak
    dianggap online.
- **Anti-duplikasi**: `CREATE_REPORT` memakai id yang dibuat klien (idempoten di
  server), `deleteSyncedNotIn` membersihkan baris SYNCED yang sudah hilang di server.
- **Strategi konflik**: "perubahan lokal menang" — baris PENDING tidak ditimpa hasil
  tarikan server sampai berhasil terkirim (`RoomReportRepository.kt:59`).
- **Indikator status ke pengguna**: chip "Menunggu Sinkron" / "Gagal Sinkron"
  (`strings.xml:114-115`) + banner offline dengan jumlah antrean
  (`ui/components/OfflineBanner.kt`, dipasang di `KetemuNavHost.kt:214`).

### Yang kurang

1. **Hapus laporan TIDAK bisa offline.**
   `RoomReportRepository.kt:280-283` sengaja melempar
   `"Butuh koneksi internet untuk menghapus laporan."`
   Rubrik Excellent di baris 34: *"All main CRUD operations work while offline;
   changes made offline are queued"*. Delete adalah bagian CRUD → ini celah nyata.
   **Perbaikan:** tambahkan `OutboxKind.DELETE_REPORT` (baris disembunyikan lokal +
   antrean hapus); saat terkirim, hapus permanen dari cache.
2. **Tidak ada status "Tersinkron".** Rubrik mencontohkan *synced / pending / offline*.
   Sekarang hanya pending, gagal, dan offline — status "semua terkirim" tidak
   pernah dinyatakan. **Perbaikan:** tambah baris halus di banner/Beranda:
   "Semua data tersinkron" saat `pendingCount == 0 && isOnline`.
3. **Klaim dan chat tidak offline-first** (bukan entitas utama, tapi sebutkan
   jujur di demo):
   - Klaim: `SupabaseClaimRepository` langsung ke jaringan, tanpa cache Room →
     mengajukan klaim saat offline gagal.
   - Chat: sudah punya antrean kirim (`filesDir/chat_outbox`) dan cache di memori,
     tetapi **tidak ada cache Room** → setelah aplikasi ditutup, riwayat chat kosong
     saat offline.
   Kalau waktu masih ada, cache percakapan ke Room adalah tambahan nilai besar;
   kalau tidak, cukup nyatakan sebagai batasan yang disadari.
4. **Strategi konflik belum "dijelaskan" secara tertulis** untuk dinilai. Tulis 5–8
   baris di README: *local-wins, outbox berurutan per laporan, server sebagai
   sumber kebenaran untuk baris yang sudah SYNCED*. Rubrik Excellent meminta
   "conflict strategy defined **and explained**".

---

## 5. Architecture & Code Quality (MVVM) — bobot 8

**Status: ✅ Sesuai (Excellent 8/8).**

- Lapisan jelas dan konsisten: `ui/` (Compose + ViewModel) → `domain/`
  (model + kontrak repository, tanpa Android) → `data/` (repository, Room, Supabase)
  → `core/` (network, location, camera, image, visual, notification, util).
- **Unidirectional data flow**: `StateFlow` + `collectAsStateWithLifecycle` di semua
  layar; tidak ada logika data di dalam composable.
- **DI sederhana tapi konsisten**: `KetemuApp.container` + `ui/di/ViewModelFactories.kt`,
  memakai pola "interface di domain, dua implementasi (Supabase / in-memory)" —
  ini justru mudah dijustifikasi saat tanya jawab.
- **118 unit test, semuanya lulus** (audit menjalankannya): `PickupCodeTest`,
  `MatematikaVektorTest`, `SessionStoreTest`, `InMemoryClaimRepositoryTest`,
  `NotificationCacheMergeTest`, dll.
- Komentar kode menjelaskan **alasan** keputusan (contoh bagus:
  `SinkronLaporan.kt:30-38` menjelaskan KEEP vs REPLACE) — ini bahan justifikasi
  siap pakai untuk sesi tanya jawab.

**Yang kurang (opsional):** tidak ada `README` arsitektur berupa diagram lapisan.
Satu gambar/ASCII 10 baris akan sangat membantu saat dosen bertanya.

---

## 6. UI/UX Quality & Robustness — bobot 7

**Status: ⚠️ Good (5–6/7).**

### Sudah sesuai

- **Custom Material 3 theme** dari UTS dipertahankan dan dirapikan:
  `ui/theme/Color.kt`, `Type.kt`, `Shape.kt`, `Theme.kt` (termasuk mode gelap,
  `values-night`, splash ikon peluncur).
- **State lengkap di layar utama**: `UiState.Loading` (skeleton,
  `LoadingSkeletonList`), `UiState.Empty`, `UiState.Error` di `HomeScreen.kt:250-276`;
  `MyReportsScreen` (2 state), `MessageScreen` (2), `NotificationsScreen` (1),
  `ReportDetailScreen` (1), komponen bersama `ui/components/StateViews.kt`.
- Responsif **sebagian**: grid Beranda adaptif (`GridCells.Adaptive(160.dp)`,
  `HomeScreen.kt:214`) sehingga tablet/foldable tidak memaksa 1 kolom.
- Aksesibilitas: banner offline memakai `liveRegion` untuk TalkBack
  (`OfflineBanner.kt:52`), `contentDescription` dipakai konsisten.
- Pull-to-refresh di Beranda/Aktivitas/Pesan/Notifikasi (commit `657630d`),
  pesan gagal kirim tampil sebagai kartu berikon (`964bdd9`).

### Yang kurang

1. **Layar admin tidak punya loading/empty/error state.** `grep "UiState."` di
   `ui/feature/admin/*.kt` → **0 hasil**; `AdminDashboardViewModel` juga tidak punya
   status loading/galat. Saat jaringan lambat, dashboard tampil seperti "0 semua"
   tanpa penjelasan. Ini paling terlihat kalau dosen mencoba panel moderator.
   Minimal: `isLoading` + `errorMessage` di dashboard & daftar klaim.
2. **Responsif belum menyeluruh**: tidak ada `WindowSizeClass` / `BoxWithConstraints`;
   hanya Beranda yang adaptif. Sisanya fixed padding. Untuk "Excellent" rubrik
   meminta *responsive*. Cukup tambahkan padding maksimum (mis. `widthIn(max = 640.dp)`
   di kolom konten) supaya tidak melar di tablet.
3. Refinement dari feedback UTS belum didokumentasikan — tulis 3–5 baris
   "perubahan UI berdasarkan feedback UTS" (rubrik: *refined based on feedback*).

---

## 7. Showcase Video — bobot 20

**Status: ❌ BELUM ADA (0 poin).**

Tidak ada berkas video di project, maupun di `C:\Users\marlo\OneDrive\Documents`
(pencarian `*.mp4` dan `*hki*` → kosong).

Rubrik menilai **4 aspek**: (a) dokumentasi proses ideation → design → development →
testing → teamwork, (b) penggunaan sehari-hari yang masuk akal, (c) kreativitas &
orisinalitas cerita, (d) kualitas produksi (audio jernih, visual terbaca, editing).

Catatan penting: **tidak boleh sekadar salinan video demo**. Level 0 diberikan bila
"merely a copy of the demo video".

### Rencana kerja yang disarankan (bisa selesai 1–2 hari)

| Adegan | Isi | Bukti yang bisa diambil dari repo |
|---|---|---|
| 1. Masalah (15 dtk) | Barang hilang di kampus sekarang lewat grup WhatsApp, hilang tenggelam | — |
| 2. Ideation (20 dtk) | Sketsa alur 4 status barang, pembagian peran 4 anggota | `README.md` bagian 4 (pembagian tugas) |
| 3. Design (20 dtk) | Palet warna, tipografi, shape M3 | `ui/theme/Color.kt`, `Type.kt`, `Shape.kt` |
| 4. Development (40 dtk) | Rekaman layar coding + `git log --oneline` (riwayat commit proyek ini panjang & rapi = bukti proses) | `docs/riwayat-commit.md` |
| 5. Testing (20 dtk) | Emulator offline → laporan tersimpan → internet nyala → tersinkron | `docs/status-tugas.md:49-53` |
| 6. Kerja sama tim (15 dtk) | Rekaman call/screenshot diskusi (boleh direkonstruksi) | — |
| 7. Pemakaian nyata (60 dtk) | Siti kehilangan dompet → lapor + foto + peta → petugas pos menyerahkan → notifikasi → klaim dengan kode → selesai | alur sudah berjalan di aplikasi |

Alat gratis: **CapCut / DaVinci Resolve (gratis)** untuk editing, rekaman layar
emulator + HP asli. Musik bebas royalti (YouTube Audio Library).

---

## 8. HKI Document Completeness — bobot 15

**Status: ❌ BELUM ADA (0 poin).**

Tidak ada satu pun dokumen HKI di project maupun folder dokumen. Rubrik menilai
**kelengkapan, kebenaran, dan konsistensi** setiap dokumen pada checklist dosen
(contoh yang disebut rubrik: formulir data pencipta, deskripsi karya, manual
pengguna, surat pernyataan orisinalitas, surat pengalihan hak cipta bila ada,
sampel karya berupa tangkapan layar/kutipan kode).

### Checklist minimum yang bisa disiapkan sekarang

1. **Formulir permohonan pendaftaran ciptaan** (format DJKI) — data 4 pencipta:
   nama sesuai KTP, NIK, alamat, kewarganegaraan, email.
2. **Deskripsi karya**: judul "Ketemu — Aplikasi Pencarian dan Pelaporan Barang
   Hilang Berbasis Android untuk Lingkungan Kampus", jenis ciptaan *Program Komputer*,
   tanggal & tempat pertama diumumkan, ringkasan fungsi (ambil dari `README.md` bagian 1).
3. **Surat pernyataan orisinalitas** + materai, ditandatangani semua pencipta.
4. **Surat pengalihan hak cipta** (bila karya milik kelompok, bukan perorangan).
5. **Manual pengguna** 5–10 halaman: tangkapan layar tiap layar utama
   (`screenshots/` sudah ada isinya — cek kualitasnya) + langkah penggunaan.
6. **Sampel kode sumber**: 10–20 halaman berkas kunci
   (`RoomReportRepository.kt`, `SinkronLaporan.kt`, `HomeScreen.kt`).
7. **Berkas karya** sesuai ketentuan DJKI (salinan digital program, biasanya
   `.zip`/PDF kode), dan isian "uraian ciptaan" yang **konsisten** dengan nama
   aplikasi, jumlah pencipta, dan tanggal di semua dokumen.

**Titik konsistensi yang paling sering salah** (dinilai rubrik): nama aplikasi harus
sama persis di semua dokumen (*Ketemu*), urutan & ejaan nama pencipta harus identik
dengan `README.md` bagian 3, dan NIM tidak boleh tertukar dengan NIK.

---

## 9. Demo Video & Submission Completeness — bobot 5

**Status: ❌ Belum siap (0–2).**

### Yang belum ada

| Item wajib | Keadaan |
|---|---|
| Demo video ≤ 5 menit | ❌ tidak ada |
| Showcase video | ❌ tidak ada |
| ZIP bernama `[GroupName]_[AppName].zip` | ❌ belum ada (`Kelompok5_Ketemu.zip`) |
| APK yang benar-benar mewakili kode terakhir | ⚠️ ADA tapi **basi** |
| Dokumen HKI dalam zip | ❌ tidak ada |

### Temuan konkret soal APK dan paket

1. **`Ketemu-debug.apk` di akar project bertanggal 20 Oktober 2026** — jauh sebelum
   Room/offline-first, chat, klaim, Lens, dan WorkManager (kode terakhir 21 November).
   APK yang lebih baru ada di `app/build/outputs/apk/debug/app-debug.apk`
   (21 Nov 18:56), tetapi keduanya dibangun dengan **kunci Supabase kosong**
   (lihat §3) → mode demo lokal, tidak ada CRUD online.
   → **Isi `local.properties`, `./gradlew assembleDebug`, uji login online di HP
   fisik, lalu ganti APK di akar project.**
2. **Folder build masih ada**: `build/` 960 MB, `app/build/` 218 MB, `.gradle/` 23 MB.
   Harus **dihapus** sebelum di-zip (syarat eksplisit: "Remove the build/ folders").
3. `.gitignore` sudah benar (tidak ada `local.properties`, `*.apk`, `build/` di git),
   jadi aman — tetapi arsip ZIP harus tetap memuat APK + README + video + HKI.
4. **`README.md` masih berjudul UTS** → konsistensi "submission completeness" ikut
   dinilai; perbaiki sebelum di-zip.
5. `README.txt` ada (17 KB, versi UTS) dan di-gitignore. Pilih satu: perbarui isinya
   atau hapus supaya tidak ada dua README yang bertentangan di dalam ZIP.

### Naskah demo video ≤ 5 menit (memetakan setiap kriteria)

| Menit | Yang ditampilkan | Kriteria rubrik yang dijawab |
|---|---|---|
| 0:00–0:30 | Arsitektur: UI → ViewModel → Repository → Room / Supabase (tunjukkan folder) | 5 (MVVM) |
| 0:30–1:30 | Login email kampus, lapor barang hilang: **kamera** + **GPS/peta** + kategori | 1, 2 |
| 1:30–2:15 | Beranda, cari, filter, detail + timeline, klaim, chat | 1, 6 |
| 2:15–3:15 | **Matikan internet** → banner offline muncul → buat laporan (chip "Menunggu Sinkron") → tutup paksa aplikasi → buka lagi (data tetap ada) | 4 |
| 3:15–3:45 | **Nyalakan internet** → tunjukkan laporan terkirim otomatis tanpa menekan tombol apa pun (bisa sambil tampilkan logcat `kirim CREATE_REPORT … berhasil`) | 4 |
| 3:45–4:15 | Supabase Table Editor: baris baru muncul (bukti CRUD online), edit status, hapus | 3 |
| 4:15–4:40 | Panel STAFF/ADMIN: verifikasi klaim, serah terima, kode pengambilan; notifikasi masuk | 1, 2 |
| 4:40–5:00 | Peta & kamera: jelaskan dampak baterai/kuota (syarat "critique" kriteria 2), lalu penutup | 2 |

Tips: rekam dengan **koneksi internet dimatikan dari menu Pengaturan emulator**
supaya transisi offline→online terlihat mulus dan tidak terputus.

---

## 10. Daftar aksi, diurutkan dari dampak terbesar

### Wajib (menyelamatkan ±40 poin)

- [ ] **Buat showcase video** (20 poin) — pakai rencana adegan di §7.
- [ ] **Lengkapi dokumen HKI** (15 poin) — checklist §8.
- [ ] **Buat demo video ≤ 5 menit** sesuai tabel §9 (5 poin).
- [ ] **Isi kunci Supabase non-produksi di `local.properties`, rebuild APK**, uji di
      HP fisik (mempengaruhi 25 poin: kriteria 3 + 4, dan 5 poin kriteria 9).
- [ ] **Jalankan `db/0031_hapus_laporan.sql` dan `db/0029_claim_resubmit.sql`** di Supabase.
- [ ] Hapus `build/`, `app/build/`, `.gradle/`; buat `Kelompok5_Ketemu.zip`.
- [ ] Perbarui judul & isi `README.md` (masih "Mid Exam (UTS)").

### Sangat dianjurkan (±5–8 poin)

- [ ] Antrekan **hapus laporan** ke outbox supaya CRUD offline benar-benar lengkap (§4).
- [ ] Tambah indikator **"Semua data tersinkron"** (§4).
- [ ] Tulis paragraf **strategi konflik** dan **kritik dampak fitur native**
      (baterai/kuota/UX) di README — dua syarat level "Excellent" yang belum ada.
- [ ] Tambah loading/error state di layar admin (§6).

### Opsional (nilai tambah)

- [ ] Cache percakapan ke Room agar chat terbaca offline setelah aplikasi ditutup.
- [ ] Cache klaim ke Room + antrean klaim offline.
- [ ] `widthIn(max = 640.dp)` untuk layar lebar.
- [ ] Tabel "fitur proposal → status" di README.
- [ ] Diagram lapisan arsitektur (ASCII/gambar).

---

## Lampiran — cara memverifikasi ulang audit ini

```bash
cd ProjectMAP
git log --oneline -1                      # commit terakhir
./gradlew testDebugUnitTest               # 118 tes, harus 0 gagal
grep -o '^[A-Z_]*=' local.properties      # cek kunci Supabase kosong/terisi
ls build app/build 2>/dev/null            # harus kosong saat akan di-zip
grep -rn "belum dijalankan" docs/         # migrasi SQL yang belum dieksekusi
grep -c "@Test" -r app/src/test           # jumlah tes
```
