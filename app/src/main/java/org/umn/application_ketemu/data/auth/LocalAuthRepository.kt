package org.umn.application_ketemu.data.auth

import kotlinx.coroutines.flow.MutableStateFlow
import org.umn.application_ketemu.core.util.KodeSatpam
import org.umn.application_ketemu.domain.model.UserProfile
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.domain.repository.AuthErrorReason
import org.umn.application_ketemu.domain.repository.AuthRepository
import org.umn.application_ketemu.domain.repository.AuthResult
import org.umn.application_ketemu.domain.repository.DataDaftar

/** Satu akun lokal: profil kampus beserta kata sandinya (hanya di memori). */
data class LocalAccount(
    val profile: UserProfile,
    val password: String
)

/**
 * Baris kredensial yang ditampilkan di layar Login.
 *
 * Tujuannya agar penguji/pengguna tidak perlu membuka kode untuk mengetahui akun
 * mana yang bisa dipakai — cukup membaca kartu di layar login lalu menyalinnya.
 */
data class TrialAccount(
    val roleLabel: String,
    val fullName: String,
    val email: String,
    val password: String
)

/**
 * Autentikasi LOKAL (tanpa jaringan) untuk fase UI-first.
 *
 * Menggantikan pemakaian Supabase Auth pada `AppContainer`: kredensial diperiksa
 * terhadap akun yang memang sudah ada di aplikasi, sehingga login berjalan penuh
 * secara offline — tidak ada lagi tombol "Masuk sebagai Demo" yang melewati
 * pemeriksaan kata sandi.
 *
 * Aturan kata sandi: **sandi setiap akun = NIM/NIDN-nya**, mengikuti kebiasaan
 * akun kampus dan mudah diingat saat presentasi.
 *
 * Sumber akun:
  *  - tidak ada akun bawaan (data dummy sudah dihapus),
 *  - akun baru dari layar "Daftar" ditambahkan ke daftar yang sama, sehingga
 *    langsung dapat dipakai login pada sesi tersebut.
 *
 * Catatan fase berikutnya (M3): kelas ini diganti Supabase Auth + DataStore,
 * sementara [SupabaseAuthRepository] tetap disimpan sebagai rujukan migrasi.
 */
