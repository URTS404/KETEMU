-- ============================================================================
--  0045 - Alasan blokir akun + status akun untuk pengguna yang sedang login
--
--  Sebelumnya `profiles.is_banned` hanya boolean: pengguna yang diblokir tidak
--  tahu alasannya, dan aplikasi hanya bisa menampilkan pesan umum. Sesuai
--  permintaan, admin wajib menulis alasan saat memblokir dan alasan itu
--  ditampilkan di layar khusus "Akun diblokir".
--
--  Kolom sensitif hanya boleh diubah ADMIN. Trigger 0011 diperbarui supaya
--  pengguna biasa tidak bisa menulis/menghapus alasan blokir miliknya sendiri
--  (is_banned sudah dikunci di sana, tetapi kolom baru belum).
--
--  `my_account_status()` tetap SECURITY DEFINER karena policy RESTRICTIVE
--  0011 menyembunyikan baris profil milik akun terblokir dari SELECT biasa.
--
--  Jalankan setelah 0044. Aman dijalankan ulang.
-- ============================================================================

-- ---------- 1. Kolom alasan & jejak blokir ----------
alter table public.profiles
    add column if not exists banned_reason text,
    add column if not exists banned_at     timestamptz,
    add column if not exists banned_by     uuid references public.profiles (id) on delete set null;

-- ---------- 2. Kunci kolom blokir dari pengguna biasa ----------
create or replace function public.guard_profile_columns()
returns trigger
language plpgsql
security definer
set search_path = public, auth
as $$
begin
    -- Operasi dari SQL Editor / service role tidak punya auth.uid(): biarkan,
    -- supaya admin tetap bisa menaikkan peran secara manual.
    if auth.uid() is not null and not public.is_admin() then
        new.role        := old.role;
        new.is_verified := old.is_verified;
        new.reputation  := old.reputation;
        new.is_banned   := old.is_banned;
        new.banned_reason := old.banned_reason;
        new.banned_at     := old.banned_at;
        new.banned_by     := old.banned_by;
    end if;
    return new;
end;
$$;

drop trigger if exists profiles_guard_columns on public.profiles;
create trigger profiles_guard_columns
before update on public.profiles
for each row execute function public.guard_profile_columns();

-- ---------- 3. Status akun untuk pemilik sesi ----------
-- Mengembalikan hanya data milik pemanggil; tidak membocorkan akun lain.
create or replace function public.my_account_status()
returns jsonb
language sql
stable
security definer
set search_path = public
as $$
    select coalesce(
        (
            select jsonb_build_object(
                'is_banned',     p.is_banned,
                'is_verified',   p.is_verified,
                'banned_reason', p.banned_reason,
                'role',          p.role::text
            )
            from public.profiles p
            where p.id = auth.uid()
        ),
        jsonb_build_object('is_banned', false, 'is_verified', false, 'banned_reason', null, 'role', null)
    );
$$;

revoke all on function public.my_account_status() from public;
grant execute on function public.my_account_status() to authenticated;

-- ---------- 4. Verifikasi ----------
select 'kolom alasan blokir' as cek,
       case when count(*) = 3 then 'OK' else 'BELUM' end as status
  from information_schema.columns
 where table_schema = 'public' and table_name = 'profiles'
   and column_name in ('banned_reason', 'banned_at', 'banned_by');

select 'fungsi my_account_status' as cek,
       case when count(*) = 1 then 'OK' else 'BELUM' end as status
  from pg_proc where proname = 'my_account_status';
