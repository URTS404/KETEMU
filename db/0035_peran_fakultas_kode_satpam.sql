-- ============================================================================
--  0035 - Peran baru (DOSEN, SATPAM), fakultas/pekerjaan, dan kode satpam
--
--  Perubahan:
--    1. enum user_role += 'DOSEN', 'SATPAM'
--       USER   = mahasiswa
--       DOSEN  = tenaga pendidik
--       STAFF  = tenaga kependidikan (kantin, OB, keuangan, perpustakaan, ...)
--       SATPAM = petugas keamanan / pos lost & found (verifikator klaim)
--       ADMIN  = pengelola sistem
--    2. profiles += fakultas (mahasiswa/dosen), pekerjaan (staf)
--    3. handle_new_user: menyalin role/fakultas/pekerjaan dari metadata
--       pendaftaran, dan menerima domain satpam.umn.ac.id untuk akun satpam.
--    4. kode_satpam: kode 10 karakter yang dibuat admin. Satpam mendaftar
--       dengan kode ini; email akunnya diturunkan dari kode sehingga tidak
--       perlu email kampus.
--    5. RPC buat_kode_satpam (admin) dan cek_kode_satpam (publik, read-only).
--
--  Aman dijalankan berulang (idempotent).
--  PENTING: `alter type ... add value` tidak boleh berada dalam transaksi yang
--  sama dengan pemakaian nilai barunya, jadi berkas ini sengaja TANPA begin/commit.
-- ============================================================================

alter type public.user_role add value if not exists 'DOSEN';
alter type public.user_role add value if not exists 'SATPAM';

alter table public.profiles add column if not exists fakultas  text;
alter table public.profiles add column if not exists pekerjaan text;

-- ---------- 1. Trigger pendaftaran ----------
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
    -- Tolak akun di luar domain kampus. Domain satpam dipakai akun yang
    -- dibuat lewat kode admin (tidak punya email kampus).
    if email_domain not in ('umn.ac.id', 'student.umn.ac.id', 'satpam.umn.ac.id') then
        raise exception 'Email harus memakai domain kampus UMN (@umn.ac.id, @student.umn.ac.id, atau @satpam.umn.ac.id)';
    end if;

    -- Peran dari formulir pendaftaran; nilai tak dikenal jatuh ke USER.
    if meta_role in ('DOSEN', 'STAFF', 'USER') then
        assigned_role := meta_role::public.user_role;
    end if;

    -- Satpam hanya boleh mendaftar memakai kode yang dibuat admin.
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

    -- Jalur lama: admin menyiapkan kunci staf untuk email tertentu.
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

    -- Tandai kode satpam sudah terpakai.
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

-- ---------- 2. Tabel kode satpam ----------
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

-- ---------- 3. Pembuat kode (khusus ADMIN) ----------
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
        -- 10 karakter tanpa huruf/angka yang mudah tertukar (0/o, 1/l/i).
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

-- ---------- 4. Pemeriksa kode (dipakai layar daftar satpam) ----------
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

-- ---------- 5. Satpam ikut dianggap petugas di tingkat database ----------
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

-- ---------- 6. Ringkasan ----------
select role, count(*) as jumlah from public.profiles group by role order by role;
