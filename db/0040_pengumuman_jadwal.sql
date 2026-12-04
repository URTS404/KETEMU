-- ============================================================================
--  0040 — Pengumuman punya waktu tayang
-- ============================================================================
--  Bug #3: pengumuman buatan admin tidak muncul di layar mana pun, dan admin
--  ingin menjadwalkan tayang (mis. diumumkan besok pagi tanpa harus bangun).
--
--  Isi migrasi:
--    1. Kolom `publish_at` (default now()); baris lama diisi created_at.
--    2. Indeks untuk query "yang sudah tayang".
--    3. Policy baca diperketat: pengguna biasa hanya melihat yang aktif DAN
--       sudah waktunya; admin tetap melihat semua (termasuk jadwal mendatang)
--       supaya riwayat di panel tidak kosong.
--    4. Query verifikasi.
--
--  AMAN DIULANG. Urutan jalan: setelah 0039.
-- ============================================================================

-- ---------- 1. Kolom jadwal ----------
alter table public.announcements
    add column if not exists publish_at timestamptz;

update public.announcements
   set publish_at = created_at
 where publish_at is null;

alter table public.announcements
    alter column publish_at set default now();

alter table public.announcements
    alter column publish_at set not null;

-- ---------- 2. Indeks ----------
create index if not exists announcements_tayang_idx
    on public.announcements (aktif, publish_at desc);

-- ---------- 3. Policy baca ----------
drop policy if exists announcements_baca on public.announcements;
create policy announcements_baca on public.announcements
for select to anon, authenticated
using ((aktif and publish_at <= now()) or public.is_admin());

-- ---------- 4. Verifikasi ----------
select judul,
       aktif,
       publish_at,
       (aktif and publish_at <= now()) as sudah_tayang
  from public.announcements
 order by publish_at desc;
