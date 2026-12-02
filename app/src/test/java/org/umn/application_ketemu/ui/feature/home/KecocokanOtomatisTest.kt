package org.umn.application_ketemu.ui.feature.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.umn.application_ketemu.domain.model.ItemType
import org.umn.application_ketemu.domain.model.Report
import org.umn.application_ketemu.domain.model.ReportCategory
import org.umn.application_ketemu.domain.model.ReportStatus

/**
 * Aturan kartu "Auto-Match" di Beranda.
 *
 * Yang diuji adalah fungsi murni [cariKecocokanOtomatis]: pasangan yang
 * ditawarkan harus melibatkan laporan hilang milik pengguna, kategorinya sama,
 * milik orang lain, dan temuannya belum selesai diklaim.
 */
class KecocokanOtomatisTest {

    private fun report(
        id: String,
        type: ItemType,
        ownerId: String = "user-lain",
        category: ReportCategory = ReportCategory.ELEKTRONIK,
        status: ReportStatus = ReportStatus.DISERAHKAN_KE_POS,
        createdAt: Long = 1_000L
    ) = Report(
        id = id,
        ownerId = ownerId,
        ownerName = "Penguji",
        type = type,
        title = "Barang $id",
        description = "",
        category = category,
        lastSeenLocation = "Perpustakaan, Lt. 2",
        status = status,
        createdAt = createdAt
    )

    @Test
    fun `menawarkan temuan berkategori sama milik orang lain`() {
        val laporan = listOf(
            report("hilang", ItemType.LOST, ownerId = "saya", createdAt = 10L),
            report("temuan", ItemType.FOUND, ownerId = "orang-lain", createdAt = 20L)
        )

        val hasil = cariKecocokanOtomatis(laporan, userId = "saya")

        assertEquals("hilang", hasil?.laporanHilang?.id)
        assertEquals("temuan", hasil?.laporanTemuan?.id)
    }

    @Test
    fun `tidak menawarkan temuan milik sendiri`() {
        val laporan = listOf(
            report("hilang", ItemType.LOST, ownerId = "saya"),
            report("temuan-saya", ItemType.FOUND, ownerId = "saya")
        )

        assertNull(cariKecocokanOtomatis(laporan, userId = "saya"))
    }

    @Test
    fun `kategori berbeda tidak dianggap cocok`() {
        val laporan = listOf(
            report(
                "hilang",
                ItemType.LOST,
                ownerId = "saya",
                category = ReportCategory.DOKUMEN
            ),
            report(
                "temuan",
                ItemType.FOUND,
                category = ReportCategory.ELEKTRONIK
            )
        )

        assertNull(cariKecocokanOtomatis(laporan, userId = "saya"))
    }

    @Test
    fun `temuan yang sudah selesai diklaim tidak ditawarkan`() {
        val laporan = listOf(
            report("hilang", ItemType.LOST, ownerId = "saya"),
            report(
                "temuan",
                ItemType.FOUND,
                status = ReportStatus.SELESAI_DIKLAIM
            )
        )

        assertNull(cariKecocokanOtomatis(laporan, userId = "saya"))
    }

    @Test
    fun `temuan yang belum diverifikasi belum tampil publik`() {
        val laporan = listOf(
            report("hilang", ItemType.LOST, ownerId = "saya"),
            report("temuan", ItemType.FOUND, status = ReportStatus.DILAPORKAN)
        )

        assertNull(cariKecocokanOtomatis(laporan, userId = "saya"))
    }

    @Test
    fun `laporan hilang terbaru dan temuan terbaru yang dipilih`() {
        val laporan = listOf(
            report("hilang-lama", ItemType.LOST, ownerId = "saya", createdAt = 10L),
            report("hilang-baru", ItemType.LOST, ownerId = "saya", createdAt = 30L),
            report("temuan-lama", ItemType.FOUND, createdAt = 15L),
            report("temuan-baru", ItemType.FOUND, createdAt = 40L)
        )

        val hasil = cariKecocokanOtomatis(laporan, userId = "saya")

        assertEquals("hilang-baru", hasil?.laporanHilang?.id)
        assertEquals("temuan-baru", hasil?.laporanTemuan?.id)
    }

    @Test
    fun `tanpa laporan hilang milik sendiri tidak ada tawaran`() {
        val laporan = listOf(
            report("hilang-orang-lain", ItemType.LOST, ownerId = "orang-lain"),
            report("temuan", ItemType.FOUND)
        )

        assertNull(cariKecocokanOtomatis(laporan, userId = "saya"))
    }

    @Test
    fun `nama gedung diambil dari lokasi sebelum koma`() {
        assertEquals("Gedung B", namaGedung("Gedung B, ruang B-301"))
        assertEquals("Perpustakaan", namaGedung("  Perpustakaan,Lt. 4  "))
        assertEquals("", namaGedung("   "))
    }
}
