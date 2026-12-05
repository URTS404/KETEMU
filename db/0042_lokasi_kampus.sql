-- ============================================================================
--  0042 - Master lokasi kampus + usulan lokasi dari pengguna
--
--  Masalah: lokasi barang diketik bebas, sehingga statistik terpecah
--  ("Gedung c" vs "Gedung c 1010") dan pengguna bisa menulis lokasi yang tidak
--  ada di kampus. Keputusan user (4 Des 2026): lokasi dipilih dari dropdown
--  untuk laporan hilang maupun temuan; pengguna boleh mengusulkan lokasi baru,
--  tetapi yang menambah/menyetujui hanya ADMIN (satpam tidak — tugasnya hanya
--  ACC barang hilang).
--
--  Isi berkas:
--    1. Tabel public.locations (id slug, nama, gedung, aktif).
--    2. Seed dari lokasi teks yang sudah dipakai laporan (supaya laporan lama
--       tetap punya padanan di dropdown).
--    3. Tabel public.location_suggestions + RLS (usul siapa saja, putuskan
--       admin).
--    4. Trigger notifikasi ke ADMIN saat usulan masuk.
--
--  Jalankan SETELAH 0002 (is_admin), 0035/0036b, 0041. Aman dijalankan ulang.
-- ============================================================================

-- ---------- 1. Master lokasi ----------
create table if not exists public.locations (
    id         text primary key,
    name       text not null,
    building   text not null default '',
    aktif      boolean not null default true,
    created_by uuid references public.profiles (id) on delete set null,
    created_at timestamptz not null default now()
);

comment on table public.locations is
    'Master lokasi kampus untuk dropdown laporan (db/0042). Hanya admin yang boleh menulis.';

create unique index if not exists locations_name_unique
    on public.locations (lower(name));

alter table public.locations enable row level security;

drop policy if exists locations_select on public.locations;
create policy locations_select on public.locations
for select to authenticated using (true);

drop policy if exists locations_admin_write on public.locations;
create policy locations_admin_write on public.locations
for all to authenticated
using (public.is_admin())
with check (public.is_admin());

-- ---------- 2. Seed dari lokasi teks yang sudah ada ----------
-- Id dibuat deterministik dari nama (huruf besar, non-alfanumerik -> _), dengan
-- akhiran _2, _3 bila bentrok, supaya aman dijalankan ulang.
insert into public.locations (id, name, building)
select kandidat.id, kandidat.nama, ''
  from (
        select
            nama,
            case
                when row_number() over (partition by upper(regexp_replace(nama, '[^A-Za-z0-9]+', '_', 'g'))
                    order by nama) = 1
                then upper(regexp_replace(nama, '[^A-Za-z0-9]+', '_', 'g'))
                else upper(regexp_replace(nama, '[^A-Za-z0-9]+', '_', 'g')) || '_' ||
                     row_number() over (partition by upper(regexp_replace(nama, '[^A-Za-z0-9]+', '_', 'g'))
                         order by nama)
            end as id
          from (
                select distinct btrim(last_seen_location) as nama
                  from public.reports
                 where btrim(coalesce(last_seen_location, '')) <> ''
                   and deleted_at is null
               ) s
       ) kandidat
 where not exists (select 1 from public.locations l where lower(l.name) = lower(kandidat.nama))
   and not exists (select 1 from public.locations l where l.id = kandidat.id)
on conflict (id) do nothing;

-- ---------- 3. Usulan lokasi ----------
create table if not exists public.location_suggestions (
    id          uuid primary key default gen_random_uuid(),
    name        text not null,
    building    text not null default '',
    proposed_by uuid not null references public.profiles (id) on delete cascade,
    status      text not null default 'MENUNGGU'
        check (status in ('MENUNGGU', 'DISETUJUI', 'DITOLAK')),
    decision_note text,
    created_at  timestamptz not null default now(),
    decided_at  timestamptz,
    decided_by  uuid references public.profiles (id) on delete set null
);

comment on table public.location_suggestions is
    'Usulan lokasi baru dari pengguna; hanya ADMIN yang memutuskan (db/0042).';

-- Satu usulan aktif per nama lokasi: mencegah antrean penuh usulan kembar.
create unique index if not exists location_suggestions_one_pending
    on public.location_suggestions (lower(btrim(name)))
    where status = 'MENUNGGU';

alter table public.location_suggestions enable row level security;

-- Pengusul melihat usulannya; admin melihat semua. Satpam tidak memutuskan.
drop policy if exists location_suggestions_select on public.location_suggestions;
create policy location_suggestions_select on public.location_suggestions
for select to authenticated
using (proposed_by = auth.uid() or public.is_admin());

drop policy if exists location_suggestions_insert_own on public.location_suggestions;
create policy location_suggestions_insert_own on public.location_suggestions
for insert to authenticated
with check (proposed_by = auth.uid() and status = 'MENUNGGU');

drop policy if exists location_suggestions_decide_admin on public.location_suggestions;
create policy location_suggestions_decide_admin on public.location_suggestions
for update to authenticated
using (public.is_admin())
with check (public.is_admin());

-- ---------- 4. Beri tahu admin saat ada usulan ----------
create or replace function public.notify_location_suggestion()
returns trigger
language plpgsql
security definer
set search_path = public, auth
as $$
begin
    insert into public.notifications (recipient_id, actor_id, type, title, message, report_id)
    select
        p.id,
        new.proposed_by,
        'REPORT_STATUS_CHANGED',
        'Usulan lokasi baru',
        'Pengguna mengusulkan lokasi "' || new.name || '". Tinjau di Panel → Lokasi barang.',
        null
      from public.profiles p
     where p.role = 'ADMIN'
       and p.id <> new.proposed_by;
    return new;
end;
$$;

drop trigger if exists location_suggestions_notify on public.location_suggestions;
create trigger location_suggestions_notify
after insert on public.location_suggestions
for each row
when (new.status = 'MENUNGGU')
execute function public.notify_location_suggestion();

-- ---------- Verifikasi ----------
-- select id, name, building, aktif from public.locations order by name limit 10;
-- select name, status from public.location_suggestions order by created_at desc limit 5;
