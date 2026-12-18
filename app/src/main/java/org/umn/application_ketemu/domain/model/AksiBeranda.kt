package org.umn.application_ketemu.domain.model

/**
 * Aksi utama pada kartu laporan di Beranda — menentukan label tombol kartu
 * berdasarkan keadaan NYATA dilihat dari sisi pengguna aktif (bukan sekadar
 * jenis laporan). Dipakai juga oleh layar lain agar tidak ada lagi tombol
 * "Ini Barang Saya" pada laporan milik sendiri, laporan yang sudah diklaim,
 * atau untuk akun petugas (SATPAM/ADMIN) yang tidak mengklaim barang.
 */
enum class AksiBeranda {
    /** Laporan milik sendiri yang tidak menunggu aksi apa pun. */
    LIHAT_LAPORAN_SAYA,

    /** Laporan TEMUAN di pos & belum ada klaim saya -> boleh mengajukan klaim. */
    KLAIM_BARANG,

    /** Klaim saya (pada laporan ini atau tertaut ke laporan hilang saya) sedang ditinjau. */
    KLAIM_DITINJAU,

    /** Klaim saya disetujui -> tunjukkan kode pengambilan di pos. */
    AMBIL_BARANG,

    /** Klaim saya ditolak -> lihat alasan & detail. */
    KLAIM_DITOLAK,

    /** Laporan TEMUAN sudah siap diambil oleh pengklaim lain. */
    SUDAH_DIKLAIM_ORANG,

    /** Barang sudah dikembalikan ke pemilik (status SELESAI_DIKLAIM). */
    TELAH_DIKEMBALIKAN,

    /** Laporan HILANG milik orang lain -> lihat/pantau. */
    TELUSURI_HILANG,

    /** Petugas, atau keadaan yang tidak butuh aksi klaim (belum diverifikasi). */
    LIHAT_DETAIL
}

/**
 * Status yang ditampilkan pada chip.
 *
 * Laporan HILANG secara database tetap `DILAPORKAN` sampai serah terima
 * dicatat petugas, tetapi bila klaim atas laporan temuan yang tertaut sudah
 * disetujui, dari sisi pemilik barangnya sudah "Siap Diambil".
 */
fun statusTampil(report: Report, klaimTerkaitHilang: Claim? = null): ReportStatus {
    if (report.type == ItemType.LOST &&
        report.status == ReportStatus.DILAPORKAN &&
        klaimTerkaitHilang != null &&
        klaimTerkaitHilang.status == ClaimStatus.DISETUJUI &&
        klaimTerkaitHilang.handedOverAt == null
    ) {
        return ReportStatus.SIAP_DIAMBIL
    }
    return report.status
}

/**
 * Menentukan aksi tombol kartu Beranda.
 *
 * @param klaimSaya klaim milik pengguna aktif atas laporan TEMUAN ini (bila ada)
 * @param klaimTerkaitHilang klaim milik pengguna aktif yang menautkan laporan
 *   HILANG ini sebagai bukti kepemilikan (bila ada)
 */
fun aksiBeranda(
    report: Report,
    pengguna: UserProfile,
    klaimSaya: Claim? = null,
    klaimTerkaitHilang: Claim? = null
): AksiBeranda {
    if (report.status == ReportStatus.SELESAI_DIKLAIM) return AksiBeranda.TELAH_DIKEMBALIKAN
    // Petugas mengelola laporan, tidak pernah mengklaim barang milik orang lain.
    if (pengguna.role.canModerate) return AksiBeranda.LIHAT_DETAIL

    val milikSendiri = report.ownerId == pengguna.id
    return when (report.type) {
        ItemType.FOUND -> when {
            milikSendiri -> AksiBeranda.LIHAT_LAPORAN_SAYA
            klaimSaya == null -> when (report.status) {
                ReportStatus.DISERAHKAN_KE_POS -> AksiBeranda.KLAIM_BARANG
                ReportStatus.SIAP_DIAMBIL -> AksiBeranda.SUDAH_DIKLAIM_ORANG
                else -> AksiBeranda.LIHAT_DETAIL
            }
            klaimSaya.handedOverAt != null -> AksiBeranda.TELAH_DIKEMBALIKAN
            klaimSaya.status == ClaimStatus.MENUNGGU -> AksiBeranda.KLAIM_DITINJAU
            klaimSaya.status == ClaimStatus.DISETUJUI -> AksiBeranda.AMBIL_BARANG
            klaimSaya.status == ClaimStatus.DITOLAK -> AksiBeranda.KLAIM_DITOLAK
            else -> AksiBeranda.LIHAT_DETAIL
        }

        ItemType.LOST -> if (milikSendiri) {
            when {
                klaimTerkaitHilang == null -> AksiBeranda.LIHAT_LAPORAN_SAYA
                klaimTerkaitHilang.handedOverAt != null -> AksiBeranda.LIHAT_LAPORAN_SAYA
                klaimTerkaitHilang.status == ClaimStatus.MENUNGGU -> AksiBeranda.KLAIM_DITINJAU
                klaimTerkaitHilang.status == ClaimStatus.DISETUJUI -> AksiBeranda.AMBIL_BARANG
                else -> AksiBeranda.LIHAT_LAPORAN_SAYA
            }
        } else {
            AksiBeranda.TELUSURI_HILANG
        }
    }
}
