# KETEMU versi 1 — sebelum sistem keamanan klaim

**Nama arsip:** `KETEMU versi 1 sebelum sistem keamanan`
**Tag Git:** `ketemu-v1-pra-keamanan`
**Branch arsip:** `arsip/ketemu-v1-pra-keamanan`
**Commit:** diisi setelah commit dokumen ini (lihat `git show ketemu-v1-pra-keamanan`)
**Tanggal arsip:** 7 Desember 2026
**APK:** `dist/KETEMU-90db9b4.apk` (kode aplikasi identik; commit setelahnya hanya dokumen)

## Isi versi ini

Versi yang dipakai untuk demo/presentasi ke dosen **sebelum** perbaikan keamanan
klaim. Semua fitur sampai tugas 16 sudah ada:

- CameraX, Room-first + outbox, sinkronisasi WorkManager 15 menit + timer 20 detik.
- Laporan hilang/temuan, foto, GPS/OpenStreetMap, kategori & lokasi master, pos titipan.
- Klaim, kode pengambilan, serah terima, resolusi "sudah ketemu".
- Chat realtime + gambar, notifikasi, pengumuman, mode gelap, remember me, auto-logout.
- Panel admin: moderasi, klaim, pengguna/blokir, kunci staf/kode satpam, master data,
  pengumuman, statistik + ekspor CSV, audit log, arsip.
- Perbaikan terakhir: tombol Simpan Laporan sticky; pembersihan laporan hantu.

## Yang BELUM ada di versi ini

- `db/0050` dan seterusnya **belum dibuat/dijalankan**. Klaim masih memakai teks
  bebas dan policy INSERT lama (`claims_insert_own`), sehingga belum aman untuk
  produksi. Ini sengaja: arsip ini adalah versi sebelum perbaikan keamanan.
- Jangan mencampur database yang sudah menjalankan migrasi keamanan (0050+)
  dengan APK versi ini.

## Cara kembali ke versi ini

```bash
git fetch --tags
git switch arsip/ketemu-v1-pra-keamanan
# atau tanpa branch:
git checkout ketemu-v1-pra-keamanan
./gradlew testDebugUnitTest assembleDebug
```

APK siap pakai: `dist/KETEMU-90db9b4.apk`.

## Catatan untuk sesi berikutnya

- Tag/branch ini **jangan dihapus atau dipindahkan**.
- Pekerjaan keamanan klaim dilakukan di `main` setelah titik ini.
- Jika hasil keamanan belum selesai saat deadline, kembali ke tag ini dan
  kumpulkan APK `KETEMU-90db9b4.apk`.
- Rincian masalah dan rencana perbaikan ada di `docs/handoff-keamanan-klaim.md`.
