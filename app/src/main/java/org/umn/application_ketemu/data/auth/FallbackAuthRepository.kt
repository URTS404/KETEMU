package org.umn.application_ketemu.data.auth

import org.umn.application_ketemu.domain.repository.AuthErrorReason
import org.umn.application_ketemu.domain.repository.AuthRepository
import org.umn.application_ketemu.domain.repository.AuthResult
import org.umn.application_ketemu.domain.repository.DataDaftar

/**
 * Autentikasi dua lapis: Supabase lebih dulu, akun demo lokal sebagai cadangan.
 *
 * Alasan: project harus tetap bisa didemokan di kelas walau jaringan kampus
 * sedang buruk atau kuota Supabase habis, sementara akun sungguhan tetap
 * memakai Supabase. Cadangan HANYA dipakai saat Supabase menolak kredensial
 * (bukan saat gangguan jaringan), supaya salah ketik sandi tidak diam-diam
 * "berhasil" lewat akun demo yang kebetulan emailnya sama.
 */
class FallbackAuthRepository(
    private val primary: AuthRepository,
    private val fallback: AuthRepository
) : AuthRepository {

    override suspend fun signIn(email: String, password: String): AuthResult {
        val result = primary.signIn(email, password)
        return if (result is AuthResult.Failure && result.reason == AuthErrorReason.INVALID_CREDENTIALS) {
            fallback.signIn(email, password)
        } else {
            result
        }
    }

    /** Pendaftaran selalu ke sumber utama; akun demo bersifat tetap. */
    override suspend fun signUp(pendaftaran: DataDaftar): AuthResult =
        primary.signUp(pendaftaran)

    /** Kode satpam hanya dikenal oleh server; fallback lokal tidak dipakai. */
    override suspend fun masukSatpam(kode: String): AuthResult =
        when (val hasil = primary.masukSatpam(kode)) {
            is AuthResult.Failure ->
                if (hasil.reason == AuthErrorReason.NETWORK) fallback.masukSatpam(kode) else hasil
            else -> hasil
        }

    override suspend fun sendPasswordReset(email: String): AuthResult {
        val result = primary.sendPasswordReset(email)
        return if (result is AuthResult.Failure && result.reason == AuthErrorReason.NETWORK) {
            fallback.sendPasswordReset(email)
        } else {
            result
        }
    }

    override suspend fun ubahKataSandi(sandiLama: String, sandiBaru: String): AuthResult {
        val hasil = primary.ubahKataSandi(sandiLama, sandiBaru)
        return if (hasil is AuthResult.Failure && hasil.reason == AuthErrorReason.NETWORK) {
            fallback.ubahKataSandi(sandiLama, sandiBaru)
        } else {
            hasil
        }
    }

    override suspend fun signOut() {
        primary.signOut()
        fallback.signOut()
    }
}
