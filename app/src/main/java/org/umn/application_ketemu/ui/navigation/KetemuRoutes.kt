package org.umn.application_ketemu.ui.navigation

import org.umn.application_ketemu.domain.model.ItemType

/**
 * Daftar rute navigasi aplikasi.
 *
 * Rute khusus Staff/Admin dijaga di dua lapis: tidak dirender untuk peran yang
 * salah, dan ditolak oleh Row Level Security di Supabase bila tetap dicoba
 * lewat API.
 *
 * Sejak konsolidasi panel (db/0053), seluruh Panel Admin & Panel Satpam hanya
 * memakai SATU rute [ADMIN]. Navigasi di dalam panel memakai tab datar
 * (`PanelNavBar` per peran) + tab dalam layar (hub), bukan rute per fitur.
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

    /** Satu-satunya pintu masuk Panel Admin & Panel Satpam (khusus STAFF/ADMIN/SATPAM). */
    const val ADMIN = "admin"

    const val ARG_REPORT_ID = "reportId"
    const val ARG_THREAD_ID = "threadId"
    const val ARG_REPORT_TYPE = "type"

    fun reportDetail(reportId: String): String = "report_detail/$reportId"

    fun conversation(threadId: String): String = "conversation/$threadId"

    /** Rute formulir laporan dengan jenis yang sudah terpilih. */
    fun createReport(type: ItemType): String = "create_report?type=${type.name}"
}
