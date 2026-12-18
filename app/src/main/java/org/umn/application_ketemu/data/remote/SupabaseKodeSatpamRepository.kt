package org.umn.application_ketemu.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.umn.application_ketemu.domain.model.KodeSatpam
import org.umn.application_ketemu.domain.repository.KodeSatpamRepository
import java.time.OffsetDateTime

/**
 * [KodeSatpamRepository] di atas tabel `kode_satpam` + RPC `generate_kode_satpam`
 * & `cabut_kode_satpam` (db/0058).
 *
 * Penulisan sengaja lewat RPC SECURITY DEFINER: tabel hanya punya policy baca
 * untuk admin, dan pencabutan menyentuh `profiles.role`, `auth.users`, serta
 * membuat pengumuman khusus dalam satu transaksi.
 */
class SupabaseKodeSatpamRepository(
    private val client: SupabaseClient
) : KodeSatpamRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cache = MutableStateFlow<List<KodeSatpam>>(emptyList())

    init {
        scope.launch {
            while (isActive) {
                runCatching { load() }
                delay(REFRESH_INTERVAL_MS)
            }
        }
    }

    override fun observeKodeSatpam(): StateFlow<List<KodeSatpam>> = cache.asStateFlow()

    override suspend fun refreshKodeSatpam() {
        load()
    }

    override suspend fun generate(): Int? = runCatching {
        val json = client.postgrest.rpc("generate_kode_satpam").decodeAs<JsonObject>()
        load()
        json["kode_baru"]?.jsonPrimitive?.intOrNull ?: 0
    }.onFailure {
        android.util.Log.e(TAG, "generate kode satpam gagal: ${it.message}", it)
    }.getOrNull()

    override suspend fun cabut(code: String): String = runCatching {
        val json = client.postgrest.rpc(
            function = "cabut_kode_satpam",
            parameters = buildJsonObject { put("p_code", code) }
        ).decodeAs<JsonObject>()
        load()
        val ok = json["ok"]?.jsonPrimitive?.booleanOrNull == true
        if (ok) {
            val nama = json["nama"]?.jsonPrimitive?.contentOrNull
            val email = json["email"]?.jsonPrimitive?.contentOrNull
            "Akses ${nama ?: "satpam"}${if (!email.isNullOrBlank()) " ($email)" else ""} dicabut. " +
                "Kode sementara dikirim lewat pengumuman akun itu."
        } else {
            json["pesan"]?.jsonPrimitive?.contentOrNull ?: "Gagal mencabut kode."
        }
    }.getOrElse {
        android.util.Log.e(TAG, "cabut kode satpam gagal: ${it.message}", it)
        "Gagal mencabut kode: ${it.message ?: "periksa koneksi"}"
    }

    private suspend fun load() {
        cache.value = client.postgrest
            .from(TABLE)
            .select(columns = Columns.raw(COLUMNS)) {
                order("created_at", Order.DESCENDING)
                limit(30)
            }
            .decodeList<KodeSatpamDto>()
            .map { it.toModel() }
    }

    private fun KodeSatpamDto.toModel() = KodeSatpam(
        code = code,
        aktif = aktif,
        dibuatPada = created.toEpochMillis(),
        digunakanAt = digunakanAt.toEpochMillisOrNull(),
        profileId = profileId,
        dicabutAt = dicabutAt.toEpochMillisOrNull(),
        namaSatpam = profil?.fullName,
        emailSatpam = profil?.email
    )

    private fun String?.toEpochMillisOrNull(): Long? =
        this?.let { runCatching { OffsetDateTime.parse(it).toInstant().toEpochMilli() }.getOrNull() }

    private fun String?.toEpochMillis(): Long = toEpochMillisOrNull() ?: 0L

    @Serializable
    private data class ProfilSatpamDto(
        @SerialName("full_name") val fullName: String? = null,
        val email: String? = null
    )

    @Serializable
    private data class KodeSatpamDto(
        val code: String = "",
        val aktif: Boolean = true,
        @SerialName("created_at") val created: String? = null,
        @SerialName("digunakan_at") val digunakanAt: String? = null,
        @SerialName("profile_id") val profileId: String? = null,
        @SerialName("dicabut_at") val dicabutAt: String? = null,
        val profil: ProfilSatpamDto? = null
    )

    private companion object {
        const val TAG = "KodeSatpam"
        const val TABLE = "kode_satpam"
        const val COLUMNS =
            "code,aktif,created_at,digunakan_at,profile_id,dicabut_at," +
                "profil:profiles!kode_satpam_profile_id_fkey(full_name,email)"
        const val REFRESH_INTERVAL_MS = 30_000L
    }
}
