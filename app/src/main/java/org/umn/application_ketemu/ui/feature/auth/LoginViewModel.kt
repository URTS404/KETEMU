package org.umn.application_ketemu.ui.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.umn.application_ketemu.BuildConfig
import org.umn.application_ketemu.core.util.KodeSatpam
import org.umn.application_ketemu.core.util.isCampusEmail
import org.umn.application_ketemu.data.auth.LocalAuthRepository
import org.umn.application_ketemu.data.auth.TrialAccount
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.UserProfile
import org.umn.application_ketemu.domain.repository.AuthErrorReason
import org.umn.application_ketemu.domain.repository.AuthRepository
import org.umn.application_ketemu.domain.repository.AuthResult

/** Cara masuk yang dipilih pengguna. */
enum class ModeMasuk {
    /** Email kampus + kata sandi (mahasiswa, dosen, staf, admin). */
    EMAIL,

    /** Kode 10 karakter terbitan admin (satpam). */
    KODE_SATPAM
}

/**
 * Pesan kesalahan login. Dipakai sebagai id resource string (bukan teks langsung)
 * agar UI tetap bisa berbahasa Indonesia tanpa mengubah ViewModel.
 */
enum class LoginError {
    EMAIL_EMPTY,
    PASSWORD_TOO_SHORT,
    NOT_CAMPUS_EMAIL,
    INVALID_CREDENTIALS,
    RATE_LIMITED,
    NETWORK,

    /** Akun diblokir oleh admin — bukan salah kata sandi. */
    ACCOUNT_BLOCKED,

    /** Kode satpam tidak 10 karakter / memuat huruf yang tidak dipakai. */
    KODE_FORMAT,

    /** Bentuk kode benar tetapi tidak dikenali server. */
    KODE_INVALID
}

/**
 * State layar Login.
 *
 * @param campusDomain domain email kampus, mis. "umn.ac.id" — berasal dari
 *   local.properties lewat BuildConfig, sehingga aturan closed-ecosystem PRD
 *   dapat diubah tanpa menyentuh kode.
 */
data class LoginUiState(
    val mode: ModeMasuk = ModeMasuk.EMAIL,
    val email: String = "",
    val password: String = "",
    val kode: String = "",
    val isPasswordVisible: Boolean = false,
    val error: LoginError? = null,
    /** Alasan blokir dari admin; ditampilkan di layar khusus akun diblokir. */
    val blokirPesan: String? = null,
    /** Centang "Ingat saya": isi email & sandi otomatis setelah logout. */
    val ingatSaya: Boolean = false,
    val isSubmitting: Boolean = false,
    /** Terisi bila masuk berhasil; layar menampilkan halaman Berhasil Masuk. */
    val sukses: UserProfile? = null
) {
    val canSubmit: Boolean
        get() = !isSubmitting && when (mode) {
            ModeMasuk.EMAIL -> email.isNotBlank() && password.isNotBlank()
            ModeMasuk.KODE_SATPAM -> kode.length == KodeSatpam.PANJANG
        }
}

/**
 * ViewModel Login.
 *
 * Dua jalur masuk:
 *  - EMAIL: email kampus + kata sandi (mahasiswa, dosen, staf, admin).
 *  - KODE_SATPAM: kode 10 karakter yang diterbitkan admin; pemakaian pertama
 *    mendaftarkan akun satpam, pemakaian berikutnya hanya masuk.
 */
