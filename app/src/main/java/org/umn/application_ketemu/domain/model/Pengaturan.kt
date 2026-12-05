package org.umn.application_ketemu.domain.model

/**
 * Pengaturan aplikasi yang bisa diubah admin: jam layanan pos, batas SLA
 * pengambilan, ambang "barang mengendap", dan teks Syarat & Ketentuan.
 *
 * Disimpan di tabel `app_settings` sebagai pasangan key-value agar menambah
 * pengaturan baru tidak perlu migrasi kolom.
 */
data class Pengaturan(
    val jamBuka: String = "07:00",
    val jamTutup: String = "17:00",
    val slaHari: Int = 7,
    val mengendapHari: Int = 14,
    val teksSnk: String = "",
    /** Lama aplikasi boleh ditinggal sebelum sesi diakhiri otomatis. */
    val idleLogoutMenit: Int = 5
) {
    companion object {
        const val KEY_JAM_BUKA = "jam_buka"
        const val KEY_JAM_TUTUP = "jam_tutup"
        const val KEY_SLA = "sla_hari"
        const val KEY_MENGENDAP = "mengendap_hari"
        const val KEY_SNK = "teks_snk"
        const val KEY_IDLE_LOGOUT = "idle_logout_menit"

        /** Nilai awal bila tabel belum terisi. */
        val BAWAAN = Pengaturan(
            teksSnk = "Pengguna wajib memakai email resmi kampus. Klaim barang hanya sah " +
                "setelah diverifikasi petugas pos. Barang yang melewati batas pengambilan " +
                "masuk tinjauan admin."
        )

        /** Batas wajar agar admin tidak salah isi (mis. SLA 0 hari). */
        val SLA_MIN = 1
        val SLA_MAKS = 30
        val MENGENDAP_MIN = 3
        val MENGENDAP_MAKS = 60

        /** Batas idle: 1 menit (demo cepat) sampai 60 menit. */
        val IDLE_MIN = 1
        val IDLE_MAKS = 60
    }
}
