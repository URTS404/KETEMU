-- ============================================================================
--  0041 - Pengajuan "Barang sudah ketemu" harus diverifikasi petugas
--
--  Masalah: pemilik laporan HILANG dapat menutup laporannya sendiri (policy
--  reports_update mengizinkan owner mengubah seluruh kolom, termasuk status),
--  padahal laporan palsu / klaim sendiri berulang menghabiskan kuota Supabase
--  dan mengotori statistik pemulihan.
--
--  Alur yang diminta user (4 Des 2026):
--    pemilik menekan "Barang sudah ketemu" -> pengajuan tersimpan sebagai
--    MENUNGGU -> satpam/admin memeriksa bukti (lewat chat) -> DISETUJUI
--    (laporan menjadi SELESAI_DIKLAIM + resolved_at) atau DITOLAK dengan
--    alasan yang terlihat pemilik.
--
--  Isi berkas:
--    1. Kolom reports.resolved_at.
--    2. Penjaga: status laporan hanya boleh diubah petugas.
--    3. Tabel public.report_resolutions (satu pengajuan aktif per laporan).
--    4. RLS: pemilik mengajukan/ melihat miliknya; petugas memutuskan.
--    5. Trigger: beri tahu petugas saat pengajuan masuk; saat diputuskan,
--       tutup laporan (bila disetujui) dan beri tahu pemilik.
--
--  Jalankan SETELAH 0001, 0002, 0016, 0035/0036b (is_staff), 0038, 0040.
--  Aman dijalankan ulang.
-- ============================================================================

-- ---------- 1. Penanda laporan benar-benar tuntas ----------
alter table public.reports
    add column if not exists resolved_at timestamptz;

comment on column public.reports.resolved_at is
    'Waktu laporan dinyatakan tuntas setelah pengajuan "sudah ketemu" disetujui petugas (0041).';

-- ---------- 2. Status laporan hanya boleh diubah petugas ----------
-- Tanpa penjaga ini, pemilik bisa langsung PATCH reports.status = SELESAI_DIKLAIM
-- lewat API dan melewati antrean verifikasi.
create or replace function public.guard_report_status_change()
returns trigger
language plpgsql
security definer
set search_path = public, auth
as $$
begin
    if new.status is distinct from old.status and not public.is_staff() then
        raise exception 'status laporan hanya boleh diubah petugas pos'
            using errcode = '42501';
    end if;
    return new;
end;
$$;

drop trigger if exists reports_guard_status on public.reports;
create trigger reports_guard_status
before update on public.reports
for each row
execute function public.guard_report_status_change();

-- ---------- 3. Tabel pengajuan ----------
create table if not exists public.report_resolutions (
    id            uuid primary key default gen_random_uuid(),
    report_id     uuid not null references public.reports (id) on delete cascade,
    requested_by  uuid not null references public.profiles (id) on delete cascade,
    status        text not null default 'MENUNGGU'
        check (status in ('MENUNGGU', 'DISETUJUI', 'DITOLAK')),
    -- Keterangan dari pemilik ("ketemu di kelas X, sudah saya ambil ...").
    note          text,
    -- Alasan keputusan petugas; wajib terlihat pemilik saat ditolak.
    decision_note text,
    created_at    timestamptz not null default now(),
    decided_at    timestamptz,
    decided_by    uuid references public.profiles (id) on delete set null
);

comment on table public.report_resolutions is
    'Pengajuan "barang sudah ketemu" oleh pemilik laporan; wajib disetujui petugas (0041).';

-- Satu pengajuan aktif (MENUNGGU) per laporan: menutup celah spam pengajuan.
create unique index if not exists report_resolutions_one_pending
    on public.report_resolutions (report_id)
    where status = 'MENUNGGU';

create index if not exists report_resolutions_pending_idx
    on public.report_resolutions (created_at desc)
    where status = 'MENUNGGU';

alter table public.report_resolutions enable row level security;

drop policy if exists report_resolutions_select on public.report_resolutions;
create policy report_resolutions_select on public.report_resolutions
for select to authenticated
using (requested_by = auth.uid() or public.is_staff());

