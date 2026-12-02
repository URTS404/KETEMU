package org.umn.application_ketemu.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Aturan kekuatan kata sandi: tiga segmen + syarat minimum saat mendaftar. */
class AturanSandiTest {

    @Test
    fun sandiKosongTidakMenyalakanSegmen() {
        assertEquals(0, AturanSandi.segmen(""))
        assertEquals(AturanSandi.Kekuatan.KOSONG, AturanSandi.kekuatan(""))
        assertFalse(AturanSandi.memadai(""))
    }

    @Test
    fun sandiPendekDianggapLemah() {
        // 6 karakter: di bawah batas minimum 8, jadi tetap tidak memadai.
        assertEquals(0, AturanSandi.segmen("abc123"))
        assertEquals(AturanSandi.Kekuatan.LEMAH, AturanSandi.kekuatan("abc123"))
        assertFalse(AturanSandi.memadai("abc123"))
    }

    @Test
    fun sandiDelapanKarakterHurufDanAngkaDianggapSedang() {
        val sandi = "rahasia1"
        assertEquals(2, AturanSandi.segmen(sandi))
        assertEquals(AturanSandi.Kekuatan.SEDANG, AturanSandi.kekuatan(sandi))
        assertTrue(AturanSandi.memadai(sandi))
    }

    @Test
    fun sandiPanjangDenganHurufBesarDanSimbolDianggapKuat() {
        val sandi = "Ketemu#2026"
        assertEquals(3, AturanSandi.segmen(sandi))
        assertEquals(AturanSandi.Kekuatan.KUAT, AturanSandi.kekuatan(sandi))
        assertTrue(AturanSandi.memadai(sandi))
    }

    @Test
    fun sandiTanpaAngkaDitolakWalauPanjang() {
        val sandi = "rahasiakampus"
        assertFalse(AturanSandi.memadai(sandi))
        assertEquals("Tambahkan angka", AturanSandi.alasan(sandi))
    }

    @Test
    fun sandiTanpaHurufDitolakWalauPanjang() {
        val sandi = "1234567890"
        assertFalse(AturanSandi.memadai(sandi))
        assertEquals("Tambahkan huruf", AturanSandi.alasan(sandi))
    }

    @Test
    fun sandiMemadaiTidakPunyaAlasanPenolakan() {
        assertNull(AturanSandi.alasan("rahasia123"))
    }

    @Test
    fun pesanPanjangMinimumMenyebutAngkaDelapan() {
        assertEquals("Minimal 8 karakter", AturanSandi.alasan("abc1"))
    }
}
