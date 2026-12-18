package org.umn.application_ketemu.ui.feature.detail

/**
 * Teks yang dipakai bersama oleh ViewModel halaman detail.
 *
 * Disimpan sebagai konstanta (bukan `stringResource`) karena ViewModel tidak
 * memegang Context; layar menampilkan pesan apa adanya pada snackbar. Pola ini
 * sama dengan `AdminUiText` pada panel admin.
 */
internal object ClaimUiText {
    /** Panjang minimum ciri barang; sama dengan batas di server (db/0051). */
    const val MIN_ANSWER_LENGTH = 20

    const val REPORT_NOT_FOUND = "Laporan tidak ditemukan."
    const val LOST_REPORT_REQUIRED =
        "Pilih laporan barang hilang Anda dulu sebagai bukti kepemilikan."
    const val LOST_REPORT_INVALID =
        "Laporan hilang yang dipilih tidak valid atau sudah diarsipkan."
    const val RATE_LIMITED =
        "Terlalu banyak klaim Anda ditolak dalam 7 hari terakhir. Ajukan klaim langsung ke petugas pos."
    /** Klaim sudah 3 kali ditolak untuk barang ini (db/0065) — tidak bisa lagi. */
    const val KESEMPATAN_HABIS =
        "Kesempatan klaim habis: klaim Anda untuk barang ini sudah ditolak 3 kali. " +
            "Hubungi petugas pos bila barang benar milik Anda."
    const val BELUM_VERIFIKASI =
        "Akun belum diverifikasi, jadi belum bisa mengajukan klaim. Hubungi admin KETEMU."
    const val OWN_REPORT = "Ini laporan Anda sendiri, jadi tidak perlu diklaim."
    const val NOT_AT_POS =
        "Klaim hanya bisa diajukan untuk barang temuan yang sudah dititipkan di pos."
    const val ALREADY_SUBMITTED =
        "Anda sudah mengajukan klaim untuk barang ini. Tunggu keputusan petugas."
    /** Klaim lama masih MENUNGGU/DISETUJUI, jadi belum boleh mengajukan lagi. */
    const val ALREADY_ACTIVE =
        "Klaim Anda untuk barang ini masih aktif. Cek statusnya di halaman ini."
    const val ANSWER_TOO_SHORT =
        "Tulis ciri barang minimal 20 karakter agar petugas bisa memverifikasi."
    const val SUBMITTED =
        "Klaim terkirim. Petugas akan mencocokkan ciri barang dan bukti sebelum menyerahkannya."
    const val SUBMIT_FAILED =
        "Klaim gagal dikirim. Periksa koneksi lalu coba lagi."
    const val FITUR_BELUM_AKTIF =
        "Fitur keamanan klaim belum aktif di server. Jalankan db/0051_keamanan_klaim.sql di Supabase."

    /** Penghapusan laporan ditolak karena laporan masih diproses petugas. */
    const val DELETE_BLOCKED_BY_CLAIM =
        "Laporan belum bisa dihapus: masih ada klaim yang diproses petugas, atau laporan ini bukan milik akun Anda."

    /** Pengklaim membatalkan pengajuannya sendiri (baris klaim dihapus). */
    const val CANCEL_DONE =
        "Pengajuan klaim dibatalkan. Anda bisa mengajukan lagi kapan saja."

    const val CANCEL_FAILED =
        "Klaim gagal dibatalkan. Klaim yang sudah diputuskan petugas tidak bisa dibatalkan."

    const val DELETE_FAILED =
        "Laporan gagal dihapus. Periksa koneksi lalu coba lagi."
}
