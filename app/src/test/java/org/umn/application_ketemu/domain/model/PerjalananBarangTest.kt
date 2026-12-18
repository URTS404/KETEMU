package org.umn.application_ketemu.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Uji logika timeline "Perjalanan Barang" yang dipisah per jenis laporan (db/0052). */
class PerjalananBarangTest {

    private fun laporan(
        type: ItemType,
        status: ReportStatus,
        pos: String? = null
    ) = Report(
        id = "rpt-1",
        ownerId = "u-1",
        ownerName = "Pemilik",
        type = type,
        title = "Tumbler Hitam",
        description = "ciri",
        category = "AKSESORIS",
        lastSeenLocation = "Gedung A",
        pos = pos?.let { PosLocation(id = "p-$it", name = it, building = "Lt. 1") },
        status = status,
        createdAt = 1_000L,
        updatedAt = 5_000L
    )

    @Test
    fun `laporan hilang tidak pernah menampilkan tahap pos atau siap diambil`() {
        val tahap = perjalananBarang(laporan(ItemType.LOST, ReportStatus.DILAPORKAN))

        assertEquals(listOf("dilaporkan", "dicari", "selesai"), tahap.map { it.kode })
        assertFalse(tahap.any { it.judul.contains("pos", ignoreCase = true) })
        assertFalse(tahap.any { it.judul.contains("Siap diambil", ignoreCase = true) })
        assertEquals(KeadaanTahap.SEKARANG, tahap[1].keadaan)
        assertEquals(KeadaanTahap.AKAN_DATANG, tahap[2].keadaan)
    }

    @Test
    fun `laporan hilang yang selesai memakai waktu riwayat`() {
        val tahap = perjalananBarang(
            report = laporan(ItemType.LOST, ReportStatus.SELESAI_DIKLAIM),
            riwayat = listOf(
                RiwayatStatus(ReportStatus.DILAPORKAN, 1_000L),
                RiwayatStatus(ReportStatus.SELESAI_DIKLAIM, 9_000L)
            )
        )

        assertEquals(KeadaanTahap.SELESAI, tahap.last().keadaan)
        assertEquals(9_000L, tahap.last().waktu)
        assertEquals(KeadaanTahap.SELESAI, tahap[1].keadaan)
    }

    @Test
    fun `laporan hilang yang menunggu verifikasi petugas jujur menyebut statusnya`() {
        val resolusi = ResolusiKetemu(
            id = "res-1",
            reportId = "rpt-1",
            reportTitle = "Tumbler Hitam",
            requestedBy = "u-1",
            requestedName = "Pemilik",
            status = StatusResolusi.MENUNGGU,
            createdAt = 3_000L
        )
        val tahap = perjalananBarang(
            report = laporan(ItemType.LOST, ReportStatus.DILAPORKAN),
            resolusiSaya = resolusi
        )

        assertEquals("verifikasi-ketemu", tahap[1].kode)
        assertEquals(KeadaanTahap.SEKARANG, tahap[1].keadaan)
        assertEquals(3_000L, tahap[1].waktu)
    }

    @Test
    fun `laporan temuan belum diverifikasi menandai tahap verifikasi sebagai sekarang`() {
        val tahap = perjalananBarang(laporan(ItemType.FOUND, ReportStatus.DILAPORKAN, pos = "Pos Basement"))

        assertEquals(listOf("dilaporkan", "diverifikasi", "siap-diambil", "selesai"), tahap.map { it.kode })
        assertEquals(KeadaanTahap.SEKARANG, tahap[1].keadaan)
        assertEquals(KeadaanTahap.AKAN_DATANG, tahap[2].keadaan)
    }

