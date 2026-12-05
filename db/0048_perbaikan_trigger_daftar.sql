-- ============================================================================
--  0048 - Perbaikan trigger pendaftaran: fakultas, HP, unit kerja ikut tersimpan
--
--  Temuan saat pengujian: setelah db/0044 memasang constraint
--  `profiles_fakultas_wajib`, SEMUA pendaftaran baru gagal 500 karena
--  handle_new_user() hanya menyalin id/nama/email/NIM — fakultas dari metadata
--  pendaftaran tidak pernah masuk, sehingga baris USER baru melanggar constraint.
--
--  Perbaikan: salin phone, fakultas, dan pekerjaan dari raw_user_meta_data.
--  Peran hanya boleh USER/DOSEN/STAFF dari metadata; ADMIN/SATPAM tidak boleh
--  dibuat lewat pendaftaran mandiri.
--
--  Jalankan setelah 0047. Aman dijalankan ulang.
-- ============================================================================

create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer set search_path = public
as $$
declare
    v_role public.user_role;
begin
    v_role := case upper(coalesce(new.raw_user_meta_data ->> 'role', 'USER'))
        when 'DOSEN' then 'DOSEN'::public.user_role
        when 'STAFF' then 'STAFF'::public.user_role
        else 'USER'::public.user_role
    end;

    insert into public.profiles (
        id, full_name, email, nim_nidn, phone, role, is_verified, fakultas, pekerjaan
    )
    values (
        new.id,
        coalesce(new.raw_user_meta_data ->> 'full_name', split_part(new.email, '@', 1)),
        new.email,
        new.raw_user_meta_data ->> 'nim_nidn',
        nullif(btrim(coalesce(new.raw_user_meta_data ->> 'phone', '')), ''),
        v_role,
        true,
        nullif(btrim(coalesce(new.raw_user_meta_data ->> 'fakultas', '')), ''),
        nullif(btrim(coalesce(new.raw_user_meta_data ->> 'pekerjaan', '')), '')
    )
    on conflict (id) do nothing;
    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
after insert on auth.users
for each row execute function public.handle_new_user();

-- Verifikasi
select 'trigger pendaftaran' as cek,
       case when count(*) = 1 then 'OK' else 'BELUM' end as status
  from pg_trigger where tgname = 'on_auth_user_created';
