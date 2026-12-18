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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.umn.application_ketemu.domain.model.GeoPoint
import org.umn.application_ketemu.domain.model.ItemType
import org.umn.application_ketemu.domain.model.PosLocation
import org.umn.application_ketemu.domain.model.Report
import org.umn.application_ketemu.domain.model.ReportStatus
import org.umn.application_ketemu.domain.model.SyncStatus
import org.umn.application_ketemu.domain.repository.ReportRepository
import java.time.OffsetDateTime

/**
 * Implementasi [ReportRepository] di atas tabel `reports` (PostgREST).
 *
 * CATATAN (20 November 2026): kelas ini **tidak lagi dipasang** di
 * `AppContainer`. Penggantinya `RoomReportRepository`, yang membaca/menulis
 * SQLite lebih dulu sehingga laporan tetap terbaca saat offline. Berkas ini
 * dipertahankan karena masih menyimpan `ReportInsert`, `ReportRow.toDomain()`,
 * dan urutan kolom yang dipakai bersama; hapus hanya setelah pemetaan tersebut
 * dipindah ke berkas tersendiri.
 *
 * Strategi sinkronisasi tahap ini sengaja sederhana: satu cache di memori yang
 * di-refresh saat pertama dibaca dan setiap [REFRESH_INTERVAL_MS]. Ini memberi
 * sifat "UI bereaksi pada data" tanpa menambah kompleksitas Realtime.
 *
 * Semua query memakai kunci publishable sehingga RLS di server yang menentukan
 * baris mana yang boleh dibaca (laporan terarsip hanya terlihat oleh STAFF/ADMIN
 * atau pemiliknya).
 */
class SupabaseReportRepository(
    private val client: SupabaseClient
) : ReportRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cache = MutableStateFlow<List<Report>>(emptyList())

    init {
        scope.launch {
            while (isActive) {
                runCatching { refresh() }
                delay(REFRESH_INTERVAL_MS)
            }
        }
    }

    /** Mengambil ulang seluruh laporan yang boleh dilihat pengguna saat ini. */
    suspend fun refresh() {
        runCatching { ambilBaru() }.onFailure {
            // Kegagalan di sini sebelumnya tidak terlihat sama sekali: cache
            // dibiarkan kosong sehingga beranda tampak "belum ada laporan".
            android.util.Log.e("Reports", "gagal muat laporan: " + it.message)
        }
    }

    private suspend fun ambilBaru() {
        val rows = client.postgrest
            .from(TABLE)
            .select(columns = Columns.raw(REPORT_SELECT_COLUMNS)) {
                order("created_at", Order.DESCENDING)
            }
            .decodeList<ReportRow>()
        android.util.Log.d("Reports", "refresh: baris=" + rows.size)
        cache.value = rows.mapNotNull { it.toDomain() }
    }

    override fun observeReports(): Flow<List<Report>> =
        cache.asStateFlow()
            .map { reports -> reports.filterNot { it.isArchived } }
            .onStart { runCatching { refresh() } }

    override fun observeArchivedReports(): Flow<List<Report>> =
        cache.asStateFlow()
            .map { reports -> reports.filter { it.isArchived } }
            .onStart { runCatching { refresh() } }

    override fun observeModerationQueue(): Flow<List<Report>> =
        cache.asStateFlow()
            .map { reports ->
                reports
                    .filter { !it.isArchived && it.status == ReportStatus.DILAPORKAN }
                    .sortedBy { it.createdAt }
            }
            .onStart { runCatching { refresh() } }

    override fun observeMyReports(ownerId: String): Flow<List<Report>> =
        cache.asStateFlow()
            .map { reports -> reports.filter { it.ownerId == ownerId } }
            .onStart { runCatching { refresh() } }

    override suspend fun getReport(id: String): Report? {
        val row = client.postgrest
            .from(TABLE)
            .select(columns = Columns.raw(REPORT_SELECT_COLUMNS)) {
                filter { eq("id", id) }
            }
            .decodeSingleOrNull<ReportRow>()
        return row?.toDomain()
    }

    override suspend fun setArchived(reportId: String, archived: Boolean, alasan: String?) {
        val catatan = if (archived) alasan?.trim()?.takeIf { it.isNotEmpty() } else null
        runCatching {
            client.postgrest.from(TABLE).update({
                set("is_archived", archived)
                set("archive_note", catatan)
            }) {
                filter { eq("id", reportId) }
            }
        }.onFailure {
            // db/0061 belum dijalankan: kolom archive_note belum ada.
            client.postgrest.from(TABLE).update({ set("is_archived", archived) }) {
                filter { eq("id", reportId) }
            }
        }
        refresh()
    }

    /**
     * Menghapus laporan milik sendiri.
     *
     * Kelas ini tidak lagi dipasang di `AppContainer` (laporan kini lewat
     * `RoomReportRepository`), tetapi kontraknya tetap dipenuhi supaya berkas ini
     * masih bisa dibaca sebagai rujukan DTO dan urutan kolom. Server tetap
     * menegakkan aturan pemilik lewat kebijakan `reports_delete_own`.
     */
    override suspend fun hapusLaporan(reportId: String) {
        client.postgrest.from(TABLE).delete {
            filter { eq("id", reportId) }
        }
        refresh()
    }

    override suspend fun updateStatus(reportId: String, status: ReportStatus) {
        client.postgrest.from(TABLE).update({ set("status", status.name) }) {
            filter { eq("id", reportId) }
        }
        refresh()
    }

    override suspend fun confirmHandover(reportId: String, pos: PosLocation) {
        // Satu update: status & pos tujuan harus berpindah bersamaan agar
        // laporan tidak pernah berstatus "diserahkan" tanpa pos yang jelas.
        client.postgrest.from(TABLE).update({
            set("status", ReportStatus.DISERAHKAN_KE_POS.name)
            set("pos_id", pos.id)
        }) {
            filter { eq("id", reportId) }
        }
        refresh()
    }

    override suspend fun ubahPos(reportId: String, pos: PosLocation) {
        client.postgrest.from(TABLE).update({ set("pos_id", pos.id) }) {
            filter { eq("id", reportId) }
        }
        refresh()
    }

    override suspend fun addReport(report: Report) {
        // Kolom publik ke `reports`; deskripsi & foto ke tabel privat (db/0051).
        client.postgrest.from(TABLE).insert(
            ReportInsert(
                id = report.id,
                ownerId = report.ownerId,
                type = report.type.name,
                title = report.title,
                categoryId = report.category,
                lastSeenLocation = report.lastSeenLocation,
                latitude = report.coordinates?.latitude,
                longitude = report.coordinates?.longitude,
                posId = report.pos?.id,
                status = report.status.name
            )
        )
        client.postgrest.from("report_private_details").upsert(
            ReportPrivateInsert(
                reportId = report.id,
                description = report.description,
                photoUrl = report.photoUri
            )
        )
        refresh()
    }

    private companion object {
        const val TABLE = "reports"
        const val REFRESH_INTERVAL_MS = 20_000L
    }
}

