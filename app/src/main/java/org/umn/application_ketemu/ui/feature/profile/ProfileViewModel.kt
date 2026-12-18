package org.umn.application_ketemu.ui.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.repository.AuthErrorReason
import org.umn.application_ketemu.domain.repository.AuthRepository
import org.umn.application_ketemu.domain.repository.AuthResult
import org.umn.application_ketemu.domain.repository.UserRepository

/**
 * Status dialog Akun: pesan sukses/gagal ditampilkan di dalam dialog yang
 * sedang terbuka, bukan sebagai toast yang mudah terlewat.
 */
data class ProfilUiState(
    val sibuk: Boolean = false,
    val pesan: String? = null,
    val galat: String? = null
)

/**
 * Aksi pengguna atas datanya sendiri di layar Akun.
 *
 * Dipisah dari `AdminUsersViewModel` karena haknya berbeda: di sini pengguna
 * hanya boleh mengubah nomor HP dan kata sandinya **sendiri**, dan server
 * membatasinya lewat RLS `profiles_update_self` + Supabase Auth.
 */
class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val session: SessionStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfilUiState())
    val uiState: StateFlow<ProfilUiState> = _uiState.asStateFlow()

    /** Simpan nama tampilan (semua peran, termasuk satpam yang sudah dicabut). */
    fun simpanNama(nama: String) {
        val bersih = nama.trim().replace(Regex("\\s+"), " ")
        if (bersih.length !in 2..60) {
            _uiState.value = ProfilUiState(galat = "Nama harus 2–60 karakter.")
            return
        }
        val user = session.currentUser.value
        if (user.id.isBlank()) return
        _uiState.value = ProfilUiState(sibuk = true)
        viewModelScope.launch {
            val hasil = runCatching { userRepository.updateNama(user.id, bersih) }
                .getOrElse {
                    android.util.Log.e("Profile", "simpan nama gagal: ${it.message}", it)
                    null
                }
            _uiState.value = when {
                hasil == null -> ProfilUiState(galat = "Nama gagal disimpan. Coba lagi.")
                else -> {
                    session.perbaruiProfil(hasil)
                    ProfilUiState(pesan = "Nama berhasil diperbarui.")
                }
            }
        }
    }

    /** Simpan nomor HP; kosong berarti pengguna memilih memakai chat in-app. */
    fun simpanNomorHp(nomor: String) {
        val bersih = normalisasiNomor(nomor)
        if (bersih == null) {
            _uiState.value = ProfilUiState(galat = "Nomor HP harus 9–15 digit (boleh diawali +62).")
            return
        }
        val user = session.currentUser.value
        if (user.id.isBlank()) return
        _uiState.value = ProfilUiState(sibuk = true)
        viewModelScope.launch {
            val hasil = runCatching { userRepository.updatePhone(user.id, bersih) }
                .getOrElse {
                    android.util.Log.e("Profile", "simpan nomor gagal: ${it.message}", it)
                    null
                }
            _uiState.value = when {
                hasil == null -> ProfilUiState(galat = "Nomor HP gagal disimpan. Coba lagi.")
                else -> {
                    session.perbaruiProfil(hasil)
                    ProfilUiState(pesan = "Nomor HP tersimpan.")
                }
            }
        }
    }

    /**
     * Ganti kata sandi. Sandi lama diverifikasi ulang oleh [AuthRepository]
     * supaya perangkat yang ditinggal terbuka tidak bisa dipakai orang lain.
     */
    fun ubahKataSandi(sandiLama: String, sandiBaru: String, ulangi: String) {
        if (sandiBaru.length < 8) {
            _uiState.value = ProfilUiState(galat = "Kata sandi baru minimal 8 karakter.")
            return
        }
        if (sandiBaru != ulangi) {
            _uiState.value = ProfilUiState(galat = "Ulangi kata sandi tidak sama.")
            return
        }
        if (sandiBaru == sandiLama) {
            _uiState.value = ProfilUiState(galat = "Kata sandi baru harus berbeda dari yang lama.")
            return
        }
        _uiState.value = ProfilUiState(sibuk = true)
        viewModelScope.launch {
            val hasil = runCatching { authRepository.ubahKataSandi(sandiLama, sandiBaru) }
                .getOrElse { AuthResult.Failure(AuthErrorReason.NETWORK) }
            _uiState.value = when (hasil) {
                is AuthResult.Success -> ProfilUiState(pesan = "Kata sandi berhasil diubah.")
                is AuthResult.Failure -> ProfilUiState(
                    galat = when (hasil.reason) {
                        AuthErrorReason.INVALID_CREDENTIALS -> "Kata sandi lama salah."
                        AuthErrorReason.NETWORK -> "Tidak ada koneksi internet. Coba lagi."
                        else -> "Kata sandi gagal diubah. Coba lagi."
                    }
                )
            }
        }
    }

    fun bersihkanPesan() {
        _uiState.value = ProfilUiState()
    }

    private fun normalisasiNomor(nomor: String): String? {
        val bersih = nomor.trim().replace(" ", "").replace("-", "")
        if (bersih.isEmpty()) return "" // boleh dikosongkan
        val digit = bersih.removePrefix("+")
        if (!digit.all { it.isDigit() }) return null
        val jumlah = digit.removePrefix("62").removePrefix("0")
        return if (jumlah.length in 9..15) bersih else null
    }
}