-- Pemilik hanya boleh mengajukan untuk laporannya sendiri yang masih terbuka.
drop policy if exists report_resolutions_insert_own on public.report_resolutions;
create policy report_resolutions_insert_own on public.report_resolutions
for insert to authenticated
with check (
    requested_by = auth.uid()
    and status = 'MENUNGGU'
    and exists (
        select 1 from public.reports r
         where r.id = report_id
           and r.owner_id = auth.uid()
           and r.deleted_at is null
           and r.type = 'LOST'
           and r.status <> 'SELESAI_DIKLAIM'
    )
);

-- Hanya petugas yang memutuskan, dan tidak boleh mengubah isi pengajuan.
drop policy if exists report_resolutions_decide_staff on public.report_resolutions;
create policy report_resolutions_decide_staff on public.report_resolutions
for update to authenticated
using (public.is_staff())
with check (public.is_staff());

-- Pemilik boleh membatalkan pengajuannya sendiri selama masih MENUNGGU.
drop policy if exists report_resolutions_cancel_own on public.report_resolutions;
create policy report_resolutions_cancel_own on public.report_resolutions
for delete to authenticated
using (requested_by = auth.uid() and status = 'MENUNGGU');

-- ---------- 4. Beri tahu petugas saat pengajuan masuk ----------
create or replace function public.notify_resolution_requested()
returns trigger
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    v_title text;
begin
    select r.title into v_title from public.reports r where r.id = new.report_id;

    insert into public.notifications (recipient_id, actor_id, type, title, message, report_id)
    select
        p.id,
        new.requested_by,
        'REPORT_STATUS_CHANGED',
        'Pengajuan "sudah ketemu" menunggu verifikasi',
        'Pemilik laporan "' || coalesce(v_title, 'tanpa judul') ||
            '" menyatakan barangnya sudah ketemu. Periksa bukti di chat sebelum menyetujui.',
        new.report_id
      from public.profiles p
     where p.role in ('SATPAM', 'ADMIN')
       and p.id <> new.requested_by;
    return new;
end;
$$;

drop trigger if exists report_resolutions_notify on public.report_resolutions;
create trigger report_resolutions_notify
after insert on public.report_resolutions
for each row
when (new.status = 'MENUNGGU')
execute function public.notify_resolution_requested();

-- ---------- 5. Keputusan petugas -> tutup laporan + beri tahu pemilik ----------
create or replace function public.apply_resolution_decision()
returns trigger
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    v_judul text;
begin
    if new.status = old.status then
        return new;
    end if;
    if new.status not in ('DISETUJUI', 'DITOLAK') then
        return new;
    end if;

    select r.title into v_judul from public.reports r where r.id = new.report_id;

    if new.status = 'DISETUJUI' then
        update public.reports
           set status = 'SELESAI_DIKLAIM',
               resolved_at = now(),
               updated_at = now()
         where id = new.report_id
           and status <> 'SELESAI_DIKLAIM';

        insert into public.notifications (recipient_id, actor_id, type, title, message, report_id)
        values (
            new.requested_by,
            new.decided_by,
            'REPORT_STATUS_CHANGED',
            'Pengajuan "sudah ketemu" disetujui',
            'Petugas sudah memverifikasi. Laporan "' || coalesce(v_judul, 'tanpa judul') ||
                '" ditutup sebagai selesai.',
            new.report_id
        );
    else
        insert into public.notifications (recipient_id, actor_id, type, title, message, report_id)
        values (
            new.requested_by,
            new.decided_by,
            'REPORT_STATUS_CHANGED',
            'Pengajuan "sudah ketemu" ditolak',
            coalesce(nullif(btrim(new.decision_note), ''),
                'Petugas belum bisa memverifikasi. Silakan lengkapi bukti lewat chat.'),
            new.report_id
        );
    end if;

    return new;
end;
$$;

drop trigger if exists report_resolutions_apply on public.report_resolutions;
create trigger report_resolutions_apply
after update on public.report_resolutions
for each row
execute function public.apply_resolution_decision();

-- ---------- Verifikasi ----------
-- select id, report_id, status, created_at from public.report_resolutions
--  order by created_at desc limit 5;
