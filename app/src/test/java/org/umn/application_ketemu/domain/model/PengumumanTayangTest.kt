package org.umn.application_ketemu.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val SEKARANG = 1_800_000_000_000L
private const val SEHARI = 24L * 60L * 60L * 1000L

private fun pengumuman(
    id: String,
    target: TargetPengumuman = TargetPengumuman.SEMUA,
    targetNilai: String? = null,
    publishAt: Long = SEKARANG - SEHARI,
    aktif: Boolean = true
) = Pengumuman(
    id = id,
    judul = "Judul $id",
    pesan = "Pesan $id",
    target = target,
    targetNilai = targetNilai,
    publishAt = publishAt,
    aktif = aktif
)

/**
 * Aturan tayang pengumuman menentukan apa yang terlihat pengguna, jadi diuji
 * terpisah dari UI: jadwal, status aktif, dan sasaran peran/fakultas.
 */
class PengumumanTayangTest {

    @Test
    fun yangBelumWaktunyaBelumTampil() {
        val hasil = pengumumanTayang(
            daftar = listOf(
                pengumuman("lama"),
                pengumuman("besok", publishAt = SEKARANG + SEHARI)
            ),
            roleKode = "USER",
            fakultas = "Fakultas Teknik & Informatika",
            sekarang = SEKARANG
        )

        assertEquals(listOf("lama"), hasil.map { it.id })
    }

    @Test
    fun yangDinonaktifkanTidakTampil() {
        val hasil = pengumumanTayang(
            daftar = listOf(pengumuman("mati", aktif = false)),
            roleKode = "USER",
            fakultas = null,
            sekarang = SEKARANG
        )

        assertTrue(hasil.isEmpty())
    }

    @Test
    fun sasaranPeranDanFakultasDihormati() {
        val daftar = listOf(
            pengumuman("semua", publishAt = SEKARANG - 3 * SEHARI),
            pengumuman("satpam", TargetPengumuman.PERAN, "SATPAM", publishAt = SEKARANG - 2 * SEHARI),
            pengumuman("fti", TargetPengumuman.FAKULTAS, "Fakultas Teknik & Informatika", publishAt = SEKARANG - SEHARI)
        )

        val mahasiswa = pengumumanTayang(daftar, "USER", "Fakultas Teknik & Informatika", SEKARANG)
        assertEquals(listOf("fti", "semua"), mahasiswa.map { it.id })

        val satpam = pengumumanTayang(daftar, "SATPAM", null, SEKARANG)
        assertEquals(listOf("satpam", "semua"), satpam.map { it.id })
    }

    @Test
    fun akunTanpaFakultasTidakMenerimaPengumumanFakultas() {
        val daftar = listOf(pengumuman("fti", TargetPengumuman.FAKULTAS, "Fakultas Teknik & Informatika"))

        assertTrue(pengumumanTayang(daftar, "USER", null, SEKARANG).isEmpty())
        assertTrue(pengumumanTayang(daftar, "USER", "  ", SEKARANG).isEmpty())
    }

    @Test
    fun urutTerbaruDanBatasWaktuInklusif() {
        val tepat = pengumuman("tepat", publishAt = SEKARANG)
        val lama = pengumuman("lama", publishAt = SEKARANG - SEHARI)

        val hasil = pengumumanTayang(listOf(lama, tepat), "USER", null, SEKARANG)

        assertEquals(listOf("tepat", "lama"), hasil.map { it.id })
        assertTrue(tepat.sudahTayang(SEKARANG))
        assertFalse(tepat.sudahTayang(SEKARANG - 1))
    }

    @Test
    fun popupMemilihYangBelumPernahTampil() {
        val daftar = listOf(pengumuman("baru"), pengumuman("lama"))

        assertEquals("baru", popupPengumuman(daftar, emptySet())?.id)
        // Setelah "baru" ditandai, pop-up berikutnya adalah yang lebih lama.
        assertEquals("lama", popupPengumuman(daftar, setOf("baru"))?.id)
        // Semua sudah pernah tampil -> tidak ada pop-up (tidak mengganggu).
        assertEquals(null, popupPengumuman(daftar, setOf("baru", "lama")))
        assertEquals(null, popupPengumuman(emptyList(), emptySet()))
    }
}
