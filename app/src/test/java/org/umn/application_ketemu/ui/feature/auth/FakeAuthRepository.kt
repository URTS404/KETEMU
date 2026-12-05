package org.umn.application_ketemu.ui.feature.auth

import org.umn.application_ketemu.domain.model.UserProfile
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.domain.repository.AuthErrorReason
import org.umn.application_ketemu.domain.repository.AuthRepository
import org.umn.application_ketemu.domain.repository.AuthResult
import org.umn.application_ketemu.domain.repository.DataDaftar

/**
 * Implementasi [AuthRepository] untuk pengujian JVM (tanpa jaringan).
 *
 * Meniru perilaku Supabase Auth dengan data di memori agar ViewModel tetap bisa
 * diuji tanpa emulator dan tanpa koneksi.
 */
class FakeAuthRepository : AuthRepository {

    private val users = mutableMapOf<String, String>()

    var networkError = false
    var emailTaken = false

    fun addUser(email: String, password: String) {
        users[email.trim().lowercase()] = password
    }

    override suspend fun signIn(email: String, password: String): AuthResult {
        if (networkError) return AuthResult.Failure(AuthErrorReason.NETWORK)
        val normalized = email.trim().lowercase()
        val stored = users[normalized]
        return if (stored == null || stored != password) {
            AuthResult.Failure(AuthErrorReason.INVALID_CREDENTIALS)
        } else {
            AuthResult.Success(profileFor(normalized))
        }
    }

    override suspend fun signUp(pendaftaran: DataDaftar): AuthResult {
        if (networkError) return AuthResult.Failure(AuthErrorReason.NETWORK)
        val normalized = pendaftaran.email.trim().lowercase()
        if (emailTaken || users.containsKey(normalized)) {
            return AuthResult.Failure(AuthErrorReason.USER_ALREADY_EXISTS)
        }
        users[normalized] = pendaftaran.password
        return AuthResult.Success(
            profileFor(normalized, pendaftaran.fullName).copy(
                role = pendaftaran.role,
                fakultas = pendaftaran.fakultas,
                pekerjaan = pendaftaran.pekerjaan
            )
        )
    }

    override suspend fun masukSatpam(kode: String): AuthResult {
        if (networkError) return AuthResult.Failure(AuthErrorReason.NETWORK)
        val bersih = org.umn.application_ketemu.core.util.KodeSatpam.rapikan(kode)
        if (!org.umn.application_ketemu.core.util.KodeSatpam.valid(bersih)) {
            return AuthResult.Failure(AuthErrorReason.KODE_SATPAM_INVALID)
        }
        val email = org.umn.application_ketemu.core.util.KodeSatpam.emailUntuk(bersih)
        users[email] = bersih
        return AuthResult.Success(profileFor(email, "Petugas Satpam").copy(role = UserRole.SATPAM))
    }

    override suspend fun sendPasswordReset(email: String): AuthResult {
        if (networkError) return AuthResult.Failure(AuthErrorReason.NETWORK)
        return AuthResult.Success(null)
    }

    override suspend fun ubahKataSandi(sandiLama: String, sandiBaru: String): AuthResult {
        if (networkError) return AuthResult.Failure(AuthErrorReason.NETWORK)
        val email = users.entries.firstOrNull { true }?.key
            ?: return AuthResult.Failure(AuthErrorReason.INVALID_CREDENTIALS)
        if (users[email] != sandiLama) {
            return AuthResult.Failure(AuthErrorReason.INVALID_CREDENTIALS)
        }
        users[email] = sandiBaru
        return AuthResult.Success(null)
    }

    override suspend fun signOut() = Unit

    private fun profileFor(email: String, fullName: String? = null): UserProfile = UserProfile(
        id = "user-" + email.substringBefore('@'),
        fullName = fullName ?: email.substringBefore('@')
            .replace('.', ' ')
            .replaceFirstChar { it.uppercase() },
        email = email,
        nimNidn = "",
        role = UserRole.USER,
        isVerified = true
    )
}
