-- ============================================================================
--  0036 - Data master (fakultas / unit kerja / pos satpam) yang bisa diubah admin
--
--  Berkas ini MENGGABUNGKAN 0035 + tabel data master, supaya cukup sekali
--  tempel di SQL Editor. Bagian 0035 diulang di sini dalam bentuk idempotent,
--  jadi aman dijalankan walau 0035 belum pernah dijalankan.
--
--  Isi:
--    1. enum user_role += DOSEN, SATPAM
--    2. profiles += fakultas, pekerjaan
--    3. trigger handle_new_user (menyimpan peran/fakultas/pekerjaan)
--    4. kode_satpam + fungsi pembuat/pemeriksa kode
--    5. Tabel master_opsi  <-- inti permintaan: fakultas/unit/pos dikelola admin
--    6. RLS: semua pengguna boleh membaca daftar aktif, hanya ADMIN yang
--       boleh menambah/mengubah/menghapus
--
--  PENTING: sengaja TANPA begin/commit karena `alter type ... add value`
--  tidak boleh berada dalam transaksi yang sama dengan pemakaian nilai barunya.
-- ============================================================================

-- ---------- 1. Peran baru ----------
alter type public.user_role add value if not exists 'DOSEN';
alter type public.user_role add value if not exists 'SATPAM';

-- ---------- 2. Kolom identitas di profil ----------
alter table public.profiles add column if not exists fakultas  text;
alter table public.profiles add column if not exists pekerjaan text;

-- ---------- 3. Tabel kode satpam (harus ada sebelum trigger dipakai) ----------
create table if not exists public.kode_satpam (
    code          text primary key,
    nama          text,
    unit          text,
    aktif         boolean     not null default true,
    created_by    uuid references public.profiles(id) on delete set null,
    created_at    timestamptz not null default now(),
    digunakan_at  timestamptz,
    profile_id    uuid references public.profiles(id) on delete set null
);

alter table public.kode_satpam enable row level security;

drop policy if exists kode_satpam_admin_read on public.kode_satpam;
create policy kode_satpam_admin_read on public.kode_satpam
for select to authenticated
using (public.is_admin());

-- ---------- 4. Trigger pendaftaran ----------
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    email_domain  text := lower(split_part(coalesce(new.email, ''), '@', 2));
    meta_role     text := upper(coalesce(new.raw_user_meta_data ->> 'role', 'USER'));
    key_row       public.staff_keys;
    assigned_role public.user_role := 'USER'::public.user_role;
begin
    if email_domain not in ('umn.ac.id', 'student.umn.ac.id', 'satpam.umn.ac.id') then
        raise exception 'Email harus memakai domain kampus UMN (@umn.ac.id, @student.umn.ac.id, atau @satpam.umn.ac.id)';
    end if;

    if meta_role in ('DOSEN', 'STAFF', 'USER') then
        assigned_role := meta_role::public.user_role;
    end if;

    if meta_role = 'SATPAM' then
        if not exists (
            select 1 from public.kode_satpam
             where code = lower(coalesce(new.raw_user_meta_data ->> 'kode_satpam', ''))
               and aktif
        ) then
            raise exception 'Kode satpam tidak valid atau sudah dipakai';
        end if;
        assigned_role := 'SATPAM'::public.user_role;
    end if;

    select * into key_row
      from public.staff_keys
     where used_by is null
       and reserved_email is not null
       and lower(reserved_email) = lower(coalesce(new.email, ''))
     limit 1;

    if key_row.code is not null and assigned_role = 'USER'::public.user_role then
        assigned_role := 'STAFF'::public.user_role;
    end if;

    insert into public.profiles (id, email, full_name, nim_nidn, phone, role, fakultas, pekerjaan)
    values (
        new.id,
        new.email,
        coalesce(new.raw_user_meta_data ->> 'full_name', split_part(coalesce(new.email, ''), '@', 1)),
        new.raw_user_meta_data ->> 'nim_nidn',
        new.raw_user_meta_data ->> 'phone',
        assigned_role,
        new.raw_user_meta_data ->> 'fakultas',
        new.raw_user_meta_data ->> 'pekerjaan'
    )
    on conflict (id) do nothing;

    if assigned_role = 'SATPAM'::public.user_role then
        update public.kode_satpam
           set profile_id = new.id, digunakan_at = now(), aktif = false
         where code = lower(coalesce(new.raw_user_meta_data ->> 'kode_satpam', ''));
    end if;

    if key_row.code is not null then
        update public.staff_keys
           set used_by = new.id, used_at = now()
         where code = key_row.code;
    end if;

    return new;
end;
$$;

-- ---------- 5. Fungsi kode satpam ----------
create or replace function public.buat_kode_satpam(p_jumlah integer default 1, p_unit text default null)
returns table (code text)
language plpgsql
security definer
set search_path = public
as $$
declare
    v_code text;
    i      integer := 0;
