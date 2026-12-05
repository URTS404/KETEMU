package org.umn.application_ketemu.ui.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.Pengaturan
import org.umn.application_ketemu.domain.repository.PengaturanRepository

data class PengaturanUiState(
    val isi: Pengaturan = Pengaturan.BAWAAN,
    val bolehUbah: Boolean = false,
    val sibuk: Boolean = false,
    val pesan: String? = null,
    val berhasil: Boolean = false
)

/**
 * ViewModel layar Pengaturan sistem.
 *
 * Validasi dilakukan di sini (bukan hanya di UI) karena angka SLA/ambang
 * dipakai untuk keputusan operasional — nilai di luar batas harus ditolak
 * sebelum sampai ke database.
 */
class PengaturanViewModel(
    private val repository: PengaturanRepository,
    session: SessionStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        PengaturanUiState(bolehUbah = session.currentUser.value.role.canManageUsers)
    )
    val uiState: StateFlow<PengaturanUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val hasil = repository.muat()
            _uiState.update { it.copy(isi = hasil) }
        }
    }

    fun ubahJamBuka(nilai: String) = _uiState.update {
        it.copy(isi = it.isi.copy(jamBuka = nilai), pesan = null, berhasil = false)
    }

    fun ubahJamTutup(nilai: String) = _uiState.update {
        it.copy(isi = it.isi.copy(jamTutup = nilai), pesan = null, berhasil = false)
    }

    fun ubahSla(nilai: String) = _uiState.update {
        it.copy(
            isi = it.isi.copy(slaHari = nilai.toIntOrNull() ?: it.isi.slaHari),
            pesan = null,
            berhasil = false
        )
    }

    fun ubahMengendap(nilai: String) = _uiState.update {
        it.copy(
            isi = it.isi.copy(mengendapHari = nilai.toIntOrNull() ?: it.isi.mengendapHari),
            pesan = null,
            berhasil = false
        )
    }

    fun ubahSnk(nilai: String) = _uiState.update {
        it.copy(isi = it.isi.copy(teksSnk = nilai), pesan = null, berhasil = false)
    }

    fun ubahIdle(nilai: String) = _uiState.update {
        it.copy(
            isi = it.isi.copy(idleLogoutMenit = nilai.toIntOrNull() ?: it.isi.idleLogoutMenit),
            pesan = null,
            berhasil = false
        )
    }

    fun simpan() {
        val isi = _uiState.value.isi
        val galat = when {
            !_uiState.value.bolehUbah -> "Hanya admin yang boleh mengubah pengaturan."
            isi.jamBuka >= isi.jamTutup -> "Jam tutup harus setelah jam buka."
            isi.slaHari !in Pengaturan.SLA_MIN..Pengaturan.SLA_MAKS ->
                "Batas pengambilan harus ${Pengaturan.SLA_MIN}–${Pengaturan.SLA_MAKS} hari."
            isi.mengendapHari !in Pengaturan.MENGENDAP_MIN..Pengaturan.MENGENDAP_MAKS ->
                "Ambang mengendap harus ${Pengaturan.MENGENDAP_MIN}–${Pengaturan.MENGENDAP_MAKS} hari."
            isi.idleLogoutMenit !in Pengaturan.IDLE_MIN..Pengaturan.IDLE_MAKS ->
                "Auto-logout harus ${Pengaturan.IDLE_MIN}–${Pengaturan.IDLE_MAKS} menit."
            isi.teksSnk.isBlank() -> "Teks Syarat & Ketentuan tidak boleh kosong."
            else -> null
        }
        if (galat != null) {
            _uiState.update { it.copy(pesan = galat, berhasil = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(sibuk = true, pesan = null) }
            val hasil = repository.simpan(isi)
            _uiState.update {
                it.copy(
                    sibuk = false,
                    berhasil = hasil.isSuccess,
                    pesan = if (hasil.isSuccess) "Pengaturan tersimpan." else
                        "Gagal menyimpan: ${hasil.exceptionOrNull()?.message ?: "periksa koneksi"}"
                )
            }
        }
    }
}
