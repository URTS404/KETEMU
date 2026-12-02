package org.umn.application_ketemu.core.util

/**
 * Kode akses satpam: 10 karakter yang diterbitkan admin.
 *
 * Kode ini sekaligus menjadi kata sandi akun satpam, sehingga satpam tidak
 * perlu email kampus. Alamat emailnya diturunkan dari kode
 * (`<kode>@satpam.umn.ac.id`) agar Supabase Auth tetap bisa memakai alur
 * email+sandi biasa tanpa membuat jalur autentikasi khusus.
 *
 * Huruf yang mudah tertukar (0/o, 1/l/i) tidak dipakai supaya kode aman
 * diketik ulang dari kertas atau dibacakan lewat telepon.
 */
object KodeSatpam {

    const val PANJANG = 10

    /** Alfabet kode; dicetak kecil karena alamat email tidak peka huruf besar-kecil. */
    const val ALFABET = "abcdefghjkmnpqrstuvwxyz23456789"

    const val DOMAIN = "satpam.umn.ac.id"

    /** Menyeragamkan input pengguna: buang spasi/tanda hubung, jadikan huruf kecil. */
    fun rapikan(masukan: String): String =
        masukan.lowercase().filter { it.isLetterOrDigit() }

    /** Validasi bentuk kode (panjang dan alfabet), belum keabsahan di server. */
    fun valid(kode: String): Boolean =
        kode.length == PANJANG && kode.all { it in ALFABET }

    /** Email turunan yang dipakai untuk masuk ke Supabase Auth. */
    fun emailUntuk(kode: String): String = "${rapikan(kode)}@$DOMAIN"

    /**
     * Menampilkan kode per dua-dua supaya mudah dibaca: `ab3d-ef5h-jk`.
     */
    fun tampilan(kode: String): String =
        rapikan(kode).chunked(4).joinToString("-")
}
