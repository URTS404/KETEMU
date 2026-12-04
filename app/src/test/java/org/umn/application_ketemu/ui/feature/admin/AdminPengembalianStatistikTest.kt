package org.umn.application_ketemu.ui.feature.admin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.application_ketemu.domain.model.Claim
import org.umn.application_ketemu.domain.model.ClaimStatus
import org.umn.application_ketemu.domain.model.ItemType
import org.umn.application_ketemu.domain.model.Report
import org.umn.application_ketemu.domain.model.ReportCategory
import org.umn.application_ketemu.domain.model.ReportStatus
import org.umn.application_ketemu.domain.model.UserProfile

private const val HARI = 24L * 60L * 60L * 1000L
private val SEKARANG = 1_800_000_000_000L

private fun laporan(
    id: String,
    type: ItemType,
    status: ReportStatus = ReportStatus.DILAPORKAN,
    umurHari: Long = 1,
    fakultasPemilik: String? = null,
    kategori: ReportCategory = ReportCategory.AKSESORIS,
    lokasi: String = "Perpustakaan"
) = Report(
    id = id,
    ownerId = "u-$id",
    ownerName = "Pemilik $id",
    type = type,
    title = "Barang $id",
    description = "-",
    category = kategori,
    lastSeenLocation = lokasi,
    status = status,
    createdAt = SEKARANG - umurHari * HARI,
    updatedAt = SEKARANG - umurHari * HARI
)

private fun profil(id: String, fakultas: String?) = UserProfile(
    id = id,
    fullName = "Pemilik $id",
    email = "$id@student.umn.ac.id",
    nimNidn = "133155",
    fakultas = fakultas
)

private fun klaim(
    id: String,
    reportId: String,
    status: ClaimStatus = ClaimStatus.MENUNGGU,
    umurHari: Long = 1,
    diserahkanHariLalu: Long? = null
) = Claim(
    id = id,
    reportId = reportId,
    reportTitle = "Barang $reportId",
    claimantId = "c-$id",
    claimantName = "Pengklaim",
    claimantEmail = "c@student.umn.ac.id",
    answer = "Ciri barang",
    status = status,
    createdAt = SEKARANG - umurHari * HARI,
    handedOverAt = diserahkanHariLalu?.let { SEKARANG - it * HARI }
)

/**
 * Angka halaman statistik dipakai untuk laporan ke kampus, jadi rumusnya diuji
 * terpisah dari UI. Semua masukan waktu berasal dari [SEKARANG] agar hasilnya
 * deterministik.
 */
class AdminPengembalianStatistikTest {

    @Test
    fun menghitungTingkatPemulihanDanPenyaluran() {
        val hasil = hitungStatistik(
            laporanAktif = listOf(
                laporan("h1", ItemType.LOST, ReportStatus.SELESAI_DIKLAIM, 5),
                laporan("h2", ItemType.LOST, ReportStatus.DILAPORKAN, 5),
                laporan("h3", ItemType.LOST, ReportStatus.SIAP_DIAMBIL, 5),
                laporan("h4", ItemType.LOST, ReportStatus.DILAPORKAN, 5),
                laporan("t1", ItemType.FOUND, ReportStatus.SELESAI_DIKLAIM, 4),
                laporan("t2", ItemType.FOUND, ReportStatus.DISERAHKAN_KE_POS, 4),
                // Temuan yang belum diverifikasi tidak masuk penyebut penyaluran.
                laporan("t3", ItemType.FOUND, ReportStatus.DILAPORKAN, 4)
            ),
            laporanArsip = emptyList(),
            klaim = emptyList(),
            profil = emptyList(),
            periode = PeriodeStatistik.TIGA_PULUH,
            sekarang = SEKARANG
        )

        assertEquals(7, hasil.total)
        assertEquals(4, hasil.hilang)
        assertEquals(3, hasil.temuan)
        assertEquals(25, hasil.tingkatPemulihan)   // 1 dari 4 laporan hilang tuntas
        assertEquals(50, hasil.tingkatPenyaluran)  // 1 dari 2 temuan terverifikasi diambil
        assertEquals(1, hasil.menungguVerifikasi)
    }

    @Test
    fun medianWaktuKembaliMemakaiTengahBukanRataRata() {
        val hasil = hitungStatistik(
            laporanAktif = listOf(
                laporan("t1", ItemType.FOUND, ReportStatus.SELESAI_DIKLAIM, 10),
                laporan("t2", ItemType.FOUND, ReportStatus.SELESAI_DIKLAIM, 4)
            ),
            laporanArsip = emptyList(),
            klaim = listOf(
                klaim("k1", "t1", ClaimStatus.DISETUJUI, diserahkanHariLalu = 0),
                klaim("k2", "t2", ClaimStatus.DISETUJUI, diserahkanHariLalu = 0)
            ),
            profil = emptyList(),
            periode = PeriodeStatistik.TIGA_PULUH,
            sekarang = SEKARANG
        )

        // Durasi 10 dan 4 hari -> median 7, bukan rata-rata yang bisa tergeser
        // kasus ekstrem.
        assertEquals(7, hasil.medianHariKembali)
    }

