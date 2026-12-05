package org.umn.application_ketemu.data.remote

import android.util.Log
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.umn.application_ketemu.domain.model.LokasiBarang
import org.umn.application_ketemu.domain.model.StatusUsulanLokasi
import org.umn.application_ketemu.domain.model.UsulanLokasi
import org.umn.application_ketemu.domain.repository.LokasiRepository
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

/**
 * Master lokasi + usulan di atas tabel `locations` / `location_suggestions`
 * (db/0042). Penulisan lokasi dan keputusan usulan dibatasi RLS ke ADMIN.
 */
class SupabaseLokasiRepository(
    private val client: SupabaseClient
) : LokasiRepository {

    override suspend fun daftar(termasukNonaktif: Boolean): List<LokasiBarang> {
        val rows = try {
            client.postgrest
            .from(TABLE)
            .select(columns = Columns.raw("id,name,building,aktif")) {
                order("name", Order.ASCENDING)
            }
            .decodeList<LokasiRow>()
        } catch (galat: Exception) {
            throw terjemahkan(galat)
        }
        return rows.mapNotNull { it.toDomain() }
            .filter { termasukNonaktif || it.aktif }
    }

    override suspend fun tambah(nama: String, gedung: String): Result<LokasiBarang> = runCatching {
        val bersih = nama.trim()
        require(bersih.isNotEmpty()) { "Nama lokasi wajib diisi" }
        val id = slugKategori(bersih, daftar(termasukNonaktif = true).map { it.id })
        client.postgrest.from(TABLE).insert(
            LokasiInsert(id = id, name = bersih, building = gedung.trim())
        )
        LokasiBarang(id = id, name = bersih, building = gedung.trim())
    }.onFailure { Log.w(TAG, "tambah lokasi gagal: ${it.message}", it) }

    override suspend fun ubah(id: String, nama: String, gedung: String): Result<Unit> = runCatching {
        val bersih = nama.trim()
        require(bersih.isNotEmpty()) { "Nama lokasi wajib diisi" }
        client.postgrest.from(TABLE).update({
            set("name", bersih)
            set("building", gedung.trim())
        }) {
            filter { eq("id", id) }
        }
        Unit
    }.onFailure { Log.w(TAG, "ubah lokasi gagal: ${it.message}", it) }

    override suspend fun hapus(id: String): Result<Unit> = runCatching {
        client.postgrest.from(TABLE).delete {
            filter { eq("id", id) }
        }
        Unit
    }.onFailure { Log.w(TAG, "hapus lokasi gagal: ${it.message}", it) }

    override suspend fun setAktif(id: String, aktif: Boolean): Result<Unit> = runCatching {
        client.postgrest.from(TABLE).update({ set("aktif", aktif) }) {
            filter { eq("id", id) }
        }
        Unit
    }.onFailure { Log.w(TAG, "setAktif lokasi gagal: ${it.message}", it) }

    override suspend fun usulkan(nama: String, gedung: String): Result<Unit> = runCatching {
        val actor = client.auth.currentSessionOrNull()?.user?.id
            ?: error("Sesi berakhir. Masuk ulang untuk mengusulkan lokasi.")
        client.postgrest.from(SUGGESTION_TABLE).insert(
            UsulanInsert(
                name = nama.trim(),
                building = gedung.trim(),
                proposedBy = actor
            )
        )
        Unit
    }.onFailure { Log.w(TAG, "usulkan lokasi gagal: ${it.message}", it) }

    override suspend fun daftarUsulan(): List<UsulanLokasi> {
        val rows = try {
            client.postgrest
                .from(SUGGESTION_TABLE)
                .select(columns = Columns.raw(SELECT_USULAN)) {
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<UsulanRow>()
        } catch (galat: Exception) {
            throw terjemahkan(galat)
        }
        return rows.mapNotNull { it.toDomain() }
    }

    override suspend fun putuskanUsulan(
        id: String,
        setuju: Boolean,
        catatan: String?
    ): Result<Unit> = runCatching {
        if (setuju) {
            // Usulan disetujui = lokasi benar-benar ditambahkan. Bila nama sudah
            // ada (balapan), penambahan dilewati tetapi usulan tetap disetujui.
            val usulan = daftarUsulan().firstOrNull { it.id == id }
            if (usulan != null) {
                tambah(usulan.name, usulan.building)
            }
        }
        val sekarang = OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        client.postgrest.from(SUGGESTION_TABLE).update({
            set("status", if (setuju) StatusUsulanLokasi.DISETUJUI.name
            else StatusUsulanLokasi.DITOLAK.name)
            set("decision_note", catatan?.trim()?.ifBlank { null })
            set("decided_at", sekarang)
            set("decided_by", client.auth.currentSessionOrNull()?.user?.id)
        }) {
            filter { eq("id", id) }
        }
        Unit
    }.onFailure { Log.w(TAG, "putuskan usulan gagal: ${it.message}", it) }

    /** PGRST205 = tabel belum ada (migrasi 0042 belum dijalankan). */
    private fun terjemahkan(galat: Exception): Exception {
        val pesan = galat.message.orEmpty()
        return if (pesan.contains("PGRST205") || pesan.contains("locations") ||
            pesan.contains("location_suggestions")
        ) {
            IllegalStateException(MIGRASI_BELUM, galat)
        } else {
            galat
        }
    }

    companion object {
        const val MIGRASI_BELUM = "MIGRASI_0042_BELUM"

        const val TAG = "Lokasi"
        const val TABLE = "locations"
        const val SUGGESTION_TABLE = "location_suggestions"
        const val SELECT_USULAN =
            "id,name,building,proposed_by,status,decision_note,created_at," +
                "profiles!location_suggestions_proposed_by_fkey(full_name)"
    }
}

@Serializable
private data class LokasiRow(
    val id: String = "",
    val name: String = "",
    val building: String = "",
    val aktif: Boolean = true
)

@Serializable
private data class LokasiInsert(
    val id: String,
    val name: String,
    val building: String
)

@Serializable
private data class UsulanInsert(
    val name: String,
    val building: String,
    @SerialName("proposed_by") val proposedBy: String
)

@Serializable
private data class UsulanRow(
    val id: String = "",
    val name: String = "",
    val building: String = "",
    @SerialName("proposed_by") val proposedBy: String = "",
    val status: String = "MENUNGGU",
    @SerialName("decision_note") val decisionNote: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    val profiles: UsulanProfileRow? = null
)

@Serializable
private data class UsulanProfileRow(@SerialName("full_name") val fullName: String? = null)

private fun LokasiRow.toDomain(): LokasiBarang? {
    if (id.isBlank() || name.isBlank()) return null
    return LokasiBarang(id = id, name = name, building = building, aktif = aktif)
}

private fun UsulanRow.toDomain(): UsulanLokasi? {
    if (id.isBlank() || name.isBlank()) return null
    return UsulanLokasi(
        id = id,
        name = name,
        building = building,
        proposedBy = proposedBy,
        proposedName = profiles?.fullName ?: "Pengguna Ketemu",
        status = runCatching { StatusUsulanLokasi.valueOf(status) }
            .getOrDefault(StatusUsulanLokasi.MENUNGGU),
        decisionNote = decisionNote,
        createdAt = createdAt?.let {
            runCatching { OffsetDateTime.parse(it).toInstant().toEpochMilli() }.getOrNull()
        } ?: 0L
    )
}
