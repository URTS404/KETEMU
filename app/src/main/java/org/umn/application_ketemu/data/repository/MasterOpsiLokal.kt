package org.umn.application_ketemu.data.repository

import org.umn.application_ketemu.domain.model.KategoriOpsi
import org.umn.application_ketemu.domain.model.OpsiMaster
import org.umn.application_ketemu.domain.model.PilihanProfil
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.domain.repository.MasterOpsiRepository

/**
 * Cadangan untuk aplikasi mode lokal / saat tabel `master_opsi` belum dibuat.
 *
 * Isinya sama dengan daftar bawaan [PilihanProfil] sehingga formulir
 * pendaftaran tetap bisa dipakai tanpa jaringan. Penulisan ditolak dengan
 * pesan yang jelas karena data master hanya bisa diubah di server.
 */
class MasterOpsiLokal : MasterOpsiRepository {

    private val bawaan: Map<KategoriOpsi, List<String>> = mapOf(
        KategoriOpsi.FAKULTAS to PilihanProfil.FAKULTAS,
        KategoriOpsi.UNIT_KERJA to PilihanProfil.PEKERJAAN,
        KategoriOpsi.POS_SATPAM to PilihanProfil.POS_SATPAM
    )

    override suspend fun daftar(kategori: KategoriOpsi): List<OpsiMaster> =
        (bawaan[kategori] ?: emptyList()).mapIndexed { i, nama ->
            OpsiMaster(id = "lokal-${kategori.kode}-$i", kategori = kategori, nama = nama)
        }

    override suspend fun semua(): Map<KategoriOpsi, List<OpsiMaster>> =
        KategoriOpsi.entries.associateWith { daftar(it) }

    override suspend fun tambah(kategori: KategoriOpsi, nama: String): Result<Unit> =
        Result.failure(IllegalStateException("Data master hanya bisa diubah saat terhubung ke server"))

    override suspend fun ubah(id: String, nama: String): Result<Unit> =
        Result.failure(IllegalStateException("Data master hanya bisa diubah saat terhubung ke server"))

    override suspend fun hapus(id: String): Result<Unit> =
        Result.failure(IllegalStateException("Data master hanya bisa diubah saat terhubung ke server"))

    companion object {
        /** Kategori yang dipakai sebuah peran saat mendaftar. */
        fun kategoriUntuk(role: UserRole): KategoriOpsi? = when (role) {
            UserRole.USER, UserRole.DOSEN -> KategoriOpsi.FAKULTAS
            UserRole.STAFF -> KategoriOpsi.UNIT_KERJA
            UserRole.SATPAM -> KategoriOpsi.POS_SATPAM
            UserRole.ADMIN -> null
        }
    }
}
