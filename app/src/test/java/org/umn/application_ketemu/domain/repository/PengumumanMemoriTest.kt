package org.umn.application_ketemu.domain.repository

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.application_ketemu.domain.model.Pengumuman

/**
 * Status "sudah dibaca" pengumuman per pengguna (db/0057): penyimpanan memori
 * harus menandai per-id dan idempoten, seperti RPC `tandai_pengumuman_dibaca`.
 */
class PengumumanMemoriTest {

    @Test
    fun tandaiDibacaMenambahIdTertentuSajaDanIdempoten() = runBlocking {
        val repo = PengumumanMemori()
        repo.kirim(Pengumuman(id = "a", judul = "A", pesan = "Pesan A"))
        repo.kirim(Pengumuman(id = "b", judul = "B", pesan = "Pesan B"))

        assertTrue(repo.daftarSudahDibaca().isEmpty())

        assertEquals(Result.success(Unit), repo.tandaiDibaca("a"))
        assertEquals(setOf("a"), repo.daftarSudahDibaca())

        // Menandai ulang id yang sama tidak mengubah apa pun (idempoten).
        repo.tandaiDibaca("a")
        assertEquals(setOf("a"), repo.daftarSudahDibaca())

        repo.tandaiDibaca("b")
        assertEquals(setOf("a", "b"), repo.daftarSudahDibaca())
    }
}
