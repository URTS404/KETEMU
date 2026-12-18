package org.umn.application_ketemu.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Foto publik hanya untuk TEMUAN yang sudah diverifikasi petugas (db/0062);
 * deskripsi selalu dari detail privat (db/0051).
 */
class ReportRowFotoPublikTest {

    private val fotoPublik = "https://contoh.supabase.co/storage/v1/object/public/foto-laporan/a.webp"
    private val fotoPrivat = "https://contoh.supabase.co/storage/v1/object/public/foto-laporan/b.webp"

    private fun row(
        photoUrl: String? = null,
        privateDetails: ReportPrivateRow? = null
    ) = ReportRow(
        id = "0f0e0d0c-0000-4000-8000-000000000001",
        ownerId = "0f0e0d0c-0000-4000-8000-000000000002",
        type = "FOUND",
        title = "Botol minum pink",
        categoryId = "BOTOL_MINUM_PERLENGKAPAN_MAKAN",
        photoUrl = photoUrl,
        privateDetails = privateDetails,
        createdAt = "2026-12-18T08:00:00+07:00"
    )

    @Test
    fun `foto publik temuan terverifikasi tampil untuk pengguna lain`() {
        val report = row(photoUrl = fotoPublik).toDomain()

        assertEquals(fotoPublik, report?.photoUri)
        assertEquals("", report?.description)
    }

    @Test
    fun `laporan hilang atau belum diverifikasi tetap memakai foto privat pemilik`() {
        val report = row(privateDetails = ReportPrivateRow(description = "Ciri rahasia", photoUrl = fotoPrivat)).toDomain()

        assertEquals(fotoPrivat, report?.photoUri)
        assertEquals("Ciri rahasia", report?.description)
    }

    @Test
    fun `pengguna lain tanpa foto publik melihat tanpa foto dan tanpa deskripsi`() {
        val report = row().toDomain()

        assertNull(report?.photoUri)
        assertEquals("", report?.description)
    }

    @Test
    fun `foto publik diutamakan saat keduanya ada`() {
        val report = row(
            photoUrl = fotoPublik,
            privateDetails = ReportPrivateRow(description = "Ciri rahasia", photoUrl = fotoPrivat)
        ).toDomain()

        assertEquals(fotoPublik, report?.photoUri)
        assertEquals("Ciri rahasia", report?.description)
    }
}
