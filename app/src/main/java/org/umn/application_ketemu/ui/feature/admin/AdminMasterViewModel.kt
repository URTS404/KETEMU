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
import org.umn.application_ketemu.domain.repository.MasterOpsiRepository

/** Data layar "Data master" pada panel admin. */
data class AdminMasterUiState(
    val kategori: KategoriOpsi = KategoriOpsi.FAKULTAS,
    val opsi: List<OpsiMaster> = emptyList(),
    val canManage: Boolean = false,
    val pesan: String? = null,
    val sibuk: Boolean = false
)

/**
 * ViewModel pengelolaan data master (fakultas, unit kerja, pos satpam).
 *
 * Hanya ADMIN yang boleh menulis; server menegakkan aturan yang sama lewat RLS
 * `master_opsi_*`, jadi menekan tombol dari akun lain tidak akan mengubah data.
 */
class AdminMasterViewModel(
    private val repository: MasterOpsiRepository,
    private val session: SessionStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AdminMasterUiState(canManage = session.currentUser.value.role.canManageUsers)
    )
    val uiState: StateFlow<AdminMasterUiState> = _uiState.asStateFlow()

    init {
        muat()
    }

    fun pilihKategori(kategori: KategoriOpsi) {
        _uiState.update { it.copy(kategori = kategori, pesan = null) }
        muat()
    }

    private fun muat() {
        viewModelScope.launch {
            _uiState.update { it.copy(sibuk = true) }
            val hasil = repository.daftar(_uiState.value.kategori)
            _uiState.update { it.copy(opsi = hasil, sibuk = false) }
        }
    }

    fun tambah(nama: String) {
        if (nama.isBlank()) {
            _uiState.update { it.copy(pesan = "Nama tidak boleh kosong") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(sibuk = true) }
            val hasil = repository.tambah(_uiState.value.kategori, nama.trim())
            _uiState.update {
                it.copy(
                    sibuk = false,
                    pesan = hasil.exceptionOrNull()?.let { e ->
                        pesanGalat(e.message)
                    } ?: "\"${nama.trim()}\" ditambahkan"
                )
            }
            muat()
        }
    }

    fun ubah(id: String, nama: String) {
        if (nama.isBlank()) {
            _uiState.update { it.copy(pesan = "Nama tidak boleh kosong") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(sibuk = true) }
            val hasil = repository.ubah(id, nama.trim())
            _uiState.update {
                it.copy(
                    sibuk = false,
                    pesan = hasil.exceptionOrNull()?.let { e -> pesanGalat(e.message) }
                        ?: "Nama diperbarui"
                )
            }
            muat()
        }
    }

    fun hapus(item: OpsiMaster) {
        viewModelScope.launch {
            _uiState.update { it.copy(sibuk = true) }
            val hasil = repository.hapus(item.id)
            _uiState.update {
                it.copy(
                    sibuk = false,
                    pesan = hasil.exceptionOrNull()?.let { e -> pesanGalat(e.message) }
                        ?: "\"${item.nama}\" dihapus"
                )
            }
            muat()
        }
    }

    fun bersihkanPesan() = _uiState.update { it.copy(pesan = null) }

    /**
     * Menerjemahkan galat server menjadi kalimat yang bisa ditindaklanjuti.
     * Duplikat paling sering terjadi karena admin menambah nama yang sama.
     */
    private fun pesanGalat(pesan: String?): String {
        val teks = pesan.orEmpty()
        return when {
            teks.contains("master_opsi_unik", ignoreCase = true) ||
                teks.contains("duplicate key", ignoreCase = true) ->
                "Nama itu sudah ada di daftar."
            teks.contains("row-level security", ignoreCase = true) ||
                teks.contains("policy", ignoreCase = true) ->
                "Ditolak server: hanya admin yang boleh mengubah data master."
            teks.isBlank() -> "Gagal menyimpan. Periksa koneksi internet."
            else -> "Gagal menyimpan: $teks"
        }
    }
}
