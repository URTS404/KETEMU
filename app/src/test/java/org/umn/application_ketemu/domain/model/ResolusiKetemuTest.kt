package org.umn.application_ketemu.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Aturan pengajuan "barang sudah ketemu": penanda selesai tidak boleh sepihak.
 * Aturan yang sama ditegakkan lagi di database (db/0041).
 */
class ResolusiKetemuTest {

    private fun laporan(
        type: ItemType = ItemType.LOST,
        status: ReportStatus = ReportStatus.DILAPORKAN,
        ownerId: String = "mahasiswa-1",
        archived: Boolean = false
    ) = Report(
        id = "laporan-1",
        ownerId = ownerId,
        ownerName = "Indra",
        type = type,
        title = "Dompet hilang",
        description = "Dompet cokelat",
        category = "AKSESORIS",
        lastSeenLocation = "Perpustakaan",
        status = status,
        createdAt = 1_000L,
        isArchived = archived
    )

    private fun resolusi(status: StatusResolusi = StatusResolusi.MENUNGGU) = ResolusiKetemu(
        id = "resolusi-1",
        reportId = "laporan-1",
        reportTitle = "Dompet hilang",
        requestedBy = "mahasiswa-1",
        requestedName = "Indra",
        status = status,
        createdAt = 2_000L
    )

    @Test
    fun pemilikLaporanHilangTerbukaBolehMengajukan() {
        assertTrue(bolehAjukanResolusi(laporan(), "mahasiswa-1", null))
    }

    @Test
    fun laporanTemuanTidakBisaDiajukanSebagaiKetemu() {
        // Barang temuan ditutup lewat serah terima klaim, bukan pengajuan ini.
        assertFalse(bolehAjukanResolusi(laporan(type = ItemType.FOUND), "mahasiswa-1", null))
    }

    @Test
    fun bukanPemilikTidakBolehMengajukan() {
        assertFalse(bolehAjukanResolusi(laporan(), "orang-lain", null))
    }

    @Test
    fun laporanSelesaiAtauDiarsipkanTidakBisaDiajukan() {
        assertFalse(
            bolehAjukanResolusi(
                laporan(status = ReportStatus.SELESAI_DIKLAIM),
                "mahasiswa-1",
                null
            )
        )
        assertFalse(bolehAjukanResolusi(laporan(archived = true), "mahasiswa-1", null))
    }

    @Test
    fun pengajuanMenungguMencegahPengajuanBeruntun() {
        assertFalse(
            bolehAjukanResolusi(laporan(), "mahasiswa-1", resolusi(StatusResolusi.MENUNGGU))
        )
        // Setelah ditolak, pemilik boleh mengajukan lagi dengan bukti baru.
        assertTrue(
            bolehAjukanResolusi(laporan(), "mahasiswa-1", resolusi(StatusResolusi.DITOLAK))
        )
    }

    @Test
    fun alasanPenolakanTerlihatPemilik() {
        val ditolak = resolusi(StatusResolusi.DITOLAK).copy(decisionNote = "Bukti foto kurang jelas.")
        assertEquals("Bukti foto kurang jelas.", ringkasanResolusi(ditolak))

        val tanpaAlasan = resolusi(StatusResolusi.DITOLAK).copy(decisionNote = "  ")
        assertTrue(ringkasanResolusi(tanpaAlasan).contains("Lengkapi bukti"))
    }
}
