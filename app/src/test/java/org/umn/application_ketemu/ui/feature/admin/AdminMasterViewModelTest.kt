package org.umn.application_ketemu.ui.feature.admin

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.KategoriOpsi
import org.umn.application_ketemu.domain.model.OpsiMaster
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.domain.repository.MasterOpsiRepository

/** Repositori data master di memori untuk pengujian JVM. */
private class MasterOpsiPalsu(
    awal: List<OpsiMaster> = emptyList()
) : MasterOpsiRepository {

    private val baris = awal.toMutableList()
    private var nomor = 0

    override suspend fun daftar(kategori: KategoriOpsi): List<OpsiMaster> =
        baris.filter { it.kategori == kategori && it.aktif }

    override suspend fun semua(): Map<KategoriOpsi, List<OpsiMaster>> =
        KategoriOpsi.entries.associateWith { daftar(it) }

    override suspend fun tambah(kategori: KategoriOpsi, nama: String): Result<Unit> {
        if (baris.any { it.kategori == kategori && it.nama.equals(nama, true) }) {
            return Result.failure(IllegalStateException("duplicate key value violates master_opsi_unik"))
        }
        baris += OpsiMaster(id = "baru-${nomor++}", kategori = kategori, nama = nama)
        return Result.success(Unit)
    }

    override suspend fun ubah(id: String, nama: String): Result<Unit> {
        val i = baris.indexOfFirst { it.id == id }
        if (i < 0) return Result.failure(IllegalStateException("tidak ditemukan"))
        baris[i] = baris[i].copy(nama = nama)
        return Result.success(Unit)
    }

    override suspend fun hapus(id: String): Result<Unit> {
        baris.removeAll { it.id == id }
        return Result.success(Unit)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AdminMasterViewModelTest {

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun sesi(role: UserRole): SessionStore = SessionStore().apply {
        signIn(
            org.umn.application_ketemu.data.dummy.DummyData.student.copy(
                role = role,
                fullName = "Penguji"
            )
        )
    }

    @Test
    fun adminMenambahFakultasBaru() = runTest {
        val repo = MasterOpsiPalsu()
        val vm = AdminMasterViewModel(repo, sesi(UserRole.ADMIN))

        vm.tambah("Fakultas Kedokteran")

        assertEquals(listOf("Fakultas Kedokteran"), vm.uiState.value.opsi.map { it.nama })
        assertTrue(vm.uiState.value.pesan.orEmpty().contains("ditambahkan"))
    }

    @Test
    fun namaGandaDitolakDenganPesanRamah() = runTest {
        val repo = MasterOpsiPalsu(
            listOf(OpsiMaster(id = "1", kategori = KategoriOpsi.FAKULTAS, nama = "Fakultas Bisnis"))
        )
        val vm = AdminMasterViewModel(repo, sesi(UserRole.ADMIN))

        vm.tambah("fakultas bisnis")

        assertEquals(1, vm.uiState.value.opsi.size)
        assertEquals("Nama itu sudah ada di daftar.", vm.uiState.value.pesan)
    }

    @Test
    fun adminMengubahDanMenghapusOpsi() = runTest {
        val repo = MasterOpsiPalsu(
            listOf(OpsiMaster(id = "9", kategori = KategoriOpsi.FAKULTAS, nama = "Fak. Teknik"))
        )
        val vm = AdminMasterViewModel(repo, sesi(UserRole.ADMIN))

        vm.ubah("9", "Fakultas Teknik & Informatika")
        assertEquals(
            "Fakultas Teknik & Informatika",
            vm.uiState.value.opsi.single().nama
        )

        vm.hapus(vm.uiState.value.opsi.single())
        assertTrue(vm.uiState.value.opsi.isEmpty())
    }

    @Test
    fun selainAdminTidakBolehMengubah() = runTest {
        val repo = MasterOpsiPalsu()
        val vm = AdminMasterViewModel(repo, sesi(UserRole.SATPAM))

        assertFalse(vm.uiState.value.canManage)
    }

    @Test
    fun pilihKategoriMemuatDaftarTerpisah() = runTest {
        val repo = MasterOpsiPalsu(
            listOf(
                OpsiMaster(id = "a", kategori = KategoriOpsi.FAKULTAS, nama = "Fakultas Bisnis"),
                OpsiMaster(id = "b", kategori = KategoriOpsi.UNIT_KERJA, nama = "Kantin")
            )
        )
        val vm = AdminMasterViewModel(repo, sesi(UserRole.ADMIN))
        vm.pilihKategori(KategoriOpsi.UNIT_KERJA)

        assertEquals(listOf("Kantin"), vm.uiState.value.opsi.map { it.nama })
    }
}
