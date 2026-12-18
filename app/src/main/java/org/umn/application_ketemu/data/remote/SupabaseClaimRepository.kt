package org.umn.application_ketemu.data.remote

import android.util.Log
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.Serializable
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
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
import org.umn.application_ketemu.domain.model.Claim
import org.umn.application_ketemu.domain.model.ClaimStatus
import org.umn.application_ketemu.domain.model.HandoverResult
import org.umn.application_ketemu.domain.model.ReportStatus
import org.umn.application_ketemu.domain.repository.ClaimRepository
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

/**
 * Klaim barang di atas tabel `claims`.
 *
 * Keputusan klaim TIDAK menghitung apa pun di klien: trigger `decide_claim`
 * membuat `pickup_code`, dan trigger `apply_claim_to_report` memindahkan status
 * laporan menjadi SIAP_DIAMBIL. Aplikasi hanya menulis niat moderator, sehingga
 * aturan bisnis tetap tunggal di database.
 */
class SupabaseClaimRepository(
    private val client: SupabaseClient
) : ClaimRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cache = MutableStateFlow<List<Claim>>(emptyList())

    init {
        scope.launch {
            while (isActive) {
                runCatching { refresh() }
                delay(REFRESH_INTERVAL_MS)
            }
        }
    }

    suspend fun refresh() {
        val rows = client.postgrest
            .from(TABLE)
            .select(columns = Columns.raw(SELECT_COLUMNS)) {
                order("created_at", Order.DESCENDING)
            }
            .decodeList<ClaimRow>()
        cache.value = rows.mapNotNull { it.toDomain() }
    }

    override fun observeClaims(): Flow<List<Claim>> =
        cache.asStateFlow().onStart { runCatching { refresh() } }

    override fun observePendingClaims(): Flow<List<Claim>> =
        cache.asStateFlow()
            .map { claims -> claims.filter { it.status == ClaimStatus.MENUNGGU }.sortedBy { it.createdAt } }
            .onStart { runCatching { refresh() } }

    override suspend fun getClaim(id: String): Claim? =
        client.postgrest
            .from(TABLE)
            .select(columns = Columns.raw(SELECT_COLUMNS)) { filter { eq("id", id) } }
            .decodeSingleOrNull<ClaimRow>()
            ?.toDomain()

    override suspend fun submit(claim: Claim) {
        client.postgrest.rpc(
            function = "ajukan_klaim",
            parameters = buildJsonObject {
                put("p_report_id", claim.reportId)
                put("p_lost_report_id", claim.lostReportId)
                put("p_proof_description", claim.answer)
                claim.proofPhotoPath?.takeIf { it.isNotBlank() }?.let {
                    put("p_proof_path", it)
                }
            }
        )
        refresh()
    }

    override suspend fun decide(
        claimId: String,
        approve: Boolean,
        decidedBy: String,
        note: String?,
        rejectCode: String?
    ): Claim? = putuskanKlaim(
        claimId = claimId,
        approve = approve,
        decidedBy = decidedBy,
        note = note,
        rejectCode = rejectCode,
        checklist = emptyMap()
    )

    /**
     * Mencatat serah terima barang.
     *
     * Jalur utama memakai RPC `complete_handover` (db/0028) supaya seluruh aturan
     * bisnis dan audit berada di database. Bila migrasi itu belum dijalankan,
     * fungsi tersebut tidak ada dan PostgREST membalas galat "Could not find the
     * function"; pada kondisi itu langkah yang sama dikerjakan dari klien memakai
     * hak akses petugas (RLS `reports_update`). Bedanya hanya pencatatan audit di
     * server, sehingga jalur klien ditandai sebagai cadangan, bukan pengganti.
     */
    override suspend fun putuskanKlaim(
        claimId: String,
        approve: Boolean,
        decidedBy: String,
        note: String?,
        rejectCode: String?,
        checklist: Map<String, Boolean>
    ): Claim? {
        val daftar = buildJsonObject {
            checklist.forEach { (kode, nilai) -> put(kode, nilai) }
        }
        client.postgrest.rpc(
            function = "putuskan_klaim",
            parameters = buildJsonObject {
                put("p_claim_id", claimId)
                put("p_setuju", approve)
                put("p_reason_code", rejectCode)
                put("p_note", note)
                put("p_checklist", daftar)
            }
        )
        refresh()
        return getClaim(claimId)
    }

    /**
     * Membatalkan pengajuan klaim sendiri dengan menghapus barisnya.
     *
     * Penghapusan kini lewat RPC `batalkan_klaim` (db/0051) supaya tercatat di
     * audit_logs; policy DELETE langsung pada claims sudah dicabut.
     */
    override suspend fun batalkanKlaim(claimId: String) {
        client.postgrest.rpc(
            function = "batalkan_klaim",
            parameters = buildJsonObject { put("p_claim_id", claimId) }
        )
        Log.d("Claims", "batalkanKlaim: $claimId dibatalkan")
        refresh()
    }

    override suspend fun serahTerima(
        claimId: String,
        code: String?,
        identityType: String,
        identityNote: String,
        photoPath: String?
    ): HandoverResult {
        val kode = code?.trim().orEmpty()
        client.postgrest.rpc(
            function = "complete_handover",
            parameters = buildJsonObject {
                put("p_claim_id", claimId)
                put("p_code", kode)
                put("p_identity_type", identityType)
                put("p_identity_note", identityNote)
                photoPath?.takeIf { it.isNotBlank() }?.let { put("p_handover_photo_path", it) }
            }
        )
        refresh()
        // Fungsi database sudah menulis audit lengkapnya sendiri.
        return HandoverResult(berhasil = true, auditDiServer = true)
    }

    override suspend fun completeHandover(claimId: String, code: String?): HandoverResult {
        // Jalur lama: dipakai bila pemanggil belum menyertakan identitas.
        return serahTerima(
            claimId = claimId,
            code = code,
            identityType = "KTM",
            identityNote = "Diperiksa manual petugas",
            photoPath = null
        )
    }

    /**
     * Cadangan ketika db/0028 belum dijalankan.
     *
     * Urutannya sengaja sama dengan RPC: periksa klaim, cocokkan kode, tutup
     * laporan temuan, tutup juga laporan hilang pasangannya, lalu beri tahu
     * pemiliknya. Kegagalan satu langkah opsional tidak membatalkan yang lain.
     */
    private suspend fun serahTerimaDiKlien(claimId: String, kode: String): Boolean {
        val klaim = client.postgrest
            .from(TABLE)
            .select(columns = Columns.raw("id,status,pickup_code,report_id,claimant_id")) {
                filter { eq("id", claimId) }
            }
            .decodeSingleOrNull<HandoverClaimRow>()
            ?: error("klaim tidak ditemukan")

        if (runCatching { ClaimStatus.valueOf(klaim.status) }.getOrNull() != ClaimStatus.DISETUJUI) {
            error("klaim belum disetujui")
        }

        val kodeTersimpan = klaim.pickupCode.orEmpty()
        if (kode.isNotEmpty() && kodeTersimpan.isNotEmpty() &&
            !kode.equals(kodeTersimpan, ignoreCase = true)
        ) {
            error("kode pengambilan tidak cocok")
        }

        client.postgrest.from(REPORT_TABLE).update({
            set("status", ReportStatus.SELESAI_DIKLAIM.name)
        }) {
            filter { eq("id", klaim.reportId) }
        }

        // Laporan hilang milik pengklaim yang berpasangan dengan temuan ini ikut
        // ditutup supaya keduanya selesai pada saat yang sama.
        val laporanHilang = runCatching {
            client.postgrest
                .from("matches")
                .select(columns = Columns.raw("lost_report_id")) {
                    filter { eq("found_report_id", klaim.reportId) }
                }
                .decodeList<HandoverMatchRow>()
                .map { it.lostReportId }
        }.getOrDefault(emptyList())

        laporanHilang.forEach { idHilang ->
            val milikPengklaim = runCatching {
                client.postgrest
                    .from(REPORT_TABLE)
                    .select(columns = Columns.raw("id,owner_id,title,status")) {
                        filter { eq("id", idHilang) }
                    }
                    .decodeSingleOrNull<HandoverReportRow>()
            }.getOrNull()?.takeIf { it.ownerId == klaim.claimantId } ?: return@forEach

            runCatching {
                client.postgrest.from(REPORT_TABLE).update({
                    set("status", ReportStatus.SELESAI_DIKLAIM.name)
                }) {
                    filter { eq("id", milikPengklaim.id) }
                }
            }
        }

        runCatching {
            client.postgrest.from("notifications").insert(
                HandoverNotificationInsert(
                    recipientId = klaim.claimantId,
                    actorId = klaim.claimantId,
                    type = "REPORT_STATUS_CHANGED",
                    title = "Barang sudah diambil",
                    message = "Serah terima barang sudah dicatat petugas. Laporan ditutup.",
                    reportId = klaim.reportId
                )
            )
        }

        refresh()
        return true
    }

    private companion object {
        const val TABLE = "claims"
        const val REPORT_TABLE = "reports"
        const val REFRESH_INTERVAL_MS = 20_000L

        /** `profiles` harus diberi nama constraint karena tabel ini punya dua FK ke sana. */
        const val SELECT_COLUMNS =
            "id,report_id,claimant_id,answer,status,decision_note,reject_code,pickup_code,created_at,decided_at," +
                "handed_over_at,lost_report_id,proof_photo_path,identity_type,identity_note,handover_photo_path," +
                // Dua FK ke reports (report_id dan lost_report_id) membuat embed
                // `reports(...)` ambigu setelah db/0051 — sebut constraint-nya.
                "reports!claims_report_id_fkey(id,title,status)," +
                "profiles!claims_claimant_id_fkey(full_name,email)"
    }
}