begin
    if not public.is_admin() then
        raise exception 'Hanya admin yang boleh membuat kode satpam';
    end if;
    if p_jumlah < 1 or p_jumlah > 20 then
        raise exception 'Jumlah kode harus antara 1 dan 20';
    end if;

    while i < p_jumlah loop
        select string_agg(substr('abcdefghjkmnpqrstuvwxyz23456789',
                                 (floor(random() * 30) + 1)::int, 1), '')
          into v_code
          from generate_series(1, 10);

        insert into public.kode_satpam (code, unit, created_by)
        values (v_code, p_unit, auth.uid())
        on conflict (code) do nothing;

        if found then
            code := v_code;
            return next;
            i := i + 1;
        end if;
    end loop;
end;
$$;

grant execute on function public.buat_kode_satpam(integer, text) to authenticated;

create or replace function public.cek_kode_satpam(p_code text)
returns table (valid boolean, nama text, unit text)
language sql
security definer
set search_path = public
as $$
    select true, k.nama, k.unit
      from public.kode_satpam k
     where k.code = lower(trim(p_code))
       and k.aktif
     limit 1;
$$;

grant execute on function public.cek_kode_satpam(text) to anon, authenticated;

create or replace function public.is_staff()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1 from public.profiles
         where id = auth.uid()
           and role in ('STAFF', 'SATPAM', 'ADMIN')
    );
$$;

-- ============================================================================
--  6. DATA MASTER: fakultas / unit kerja / pos satpam
-- ============================================================================
create table if not exists public.master_opsi (
    id          uuid primary key default gen_random_uuid(),
    kategori    text not null check (kategori in ('FAKULTAS', 'UNIT_KERJA', 'POS_SATPAM')),
    nama        text not null check (length(trim(nama)) between 2 and 80),
    urutan      integer not null default 100,
    aktif       boolean not null default true,
    dibuat_oleh uuid references public.profiles(id) on delete set null,
    created_at  timestamptz not null default now(),
    updated_at  timestamptz not null default now()
);

-- Satu nama tidak boleh dobel dalam kategori yang sama (tanpa peduli huruf besar).
create unique index if not exists master_opsi_unik
    on public.master_opsi (kategori, lower(nama));

create index if not exists master_opsi_kategori_idx
    on public.master_opsi (kategori, urutan);

alter table public.master_opsi enable row level security;

-- Semua orang (termasuk pendaftar yang belum punya akun) boleh membaca daftar
-- yang aktif; admin melihat semuanya.
drop policy if exists master_opsi_baca on public.master_opsi;
create policy master_opsi_baca on public.master_opsi
for select to anon, authenticated
using (aktif or public.is_admin());

drop policy if exists master_opsi_tambah on public.master_opsi;
create policy master_opsi_tambah on public.master_opsi
for insert to authenticated
with check (public.is_admin());

drop policy if exists master_opsi_ubah on public.master_opsi;
create policy master_opsi_ubah on public.master_opsi
for update to authenticated
using (public.is_admin())
with check (public.is_admin());

drop policy if exists master_opsi_hapus on public.master_opsi;
create policy master_opsi_hapus on public.master_opsi
for delete to authenticated
using (public.is_admin());

-- ---------- Isi awal (aman diulang) ----------
insert into public.master_opsi (kategori, nama, urutan) values
    ('FAKULTAS', 'Fakultas Teknik & Informatika', 10),
    ('FAKULTAS', 'Fakultas Bisnis', 20),
    ('FAKULTAS', 'Fakultas Ilmu Komunikasi', 30),
    ('FAKULTAS', 'Fakultas Seni & Desain', 40),

    ('UNIT_KERJA', 'Kantin & Kafetaria', 10),
    ('UNIT_KERJA', 'Office Boy / Kebersihan', 20),
    ('UNIT_KERJA', 'Keuangan & Kasir', 30),
    ('UNIT_KERJA', 'Perpustakaan', 40),
    ('UNIT_KERJA', 'Administrasi Akademik', 50),
    ('UNIT_KERJA', 'Layanan Mahasiswa (Front Office)', 60),
    ('UNIT_KERJA', 'IT Support', 70),
    ('UNIT_KERJA', 'Teknisi & Pemeliharaan Gedung', 80),
    ('UNIT_KERJA', 'Laboratorium', 90),
    ('UNIT_KERJA', 'Keamanan & Parkir', 100),

    ('POS_SATPAM', 'Pos Gerbang Utama', 10),
    ('POS_SATPAM', 'Pos Parkiran Motor Barat', 20),
    ('POS_SATPAM', 'Pos Gedung Rektorat', 30),
    ('POS_SATPAM', 'Pos Fakultas Teknik & Informatika', 40),
    ('POS_SATPAM', 'Pos Perpustakaan', 50)
on conflict do nothing;

-- ---------- Ringkasan ----------
select kategori, count(*) as jumlah_aktif
  from public.master_opsi
 where aktif
 group by kategori
 order by kategori;
