package org.umn.application_ketemu.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kode akses satpam: bentuk 10 karakter, normalisasi, dan email turunan. */
class KodeSatpamTest {

    @Test
    fun kodeSepuluhKarakterDariAlfabetDiterima() {
        assertTrue(KodeSatpam.valid("ab3def5hjk"))
    }

    @Test
    fun kodeTerlaluPendekDitolak() {
        assertFalse(KodeSatpam.valid("ab3def5hj"))
    }

    @Test
    fun hurufYangMudahTertukarTidakDipakai() {
        // 0, o, 1, l, i sengaja tidak ada di alfabet kode.
        assertFalse(KodeSatpam.valid("ab0def5hjk"))
        assertFalse(KodeSatpam.valid("ab1def5hjk"))
        assertFalse(KodeSatpam.valid("abldef5hjk"))
    }

    @Test
    fun rapikanMembuangSpasiTandaHubungDanHurufBesar() {
        assertEquals("ab3def5hjk", KodeSatpam.rapikan(" AB3D-EF5H-JK "))
    }

    @Test
    fun emailDiturunkanDariKode() {
        assertEquals("ab3def5hjk@satpam.umn.ac.id", KodeSatpam.emailUntuk("AB3D EF5H JK"))
    }

    @Test
    fun tampilanDikelompokkanPerEmpatKarakter() {
        assertEquals("ab3d-ef5h-jk", KodeSatpam.tampilan("ab3def5hjk"))
    }
}
