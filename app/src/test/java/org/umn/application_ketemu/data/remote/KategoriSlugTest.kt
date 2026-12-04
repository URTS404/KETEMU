package org.umn.application_ketemu.data.remote

import org.junit.Assert.assertEquals
import org.junit.Test
import org.umn.application_ketemu.data.repository.KategoriStore
import org.umn.application_ketemu.domain.model.KategoriBawaan

/**
 * Id kategori dibuat dari nama supaya `reports.category_id` tetap teks biasa
 * (tanpa UUID acak yang sulit dibaca di CSV/statistik). Diuji agar nama admin
 * yang mengandung spasi/tanda baca tidak menghasilkan id kosong atau bentrok.
 */
class KategoriSlugTest {

    @Test
    fun namaBiasaMenjadiHurufBesarDenganGarisBawah() {
        assertEquals("KUNCI_MOBIL", slugKategori("Kunci Mobil", emptyList()))
        assertEquals("TUMBLER", slugKategori("  tumbler ", emptyList()))
    }

    @Test
    fun tandaBacaDibuangDanIdTetapUnik() {
        assertEquals("PAYUNG_BIRU", slugKategori("Payung & Biru!", emptyList()))
        // Nama yang berbeda tanda baca bisa menghasilkan id sama -> diberi akhiran.
        assertEquals("PAYUNG_BIRU_2", slugKategori("payung-biru", listOf("PAYUNG_BIRU")))
        assertEquals(
            "PAYUNG_BIRU_3",
            slugKategori("Payung Biru", listOf("PAYUNG_BIRU", "PAYUNG_BIRU_2"))
        )
    }

    @Test
    fun namaTanpaHurufAtauAngkaTetapPunyaId() {
        assertEquals("KATEGORI", slugKategori("!!!", emptyList()))
    }

    @Test
    fun cacheNamaMemakaiDaftarTerakhir() {
        KategoriStore.kembaliKeBawaan()
        assertEquals("Elektronik", KategoriStore.nama("ELEKTRONIK"))

        KategoriStore.simpan(listOf(org.umn.application_ketemu.domain.model.KategoriBarang("ELEKTRONIK", "Gadget")))
        assertEquals("Gadget", KategoriStore.nama("ELEKTRONIK"))
        // Id yang tidak ada di cache tidak boleh membuat kartu laporan kosong.
        assertEquals("KUNCI_MOBIL", KategoriStore.nama("KUNCI_MOBIL"))

        KategoriStore.kembaliKeBawaan()
        assertEquals(KategoriBawaan.DAFTAR.first { it.id == "ELEKTRONIK" }.nama, KategoriStore.nama("ELEKTRONIK"))
    }
}
