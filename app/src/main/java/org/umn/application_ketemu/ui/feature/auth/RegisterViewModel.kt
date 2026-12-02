package org.umn.application_ketemu.ui.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.umn.application_ketemu.BuildConfig
import org.umn.application_ketemu.core.util.AturanSandi
import org.umn.application_ketemu.core.util.isCampusEmail
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.KategoriOpsi
import org.umn.application_ketemu.domain.model.PilihanProfil
import org.umn.application_ketemu.domain.model.UserProfile
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.domain.repository.AuthErrorReason
import org.umn.application_ketemu.domain.repository.AuthRepository
import org.umn.application_ketemu.domain.repository.AuthResult
import org.umn.application_ketemu.domain.repository.DataDaftar
import org.umn.application_ketemu.domain.repository.MasterOpsiRepository

/** Pesan kesalahan pendaftaran akun. */
enum class RegisterError {
    NAME_EMPTY,
    EMAIL_EMPTY,
    NOT_CAMPUS_EMAIL,
    NIM_EMPTY,
    FAKULTAS_EMPTY,
    PEKERJAAN_EMPTY,
    PASSWORD_WEAK,
    PASSWORD_MISMATCH,
    TERMS_REQUIRED,
    KODE_SATPAM,
    EMAIL_TAKEN,
    RATE_LIMITED,
    NETWORK
}

/** State layar Pendaftaran. */
data class RegisterUiState(
    val fullName: String = "",
    val email: String = "",
    val nimNidn: String = "",
    val phone: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val role: UserRole = UserRole.USER,
    val fakultas: String? = null,
    val pekerjaan: String? = null,
    /** Kode akses 10 karakter untuk peran satpam (tanpa email kampus). */
    val kodeSatpam: String = "",
    val termsAccepted: Boolean = false,
    /** Pilihan dari tabel `master_opsi`; nilai awal memakai daftar bawaan. */
    val daftarFakultas: List<String> = PilihanProfil.FAKULTAS,
    val daftarUnit: List<String> = PilihanProfil.PEKERJAAN,
    val daftarPos: List<String> = PilihanProfil.POS_SATPAM,
    val isPasswordVisible: Boolean = false,
    val error: RegisterError? = null,
    val isSubmitting: Boolean = false,
    val isAwaitingEmailConfirmation: Boolean = false,
    /** Terisi bila pendaftaran berhasil; layar menampilkan halaman Berhasil Masuk. */
    val sukses: UserProfile? = null
) {
    /** Kekuatan sandi untuk indikator tiga segmen. */
    val kekuatanSandi: AturanSandi.Kekuatan
        get() = AturanSandi.kekuatan(password)

    /** Peran ini memilih fakultas (mahasiswa/dosen) atau unit kerja (staf). */
    val butuhFakultas: Boolean
        get() = role == UserRole.USER || role == UserRole.DOSEN

    val butuhPekerjaan: Boolean
        get() = role == UserRole.STAFF

    /** Daftar pilihan untuk peran aktif (fakultas / unit kerja / pos satpam). */
    val opsiUnit: List<String>
        get() = when (role) {
            UserRole.USER, UserRole.DOSEN -> daftarFakultas
            UserRole.STAFF -> daftarUnit
            UserRole.SATPAM -> daftarPos
            UserRole.ADMIN -> daftarUnit
        }

    /** Satpam mendaftar dengan kode admin, bukan email + kata sandi. */
    val butuhKode: Boolean
        get() = role == UserRole.SATPAM

    val canSubmit: Boolean
        get() = if (butuhKode) {
            org.umn.application_ketemu.core.util.KodeSatpam.valid(kodeSatpam) &&
                pekerjaan != null && termsAccepted && !isSubmitting
        } else {
            fullName.isNotBlank() && email.isNotBlank() && nimNidn.isNotBlank() &&
                password.isNotBlank() && confirmPassword.isNotBlank() &&
                AturanSandi.memadai(password) && termsAccepted && !isSubmitting &&
                (!butuhFakultas || !fakultas.isNullOrBlank()) &&
                (!butuhPekerjaan || !pekerjaan.isNullOrBlank())
        }
}

