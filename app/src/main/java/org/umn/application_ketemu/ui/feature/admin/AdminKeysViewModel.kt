package org.umn.application_ketemu.ui.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.KodeSatpam
import org.umn.application_ketemu.domain.repository.KodeSatpamRepository

/** Data layar "Kunci & Kode Satpam" pada panel admin. */
data class AdminKeysUiState(
    val kodeSatpam: List<KodeSatpam> = emptyList(),
    val canManage: Boolean = false,
    val message: String? = null,
    val isWorking: Boolean = false
) {
    val jumlahTersedia: Int get() = kodeSatpam.count { it.tersedia }
    val jumlahTerpakai: Int get() = kodeSatpam.count { it.dipakaiAktif }
}

/**
 * ViewModel layar "Kunci & Kode Satpam".
 *
 * Hanya ada satu jenis kunci: kode satpam 10 karakter dengan kuota 10 slot.
 * Aturan kuota dijaga server (`generate_kode_satpam`, db/0058): kode yang
 * sudah dipakai satpam aktif dipertahankan, kode belum terpakai/dicabut
 * diganti baru sampai total 10. Logic kunci upgrade peran sudah dihapus.
 */
class AdminKeysViewModel(
    private val kodeSatpamRepository: KodeSatpamRepository,
    private val session: SessionStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AdminKeysUiState(canManage = session.currentUser.value.role.canManageUsers)
    )
    val uiState: StateFlow<AdminKeysUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            kodeSatpamRepository.observeKodeSatpam().collect { codes ->
                _uiState.value = _uiState.value.copy(
                    kodeSatpam = codes.sortedWith(
                        compareBy<KodeSatpam> { when { it.dipakaiAktif -> 0; it.tersedia -> 1; else -> 2 } }
                    ),
                    canManage = session.currentUser.value.role.canManageUsers
                )
            }
        }
        viewModelScope.launch { runCatching { kodeSatpamRepository.refreshKodeSatpam() } }
    }

    /**
     * Isi ulang slot kosong hingga total 10 kode. Kode milik satpam aktif
     * tidak diganti; kode yang dicabut/belum terpakai diganti kode baru.
     */
    fun generate() = viewModelScope.launch {
        if (!session.currentUser.value.role.canManageUsers) {
            _uiState.value = _uiState.value.copy(message = AdminUiText.ACCESS_DENIED)
            return@launch
        }
        _uiState.value = _uiState.value.copy(isWorking = true)
        val baru = runCatching { kodeSatpamRepository.generate() }.getOrNull()
        _uiState.value = _uiState.value.copy(
            isWorking = false,
            message = when {
                baru == null -> "Gagal membuat kode satpam. Coba lagi."
                baru == 0 -> "Semua 10 slot sudah dipakai satpam aktif. Tidak ada kode baru."
                else -> "$baru kode satpam baru dibuat. Kode milik satpam aktif tetap dipertahankan."
            }
        )
    }

    /**
     * Cabut kode milik satpam aktif: akun turun menjadi pengguna biasa dan
     * kode sementara 8 digit dikirim lewat pengumuman khusus akun tersebut.
     */
    fun cabutKode(code: String) = viewModelScope.launch {
        if (!session.currentUser.value.role.canManageUsers) {
            _uiState.value = _uiState.value.copy(message = AdminUiText.ACCESS_DENIED)
            return@launch
        }
        _uiState.value = _uiState.value.copy(isWorking = true)
        val pesan = runCatching { kodeSatpamRepository.cabut(code) }
            .getOrElse { "Gagal mencabut kode: ${it.message ?: "periksa koneksi"}" }
        _uiState.value = _uiState.value.copy(isWorking = false, message = pesan)
    }

    fun notify(message: String) {
        _uiState.value = _uiState.value.copy(message = message)
    }

    fun clearMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }
}
