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
        KategoriBarang(ELEKTRONIK, "Elektronik", 0),
        KategoriBarang(DOKUMEN, "Dokumen", 1),
        KategoriBarang(AKSESORIS, "Aksesoris", 2),
        KategoriBarang(LAINNYA, "Lainnya", Int.MAX_VALUE)
    )

    /** Nama tampilan untuk [id], atau id itu sendiri bila bukan kategori bawaan. */
    fun nama(id: String): String =
        DAFTAR.firstOrNull { it.id == id }?.nama ?: id
}

/**
 * Urutan tampil kategori: **Lainnya selalu paling akhir** (hardcode, walau
 * `urutan`-nya kecil/rusak), sisanya urut `urutan` lalu nama A–Z.
 *
 * Dipakai semua pembaca (`SupabaseKategoriRepository`, `KategoriStore`,
 * `AdminKategoriViewModel`) supaya aturan ini konsisten di admin, formulir,
 * dan chip filter Beranda. Database juga menjaga hal yang sama lewat trigger
 * `categories_urutan_trg` (db/0055): `LAINNYA` dipaksa `Int.MAX_VALUE`.
 */
fun urutkanKategori(daftar: List<KategoriBarang>): List<KategoriBarang> =
    daftar.sortedWith(
        compareBy<KategoriBarang>(
            { it.id == KategoriBawaan.LAINNYA },
            { it.urutan },
            { it.nama.lowercase() }
        )
    )

/** True untuk kategori sistem "Lainnya" yang selalu di urutan terakhir. */
fun KategoriBarang.adalahLainnya(): Boolean = id == KategoriBawaan.LAINNYA
