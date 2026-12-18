package org.umn.application_ketemu.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

/** Uji logika aksi & status kartu Beranda dari sisi mahasiswa (klaim/role/ownership). */
class AksiBerandaTest {

    private val mahasiswa = UserProfile(
        id = "u-1", fullName = "Mahasiswa 1", email = "m1@student.umn.ac.id",
        nimNidn = "0001", role = UserRole.USER
    )
    private val orangLain = UserProfile(
        id = "u-2", fullName = "Mahasiswa 2", email = "m2@student.umn.ac.id",
        nimNidn = "0002", role = UserRole.USER
    )
    private val satpam = UserProfile(
        id = "u-s", fullName = "Petugas", email = "s@satpam.umn.ac.id",
        nimNidn = "000s", role = UserRole.SATPAM
    )

    private fun laporan(
        type: ItemType,
        status: ReportStatus,
        ownerId: String = "u-2"
    ) = Report(
        id = "rpt-1", ownerId = ownerId, ownerName = "Pemilik", type = type,
        title = "Jaket", description = "ciri", category = "LAINNYA",
        lastSeenLocation = "Gedung C", status = status,
        createdAt = 1_000L, updatedAt = 2_000L
    )

    private fun klaim(
        status: ClaimStatus,
        reportId: String = "rpt-1",
        lostReportId: String? = null,
        handedOverAt: Long? = null,
        pickupCode: String? = null
    ) = Claim(
        id = "clm-1", reportId = reportId, reportTitle = "Jaket",
        claimantId = "u-1", claimantName = "Mahasiswa 1",
        claimantEmail = "m1@student.umn.ac.id", answer = "jawaban",
        status = status, createdAt = 500L, decidedAt = 700L,
        pickupCode = pickupCode, lostReportId = lostReportId,
        handedOverAt = handedOverAt
    )

    @Test
    fun `temuan di pos tanpa klaim menampilkan aksi klaim`() {
        val aksi = aksiBeranda(
            laporan(ItemType.FOUND, ReportStatus.DISERAHKAN_KE_POS),
            mahasiswa
        )
        assertEquals(AksiBeranda.KLAIM_BARANG, aksi)
    }

    @Test
    fun `klaim menunggu ditinjau klaim disetujui ambil barang klaim ditolak lihat detail`() {
        val temuan = laporan(ItemType.FOUND, ReportStatus.DISERAHKAN_KE_POS)
        assertEquals(
            AksiBeranda.KLAIM_DITINJAU,
            aksiBeranda(temuan, mahasiswa, klaimSaya = klaim(ClaimStatus.MENUNGGU))
        )
        assertEquals(
            AksiBeranda.AMBIL_BARANG,
            aksiBeranda(
                temuan, mahasiswa,
                klaimSaya = klaim(ClaimStatus.DISETUJUI, pickupCode = "ABCD2345")
            )
        )
        assertEquals(
            AksiBeranda.KLAIM_DITOLAK,
            aksiBeranda(temuan, mahasiswa, klaimSaya = klaim(ClaimStatus.DITOLAK))
        )
    }

    @Test
    fun `temuan siap diambil milik orang lain tidak menawarkan klaim lagi`() {
        val aksi = aksiBeranda(
            laporan(ItemType.FOUND, ReportStatus.SIAP_DIAMBIL),
            mahasiswa
        )
        assertEquals(AksiBeranda.SUDAH_DIKLAIM_ORANG, aksi)
    }

    @Test
    fun `pemilik laporan dan petugas tidak pernah disuguhi tombol klaim`() {
        assertEquals(
            AksiBeranda.LIHAT_LAPORAN_SAYA,
            aksiBeranda(
                laporan(ItemType.FOUND, ReportStatus.SIAP_DIAMBIL, ownerId = "u-1"),
                mahasiswa
            )
        )
        assertEquals(
            AksiBeranda.LIHAT_DETAIL,
            aksiBeranda(laporan(ItemType.FOUND, ReportStatus.DISERAHKAN_KE_POS), satpam)
        )
    }

    @Test
    fun `laporan hilang milik sendiri mengikuti klaim temuan yang tertaut`() {
        val hilang = laporan(ItemType.LOST, ReportStatus.DILAPORKAN, ownerId = "u-1")

        assertEquals(AksiBeranda.LIHAT_LAPORAN_SAYA, aksiBeranda(hilang, mahasiswa))

        val menunggu = klaim(ClaimStatus.MENUNGGU, lostReportId = "rpt-1")
        assertEquals(
            AksiBeranda.KLAIM_DITINJAU,
            aksiBeranda(hilang, mahasiswa, klaimTerkaitHilang = menunggu)
        )

        val disetujui = klaim(
            ClaimStatus.DISETUJUI,
            lostReportId = "rpt-1",
            pickupCode = "ABCD2345"
        )
        assertEquals(
            AksiBeranda.AMBIL_BARANG,
            aksiBeranda(hilang, mahasiswa, klaimTerkaitHilang = disetujui)
        )
        assertEquals(
            ReportStatus.SIAP_DIAMBIL,
            statusTampil(hilang, disetujui)
        )
        assertEquals(
            ReportStatus.DILAPORKAN,
            statusTampil(hilang, menunggu)
        )
    }

    @Test
    fun `laporan hilang orang lain tetap bisa ditelusuri dan laporan selesai selalu ditutup`() {
        assertEquals(
            AksiBeranda.TELUSURI_HILANG,
            aksiBeranda(laporan(ItemType.LOST, ReportStatus.DILAPORKAN), mahasiswa)
        )
        assertEquals(
            AksiBeranda.TELAH_DIKEMBALIKAN,
            aksiBeranda(laporan(ItemType.LOST, ReportStatus.SELESAI_DIKLAIM), mahasiswa)
        )
    }
}
