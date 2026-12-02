package org.umn.application_ketemu.core.util

/**
 * Aturan kekuatan kata sandi KETEMU.
 *
 * Indikator di layar pendaftaran dibagi tiga segmen, mengikuti purwarupa:
 *   segmen 1 : panjang minimal [MIN_PANJANG]
 *   segmen 2 : ada angka
 *   segmen 3 : ada huruf besar **dan** karakter simbol
 *
 * Tetap ada aturan minimum yang harus lulus sebelum tombol Daftar aktif:
 * panjang >= [MIN_PANJANG], mengandung huruf, dan mengandung angka. Aturan ini
 * sejalan dengan anjuran NIST (panjang dulu, baru keragaman karakter) dan
 * kebijakan keamanan Google Play yang meminta kata sandi tidak lemah.
 */
object AturanSandi {

    const val MIN_PANJANG = 8

    private val SIMBOL = charArrayOf(
        '!', '@', '#', '$', '%', '^', '&', '*', '(', ')', '-', '_', '+', '=', ',', '.', '?'
    )

    enum class Kekuatan { KOSONG, LEMAH, SEDANG, KUAT }

    /** 0..3 sesuai jumlah segmen yang menyala. */
    fun segmen(sandi: String): Int {
        if (sandi.isEmpty()) return 0
        var n = 0
        if (sandi.length >= MIN_PANJANG) n++
        if (sandi.length >= MIN_PANJANG && sandi.any { it.isDigit() } &&
            sandi.any { it.isLetter() }
        ) n++
        if (sandi.length >= 10 && sandi.any { it.isUpperCase() } &&
            sandi.any { it in SIMBOL }
        ) n++
        return n
    }

    fun kekuatan(sandi: String): Kekuatan = when {
        sandi.isEmpty() -> Kekuatan.KOSONG
        segmen(sandi) <= 1 -> Kekuatan.LEMAH
        segmen(sandi) == 2 -> Kekuatan.SEDANG
        else -> Kekuatan.KUAT
    }

    /** Apakah kata sandi boleh dipakai mendaftar. */
    fun memadai(sandi: String): Boolean =
        sandi.length >= MIN_PANJANG && sandi.any { it.isLetter() } && sandi.any { it.isDigit() }

    /** Alasan penolakan yang siap ditampilkan, atau null bila sudah memadai. */
    fun alasan(sandi: String): String? = when {
        sandi.isEmpty() -> "Kata sandi belum diisi"
        sandi.length < MIN_PANJANG -> "Minimal $MIN_PANJANG karakter"
        sandi.none { it.isLetter() } -> "Tambahkan huruf"
        sandi.none { it.isDigit() } -> "Tambahkan angka"
        else -> null
    }
}
