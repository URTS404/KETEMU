package org.umn.application_ketemu.data.repository

import org.umn.application_ketemu.domain.model.KategoriBarang
import org.umn.application_ketemu.domain.model.KategoriBawaan
import org.umn.application_ketemu.domain.repository.KategoriRepository

/**
 * Cadangan mode lokal / saat tabel `categories` belum bisa dibaca.
 * Penulisan ditolak dengan pesan jelas karena data kategori ada di server.
 */
class KategoriLokal : KategoriRepository {

    override suspend fun daftar(termasukNonaktif: Boolean): List<KategoriBarang> =
        KategoriBawaan.DAFTAR

    override suspend fun tambah(nama: String): Result<KategoriBarang> =
        Result.failure(IllegalStateException("Kategori hanya bisa diubah saat terhubung ke server"))

    override suspend fun ubah(id: String, nama: String, urutan: Int?): Result<Unit> =
        Result.failure(IllegalStateException("Kategori hanya bisa diubah saat terhubung ke server"))

    override suspend fun hapus(id: String): Result<Unit> =
        Result.failure(IllegalStateException("Kategori hanya bisa dihapus saat terhubung ke server"))

    override suspend fun setAktif(id: String, aktif: Boolean): Result<Unit> =
        Result.failure(IllegalStateException("Kategori hanya bisa diubah saat terhubung ke server"))
}
