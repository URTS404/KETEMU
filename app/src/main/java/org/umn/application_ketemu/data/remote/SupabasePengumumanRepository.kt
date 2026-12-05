package org.umn.application_ketemu.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.umn.application_ketemu.domain.model.Pengumuman
import org.umn.application_ketemu.domain.model.TargetPengumuman
import org.umn.application_ketemu.domain.repository.PengumumanRepository

private const val TABLE = "announcements"
private const val TAG = "Pengumuman"

@Serializable
internal data class PengumumanDto(
    val id: String = "",
    val judul: String = "",
    val pesan: String = "",
    @SerialName("target_type") val targetType: String = "SEMUA",
    @SerialName("target_nilai") val targetNilai: String? = null,
    @SerialName("dibuat_oleh") val dibuatOleh: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("publish_at") val publishAt: String? = null,
    val aktif: Boolean? = null
)

/** Payload INSERT: kolom yang boleh diisi klien. */
@Serializable
internal data class PengumumanSisip(
    val judul: String,
    val pesan: String,
    @SerialName("target_type") val targetType: String,
    @SerialName("target_nilai") val targetNilai: String?,
    @SerialName("publish_at") val publishAt: String
)

/**
 * [PengumumanRepository] di atas tabel `announcements`.
 *
 * Semua pengguna boleh membaca (pengumuman tampil di lonceng notifikasi),
 * tetapi hanya ADMIN yang bisa menulis — dijaga policy `announcements_tulis`.
 */
class SupabasePengumumanRepository(
    private val client: SupabaseClient
) : PengumumanRepository {

    override suspend fun daftar(): List<Pengumuman> = runCatching {
        client.postgrest.from(TABLE)
            .select { order("created_at", Order.DESCENDING) }
            .decodeList<PengumumanDto>()
            .map { it.keModel() }
    }.onFailure {
        android.util.Log.w(TAG, "gagal memuat pengumuman: ${it.message}")
    }.getOrDefault(emptyList())

    override suspend fun kirim(pengumuman: Pengumuman): Result<Unit> = runCatching {
        client.postgrest.from(TABLE).insert(
            PengumumanSisip(
                judul = pengumuman.judul.trim(),
                pesan = pengumuman.pesan.trim(),
                targetType = pengumuman.target.name,
                targetNilai = pengumuman.targetNilai?.trim()?.ifBlank { null },
                publishAt = java.time.Instant.ofEpochMilli(
                    pengumuman.publishAt.takeIf { it > 0 } ?: System.currentTimeMillis()
                ).toString()
            )
        )
    }.map { }.onFailure {
        android.util.Log.w(TAG, "gagal mengirim pengumuman: ${it.message}")
    }

    private fun PengumumanDto.keModel() = Pengumuman(
        id = id,
        judul = judul,
        pesan = pesan,
        target = runCatching { TargetPengumuman.valueOf(targetType) }
            .getOrDefault(TargetPengumuman.SEMUA),
        targetNilai = targetNilai,
        dibuatOleh = dibuatOleh,
        dibuatPada = createdAt.toEpochMillisAtauNol(),
        // Baris lama (sebelum db/0040) tidak punya publish_at; pakai created_at
        // supaya dialog tetap bisa menampilkan "kapan pengumuman diberikan".
        publishAt = publishAt.toEpochMillisAtauNol()
            .takeIf { it > 0 } ?: createdAt.toEpochMillisAtauNol(),
        aktif = aktif ?: true
    )

    private fun String?.toEpochMillisAtauNol(): Long =
        this?.let {
            runCatching {
                java.time.OffsetDateTime.parse(it).toInstant().toEpochMilli()
            }.getOrNull()
        } ?: 0L
}
