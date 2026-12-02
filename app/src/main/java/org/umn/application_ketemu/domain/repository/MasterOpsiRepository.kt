package org.umn.application_ketemu.domain.repository

import org.umn.application_ketemu.domain.model.KategoriOpsi
import org.umn.application_ketemu.domain.model.OpsiMaster

/**
 * Akses data master pilihan identitas (fakultas, unit kerja, pos satpam).
 *
 * Semua pengguna boleh membaca (dipakai formulir pendaftaran), sedangkan
 * penambahan/pengubahan/penghapusan hanya boleh dilakukan admin — aturan itu
 * ditegakkan lagi oleh RLS di database, bukan hanya oleh UI.
 */
interface MasterOpsiRepository {

    /** Daftar aktif untuk satu kategori, sudah urut sesuai kolom `urutan`. */
    suspend fun daftar(kategori: KategoriOpsi): List<OpsiMaster>

    /** Semua kategori sekaligus, untuk layar panel admin. */
    suspend fun semua(): Map<KategoriOpsi, List<OpsiMaster>>

    suspend fun tambah(kategori: KategoriOpsi, nama: String): Result<Unit>

    suspend fun ubah(id: String, nama: String): Result<Unit>

    suspend fun hapus(id: String): Result<Unit>
}
