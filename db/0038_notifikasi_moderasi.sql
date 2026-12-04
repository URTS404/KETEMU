-- ============================================================================
--  0038 - Notifikasi laporan temuan menunggu persetujuan petugas
--
--  Masalah (uji #1): setiap laporan temuan yang baru diunggah langsung
--  disiarkan ke semua pengguna lewat NEW_FOUND_ITEM, padahal laporan temuan
--  baru tampil di Beranda setelah petugas memverifikasinya (status berubah
--  dari DILAPORKAN). Akibatnya pengguna melihat notifikasi untuk barang yang
--  bahkan belum tentu diterima pos, dan tautannya bisa berujung halaman kosong.
--
--  Aturan visibilitas yang dipakai aplikasi (Report.isPublished):
--    * LOST  : langsung publik (kecuali diarsipkan / dihapus),
--    * FOUND : publik hanya bila status <> 'DILAPORKAN'.
--
--  Perubahan di migrasi ini:
--    1. Trigger insert (0016) hanya mengirim konfirmasi ke pengunggah.
--    2. Siaran NEW_FOUND_ITEM dipindah ke trigger UPDATE: status berubah dari
--       DILAPORKAN -> status lain, laporan tidak diarsipkan/dihapus.
--    3. POSSIBLE_MATCH tidak lagi dikirim untuk laporan temuan yang masih
--       DILAPORKAN; notifikasi pasangan dikirim bersamaan dengan siaran saat
--       laporan temuan disetujui. Pencatatan `matches` tetap dilakukan saat
--       insert supaya pasangan tidak hilang selama menunggu moderasi.
--    4. Siaran NEW_FOUND_ITEM / POSSIBLE_MATCH lama yang menunjuk laporan yang
--       masih DILAPORKAN, diarsipkan, atau dihapus dibersihkan.
--
--  Jalankan SETELAH 0016 (notifications) dan 0018 (matches). Aman dijalankan
--  ulang: fungsi ditimpa, trigger dibuat ulang, pembersihan bersifat idempoten.
-- ============================================================================

-- ---------- 1. Konfirmasi ke pengunggah saja (tanpa siaran) ----------
create or replace function public.notify_found_report()
returns trigger
language plpgsql
security definer
set search_path = public, auth
as $$
begin
    -- Konfirmasi untuk pengunggah: laporannya sudah masuk dan menunggu
    -- verifikasi petugas. Laporan milik sendiri tidak membocorkan apa pun.
    insert into public.notifications (recipient_id, actor_id, type, title, message, report_id)
    values (
        new.owner_id,
        new.owner_id,
        'FOUND_REPORT_CREATED',
        'Laporan barang temuan terkirim',
        'Terima kasih sudah menitipkan "' || new.title ||
            '". Petugas pos akan memverifikasinya.',
        new.id
    );

    -- Siaran NEW_FOUND_ITEM SENGAJA tidak lagi di sini: laporan temuan baru
    -- terbit setelah moderator menyetujuinya (lihat notify_found_published).
    return new;
end;
$$;

drop trigger if exists reports_notify_found on public.reports;
create trigger reports_notify_found
after insert on public.reports
for each row
when (new.type = 'FOUND' and new.deleted_at is null)
execute function public.notify_found_report();

-- ---------- 2. Siaran saat laporan temuan disetujui ----------
-- Dipanggil saat status keluar dari DILAPORKAN (alur moderasi:
-- AdminModerationViewModel.verifyAndForward -> confirmHandover ->
-- DISERAHKAN_KE_POS). Dipisah dari trigger insert agar isi notifikasi selalu
-- menunjuk laporan yang sudah boleh dilihat semua pengguna.
create or replace function public.notify_found_published()
returns trigger
language plpgsql
security definer
set search_path = public, auth
as $$
begin
    if new.type <> 'FOUND'
       or new.deleted_at is not null
       or new.is_archived then
        return new;
    end if;

    -- Siaran "barang temuan baru" ke pengguna lain. Satu baris per pengguna
    -- (bukan recipient_id NULL) supaya status "sudah dibaca" tetap terpisah.
    -- Penjaga `not exists` mencegah siaran ganda bila status sempat dimundurkan
    -- lalu disetujui lagi.
    insert into public.notifications (recipient_id, actor_id, type, title, message, report_id)
    select
        p.id,
        new.owner_id,
        'NEW_FOUND_ITEM',
        'Barang temuan baru: ' || new.title,
        'Ditemukan di ' || coalesce(nullif(new.last_seen_location, ''), 'lingkungan kampus') ||
            '. Buka detail untuk memeriksa apakah ini barang Anda.',
        new.id
      from public.profiles p
     where p.id <> new.owner_id
       and not exists (
            select 1 from public.notifications n
             where n.report_id = new.id
               and n.type = 'NEW_FOUND_ITEM'
               and n.recipient_id = p.id
       );

    -- Pemilik laporan kehilangan yang sudah lama dicocokkan dengan temuan ini
    -- baru diberi tahu sekarang, bukan saat laporan temuan masih menunggu.
    -- Pasangannya sudah dicatat trigger reports_auto_match sejak insert.
    insert into public.notifications (recipient_id, actor_id, type, title, message, report_id)
    select
        r.owner_id,
        new.owner_id,
        'POSSIBLE_MATCH',
        'Mungkin barangmu sudah ditemukan',
        'Ada laporan temuan "' || new.title ||
            '" yang cocok dengan laporan kehilangan Anda. Buka detail untuk memeriksa.',
        new.id
      from public.matches m
      join public.reports r on r.id = m.lost_report_id
     where m.found_report_id = new.id
       and r.owner_id <> new.owner_id
       and r.deleted_at is null
       and r.is_archived = false
       and not exists (
            select 1 from public.notifications n
             where n.report_id = new.id
               and n.type = 'POSSIBLE_MATCH'
               and n.recipient_id = r.owner_id
       );

    return new;
end;
$$;

drop trigger if exists reports_notify_published on public.reports;
create trigger reports_notify_published
after update of status on public.reports
for each row
when (old.status = 'DILAPORKAN' and new.status <> 'DILAPORKAN')
execute function public.notify_found_published();

-- ---------- 3. Pencocokan: catat pasangan, tahan notifikasi ----------
-- Sama dengan 0018, dengan dua perubahan:
--   * POSSIBLE_MATCH untuk laporan temuan yang baru masuk DITAHAN (dikirim
--     notify_found_published saat disetujui),
--   * POSSIBLE_MATCH hanya dikirim bila laporan seberang sudah publik.
-- Baris `matches` tetap dibuat apa pun status moderasinya supaya pasangan
-- tidak hilang saat laporan masih menunggu.
create or replace function public.match_opposite_reports()
returns trigger
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    candidate     record;
    notif_title   text;
    notif_message text;
begin
    -- Laporan yang diarsipkan/dihapus tidak layak dicocokkan.
    if new.deleted_at is not null or new.is_archived or new.category_id is null then
        return new;
    end if;

    for candidate in
        select o.id,
               o.owner_id,
               o.title,
               o.type,
               o.status
          from public.reports o
         where o.deleted_at is null
           and o.is_archived = false
           and o.id <> new.id
           and o.owner_id <> new.owner_id
           and o.type <> new.type
           and o.category_id = new.category_id
           and (
                public.report_title_tokens(o.title) && public.report_title_tokens(new.title)
                or (
                    new.latitude is not null
                    and o.latitude is not null
                    and public.report_distance_meters(
                            new.latitude, new.longitude, o.latitude, o.longitude
                        ) <= 250
                )
           )
    loop
        insert into public.matches (lost_report_id, found_report_id)
        values (
            case when new.type = 'LOST' then new.id else candidate.id end,
            case when new.type = 'FOUND' then new.id else candidate.id end
        )
        on conflict (lost_report_id, found_report_id) do nothing;

        -- FOUND hanya true bila baris benar-benar baru, sehingga notifikasi
        -- tidak terkirim ulang untuk pasangan yang sudah tercatat.
        if not found then
            continue;
        end if;

        -- Laporan temuan yang baru diunggah masih DILAPORKAN: jangan beri tahu
        -- siapa pun sebelum petugas menyetujuinya (lihat notify_found_published).
        if new.type = 'FOUND' then
            continue;
        end if;

        -- new.type = 'LOST': laporan hilang langsung publik, tetapi kandidat
        -- temuan bisa saja belum disetujui — jangan bocorkan.
        if candidate.status = 'DILAPORKAN' then
            continue;
        end if;

        notif_title := 'Laporan kehilangan cocok dengan temuanmu';
        notif_message := 'Laporan kehilangan "' || new.title ||
            '" cocok dengan barang temuan Anda. Buka detail untuk memverifikasi.';

        insert into public.notifications (recipient_id, actor_id, type, title, message, report_id)
        values (
            candidate.owner_id,
            new.owner_id,
            'POSSIBLE_MATCH',
            notif_title,
            notif_message,
            new.id
        );
    end loop;

    return new;
end;
$$;

drop trigger if exists reports_auto_match on public.reports;
create trigger reports_auto_match
after insert on public.reports
for each row
when (new.deleted_at is null and not new.is_archived and new.category_id is not null)
execute function public.match_opposite_reports();

-- ---------- 4. Bersihkan siaran yang sudah terlanjur bocor ----------
-- Kotak masuk yang sudah telanjur menerima siaran untuk laporan yang masih
-- menunggu moderasi (atau sudah diarsipkan/dihapus) dibuang. Notifikasi
-- konfirmasi milik pengunggah (FOUND_REPORT_CREATED) tidak disentuh.
delete from public.notifications n
 using public.reports r
 where n.report_id = r.id
   and (
        (n.type = 'NEW_FOUND_ITEM'
         and (r.status = 'DILAPORKAN' or r.is_archived or r.deleted_at is not null))
        or
        (n.type = 'POSSIBLE_MATCH'
         and r.type = 'FOUND'
         and (r.status = 'DILAPORKAN' or r.is_archived or r.deleted_at is not null))
   );

-- ---------- Verifikasi ----------
select 'trigger reports_notify_found' as cek,
       case when count(*) = 1 then 'OK' else 'BELUM' end as status
  from pg_trigger where tgname = 'reports_notify_found'
union all
select 'trigger reports_notify_published',
       case when count(*) = 1 then 'OK' else 'BELUM' end
  from pg_trigger where tgname = 'reports_notify_published'
union all
select 'trigger reports_auto_match',
       case when count(*) = 1 then 'OK' else 'BELUM' end
  from pg_trigger where tgname = 'reports_auto_match'
union all
select 'sisa siaran untuk laporan belum disetujui',
       count(*)::text
  from public.notifications n
  join public.reports r on r.id = n.report_id
 where n.type in ('NEW_FOUND_ITEM', 'POSSIBLE_MATCH')
   and r.type = 'FOUND'
   and (r.status = 'DILAPORKAN' or r.is_archived or r.deleted_at is not null);
