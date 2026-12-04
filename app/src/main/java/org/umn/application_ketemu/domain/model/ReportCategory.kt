package org.umn.application_ketemu.domain.model

/**
 * Satu kategori barang yang bisa dipakai laporan.
 *
 * [id] disimpan apa adanya di `reports.category_id` (teks) sehingga kategori
 * baru buatan admin tidak memerlukan perubahan skema. [nama] yang tampil di UI
 * boleh diubah kapan saja; laporan lama tetap menunjuk [id] yang sama.
 */
data class KategoriBarang(
    val id: String,
    val nama: String,
    val urutan: Int = 100,
    val aktif: Boolean = true
)

/**
 * Kategori bawaan (seed `public.categories`).
 *
 * Dipakai sebagai cadangan saat tabel `categories` belum bisa dibaca (mode
 * lokal / offline) dan sebagai nilai awal sebelum admin menambah kategori baru.
 */
object KategoriBawaan {

    const val ELEKTRONIK = "ELEKTRONIK"
    const val DOKUMEN = "DOKUMEN"
    const val AKSESORIS = "AKSESORIS"
    const val LAINNYA = "LAINNYA"

    val DAFTAR: List<KategoriBarang> = listOf(
        KategoriBarang(ELEKTRONIK, "Elektronik", 10),
        KategoriBarang(DOKUMEN, "Dokumen", 20),
        KategoriBarang(AKSESORIS, "Aksesoris", 30),
        KategoriBarang(LAINNYA, "Lainnya", 40)
    )

    /** Nama tampilan untuk [id], atau id itu sendiri bila bukan kategori bawaan. */
    fun nama(id: String): String =
        DAFTAR.firstOrNull { it.id == id }?.nama ?: id
}
