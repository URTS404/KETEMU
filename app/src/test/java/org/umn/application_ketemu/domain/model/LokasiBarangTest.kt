package org.umn.application_ketemu.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Aturan usulan lokasi (db/0042): dropdown resmi, usulan dijaga admin. */
class LokasiBarangTest {

    private val daftar = listOf(
        LokasiBarang("PERPUSTAKAAN", "Perpustakaan"),
        LokasiBarang("GEDUNG_D", "Gedung D", building = "Lobby")
    )

    @Test
    fun labelMemakaiGedungBilaAda() {
        assertEquals("Perpustakaan", daftar[0].label())
        assertEquals("Gedung D · Lobby", daftar[1].label())
    }

    @Test
    fun usulanDitolakBilaNamaSudahAdaAtauTerlaluPendek() {
        assertFalse(bolehUsulkanLokasi("perpustakaan", daftar, emptyList()))
        assertFalse(bolehUsulkanLokasi("Gedung D", daftar, emptyList()))
        assertFalse(bolehUsulkanLokasi("A", daftar, emptyList()))
        assertFalse(bolehUsulkanLokasi("   ", daftar, emptyList()))
    }

    @Test
    fun usulanDitolakBilaSudahAdaYangMenunggu() {
        val menunggu = listOf(
            UsulanLokasi(id = "u1", name = "Gedung F", status = StatusUsulanLokasi.MENUNGGU)
        )
        assertFalse(bolehUsulkanLokasi("gedung f", daftar, menunggu))
        // Nama berbeda tetap boleh.
        assertTrue(bolehUsulkanLokasi("Gedung G", daftar, menunggu))
    }

    @Test
    fun usulanBaruDiterima() {
        assertTrue(bolehUsulkanLokasi("Gedung F", daftar, emptyList()))
        assertTrue(bolehUsulkanLokasi("  Gedung F  ", daftar, emptyList()))
    }
}
