-- ============================================================================
--  0049 - Pulihkan pendaftaran satpam + kode 10 karakter
--
--  Temuan uji: db/0048 menulis ulang handle_new_user() tetapi menghapus cabang
--  SATPAM dari db/0035. Akibatnya:
--    * pendaftaran satpam dengan kode admin tidak lagi divalidasi,
--    * peran SATPAM jatuh menjadi USER,
--    * kode tidak pernah ditandai terpakai.
--  Selain itu generator kunci staf lama (random_staff_code) menghasilkan 8
--  karakter, sementara layar daftar satpam mewajibkan 10 karakter.
--
--  Perbaikan:
--    1. handle_new_user(): domain kampus + validasi kode_satpam + peran
--       USER/DOSEN/STAFF/SATPAM + fakultas/HP/pekerjaan + auto-verifikasi.
--    2. random_staff_code(): 10 karakter (kunci staf lama tetap sah).
--    3. generate_staff_keys() tetap menghapus kunci lama yang belum terpakai.
--
--  Aman dijalankan ulang. Jalankan setelah 0048.
-- ============================================================================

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

    -- Satpam hanya boleh mendaftar memakai kode 10 karakter yang dibuat admin.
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

    insert into public.profiles (
        id, email, full_name, nim_nidn, phone, role,
        is_verified, fakultas, pekerjaan
    )
    values (
        new.id,
        new.email,
        coalesce(new.raw_user_meta_data ->> 'full_name', split_part(coalesce(new.email, ''), '@', 1)),
        new.raw_user_meta_data ->> 'nim_nidn',
        nullif(btrim(coalesce(new.raw_user_meta_data ->> 'phone', '')), ''),
        assigned_role,
        true,
        nullif(btrim(coalesce(new.raw_user_meta_data ->> 'fakultas', '')), ''),
        nullif(btrim(coalesce(new.raw_user_meta_data ->> 'pekerjaan', '')), '')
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

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
after insert on auth.users
for each row execute function public.handle_new_user();

-- Kunci staf lama tetap 8 karakter; mulai sekarang 10 agar seragam dengan
-- layar pendaftaran satpam dan tidak ada kode yang ditolak validasi klien.
create or replace function public.random_staff_code()
returns text
language sql
volatile
as $$
    select upper(substr(md5(random()::text || clock_timestamp()::text), 1, 10));
$$;

-- 2b. Pembuat kode satpam: perbaiki nama variabel `code` yang bentrok dengan
--     kolom tabel (runtime 42702 "column reference code is ambiguous").
create or replace function public.buat_kode_satpam(p_jumlah integer default 1, p_unit text default null)
returns table (code text)
language plpgsql
security definer
set search_path = public
as $$
#variable_conflict use_variable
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

    -- Kode lama yang belum terpakai diganti agar daftar tidak menumpuk.
    delete from public.kode_satpam
     where aktif and profile_id is null;

    while i < p_jumlah loop
        -- 10 karakter tanpa huruf/angka yang mudah tertukar (0/o, 1/l/i).
        select string_agg(substr('abcdefghjkmnpqrstuvwxyz23456789',
                                 (floor(random() * 30) + 1)::int, 1), '')
          into v_code
          from generate_series(1, 10);

        insert into public.kode_satpam (code, unit, created_by)
        values (v_code, p_unit, auth.uid())
        on conflict do nothing;

        if found then
            code := v_code;
            return next;
            i := i + 1;
        end if;
    end loop;
end;
$$;

grant execute on function public.buat_kode_satpam(integer, text) to authenticated;

select 'trigger pendaftaran' as cek,
       case when count(*) = 1 then 'OK' else 'BELUM' end as status
  from pg_trigger where tgname = 'on_auth_user_created';

select 'kode satpam aktif' as cek, count(*) as jumlah
  from public.kode_satpam where aktif;
