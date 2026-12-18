package org.umn.application_ketemu.ui.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.umn.application_ketemu.domain.model.Report
import org.umn.application_ketemu.domain.repository.ReportRepository
import org.umn.application_ketemu.data.session.SessionStore

data class ArsipUiState(
    val daftar: List<Report> = emptyList(),
    val kategori: String? = null,
    val kataKunci: String = "",
    val sibuk: Boolean = false,
    val pesan: String? = null
) {
    /** Daftar setelah disaring kategori & kata kunci. */
    val tampil: List<Report>
        get() = daftar.filter { laporan ->
            val cocokKategori = kategori == null || laporan.category == kategori
            val cocokKata = kataKunci.isBlank() ||
                laporan.title.contains(kataKunci, ignoreCase = true) ||
                laporan.lastSeenLocation.contains(kataKunci, ignoreCase = true)
            cocokKategori && cocokKata
        }
}

/**
 * Arsip laporan: laporan yang sudah ditutup petugas.
 *
 * Sebelumnya kartu "Diarsipkan" di dasbor membuka **moderasi** — dua hal yang
 * berbeda; moderasi mengurus laporan baru, arsip menyimpan yang sudah selesai.
 */
class AdminArsipViewModel(
    private val reportRepository: ReportRepository,
    private val session: SessionStore
) : ViewModel() {

    private val _filter = MutableStateFlow(Pair<String?, String>(null, ""))

    val uiState: StateFlow<ArsipUiState> = combine(
        reportRepository.observeArchivedReports(),
        _filter
    ) { daftar, (kategori, kata) ->
        ArsipUiState(
            daftar = daftar.sortedByDescending { it.createdAt },
            kategori = kategori,
            kataKunci = kata
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ArsipUiState())

    val kategoriTersedia: StateFlow<List<String>> =
        reportRepository.observeArchivedReports()
            .map { daftar -> daftar.map { it.category }.distinct().sorted() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun ubahKategori(kategori: String?) {
        _filter.value = kategori to _filter.value.second
    }

    fun ubahKataKunci(kata: String) {
        _filter.value = _filter.value.first to kata
    }

    /**
     * Kembalikan laporan ke daftar aktif (batal diarsipkan).
     *
     * Hak yang dipakai adalah `role.canModerate` — SATPAM dan ADMIN sama-sama
     * mengelola arsip. Versi sebelumnya memeriksa `STAFF/ADMIN` sehingga
     * tombol Pulihkan di Panel Satpam diam saja tanpa pesan apa pun.
     */
    fun pulihkan(laporan: Report) = viewModelScope.launch {
        val actor = session.currentUser.value
        if (!actor.role.canModerate) {
            _uiStatePesan(AdminUiText.ACCESS_DENIED)
            return@launch
        }
        _uiStatePesan("Memulihkan ${laporan.title}…")
        runCatching { reportRepository.setArchived(laporan.id, archived = false) }
            .onSuccess { _uiStatePesan("${laporan.title} kembali ke daftar aktif.") }
            .onFailure { _uiStatePesan("Gagal memulihkan laporan. Coba lagi.") }
    }

    private fun _uiStatePesan(pesan: String) {
        // Pesan ringkas untuk snackbar; daftar tetap berasal dari Flow.
        _pesan.value = pesan
    }

    private val _pesan = MutableStateFlow<String?>(null)
    val pesan: StateFlow<String?> = _pesan.asStateFlow()

    fun bersihkanPesan() {
        _pesan.value = null
    }
}
