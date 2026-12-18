package org.umn.application_ketemu.domain.model

/**
 * Kode satpam 10 karakter (satu-satunya kunci di layar "Kunci & Kode Satpam").
 *
 * Kode dibuat ADMIN dalam kuota 10 slot:
 *  - [aktif] `true` = belum dipakai (tersedia);
 *  - [dipakaiAktif] = sudah dipakai satpam yang masih berperan SATPAM dan
 *    belum dicabut → tidak diganti saat generate ulang;
 *  - [dicabut] = kode milik satpam yang sudah dicabut → slotnya akan terganti
 *    saat generate berikutnya.
 *
 * Status baca per pengguna untuk pengumuman ada di `announcement_reads`
 * (db/0057), bukan di model ini.
 */
data class KodeSatpam(
    val code: String,
    val aktif: Boolean = true,
    val dibuatPada: Long = 0L,
    val digunakanAt: Long? = null,
    val profileId: String? = null,
    val dicabutAt: Long? = null,
    val namaSatpam: String? = null,
    val emailSatpam: String? = null
) {
    /** Masih bisa dipakai mendaftar/masuk sebagai satpam. */
    val tersedia: Boolean get() = aktif && dicabutAt == null

    /** Sudah dipakai satpam aktif (tidak ikut diganti saat generate). */
    val dipakaiAktif: Boolean get() = !aktif && profileId != null && dicabutAt == null

    /** Sudah dicabut admin (slot akan diganti generate berikutnya). */
    val dicabut: Boolean get() = dicabutAt != null

    val labelPemakai: String? get() = namaSatpam ?: emailSatpam
}
