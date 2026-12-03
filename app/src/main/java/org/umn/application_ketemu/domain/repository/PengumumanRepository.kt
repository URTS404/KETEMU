package org.umn.application_ketemu.domain.repository

import org.umn.application_ketemu.domain.model.Pengumuman

/** Akses tabel `announcements`. */
interface PengumumanRepository {

    /** Pengumuman terbaru lebih dulu. */
    suspend fun daftar(): List<Pengumuman>

    /** Kirim pengumuman baru; hanya admin yang diizinkan server. */
    suspend fun kirim(pengumuman: Pengumuman): Result<Unit>
}

/** Penyimpanan di memori untuk mode lokal/pengujian. */
class PengumumanMemori : PengumumanRepository {

    private val isi = mutableListOf<Pengumuman>()

    override suspend fun daftar(): List<Pengumuman> = isi.toList()

    override suspend fun kirim(pengumuman: Pengumuman): Result<Unit> {
        isi.add(0, pengumuman)
        return Result.success(Unit)
    }
}
