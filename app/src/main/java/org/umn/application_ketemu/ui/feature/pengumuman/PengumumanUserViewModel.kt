package org.umn.application_ketemu.ui.feature.pengumuman

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.Pengumuman
import org.umn.application_ketemu.domain.model.pengumumanTayang
import org.umn.application_ketemu.domain.repository.PengumumanRepository

data class PengumumanUserUiState(
    val daftar: List<Pengumuman> = emptyList(),
    val memuat: Boolean = true,
    val galat: String? = null
)

/**
 * Daftar pengumuman untuk pengguna biasa.
 *
 * Server (policy `announcements_baca`) sudah menyembunyikan yang belum tayang
 * atau nonaktif; filter [pengumumanTayang] menambahkan penyaringan sasaran
 * PERAN/FAKULTAS yang tidak bisa dilakukan RLS.
 */
class PengumumanUserViewModel(
    private val repository: PengumumanRepository,
    private val session: SessionStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(PengumumanUserUiState())
    val uiState: StateFlow<PengumumanUserUiState> = _uiState.asStateFlow()

    init {
        muat()
    }

    fun muat() {
        viewModelScope.launch {
            _uiState.update { it.copy(memuat = true, galat = null) }
            val user = session.currentUser.value
            val daftar = runCatching {
                pengumumanTayang(repository.daftar(), user.role.name, user.fakultas)
            }.getOrElse { galat ->
                _uiState.update {
                    it.copy(memuat = false, galat = galat.message ?: "Gagal memuat pengumuman")
                }
                return@launch
            }
            _uiState.update { it.copy(daftar = daftar, memuat = false) }
        }
    }
}
