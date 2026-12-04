package org.umn.application_ketemu.ui.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.umn.application_ketemu.data.repository.KategoriStore
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.KategoriBarang
import org.umn.application_ketemu.domain.repository.KategoriRepository

/** Data layar "Kategori barang" pada panel admin. */
data class AdminKategoriUiState(
    val daftar: List<KategoriBarang> = emptyList(),
    val canManage: Boolean = false,
    val pesan: String? = null,
    val sibuk: Boolean = false
)

/**
 * Pengelolaan kategori barang (tabel `categories`).
 *
 * Kategori dipakai laporan sebagai `category_id` berupa teks, jadi menambah
 * kategori tidak mengubah skema dan laporan lama tetap valid. Server menegakkan
 * "hanya admin" lewat policy `categories_write`.
 */
class AdminKategoriViewModel(
    private val repository: KategoriRepository,
    private val session: SessionStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AdminKategoriUiState(canManage = session.currentUser.value.role.canManageUsers)
    )
    val uiState: StateFlow<AdminKategoriUiState> = _uiState.asStateFlow()

    init {
        muat()
    }

    private fun muat() {
        viewModelScope.launch {
            _uiState.update { it.copy(sibuk = true) }
            val hasil = repository.daftar(termasukNonaktif = true)
            KategoriStore.simpan(hasil.filter { it.aktif })
            _uiState.update { it.copy(daftar = hasil, sibuk = false) }
        }
    }

    fun tambah(nama: String) {
        val bersih = nama.trim()
        if (bersih.length < 2) {
            _uiState.update { it.copy(pesan = "Nama kategori minimal 2 huruf") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(sibuk = true) }
            val hasil = repository.tambah(bersih)
            _uiState.update {
                it.copy(
                    sibuk = false,
                    pesan = hasil.exceptionOrNull()?.let { e -> pesanGalat(e.message) }
                        ?: "\"$bersih\" ditambahkan"
                )
            }
            muat()
        }
    }

    fun ubah(id: String, nama: String) {
        val bersih = nama.trim()
        if (bersih.length < 2) {
            _uiState.update { it.copy(pesan = "Nama kategori minimal 2 huruf") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(sibuk = true) }
            val hasil = repository.ubah(id, bersih)
            _uiState.update {
                it.copy(
                    sibuk = false,
                    pesan = hasil.exceptionOrNull()?.let { e -> pesanGalat(e.message) }
                        ?: "Nama kategori diperbarui"
                )
            }
            muat()
        }
    }

    fun setAktif(item: KategoriBarang) {
        viewModelScope.launch {
            _uiState.update { it.copy(sibuk = true) }
            val hasil = repository.setAktif(item.id, !item.aktif)
            _uiState.update {
                it.copy(
                    sibuk = false,
                    pesan = hasil.exceptionOrNull()?.let { e -> pesanGalat(e.message) }
                        ?: if (item.aktif) "\"${item.nama}\" dinonaktifkan" else "\"${item.nama}\" diaktifkan"
                )
            }
            muat()
        }
    }

    fun bersihkanPesan() = _uiState.update { it.copy(pesan = null) }

    /**
     * Kategori yang sudah dipakai laporan tidak bisa dihapus (FK `reports`),
     * jadi UI hanya menawarkan nonaktif. Galat duplikat nama juga diterjemahkan.
     */
    private fun pesanGalat(pesan: String?): String {
        val teks = pesan.orEmpty()
        return when {
            teks.contains("categories_nama_unik", ignoreCase = true) ||
                teks.contains("duplicate key", ignoreCase = true) ->
                "Nama kategori itu sudah ada"
            teks.contains("column", ignoreCase = true) && teks.contains("aktif") ->
                "Jalankan db/0039_kategori_barang.sql dulu di Supabase"
            teks.isBlank() -> "Gagal menyimpan kategori"
            else -> teks
        }
    }
}
