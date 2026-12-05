# Audit Rubrik UAS IF570L — KETEMU (Kelompok 5)

Berkas ini memetakan **setiap butir rubrik** `Soal_UAS_IF570_LAB_GSL2026-27.pdf`
ke keadaan project sebenarnya. Semua klaim diperiksa langsung ke kode, database,
dan APK — bukan dikutip dari dokumen status lain.

- **Tanggal audit:** 5 Desember 2026
- **Commit yang diperiksa:** `ea4fe88` (sudah dipush ke `origin/main`)
- **Uji yang dijalankan:** `./gradlew testDebugUnitTest` → **201 tes, 0 gagal**
- **APK:** `dist/KETEMU-ea4fe88.apk`, dibangun dari commit yang sama dan sudah
  dipasang/diuji di dua emulator (masing-masing RAM 2 GB)
- **Backend:** Supabase aktif; CRUD diuji langsung lewat REST dengan akun nyata
  (laporan, klaim, resolusi, kategori, lokasi, pengumuman)
- **Migrasi terakhir yang sudah dijalankan:** 0043. **0044 belum** (lihat §10)

> Catatan aritmetika rubrik: tabel bobot memakai **12/8/10/15/8/7** (teknis, 60)
> dan **20/15/5** (non-teknis, 40), sedangkan tabel level selalu berskala
> **0/2/6/9/12**. Perkiraan di bawah dihitung sebagai **rasio level** terhadap
> bobot masing-masing kriteria.

---

## 0. Ringkasan perkiraan skor

| No | Kriteria | Bobot | Perkiraan | Catatan |
|---|---|---|---|---|
| 1 | Feature Completeness | 12 | **12** | semua alur berjalan, termasuk fitur baru |
| 2 | Native Device Feature | 8 | **7–8** | kamera + GPS + notifikasi, izin ditangani |
| 3 | Online Database (CRUD) | 10 | **10** | CRUD penuh + RLS + DTO/serialization |
| 4 | Offline-First & Sync | 15 | **13** | Room SSOT + outbox + sync otomatis; hapus laporan masih butuh online |
| 5 | Architecture (MVVM) | 8 | **8** | lapisan konsisten |
| 6 | UI/UX & Robustness | 7 | **6** | state utama lengkap; panel admin belum semua |
| **Teknis** | | **60** | **≈ 56–57** | |
| 7 | Showcase Video | 20 | **0** | belum ada berkas |
| 8 | Dokumen HKI | 15 | **0** | belum ada berkas |
| 9 | Demo Video & Submission | 5 | **2** | APK siap; video + zip + HKI belum |
| **Non-teknis** | | **40** | **≈ 2** | |
| **TOTAL** | | **100** | **≈ 58–59** | teknis hampir maksimal; 35 poin video/HKI nol |

**Satu baris:** aplikasi sudah "jadi" secara teknis; nilai akhir sekarang
ditentukan oleh **showcase video, dokumen HKI, demo video, dan paket ZIP**.

---

## 1. Feature Completeness & Functionality — 12

**Status: ✅ Excellent.**

| Fitur proposal | Bukti |
|---|---|
| Login/daftar email kampus, sesi tersimpan | `ui/feature/auth/*`, `db/0034` |
| Fakultas wajib (mahasiswa/dosen) + dialog akun lama | `db/0044`, `ui/components/LengkapiFakultasDialog.kt` |
| Beranda daftar + cari + filter | `ui/feature/home/*` |
| Buat laporan hilang/temuan: kamera, kategori, lokasi | `ui/feature/create/*`, `db/0039`, `db/0042` |
| Detail + timeline 4 tahap + chat | `ui/feature/detail/*`, `db/0019`–`0027` |
| Klaim + kode pengambilan + serah terima | `db/0028`, `ui/feature/admin/AdminClaimsScreen.kt` |
| "Barang sudah ketemu" wajib ACC petugas + bukti via chat | `db/0041`, `ui/feature/admin/AdminResolusiScreen.kt` |
| Pengumuman berjadwal + pop-up sekali (bisa dimatikan) | `db/0040`, `ui/components/PengumumanPopup.kt` |
| Panel admin: moderasi, klaim, verifikasi, statistik, kategori, lokasi, pengguna, kunci | `ui/feature/admin/*` |
| Notifikasi in-app + panel sistem | `db/0016`, `data/sync/NotifikasiSyncWorker.kt` |
| Pencarian dengan foto (Lens, TFLite on-device) | `assets/mobilenet_v3_small.tflite`, `core/visual/*` |

