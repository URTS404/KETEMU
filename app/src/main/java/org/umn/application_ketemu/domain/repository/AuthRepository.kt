package org.umn.application_ketemu.domain.repository

import org.umn.application_ketemu.domain.model.UserProfile

/** Alasan kegagalan autentikasi (dipetakan ke pesan pada layar Login/Daftar). */
enum class AuthErrorReason {
    INVALID_CREDENTIALS,
    USER_ALREADY_EXISTS,
    RATE_LIMITED,
    NETWORK,

    /** Akun diblokir admin; kredensial benar tetapi akses ditutup. */
    ACCOUNT_BLOCKED,

    /** Server menolak pendaftaran karena domain email di luar kampus. */
    CAMPUS_DOMAIN_REQUIRED,

    /** Kode akses satpam tidak dikenali / sudah kedaluwarsa. */
    KODE_SATPAM_INVALID
}

/**
 * Data yang dikirim saat mendaftar.
 *
 * Dikumpulkan dalam satu objek supaya penambahan kolom identitas baru
 * (fakultas, pekerjaan, kode satpam) tidak mengubah tanda tangan setiap
 * implementasi [AuthRepository] dan setiap pemanggilnya.
 */
data class DataDaftar(
    val fullName: String,
    val email: String,
    val nimNidn: String,
    val phone: String,
    val password: String,
    val role: org.umn.application_ketemu.domain.model.UserRole =
        org.umn.application_ketemu.domain.model.UserRole.USER,
    val fakultas: String? = null,
    val pekerjaan: String? = null,
    val kodeSatpam: String? = null
)

/** Hasil operasi autentikasi. */
sealed interface AuthResult {
    /**
     * Berhasil.
     *
     * [user] null hanya terjadi pada pendaftaran yang masih menunggu verifikasi
     * email (tidak dipakai pada implementasi lokal fase UTS).
     */
    data class Success(val user: UserProfile?) : AuthResult
    data class Failure(val reason: AuthErrorReason, val pesan: String? = null) : AuthResult
}

/**
 * Ringkasan status akun yang sedang login, dibaca langsung dari server
 * (`my_account_status`) untuk pembaruan otomatis di perangkat — verifikasi,
 * peran, dan blokir berlaku tanpa restart atau login ulang.
 */
data class StatusAkunAktif(
    val isBanned: Boolean = false,
    val bannedReason: String? = null,
    val isVerified: Boolean = true,
    val role: org.umn.application_ketemu.domain.model.UserRole? = null
)

/**
 * Kontrak autentikasi aplikasi.
 *
 * Layer tampilan hanya bergantung pada interface ini, sehingga implementasi
 * Supabase bisa diganti/diuji tanpa menyentuh ViewModel (pola sama dengan
 * [ReportRepository]).
 */
interface AuthRepository {
    suspend fun signIn(email: String, password: String): AuthResult

    suspend fun signUp(data: DataDaftar): AuthResult

    /**
     * Masuk memakai kode 10 karakter terbitan admin (akun satpam).
     *
     * Pemakaian pertama sebuah kode sekaligus mendaftarkan akun satpam yang
     * emailnya diturunkan dari kode; pemakaian berikutnya hanya masuk.
     */
    suspend fun masukSatpam(kode: String): AuthResult

    suspend fun sendPasswordReset(email: String): AuthResult

    /**
     * Ubah kata sandi akun yang sedang login.
     *
     * [sandiLama] diverifikasi ulang ke server supaya perangkat yang ditinggal
     * terbuka tidak bisa dipakai orang lain untuk mengganti sandi.
     */
    suspend fun ubahKataSandi(sandiLama: String, sandiBaru: String): AuthResult

    suspend fun signOut()

    /**
     * Cek status akun aktif (blokir / verifikasi / peran) ke server.
     *
     * Implementasi default `null` = tidak didukung (mode lokal / fake test)
     * sehingga pemanggil tidak mengubah apa pun. Supabase mengembalikan data
     * dari RPC `my_account_status` (db/0045).
     */
    suspend fun cekStatusAkun(): StatusAkunAktif? = null
}