    @Test
    fun `laporan temuan di pos dengan klaim menunggu menampilkan klaim sedang ditinjau`() {
        val klaim = Claim(
            id = "clm-1",
            reportId = "rpt-1",
            reportTitle = "Tumbler Hitam",
            claimantId = "u-2",
            claimantName = "Pengklaim",
            claimantEmail = "p@student.umn.ac.id",
            answer = "ciri khusus",
            status = ClaimStatus.MENUNGGU,
            createdAt = 4_000L
        )
        val tahap = perjalananBarang(
            report = laporan(ItemType.FOUND, ReportStatus.DISERAHKAN_KE_POS, pos = "Pos Basement"),
            klaimSaya = klaim,
            riwayat = listOf(RiwayatStatus(ReportStatus.DISERAHKAN_KE_POS, 2_500L))
        )

        assertEquals(KeadaanTahap.SELESAI, tahap[1].keadaan)
        assertEquals(2_500L, tahap[1].waktu)
        assertTrue(tahap[1].keterangan!!.contains("Pos Basement"))
        assertEquals("klaim-ditinjau", tahap[2].kode)
        assertEquals(KeadaanTahap.SEKARANG, tahap[2].keadaan)
    }

    @Test
    fun `laporan hilang menampilkan klaim tertaut yang sudah disetujui sebagai siap diambil`() {
        val klaim = Claim(
            id = "clm-1", reportId = "rpt-found", reportTitle = "Tumbler Hitam",
            claimantId = "u-1", claimantName = "Pemilik",
            claimantEmail = "u1@student.umn.ac.id", answer = "ciri khusus",
            status = ClaimStatus.DISETUJUI, createdAt = 2_000L,
            decidedAt = 4_000L, pickupCode = "ABCD2345", lostReportId = "rpt-1"
        )
        val tahap = perjalananBarang(
            report = laporan(ItemType.LOST, ReportStatus.DILAPORKAN),
            klaimTerkaitHilang = klaim
        )

        assertTrue(tahap.any { it.kode == "siap-diambil" && it.keadaan == KeadaanTahap.SEKARANG })
        assertEquals(4_000L, tahap.first { it.kode == "siap-diambil" }.waktu)
        assertFalse(tahap.any { it.judul.contains("pos", ignoreCase = true) })
    }

    @Test
    fun `laporan hilang menampilkan klaim tertaut yang menunggu sebagai sedang ditinjau`() {
        val klaim = Claim(
            id = "clm-1", reportId = "rpt-found", reportTitle = "Tumbler Hitam",
            claimantId = "u-1", claimantName = "Pemilik",
            claimantEmail = "u1@student.umn.ac.id", answer = "ciri khusus",
            status = ClaimStatus.MENUNGGU, createdAt = 2_000L,
            lostReportId = "rpt-1"
        )
        val tahap = perjalananBarang(
            report = laporan(ItemType.LOST, ReportStatus.DILAPORKAN),
            klaimTerkaitHilang = klaim
        )

        assertEquals("klaim-ditinjau", tahap[1].kode)
        assertEquals(KeadaanTahap.SEKARANG, tahap[1].keadaan)
    }

    @Test
    fun `laporan temuan siap diambil memakai waktu persetujuan klaim`() {
        val klaim = Claim(
            id = "clm-1",
            reportId = "rpt-1",
            reportTitle = "Tumbler Hitam",
            claimantId = "u-2",
            claimantName = "Pengklaim",
            claimantEmail = "p@student.umn.ac.id",
            answer = "ciri khusus",
            status = ClaimStatus.DISETUJUI,
            createdAt = 4_000L,
            decidedAt = 6_000L,
            pickupCode = "ABCD2345"
        )
        val tahap = perjalananBarang(
            report = laporan(ItemType.FOUND, ReportStatus.SIAP_DIAMBIL, pos = "Pos Basement"),
            klaimSaya = klaim
        )

        assertEquals("siap-diambil", tahap[2].kode)
        assertEquals(KeadaanTahap.SELESAI, tahap[2].keadaan)
        assertEquals(6_000L, tahap[2].waktu)
        assertNull(tahap[3].waktu)
    }
}
