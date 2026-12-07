# Handoff sesi baru — Keamanan & audit klaim barang

**Status repo saat handoff:** `90db9b4` (`fix(laporan): tombol Simpan Laporan menempel di bawah form`)
**Migrasi terakhir:** `db/0049_perbaikan_satpam.sql` (sudah dijalankan user; perubahan terakhir fungsi = hapus kode satpam lama yang belum terpakai)
**APK terakhir:** `dist/KETEMU-90db9b4.apk`
**Emulator:** 5554, 5556, 5558 aktif. 5554/5556 dipakai user untuk uji; jangan clear data tanpa izin.

---

## 1. Masalah yang dilaporkan saat presentasi

Dosen menilai alur klaim barang temuan masih **"trust me bro"**:

- Siapa pun yang punya akun terverifikasi bisa menekan **"Ini Barang Saya"**.
- Bukti klaim hanya **teks bebas** yang ditulis sendiri pengklaim; tidak ada bukti foto, dokumen, atau data yang hanya diketahui pemilik asli.
- Petugas menyetujui berdasarkan teks itu, lalu sistem menerbitkan kode pengambilan.
- Saat serah terima, **kode pengambilan boleh dikosongkan**; tidak ada bukti identitas (KTM/NIM) yang dicatat.
- Akibatnya klaim palsu bisa lolos, dan audit tidak bisa membuktikan siapa memverifikasi apa.

Ini bukan sekadar UI: **server saat ini menerima klaim yang tidak valid** karena policy INSERT hanya mengecek `claimant_id = auth.uid()`.

---

## 2. Alur klaim yang berjalan sekarang

1. Pengguna membuka detail laporan TEMUAN → tombol **"Ini Barang Saya"** (`ReportDetailScreen.kt`, `ClaimRequestDialog`).
2. Dialog meminta satu jawaban teks minimal [`ClaimUiText.MIN_ANSWER_LENGTH`](app/src/main/java/org/umn/application_ketemu/ui/feature/detail/ClaimUiText.kt).
3. `ReportDetailViewModel.submitClaim(answer)` memanggil `ClaimRepository.submitClaim`.
4. Baris masuk ke tabel `public.claims` (`status = MENUNGGU`).
5. Petugas membuka panel **Klaim** → setujui/tolak + alasan (`db/0043`).
6. Trigger `decide_claim()` membuat `pickup_code` 6 karakter; trigger `apply_claim_to_report()` mengubah laporan menjadi `SIAP_DIAMBIL`.
7. Petugas menyerahkan barang lewat `complete_handover(claim_id, code)` (`db/0028`). **Kode opsional**; cukup petugas menekan tombol.

---

## 3. Temuan audit keamanan (urut prioritas)

### K-1 — Server menerima klaim sembarangan (KRITIS)
`db/0002_rls.sql`:

```sql
create policy claims_insert_own on public.claims
for insert to authenticated
with check (claimant_id = auth.uid());
```

Tidak ada pengecekan server bahwa:
- laporan yang diklaim memang bertipe **FOUND**,
- statusnya masih bisa diklaim (bukan `SELESAI_DIKLAIM`/arsip),
- pengklaim **bukan pemilik laporan temuan itu sendiri**,
- jawaban punya panjang/isi minimum,
- pengklaim punya laporan HILANG yang cocok.

Semua penjagaan itu hanya di UI/Kotlin sehingga bisa dilewati lewat REST langsung dengan token sendiri.

### K-2 — Bukti klaim tidak objektif
`claims.answer` adalah teks bebas. Tidak ada:
- pertanyaan rahasia yang ditetapkan penemu saat membuat laporan temuan,
- foto bukti (padahal bucket klaim `db/0033_foto_storage_klaim.sql` sudah ada),
- nomor seri / tanda khusus yang tidak tampil di Beranda,
- keterkaitan dengan laporan HILANG milik pengklaim.

Ciri barang yang ditulis di deskripsi publik bisa disalin ke jawaban klaim.

### K-3 — Identitas pengambil tidak diverifikasi/dicatat
`complete_handover(p_claim_id, p_code default null)` menerima kode kosong. Tidak ada kolom:
- jenis identitas yang diperiksa (KTM/NIM/email),
- foto serah terima,
- nama petugas yang menyerahkan (ada `handed_over_by`, tetapi bukan bukti pemeriksaan identitas),
- pernyataan pengklaim bahwa barang benar diterima.

Kode pengambilan juga hanya 6 karakter dan bisa dibagikan; tanpa cek identitas, kode saja tidak cukup.

### K-4 — Audit klaim tidak lengkap
`audit_logs` mencatat keputusan setuju/tolak dan serah terima, tetapi **tidak mencatat**:
- saat klaim diajukan (siapa, laporan apa, bukti apa),
- perubahan/penolakan dengan alasan bukti,
- verifikasi identitas saat pengambilan,
- siapa yang melihat bukti.

