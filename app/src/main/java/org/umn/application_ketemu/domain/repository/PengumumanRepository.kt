package org.umn.application_ketemu.domain.repository

import org.umn.application_ketemu.domain.model.Pengumuman

/** Akses tabel `announcements`. */
interface PengumumanRepository {

    /** Pengumuman terbaru lebih dulu. */
    suspend fun daftar(): List<Pengumuman>

    /** Kirim pengumuman baru; hanya admin yang diizinkan server. */
    suspend fun kirim(pengumuman: Pengumuman): Result<Unit>

    /**
     * Id pengumuman yang sudah ditandai dibaca oleh pengguna aktif
     * (tabel `announcement_reads`, db/0057).
     *
     * Default kosong untuk mode lokal/fake test; Supabase menimpa dengan
     * query RLS (hanya baris milik pengguna sendiri).
     */
    suspend fun daftarSudahDibaca(): Set<String> = emptySet()

    /** Menandai satu pengumuman sudah dibaca pengguna aktif (idempoten). */
    suspend fun tandaiDibaca(pengumumanId: String): Result<Unit> = Result.success(Unit)
}

/** Penyimpanan di memori untuk mode lokal/pengujian. */
class PengumumanMemori : PengumumanRepository {

    private val isi = mutableListOf<Pengumuman>()
    private val sudahDibaca = mutableSetOf<String>()

    override suspend fun daftar(): List<Pengumuman> = isi.toList()

    override suspend fun kirim(pengumuman: Pengumuman): Result<Unit> {
        isi.add(0, pengumuman)
        return Result.success(Unit)
    }

    override suspend fun daftarSudahDibaca(): Set<String> = sudahDibaca.toSet()

    override suspend fun tandaiDibaca(pengumumanId: String): Result<Unit> {
        sudahDibaca += pengumumanId
        return Result.success(Unit)
    }
}
