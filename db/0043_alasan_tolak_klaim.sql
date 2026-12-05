-- ============================================================================
--  0043 - Kode alasan penolakan klaim
--
--  Keputusan user (4 Des 2026): pemilik barang harus tahu MENGAPA klaimnya
--  ditolak. Sebelumnya petugas hanya bisa menulis catatan bebas (decision_note)
--  sehingga alasannya tidak konsisten dan sulit diringkas.
--
--  Isi berkas:
--    1. Kolom claims.reject_code (kode tetap, mis. BUKTI_KURANG).
--    2. Catatan bebas tetap dipakai sebagai penjelasan tambahan.
--
--  Jalankan SETELAH 0001, 0002, 0033. Aman dijalankan ulang.
-- ============================================================================

alter table public.claims
    add column if not exists reject_code text;

comment on column public.claims.reject_code is
    'Kode alasan penolakan klaim (0043); catatan bebas tetap di decision_note.';

-- Verifikasi:
-- select id, status, reject_code, decision_note from public.claims
--  where status = 'DITOLAK' order by decided_at desc limit 5;