class LoginViewModel(
    private val session: SessionStore,
    private val authRepository: AuthRepository,
    val campusDomain: String = BuildConfig.CAMPUS_EMAIL_DOMAIN,
    // Kartu akun contoh hanya berguna pada mode lokal (tanpa Supabase).
    // Saat Supabase aktif, kredensialnya menyesatkan: sandi akun sungguhan
    // ditentukan saat pendaftaran, bukan NIM/NIDN.
    val trialAccounts: List<TrialAccount> =
        if (org.umn.application_ketemu.data.remote.SupabaseProvider.isConfigured) {
            listOf(
                TrialAccount(
                    roleLabel = "Mahasiswa",
                    fullName = "Siti Uas",
                    email = "siti.uas@student.umn.ac.id",
                    password = "rahasia123"
                ),
                TrialAccount(
                    roleLabel = "Admin",
                    fullName = "Pak Rahmat",
                    email = "rahmat@umn.ac.id",
                    password = "rahasia123"
                )
            )
        } else {
            LocalAuthRepository.TRIAL_ACCOUNTS
        },
    /** Penyimpan "Ingat saya" terenkripsi Android Keystore. */
    private val kredensial: org.umn.application_ketemu.core.pref.KredensialTersimpan? = null
) : ViewModel() {

    private val ingatan = kredensial?.muat()
    private val _uiState = MutableStateFlow(
        LoginUiState(
            email = ingatan?.email.orEmpty(),
            password = ingatan?.password.orEmpty(),
            ingatSaya = ingatan != null
        )
    )
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onModeChange(mode: ModeMasuk) =
        _uiState.update { it.copy(mode = mode, error = null) }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, error = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, error = null) }
    }

    /** Kode satpam: hanya huruf kecil/angka dan maksimal 10 karakter. */
    fun onKodeChange(value: String) {
        _uiState.update { it.copy(kode = KodeSatpam.rapikan(value), error = null) }
    }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun onIngatSayaChange(nilai: Boolean) {
        _uiState.update { it.copy(ingatSaya = nilai) }
        if (!nilai) kredensial?.hapus()
    }

    /**
     * Masuk dengan kredensial akun terdaftar, atau dengan kode satpam.
     *
     * Pemeriksaan sesungguhnya ada di [AuthRepository]: akun harus terdaftar DAN
     * kata sandinya harus cocok. Tidak ada jalur pintas yang melewati kata sandi.
     */
    fun onSignIn() {
        val state = _uiState.value

        if (state.mode == ModeMasuk.KODE_SATPAM) {
            if (!KodeSatpam.valid(state.kode)) {
                _uiState.update { it.copy(error = LoginError.KODE_FORMAT) }
                return
            }
            _uiState.update { it.copy(isSubmitting = true, error = null) }
            viewModelScope.launch {
                when (val hasil = authRepository.masukSatpam(state.kode)) {
                    is AuthResult.Success -> hasil.user?.let { user ->
                        _uiState.update { it.copy(isSubmitting = false, sukses = user) }
                    } ?: _uiState.update {
                        it.copy(isSubmitting = false, error = LoginError.KODE_INVALID)
                    }

                    is AuthResult.Failure -> _uiState.update {
                        it.copy(isSubmitting = false, error = hasil.reason.toLoginError())
                    }
                }
            }
            return
        }

        val error = when {
            state.email.isBlank() -> LoginError.EMAIL_EMPTY
            state.password.length < MIN_PASSWORD_LENGTH -> LoginError.PASSWORD_TOO_SHORT
            !isCampusEmail(state.email, campusDomain) -> LoginError.NOT_CAMPUS_EMAIL
            else -> null
        }

        if (error != null) {
            _uiState.update { it.copy(error = error) }
            return
        }

        _uiState.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            when (val result = authRepository.signIn(state.email, state.password)) {
                is AuthResult.Success -> {
                    val user = result.user
                    if (user != null) {
                        simpanIngatan(state, user)
                        _uiState.update { it.copy(isSubmitting = false, sukses = user) }
                    } else {
                        _uiState.update {
                            it.copy(isSubmitting = false, error = LoginError.INVALID_CREDENTIALS)
                        }
                    }
                }

                is AuthResult.Failure -> _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        error = result.reason.toLoginError(),
                        blokirPesan = result.pesan
                    )
                }
            }
        }
    }

    /** Dipanggil tombol "Masuk ke Beranda" pada layar Berhasil Masuk. */
    fun selesaikan() {
        _uiState.value.sukses?.let(session::signIn)
    }

    /** Kembali dari layar akun diblokir ke formulir masuk. */
    fun tutupBlokir() {
        _uiState.update { it.copy(error = null, blokirPesan = null, password = "") }
    }

    private fun simpanIngatan(state: LoginUiState, user: UserProfile) {
        val store = kredensial ?: return
        if (state.ingatSaya) {
            store.simpan(
                org.umn.application_ketemu.core.pref.KredensialDiingat(
                    email = user.email,
                    password = state.password,
                    nama = user.fullName
                )
            )
        } else {
            store.hapus()
        }
    }

    private fun AuthErrorReason.toLoginError(): LoginError = when (this) {
        AuthErrorReason.ACCOUNT_BLOCKED -> LoginError.ACCOUNT_BLOCKED
        AuthErrorReason.INVALID_CREDENTIALS, AuthErrorReason.USER_ALREADY_EXISTS ->
            LoginError.INVALID_CREDENTIALS
        AuthErrorReason.RATE_LIMITED -> LoginError.RATE_LIMITED
        AuthErrorReason.KODE_SATPAM_INVALID -> LoginError.KODE_INVALID
        AuthErrorReason.NETWORK -> LoginError.NETWORK
        AuthErrorReason.CAMPUS_DOMAIN_REQUIRED -> LoginError.NETWORK
    }

    companion object {
        const val MIN_PASSWORD_LENGTH = 6
    }
}
