package org.umn.application_ketemu.data.auth

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.umn.application_ketemu.data.remote.ProfileDto
import org.umn.application_ketemu.domain.model.UserProfile
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.domain.repository.AuthErrorReason
import org.umn.application_ketemu.core.util.KodeSatpam
import org.umn.application_ketemu.domain.repository.AuthRepository
import org.umn.application_ketemu.domain.repository.AuthResult
import org.umn.application_ketemu.domain.repository.DataDaftar
import org.umn.application_ketemu.domain.repository.StatusAkunAktif

/** Hasil pemulihan sesi tersimpan saat aplikasi dibuka. */
sealed interface HasilPemulihanSesi {
    /** Tidak ada sesi tersimpan. */
    data object TidakAdaSesi : HasilPemulihanSesi

    /** Sesi sah — profil siap dipakai. */
    data class Aktif(val profil: UserProfile) : HasilPemulihanSesi

    /** Sesi ada, tetapi akun sudah diblokir admin: token dihapus, tampilkan layar blokir. */
    data class Diblokir(val alasan: String?) : HasilPemulihanSesi
}

/**
 * Implementasi [AuthRepository] memakai Supabase Auth (email + kata sandi).
 *
 * Kredensial dibaca dari BuildConfig yang bersumber dari local.properties
 * (tidak pernah di-commit). Client dibuat malas ([lazy]) sehingga aplikasi
 * tetap bisa dibuka tanpa memanggil jaringan sampai pengguna benar-benar
 * mencoba masuk/daftar.
 */
private const val TAG = "Auth"

