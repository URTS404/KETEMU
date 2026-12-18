package org.umn.application_ketemu.data.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.umn.application_ketemu.domain.model.KategoriBarang
import org.umn.application_ketemu.domain.model.KategoriBawaan
import org.umn.application_ketemu.domain.model.urutkanKategori

/**
 * Cache kategori barang untuk seluruh aplikasi.
 *
 * Alasannya: nama kategori dipakai di banyak tempat (kartu, filter, statistik)
 * padahal sumbernya server. Menyimpan satu salinan di sini membuat layar tidak
 * perlu masing-masing memanggil jaringan. Isi awal = [KategoriBawaan] supaya
 * aplikasi tetap wajar saat offline / sebelum tabel `categories` terbaca.
 */
object KategoriStore {

    private val _daftar = MutableStateFlow(KategoriBawaan.DAFTAR)

    /** Kategori aktif, sudah urut; dapat dikoleksi Compose agar nama ikut berubah. */
    val daftar: StateFlow<List<KategoriBarang>> = _daftar.asStateFlow()

    /** Menimpa cache; daftar kosong diabaikan agar offline tidak mengosongkan UI. */
    fun simpan(baru: List<KategoriBarang>) {
        if (baru.isNotEmpty()) _daftar.value = urutkanKategori(baru)
    }

    fun kembaliKeBawaan() {
        _daftar.value = KategoriBawaan.DAFTAR
    }

    /** Nama tampilan untuk [id] dari cache terakhir. */
    fun nama(id: String): String =
        _daftar.value.firstOrNull { it.id == id }?.nama ?: KategoriBawaan.nama(id)
}
