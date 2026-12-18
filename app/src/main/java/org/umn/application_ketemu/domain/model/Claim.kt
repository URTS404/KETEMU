package org.umn.application_ketemu.domain.model

/**
 * Pengajuan klaim atas sebuah laporan temuan.
 *
 * @param answer jawaban atas pertanyaan verifikasi yang hanya diketahui pemilik
 *   barang (mis. ciri tersembunyi). Disimpan agar petugas dapat menilai.
 * @param pickupCode kode pengambilan 6 karakter, dibuat saat klaim disetujui.
 */
data class Claim(
    val id: String,
    val reportId: String,
    val reportTitle: String,
    val claimantId: String,
    val claimantName: String,
    val claimantEmail: String,
    val answer: String,
    val status: ClaimStatus = ClaimStatus.MENUNGGU,
    val createdAt: Long,
    val decidedAt: Long? = null,
    val decidedBy: String? = null,
    val decisionNote: String? = null,
    /** Kode alasan penolakan (mis. `BUKTI_KURANG`), `null` bila klaim disetujui/menunggu. */
    val rejectCode: String? = null,
    val pickupCode: String? = null,
    /**
     * Status laporan temuan yang diklaim. Dipakai panel petugas untuk memisahkan
     * klaim yang menunggu keputusan dari klaim yang barangnya sudah siap diambil.
     */
    val reportStatus: ReportStatus? = null,
    /** Waktu petugas benar-benar menyerahkan barang (db/0028), `null` bila belum. */
    val handedOverAt: Long? = null,
    /** Laporan HILANG milik pengklaim yang ditautkan sebagai bukti (db/0051). */
    val lostReportId: String? = null,
    /** Path foto bukti kepemilikan di bucket privat `klaim-bukti` (db/0051). */
    val proofPhotoPath: String? = null,
    /** Jenis identitas yang dicocokkan petugas saat serah terima (db/0051). */
    val identityType: String? = null,
    /** Catatan identitas (nama/NIM/email) yang dicatat petugas (db/0051). */
    val identityNote: String? = null,
    /** Path foto bukti serah terima (db/0051). */
    val handoverPhotoPath: String? = null
)

/** Alasan penolakan klaim yang dipilih petugas (db/0043). */
enum class AlasanTolakKlaim(val kode: String, val label: String) {
    BUKTI_KURANG("BUKTI_KURANG", "Bukti / ciri barang belum cukup"),
    BUKAN_PEMILIK("BUKAN_PEMILIK", "Data pemilik tidak cocok"),
    BARANG_BELUM_DI_POS("BARANG_BELUM_DI_POS", "Barang belum diterima pos"),
    DUPLIKAT("DUPLIKAT", "Klaim ganda / sudah pernah diklaim"),
    LAINNYA("LAINNYA", "Alasan lain")
}

/**
 * Label alasan penolakan untuk pemilik barang. Kode tak dikenal tetap
 * ditampilkan apa adanya supaya catatan lama (sebelum 0043) tidak hilang.
 */
fun labelAlasanTolak(kode: String?): String? {
    val bersih = kode?.trim().orEmpty()
    if (bersih.isEmpty()) return null
    return AlasanTolakKlaim.entries.firstOrNull { it.kode == bersih }?.label ?: bersih
}
