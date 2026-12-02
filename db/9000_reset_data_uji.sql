-- ============================================================================
--  KETEMU — RESET DATA UJI (bukan reset akun)
--
--  Tujuan: membersihkan data transaksi yang tercampur dari pengujian lama,
--  lalu mengisi ulang data demo, tanpa menghapus akun (auth.users) dan master
--  data (profiles, categories, pos_locations).
--
--  Cara pakai:
--    1) SQL Editor Supabase → New query → tempel SELURUH berkas ini → Run.
--    2) Lanjutkan dengan menjalankan berurutan:
--         db/0003_seed.sql        (kategori + pos, aman diulang)
--         db/0004_seed_reports.sql
--         db/0007_seed_claim.sql
--         db/0025_seed_demo.sql   (8 laporan, 2 klaim, 1 percakapan)
--    3) Di aplikasi: tarik-untuk-menyegarkan di Beranda.
--
--  YANG TIDAK DIHAPUS (sengaja):
--    - auth.users      : akun login (Siti, Rahmat, Budi, ...). Menghapusnya
--                        membuat profil yatim dan semua seed bergantung padanya.
--    - public.profiles : identitas + peran (USER/STAFF/ADMIN). Dihapus = semua
--                        laporan baru tidak punya pemilik.
--    - public.categories, public.pos_locations : master data.
--    - storage.buckets : definisi bucket foto-laporan & chat-images.
--
--  PERINGATAN: truncate di bawah TIDAK bisa dibatalkan. Jalankan hanya di
--  project demo/UAS, jangan di data yang masih dibutuhkan.
-- ============================================================================

begin;

-- 1. Berkas gambar (kalau tidak dihapus, Storage jadi penuh berkas yatim yang
--    tidak lagi dirujuk baris mana pun).
delete from storage.objects
 where bucket_id in ('foto-laporan', 'chat-images');

-- 2. Data transaksi. CASCADE diperlukan karena klaim/pesan bergantung pada
--    reports/conversations.
truncate table
    public.typing_state,
    public.pickup_reminders,
    public.notifications,
    public.audit_logs,
    public.matches,
    public.messages,
    public.conversations,
    public.claims,
    public.reports
    restart identity cascade;

-- 3. Ringkasan supaya jelas apa yang terjadi.
select 'reports' as tabel, count(*) as sisa from public.reports
union all select 'claims', count(*) from public.claims
union all select 'conversations', count(*) from public.conversations
union all select 'messages', count(*) from public.messages
union all select 'notifications', count(*) from public.notifications
union all select 'profiles (dipertahankan)', count(*) from public.profiles;

commit;

-- Setelah ini jalankan seed 0003, 0004, 0007, 0025 seperti pada langkah 2.
