package org.umn.application_ketemu.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * DTO PostgREST untuk tabel `reports`.
 *
 * Sengaja terpisah dari [org.umn.application_ketemu.domain.model.Report]: layer
 * domain tidak boleh bergantung pada bentuk response API (Single Source of Truth,
 * PRD). Pemetaan dilakukan di [SupabaseReportRepository].
 */
@Serializable
internal data class ReportRow(
    val id: String,
    @SerialName("owner_id") val ownerId: String,
    val type: String = "LOST",
    val title: String = "",
    @SerialName("category_id") val categoryId: String? = null,
    @SerialName("last_seen_location") val lastSeenLocation: String = "",
    /** Titik GPS opsional; null untuk laporan lama atau tanpa penanda peta. */
    val latitude: Double? = null,
    val longitude: Double? = null,
    val status: String = "DILAPORKAN",
    @SerialName("is_archived") val isArchived: Boolean = false,
    /** Alasan pengarsipan dari petugas (db/0061). */
    @SerialName("archive_note") val archiveNote: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    /**
     * Foto laporan yang boleh dilihat semua pengguna (db/0062): hanya terisi
     * untuk laporan TEMUAN yang sudah diverifikasi petugas (status >=
     * DISERAHKAN_KE_POS). Laporan HILANG & temuan belum diverifikasi: null.
     */
    @SerialName("photo_url") val photoUrl: String? = null,
    @SerialName("pos_locations") val posLocation: PosRow? = null,
    val profiles: ProfileRow? = null,
    /**
     * Detail barang (deskripsi & foto) dari tabel `report_private_details`
     * (db/0051). RLS hanya mengembalikan baris untuk pemilik laporan dan
     * petugas; pengguna lain menerima null sehingga deskripsinya tersembunyi.
     */
    @SerialName("report_private_details")
    val privateDetails: ReportPrivateRow? = null
)

/** Detail barang yang hanya boleh dibaca pemilik laporan & petugas. */
@Serializable
internal data class ReportPrivateRow(
    val description: String = "",
    @SerialName("photo_url") val photoUrl: String? = null
)

@Serializable
internal data class PosRow(
    val id: String = "",
    val name: String = "",
    val building: String = ""
)

@Serializable
internal data class ProfileRow(
    @SerialName("full_name") val fullName: String = ""
)

/**
 * Kolom PostgREST untuk [ReportRow], termasuk relasi pos & profil pelapor agar
 * nama pos dan pelapor tidak perlu query tambahan (N+1).
 *
 * Dipakai bersama [SupabaseReportRepository] dan [SupabaseMatchRepository]
 * supaya kedua jalur selalu membaca bentuk baris yang sama.
 */
internal const val REPORT_SELECT_COLUMNS =
    "id,owner_id,type,title,category_id,last_seen_location," +
        "latitude,longitude,status,is_archived,archive_note,created_at,updated_at,photo_url," +
        "pos_locations(id,name,building),profiles(full_name)," +
        "report_private_details(description,photo_url)"

/**
 * Daftar kolom lama (sebelum db/0061). Dipakai sebagai cadangan bila server
 * belum memiliki kolom `archive_note`: PostgREST membalas 400 untuk seluruh
 * query bila satu kolom di daftar belum ada, sehingga daftar Beranda bisa
 * kosong total. Jalur baca mencoba [REPORT_SELECT_COLUMNS] dulu lalu mundur
 * ke daftar ini.
 */
internal const val REPORT_SELECT_COLUMNS_LAMA =
    "id,owner_id,type,title,category_id,last_seen_location," +
        "latitude,longitude,status,is_archived,created_at,updated_at,photo_url," +
        "pos_locations(id,name,building),profiles(full_name)," +
        "report_private_details(description,photo_url)"
