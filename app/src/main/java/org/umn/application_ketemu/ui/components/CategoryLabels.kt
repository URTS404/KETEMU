package org.umn.application_ketemu.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.umn.application_ketemu.data.repository.KategoriStore

/**
 * Nama kategori untuk ditampilkan di kartu, filter, dan statistik.
 *
 * Dibaca dari [KategoriStore] sebagai StateFlow supaya perubahan nama oleh
 * admin langsung terlihat tanpa membangun ulang aplikasi. Id yang tidak dikenal
 * (mis. kategori lama yang sudah dihapus) ditampilkan apa adanya agar laporan
 * tidak tampak rusak.
 */
@Composable
internal fun labelKategori(id: String): String {
    val daftar by KategoriStore.daftar.collectAsStateWithLifecycle()
    return daftar.firstOrNull { it.id == id }?.nama ?: id
}

/** Versi non-Compose untuk ViewModel / perhitungan statistik. */
internal fun namaKategori(id: String): String = KategoriStore.nama(id)
