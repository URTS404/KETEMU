-- ============================================================================
--  0037 - Fitur panel: Pengumuman, Pengaturan sistem, kode pengambilan,
--         dan pos/shift satpam
--
--  Satu berkas, tanpa begin/commit (aman di SQL Editor). Semua idempotent:
--  boleh dijalankan berulang tanpa merusak data yang sudah ada.
--
--  Berisi:
--    1. announcements          - pengumuman admin + target penerima
--    2. app_settings           - jam pos, SLA, ambang mengendap, teks S&K
--    3. reports.pickup_code    - kode pengambilan barang
--    4. claims.pickup_code     - salinan kode pada pengajuan klaim
--    5. profiles.pos_id        - pos penjagaan satpam (FK data master)
--       profiles.shift_status  - AKTIF / ISTIRAHAT / SELESAI
-- ============================================================================

-- ---------- 1. Pengumuman ----------
create table if not exists public.announcements (
    id          uuid primary key default gen_random_uuid(),
    judul       text not null check (length(trim(judul)) between 3 and 120),
    pesan       text not null check (length(trim(pesan)) between 3 and 600),
    target_type text not null default 'SEMUA'
                check (target_type in ('SEMUA', 'PERAN', 'FAKULTAS')),
    target_nilai text,
    aktif       boolean not null default true,
    dibuat_oleh uuid references public.profiles(id) on delete set null,
    created_at  timestamptz not null default now()
);

create index if not exists announcements_created_idx
    on public.announcements (created_at desc);

alter table public.announcements enable row level security;

drop policy if exists announcements_baca on public.announcements;
create policy announcements_baca on public.announcements
for select to anon, authenticated
using (aktif);

drop policy if exists announcements_tulis on public.announcements;
create policy announcements_tulis on public.announcements
for insert to authenticated
with check (public.is_admin());

drop policy if exists announcements_ubah on public.announcements;
create policy announcements_ubah on public.announcements
for update to authenticated
using (public.is_admin())
with check (public.is_admin());

drop policy if exists announcements_hapus on public.announcements;
create policy announcements_hapus on public.announcements
for delete to authenticated
using (public.is_admin());

-- ---------- 2. Pengaturan sistem ----------
create table if not exists public.app_settings (
    key        text primary key,
    value      text not null,
    updated_at timestamptz not null default now(),
    updated_by uuid references public.profiles(id) on delete set null
);

alter table public.app_settings enable row level security;

drop policy if exists app_settings_baca on public.app_settings;
create policy app_settings_baca on public.app_settings
for select to anon, authenticated
using (true);

drop policy if exists app_settings_tulis on public.app_settings;
create policy app_settings_tulis on public.app_settings
for insert to authenticated
with check (public.is_admin());

drop policy if exists app_settings_ubah on public.app_settings;
create policy app_settings_ubah on public.app_settings
for update to authenticated
using (public.is_admin())
with check (public.is_admin());

insert into public.app_settings (key, value) values
    ('jam_buka',        '07:00'),
    ('jam_tutup',       '17:00'),
    ('sla_hari',        '7'),
    ('mengendap_hari',  '14'),
    ('teks_snk',        'Pengguna wajib memakai email resmi kampus. Klaim barang hanya sah setelah diverifikasi petugas pos. Barang yang melewati batas pengambilan masuk tinjauan admin.')
on conflict (key) do nothing;

-- ---------- 3 & 4. Kode pengambilan ----------
alter table public.reports add column if not exists pickup_code text;
alter table public.claims  add column if not exists pickup_code text;

-- Satu kode hanya boleh dipakai satu laporan pada satu waktu.
create unique index if not exists reports_pickup_code_unik
    on public.reports (pickup_code)
    where pickup_code is not null;

-- ---------- 5. Pos & shift satpam ----------
alter table public.profiles
    add column if not exists pos_id uuid references public.master_opsi(id) on delete set null;

alter table public.profiles
    add column if not exists shift_status text not null default 'AKTIF';

do $$
begin
    if not exists (
        select 1 from pg_constraint where conname = 'profiles_shift_status_check'
    ) then
        alter table public.profiles
            add constraint profiles_shift_status_check
            check (shift_status in ('AKTIF', 'ISTIRAHAT', 'SELESAI'));
    end if;
end $$;

-- Satpam yang dibuat sebelum kolom ini ada: isi pos dari teks pekerjaan bila cocok.
update public.profiles p
   set pos_id = m.id
  from public.master_opsi m
 where p.pos_id is null
   and p.role = 'SATPAM'
   and m.kategori = 'POS_SATPAM'
   and lower(m.nama) = lower(coalesce(p.pekerjaan, ''));

-- ---------- Ringkasan hasil ----------
select 'announcements' as objek, count(*)::text as nilai from public.announcements
union all
select 'app_settings', count(*)::text from public.app_settings
union all
select 'profiles dengan pos', count(*)::text from public.profiles where pos_id is not null
order by objek;
