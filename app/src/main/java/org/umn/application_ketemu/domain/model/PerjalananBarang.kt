package org.umn.application_ketemu.domain.model

/**
 * Satu kejadian perubahan status laporan (tabel `report_status_history`, db/0052).
 * Menyimpan waktu asli perubahan agar timeline tidak menebak dari updated_at.
 */
data class RiwayatStatus(
    val status: ReportStatus,
    val changedAt: Long,
    val note: String? = null
)

/** Keadaan satu tahap pada timeline "Perjalanan Barang". */
enum class KeadaanTahap { SELESAI, SEKARANG, AKAN_DATANG }

/**
 * Satu tahap perjalanan barang yang siap ditampilkan.
 *
 * @param judul      nama tahap (mis. "Diverifikasi petugas")
 * @param keterangan penjelasan singkat yang relevan dengan jenis laporan
 * @param waktu      epoch millis kejadian nyata; null bila tahap belum terjadi
 * @param keadaan    sudah lewat / sedang berjalan / belum terjadi
 */
data class TahapPerjalanan(
    val kode: String,
    val judul: String,
    val keterangan: String? = null,
    val waktu: Long? = null,
    val keadaan: KeadaanTahap
)

/**
 * Menyusun timeline "Perjalanan Barang".
 *
 * Alur **HILANG** dan **TEMUAN** sengaja dipisah karena jalurnya berbeda:
 *  - TEMUAN : Laporan dibuat → Diverifikasi petugas (masuk pos) → Klaim
 *             disetujui (siap diambil) → Selesai (barang diambil pemilik).
 *  - HILANG : Laporan dibuat → Sedang dicari / menunggu verifikasi petugas
 *             (bila pemilik menandai barang sudah ketemu) → Selesai.
 * Laporan HILANG tidak pernah menampilkan tahap "pos" atau "siap diambil"
 * karena jalur itu hanya ada untuk barang fisik di pos penitipan.
 *
 * Fungsi murni (tanpa Android) supaya aturan urutan cukup diuji di unit test
 * dan tidak tersebar di layer UI.
 */
fun perjalananBarang(
    report: Report,
    klaimSaya: Claim? = null,
    resolusiSaya: ResolusiKetemu? = null,
    riwayat: List<RiwayatStatus> = emptyList(),
    klaimTerkaitHilang: Claim? = null
): List<TahapPerjalanan> = when (report.type) {
    ItemType.FOUND -> perjalananTemuan(report, klaimSaya, riwayat)
    ItemType.LOST -> perjalananHilang(report, resolusiSaya, riwayat, klaimTerkaitHilang)
}

private fun waktuStatus(riwayat: List<RiwayatStatus>, status: ReportStatus): Long? =
    riwayat.filter { it.status == status }.maxOfOrNull { it.changedAt }

private fun perjalananTemuan(
    report: Report,
    klaim: Claim?,
    riwayat: List<RiwayatStatus>
): List<TahapPerjalanan> {
    val tahap = mutableListOf<TahapPerjalanan>()

    tahap += TahapPerjalanan(
        kode = "dilaporkan",
        judul = "Laporan dibuat",
        keterangan = "Laporan masuk ke sistem",
        waktu = report.createdAt,
        keadaan = KeadaanTahap.SELESAI
    )

    val sudahDiverifikasi = report.status.step >= ReportStatus.DISERAHKAN_KE_POS.step
    val waktuVerifikasi = waktuStatus(riwayat, ReportStatus.DISERAHKAN_KE_POS)
        ?: report.updatedAt.takeIf { report.status == ReportStatus.DISERAHKAN_KE_POS }
    tahap += TahapPerjalanan(
        kode = "diverifikasi",
        judul = "Diverifikasi petugas",
        keterangan = if (sudahDiverifikasi) {
            "Dititipkan di ${report.pos?.name?.takeIf { it.isNotBlank() } ?: "pos"}"
        } else {
            "Petugas memeriksa & menerima barang di pos"
        },
        waktu = if (sudahDiverifikasi) waktuVerifikasi else null,
        keadaan = if (sudahDiverifikasi) KeadaanTahap.SELESAI else KeadaanTahap.SEKARANG
    )

    val sudahSiapDiambil = report.status == ReportStatus.SIAP_DIAMBIL ||
        report.status == ReportStatus.SELESAI_DIKLAIM
    when {
        sudahSiapDiambil -> {
            tahap += TahapPerjalanan(
                kode = "siap-diambil",
                judul = "Siap diambil",
                keterangan = "Klaim disetujui petugas — pemilik membawa kode pengambilan",
                waktu = waktuStatus(riwayat, ReportStatus.SIAP_DIAMBIL) ?: klaim?.decidedAt,
                keadaan = KeadaanTahap.SELESAI
            )
        }

        klaim != null && klaim.status == ClaimStatus.MENUNGGU -> {
            tahap += TahapPerjalanan(
                kode = "klaim-ditinjau",
                judul = "Klaim sedang ditinjau",
                keterangan = "Pengajuan klaim masuk; menunggu keputusan petugas",
                waktu = klaim.createdAt,
                keadaan = KeadaanTahap.SEKARANG
            )
        }

        else -> {
            tahap += TahapPerjalanan(
                kode = "siap-diambil",
                judul = "Siap diambil",
                keterangan = "Setelah ada klaim pemilik yang disetujui petugas",
                keadaan = KeadaanTahap.AKAN_DATANG
            )
        }
    }

    val selesai = report.status == ReportStatus.SELESAI_DIKLAIM
    tahap += TahapPerjalanan(
        kode = "selesai",
        judul = "Selesai",
        keterangan = if (selesai) "Barang sudah diambil pemilik" else
            "Setelah barang diambil pemilik",
        waktu = if (selesai) {
            waktuStatus(riwayat, ReportStatus.SELESAI_DIKLAIM)
                ?: klaim?.handedOverAt
                ?: report.updatedAt
        } else null,
        keadaan = if (selesai) KeadaanTahap.SELESAI else KeadaanTahap.AKAN_DATANG
    )

    return tahap
}

