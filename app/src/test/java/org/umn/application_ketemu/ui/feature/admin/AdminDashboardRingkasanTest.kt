package org.umn.application_ketemu.ui.feature.admin

import org.junit.Assert.assertEquals
import org.junit.Test
import org.umn.application_ketemu.domain.model.ItemType
import org.umn.application_ketemu.domain.model.Report
import org.umn.application_ketemu.domain.model.ReportCategory
import org.umn.application_ketemu.domain.model.ReportStatus

private const val HARI = 24L * 60L * 60L * 1000L
private val SEKARANG = 1_800_000_000_000L

private fun laporan(
    id: String,
    status: ReportStatus,
    umurHari: Long,
    type: ItemType = ItemType.FOUND
) = Report(
    id = id,
    ownerId = "u-$id",
    ownerName = "Penguji",
    type = type,
    title = "Barang $id",
    description = "-",
    category = ReportCategory.LAINNYA,
    lastSeenLocation = "Kampus",
    status = status,
    createdAt = SEKARANG - umurHari * HARI,
    updatedAt = SEKARANG - umurHari * HARI
)

/**
 * Angka pada dasbor panel dipakai untuk keputusan kerja (barang mana yang
 * harus ditindak), jadi perhitungannya diuji terpisah dari UI.
 */
class AdminDashboardRingkasanTest {

    @Test
    fun menghitungJumlahPerStatus() {
        val hasil = hitungRingkasan(
            laporanAktif = listOf(
                laporan("1", ReportStatus.DILAPORKAN, 1),
                laporan("2", ReportStatus.DISERAHKAN_KE_POS, 2),
                laporan("3", ReportStatus.SIAP_DIAMBIL, 1),
                laporan("4", ReportStatus.SELESAI_DIKLAIM, 3)
            ),
            laporanArsip = listOf(laporan("5", ReportStatus.DILAPORKAN, 9)),
            jumlahAntrean = 2,
            jumlahKlaim = 1,
            audit = emptyList(),
            sekarang = SEKARANG
        )

        assertEquals(5, hasil.totalReports)
        assertEquals(1, hasil.archivedCount)
        assertEquals(1, hasil.readyForPickup)
        assertEquals(1, hasil.inPos)
        assertEquals(2, hasil.pendingModeration)
        assertEquals(1, hasil.pendingClaims)
        assertEquals(2, hasil.statusCounts[ReportStatus.DILAPORKAN])
    }

    @Test
    fun tingkatPengembalianMemakaiLaporanHilangYangTuntas() {
        val hasil = hitungRingkasan(
            laporanAktif = listOf(
                laporan("1", ReportStatus.SELESAI_DIKLAIM, 1, ItemType.LOST),
                laporan("2", ReportStatus.SIAP_DIAMBIL, 1, ItemType.LOST),
                laporan("3", ReportStatus.DILAPORKAN, 1, ItemType.LOST),
                laporan("4", ReportStatus.DISERAHKAN_KE_POS, 1, ItemType.LOST)
            ),
            laporanArsip = emptyList(),
            jumlahAntrean = 0,
            jumlahKlaim = 0,
            audit = emptyList(),
            sekarang = SEKARANG
        )

        // 1 dari 4 laporan hilang sudah tuntas (barang kembali ke pemilik).
        assertEquals(25, hasil.returnRate)
        // Laporan temuan tidak ikut penyebut: tingkat ini khusus sisi pemilik.
        val hanyaTemuan = hitungRingkasan(
            laporanAktif = listOf(laporan("5", ReportStatus.SELESAI_DIKLAIM, 1)),
            laporanArsip = emptyList(),
            jumlahAntrean = 0,
            jumlahKlaim = 0,
            audit = emptyList(),
            sekarang = SEKARANG
        )
        assertEquals(0, hanyaTemuan.returnRate)
    }

    @Test
    fun tingkatPengembalianNolSaatBelumAdaLaporan() {
        val hasil = hitungRingkasan(
            laporanAktif = emptyList(),
            laporanArsip = emptyList(),
            jumlahAntrean = 0,
            jumlahKlaim = 0,
            audit = emptyList(),
            sekarang = SEKARANG
        )

        assertEquals(0, hasil.returnRate)
        assertEquals(0, hasil.totalReports)
    }

    @Test
    fun hanyaBarangDiPosYangBolehDianggapMengendap() {
        val hasil = hitungRingkasan(
            laporanAktif = listOf(
                // 20 hari di pos -> mengendap
                laporan("1", ReportStatus.DISERAHKAN_KE_POS, 20),
                // 3 hari di pos -> belum
                laporan("2", ReportStatus.DISERAHKAN_KE_POS, 3),
                // sudah siap diambil walau lama -> bukan mengendap
                laporan("3", ReportStatus.SIAP_DIAMBIL, 30)
            ),
            laporanArsip = emptyList(),
            jumlahAntrean = 0,
            jumlahKlaim = 0,
            audit = emptyList(),
            sekarang = SEKARANG
        )

        assertEquals(1, hasil.staleCount)
    }

    @Test
    fun auditDibatasiTigaEntriTerbaru() {
        val audit = List(7) {
            org.umn.application_ketemu.domain.model.AuditLogEntry(
                id = "log-$it",
                actorId = "admin-1",
                actorName = "Admin",
                action = org.umn.application_ketemu.domain.model.AuditAction.VERIFIKASI_LAPORAN,
                targetType = "REPORT",
                targetId = "r-$it",
                note = "Barang $it",
                createdAt = SEKARANG - it * HARI
            )
        }

        val hasil = hitungRingkasan(
            laporanAktif = emptyList(),
            laporanArsip = emptyList(),
            jumlahAntrean = 0,
            jumlahKlaim = 0,
            audit = audit,
            sekarang = SEKARANG
        )

        assertEquals(3, hasil.recentAudit.size)
        assertEquals("log-0", hasil.recentAudit.first().id)
    }
}