@kotlinx.serialization.Serializable
private data class ModeratorRow(val id: String = "")

internal fun ClaimRow.toDomain(): Claim? {
    val parsedCreatedAt = createdAt?.toEpochMillisOrNull() ?: return null
    return Claim(
        id = id,
        reportId = reportId,
        reportTitle = reports?.title.orEmpty(),
        claimantId = claimantId,
        claimantName = profiles?.fullName ?: "Pengguna Ketemu",
        claimantEmail = profiles?.email.orEmpty(),
        answer = answer,
        status = runCatching { ClaimStatus.valueOf(status) }.getOrDefault(ClaimStatus.MENUNGGU),
        createdAt = parsedCreatedAt,
        decidedAt = decidedAt?.toEpochMillisOrNull(),
        decidedBy = null,
        decisionNote = decisionNote,
        rejectCode = rejectCode,
        pickupCode = pickupCode,
        reportStatus = reports?.status?.let { runCatching { ReportStatus.valueOf(it) }.getOrNull() },
        handedOverAt = handedOverAt?.toEpochMillisOrNull(),
        lostReportId = lostReportId,
        proofPhotoPath = proofPhotoPath,
        identityType = identityType,
        identityNote = identityNote,
        handoverPhotoPath = handoverPhotoPath
    )
}

