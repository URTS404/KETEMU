package org.umn.application_ketemu.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.umn.application_ketemu.domain.model.KategoriBarang
import org.umn.application_ketemu.domain.model.urutkanKategori
import org.umn.application_ketemu.domain.repository.KategoriRepository

private const val TABLE = "categories"
private const val TAG = "Kategori"

/**
 * DTO tabel `categories`.
 *
 * Kolom `urutan`/`aktif` ditambahkan lewat `db/0039_kategori_barang.sql`;
 * nomor urut otomatis (mulai 0, tambah +1) diatur trigger
 * `categories_urutan_trg` di `db/0054_urutan_kategori.sql`. Aplikasi tidak
 * mengirim `urutan` saat menambah agar penomoran dijaga database (aman dari
 * dua admin yang menambah bersamaan).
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
        urutan = urutan ?: 0,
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
            .let(::urutkanKategori)
    }.onFailure {
        android.util.Log.w(TAG, "gagal memuat kategori: ${it.message}")
    }.getOrDefault(emptyList())

    override suspend fun tambah(nama: String): Result<KategoriBarang> = runCatching {
        val bersih = nama.trim()
        require(bersih.length >= 2) { "Nama kategori minimal 2 huruf" }
        val id = slugKategori(bersih, daftar(termasukNonaktif = true).map { it.id })
        // `urutan` sengaja tidak dikirim: trigger database mengisi max(urutan)+1
        // (mulai 0 untuk kategori pertama).
        client.postgrest.from(TABLE).insert(
            KategoriSisip(id = id, name = bersih)
        )
        KategoriBarang(id = id, nama = bersih)
    }.onFailure {
        android.util.Log.w(TAG, "gagal menambah kategori: ${it.message}")
    }

    override suspend fun ubah(id: String, nama: String, urutan: Int?): Result<Unit> = runCatching {
        val bersih = nama.trim()
        require(bersih.length >= 2) { "Nama kategori minimal 2 huruf" }
        if (urutan != null) require(urutan >= 0) { "Urutan minimal 0" }
        // "Lainnya" selalu di urutan terakhir (dijaga trigger DB) — jangan kirim urutan.
        val urutanDipakai = if (id == org.umn.application_ketemu.domain.model.KategoriBawaan.LAINNYA) null else urutan
        client.postgrest.from(TABLE).update({
            set("name", bersih)
            if (urutanDipakai != null) set("urutan", urutanDipakai)
        }) {
            filter { eq("id", id) }
        }
        Unit
    }.onFailure {
        android.util.Log.w(TAG, "gagal mengubah kategori: ${it.message}")
    }

    override suspend fun hapus(id: String): Result<Unit> = runCatching {
        client.postgrest.from(TABLE).delete {
            filter { eq("id", id) }
        }
        Unit
    }.onFailure {
        android.util.Log.w(TAG, "gagal menghapus kategori: ${it.message}")
    }

    override suspend fun setAktif(id: String, aktif: Boolean): Result<Unit> = runCatching {
        client.postgrest.from(TABLE).update({ set("aktif", aktif) }) {
            filter { eq("id", id) }
        }
        Unit
    }.onFailure {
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
