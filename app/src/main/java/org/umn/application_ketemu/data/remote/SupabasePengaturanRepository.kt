package org.umn.application_ketemu.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.Serializable
import org.umn.application_ketemu.domain.model.Pengaturan
import org.umn.application_ketemu.domain.repository.PengaturanRepository

private const val TABLE = "app_settings"
private const val TAG = "Pengaturan"

@Serializable
internal data class PengaturanDto(val key: String, val value: String)

/**
 * [PengaturanRepository] di atas tabel `app_settings` (key-value).
 *
 * RLS: semua pengguna boleh membaca (aplikasi butuh jam pos & teks S&K), hanya
 * ADMIN yang boleh menulis.
 */
class SupabasePengaturanRepository(
    private val client: SupabaseClient
) : PengaturanRepository {

    override suspend fun muat(): Pengaturan = runCatching {
        val baris = client.postgrest.from(TABLE)
            .select()
            .decodeList<PengaturanDto>()
            .associate { it.key to it.value }

        Pengaturan(
            jamBuka = baris[Pengaturan.KEY_JAM_BUKA] ?: Pengaturan.BAWAAN.jamBuka,
            jamTutup = baris[Pengaturan.KEY_JAM_TUTUP] ?: Pengaturan.BAWAAN.jamTutup,
            slaHari = baris[Pengaturan.KEY_SLA]?.toIntOrNull() ?: Pengaturan.BAWAAN.slaHari,
            mengendapHari = baris[Pengaturan.KEY_MENGENDAP]?.toIntOrNull()
                ?: Pengaturan.BAWAAN.mengendapHari,
            teksSnk = baris[Pengaturan.KEY_SNK] ?: Pengaturan.BAWAAN.teksSnk,
            idleLogoutMenit = baris[Pengaturan.KEY_IDLE_LOGOUT]?.toIntOrNull()
                ?: Pengaturan.BAWAAN.idleLogoutMenit
        )
    }.onFailure {
        android.util.Log.w(TAG, "gagal memuat pengaturan: ${it.message}")
    }.getOrDefault(Pengaturan.BAWAAN)

    override suspend fun simpan(pengaturan: Pengaturan): Result<Unit> = runCatching {
        val baris = listOf(
            PengaturanDto(Pengaturan.KEY_JAM_BUKA, pengaturan.jamBuka),
            PengaturanDto(Pengaturan.KEY_JAM_TUTUP, pengaturan.jamTutup),
            PengaturanDto(Pengaturan.KEY_SLA, pengaturan.slaHari.toString()),
            PengaturanDto(Pengaturan.KEY_MENGENDAP, pengaturan.mengendapHari.toString()),
            PengaturanDto(Pengaturan.KEY_SNK, pengaturan.teksSnk),
            PengaturanDto(Pengaturan.KEY_IDLE_LOGOUT, pengaturan.idleLogoutMenit.toString())
        )
        // Upsert: satu baris per key, aman diulang.
        client.postgrest.from(TABLE).upsert(baris)
    }.map { }.onFailure {
        android.util.Log.w(TAG, "gagal menyimpan pengaturan: ${it.message}")
    }
}
