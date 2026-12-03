package org.umn.application_ketemu.ui.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.umn.application_ketemu.domain.model.Claim
import org.umn.application_ketemu.domain.model.ClaimStatus
import org.umn.application_ketemu.domain.model.ReportStatus
import org.umn.application_ketemu.domain.repository.ClaimRepository

data class SerahTerimaUiState(
    val daftar: List<Claim> = emptyList(),
    val terpilih: Claim? = null,
    val kode: String = "",
    val sibuk: Boolean = false,
    val galat: String? = null,
    val info: String? = null
)

/**
 * ViewModel layar serah-terima barang di pos.
 *
 * Alur: klaim yang sudah disetujui dan barangnya berstatus SIAP_DIAMBIL muncul
 * di daftar; petugas memasukkan kode pengambilan dari pemilik lalu menekan
 * konfirmasi. Pencocokan kode dan perubahan status ditegakkan lewat
 * [ClaimRepository.completeHandover] (server memeriksa ulang di db/0028).
 */
class SerahTerimaViewModel(
    private val claimRepository: ClaimRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SerahTerimaUiState())
    val uiState: StateFlow<SerahTerimaUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            claimRepository.observeClaims().collect { claims ->
                val siap = claims.filter {
                    it.status == ClaimStatus.DISETUJUI &&
                        it.reportStatus == ReportStatus.SIAP_DIAMBIL &&
                        it.handedOverAt == null
                }.sortedBy { it.decidedAt ?: it.createdAt }

                _uiState.update { state ->
                    // Pertahankan pilihan bila klaim masih ada di daftar.
                    val masihAda = siap.firstOrNull { it.id == state.terpilih?.id }
                    state.copy(daftar = siap, terpilih = masihAda, kode = if (masihAda == null) "" else state.kode)
                }
            }
        }
    }

    fun pilih(claim: Claim) = _uiState.update {
        it.copy(terpilih = claim, kode = "", galat = null, info = null)
    }

    fun ubahKode(nilai: String) = _uiState.update {
        it.copy(kode = nilai.uppercase().take(6), galat = null, info = null)
    }

    fun konfirmasi() {
        val state = _uiState.value
        val claim = state.terpilih ?: return
        val kode = state.kode.trim()

        if (kode.length != 6) {
            _uiState.update { it.copy(galat = "Kode pengambilan terdiri dari 6 karakter.") }
            return
        }
        if (claim.pickupCode != null && !claim.pickupCode.equals(kode, ignoreCase = true)) {
            _uiState.update { it.copy(galat = "Kode tidak cocok dengan data klaim ini.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(sibuk = true, galat = null) }
            val hasil = claimRepository.completeHandover(claim.id, kode)
            _uiState.update {
                if (hasil.berhasil) {
                    it.copy(
                        sibuk = false,
                        terpilih = null,
                        kode = "",
                        info = "Barang sudah diserahkan. Status laporan: selesai diklaim."
                    )
                } else {
                    it.copy(
                        sibuk = false,
                        galat = "Serah-terima ditolak server. Periksa kode lalu coba lagi."
                    )
                }
            }
        }
    }

    fun bersihkanPesan() = _uiState.update { it.copy(galat = null, info = null) }
}
