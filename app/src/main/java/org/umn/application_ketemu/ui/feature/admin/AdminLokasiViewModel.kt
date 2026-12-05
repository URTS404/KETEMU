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
import org.umn.application_ketemu.domain.model.LokasiBarang
import org.umn.application_ketemu.domain.model.UsulanLokasi
import org.umn.application_ketemu.domain.repository.LokasiRepository

/**
 * Panel admin: master lokasi kampus + antrean usulan pengguna (db/0042).
 *
 * Hanya ADMIN yang boleh menambah lokasi/memutuskan usulan (RLS juga menegakkan
 * hal ini); satpam tidak memiliki akses tulis.
 */
class AdminLokasiViewModel(
    private val repository: LokasiRepository,
    session: SessionStore
) : ViewModel() {

    val isAdmin: StateFlow<Boolean> = session.currentUser
        .map { it.role.name == "ADMIN" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _daftar = MutableStateFlow<List<LokasiBarang>>(emptyList())
    val daftar: StateFlow<List<LokasiBarang>> = _daftar.asStateFlow()

    private val _usulan = MutableStateFlow<List<UsulanLokasi>>(emptyList())
    val usulan: StateFlow<List<UsulanLokasi>> = _usulan.asStateFlow()

    private val _migrasiBelum = MutableStateFlow(false)

    /** Tabel `locations` belum ada -> tampilkan langkah perbaikan, bukan kosong. */
    val migrasiBelum: StateFlow<Boolean> = _migrasiBelum.asStateFlow()

    private val _memuat = MutableStateFlow(true)
    val memuat: StateFlow<Boolean> = _memuat.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    init {
        muat()
    }

    fun muat() = viewModelScope.launch {
        _memuat.value = true
        runCatching { repository.daftar(termasukNonaktif = true) }
            .onSuccess {
                _migrasiBelum.value = false
                _daftar.value = it
            }
            .onFailure { galat ->
                _migrasiBelum.value = galat.message ==
                    org.umn.application_ketemu.data.remote.SupabaseLokasiRepository.MIGRASI_BELUM
            }
        runCatching { repository.daftarUsulan() }
            .onSuccess { _usulan.value = it.filter { u -> u.menunggu } }
        _memuat.value = false
    }

    fun tambah(nama: String, gedung: String) = viewModelScope.launch {
        if (nama.isBlank()) {
            _message.value = "Nama lokasi wajib diisi."
            return@launch
        }
        try {
            repository.tambah(nama, gedung).fold(
                onSuccess = { _message.value = "Lokasi \"${it.name}\" ditambahkan." },
                onFailure = { _message.value = "Gagal menambah lokasi (mungkin sudah ada)." }
            )
            muat()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            _message.value = "Gagal menambah lokasi. Coba lagi."
        }
    }

    fun ubah(lokasi: LokasiBarang, nama: String, gedung: String) = viewModelScope.launch {
        repository.ubah(lokasi.id, nama, gedung)
            .onSuccess {
                _message.value = "Lokasi diperbarui menjadi \"${nama.trim()}\"."
                muat()
            }
            .onFailure { _message.value = "Gagal memperbarui lokasi (mungkin nama sudah dipakai)." }
    }

    fun hapus(lokasi: LokasiBarang) = viewModelScope.launch {
        repository.hapus(lokasi.id)
            .onSuccess {
                _message.value = "Lokasi \"${lokasi.name}\" dihapus dari dropdown."
                muat()
            }
            .onFailure { _message.value = "Gagal menghapus lokasi. Coba lagi." }
    }

    fun setAktif(lokasi: LokasiBarang) = viewModelScope.launch {
        repository.setAktif(lokasi.id, !lokasi.aktif)
            .onSuccess { muat() }
            .onFailure { _message.value = "Gagal mengubah status lokasi." }
    }

    fun putuskan(usulan: UsulanLokasi, setuju: Boolean, catatan: String) = viewModelScope.launch {
        repository.putuskanUsulan(usulan.id, setuju, catatan).fold(
            onSuccess = {
                _message.value = if (setuju) {
                    "Usulan disetujui dan lokasi ditambahkan."
                } else {
                    "Usulan ditolak."
                }
            },
            onFailure = { _message.value = "Keputusan gagal disimpan. Coba lagi." }
        )
        muat()
    }

    fun clearMessage() {
        _message.value = null
    }
}
