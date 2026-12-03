# Spesifikasi Panel Satpam & Panel Admin — KETEMU

Bahan untuk desain ulang (bisa ditempel ke Gemini). Dua panel terpisah,
dibedakan oleh hak akses yang sudah ditegakkan di aplikasi dan di RLS Supabase.

| | Panel Satpam | Panel Admin |
|---|---|---|
| Peran | `SATPAM` | `ADMIN` |
| Sifat | Operasional harian, 1 pos | Global, semua pos + pengaturan |
| Data akun | lihat saja | ubah, blokir, verifikasi |
| Data master | lihat saja | tambah / ubah / hapus |
| Hapus laporan | tidak | ya |
| Navigasi | bottom nav 4 tab | drawer / grid menu 10 kartu |

---

## 1. Panel Satpam

Fokus: **antrian kerja hari ini**, bukan statistik.

### 1.1 Beranda Satpam
- Kartu pos aktif ("Pos Gerbang Utama") + status shift
- 4 kartu angka yang bisa ditekan → langsung ke antrian:
  - `Menunggu Verifikasi` · `Barang di Pos` · `Klaim Menunggu` · `Siap Diserahkan`
- Daftar tugas terdekat (3 teratas, urut waktu)
- Peringatan: barang mengendap > 14 hari

### 1.2 Verifikasi Laporan
- Antrian laporan baru (foto, judul, kategori, lokasi temuan, waktu, pelapor)
- Aksi: **Setujui** / **Tolak** (+ alasan singkat, wajib saat menolak)
- Filter: kategori, gedung, rentang tanggal
- Detail: foto bisa diperbesar, riwayat status

### 1.3 Serah-Terima di Pos
- Ubah status: `DILAPORKAN` → `DISERAHKAN_KE_POS` → `SIAP_DIAMBIL`
- Pilih pos penjagaan penyimpanan
- Tandai `SERAH_TERIMA_BARANG` + konfirmasi identitas pengambil
- Bukti: unggah foto serah-terima (opsional)

### 1.4 Klaim Masuk
- Daftar klaim menunggu beserta bukti kepemilikan dari pengaju
- Aksi: **Setujui** (kode pengambilan dibuat otomatis) / **Tolak** + alasan
- Riwayat keputusan saya

### 1.5 Chat Koordinasi
- Percakapan dengan pelapor / penemu barang sepos

### 1.6 Profil & Shift
- Identitas petugas (ID 10 karakter, pos), ganti pos, keluar

---

## 2. Panel Admin

Fokus: **kendali penuh + pertanggungjawaban**.

### 2.1 Dasbor
- Metrik utama: total laporan, per status, klaim menunggu, tingkat pengembalian (%)
- Rata-rata waktu selesai (jam/hari), jumlah barang mengendap
- Grafik: tren laporan 7/30 hari, distribusi per kategori, per fakultas, per pos
- Aktivitas terbaru (5 baris audit log)

### 2.2 Moderasi Global
- Semua laporan dari semua pos; filter status/kategori/gedung/pos/tanggal
- Aksi: verifikasi, arsip, buka arsip, **hapus** (termasuk foto di storage)
- Tinjau ulang keputusan satpam

### 2.3 Klaim
- Semua klaim; setujui/tolak, batalkan keputusan
- Lihat kode pengambilan, status serah-terima

### 2.4 Manajemen Pengguna
- Cari berdasarkan nama/NIM/email; filter peran
- Ubah peran (Mahasiswa/Dosen/Staf/Satpam/Admin)
- Verifikasi akun, **blokir**/**buka blokir**, kirim tautan reset sandi
- Lihat ringkasan aktivitas pengguna (laporan, klaim)

### 2.5 Data Master ✱ sudah ada
- 3 tab: **Fakultas** (4), **Unit Kerja** (10), **Pos Satpam** (5)
- Tambah / ubah nama / hapus; nama dobel ditolak
- Perubahan langsung dipakai formulir pendaftaran

### 2.6 Kode Satpam
- Buat kode massal: jumlah (1–20) + pos → daftar kode 10 karakter
- Status: aktif / sudah dipakai (+ akun pemakainya), cabut kode
- Salin / cetak untuk dibagikan ke petugas

### 2.7 Kunci Staf (Undangan)
- Buat kunci sekali pakai untuk akun staf, lihat status terpakai

### 2.8 Log Aktivitas
- Semua aksi moderator & admin; filter aktor/aksi/tanggal
- Ekspor CSV

### 2.9 Pengumuman
- Kirim notifikasi ke semua / per peran / per fakultas (mis. "Pos tutup 17.00")

### 2.10 Pengaturan
- Jam operasional pos, batas hari pengambilan (SLA), teks Syarat & Ketentuan
- Info sistem: versi aplikasi, status sinkronisasi, pemakaian storage

---

## 3. Catatan untuk desainer (tempel ke Gemini)

- Palet: teal `#1D8A99`, teal gelap `#146874`, oranye `#F7941D`, gold `#FDB813`, kanvas `#EDF4F6`, ink `#12333B`
- Tipografi: Nunito (judul, bobot 800–900), Plus Jakarta Sans (isi)
- Sudut membulat 14–20dp, kartu putih di atas kanvas, bayangan lembut
- Nada bahasa Indonesia santai tapi sopan; hindari istilah teknis di UI
- Semua angka pada dasbor harus bisa ditekan dan membuka daftar terfilternya
- Panel Admin: jangan tampilkan aksi hapus/blokir pada daftar — masuk ke detail dengan konfirmasi
- Panel Satpam: tombol aksi utama selalu terlihat tanpa scroll (thumb zone bawah)