    @Test
    fun medianKosongSaatBelumAdaSerahTerima() {
        val hasil = hitungStatistik(
            laporanAktif = listOf(laporan("t1", ItemType.FOUND, ReportStatus.SIAP_DIAMBIL)),
            laporanArsip = emptyList(),
            klaim = listOf(klaim("k1", "t1", ClaimStatus.DISETUJUI)),
            profil = emptyList(),
            periode = PeriodeStatistik.TIGA_PULUH,
            sekarang = SEKARANG
        )

        assertNull(hasil.medianHariKembali)
    }

    @Test
    fun corongMenghitungTahapKumulatif() {
        val hasil = hitungStatistik(
            laporanAktif = listOf(
                laporan("t1", ItemType.FOUND, ReportStatus.DILAPORKAN),
                laporan("t2", ItemType.FOUND, ReportStatus.DISERAHKAN_KE_POS),
                laporan("t3", ItemType.FOUND, ReportStatus.SIAP_DIAMBIL),
                laporan("t4", ItemType.FOUND, ReportStatus.SELESAI_DIKLAIM)
            ),
            laporanArsip = emptyList(),
            klaim = emptyList(),
            profil = emptyList(),
            periode = PeriodeStatistik.TIGA_PULUH,
            sekarang = SEKARANG
        )

        assertEquals(listOf(4, 3, 2, 1), hasil.funnel.map { it.jumlah })
        assertEquals(listOf(100, 75, 50, 25), hasil.funnel.map { it.persenAwal })
        // 3 lolos dari 4 yang ada di tahap sebelumnya.
        assertEquals(75, hasil.funnel[1].persenSebelum)
    }

    @Test
    fun periodeMenyaringLaporanLama() {
        val tua = laporan("lama", ItemType.LOST, ReportStatus.DILAPORKAN, umurHari = 60)

        val sebulan = hitungStatistik(
            laporanAktif = listOf(tua),
            laporanArsip = emptyList(),
            klaim = emptyList(),
            profil = emptyList(),
            periode = PeriodeStatistik.TIGA_PULUH,
            sekarang = SEKARANG
        )
        val semua = hitungStatistik(
            laporanAktif = listOf(tua),
            laporanArsip = emptyList(),
            klaim = emptyList(),
            profil = emptyList(),
            periode = PeriodeStatistik.SEMUA,
            sekarang = SEKARANG
        )

        assertEquals(0, sebulan.hilang)
        assertEquals(1, semua.hilang)
    }

    @Test
    fun tindakLanjutMemuatBarangMengendapDanKlaimLama() {
        val hasil = hitungStatistik(
            laporanAktif = listOf(
                laporan("t1", ItemType.FOUND, ReportStatus.DISERAHKAN_KE_POS, umurHari = 10),
                // Siap diambil baru 2 hari: belum perlu ditindak.
                laporan("t2", ItemType.FOUND, ReportStatus.SIAP_DIAMBIL, umurHari = 2)
            ),
            laporanArsip = emptyList(),
            klaim = listOf(
                klaim("k1", "t2", ClaimStatus.MENUNGGU, umurHari = 3)
            ),
            profil = emptyList(),
            periode = PeriodeStatistik.TIGA_PULUH,
            sekarang = SEKARANG
        )

        val id = hasil.tindakLanjut.map { it.reportId }
        assertTrue("t1" in id)
        assertTrue("t2" in id)
        // Tidak dobel walau laporan yang sama muncul dari dua alasan.
        assertEquals(id.distinct().size, id.size)
    }

    @Test
    fun peringkatFakultasHanyaMemuatAkunYangMengisiFakultas() {
        val hasil = hitungStatistik(
            laporanAktif = listOf(
                laporan("a1", ItemType.LOST, ReportStatus.DILAPORKAN),
                laporan("a2", ItemType.LOST, ReportStatus.SELESAI_DIKLAIM),
                laporan("b1", ItemType.LOST, ReportStatus.DILAPORKAN)
            ),
            laporanArsip = emptyList(),
            klaim = emptyList(),
            profil = listOf(
                profil("u-a1", "Fakultas Teknik & Informatika"),
                profil("u-a2", "Fakultas Teknik & Informatika"),
                profil("u-b1", null)
            ),
            periode = PeriodeStatistik.TIGA_PULUH,
            sekarang = SEKARANG
        )

        assertEquals(1, hasil.perFakultas.size)
        assertEquals(2, hasil.perFakultas.first().jumlah)
        assertEquals(50, hasil.perFakultas.first().rasio)
        assertEquals(1, hasil.hilangTanpaFakultas)
    }

    @Test
    fun csvMemuatBagianPentingDanMengutipTeksBerkoma() {
        val state = StatistikUiState(
            periode = PeriodeStatistik.SEMBILAN_PULUH,
            total = 2,
            hilang = 1,
            perFakultas = listOf(
                BarisPeringkat("Fakultas Bisnis, Kampus A", jumlah = 1, kembali = 1)
            ),
            tren = listOf(BulanTren("Mei", 1, 0, 0))
        )

        val csv = csvStatistik(state, SEKARANG)

        assertTrue(csv.contains("Statistik pengembalian KETEMU"))
        assertTrue(csv.contains("90 hari"))
        assertTrue(csv.contains("\"Fakultas Bisnis, Kampus A\",1,1,100"))
        assertTrue(csv.contains("Mei,1,0,0"))
    }
}