class SupabaseAuthRepository(
    private val client: SupabaseClient = org.umn.application_ketemu.data.remote.SupabaseProvider.client
) : AuthRepository {

    override suspend fun signIn(email: String, password: String): AuthResult = try {
        client.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
        // Status akun dibaca lewat RPC SECURITY DEFINER karena baris profiles
        // milik akun blokir disembunyikan RLS. Bila migrasi 0045 belum ada,
        // jatuh ke fungsi lama 0014 (tanpa alasan).
        val status = statusAkun()
        if (status != null) {
            if (status["is_banned"]?.jsonPrimitive?.booleanOrNull == true) {
                val alasan = status["banned_reason"]?.jsonPrimitive?.contentOrNull
                runCatching { client.auth.signOut() }
                return AuthResult.Failure(AuthErrorReason.ACCOUNT_BLOCKED, alasan)
            }
        } else if (isSelfBanned()) {
            runCatching { client.auth.signOut() }
            return AuthResult.Failure(AuthErrorReason.ACCOUNT_BLOCKED)
        }
        val user = client.auth.currentUserOrNull()?.let { resolveProfile(it) }
        when {
            user == null -> AuthResult.Failure(AuthErrorReason.INVALID_CREDENTIALS)
            user.isBanned -> {
                // Akun diblokir admin: tutup sesi lagi supaya token tidak
                // tertinggal di perangkat, lalu laporkan alasannya ke layar.
                runCatching { client.auth.signOut() }
                AuthResult.Failure(AuthErrorReason.ACCOUNT_BLOCKED, user.bannedReason)
            }
            else -> AuthResult.Success(user)
        }
    } catch (e: Exception) {
        AuthResult.Failure(e.toAuthErrorReason())
    }

    override suspend fun signUp(pendaftaran: DataDaftar): AuthResult = try {
        client.auth.signUpWith(Email) {
            this.email = pendaftaran.email
            this.password = pendaftaran.password
            this.data = buildJsonObject {
                put("full_name", pendaftaran.fullName)
                put("nim_nidn", pendaftaran.nimNidn)
                put("phone", pendaftaran.phone)
                put("role", pendaftaran.role.name)
                pendaftaran.fakultas?.let { put("fakultas", it) }
                pendaftaran.pekerjaan?.let { put("pekerjaan", it) }
                pendaftaran.kodeSatpam?.let { put("kode_satpam", it) }
            }
        }
        // Sumber kebenaran "sudah punya sesi" adalah currentSessionOrNull(), bukan
        // nilai balik signUpWith: GoTrue tetap mengembalikan objek user walau
        // sesi belum dibuat (kasus Confirm email aktif).
        val session = client.auth.currentSessionOrNull()
        if (session == null) {
            // Confirm email aktif -> pengguna harus klik tautan dulu.
            AuthResult.Success(null)
        } else {
            AuthResult.Success(client.auth.currentUserOrNull()?.let { resolveProfile(it) })
        }
    } catch (e: Exception) {
        android.util.Log.e("SupabaseAuth", "signUp gagal: ${e.javaClass.simpleName}: ${e.message}", e)
        AuthResult.Failure(e.toAuthErrorReason())
    }

    /**
     * Masuk satpam dengan kode 10 karakter.
     *
     * Kode adalah kredensial sekaligus kata sandi; email akun diturunkan dari
     * kode sehingga satpam tidak perlu email kampus. Pemakaian pertama sebuah
     * kode mendaftarkan akunnya (server memvalidasi kode lewat trigger), dan
     * pemakaian berikutnya hanya masuk seperti biasa.
     */
    override suspend fun masukSatpam(kode: String): AuthResult {
        val bersih = KodeSatpam.rapikan(kode)
        if (!KodeSatpam.valid(bersih)) {
            return AuthResult.Failure(AuthErrorReason.KODE_SATPAM_INVALID)
        }
        val email = KodeSatpam.emailUntuk(bersih)

        val masuk = signIn(email, bersih)
        if (masuk !is AuthResult.Failure || masuk.reason != AuthErrorReason.INVALID_CREDENTIALS) {
            return masuk
        }

        // Belum pernah dipakai: daftarkan sekaligus. Server menolak bila kode
        // tidak ada di tabel kode_satpam atau sudah kedaluwarsa.
        val daftar = signUp(
            DataDaftar(
                fullName = "Petugas KETEMU",
                email = email,
                nimNidn = "",
                phone = "",
                password = bersih,
                role = UserRole.SATPAM,
                kodeSatpam = bersih
            )
        )
        return daftar
    }

    /**
     * Profil akhir = metadata auth sebagai cadangan + baris `profiles` sebagai
     * sumber kebenaran. Peran dibaca dari tabel supaya perubahan peran oleh
     * admin (mis. USER -> STAFF) langsung berlaku pada login berikutnya.
     */
    /**
     * Apakah akun yang sedang login sedang diblokir.
     *
     * Tidak bisa dibaca lewat SELECT biasa: policy RESTRICTIVE 0011 menyembunyikan
     * baris `profiles` milik akun terblokir (itu memang tujuannya). Fungsi
     * SECURITY DEFINER `my_account_banned()` (0014) menjawab satu bit informasi
     * tanpa membuka kolom lain.
     */
    private suspend fun statusAkun(): JsonObject? = runCatching {
        client.postgrest.rpc("my_account_status").decodeAs<JsonObject>()
    }.onFailure {
        android.util.Log.w("SupabaseAuth", "status akun (0045) belum tersedia: ${it.message}")
    }.getOrNull()

    private suspend fun isSelfBanned(): Boolean = runCatching {
        client.postgrest.rpc("my_account_banned").decodeAs<Boolean>()
    }.onFailure {
        android.util.Log.w("SupabaseAuth", "cek blokir gagal: ${it.message}")
    }.getOrDefault(false)

    private suspend fun resolveProfile(user: UserInfo): UserProfile {
        val fallback = user.metadataUserProfile()
        val row = runCatching {
            client.postgrest
                .from(TABLE_PROFILES)
                .select(columns = Columns.raw("id,email,full_name,nim_nidn,phone,role,is_verified,fakultas,pekerjaan")) {
                    filter { eq("id", user.id) }
                }
                .decodeSingleOrNull<ProfileDto>()
        }.onFailure {
            android.util.Log.e("SupabaseAuth", "profil gagal dimuat: ${it.javaClass.simpleName}: ${it.message}")
        }.getOrNull()

        if (row == null) {
            android.util.Log.w("SupabaseAuth", "profil tidak ditemukan untuk id=${user.id}; pakai metadata")
            return fallback
        }
        android.util.Log.i("SupabaseAuth", "profil dimuat: role=${row.role} verified=${row.isVerified}")

        return UserProfile(
            id = row.id.ifBlank { fallback.id },
            fullName = row.fullName?.ifBlank { null } ?: fallback.fullName,
            email = row.email?.ifBlank { null } ?: fallback.email,
            nimNidn = row.nimNidn.orEmpty(),
            phone = row.phone?.ifBlank { null } ?: fallback.phone,
            role = runCatching { UserRole.valueOf(row.role) }.getOrDefault(UserRole.USER),
            isVerified = row.isVerified,
            fakultas = row.fakultas?.ifBlank { null },
            pekerjaan = row.pekerjaan?.ifBlank { null }
        )
    }

    override suspend fun sendPasswordReset(email: String): AuthResult = try {
        client.auth.resetPasswordForEmail(email = email)
        AuthResult.Success(null)
    } catch (e: Exception) {
        AuthResult.Failure(e.toAuthErrorReason())
    }

    /**
     * Mengembalikan status akun bila Supabase masih menyimpan sesi login (token
     * dimuat dari penyimpanan). Dipakai saat aplikasi dibuka agar pengguna
     * tidak perlu login ulang.
     *
     * **Blokir diperiksa di sini** (bukan hanya saat login): akun yang diblokir
     * admin tidak boleh kembali masuk lewat sesi tersimpan. Token dihapus dan
     * hasilnya [HasilPemulihanSesi.Diblokir] supaya aplikasi menampilkan layar
     * blokir beserta alasannya.
     */
    suspend fun restoreSession(): HasilPemulihanSesi {
        // Tunggu Auth selesai memuat sesi dari penyimpanan; tanpa ini
        // currentUserOrNull() bisa mengembalikan null saat aplikasi baru dibuka.
        runCatching { client.auth.awaitInitialization() }
        val user = runCatching { client.auth.currentUserOrNull() }.getOrNull()
        android.util.Log.i("SupabaseAuth", "restore: user=" + user?.email)
        if (user == null) return HasilPemulihanSesi.TidakAdaSesi
        android.util.Log.i("SupabaseAuth", "sesi tersimpan ditemukan untuk " + user.email)

        val status = cekStatusAkun()
        if (status?.isBanned == true) {
            runCatching { client.auth.signOut() }
            android.util.Log.i("SupabaseAuth", "sesi tersimpan DIBLOKIR: ${user.email}")
            return HasilPemulihanSesi.Diblokir(status.bannedReason)
        }

        val profil = resolveProfile(user)
        // Sinkronkan verifikasi/peran terbaru supaya UI langsung benar setelah
        // membuka aplikasi, tanpa menunggu polling pertama.
        val sinkron = if (status != null) {
            profil.copy(
                isVerified = status.isVerified,
                role = status.role ?: profil.role
            )
        } else {
            profil
        }
        return HasilPemulihanSesi.Aktif(sinkron)
    }

    /**
     * Status akun aktif dari RPC `my_account_status` (db/0045).
     *
     * Mengembalikan null bila RPC belum ada / jaringan gagal — pemanggil
     * (polling di AppContainer) melewati iterasi itu tanpa mengubah sesi.
     * Bila RPC belum ada tetapi fungsi lama `my_account_banned` menyatakan
     * diblokir, tetap laporkan blokir.
     */
    override suspend fun cekStatusAkun(): StatusAkunAktif? {
        val json = statusAkun()
        if (json == null) {
            return if (isSelfBanned()) {
                StatusAkunAktif(isBanned = true, isVerified = true)
            } else {
                null
            }
        }
        return StatusAkunAktif(
            isBanned = json["is_banned"]?.jsonPrimitive?.booleanOrNull == true,
            bannedReason = json["banned_reason"]?.jsonPrimitive?.contentOrNull,
            isVerified = json["is_verified"]?.jsonPrimitive?.booleanOrNull ?: true,
            role = json["role"]?.jsonPrimitive?.contentOrNull?.let { nama ->
                runCatching { UserRole.valueOf(nama) }.getOrNull()
            }
        )
    }

    override suspend fun ubahKataSandi(sandiLama: String, sandiBaru: String): AuthResult = try {
        val email = client.auth.currentUserOrNull()?.email
            ?: return AuthResult.Failure(AuthErrorReason.NETWORK)
        // Verifikasi sandi lama dengan login ulang; bila salah, jangan ubah apa pun.
        try {
            client.auth.signInWith(Email) {
                this.email = email
                this.password = sandiLama
            }
        } catch (_: Exception) {
            return AuthResult.Failure(AuthErrorReason.INVALID_CREDENTIALS)
        }
        client.auth.updateUser { password = sandiBaru }
        AuthResult.Success(null)
    } catch (e: Exception) {
        AuthResult.Failure(e.toAuthErrorReason())
    }

    override suspend fun signOut() {        try {
            client.auth.signOut()
        } catch (_: Exception) {
            // Best-effort; sesi lokal tetap dibersihkan oleh SessionStore.
        }
    }

    private companion object {
        const val TABLE_PROFILES = "profiles"
    }
}

