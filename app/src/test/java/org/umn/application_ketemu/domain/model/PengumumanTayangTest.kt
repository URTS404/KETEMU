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

    @Test
    fun labelSasaranTidakMemakaiIstilahSivitas() {
        assertEquals("Semua Pengguna", pengumuman("a").labelSasaran())
        assertEquals(
            "Satpam",
            pengumuman("b").copy(target = TargetPengumuman.PERAN, targetNilai = "SATPAM")
                .labelSasaran()
        )
        assertEquals(
            "Fakultas Teknik Informatika",
            pengumuman("c").copy(
                target = TargetPengumuman.FAKULTAS,
                targetNilai = "Teknik Informatika"
            ).labelSasaran()
        )
        // Nilai dropdown sudah mengandung kata "Fakultas" -> tidak digandakan.
        assertEquals(
            "Fakultas Teknik & Informatika",
            pengumuman("c2").copy(
                target = TargetPengumuman.FAKULTAS,
                targetNilai = "Fakultas Teknik & Informatika"
            ).labelSasaran()
        )
        // Kode peran yang belum dikenal tetap tampil apa adanya, bukan kosong.
        assertEquals(
            "MITRA",
            pengumuman("d").copy(target = TargetPengumuman.PERAN, targetNilai = "MITRA")
                .labelSasaran()
        )
    }

    @Test
    fun waktuRelatifMembacaUmurPengumuman() {
        val sekarang = 1_000_000_000_000L
        assertEquals("Baru saja", waktuRelatif(sekarang - 10_000, sekarang))
        assertEquals("5 menit lalu", waktuRelatif(sekarang - 5 * 60_000, sekarang))
        assertEquals("3 jam lalu", waktuRelatif(sekarang - 3 * 3_600_000, sekarang))
        assertEquals("2 hari lalu", waktuRelatif(sekarang - 2 * 86_400_000, sekarang))
        // Waktu tidak diketahui -> kosong, bukan "1 Jan 1970".
        assertEquals("", waktuRelatif(0, sekarang))
    }

    @Test
    fun akhirHariAdalahTengahMalamBerikutnya() {
        val siang = java.time.ZonedDateTime.of(2026, 12, 5, 14, 0, 0, 0, java.time.ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        val akhir = java.time.Instant.ofEpochMilli(akhirHari(siang))
            .atZone(java.time.ZoneId.systemDefault())
        assertEquals(java.time.LocalDate.of(2026, 12, 6), akhir.toLocalDate())
        assertEquals(0, akhir.hour)
        assertEquals(0, akhir.minute)
    }

    @Test
    fun pengumumanKhususPenggunaHanyaTampilUntukAkunSasaran() {
        val khusus = Pengumuman(
            id = "khusus",
            judul = "Akses Petugas KETEMU Dicabut",
            pesan = "Halo, gunakan kode sementara 12345678.",
            target = TargetPengumuman.PENGGUNA,
            targetNilai = "user-a"
        )

        assertEquals(
            listOf("khusus"),
            pengumumanTayang(listOf(khusus), "USER", null, SEKARANG, userId = "user-a").map { it.id }
        )
        assertTrue(
            pengumumanTayang(listOf(khusus), "USER", null, SEKARANG, userId = "user-b").isEmpty()
        )
        assertTrue(pengumumanTayang(listOf(khusus), "ADMIN", null, SEKARANG).isEmpty())
        assertEquals("Khusus kamu", khusus.labelSasaran())
        assertTrue(pilihanSasaran(TargetPengumuman.PENGGUNA).isEmpty())
    }

    @Test
    fun jumlahBelumDilihatUntukBadgeKotakMasuk() {
        val daftar = listOf(pengumuman("a"), pengumuman("b"), pengumuman("c"))

        assertEquals(3, jumlahBelumDilihat(daftar, emptySet()))
        assertEquals(1, jumlahBelumDilihat(daftar, setOf("a", "b")))
        assertEquals(0, jumlahBelumDilihat(daftar, setOf("a", "b", "c")))
        assertEquals(0, jumlahBelumDilihat(emptyList(), setOf("x")))
    }

    @Test
    fun pilihanSasaranMemakaiDaftarResmi() {
        // Peran: nilai yang disimpan harus sama dengan kode UserRole, labelnya
        // ramah dibaca. Tidak ada isian bebas yang bisa salah ketik.
        // Admin TIDAK ada di daftar: pengumuman tidak ditujukan ke pengirimnya.
        val peran = pilihanSasaran(TargetPengumuman.PERAN)
        val peranSah = UserRole.entries.filter { it != UserRole.ADMIN }
        assertEquals(peranSah.size, peran.size)
        assertEquals(peranSah.map { it.name }, peran.map { it.first })
        assertTrue(peran.none { it.first == UserRole.ADMIN.name })
        assertTrue(peran.all { it.second.isNotBlank() })

        // Fakultas: persis daftar resmi yang dipakai saat pendaftaran.
        val fakultas = pilihanSasaran(TargetPengumuman.FAKULTAS)
        assertEquals(PilihanProfil.FAKULTAS, fakultas.map { it.first })
        assertTrue(fakultas.all { it.second == it.first })

        assertTrue(pilihanSasaran(TargetPengumuman.SEMUA).isEmpty())
    }
}
