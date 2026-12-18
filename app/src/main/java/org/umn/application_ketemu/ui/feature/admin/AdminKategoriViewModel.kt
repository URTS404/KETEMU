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
import org.umn.application_ketemu.domain.model.KategoriBawaan
import org.umn.application_ketemu.domain.model.urutkanKategori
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
 *
 * Urutan tampil: nomor `urutan` mulai 0 dan bertambah +1 untuk kategori baru
 * (trigger `categories_urutan_trg`, db/0054). Admin dapat mengubah nama sekaligus
 * nomor urut lewat dialog ubah; kategori yang belum dipakai laporan bisa dihapus,
 * yang masih dipakai ditolak FK dan diminta dinonaktifkan.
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
            val hasil = urutkanKategori(repository.daftar(termasukNonaktif = true))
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

    /** Mengubah nama dan urutan tampil kategori; [urutan] null = urutan tidak diubah. */
    fun ubah(id: String, nama: String, urutan: Int? = null) {
        val bersih = nama.trim()
        if (bersih.length < 2) {
            _uiState.update { it.copy(pesan = "Nama kategori minimal 2 huruf") }
            return
        }
        // "Lainnya" selalu di urutan terakhir (hardcode) — abaikan urutan kiriman.
        val urutanAman = if (id == KategoriBawaan.LAINNYA) null else urutan
        if (urutanAman != null && urutanAman < 0) {
            _uiState.update { it.copy(pesan = "Urutan minimal 0") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(sibuk = true) }
            val hasil = repository.ubah(id, bersih, urutanAman)
            _uiState.update {
                it.copy(
                    sibuk = false,
                    pesan = hasil.exceptionOrNull()?.let { e -> pesanGalat(e.message) }
                        ?: "Kategori diperbarui"
                )
            }
            muat()
        }
    }

    /** Menghapus kategori; ditolak bila masih ada laporan yang memakainya (FK). */
    fun hapus(item: KategoriBarang) {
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

    /** Terjemahkan galat PostgREST/Supabase menjadi pesan yang bisa ditindaklanjuti. */
    private fun pesanGalat(pesan: String?): String {
        val teks = pesan.orEmpty()
        return when {
            teks.contains("categories_nama_unik", ignoreCase = true) ||
                teks.contains("duplicate key", ignoreCase = true) ->
                "Nama kategori itu sudah ada"
            teks.contains("tidak boleh dihapus", ignoreCase = true) ||
                teks.contains("kategori lainnya", ignoreCase = true) ->
                "Kategori \"Lainnya\" adalah bawaan sistem dan tidak bisa dihapus"
            teks.contains("foreign key", ignoreCase = true) ||
                teks.contains("reports_category_id_fkey", ignoreCase = true) ||
                teks.contains("23503") ->
                "Masih ada laporan yang memakai kategori ini — tidak bisa dihapus. Nonaktifkan saja."
            teks.contains("column", ignoreCase = true) && teks.contains("aktif") ->
                "Jalankan db/0039_kategori_barang.sql dulu di Supabase"
            teks.contains("urutan", ignoreCase = true) &&
                (teks.contains("does not exist", ignoreCase = true) ||
                    teks.contains("schema cache", ignoreCase = true)) ->
                "Jalankan db/0054_urutan_kategori.sql dulu di Supabase"
            teks.isBlank() -> "Gagal menyimpan kategori"
            else -> teks
        }
    }
}
