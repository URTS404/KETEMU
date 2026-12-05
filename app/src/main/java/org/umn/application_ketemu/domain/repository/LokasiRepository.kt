package org.umn.application_ketemu.domain.repository

import org.umn.application_ketemu.domain.model.LokasiBarang
import org.umn.application_ketemu.domain.model.UsulanLokasi

/**
 * Master lokasi kampus (db/0042).
 *
 * Pengguna membaca daftar dan boleh mengusulkan lokasi baru; penambahan lokasi
 * dan keputusan usulan hanya untuk ADMIN (ditegakkan RLS, bukan hanya UI).
 */
interface LokasiRepository {

    suspend fun daftar(termasukNonaktif: Boolean = false): List<LokasiBarang>

    suspend fun tambah(nama: String, gedung: String): Result<LokasiBarang>

    suspend fun setAktif(id: String, aktif: Boolean): Result<Unit>

    suspend fun usulkan(nama: String, gedung: String): Result<Unit>

    suspend fun daftarUsulan(): List<UsulanLokasi>

    suspend fun putuskanUsulan(id: String, setuju: Boolean, catatan: String?): Result<Unit>
}

/** Cadangan mode lokal / sebelum tabel `locations` dibuat. */
class LokasiLokal : LokasiRepository {

    override suspend fun daftar(termasukNonaktif: Boolean): List<LokasiBarang> =
        LOKASI_BAWAAN

    override suspend fun tambah(nama: String, gedung: String): Result<LokasiBarang> =
        Result.failure(IllegalStateException("Lokasi hanya bisa diubah saat terhubung ke server"))

    override suspend fun setAktif(id: String, aktif: Boolean): Result<Unit> =
        Result.failure(IllegalStateException("Lokasi hanya bisa diubah saat terhubung ke server"))

    override suspend fun usulkan(nama: String, gedung: String): Result<Unit> =
        Result.failure(IllegalStateException("Usulan lokasi memerlukan koneksi ke server"))

    override suspend fun daftarUsulan(): List<UsulanLokasi> = emptyList()

    override suspend fun putuskanUsulan(
        id: String,
        setuju: Boolean,
        catatan: String?
    ): Result<Unit> = Result.failure(
        IllegalStateException("Usulan lokasi hanya bisa diputuskan saat terhubung ke server")
    )

    companion object {
        /** Isi awal agar dropdown tetap masuk akal saat offline. */
        val LOKASI_BAWAAN: List<LokasiBarang> = listOf(
            LokasiBarang("PERPUSTAKAAN", "Perpustakaan"),
            LokasiBarang("KANTIN", "Kantin"),
            LokasiBarang("POS_GERBANG_UTAMA", "Pos Gerbang Utama"),
            LokasiBarang("GEDUNG_D", "Gedung D"),
            LokasiBarang("GEDUNG_B", "Gedung B")
        )
    }
}
