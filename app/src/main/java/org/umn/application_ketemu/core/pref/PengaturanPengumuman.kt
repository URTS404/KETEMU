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

    /**
     * Penanda versi yang naik setiap kali daftar "sudah dilihat" berubah.
     *
     * SharedPreferences tidak reaktif; badge lonceng (Beranda & Kotak Masuk)
     * dan status "Baru" pada kartu pengumuman mengamati flow ini supaya
     * hitungannya langsung diperbarui setelah pengguna menekan "Tandai dilihat"
     * atau menutup pop-up.
     */
    private val _versi = MutableStateFlow(0)
    val versi: StateFlow<Int> = _versi.asStateFlow()

    /** Penundaan "jangan tampilkan lagi hari ini"; 0 = tidak ditunda. */
    private val _tunda = MutableStateFlow(preferensi.getLong(KUNCI_TUNDA, 0L))

    /** Diamati layar Akun & Beranda supaya sakelar ikut berubah saat ditunda. */
    val tunda: StateFlow<Long> = _tunda.asStateFlow()

    /**
     * Sakelar sebenarnya yang dilihat pengguna: mati bila dimatikan manual
     * **atau** sedang ditunda sampai besok. Besok penundaan kedaluwarsa sendiri,
     * jadi sakelar menyala lagi tanpa interaksi apa pun.
     */
    fun aktifSekarang(sekarang: Long = System.currentTimeMillis()): Boolean =
        _aktif.value && sekarang >= _tunda.value && sekarang >= tundaSampai()

    fun setAktif(nilai: Boolean) {
        preferensi.edit().putBoolean(KUNCI_AKTIF, nilai).apply()
        _aktif.value = nilai
        // Menyalakan kembali secara manual membatalkan penundaan "hari ini",
        // supaya pengguna yang baru mematikan lalu menyalakan tidak bingung
        // karena pop-up tetap tidak muncul sampai besok.
        if (nilai) setTundaSampai(0L)
    }

    /** Id pengumuman yang sudah pernah tampil sebagai pop-up untuk [userId]. */
    fun sudahDilihat(userId: String): Set<String> =
        preferensi.getStringSet(kunciSudah(userId), emptySet())?.toSet().orEmpty()

    /**
     * Menandai satu pengumuman sudah tampil. Daftar dipangkas agar preferensi
     * tidak tumbuh tanpa batas ketika pengumuman terus bertambah.
     */
    fun tandaiDilihat(userId: String, pengumumanId: String) {
        tandaiDilihat(userId, listOf(pengumumanId))
    }

    /**
     * Menandai beberapa pengumuman sekaligus. Dipakai saat pop-up ditutup:
     * pengumuman yang lebih lama ikut ditandai agar tidak muncul beruntun
     * satu per satu setiap aplikasi dibuka; isinya tetap ada di banner/daftar.
     */
    fun tandaiDilihat(userId: String, pengumumanIds: Collection<String>) {
        if (pengumumanIds.isEmpty()) return
        val baru = (sudahDilihat(userId) + pengumumanIds).toList().takeLast(MAKS_SIMPAN).toSet()
        preferensi.edit().putStringSet(kunciSudah(userId), baru).apply()
        _versi.value = _versi.value + 1
    }

    /** Epoch millis sampai kapan pop-up ditunda (dari centang "hari ini"). */
    fun tundaSampai(): Long = preferensi.getLong(KUNCI_TUNDA, 0L)

    fun setTundaSampai(epochMillis: Long) {
        preferensi.edit().putLong(KUNCI_TUNDA, epochMillis).apply()
        _tunda.value = epochMillis
    }

    /** Boleh menampilkan pop-up sekarang? Menghormati sakelar dan penundaan. */
    fun bolehTampil(sekarang: Long = System.currentTimeMillis()): Boolean =
        aktifSekarang(sekarang)

    /** Menghapus penanda (dipakai saat keluar akun / pengujian). */
    fun lupakan(userId: String) {
        preferensi.edit().remove(kunciSudah(userId)).apply()
        _versi.value = _versi.value + 1
    }

    private fun kunciSudah(userId: String) = "$KUNCI_SUDAH$userId"

    private companion object {
        const val NAMA_BERKAS = "ketemu_pengumuman"
        const val KUNCI_AKTIF = "popup_aktif"
        const val KUNCI_SUDAH = "sudah_"
        const val KUNCI_TUNDA = "tunda_sampai"
        const val MAKS_SIMPAN = 200
    }
}