private fun perjalananHilang(
    report: Report,
    resolusi: ResolusiKetemu?,
    riwayat: List<RiwayatStatus>,
    klaimTerkait: Claim? = null
): List<TahapPerjalanan> {
    val selesai = report.status == ReportStatus.SELESAI_DIKLAIM
    val waktuSelesai = if (selesai) {
        waktuStatus(riwayat, ReportStatus.SELESAI_DIKLAIM)
            ?: klaimTerkait?.handedOverAt
            ?: report.updatedAt
    } else null

    val tahap = mutableListOf<TahapPerjalanan>()

    tahap += TahapPerjalanan(
        kode = "dilaporkan",
        judul = "Laporan dibuat",
        keterangan = "Terlihat oleh pengguna lain & petugas",
        waktu = report.createdAt,
        keadaan = KeadaanTahap.SELESAI
    )

    when {
        selesai -> {
            tahap += TahapPerjalanan(
                kode = "ditemukan",
                judul = "Barang ditemukan & diverifikasi",
                keterangan = "Petugas memverifikasi bukti kepemilikan",
                waktu = waktuSelesai,
                keadaan = KeadaanTahap.SELESAI
            )
        }

        klaimTerkait != null && klaimTerkait.handedOverAt == null &&
            klaimTerkait.status == ClaimStatus.DISETUJUI -> {
            tahap += TahapPerjalanan(
                kode = "siap-diambil",
                judul = "Siap diambil",
                keterangan = "Klaim disetujui petugas — tunjukkan kode pengambilan di pos",
                waktu = klaimTerkait.decidedAt,
                keadaan = KeadaanTahap.SEKARANG
            )
        }

        klaimTerkait != null && klaimTerkait.handedOverAt == null &&
            klaimTerkait.status == ClaimStatus.MENUNGGU -> {
            tahap += TahapPerjalanan(
                kode = "klaim-ditinjau",
                judul = "Klaim sedang ditinjau",
                keterangan = "Pengajuan klaim atas barang temuan tertaut sedang diperiksa petugas",
                waktu = klaimTerkait.createdAt,
                keadaan = KeadaanTahap.SEKARANG
            )
        }

        resolusi?.status == StatusResolusi.MENUNGGU -> {
            tahap += TahapPerjalanan(
                kode = "verifikasi-ketemu",
                judul = "Menunggu verifikasi petugas",
                keterangan = "Kamu sudah menandai barang ketemu; petugas memeriksa bukti",
                waktu = resolusi.createdAt,
                keadaan = KeadaanTahap.SEKARANG
            )
        }

        else -> {
            tahap += TahapPerjalanan(
                kode = "dicari",
                judul = "Sedang dicari",
                keterangan = "Laporan tampil untuk pengguna & petugas",
                keadaan = KeadaanTahap.SEKARANG
            )
        }
    }

    tahap += TahapPerjalanan(
        kode = "selesai",
        judul = "Selesai",
        keterangan = if (selesai) "Barang sudah kembali ke pemilik" else
            "Setelah barang ditemukan & diverifikasi petugas",
        waktu = waktuSelesai,
        keadaan = if (selesai) KeadaanTahap.SELESAI else KeadaanTahap.AKAN_DATANG
    )

    return tahap
}
