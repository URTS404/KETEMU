package org.umn.application_ketemu.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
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
import org.umn.application_ketemu.domain.model.UserProfile
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.domain.repository.UserRepository

/**
 * [UserRepository] di atas tabel `profiles` Supabase.
 *
 * Hak aksesnya dijaga dua lapis: aplikasi hanya menampilkan aksi admin kepada
 * peran ADMIN, dan RLS `profiles_admin_all` menolak UPDATE dari peran lain.
 * Jadi walaupun tombolnya dipaksa muncul, server tetap menolak.
 */
private const val TAG = "SupabaseUser"

class SupabaseUserRepository(
    private val client: SupabaseClient
) : UserRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cache = MutableStateFlow<List<UserProfile>>(emptyList())

    init {
        scope.launch {
            while (isActive) {
                runCatching { load() }
                delay(REFRESH_INTERVAL_MS)
            }
        }
    }

    override fun observeUsers(): StateFlow<List<UserProfile>> = cache.asStateFlow()

    override suspend fun refresh() {
        load()
    }

    override suspend fun setRole(userId: String, role: UserRole): UserProfile? {
        client.postgrest
            .from(TABLE)
            .update({ set("role", role.name) }) { filter { eq("id", userId) } }
        return reloadAndFind(userId)
    }

    override suspend fun setVerified(userId: String, verified: Boolean): UserProfile? {
        client.postgrest
            .from(TABLE)
            .update({ set("is_verified", verified) }) { filter { eq("id", userId) } }
        return reloadAndFind(userId)
    }

    override suspend fun updateFakultas(userId: String, fakultas: String): UserProfile? {
        client.postgrest
            .from(TABLE)
            .update({ set("fakultas", fakultas.trim()) }) { filter { eq("id", userId) } }
        return reloadAndFind(userId)
    }

    override suspend fun updatePhone(userId: String, phone: String): UserProfile? {
        client.postgrest
            .from(TABLE)
            .update({ set("phone", phone.trim().ifBlank { null }) }) { filter { eq("id", userId) } }
        return reloadAndFind(userId)
    }

    override suspend fun setBanned(userId: String, banned: Boolean, alasan: String?): UserProfile? {
        val adminId = runCatching { client.auth.currentUserOrNull()?.id }.getOrNull()
        val hasil = runCatching {
            client.postgrest
                .from(TABLE)
                .update({
                    set("is_banned", banned)
                    set("banned_reason", (if (banned) alasan?.trim()?.ifBlank { null } else null) as String?)
                    set("banned_at", (if (banned) java.time.Instant.now().toString() else null) as String?)
                    set("banned_by", (if (banned) adminId else null) as String?)
                }) { filter { eq("id", userId) } }
        }
        // Sebelum db/0045 dijalankan kolom alasan belum ada: blokir tetap
        // tersimpan (tanpa alasan) supaya fitur inti tidak ikut mati.
        if (hasil.isFailure) {
            android.util.Log.w(TAG, "kolom blokir baru belum ada, memakai is_banned saja: ${hasil.exceptionOrNull()?.message}")
            client.postgrest
                .from(TABLE)
                .update({ set("is_banned", banned) }) { filter { eq("id", userId) } }
        }
        return reloadAndFind(userId)
    }

    private suspend fun reloadAndFind(userId: String): UserProfile? {
        load()
        return cache.value.firstOrNull { it.id == userId }
    }

    private suspend fun load() {
        val rows = runCatching {
            client.postgrest
                .from(TABLE)
                .select(columns = Columns.raw(SELECT_COLUMNS)) { order("full_name", Order.ASCENDING) }
                .decodeList<ProfileDto>()
        }.getOrElse { galat ->
            // Sebelum db/0045 dijalankan, kolom banned_reason belum ada dan
            // seluruh SELECT akan ditolak. Jatuhkan ke kolom lama agar daftar
            // pengguna tetap tampil; alasan blokir menyusul setelah migrasi.
            android.util.Log.w(TAG, "SELECT dengan banned_reason gagal, memakai kolom lama: ${galat.message}")
            client.postgrest
                .from(TABLE)
                .select(columns = Columns.raw(SELECT_COLUMNS_LAMA)) { order("full_name", Order.ASCENDING) }
                .decodeList<ProfileDto>()
        }
        cache.value = rows.mapNotNull { it.toProfile() }
    }

    override suspend fun setPosDanShift(
        userId: String,
        posId: String?,
        shift: org.umn.application_ketemu.domain.model.StatusShift
    ): UserProfile? = runCatching {
        client.postgrest.from(TABLE).update({
            set("pos_id", posId)
            set("shift_status", shift.name)
        }) {
            filter { eq("id", userId) }
        }
        refresh()
        cache.value.firstOrNull { it.id == userId }
    }.map { it }.onFailure {
        android.util.Log.w(TAG, "gagal menyimpan pos/shift $userId: ${it.message}")
    }.getOrNull()

    private fun ProfileDto.toProfile(): UserProfile? {
        val resolvedEmail = email ?: return null
        return UserProfile(
            id = id,
            fullName = fullName ?: resolvedEmail.substringBefore('@'),
            email = resolvedEmail,
            nimNidn = nimNidn.orEmpty(),
            phone = phone.orEmpty(),
            role = runCatching { UserRole.valueOf(role) }.getOrDefault(UserRole.USER),
            isVerified = isVerified,
            isBanned = isBanned,
            bannedReason = bannedReason,
            fakultas = fakultas,
            pekerjaan = pekerjaan,
            posId = posId,
            shiftStatus = org.umn.application_ketemu.domain.model.StatusShift.dariNama(shiftStatus)
        )
    }

    private companion object {
        const val TABLE = "profiles"
        const val REFRESH_INTERVAL_MS = 20_000L
        const val SELECT_COLUMNS =
            "id,email,full_name,nim_nidn,phone,role,is_verified,is_banned,banned_reason,fakultas,pekerjaan,pos_id,shift_status"
        const val SELECT_COLUMNS_LAMA =
            "id,email,full_name,nim_nidn,phone,role,is_verified,is_banned,fakultas,pekerjaan,pos_id,shift_status"
    }
}
