package org.umn.application_ketemu.ui.feature.admin

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.umn.application_ketemu.data.repository.KategoriStore
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.KategoriBarang
import org.umn.application_ketemu.domain.model.KategoriBawaan
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.domain.repository.KategoriRepository

/** Repositori kategori di memori: meniru trigger urutan (max+1) dan FK laporan. */
private class KategoriPalsu(
    awal: List<KategoriBarang> = emptyList(),
    private val idDipakaiLaporan: Set<String> = emptySet()
) : KategoriRepository {

    private val baris = awal.toMutableList()

    override suspend fun daftar(termasukNonaktif: Boolean): List<KategoriBarang> =
        baris.filter { termasukNonaktif || it.aktif }
            .sortedWith(compareBy({ it.urutan }, { it.nama.lowercase() }))

    override suspend fun tambah(nama: String): Result<KategoriBarang> {
        val id = nama.uppercase().replace(Regex("[^A-Z0-9]+"), "_")
        if (baris.any { it.id == id }) {
            return Result.failure(IllegalStateException("duplicate key value violates categories_nama_unik"))
        }
        val urutan = (baris.maxOfOrNull { it.urutan } ?: -1) + 1
        val baru = KategoriBarang(id = id, nama = nama, urutan = urutan)
        baris += baru
        return Result.success(baru)
    }

    override suspend fun ubah(id: String, nama: String, urutan: Int?): Result<Unit> {
        val i = baris.indexOfFirst { it.id == id }
        if (i < 0) return Result.failure(IllegalStateException("tidak ditemukan"))
        baris[i] = baris[i].copy(
            nama = nama,
            urutan = urutan ?: baris[i].urutan
        )
        return Result.success(Unit)
    }

    override suspend fun hapus(id: String): Result<Unit> {
        if (id in idDipakaiLaporan) {
            return Result.failure(
                IllegalStateException(
                    "update or delete on table \"categories\" violates foreign key constraint " +
                        "\"reports_category_id_fkey\" on table \"reports\""
                )
            )
        }
        baris.removeAll { it.id == id }
        return Result.success(Unit)
    }

    override suspend fun setAktif(id: String, aktif: Boolean): Result<Unit> {
        val i = baris.indexOfFirst { it.id == id }
        if (i < 0) return Result.failure(IllegalStateException("tidak ditemukan"))
        baris[i] = baris[i].copy(aktif = aktif)
        return Result.success(Unit)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AdminKategoriViewModelTest {

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        KategoriStore.kembaliKeBawaan()
    }

    private fun sesi(role: UserRole = UserRole.ADMIN): SessionStore = SessionStore().apply {
        signIn(
            org.umn.application_ketemu.data.dummy.DummyData.student.copy(
                role = role,
                fullName = "Penguji"
            )
        )
    }

    @Test
    fun kategoriBaruMendapatUrutanTerakhirPlusSatu() = runTest {
        val repo = KategoriPalsu(
            listOf(
                KategoriBarang("A", "Alfa", urutan = 0),
                KategoriBarang("B", "Beta", urutan = 1)
            )
        )
        val vm = AdminKategoriViewModel(repo, sesi())

        vm.tambah("Gamma")

        val daftar = vm.uiState.value.daftar
        assertEquals("Gamma", daftar.last().nama)
        assertEquals(2, daftar.last().urutan)
        assertEquals(listOf(0, 1, 2), daftar.map { it.urutan })
    }

    @Test
    fun adminMengubahNamaDanUrutanSekaligus() = runTest {
        val repo = KategoriPalsu(
            listOf(
                KategoriBarang("A", "Alfa", urutan = 0),
                KategoriBarang("B", "Beta", urutan = 1),
                KategoriBarang("C", "Charlie", urutan = 2)
            )
        )
        val vm = AdminKategoriViewModel(repo, sesi())

        vm.ubah("A", "Alfa", urutan = 5)

        val daftar = vm.uiState.value.daftar
        assertEquals("Alfa", daftar.last().nama)
        assertEquals(5, daftar.last().urutan)
        assertEquals(listOf("B", "C", "A"), daftar.map { it.id })
        assertTrue(vm.uiState.value.pesan.orEmpty().contains("diperbarui"))
    }

    @Test
    fun urutanNegatifDitolak() = runTest {
        val repo = KategoriPalsu(listOf(KategoriBarang("A", "Alfa", urutan = 0)))
        val vm = AdminKategoriViewModel(repo, sesi())

        vm.ubah("A", "Alfa", urutan = -1)

        assertEquals(0, vm.uiState.value.daftar.first().urutan)
        assertTrue(vm.uiState.value.pesan.orEmpty().contains("minimal 0"))
    }

    @Test
    fun deleteKategoriYangBelumDipakaiBerhasil() = runTest {
        val repo = KategoriPalsu(
            listOf(
                KategoriBarang("A", "Alfa", urutan = 0),
                KategoriBarang("B", "Beta", urutan = 1)
            )
        )
        val vm = AdminKategoriViewModel(repo, sesi())

        vm.hapus(vm.uiState.value.daftar.first { it.id == "B" })

        assertEquals(listOf("A"), vm.uiState.value.daftar.map { it.id })
        assertTrue(vm.uiState.value.pesan.orEmpty().contains("dihapus"))
    }

    @Test
    fun deleteKategoriTerpakaiDitolakDenganSaranNonaktifkan() = runTest {
        val repo = KategoriPalsu(
            listOf(KategoriBarang("A", "Alfa", urutan = 0)),
            idDipakaiLaporan = setOf("A")
        )
        val vm = AdminKategoriViewModel(repo, sesi())

        vm.hapus(vm.uiState.value.daftar.first())

        assertEquals(listOf("A"), vm.uiState.value.daftar.map { it.id })
        assertTrue(vm.uiState.value.pesan.orEmpty().contains("Nonaktifkan"))
    }

    @Test
    fun selainAdminTidakBolehMengelola() = runTest {
        val repo = KategoriPalsu(listOf(KategoriBarang("A", "Alfa", urutan = 0)))
        val vm = AdminKategoriViewModel(repo, sesi(UserRole.USER))

        assertTrue(!vm.uiState.value.canManage)
    }

    @Test
    fun lainnyaSelaluTampilPalingAkhir() = runTest {
        // Data mentah: "Lainnya" bernomor 0 (rusak) — tampilan tetap harus terakhir.
        val repo = KategoriPalsu(
            listOf(
                KategoriBarang(KategoriBawaan.LAINNYA, "Lainnya", urutan = 0),
                KategoriBarang("A", "Alfa", urutan = 1),
                KategoriBarang("Z", "Zeta", urutan = 2)
            )
        )
        val vm = AdminKategoriViewModel(repo, sesi())

        val urutan = vm.uiState.value.daftar.map { it.id }
        assertEquals(listOf("A", "Z", KategoriBawaan.LAINNYA), urutan)
    }

    @Test
    fun ubahLainnyaMengabaikanUrutanKiriman() = runTest {
        val repo = KategoriPalsu(
            listOf(
                KategoriBarang("A", "Alfa", urutan = 0),
                KategoriBarang(KategoriBawaan.LAINNYA, "Lainnya", urutan = 5)
            )
        )
        val vm = AdminKategoriViewModel(repo, sesi())

        vm.ubah(KategoriBawaan.LAINNYA, "Lainnya", urutan = 0)

        val terakhir = vm.uiState.value.daftar.last()
        assertEquals(KategoriBawaan.LAINNYA, terakhir.id)
        assertEquals(5, terakhir.urutan) // urutan tidak diubah dari app
    }
}