Catatan kecil: field **Kode Satpam** (login satpam) memformat 4-4-2 dan dapat
mengacak urutan bila diisi sangat cepat/otomatis; cek sekali dengan pengetikan
manual sebelum rilis.

---

## 2. Native Device Feature Integration — 8

**Status: ✅ Excellent, dengan syarat "kritik dampak" diucapkan di video.**

| Fitur | Implementasi | Penanganan izin |
|---|---|---|
| Kamera | CameraX in-app + kompresi (`core/image/ImageCompressor.kt`) | diminta saat dipakai; ditolak → pesan, alur tetap jalan |
| GPS + peta | `core/location/LocationProvider.kt` + osmdroid | diminta saat tombol ditekan; ditolak → peta tetap bisa diketuk |
| Notifikasi | kanal + `AndroidSystemNotifier` + WorkManager | `POST_NOTIFICATIONS`; ditolak → notifikasi hanya in-app |

Kritik yang perlu diucapkan di demo: CameraX hanya aktif saat layar kamera
terbuka + kompresi (hemat RAM/kuota); GPS dipicu pengguna, bukan update terus
menerus (hemat baterai); WorkManager 15 menit diserahkan ke OS (hemat baterai,
tetapi bukan push seketika seperti FCM).

---

## 3. Online Database (CRUD & Remote) — 10

**Status: ✅ Excellent.**

- Supabase (PostgreSQL/PostgREST/Storage/Realtime), 44 migrasi di `db/`.
- CRUD penuh untuk laporan (`data/remote/SupabaseReportRepository.kt`), klaim,
  kategori, lokasi, pengumuman, resolusi, chat, notifikasi, audit.
- DTO + `kotlinx.serialization`; pesan galat Indonesia; loading/empty/error.
- RLS di `db/0002_rls.sql` + policy per fitur; kunci hanya di `local.properties`
  (gitignored), tidak ada secret hardcoded.
- Diuji live: insert laporan, PATCH status, DELETE (204), insert klaim,
  insert/approve resolusi, insert lokasi + usulan.

---

## 4. Offline-First & Automatic Sync — 15 (estimasi 13)

**Status: ⚠️ Good–Excellent; satu celah CRUD.**

Sudah sesuai:
- Room = single source of truth; UI membaca `observeReports()`.
- `CREATE_REPORT`, `UPDATE_STATUS`, `ARCHIVE`, `HANDOVER` masuk **outbox** dalam
  satu transaksi; id klien → idempoten.
- Sinkron otomatis: pendengar jaringan, timer 20 dtk, WorkManager berkala
  15 menit + sekali saat aplikasi dibuka; `NetworkType.CONNECTED` + validasi
  `NET_CAPABILITY_VALIDATED`.
- Strategi konflik **local-wins** (baris PENDING tidak ditimpa tarikan server).
- Indikator: chip "Menunggu/Gagal Sinkron" + banner offline berisi antrean.

Kurang:
1. **Hapus laporan belum offline** — `hapusLaporan()` menolak saat offline.
   Rubrik meminta *all main CRUD* offline.
2. **Belum ada status "semua tersinkron"** (hanya pending/gagal/offline).
3. Klaim/chat belum cache Room (klaim offline gagal; riwayat chat hilang setelah
   aplikasi ditutup) — sebutkan sebagai batasan di video.
4. Strategi konflik sudah tertulis di README bagian 12; cukup dikaitkan lisan
   saat demo.

---

## 5. Architecture & Code Quality — 8

**Status: ✅ Excellent.** `ui/` → `domain/` → `data/` → `core/`. StateFlow +
`collectAsStateWithLifecycle`, factory ViewModel terpusat. **201 unit test**
lulus. Komentar menjelaskan alasan desain.

---

## 6. UI/UX Quality & Robustness — 7 (estimasi 6)

**Status: ⚠️ Good.**
- Tema Material 3 kustom (terang/gelap), tipografi & shape konsisten.
- Loading/empty/error di layar utama (`StateViews.kt`, skeleton Beranda).
- Banner offline aksesibel; dialog konfirmasi untuk aksi berisiko.
- **Kurang:** panel admin belum seragam punya loading/error (dashboard bisa
  tampil "0" saat jaringan lambat); responsif hanya Beranda
  (`GridCells.Adaptive`), layar lain fixed padding.

