-- ============================================================================
--  0047 - Percakapan "Audit akun" antara admin dan pengguna mana pun
--
--  Sebelumnya `conversations.report_id` wajib terisi, sehingga admin hanya bisa
--  mengobrol dengan pemilik laporan. Untuk mengaudit akun yang belum
--  terverifikasi, admin perlu memulai percakapan tanpa laporan.
--
--  Aturan:
--    * report_id boleh kosong HANYA untuk percakapan audit;
--    * satu percakapan audit per pasangan admin-pengguna (partial unique index);
--    * pembuatan percakapan lewat RPC `start_audit_conversation`, yang menolak
--      pemanggil selain ADMIN dan akun yang sedang diblokir;
--    * view `chat_threads` memakai LEFT JOIN dan memberi judul "Audit akun".
--
--  Jalankan setelah 0046. Aman dijalankan ulang.
-- ============================================================================

-- ---------- 1. report_id boleh kosong untuk audit ----------
alter table public.conversations
    alter column report_id drop not null;

alter table public.conversations
    add column if not exists jenis text not null default 'LAPORAN';

do $$
begin
    if not exists (
        select 1 from pg_constraint where conname = 'conversations_jenis_check'
    ) then
        alter table public.conversations
            add constraint conversations_jenis_check
            check (jenis in ('LAPORAN', 'AUDIT'));
    end if;
end;
$$;

-- Satu utas audit per pasangan (admin sebagai peer, pengguna sebagai owner).
create unique index if not exists conversations_audit_unik
    on public.conversations (owner_id, peer_id)
    where report_id is null;

-- ---------- 2. Buka percakapan audit ----------
create or replace function public.start_audit_conversation(p_user_id uuid)
returns uuid
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    v_admin uuid := auth.uid();
    v_id    uuid;
begin
    if v_admin is null then
        raise exception 'Harus masuk terlebih dahulu';
    end if;
    if not public.is_admin() then
        raise exception 'Hanya admin yang dapat memulai audit akun';
    end if;
    if p_user_id = v_admin then
        raise exception 'Tidak dapat mengaudit akun sendiri';
    end if;
    if not exists (select 1 from public.profiles where id = p_user_id) then
        raise exception 'Akun tidak ditemukan';
    end if;
    if exists (select 1 from public.profiles where id = p_user_id and is_banned) then
        raise exception 'Akun sedang diblokir';
    end if;

    select id into v_id
      from public.conversations
     where report_id is null
       and owner_id = p_user_id
       and peer_id = v_admin
     limit 1;

    if v_id is null then
        insert into public.conversations (report_id, owner_id, peer_id, jenis)
        values (null, p_user_id, v_admin, 'AUDIT')
        returning id into v_id;
    end if;

    return v_id;
end;
$$;

revoke all on function public.start_audit_conversation(uuid) from public;
grant execute on function public.start_audit_conversation(uuid) to authenticated;

-- ---------- 3. View utas: dukung laporan + audit ----------
create or replace view public.chat_threads
with (security_invoker = false) as
select
    c.id,
    c.report_id,
    c.owner_id,
    c.peer_id,
    coalesce(r.title, 'Audit akun')          as report_title,
    coalesce(r.type::text, 'AUDIT')           as report_type,
    case
        when c.owner_id = auth.uid() then peer_profile.full_name
        else owner_profile.full_name
    end                                       as partner_name,
    case
        when c.owner_id = auth.uid() then peer_profile.role::text
        else owner_profile.role::text
    end                                       as partner_role,
    lm.body                                   as last_message,
    c.last_message_at
from public.conversations c
left join public.reports r           on r.id = c.report_id
join public.profiles owner_profile   on owner_profile.id = c.owner_id
join public.profiles peer_profile    on peer_profile.id = c.peer_id
left join lateral (
    select m.body
    from public.messages m
    where m.conversation_id = c.id
    order by m.created_at desc
    limit 1
) lm on true
where c.owner_id = auth.uid()
   or c.peer_id = auth.uid()
   or public.is_staff();

grant select on public.chat_threads to authenticated;

-- ---------- 4. Verifikasi ----------
select 'kolom jenis percakapan' as cek,
       case when count(*) = 1 then 'OK' else 'BELUM' end as status
  from information_schema.columns
 where table_schema = 'public' and table_name = 'conversations' and column_name = 'jenis';

select 'RPC audit' as cek,
       case when count(*) = 1 then 'OK' else 'BELUM' end as status
  from pg_proc where proname = 'start_audit_conversation';