/**
 * ViewModel Pendaftaran akun.
 *
 * Peran menentukan kolom identitas: mahasiswa/dosen memilih fakultas, staf
 * memilih unit kerja. Semua nilai ikut dikirim sebagai metadata pendaftaran
 * Supabase sehingga trigger server dapat menyimpannya ke tabel `profiles`.
 */
class RegisterViewModel(
    private val session: SessionStore,
    private val authRepository: AuthRepository,
    private val masterOpsi: MasterOpsiRepository? = null,
    val campusDomain: String = BuildConfig.CAMPUS_EMAIL_DOMAIN
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    init {
        // Daftar fakultas/unit/pos dibaca dari server; bila gagal, state tetap
        // memakai daftar bawaan sehingga formulir tidak pernah kosong.
        viewModelScope.launch {
            val repo = masterOpsi ?: return@launch
            val fakultas = repo.daftar(KategoriOpsi.FAKULTAS).map { it.nama }
            val unit = repo.daftar(KategoriOpsi.UNIT_KERJA).map { it.nama }
            val pos = repo.daftar(KategoriOpsi.POS_SATPAM).map { it.nama }
            _uiState.update {
                it.copy(
                    daftarFakultas = fakultas.ifEmpty { it.daftarFakultas },
                    daftarUnit = unit.ifEmpty { it.daftarUnit },
                    daftarPos = pos.ifEmpty { it.daftarPos }
                )
            }
        }
    }

    fun onFullNameChange(value: String) = _uiState.update { it.copy(fullName = value, error = null) }
    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value, error = null) }

    /** NIM/NIDN hanya menerima angka (validasi numeric-only saat mengetik). */
    fun onNimChange(value: String) =
        _uiState.update { it.copy(nimNidn = value.filter { ch -> ch.isDigit() }, error = null) }

    /** Nomor HP hanya menerima angka, spasi, tanda hubung, dan '+'. */
    fun onPhoneChange(value: String) = _uiState.update {
        it.copy(
            phone = value.filter { ch -> ch.isDigit() || ch == '+' || ch == '-' || ch == ' ' },
            error = null
        )
    }

    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, error = null) }
    fun onConfirmPasswordChange(value: String) =
        _uiState.update { it.copy(confirmPassword = value, error = null) }

    fun onTogglePasswordVisibility() =
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }

    /** Ganti peran: kolom identitas ikut direset agar tidak salah simpan. */
    fun onRoleChange(role: UserRole) = _uiState.update {
        it.copy(
            role = role,
            fakultas = if (role == UserRole.USER || role == UserRole.DOSEN) it.fakultas else null,
            pekerjaan = if (role == UserRole.STAFF || role == UserRole.SATPAM) it.pekerjaan else null,
            error = null
        )
    }

    /** Kode satpam: dipangkas ke huruf kecil/angka, maksimal 10 karakter. */
    fun onKodeSatpamChange(value: String) = _uiState.update {
        it.copy(kodeSatpam = org.umn.application_ketemu.core.util.KodeSatpam.rapikan(value)
            .take(org.umn.application_ketemu.core.util.KodeSatpam.PANJANG), error = null)
    }

    fun onFakultasChange(value: String) = _uiState.update { it.copy(fakultas = value, error = null) }
    fun onPekerjaanChange(value: String) =
        _uiState.update { it.copy(pekerjaan = value, error = null) }

    fun onTermsChange(accepted: Boolean) =
        _uiState.update { it.copy(termsAccepted = accepted, error = null) }

    fun onRegister() {
        val state = _uiState.value

        // Jalur satpam: kode admin adalah kredensialnya, jadi tidak ada
        // email/kata sandi yang perlu divalidasi di sini.
        if (state.butuhKode) {
            val kode = state.kodeSatpam
            val galat = when {
                !org.umn.application_ketemu.core.util.KodeSatpam.valid(kode) -> RegisterError.KODE_SATPAM
                state.pekerjaan.isNullOrBlank() -> RegisterError.PEKERJAAN_EMPTY
                !state.termsAccepted -> RegisterError.TERMS_REQUIRED
                else -> null
            }
            if (galat != null) {
                _uiState.update { it.copy(error = galat) }
                return
            }
            _uiState.update { it.copy(isSubmitting = true, error = null) }
            viewModelScope.launch {
                when (val hasil = authRepository.masukSatpam(kode)) {
                    is AuthResult.Success -> _uiState.update {
                        val user = hasil.user
                        if (user != null) {
                            it.copy(isSubmitting = false, sukses = user.copy(pekerjaan = state.pekerjaan))
                        } else {
                            it.copy(isSubmitting = false, error = RegisterError.NETWORK)
                        }
                    }

                    is AuthResult.Failure -> _uiState.update {
                        it.copy(isSubmitting = false, error = hasil.reason.toRegisterError())
                    }
                }
            }
            return
        }

        val error = when {
            state.fullName.isBlank() -> RegisterError.NAME_EMPTY
            state.email.isBlank() -> RegisterError.EMAIL_EMPTY
            !isCampusEmail(state.email, campusDomain) -> RegisterError.NOT_CAMPUS_EMAIL
            state.nimNidn.isBlank() -> RegisterError.NIM_EMPTY
            state.butuhFakultas && state.fakultas.isNullOrBlank() -> RegisterError.FAKULTAS_EMPTY
            state.butuhPekerjaan && state.pekerjaan.isNullOrBlank() -> RegisterError.PEKERJAAN_EMPTY
            !AturanSandi.memadai(state.password) -> RegisterError.PASSWORD_WEAK
            state.password != state.confirmPassword -> RegisterError.PASSWORD_MISMATCH
            !state.termsAccepted -> RegisterError.TERMS_REQUIRED
            else -> null
        }

        if (error != null) {
            _uiState.update { it.copy(error = error) }
            return
        }

        _uiState.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            val hasil = authRepository.signUp(
                DataDaftar(
                    fullName = state.fullName,
                    email = state.email,
                    nimNidn = state.nimNidn,
                    phone = state.phone,
                    password = state.password,
                    role = state.role,
                    fakultas = state.fakultas,
                    pekerjaan = state.pekerjaan
                )
            )
            when (hasil) {
                is AuthResult.Success -> {
                    val user = hasil.user
                    if (user != null) {
                        // Sesi dibuka setelah pengguna menutup layar Berhasil Masuk,
                        // supaya ringkasan akun sempat terbaca dulu.
                        _uiState.update { it.copy(isSubmitting = false, sukses = user) }
                    } else {
                        _uiState.update {
                            it.copy(isSubmitting = false, isAwaitingEmailConfirmation = true)
                        }
                    }
                }

                is AuthResult.Failure -> _uiState.update {
                    it.copy(isSubmitting = false, error = hasil.reason.toRegisterError())
                }
            }
        }
    }

    /** Dipanggil tombol "Masuk ke Beranda" pada layar Berhasil Masuk. */
    fun selesaikan() {
        _uiState.value.sukses?.let(session::signIn)
    }

    private fun AuthErrorReason.toRegisterError(): RegisterError = when (this) {
        AuthErrorReason.USER_ALREADY_EXISTS -> RegisterError.EMAIL_TAKEN
        AuthErrorReason.RATE_LIMITED -> RegisterError.RATE_LIMITED
        AuthErrorReason.CAMPUS_DOMAIN_REQUIRED -> RegisterError.NOT_CAMPUS_EMAIL
        AuthErrorReason.KODE_SATPAM_INVALID -> RegisterError.KODE_SATPAM
        AuthErrorReason.INVALID_CREDENTIALS, AuthErrorReason.NETWORK,
        AuthErrorReason.ACCOUNT_BLOCKED ->
            RegisterError.NETWORK
    }

    /** Fakultas dan unit kerja yang ditawarkan sesuai peran terpilih. */
    val fakultas: List<String> get() = PilihanProfil.FAKULTAS
    val pekerjaan: List<String> get() = PilihanProfil.PEKERJAAN

    companion object {
        /** Minimum panjang sandi; aturan rinci ada di [AturanSandi]. */
        const val MIN_PASSWORD_LENGTH = AturanSandi.MIN_PANJANG
    }
}