@kotlinx.serialization.Serializable
private data class ReportInsert(
    val id: String,
    @kotlinx.serialization.SerialName("owner_id") val ownerId: String,
    val type: String,
    val title: String,
    @kotlinx.serialization.SerialName("category_id") val categoryId: String,
    @kotlinx.serialization.SerialName("last_seen_location") val lastSeenLocation: String,
    val latitude: Double?,
    val longitude: Double?,
    @kotlinx.serialization.SerialName("pos_id") val posId: String?,
    val status: String
)

/** Detail barang yang hanya dibaca pemilik laporan & petugas (db/0051). */
@kotlinx.serialization.Serializable
private data class ReportPrivateInsert(
    @kotlinx.serialization.SerialName("report_id") val reportId: String,
    val description: String,
    @kotlinx.serialization.SerialName("photo_url") val photoUrl: String?
)

/** Memetakan baris PostgREST ke model domain; baris rusak dilewati (null). */
internal fun ReportRow.toDomain(): Report? {
    val parsedCreatedAt = createdAt.toEpochMillisOrNull() ?: return null
    val category = categoryId ?: "LAINNYA"

    // Koordinat hanya dipakai bila lengkap dan berada di rentang bumi; baris
    // dengan data GPS setengah jadi diperlakukan seperti laporan tanpa titik.
    val coordinates = latitude?.let { lat ->
        longitude?.let { lng -> GeoPoint(latitude = lat, longitude = lng).takeIf { it.isValid } }
    }

    return Report(
        id = id,
        ownerId = ownerId,
        ownerName = profiles?.fullName?.ifBlank { "Pengguna Ketemu" } ?: "Pengguna Ketemu",
        type = runCatching { ItemType.valueOf(type) }.getOrDefault(ItemType.LOST),
        title = title,
        description = privateDetails?.description.orEmpty(),
        category = category,
        // Foto publik (db/0062) hanya terisi untuk TEMUAN yang sudah diverifikasi
        // petugas; pemilik & petugas tetap memakai fallback detail privat.
        photoUri = photoUrl?.takeIf { it.isNotBlank() } ?: privateDetails?.photoUrl,
        lastSeenLocation = lastSeenLocation,
        pos = posLocation?.let { PosLocation(id = it.id, name = it.name, building = it.building) },
        status = runCatching { ReportStatus.valueOf(status) }.getOrDefault(ReportStatus.DILAPORKAN),
        syncStatus = SyncStatus.SYNCED,
        createdAt = parsedCreatedAt,
        updatedAt = updatedAt.toEpochMillisOrNull() ?: parsedCreatedAt,
        isArchived = isArchived,
        archiveNote = archiveNote,
        coordinates = coordinates
    )
}

private fun String?.toEpochMillisOrNull(): Long? =
    this?.let { runCatching { OffsetDateTime.parse(it).toInstant().toEpochMilli() }.getOrNull() }
