package org.umn.application_ketemu.data.repository

/**
 * Aturan **satu tempat** untuk menentukan apakah sebuah nilai foto boleh
 * dikirim ke server.
 *
 * Latar belakang bug (Desember 2026): laporan yang dibuat saat offline menyimpan
 * `file:///data/user/0/<paket>/cache/photos/...` di kolom `photo_url`. URI itu
 * hanya hidup di perangkat pembuatnya, sehingga setiap pengguna lain melihat
 * "Foto belum tersedia" — dan tidak ada cara mereka memperbaikinya. Karena itu
 * jalur kirim **wajib** memakai [urlSiapKirim] agar URI lokal tidak pernah naik
 * ke PostgreSQL; foto lokal diunggah lebih dulu (lihat RoomReportRepository).
 */
internal object FotoLaporan {

    private val skemaPublik = listOf("http://", "https://")

    /**
     * URL yang aman dikirim ke server, atau `null` bila nilainya masih menunjuk
     * berkas lokal (`file://`, `content://`, kosong, atau bukan URL sama sekali).
     */
    fun urlSiapKirim(photoUri: String?): String? {
        val bersih = photoUri?.trim().orEmpty()
        if (bersih.isEmpty()) return null
        val publik = skemaPublik.any { bersih.startsWith(it, ignoreCase = true) }
        return if (publik) bersih else null
    }

    /** `true` bila [photoUri] berisi berkas lokal yang masih perlu diunggah. */
    fun perluUnggah(photoUri: String?): Boolean =
        !photoUri.isNullOrBlank() && urlSiapKirim(photoUri) == null
}
