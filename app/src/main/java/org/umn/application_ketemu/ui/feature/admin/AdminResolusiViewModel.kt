package org.umn.application_ketemu.ui.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.ResolusiKetemu
import org.umn.application_ketemu.domain.repository.ResolusiRepository

/**
 * Antrean verifikasi "barang sudah ketemu" untuk satpam/admin.
 *
 * Keputusan di sini hanya menulis status pengajuan; penutupan laporan dan
 * notifikasi ke pemilik dikerjakan trigger database (db/0041).
 */
class AdminResolusiViewModel(
    private val repository: ResolusiRepository,
    private val session: SessionStore
) : ViewModel() {

    val isAllowed: StateFlow<Boolean> = session.currentUser
        .map { it.role.canModerate }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val pending: StateFlow<List<ResolusiKetemu>> = repository.observePending()
        .map { daftar -> daftar.filter { it.menunggu }.sortedBy { it.createdAt } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() {
        _message.value = null
    }

    /**
     * Menyetujui berarti petugas sudah memeriksa bukti (lewat chat) dan barang
     * benar-benar sudah kembali. Menolak wajib menyertakan alasan agar pemilik
     * tahu apa yang harus dilengkapi.
     */
    fun putuskan(resolusi: ResolusiKetemu, setuju: Boolean, catatan: String) = viewModelScope.launch {
        if (!setuju && catatan.isBlank()) {
            _message.value = "Isi alasan penolakan agar pemilik tahu apa yang kurang."
            return@launch
        }
        try {
            repository.putuskan(resolusi.id, setuju, catatan)
            _message.value = if (setuju) {
                "Pengajuan disetujui. Laporan ditutup sebagai selesai."
            } else {
                "Pengajuan ditolak. Pemilik menerima alasannya."
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            android.util.Log.e("AdminResolusi", "putuskan gagal: ${e.message}", e)
            _message.value = "Keputusan gagal disimpan. Coba lagi."
        }
    }
}
