package org.umn.application_ketemu.ui.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.KategoriOpsi
import org.umn.application_ketemu.domain.model.OpsiMaster
import org.umn.application_ketemu.domain.model.StatusShift
import org.umn.application_ketemu.domain.repository.MasterOpsiRepository
import org.umn.application_ketemu.domain.repository.UserRepository

/** Keadaan layar "Profil & shift" petugas pos. */
data class SatpamShiftUiState(
    val daftarPos: List<OpsiMaster> = emptyList(),
    val posTerpilih: String? = null,
    val shift: StatusShift = StatusShift.AKTIF,
    val sibuk: Boolean = false,
    val pesan: String? = null,
    val berhasil: Boolean = false
) {
    /** Nama pos aktif untuk ditampilkan pada ringkasan. */
    val namaPos: String
        get() = daftarPos.firstOrNull { it.id == posTerpilih }?.nama ?: "Belum dipilih"
}

/**
 * ViewModel pengaturan pos penjagaan dan status shift.
 *
 * Dua sumber data: daftar pos dari [MasterOpsiRepository] (dikelola admin) dan
 * penyimpanan ke `profiles` lewat [UserRepository]. Nilai awal diambil dari
 * profil sesi supaya petugas tidak perlu memilih ulang setiap kali membuka.
 */
class SatpamShiftViewModel(
    private val masterOpsi: MasterOpsiRepository,
    private val userRepository: UserRepository,
    private val session: SessionStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SatpamShiftUiState(
            posTerpilih = session.currentUser.value.posId,
            shift = session.currentUser.value.shiftStatus
        )
    )
    val uiState: StateFlow<SatpamShiftUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val pos = masterOpsi.daftar(KategoriOpsi.POS_SATPAM)
            _uiState.update {
                it.copy(
                    daftarPos = pos,
                    posTerpilih = it.posTerpilih ?: pos.firstOrNull()?.id
                )
            }
        }
    }

    fun pilihPos(posId: String) {
        _uiState.update { it.copy(posTerpilih = posId, pesan = null, berhasil = false) }
    }

    fun pilihShift(shift: StatusShift) {
        _uiState.update { it.copy(shift = shift, pesan = null, berhasil = false) }
    }

    /** Simpan ke database; pesan hasil ditampilkan di layar. */
    fun simpan() {
        val state = _uiState.value
        val posId = state.posTerpilih ?: run {
            _uiState.update { it.copy(pesan = "Pilih pos penjagaan lebih dulu.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(sibuk = true, pesan = null) }
            val hasil = userRepository.setPosDanShift(
                userId = session.currentUser.value.id,
                posId = posId,
                shift = state.shift
            )
            if (hasil != null) {
                // Sesi ikut diperbarui agar dasbor langsung memakai pos baru.
                session.signIn(hasil)
                _uiState.update {
                    it.copy(
                        sibuk = false,
                        berhasil = true,
                        pesan = "Tersimpan: ${hasil.posId?.let { _ -> state.namaPos } ?: state.namaPos} • ${state.shift.label}"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(sibuk = false, pesan = "Gagal menyimpan. Periksa koneksi lalu coba lagi.")
                }
            }
        }
    }

    fun bersihkanPesan() = _uiState.update { it.copy(pesan = null, berhasil = false) }
}