### K-5 — Klaim ganda / persaingan tidak terkendali
Beberapa pengguna bisa mengklaim laporan temuan yang sama. Belum ada:
- batas waktu klaim,
- prioritas berdasarkan laporan HILANG yang cocok,
- pembatalan otomatis klaim lain saat satu disetujui (status laporan berubah, tetapi baris klaim lain tetap `MENUNGGU`),
- notifikasi ke penemu bahwa ada klaim masuk.

### K-6 — Laporan HILANG tidak wajib ada saat klaim
Pengklaim tidak diwajibkan memilih laporan hilang miliknya. Padahal data `matches` sudah ada; ini bisa dipakai sebagai syarat awal yang murah dan kuat.

---

## 4. Rancangan perbaikan yang disarankan

### Fase 1 — Tutup lubang server dulu (wajib, tanpa mengubah UI besar)
Migrasi baru `db/0050_keamanan_klaim.sql`:

1. Ganti INSERT langsung dengan RPC `ajukan_klaim(p_report_id, p_answer, p_lost_report_id, p_proof_path)` SECURITY DEFINER.
2. Validasi di RPC:
   - laporan harus `type = 'FOUND'`, tidak arsip, status bukan `SELESAI_DIKLAIM`;
   - `claimant_id = auth.uid()`;
   - pengklaim bukan `reports.owner_id`;
   - `length(btrim(answer)) >= 20`;
   - klaim aktif per pengguna per laporan maksimal satu;
   - `p_lost_report_id` (opsional dulu, wajib di fase 2) harus milik pengklaim dan bertipe LOST.
3. Cabut policy INSERT `claims_insert_own`; hanya RPC yang boleh menulis.
4. Audit setiap pengajuan klaim (`KLAIM_DIAJUKAN`) dengan report_id, claimant, lost_report_id, dan hash bukti.
5. Saat satu klaim disetujui, klaim lain pada laporan yang sama otomatis `DITOLAK` dengan alasan `SUDAH_DIKLAIM_LAIN` + audit.

### Fase 2 — Bukti yang tidak bisa "trust me bro"
Tambahan kolom/ tabel:
- `claims.proof_photo_url` (gunakan bucket `db/0033`),
- `claims.claimant_lost_report_id uuid references reports(id)`,
- `reports.private_marks text` — ciri rahasia yang hanya dilihat penemu/petugas, **tidak** masuk Beranda/deskripsi publik,
- `claims.challenge_answer` bila nanti memakai pertanyaan rahasia.

UI klaim:
- wajib unggah **foto bukti** (barang dari sisi lain, nomor seri, nota, atau foto pemilik dengan barang),
- pilih **laporan hilang saya** yang cocok (dropdown; server memvalidasi kepemilikan),
- tulis ciri yang **tidak tampil di deskripsi publik**.

### Fase 3 — Serah terima berbasis identitas
- `complete_handover` **wajib** kode pengambilan (tidak boleh kosong), kecuali ADMIN dengan alasan tertulis yang diaudit.
- Tambah parameter `p_identity_type` (`KTM`, `NIM`, `EMAIL`) dan `p_identity_note`; validasi minimal salah satu.
- Simpan `handover_photo_url` (foto barang + KTM disamarkan) ke bucket privat.
- Catat `handed_over_by`, `identity_verified_by`, waktu, dan audit `SERAH_TERIMA_BARANG` yang diperluas.
- Kode pengambilan: perpanjang menjadi 8 karakter/acak, berlaku sekali, dan tampilkan peringatan "jangan bagikan kode".

### Fase 4 — UX & audit
- Panel klaim menampilkan: bukti foto, laporan hilang terkait, riwayat klaim pengguna, dan alasan tolak yang jelas.
- Notifikasi ke penemu saat ada klaim masuk.
- Halaman audit klaim: filter status, bukti, petugas, waktu.
- Indikator "klaim diverifikasi dengan bukti" di detail laporan.

---

## 5. Keputusan yang perlu disetujui user sebelum implementasi

1. **Wajib laporan HILANG** saat klaim, atau boleh klaim tanpa laporan hilang (mis. barang milik teman)?
2. **Foto bukti wajib** atau opsional dengan alasan?
3. **Kode pengambilan wajib** saat serah terima, atau petugas boleh bypass dengan alasan + audit?
4. Apakah **pertanyaan rahasia** perlu ditambahkan saat membuat laporan temuan, atau cukup foto + laporan hilang + verifikasi KTM?
5. Apakah data identitas (jenis + catatan) cukup, atau perlu unggah scan KTM (risiko privasi)?

Rekomendasi saya: **wajib laporan hilang + foto bukti + kode wajib + verifikasi identitas minimal KTM**, tanpa menyimpan scan KTM (cukup jenis + nama petugas + foto serah terima barang).

---

## 6. Rencana uji setelah perbaikan

