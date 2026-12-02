package org.umn.application_ketemu.domain.model

/**
 * Peran pengguna sesuai PRD bagian Target Audience (closed-ecosystem kampus).
 *
 * USER  : mahasiswa/dosen — melapor, mencari, mengajukan klaim
 * STAFF : satpam/petugas pos — memverifikasi pengambilan barang (anti-fraud)
 * ADMIN : pengawas sistem — mengelola user & memantau log aktivitas
 *
 * Pemisahan STAFF vs ADMIN disengaja: STAFF bekerja pada **barang** (verifikasi,
 * arsip, serah-terima), ADMIN bekerja pada **sistem** (peran akun, master data,
 * penghapusan permanen).
 */
enum class UserRole {
    USER,
    DOSEN,
    STAFF,
    SATPAM,
    ADMIN;

    /** Label ringkas untuk tombol/pil yang sempit. */
    val labelSingkat: String
        get() = when (this) {
            USER -> "Mahasiswa"
            DOSEN -> "Dosen"
            STAFF -> "Staf"
            SATPAM -> "Satpam"
            ADMIN -> "Admin"
        }

    /** Label pendek untuk tampilan. */
    val label: String
        get() = when (this) {
            USER -> "Mahasiswa"
            DOSEN -> "Dosen"
            STAFF -> "Tenaga Kependidikan"
            SATPAM -> "Satpam"
            ADMIN -> "Admin"
        }

    /**
     * Hak membuka panel moderasi (verifikasi laporan, keputusan klaim, log).
     *
     * Dipakai di dua tempat: menyembunyikan tombol masuk panel admin, dan
     * menolak aksi bila peran berubah saat layar sudah terbuka. Di Supabase
     * aturan yang sama ditegakkan lagi lewat Row Level Security.
     *
     * Satpam yang memegang alur lost & found, sehingga ia berhak; STAFF
     * (kantin, OB, keuangan) hanya melapor seperti pengguna biasa.
     */
    val canModerate: Boolean
        get() = this == SATPAM || this == ADMIN

    /** Hak mengelola akun: ubah peran, verifikasi, dan blokir pengguna. */
    val canManageUsers: Boolean
        get() = this == ADMIN

    /** Hak menghapus laporan secara permanen (SATPAM hanya boleh mengarsipkan). */
    val canDeleteReports: Boolean
        get() = this == ADMIN

    companion object {
        /** Peran yang bisa dipilih sendiri saat mendaftar (satpam lewat kode admin). */
        val pilihanDaftar: List<UserRole> = listOf(USER, DOSEN, STAFF, SATPAM)

        fun dariNama(nama: String?): UserRole =
            entries.firstOrNull { it.name.equals(nama, ignoreCase = true) } ?: USER
    }
}
