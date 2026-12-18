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
import org.umn.application_ketemu.data.dummy.DummyData
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.Pengumuman
import org.umn.application_ketemu.domain.model.TargetPengumuman
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.domain.repository.PengumumanRepository

private class PengumumanPalsu : PengumumanRepository {
    val terkirim = mutableListOf<Pengumuman>()
    override suspend fun daftar(): List<Pengumuman> = terkirim.toList()
    override suspend fun kirim(pengumuman: Pengumuman): Result<Unit> {
        terkirim += pengumuman
        return Result.success(Unit)
    }
}

/**
 * Validasi pengumuman admin: sasaran Admin dihapus dari dropdown dan ditolak
 * juga di ViewModel, sedangkan peran lain tetap bisa dikirim.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PengumumanViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModelAdmin(repo: PengumumanRepository): PengumumanViewModel {
        val session = SessionStore()
        session.signIn(DummyData.student.copy(role = UserRole.ADMIN))
        return PengumumanViewModel(repo, session)
    }

    @Test
    fun adminTidakDapatMengirimPengumumanKeAdmin() = runTest {
        val repo = PengumumanPalsu()
        val vm = viewModelAdmin(repo)

        vm.ubahJudul("Info")
        vm.ubahPesan("Pesan uji")
        vm.pilihTarget(TargetPengumuman.PERAN)
        vm.ubahTargetNilai(UserRole.ADMIN.name)
        vm.kirim()

        assertTrue(vm.uiState.value.galat.orEmpty().contains("Admin tidak bisa"))
        assertTrue(repo.terkirim.isEmpty())
    }

    @Test
    fun mahasiswaTetapBisaMenjadiSasaranPengumuman() = runTest {
        val repo = PengumumanPalsu()
        val vm = viewModelAdmin(repo)

        vm.ubahJudul("Info")
        vm.ubahPesan("Pesan uji")
        vm.pilihTarget(TargetPengumuman.PERAN)
        vm.ubahTargetNilai(UserRole.USER.name)
        vm.kirim()

        assertEquals(null, vm.uiState.value.galat)
        assertEquals(1, repo.terkirim.size)
        assertEquals(TargetPengumuman.PERAN, repo.terkirim.single().target)
        assertEquals(UserRole.USER.name, repo.terkirim.single().targetNilai)
    }
}
