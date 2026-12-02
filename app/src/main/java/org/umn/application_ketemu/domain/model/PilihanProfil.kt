package org.umn.application_ketemu.domain.model

/**
 * Daftar pilihan identitas kampus yang dipakai formulir pendaftaran.
 *
 * Fakultas mengikuti struktur resmi UMN (4 fakultas). Karena satu fakultas
 * menaungi beberapa program studi, prodi ditulis di belakang fakultas agar
 * petugas pos tetap tahu asal pelapor tanpa kolom tambahan.
 */
object PilihanProfil {

    /** Fakultas resmi Universitas Multimedia Nusantara. */
    val FAKULTAS: List<String> = listOf(
        "Fakultas Teknik & Informatika",
        "Fakultas Bisnis",
        "Fakultas Ilmu Komunikasi",
        "Fakultas Seni & Desain"
    )

    /**
     * Unit kerja untuk peran STAFF (tenaga kependidikan). Dipilih dari
     * pekerjaan yang benar-benar ada di kampus, bukan nama fakultas.
     */
    val PEKERJAAN: List<String> = listOf(
        "Kantin & Kafetaria",
        "Office Boy / Kebersihan",
        "Keuangan & Kasir",
        "Perpustakaan",
        "Administrasi Akademik",
        "Layanan Mahasiswa (Front Office)",
        "IT Support",
        "Teknisi & Pemeliharaan Gedung",
        "Laboratorium",
        "Keamanan & Parkir"
    )

    /** Prodi per fakultas, untuk label identitas seperti "Informatika • FTI". */
    val PRODI: Map<String, List<String>> = mapOf(
        "Fakultas Teknik & Informatika" to listOf(
            "Informatika", "Sistem Informasi", "Teknik Komputer",
            "Teknik Elektro", "Teknik Fisika"
        ),
        "Fakultas Bisnis" to listOf("Manajemen", "Akuntansi", "Perhotelan"),
        "Fakultas Ilmu Komunikasi" to listOf("Komunikasi Strategis", "Jurnalistik"),
        "Fakultas Seni & Desain" to listOf(
            "Desain Komunikasi Visual", "Arsitektur", "Film & Animasi"
        )
    )

    /** Kolom identitas yang wajib diisi untuk sebuah peran. */
    fun labelIdentitas(role: UserRole): String = when (role) {
        UserRole.USER -> "NIM"
        UserRole.DOSEN -> "NIDN / NIP"
        UserRole.STAFF -> "NIP / ID Karyawan"
        UserRole.SATPAM -> "ID Petugas"
        UserRole.ADMIN -> "ID Admin"
    }
}