/** Memetakan pengecualian Supabase/ktor menjadi alasan yang ramah pengguna. */
private fun Exception.toAuthErrorReason(): AuthErrorReason {
    val message = message.orEmpty()
    return when {
        message.contains("Invalid login credentials", ignoreCase = true) ->
            AuthErrorReason.INVALID_CREDENTIALS
        message.contains("User already registered", ignoreCase = true) ->
            AuthErrorReason.USER_ALREADY_EXISTS
        message.contains("domain kampus", ignoreCase = true) ->
            AuthErrorReason.CAMPUS_DOMAIN_REQUIRED
        message.contains("kode satpam", ignoreCase = true) ->
            AuthErrorReason.KODE_SATPAM_INVALID
        message.contains("rate limit", ignoreCase = true) ||
            message.contains("rate_limit", ignoreCase = true) ->
            AuthErrorReason.RATE_LIMITED
        else -> AuthErrorReason.NETWORK
    }
}

/** Memetakan [UserInfo] Supabase ke [UserProfile] yang dipakai seluruh aplikasi. */
private fun UserInfo.metadataUserProfile(): UserProfile {
    val metadata = userMetadata
    val fullName = metadata?.stringValue("full_name")
        ?: email?.substringBefore('@')?.toDisplayName()
        ?: "Pengguna Ketemu"
    return UserProfile(
        id = id,
        fullName = fullName,
        email = email.orEmpty(),
        fakultas = metadata?.stringValue("fakultas"),
        pekerjaan = metadata?.stringValue("pekerjaan"),
        nimNidn = metadata?.stringValue("nim_nidn").orEmpty(),
        phone = metadata?.stringValue("phone").orEmpty(),
        role = UserRole.USER,
        isVerified = true
    )
}

private fun Map<String, JsonElement>.stringValue(key: String): String? =
    this[key]?.jsonPrimitive?.contentOrNull

/** "budi.santoso" -> "Budi Santoso" agar sapaan terasa wajar. */
private fun String.toDisplayName(): String =
    split('.', '_', '-')
        .filter { it.isNotBlank() }
        .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
        .ifBlank { "Pengguna Ketemu" }
