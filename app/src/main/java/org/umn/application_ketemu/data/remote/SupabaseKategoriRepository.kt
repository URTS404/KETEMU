package org.umn.application_ketemu.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.umn.application_ketemu.domain.model.KategoriBarang
import org.umn.application_ketemu.domain.repository.KategoriRepository

private const val TABLE = "categories"
private const val TAG = "Kategori"

/**
 * DTO tabel `categories`.
 *
 * Kolom `urutan`/`aktif` baru ditambahkan lewat `db/0039_kategori_barang.sql`.
 * Keduanya diberi nilai default supaya aplikasi tetap jalan sebelum migrasi
 * dijalankan (PostgREST hanya mengirim kolom yang ada).
 */
@Serializable
internal data class KategoriDto(
    val id: String = "",
    val name: String = "",
    val urutan: Int? = null,
    val aktif: Boolean? = null,
    @SerialName("updated_at") val updatedAt: String? = null
) {
    fun keModel(): KategoriBarang = KategoriBarang(
        id = id,
        nama = name,
        urutan = urutan ?: 100,
        aktif = aktif ?: true
    )
}

/**
 * Implementasi [KategoriRepository] di atas Supabase.
 *
 * Membaca boleh siapa saja (dipakai formulir laporan & filter), menulis hanya
 * admin — policy `categories_write` di `db/0002_rls.sql` yang menegakkan.
 * Kegagalan jaringan tidak dikembalikan sebagai galat ke UI; pemanggil memakai
 * daftar bawaan [org.umn.application_ketemu.domain.model.KategoriBawaan].
 */
class SupabaseKategoriRepository(
    private val client: SupabaseClient = SupabaseProvider.client
) : KategoriRepository {

    override suspend fun daftar(termasukNonaktif: Boolean): List<KategoriBarang> = runCatching {
        client.postgrest.from(TABLE)
            .select()
            .decodeList<KategoriDto>()
            .mapNotNull { dto -> dto.keModel().takeIf { it.id.isNotBlank() && it.nama.isNotBlank() } }
            .filter { termasukNonaktif || it.aktif }
            .sortedWith(compareBy({ it.urutan }, { it.nama.lowercase() }))
    }.onFailure {
        android.util.Log.w(TAG, "gagal memuat kategori: ${it.message}")
    }.getOrDefault(emptyList())

    override suspend fun tambah(nama: String): Result<KategoriBarang> = runCatching {
        val bersih = nama.trim()
        val id = slugKategori(bersih, daftar(termasukNonaktif = true).map { it.id })
        client.postgrest.from(TABLE).insert(
            KategoriSisip(id = id, name = bersih)
        )
        KategoriBarang(id = id, nama = bersih)
    }.onFailure {
        android.util.Log.w(TAG, "gagal menambah kategori: ${it.message}")
    }

    override suspend fun ubah(id: String, nama: String): Result<Unit> = runCatching {
        client.postgrest.from(TABLE).update({ set("name", nama.trim()) }) {
            filter { eq("id", id) }
        }
    }.map { }.onFailure {
        android.util.Log.w(TAG, "gagal mengubah kategori: ${it.message}")
    }

    override suspend fun setAktif(id: String, aktif: Boolean): Result<Unit> = runCatching {
        client.postgrest.from(TABLE).update({ set("aktif", aktif) }) {
            filter { eq("id", id) }
        }
    }.map { }.onFailure {
        android.util.Log.w(TAG, "gagal mengubah status kategori: ${it.message}")
    }
}

@Serializable
private data class KategoriSisip(
    val id: String,
    val name: String
)

/**
 * Membuat id kategori dari nama: huruf besar, hanya A–Z/0–9, spasi jadi "_".
 * Bila id sudah dipakai, diberi akhiran angka agar tetap unik.
 */
internal fun slugKategori(nama: String, sudahDipakai: List<String>): String {
    val dasar = nama
        .uppercase()
        .replace(Regex("[^A-Z0-9]+"), "_")
        .trim('_')
        .ifBlank { "KATEGORI" }
        .take(40)
    if (dasar !in sudahDipakai) return dasar
    var urutan = 2
    while ("${dasar}_$urutan" in sudahDipakai) urutan++
    return "${dasar}_$urutan"
}
