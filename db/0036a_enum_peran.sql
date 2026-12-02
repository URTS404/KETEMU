-- ============================================================================
--  0036a - Tambah nilai enum user_role (WAJIB dijalankan SENDIRIAN)
--
--  PostgreSQL menolak memakai nilai enum baru dalam transaksi yang sama dengan
--  ALTER TYPE ... ADD VALUE. Supabase SQL Editor membungkus satu berkas dalam
--  satu transaksi, jadi dua ALTER di bawah harus di-commit lebih dulu sebelum
--  nilai DOSEN/SATPAM dipakai di trigger dan policy (berkas 0036b).
--
--  Urutan: jalankan 0036a dulu, lalu 0036b.
-- ============================================================================

alter type public.user_role add value if not exists 'DOSEN';
alter type public.user_role add value if not exists 'SATPAM';

-- Daftar nilai setelah perubahan (tidak memakai nilai baru, jadi aman).
select enumlabel as nilai_role
  from pg_enum
 where enumtypid = 'public.user_role'::regtype
 order by enumsortorder;
