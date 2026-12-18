package org.umn.application_ketemu.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

/** Aturan batas pengajuan ulang klaim: 3 kali ditolak per (laporan, pengklaim) — db/0065. */
class ClaimPenolakanTest {

    private fun klaim(
        id: String,
        status: ClaimStatus,
        reportId: String = "rep-1",
        claimantId: String = "user-a",
        createdAt: Long = 1_000L,
        decidedAt: Long? = null
    ) = Claim(
        id = id,
        reportId = reportId,
        reportTitle = "Botol minum",
        claimantId = claimantId,
        claimantName = "Pengguna",
        claimantEmail = "user@student.umn.ac.id",
        answer = "Ciri khusus yang cukup panjang untuk uji",
        status = status,
        createdAt = createdAt,
        decidedAt = decidedAt
    )

    @Test
    fun `menghitung hanya klaim DITOLAK milik pengklaim pada laporan yang sama`() {
        val daftar = listOf(
            klaim("1", ClaimStatus.DITOLAK, decidedAt = 2_000L),
            klaim("2", ClaimStatus.DISETUJUI, decidedAt = 3_000L),
            klaim("3", ClaimStatus.DITOLAK, createdAt = 4_000L, decidedAt = 5_000L),
            klaim("4", ClaimStatus.MENUNGGU),
            klaim("5", ClaimStatus.DITOLAK, claimantId = "user-b", decidedAt = 6_000L),
            klaim("6", ClaimStatus.DITOLAK, reportId = "rep-2", decidedAt = 7_000L)
        )

        assertEquals(2, jumlahKlaimDitolak(daftar, "rep-1", "user-a"))
        assertEquals(1, jumlahKlaimDitolak(daftar, "rep-1", "user-b"))
        assertEquals(1, jumlahKlaimDitolak(daftar, "rep-2", "user-a"))
    }

    @Test
    fun `sisa kesempatan turun dari 3 sampai habis setelah tiga kali ditolak`() {
        val daftar = mutableListOf<Claim>()
        assertEquals(3, sisaKesempatanKlaim(daftar, "rep-1", "user-a"))
        for (i in 1..2) {
            daftar += klaim("d$i", ClaimStatus.DITOLAK, decidedAt = 1_000L + i)
            assertEquals(3 - i, sisaKesempatanKlaim(daftar, "rep-1", "user-a"))
        }
        daftar += klaim("d3", ClaimStatus.DITOLAK, decidedAt = 2_000L)
        assertEquals(0, sisaKesempatanKlaim(daftar, "rep-1", "user-a"))
        // Klaim tambahan (seharusnya tak bisa dibuat server) tidak membuat sisa negatif.
        daftar += klaim("d4", ClaimStatus.DITOLAK, decidedAt = 3_000L)
        assertEquals(0, sisaKesempatanKlaim(daftar, "rep-1", "user-a"))
    }

    @Test
    fun `urutan penolakan mengikuti waktu keputusan`() {
        val a = klaim("a", ClaimStatus.DITOLAK, createdAt = 100, decidedAt = 300)
        val b = klaim("b", ClaimStatus.DITOLAK, createdAt = 100, decidedAt = 100)
        val c = klaim("c", ClaimStatus.DITOLAK, createdAt = 200, decidedAt = 200)
        val daftar = listOf(a, b, c)

        assertEquals(3, urutanPenolakanKlaim(daftar, a))
        assertEquals(1, urutanPenolakanKlaim(daftar, b))
        assertEquals(2, urutanPenolakanKlaim(daftar, c))
        assertEquals(3, BATAS_PENOLAKAN_KLAIM)
    }
}
