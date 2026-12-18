package org.umn.application_ketemu.ui.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.Pengumuman
import org.umn.application_ketemu.domain.model.TargetPengumuman
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.domain.repository.PengumumanRepository

data class PengumumanUiState(
    val judul: String = "",
    val pesan: String = "",
    val target: TargetPengumuman = TargetPengumuman.SEMUA,
    val targetNilai: String = "",
    /** Jadwal tayang (epoch millis); default = sekarang (langsung tayang). */
    val jadwal: Long = System.currentTimeMillis(),
    val daftar: List<Pengumuman> = emptyList(),
    val bolehKirim: Boolean = false,
    val sibuk: Boolean = false,
    val galat: String? = null,
    val info: String? = null
)

/**
 * ViewModel layar Pengumuman admin.
 *
 * Validasi di sini: judul/pesan wajib, dan target PERAN/FAKULTAS wajib punya
 * nilai — supaya tidak ada pengumuman yang terkirim ke "kosong" (tidak pernah
 * tampil di sisi pengguna).
 */
class PengumumanViewModel(
    private val repository: PengumumanRepository,
    session: SessionStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        PengumumanUiState(bolehKirim = session.currentUser.value.role.canManageUsers)
    )
    val uiState: StateFlow<PengumumanUiState> = _uiState.asStateFlow()

    init {
        muat()
    }

    fun muat() {
        viewModelScope.launch {
            val isi = repository.daftar()
            _uiState.update { it.copy(daftar = isi) }
        }
    }

    fun ubahJudul(nilai: String) = _uiState.update { it.copy(judul = nilai, galat = null) }
    fun ubahPesan(nilai: String) = _uiState.update { it.copy(pesan = nilai, galat = null) }
    fun ubahTargetNilai(nilai: String) = _uiState.update { it.copy(targetNilai = nilai, galat = null) }

    /** Admin memilih tanggal/jam tayang; mengubahnya tidak mengosongkan formulir. */
    fun ubahJadwal(millis: Long) = _uiState.update { it.copy(jadwal = millis, galat = null) }

    fun pilihTarget(target: TargetPengumuman) = _uiState.update {
        it.copy(
            target = target,
            // Ganti jenis sasaran = kosongkan nilai lama; "SATPAM" tidak boleh
            // terbawa saat admin beralih ke Fakultas.
            targetNilai = if (target == it.target) it.targetNilai else "",
            galat = null
        )
    }

    fun kirim() {
        val state = _uiState.value
        val galat = when {
            !state.bolehKirim -> "Hanya admin yang boleh mengirim pengumuman."
            state.judul.isBlank() -> "Judul wajib diisi."
            state.pesan.isBlank() -> "Pesan wajib diisi."
            state.target == TargetPengumuman.PENGGUNA ->
                "Sasaran pengguna tertentu hanya dibuat oleh sistem."
            state.target != TargetPengumuman.SEMUA && state.targetNilai.isBlank() ->
                "Isi sasaran ${state.target.label.lowercase()}."
            state.target == TargetPengumuman.PERAN &&
                state.targetNilai.equals(UserRole.ADMIN.name, ignoreCase = true) ->
                "Admin tidak bisa dijadikan sasaran pengumuman."
            else -> null
        }
        if (galat != null) {
            _uiState.update { it.copy(galat = galat) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(sibuk = true, galat = null) }
            val hasil = repository.kirim(
                Pengumuman(
                    id = java.util.UUID.randomUUID().toString(),
                    judul = state.judul,
                    pesan = state.pesan,
                    target = state.target,
                    targetNilai = state.targetNilai.ifBlank { null },
                    publishAt = state.jadwal
                )
            )
            if (hasil.isSuccess) {
                _uiState.update {
                    it.copy(
                        sibuk = false,
                        info = "Pengumuman terkirim.",
                        judul = "",
                        pesan = "",
                        targetNilai = "",
                        jadwal = System.currentTimeMillis()
                    )
                }
                muat()
            } else {
                _uiState.update {
                    it.copy(
                        sibuk = false,
                        galat = "Gagal mengirim: ${hasil.exceptionOrNull()?.message ?: "periksa koneksi"}"
                    )
                }
            }
        }
    }

    fun bersihkanInfo() = _uiState.update { it.copy(info = null, galat = null) }
}
