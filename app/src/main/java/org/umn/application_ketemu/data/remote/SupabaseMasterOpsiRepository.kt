package org.umn.application_ketemu.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.umn.application_ketemu.domain.model.KategoriOpsi
import org.umn.application_ketemu.domain.model.OpsiMaster
import org.umn.application_ketemu.domain.repository.MasterOpsiRepository

private const val TABLE = "master_opsi"
private const val TAG = "MasterOpsi"

/**
 * DTO tabel `master_opsi`. Kolom opsional harus nullable karena PostgREST
 * mengirim `null` dan kotlinx.serialization menolak null untuk properti
 * non-null meski punya nilai default.
 */
@Serializable
internal data class OpsiDto(
    val id: String = "",
    val kategori: String = "",
    val nama: String = "",
    val urutan: Int = 100,
    val aktif: Boolean = true,
    @SerialName("created_at") val createdAt: String? = null
)

/**
 * Implementasi [MasterOpsiRepository] di atas Supabase.
 *
 * Membaca daftar boleh dilakukan siapa saja (formulir pendaftaran dipakai
 * sebelum pengguna punya sesi), sedangkan penulisan ditolak server bila
 * pemanggil bukan admin — policy `master_opsi_*` di db/0036 yang menegakkan.
 */
class SupabaseMasterOpsiRepository(
    private val client: SupabaseClient = SupabaseProvider.client
) : MasterOpsiRepository {

    override suspend fun daftar(kategori: KategoriOpsi): List<OpsiMaster> = runCatching {
        client.postgrest.from(TABLE)
            .select {
                filter {
                    eq("kategori", kategori.kode)
                    eq("aktif", true)
                }
                order("urutan", Order.ASCENDING)
            }
            .decodeList<OpsiDto>()
            .map { it.keModel() }
    }.onFailure {
        android.util.Log.w(TAG, "gagal memuat ${kategori.kode}: ${it.message}")
    }.getOrDefault(emptyList())

    override suspend fun semua(): Map<KategoriOpsi, List<OpsiMaster>> = runCatching {
        val baris = client.postgrest.from(TABLE)
            .select { order("urutan", Order.ASCENDING) }
            .decodeList<OpsiDto>()
            .mapNotNull { dto -> dto.keModelOrNull() }

        KategoriOpsi.entries.associateWith { kategori -> baris.filter { it.kategori == kategori } }
    }.onFailure {
        android.util.Log.w(TAG, "gagal memuat data master: ${it.message}")
    }.getOrDefault(emptyMap())

    override suspend fun tambah(kategori: KategoriOpsi, nama: String): Result<Unit> = runCatching {
        client.postgrest.from(TABLE).insert(
            OpsiSisip(kategori = kategori.kode, nama = nama.trim())
        )
    }.map { }.onFailure {
        android.util.Log.w(TAG, "gagal menambah ${kategori.kode}: ${it.message}")
    }

    override suspend fun ubah(id: String, nama: String): Result<Unit> = runCatching {
        client.postgrest.from(TABLE).update({
            set("nama", nama.trim())
        }) {
            filter { eq("id", id) }
        }
    }.map { }.onFailure {
        android.util.Log.w(TAG, "gagal mengubah opsi $id: ${it.message}")
    }

    override suspend fun hapus(id: String): Result<Unit> = runCatching {
        client.postgrest.from(TABLE).delete {
            filter { eq("id", id) }
        }
    }.map { }.onFailure {
        android.util.Log.w(TAG, "gagal menghapus opsi $id: ${it.message}")
    }

    private fun OpsiDto.keModel(): OpsiMaster = OpsiMaster(
        id = id,
        kategori = KategoriOpsi.dariKode(kategori) ?: KategoriOpsi.FAKULTAS,
        nama = nama,
        aktif = aktif
    )

    private fun OpsiDto.keModelOrNull(): OpsiMaster? =
        KategoriOpsi.dariKode(kategori)?.let { keModel() }
}

/** Payload INSERT: hanya kolom yang boleh diisi klien. */
@Serializable
internal data class OpsiSisip(
    val kategori: String,
    val nama: String,
    val urutan: Int = 100
)
