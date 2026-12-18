package org.umn.application_ketemu.domain.model

/** Status pengajuan "barang sudah ketemu" dari pemilik laporan. */
enum class StatusResolusi(val label: String) {
    MENUNGGU("Menunggu verifikasi petugas"),
    DISETUJUI("Disetujui petugas"),
    DITOLAK("Ditolak petugas")
}

/**
 * Pengajuan pemilik laporan HILANG bahwa barangnya sudah ketemu.
 *
 * Penanda selesai tidak boleh sepihak: laporan baru menjadi
 * [ReportStatus.SELESAI_DIKLAIM] setelah petugas (SATPAM/ADMIN) menyetujui
 * pengajuan ini — mereka juga meminta bukti lewat chat. Aturan ditegakkan
 * database (db/0041), bukan hanya UI.
 */
data class ResolusiKetemu(
    val id: String,
    val reportId: String,
    val reportTitle: String,
    val requestedBy: String,
    val requestedName: String,
    val status: StatusResolusi = StatusResolusi.MENUNGGU,
    val note: String? = null,
    val decisionNote: String? = null,
    val createdAt: Long,
    val decidedAt: Long? = null,
    /** Path foto bukti di bucket privat `resolusi-bukti` (db/0060). */
    val proofPhotoPath: String? = null,
    /** URL bertanda tangan sementara untuk menampilkan foto bukti. */
    val proofPhotoUrl: String? = null
) {
    /** Masih menunggu keputusan petugas. */
    val menunggu: Boolean get() = status == StatusResolusi.MENUNGGU
}

/**
 * Apakah pemilik laporan boleh mengajukan "barang sudah ketemu" sekarang?
 *
 * Hanya untuk laporan HILANG milik sendiri, belum diarsipkan/dihapus, belum
 * selesai, dan belum ada pengajuan aktif. Aturan yang sama diperiksa ulang di
 * ViewModel dan database supaya aksi ganda tidak membuat pengajuan beruntun.
 */
fun bolehAjukanResolusi(
    report: Report,
    userId: String,
    resolusiAktif: ResolusiKetemu?
): Boolean = report.type == ItemType.LOST &&
    report.ownerId == userId &&
    !report.isArchived &&
    report.status != ReportStatus.SELESAI_DIKLAIM &&
    resolusiAktif?.menunggu != true

/** Keterangan singkat status pengajuan untuk kartu di layar detail. */
fun ringkasanResolusi(resolusi: ResolusiKetemu): String = when (resolusi.status) {
    StatusResolusi.MENUNGGU ->
        "Pengajuanmu sudah masuk. Petugas akan memeriksa bukti lewat chat sebelum menutup laporan."
    StatusResolusi.DISETUJUI ->
        "Petugas sudah menyetujui. Laporan ditutup sebagai selesai."
    StatusResolusi.DITOLAK ->
        resolusi.decisionNote?.takeIf { it.isNotBlank() }
            ?: "Pengajuan ditolak. Lengkapi bukti lewat chat lalu ajukan lagi."
}