private fun String.toEpochMillisOrNull(): Long? =
    runCatching { OffsetDateTime.parse(this).toInstant().toEpochMilli() }.getOrNull()

/** Baris minimal yang dibaca saat mencatat serah terima di sisi klien. */
@kotlinx.serialization.Serializable
private data class HandoverClaimRow(
    val id: String = "",
    val status: String = "",
    @kotlinx.serialization.SerialName("pickup_code") val pickupCode: String? = null,
    @kotlinx.serialization.SerialName("report_id") val reportId: String = "",
    @kotlinx.serialization.SerialName("claimant_id") val claimantId: String = ""
)


/** Laporan hilang milik pengklaim yang ikut ditutup. */
@kotlinx.serialization.Serializable
private data class HandoverReportRow(
    val id: String = "",
    @kotlinx.serialization.SerialName("owner_id") val ownerId: String = "",
    val title: String = "",
    val status: String = ""
)

/** Notifikasi penutup alur untuk pemilik barang. */
@kotlinx.serialization.Serializable
private data class HandoverNotificationInsert(
    @kotlinx.serialization.SerialName("recipient_id") val recipientId: String,
    @kotlinx.serialization.SerialName("actor_id") val actorId: String,
    val type: String,
    val title: String,
    val message: String,
    @kotlinx.serialization.SerialName("report_id") val reportId: String
)


/** Pasangan cocok minimal yang dibaca saat menutup laporan hilang. */
@kotlinx.serialization.Serializable
private data class HandoverMatchRow(
    @kotlinx.serialization.SerialName("lost_report_id") val lostReportId: String = ""
)

/** Hanya dipakai untuk memastikan baris klaim benar-benar terhapus. */
@Serializable
private data class BarisId(val id: String)
