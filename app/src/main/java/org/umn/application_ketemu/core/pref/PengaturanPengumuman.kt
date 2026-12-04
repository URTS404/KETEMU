package org.umn.application_ketemu.core.pref

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Preferensi pop-up pengumuman saat aplikasi dibuka.
 *
 * - [aktif] satu sakelar per perangkat (dapat dimatikan dari layar Akun).
 * - Id pengumuman yang sudah pernah muncul disimpan per pengguna, jadi akun lain
 *   di perangkat yang sama tetap melihat pengumumannya sendiri. Disimpan di
 *   SharedPreferences karena datanya kecil dan tidak perlu disinkronkan.
 */
class PengaturanPengumuman(context: Context) {

    private val preferensi =
        context.applicationContext.getSharedPreferences(NAMA_BERKAS, Context.MODE_PRIVATE)

    private val _aktif = MutableStateFlow(preferensi.getBoolean(KUNCI_AKTIF, true))
    val aktif: StateFlow<Boolean> = _aktif.asStateFlow()

    fun setAktif(nilai: Boolean) {
        preferensi.edit().putBoolean(KUNCI_AKTIF, nilai).apply()
        _aktif.value = nilai
    }

    /** Id pengumuman yang sudah pernah tampil sebagai pop-up untuk [userId]. */
    fun sudahDilihat(userId: String): Set<String> =
        preferensi.getStringSet(kunciSudah(userId), emptySet())?.toSet().orEmpty()

    /**
     * Menandai satu pengumuman sudah tampil. Daftar dipangkas agar preferensi
     * tidak tumbuh tanpa batas ketika pengumuman terus bertambah.
     */
    fun tandaiDilihat(userId: String, pengumumanId: String) {
        val baru = (sudahDilihat(userId) + pengumumanId).toList().takeLast(MAKS_SIMPAN).toSet()
        preferensi.edit().putStringSet(kunciSudah(userId), baru).apply()
    }

    /** Menghapus penanda (dipakai saat keluar akun / pengujian). */
    fun lupakan(userId: String) {
        preferensi.edit().remove(kunciSudah(userId)).apply()
    }

    private fun kunciSudah(userId: String) = "$KUNCI_SUDAH$userId"

    private companion object {
        const val NAMA_BERKAS = "ketemu_pengumuman"
        const val KUNCI_AKTIF = "popup_aktif"
        const val KUNCI_SUDAH = "sudah_"
        const val MAKS_SIMPAN = 200
    }
}
