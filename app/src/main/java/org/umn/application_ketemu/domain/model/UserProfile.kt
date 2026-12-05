package org.umn.application_ketemu.domain.model

/**
 * Profil pengguna sesuai PRD: hanya civitas kampus (email kampus + NIM/NIDN).
 */
data class UserProfile(
    val id: String,
    val fullName: String,
    val email: String,
    val nimNidn: String,
    val phone: String = "",
    val role: UserRole = UserRole.USER,
    val isVerified: Boolean = false,
    val photoUri: String? = null,
    /**
     * Akun yang diblokir tidak boleh masuk sama sekali. Nilainya hanya boleh
     * diubah ADMIN, baik di aplikasi maupun lewat RLS di Supabase.
     */
    val isBanned: Boolean = false,

    /** Alasan yang ditulis admin saat memblokir; ditampilkan ke pengguna. */
    val bannedReason: String? = null,
    /**
     * Fakultas (mahasiswa/dosen) atau unit kerja (staf). Dipakai formulir
     * pendaftaran dan baris identitas di Beranda.
     */
    val fakultas: String? = null,

    /** Unit kerja untuk peran STAFF, mis. "Kantin & Kafetaria". */
    val pekerjaan: String? = null,

    /** Pos penjagaan aktif (khusus SATPAM), mengacu ke `master_opsi` POS_SATPAM. */
    val posId: String? = null,

    /** Status shift petugas pos; nilainya disimpan di `profiles.shift_status`. */
    val shiftStatus: StatusShift = StatusShift.AKTIF,

    /**
     * Program studi / unit kerja untuk baris identitas di Beranda ("Nama • Prodi").
     * Opsional karena tabel `profiles` belum menyimpannya; bila kosong, UI
     * menampilkan label peran (Mahasiswa/Satpam/Admin) sebagai gantinya.
     */
    val studyProgram: String? = null
) {
    /** Email harus memakai domain kampus, mis. @umn.ac.id (staf) atau @student.umn.ac.id (mahasiswa). */
    fun isCampusEmail(domain: String): Boolean {
        val emailDomain = email.substringAfterLast('@', "")
        return emailDomain.equals(domain, ignoreCase = true) ||
            emailDomain.endsWith(".$domain", ignoreCase = true)
    }
}

/**
 * Akun lama (dibuat sebelum fakultas diwajibkan) wajib melengkapi fakultas
 * sebelum memakai aplikasi. Staf/satpam/admin tidak diminta — identitas mereka
 * memakai unit kerja/pos, bukan fakultas.
 */
fun butuhLengkapiFakultas(user: UserProfile): Boolean =
    (user.role == UserRole.USER || user.role == UserRole.DOSEN) &&
        user.fakultas.isNullOrBlank()
