package org.umn.application_ketemu.core.notification

import org.junit.Assert.assertEquals
import org.junit.Test

/** Teks notifikasi chat: satu kartu per percakapan yang menghitung pesan baru. */
class ChatNotificationWordingTest {

    @Test
    fun `satu pesan memakai judul pesan baru dari pengirim`() {
        assertEquals("Pesan baru dari Mahasiswa 2", ChatNotificationWording.judul(1, "Mahasiswa 2"))
    }

    @Test
    fun `tiga pesan memakai judul jumlah pesan baru`() {
        assertEquals("3 pesan baru dari Mahasiswa 2", ChatNotificationWording.judul(3, "Mahasiswa 2"))
    }

    @Test
    fun `nama pengirim kosong memakai sebutan umum`() {
        assertEquals("Pesan baru dari Pengguna", ChatNotificationWording.judul(1, "  "))
    }

    @Test
    fun `isi besar menampilkan pesan terakhir dan sisa pesan lama`() {
        val teks = ChatNotificationWording.isiBesar(
            listOf("halo", "barangnya masih ada?", "oke makasih"),
            3
        )
        assertEquals("halo\nbarangnya masih ada?\noke makasih", teks)

        val lebih = ChatNotificationWording.isiBesar(listOf("a", "b"), 5)
        assertEquals("…dan 3 pesan sebelumnya\na\nb", lebih)
    }

    @Test
    fun `pesan gambar kosong diganti penanda gambar`() {
        val teks = ChatNotificationWording.isiBesar(listOf("", "teks"), 2)
        assertEquals("[gambar]\nteks", teks)
    }
}
