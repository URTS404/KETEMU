package org.umn.application_ketemu.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Status kode satpam yang menentukan perilaku layar "Kunci & Kode Satpam":
 * kode terpakai satpam aktif dipertahankan saat generate, kode dicabut
 * dianggap slot kosong yang akan terganti.
 */
class KodeSatpamTest {

    @Test
    fun kodeAktifAdalahTersedia() {
        val kode = KodeSatpam(code = "abcdefghjk", aktif = true)
        assertTrue(kode.tersedia)
        assertFalse(kode.dipakaiAktif)
        assertFalse(kode.dicabut)
    }

    @Test
    fun kodeDipakaiSatpamAktifTidakTerganti() {
        val kode = KodeSatpam(
            code = "abcdefghjk",
            aktif = false,
            profileId = "user-1",
            digunakanAt = 1000L,
            namaSatpam = "Petugas KETEMU",
            emailSatpam = "abcdefghjk@satpam.umn.ac.id"
        )
        assertFalse(kode.tersedia)
        assertTrue(kode.dipakaiAktif)
        assertFalse(kode.dicabut)
        assertEquals("Petugas KETEMU", kode.labelPemakai)
    }

    @Test
    fun kodeDicabutBukanLagiMilikSatpamAktif() {
        val kode = KodeSatpam(
            code = "abcdefghjk",
            aktif = false,
            profileId = "user-1",
            dicabutAt = 2000L
        )
        assertTrue(kode.dicabut)
        assertFalse(kode.dipakaiAktif)
        assertFalse(kode.tersedia)
    }
}
