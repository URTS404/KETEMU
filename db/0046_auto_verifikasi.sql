-- ============================================================================
--  0046 - Verifikasi otomatis akun baru + batas akun belum terverifikasi
--
--  Keputusan produk:
--    * setiap akun yang dibuat otomatis berstatus "sudah diverifikasi";
--    * admin tetap bisa menurunkan status (mis. akun terlihat anomali) dan
--      mengauditnya lewat chat, lalu mengembalikan verifikasi atau memblokir;
--    * akun belum terverifikasi hanya dilarang MEMBUAT laporan dan MENGAJUKAN
--      klaim; membaca Beranda dan chat tetap boleh.
--
--  Penjagaan klien ada di layar Buat Laporan/Detail, tetapi server juga
--  menolak lewat trigger supaya aturan tidak bisa dilewati dengan memanggil
--  PostgREST langsung.
--
--  Jalankan setelah 0045. Aman dijalankan ulang.
-- ============================================================================

-- ---------- 1. Akun baru langsung terverifikasi ----------
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer set search_path = public
as $$
begin
    insert into public.profiles (id, full_name, email, nim_nidn, role, is_verified)
    values (
        new.id,
        coalesce(new.raw_user_meta_data ->> 'full_name', split_part(new.email, '@', 1)),
        new.email,
        new.raw_user_meta_data ->> 'nim_nidn',
        'USER',
        true
    )
    on conflict (id) do nothing;
    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
after insert on auth.users
for each row execute function public.handle_new_user();

-- Akun lama yang belum terverifikasi ikut diselaraskan (kecuali yang diblokir;
-- status blokir tetap menang).
update public.profiles
   set is_verified = true
 where is_verified = false
   and is_banned = false;

-- ---------- 2. Penjaga: belum terverifikasi tidak boleh membuat laporan ----------
create or replace function public.wajib_terverifikasi_laporan()
returns trigger
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    v_role   public.user_role;
    v_verif  boolean;
begin
    select role, is_verified into v_role, v_verif
      from public.profiles
     where id = new.owner_id;

    -- Staf/petugas/admin dikecualikan: identitas mereka unit/pos, bukan akun
    -- mahasiswa yang perlu diverifikasi kampus.
    if v_role in ('USER', 'DOSEN') and coalesce(v_verif, false) = false then
        raise exception 'Akun belum diverifikasi. Hubungi admin KETEMU untuk verifikasi.'
            using errcode = '42501';
    end if;
    return new;
end;
$$;

drop trigger if exists reports_wajib_terverifikasi on public.reports;
create trigger reports_wajib_terverifikasi
before insert on public.reports
for each row execute function public.wajib_terverifikasi_laporan();

-- ---------- 3. Penjaga: belum terverifikasi tidak boleh mengajukan klaim ----------
create or replace function public.wajib_terverifikasi_klaim()
returns trigger
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    v_role   public.user_role;
    v_verif  boolean;
begin
    select role, is_verified into v_role, v_verif
      from public.profiles
     where id = new.claimant_id;

    if v_role in ('USER', 'DOSEN') and coalesce(v_verif, false) = false then
        raise exception 'Akun belum diverifikasi. Hubungi admin KETEMU untuk verifikasi.'
            using errcode = '42501';
    end if;
    return new;
end;
$$;

drop trigger if exists claims_wajib_terverifikasi on public.claims;
create trigger claims_wajib_terverifikasi
before insert on public.claims
for each row execute function public.wajib_terverifikasi_klaim();

-- ---------- 4. Verifikasi ----------
select 'akun lama terverifikasi' as cek,
       count(*) filter (where is_verified and not is_banned) as jumlah
  from public.profiles;

select 'trigger verifikasi' as cek,
       case when count(*) = 2 then 'OK' else 'BELUM' end as status
  from pg_trigger
 where tgname in ('reports_wajib_terverifikasi', 'claims_wajib_terverifikasi');
