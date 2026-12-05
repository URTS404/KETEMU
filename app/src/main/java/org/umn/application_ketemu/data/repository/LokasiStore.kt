package org.umn.application_ketemu.data.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.umn.application_ketemu.domain.model.LokasiBarang
import org.umn.application_ketemu.domain.repository.LokasiLokal

/**
 * Cache master lokasi untuk dropdown laporan.
 *
 * Satu salinan di memori dipakai formulir (dan layar lain yang butuh nama
 * lokasi) supaya tidak memanggil jaringan berulang. Isi awal diambil dari
 * daftar bawaan agar dropdown tetap bisa dipakai saat offline.
 */
object LokasiStore {

    private val _daftar = MutableStateFlow(LokasiLokal.LOKASI_BAWAAN)

    val daftar: StateFlow<List<LokasiBarang>> = _daftar.asStateFlow()

    fun simpan(baru: List<LokasiBarang>) {
        if (baru.isNotEmpty()) _daftar.value = baru
    }

    fun kembaliKeBawaan() {
        _daftar.value = LokasiLokal.LOKASI_BAWAAN
    }

    fun nama(id: String): String =
        _daftar.value.firstOrNull { it.id == id }?.name.orEmpty()
}
