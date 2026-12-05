package org.umn.application_ketemu.core.sesi

import android.content.Context

/**
 * Pencatat waktu aplikasi terakhir ditinggal untuk auto-logout.
 *
 * Batas menit disimpan lokal (di-cache dari `app_settings`) supaya pemeriksaan
 * saat aplikasi dibuka tidak perlu menunggu jaringan. Nilai cache disegarkan
 * setiap aplikasi mulai dan setiap kali admin menyimpan pengaturan.
 *
 * Yang dihitung adalah waktu di latar belakang/keluar, bukan diam di layar:
 * sesuai keputusan pengguna, aplikasi yang masih terbuka tidak memutus sesi.
 */
class IdleSesi(context: Context) {

    private val prefs = context.getSharedPreferences("ketemu_idle", Context.MODE_PRIVATE)

    /** Simpan saat aplikasi masuk latar belakang / ditutup. */
    fun catatKeluar(sekarang: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_TERAKHIR, sekarang).apply()
    }

    /**
     * `true` bila aplikasi ditinggal lebih lama daripada batas dan sebelumnya
     * memang pernah ditinggal (bukan peluncuran pertama).
     */
    fun kedaluwarsa(sekarang: Long = System.currentTimeMillis()): Boolean {
        val terakhir = prefs.getLong(KEY_TERAKHIR, 0L)
        if (terakhir <= 0L) return false
        val batasDetik = batasMenit() * 60L
        return (sekarang - terakhir) / 1000L > batasDetik
    }

    fun batasMenit(): Int = prefs.getInt(KEY_BATAS, BAWAAN_MENIT).coerceIn(MIN_MENIT, MAKS_MENIT)

    fun simpanBatas(menit: Int) {
        if (menit !in MIN_MENIT..MAKS_MENIT) return
        prefs.edit().putInt(KEY_BATAS, menit).apply()
    }

    /** Dipakai setelah logout agar peluncuran berikutnya tidak langsung logout lagi. */
    fun lupakan() {
        prefs.edit().remove(KEY_TERAKHIR).apply()
    }

    companion object {
        const val BAWAAN_MENIT = 5
        const val MIN_MENIT = 1
        const val MAKS_MENIT = 60
        private const val KEY_TERAKHIR = "terakhir_keluar"
        private const val KEY_BATAS = "batas_menit"
    }
}
