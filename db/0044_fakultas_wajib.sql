-- ============================================================================
--  0044 - Fakultas wajib untuk akun mahasiswa/dosen
--
--  Keputusan user (4 Des 2026): fakultas ternyata belum wajib, padahal dipakai
--  untuk statistik per fakultas dan sasaran pengumuman. Formulir pendaftaran
--  sudah memvalidasi di klien; migrasi ini menegakkannya di server.
--
--  Catatan penting:
--    * Constraint dipasang NOT VALID supaya akun lama yang belum punya fakultas
--      tidak menggagalkan migrasi. Baris baru/updated tetap diperiksa.
--    * Akun lama akan diminta melengkapi fakultas saat login (dialog di app).
--    * Staf/satpam/admin tidak diminta: identitas mereka unit kerja/pos.
--
--  Jalankan SETELAH 0035/0036b. Aman dijalankan ulang.
-- ============================================================================

do $$
begin
    if not exists (
        select 1 from pg_constraint
         where conname = 'profiles_fakultas_wajib'
           and conrelid = 'public.profiles'::regclass
    ) then
        alter table public.profiles
            add constraint profiles_fakultas_wajib
            check (
                role not in ('USER', 'DOSEN')
                or btrim(coalesce(fakultas, '')) <> ''
            ) not valid;
    end if;
end;
$$;

comment on constraint profiles_fakultas_wajib on public.profiles is
    'Mahasiswa/dosen wajib punya fakultas; dipasang NOT VALID agar akun lama tetap bisa login dan melengkapi (0044).';

-- Verifikasi: akun yang masih kosong (harus dilengkapi lewat dialog aplikasi)
-- select email, role from public.profiles
--  where role in ('USER','DOSEN') and btrim(coalesce(fakultas,'')) = '';
