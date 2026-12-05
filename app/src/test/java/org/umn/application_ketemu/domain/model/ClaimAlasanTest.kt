package org.umn.application_ketemu.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Alasan penolakan klaim yang dibaca pemilik barang (db/0043). */
class ClaimAlasanTest {

    @Test
    fun kodeDikenalDiterjemahkan() {
        assertEquals(
            "Bukti / ciri barang belum cukup",
            labelAlasanTolak("BUKTI_KURANG")
        )
        assertEquals(
            "Data pemilik tidak cocok",
            labelAlasanTolak("BUKAN_PEMILIK")
        )
    }

    @Test
    fun kodeKosongAtauTidakDikenalTidakKehilanganInformasi() {
        assertNull(labelAlasanTolak(null))
        assertNull(labelAlasanTolak("   "))
        // Catatan lama / kode baru tetap tampil apa adanya.
        assertEquals("KODE_LAMA", labelAlasanTolak("KODE_LAMA"))
    }
}