class LocalAuthRepository(
    initialAccounts: List<LocalAccount> = DEFAULT_ACCOUNTS
) : AuthRepository {

    private val accounts = MutableStateFlow(initialAccounts)

    /** Email akun yang terakhir berhasil masuk; dipakai ubah kata sandi lokal. */
    private var lastEmail: String? = null

    override suspend fun signIn(email: String, password: String): AuthResult {
        val normalized = email.trim().lowercase()
        val account = accounts.value.firstOrNull { it.profile.email.lowercase() == normalized }
            ?: return AuthResult.Failure(AuthErrorReason.INVALID_CREDENTIALS)

        if (account.password != password) {
            return AuthResult.Failure(AuthErrorReason.INVALID_CREDENTIALS)
        }
        lastEmail = normalized
        return AuthResult.Success(account.profile)
    }

    override suspend fun signUp(pendaftaran: DataDaftar): AuthResult {
        val fullName = pendaftaran.fullName
        val email = pendaftaran.email
        val nimNidn = pendaftaran.nimNidn
        val phone = pendaftaran.phone
        val password = pendaftaran.password
        val normalized = email.trim().lowercase()
        val alreadyRegistered = accounts.value.any {
            it.profile.email.lowercase() == normalized
        }
        if (alreadyRegistered) {
            return AuthResult.Failure(AuthErrorReason.USER_ALREADY_EXISTS)
        }

        val profile = UserProfile(
            id = "user-" + normalized.substringBefore('@'),
            fullName = fullName.trim(),
            email = normalized,
            nimNidn = nimNidn.trim(),
            phone = phone.trim(),
            role = pendaftaran.role,
            isVerified = true,
            fakultas = pendaftaran.fakultas,
            pekerjaan = pendaftaran.pekerjaan
        )
        accounts.value = accounts.value + LocalAccount(profile, password)
        return AuthResult.Success(profile)
    }

    /**
     * Masuk satpam memakai kode 10 karakter pada mode lokal.
     *
     * Pemakaian pertama kode membuat akun satpam lokal (sama seperti perilaku
     * server), pemakaian berikutnya hanya mencocokkan email turunan + kode.
     */
    override suspend fun masukSatpam(kode: String): AuthResult {
        val bersih = KodeSatpam.rapikan(kode)
        if (!KodeSatpam.valid(bersih)) {
            return AuthResult.Failure(AuthErrorReason.KODE_SATPAM_INVALID)
        }
        val email = KodeSatpam.emailUntuk(bersih)
        val ada = accounts.value.firstOrNull { it.profile.email == email }
        if (ada != null) {
            return if (ada.password == bersih) {
                AuthResult.Success(ada.profile)
            } else {
                AuthResult.Failure(AuthErrorReason.INVALID_CREDENTIALS)
            }
        }
        val profil = UserProfile(
            id = "satpam-" + bersih,
            fullName = "Petugas Satpam",
            email = email,
            nimNidn = "",
            phone = "",
            role = UserRole.SATPAM,
            isVerified = true
        )
        accounts.value = accounts.value + LocalAccount(profil, bersih)
        return AuthResult.Success(profil)
    }

    /**
     * Simulasi lokal pengiriman tautan reset.
     *
     * Tidak ada email yang benar-benar dikirim pada fase UI-first; layar hanya
     * menampilkan konfirmasi bahwa permintaan sudah diproses.
     */
    override suspend fun sendPasswordReset(email: String): AuthResult = AuthResult.Success(null)

    override suspend fun ubahKataSandi(sandiLama: String, sandiBaru: String): AuthResult {
        val email = lastEmail ?: return AuthResult.Failure(AuthErrorReason.INVALID_CREDENTIALS)
        val daftar = accounts.value
        val index = daftar.indexOfFirst { it.profile.email.equals(email, true) }
        if (index < 0) return AuthResult.Failure(AuthErrorReason.INVALID_CREDENTIALS)
        if (daftar[index].password != sandiLama) {
            return AuthResult.Failure(AuthErrorReason.INVALID_CREDENTIALS)
        }
        accounts.value = daftar.toMutableList().also {
            it[index] = it[index].copy(password = sandiBaru)
        }
        return AuthResult.Success(null)
    }

    override suspend fun signOut() = Unit

    /** Jumlah akun terdaftar — dipakai pengujian unit dan diagnosa. */
    fun accountCount(): Int = accounts.value.size

    companion object {

        /**
         * Akun awal aplikasi. Kata sandi sengaja disamakan dengan NIM/NIDN
         * sehingga tidak perlu data rahasia tambahan pada fase UI-first.
         */
        val DEFAULT_ACCOUNTS: List<LocalAccount> = listOf(
            // Tidak ada akun bawaan: mode lokal hanya bisa dipakai setelah
            // pengguna mendaftar sendiri, supaya tidak ada data dummy.
        )

        /** Versi ringkas [DEFAULT_ACCOUNTS] untuk ditampilkan di layar Login. */
        val TRIAL_ACCOUNTS: List<TrialAccount> = DEFAULT_ACCOUNTS.map { account ->
            TrialAccount(
                roleLabel = account.profile.role.roleLabel(),
                fullName = account.profile.fullName,
                email = account.profile.email,
                password = account.password
            )
        }

        private fun UserRole.roleLabel(): String = when (this) {
            UserRole.USER -> "Mahasiswa"
            UserRole.DOSEN -> "Dosen"
            UserRole.STAFF -> "Staf"
            UserRole.SATPAM -> "Satpam"
            UserRole.ADMIN -> "Admin"
        }
    }
}
