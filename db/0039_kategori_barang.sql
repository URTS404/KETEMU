-- ============================================================================
--  0039 — Kategori barang bisa dikelola admin
-- ============================================================================
--  Sebelumnya kategori barang hanya 4 nilai tetap (enum di aplikasi) dan
--  admin tidak bisa menambah/mengubahnya. Tabel `public.categories` sudah ada
--  sejak 0001 dan sudah dipakai `reports.category_id`, jadi cukup menambah
--  kolom pengelolaan — TIDAK ada perubahan pada baris laporan.
--
--  Isi migrasi:
--    1. Kolom `urutan`, `aktif`, `updated_at` pada `public.categories`.
--    2. Indeks unik nama (tanpa peduli huruf besar) supaya admin tidak bisa
--       membuat dua kategori bernama sama.
--    3. Isi `urutan` kategori bawaan agar urutan chip stabil.
--    4. Policy tulis dipastikan hanya untuk admin (RLS `categories_write`
--       sudah begitu sejak 0002; dibuat ulang agar aman diulang).
--    5. Query verifikasi di akhir.
--
--  AMAN DIULANG. Urutan jalan: setelah 0038. Tidak perlu mengubah aplikasi
--  lebih dulu: aplikasi membaca kolom baru sebagai opsional.
-- ============================================================================

-- ---------- 1. Kolom pengelolaan ----------
alter table public.categories
    add column if not exists urutan     integer     not null default 100,
    add column if not exists aktif      boolean     not null default true,
    add column if not exists created_at timestamptz not null default now(),
    add column if not exists updated_at timestamptz not null default now();

-- ---------- 2. Nama kategori unik ----------
create unique index if not exists categories_nama_unik
    on public.categories (lower(name));

-- ---------- 3. Urutan kategori bawaan ----------
update public.categories set urutan = 10 where id = 'ELEKTRONIK';
update public.categories set urutan = 20 where id = 'DOKUMEN';
update public.categories set urutan = 30 where id = 'AKSESORIS';
update public.categories set urutan = 40 where id = 'LAINNYA';

-- ---------- 4. Hanya admin yang boleh mengubah kategori ----------
drop policy if exists categories_write on public.categories;
create policy categories_write on public.categories
for all to authenticated
using (public.is_admin())
with check (public.is_admin());

-- ---------- 5. Verifikasi ----------
select id, name, urutan, aktif
  from public.categories
 order by urutan, name;