---

## 7. Showcase Video — 20

**Status: ❌ 0.** Tidak ada berkas video. Rubrik menilai dokumentasi proses
(ideation → design → coding → testing → teamwork), pemakaian sehari-hari yang
masuk akal, kreativitas cerita, dan kualitas produksi; **tidak boleh hanya
salinan demo video**. Rencana adegan lengkap ada di audit versi lama
(`git show 657630d:docs/audit-rubrik-uas.md` §7) dan masih berlaku.

---

## 8. Dokumen HKI — 15

**Status: ❌ 0.** Checklist minimum: formulir pendaftaran ciptaan (DJKI),
deskripsi karya (program komputer), pernyataan orisinalitas + materai,
pengalihan hak cipta, manual pengguna 5–10 halaman dengan tangkapan layar,
sampel kode sumber, berkas karya. Pastikan nama "Ketemu", 4 pencipta, dan NIM
konsisten di semua dokumen.

---

## 9. Demo Video & Submission Completeness — 5 (estimasi 2)

| Item | Keadaan |
|---|---|
| APK installable dari commit terakhir | ✅ `dist/KETEMU-ea4fe88.apk` |
| Demo video ≤ 5 menit | ❌ belum ada |
| Showcase video | ❌ belum ada |
| ZIP `[GroupName]_[AppName].zip` | ❌ belum ada |
| Dokumen HKI dalam ZIP | ❌ belum ada |

Naskah demo ≤ 5 menit:
1. 0:00–0:30 arsitektur (folder ui/domain/data/core) → kriteria 5
2. 0:30–1:30 login + lapor hilang dengan **kamera + GPS + kategori + lokasi** → 1, 2
3. 1:30–2:15 Beranda/filter/detail/klaim/chat → 1, 6
4. 2:15–3:15 **matikan internet** → banner offline → buat laporan (chip pending)
   → tutup paksa & buka lagi (data tetap) → 4
5. 3:15–3:45 **nyalakan internet** → laporan terkirim otomatis tanpa tombol → 4
6. 3:45–4:15 Supabase Table Editor: baris muncul, ubah status, hapus → 3
7. 4:15–4:45 panel petugas: verifikasi "sudah ketemu" + chat bukti + klaim/serah
   terima → 1, 2
8. 4:45–5:00 kritik dampak kamera/GPS/WorkManager (baterai/kuota) → 2

---

## 10. Daftar aksi, urut dampak

### Wajib (menyelamatkan ±37 poin)
- [ ] **Showcase video** (20) — rencana adegan §7.
- [ ] **Dokumen HKI** (15) — checklist §8.
- [ ] **Demo video ≤ 5 menit** (5) + ZIP `Kelompok5_Ketemu.zip`.
- [ ] Hapus `build/`, `app/build/`, `.gradle/` sebelum zip; jangan sertakan
      `local.properties`.
- [ ] **Jalankan `db/0044_fakultas_wajib.sql`** (satu-satunya migrasi tersisa).
- [ ] Video harus memperlihatkan **offline → online tanpa menekan tombol**.

### Dianjurkan (±4–6 poin)
- [ ] Antrekan hapus laporan ke outbox (`OutboxKind.DELETE_REPORT`).
- [ ] Tambah indikator "Semua data tersinkron" saat `pendingCount == 0` & online.
- [ ] Loading/error state untuk dashboard & daftar klaim admin.
- [ ] Ucapkan kritik dampak fitur native secara eksplisit di video.
- [ ] Cek field **Kode Satpam** dengan pengetikan manual di HP fisik.

### Opsional
- [ ] Cache chat/klaim ke Room agar terbaca offline.
- [ ] `widthIn(max = 640.dp)` untuk tablet.
- [ ] Diagram lapisan arsitektur di README.

---

## Lampiran — cara memverifikasi ulang

```bash
cd ProjectMAP
git log --oneline -1                   # ea4fe88
./gradlew testDebugUnitTest            # 201 tes, 0 gagal
ls dist                                # KETEMU-ea4fe88.apk
grep -o '^[A-Z_]*=' local.properties    # kunci Supabase terisi (jangan dishare)
grep -c "@Test" -r app/src/test        # 201
```
