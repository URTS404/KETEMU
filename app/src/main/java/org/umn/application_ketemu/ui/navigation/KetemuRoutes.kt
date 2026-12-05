package org.umn.application_ketemu.ui.navigation

import org.umn.application_ketemu.domain.model.ItemType

/**
 * Daftar rute navigasi aplikasi.
 *
 * Rute khusus Staff/Admin akan ditambahkan pada fase M5 dan dijaga di dua lapis:
 * tidak dirender untuk peran yang salah, dan ditolak oleh Row Level Security
 * di Supabase bila tetap dicoba lewat API.
 */
object KetemuRoutes {
    const val HOME = "home"
    const val MY_REPORTS = "my_reports"
    const val PROFILE = "profile"
    const val MESSAGE = "message"
    const val NOTIFICATIONS = "notifications"
    const val PENGUMUMAN = "pengumuman"

    /**
     * Formulir laporan. Jenis laporan dibawa sebagai argumen supaya tombol
     * "Saya Kehilangan"/"Saya Menemukan" di Beranda langsung membuka formulir
     * dengan pilihan yang benar (purwarupa: modal per jenis).
     */
    const val CREATE_REPORT = "create_report?type={type}"
    const val REPORT_DETAIL = "report_detail/{reportId}"
    const val CONVERSATION = "conversation/{threadId}"

    // Panel admin (khusus STAFF/ADMIN). Dijaga di UI dan di ViewModel; nanti
    // aturan yang sama ditegakkan lagi oleh Row Level Security di Supabase.
    const val ADMIN = "admin"
    const val ADMIN_MODERATION = "admin/moderation"
    const val ADMIN_ARSIP = "admin/arsip"
    const val ADMIN_CLAIMS = "admin/claims"
    const val ADMIN_AUDIT = "admin/audit"
    const val ADMIN_USERS = "admin/users"
    const val ADMIN_KEYS = "admin/keys"
    const val ADMIN_MASTER = "admin/master"
    const val ADMIN_KATEGORI = "admin/kategori"
    const val ADMIN_SHIFT = "admin/shift"
    const val ADMIN_PENGATURAN = "admin/pengaturan"
    const val ADMIN_PENGUMUMAN = "admin/pengumuman"

    /** Master lokasi + usulan pengguna (db/0042). */
    const val ADMIN_LOKASI = "admin/lokasi"

    /** Antrean verifikasi "barang sudah ketemu" (db/0041). */
    const val ADMIN_RESOLUSI = "admin/resolusi"
    const val ADMIN_SERAH_TERIMA = "admin/serah-terima"
    const val ADMIN_PENGEMBALIAN = "admin/pengembalian"

    // Layar penebusan kunci staf untuk pengguna biasa.
    const val STAFF_KEY = "staff_key"

    const val ARG_REPORT_ID = "reportId"
    const val ARG_THREAD_ID = "threadId"
    const val ARG_REPORT_TYPE = "type"

    fun reportDetail(reportId: String): String = "report_detail/$reportId"

    fun conversation(threadId: String): String = "conversation/$threadId"

    /** Rute formulir laporan dengan jenis yang sudah terpilih. */
    fun createReport(type: ItemType): String = "create_report?type=${type.name}"
}