- Klaim tanpa laporan hilang → ditolak server (bukan hanya UI).
- Klaim laporan LOST / laporan sendiri / laporan selesai → ditolak server.
- Jawaban < 20 karakter → ditolak.
- Dua pengguna klaim laporan sama → satu disetujui, lainnya otomatis ditolak + audit.
- Serah terima tanpa kode → ditolak; kode salah → ditolak; kode benar + identitas → berhasil.
- Audit berisi pengajuan, keputusan, identitas, serah terima.
- Uji di 3 emulator (user, admin, satpam) + cek RLS lewat REST dengan token pengguna biasa.

---

## 7. Berkas yang relevan

- `app/src/main/java/org/umn/application_ketemu/ui/feature/detail/ReportDetailScreen.kt` — dialog klaim.
- `app/src/main/java/org/umn/application_ketemu/ui/feature/detail/ReportDetailViewModel.kt` — `submitClaim`.
- `app/src/main/java/org/umn/application_ketemu/data/remote/SupabaseClaimRepository.kt`
- `app/src/main/java/org/umn/application_ketemu/ui/feature/admin/AdminClaimsScreen.kt`, `AdminClaimsViewModel.kt`
- `db/0001_schema.sql`, `db/0002_rls.sql` (policy `claims_insert_own`), `db/0028_serah_terima.sql`, `db/0033_foto_storage_klaim.sql`, `db/0043_alasan_tolak_klaim.sql`.
- `db/README.md` — urutan migrasi; tambahkan `0050` setelah dibuat.

---

## 8. Catatan sesi

- Jangan mengubah `docs/rencana-perbaikan-lanjutan.md` bagian lama; tambahkan bagian baru.
- Migrasi ditulis assistant, **dijalankan user manual**; jangan anggap sudah jalan sebelum dikonfirmasi.
- Sebelum commit: `./gradlew testDebugUnitTest assembleDebug`.
- Setelah perubahan UI: install ke tiga emulator (5554, 5556, 5558) dan uji tanpa clear data user.
- Kredensial tidak ditulis di dokumen ini; akun uji ada di Supabase Auth (testing1, Ester admin, akun satpam uji).

---

## 9. Agenda sesi baru — efisiensi form laporan (brainstorm, belum diputuskan)

User ingin membahas ini **sebelum** menyentuh kode klaim. Jangan implementasi
apa pun dulu; ajukan pilihan dan tunggu keputusan.

### Kondisi form sekarang

`CreateReportScreen.kt`: toggle Hilang/Temuan → foto → nama barang → ciri-ciri
→ lokasi (dropdown master + GPS/peta) → pos titipan (hanya temuan) → tombol
simpan yang sekarang sticky. Semua field wajib sudah satu layar scroll.

Gesekan yang terlihat:
- Foto diminta paling awal; untuk laporan HILANG foto tidak selalu tersedia.
- Nama barang dan kategori diketik/dipilih manual; lokasi butuh dua langkah
  (dropdown + peta/GPS).
- Temuan meminta foto + pos; ini benar secara aturan, tetapi membuat jalur
  "cepat" terasa panjang.
- Belum ada draft otomatis; keluar di tengah form = ulang dari awal.
- Pengguna tidak melihat mana yang wajib vs opsional sampai menekan simpan.

### Opsi yang bisa diajukan ke user

**A. Quick report 2 tahap (rekomendasi)**
- Tahap 1 wajib saja: Temuan = foto + kategori + lokasi/pos; Hilang = nama +
  kategori + lokasi terakhir.
- Tahap 2 opsional: ciri-ciri, deskripsi, foto tambahan, ciri rahasia.
- Judul temuan dibuat otomatis dari kategori + gedung, tetap bisa diedit.
- Pos default = pos terdekat dari lokasi temuan; satpam tetap boleh koreksi.

**B. Satu layar dengan smart default**
- Pertahankan satu scroll, tetapi kategori default, lokasi dari GPS, pos
  terdekat, dan field opsional dilipat di "Detail tambahan".
- Lebih sedikit perubahan kode daripada wizard.

**C. Form chat-style**
- Satu pertanyaan per langkah, cocok untuk pengguna baru, tetapi lebih banyak
  layar dan lebih lambat untuk pengguna berpengalaman.

**D. Foto-dulu + auto-isi**
- Foto jadi pintu masuk; kategori/judul ditebak dari foto. Berisiko salah tebak
  dan butuh model; jangan dijadikan jalur utama untuk UAS.

### Keputusan yang perlu diambil user

1. Mau wizard 2 tahap atau tetap satu layar dengan field opsional dilipat?
2. Laporan HILANG wajib foto atau boleh tanpa foto?
3. Judul otomatis (bisa diedit) atau tetap ketik manual?
4. Setelah kirim, apakah user diminta melengkapi "ciri rahasia" untuk membantu
   verifikasi klaim, atau itu opsional belakangan?

### Target yang disarankan

- Temuan: ≤ 30 detik, ≤ 6 ketukan + 1 foto.
- Hilang: ≤ 45 detik, tanpa foto pun bisa.
- Draft otomatis + kirim offline, konsisten dengan Room-first.
- Ciri rahasia (lihat K-2) sebaiknya masuk di tahap "lengkapi", bukan
  menghambat pelaporan cepat.

