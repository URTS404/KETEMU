package org.umn.application_ketemu.domain.model

/**
 * Kode pendaftaran satpam (10 karakter, sekali pakai).
 *
 * Dibuat ADMIN dari panel; satpam memakai kode ini sebagai kredensial masuk
 * pertama kali (email akun diturunkan dari kode). Berbeda dari [StaffKey] yang
 * menaikkan peran menjadi STAFF.
 */
data class KodeSatpam(
    val code: String,
    val nama: String? = null,
    val unit: String? = null,
    val aktif: Boolean = true,
    val digunakanAt: Long? = null,
    val profileId: String? = null
)
