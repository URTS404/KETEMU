package org.umn.application_ketemu.domain.repository

import org.umn.application_ketemu.domain.model.KategoriBarang

/**
 * Akses tabel `categories` (kategori barang).
 *
 * Semua pengguna boleh membaca; hanya admin yang boleh menulis — aturan yang
 * sama ditegakkan RLS `categories_write` di database, bukan hanya UI.
 */
interface KategoriRepository {

    /** Daftar kategori urut `urutan`; [termasukNonaktif] untuk layar admin. */
    suspend fun daftar(termasukNonaktif: Boolean = false): List<KategoriBarang>

    /** Menambah kategori baru; id dibuat dari nama (slug huruf besar). */
    suspend fun tambah(nama: String): Result<KategoriBarang>

    suspend fun ubah(id: String, nama: String): Result<Unit>

    /** Kategori yang masih dipakai laporan tidak boleh dihapus, jadi dinonaktifkan. */
    suspend fun setAktif(id: String, aktif: Boolean): Result<Unit>
}
