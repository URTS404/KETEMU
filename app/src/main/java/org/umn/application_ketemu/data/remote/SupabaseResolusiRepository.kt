package org.umn.application_ketemu.data.remote

import android.util.Log
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.umn.application_ketemu.domain.model.ResolusiKetemu
import org.umn.application_ketemu.domain.model.StatusResolusi
import org.umn.application_ketemu.domain.repository.ResolusiRepository
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import kotlin.time.Duration.Companion.hours

/**
 * Pengajuan "barang sudah ketemu" di atas tabel `report_resolutions` (db/0041).
 *
 * Aplikasi hanya menulis niat (ajukan / putuskan). Penutupan laporan dan
 * notifikasi dikerjakan trigger database, sehingga pemilik tidak pernah bisa
 * menutup laporan sendiri meski memanggil API langsung.
 */
class SupabaseResolusiRepository(
    private val client: SupabaseClient
) : ResolusiRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cache = MutableStateFlow<List<ResolusiKetemu>>(emptyList())

    /** URL bertanda tangan per path; supaya refresh 20 detik tidak membuat ulang URL. */
    private val signedCache = mutableMapOf<String, Pair<String, Long>>()

    init {
        scope.launch {
            while (isActive) {
                runCatching { refresh() }
                delay(REFRESH_INTERVAL_MS)
            }
        }
    }

    private suspend fun refresh() {
        val rows = client.postgrest
            .from(TABLE)
            .select(columns = Columns.raw(SELECT_COLUMNS)) {
                order("created_at", Order.DESCENDING)
            }
            .decodeList<ResolusiRow>()
        val hasil = buildList {
            for (row in rows) {
                val url = row.proofPhotoPath?.takeIf { it.isNotBlank() }?.let { signedUrl(it) }
                row.toDomain(proofPhotoUrl = url)?.let { add(it) }
            }
        }
        cache.value = hasil
    }

    /** URL sementara (1 jam) untuk foto bukti di bucket privat `resolusi-bukti`. */
    private suspend fun signedUrl(path: String): String? {
        val sekarang = System.currentTimeMillis()
        signedCache[path]?.let { (url, kedaluwarsa) ->
            if (kedaluwarsa > sekarang + 5 * 60 * 1000L) return url
        }
        val url = runCatching {
            client.storage.from(BUCKET).createSignedUrl(path, 1.hours)
        }.getOrNull() ?: return null
        signedCache[path] = url to (sekarang + 60 * 60 * 1000L)
        return url
    }

    override fun observeMine(): Flow<List<ResolusiKetemu>> =
        cache.asStateFlow().onStart { runCatching { refresh() } }

    override fun observePending(): Flow<List<ResolusiKetemu>> =
        cache.asStateFlow().onStart { runCatching { refresh() } }

    override suspend fun ajukan(
        reportId: String,
        note: String?,
        proofPhotoPath: String?
    ): ResolusiKetemu {
        val actor = client.auth.currentSessionOrNull()?.user?.id
            ?: error("Sesi berakhir. Masuk ulang untuk mengajukan.")
        runCatching {
            client.postgrest.from(TABLE).insert(
                ResolusiInsert(
                    reportId = reportId,
                    requestedBy = actor,
                    note = note?.trim()?.ifBlank { null },
                    proofPhotoPath = proofPhotoPath?.trim()?.ifBlank { null }
                )
            )
        }.onFailure { galat ->
            // Tabel belum ada = migrasi 0041 belum dijalankan. Pesan mentah
            // PostgREST ("Could not find the table ...") tidak berguna bagi
            // pengguna, jadi diterjemahkan di sini.
            val pesan = galat.message.orEmpty()
            if (pesan.contains("PGRST205") || pesan.contains("report_resolutions")) {
                throw IllegalStateException(MIGRASI_BELUM, galat)
            }
            throw galat
        }
        refresh()
        return cache.value.firstOrNull { it.reportId == reportId } ?: error("pengajuan tidak ditemukan")
    }

    override suspend fun putuskan(
        resolusiId: String,
        setuju: Boolean,
        decisionNote: String?
    ): ResolusiKetemu? {
        val actor = client.auth.currentSessionOrNull()?.user?.id
        val sekarang = OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        runCatching {
            client.postgrest.from(TABLE).update({
                set("status", if (setuju) StatusResolusi.DISETUJUI.name else StatusResolusi.DITOLAK.name)
                set("decision_note", decisionNote?.trim()?.ifBlank { null })
                set("decided_at", sekarang)
                set("decided_by", actor)
            }) {
                filter { eq("id", resolusiId) }
            }
        }.onFailure { Log.w(TAG, "putuskan resolusi gagal: ${it.message}", it) }

        refresh()
        return cache.value.firstOrNull { it.id == resolusiId }
    }

    override suspend fun batalkan(resolusiId: String) {
        client.postgrest.from(TABLE).delete {
            filter { eq("id", resolusiId) }
        }
        refresh()
    }

    companion object {
        /** Penanda galat agar ViewModel bisa menampilkan langkah perbaikannya. */
        const val MIGRASI_BELUM = "MIGRASI_0041_BELUM"

        const val TAG = "Resolusi"
        const val TABLE = "report_resolutions"
        const val BUCKET = "resolusi-bukti"
        const val REFRESH_INTERVAL_MS = 20_000L
        const val SELECT_COLUMNS =
            "id,report_id,requested_by,status,note,decision_note,created_at,decided_at," +
                "proof_photo_path," +
                "reports(title)," +
                "profiles!report_resolutions_requested_by_fkey(full_name)"
    }
}

@Serializable
private data class ResolusiRow(
    val id: String = "",
    @SerialName("report_id") val reportId: String = "",
    @SerialName("requested_by") val requestedBy: String = "",
    val status: String = "MENUNGGU",
    val note: String? = null,
    @SerialName("decision_note") val decisionNote: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("decided_at") val decidedAt: String? = null,
    @SerialName("proof_photo_path") val proofPhotoPath: String? = null,
    val reports: ResolusiReportRow? = null,
    val profiles: ResolusiProfileRow? = null
)

@Serializable
private data class ResolusiReportRow(val title: String? = null)

@Serializable
private data class ResolusiProfileRow(@SerialName("full_name") val fullName: String? = null)

@Serializable
private data class ResolusiInsert(
    @SerialName("report_id") val reportId: String,
    @SerialName("requested_by") val requestedBy: String,
    val note: String? = null,
    @SerialName("proof_photo_path") val proofPhotoPath: String? = null
)

private fun ResolusiRow.toDomain(proofPhotoUrl: String? = null): ResolusiKetemu? {
    val dibuat = createdAt?.let {
        runCatching { OffsetDateTime.parse(it).toInstant().toEpochMilli() }.getOrNull()
    } ?: return null
    return ResolusiKetemu(
        id = id,
        reportId = reportId,
        reportTitle = reports?.title.orEmpty(),
        requestedBy = requestedBy,
        requestedName = profiles?.fullName ?: "Pengguna Ketemu",
        status = runCatching { StatusResolusi.valueOf(status) }
            .getOrDefault(StatusResolusi.MENUNGGU),
        note = note,
        decisionNote = decisionNote,
        createdAt = dibuat,
        decidedAt = decidedAt?.let {
            runCatching { OffsetDateTime.parse(it).toInstant().toEpochMilli() }.getOrNull()
        },
        proofPhotoPath = proofPhotoPath,
        proofPhotoUrl = proofPhotoUrl
    )
}
