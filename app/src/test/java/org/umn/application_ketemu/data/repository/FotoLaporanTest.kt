package org.umn.application_ketemu.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.application_ketemu.domain.model.ItemType
import org.umn.application_ketemu.domain.model.Report
import org.umn.application_ketemu.domain.model.ReportCategory
import org.umn.application_ketemu.domain.model.ReportStatus
import org.umn.application_ketemu.domain.model.SyncStatus

/**
 * Aturan foto yang boleh dikirim ke server.
 *
 * Bug yang dijaga di sini: laporan yang dibuat saat offline menyimpan
 * `file:///data/user/0/<paket>/cache/photos/...`. Nilai itu dulu ikut terkirim
 * ke Supabase, sehingga semua pengguna lain melihat "Foto belum tersedia".
 */
class FotoLaporanTest {

    @Test
    fun `url https dipakai apa adanya`() {
        val url = "https://contoh.supabase.co/storage/v1/object/public/foto-laporan/a/b.webp"
        assertEquals(url, FotoLaporan.urlSiapKirim(url))
        assertFalse(FotoLaporan.perluUnggah(url))
    }

    @Test
    fun `url http biasa juga diterima`() {
        assertEquals("http://localhost/foto.webp", FotoLaporan.urlSiapKirim("http://localhost/foto.webp"))
    }

    @Test
    fun `skema huruf besar tetap diterima`() {
        assertEquals("HTTPS://contoh/x.webp", FotoLaporan.urlSiapKirim("HTTPS://contoh/x.webp"))
    }

    @Test
    fun `spasi di ujung dibuang`() {
        assertEquals("https://contoh/x.webp", FotoLaporan.urlSiapKirim("  https://contoh/x.webp  "))
    }

    @Test
    fun `berkas lokal tidak boleh dikirim ke server`() {
        val lokal = "file:///data/user/0/org.umn.application_ketemu/cache/photos/ketemu_1.jpg"
        assertNull(FotoLaporan.urlSiapKirim(lokal))
        assertTrue(FotoLaporan.perluUnggah(lokal))
    }

    @Test
    fun `uri content dari pemilih foto tidak boleh dikirim`() {
        val content = "content://media/picker/0/com.android.providers.media.photopicker/media/123"
        assertNull(FotoLaporan.urlSiapKirim(content))
        assertTrue(FotoLaporan.perluUnggah(content))
    }

    @Test
    fun `null dan kosong bukan foto yang perlu diunggah`() {
        assertNull(FotoLaporan.urlSiapKirim(null))
        assertNull(FotoLaporan.urlSiapKirim(""))
        assertNull(FotoLaporan.urlSiapKirim("   "))
        assertFalse(FotoLaporan.perluUnggah(null))
        assertFalse(FotoLaporan.perluUnggah(""))
        assertFalse(FotoLaporan.perluUnggah("   "))
    }

    @Test
    fun `payload laporan tidak membawa uri lokal`() {
        val laporan = laporanContoh(
            photoUri = "file:///data/user/0/org.umn.application_ketemu/cache/photos/ketemu_9.jpg"
        )
        assertNull(LaporanPayload.dari(laporan).photoUrl)
    }

    @Test
    fun `payload laporan membawa url storage`() {
        val url = "https://contoh.supabase.co/storage/v1/object/public/foto-laporan/u/1.webp"
        val laporan = laporanContoh(photoUri = url)
        assertEquals(url, LaporanPayload.dari(laporan).photoUrl)
    }

    @Test
    fun `payload laporan tanpa foto bernilai null`() {
        assertNull(LaporanPayload.dari(laporanContoh(photoUri = null)).photoUrl)
    }

    private fun laporanContoh(photoUri: String?) = Report(
        id = "laporan-uji",
        ownerId = "pengguna-uji",
        ownerName = "Siti Uji",
        type = ItemType.LOST,
        title = "Dompet",
        description = "Dompet kulit coklat",
        category = ReportCategory.AKSESORIS,
        photoUri = photoUri,
        lastSeenLocation = "Kantin Gedung B",
        status = ReportStatus.DILAPORKAN,
        syncStatus = SyncStatus.PENDING,
        createdAt = 1_700_000_000_000L
    )
}
