package org.umn.application_ketemu.ui.feature.admin

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.KategoriOpsi
import org.umn.application_ketemu.domain.model.OpsiMaster
import org.umn.application_ketemu.domain.model.StatusShift
import org.umn.application_ketemu.domain.model.UserProfile
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.domain.repository.MasterOpsiRepository
import org.umn.application_ketemu.domain.repository.UserRepository

private class MasterOpsiPosPalsu : MasterOpsiRepository {
    override suspend fun daftar(kategori: KategoriOpsi): List<OpsiMaster> = listOf(
        OpsiMaster(id = "pos-1", kategori = kategori, nama = "Pos Gerbang Utama"),
        OpsiMaster(id = "pos-2", kategori = kategori, nama = "Pos Gedung C")
    )

    override suspend fun semua() = KategoriOpsi.entries.associateWith { daftar(it) }
    override suspend fun tambah(kategori: KategoriOpsi, nama: String) = Result.success(Unit)
    override suspend fun ubah(id: String, nama: String) = Result.success(Unit)
    override suspend fun hapus(id: String) = Result.success(Unit)
}

private class UserRepoPalsu(private val profil: UserProfile) : UserRepository {
    private val flow = MutableStateFlow(listOf(profil))
    var tersimpan: Pair<String?, StatusShift>? = null
        private set

    override fun observeUsers(): StateFlow<List<UserProfile>> = flow
    override suspend fun refresh() = Unit
    override suspend fun setRole(userId: String, role: UserRole) = profil
    override suspend fun setVerified(userId: String, verified: Boolean) = profil
    override suspend fun updateFakultas(userId: String, fakultas: String) = profil
    override suspend fun updatePhone(userId: String, phone: String) = profil
    override suspend fun setBanned(userId: String, banned: Boolean, alasan: String?) = profil

    override suspend fun setPosDanShift(
        userId: String,
        posId: String?,
        shift: StatusShift
    ): UserProfile {
        tersimpan = posId to shift
        return profil.copy(posId = posId, shiftStatus = shift)
    }
}

private val petugas = UserProfile(
    id = "satpam-1",
    fullName = "Bambang Nagaru",
    email = "tvq7n4rq5z@satpam.umn.ac.id",
    nimNidn = "STP-GEDUNGC",
    role = UserRole.SATPAM
)

@OptIn(ExperimentalCoroutinesApi::class)
class SatpamShiftViewModelTest {

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun sesi(): SessionStore = SessionStore().apply { signIn(petugas) }

    @Test
    fun memuatDaftarPosDanMemilihYangPertama() = runTest {
        val vm = SatpamShiftViewModel(MasterOpsiPosPalsu(), UserRepoPalsu(petugas), sesi())

        assertEquals(2, vm.uiState.value.daftarPos.size)
        assertEquals("pos-1", vm.uiState.value.posTerpilih)
        assertEquals("Pos Gerbang Utama", vm.uiState.value.namaPos)
    }

    @Test
    fun menyimpanPosDanShift() = runTest {
        val repo = UserRepoPalsu(petugas)
        val vm = SatpamShiftViewModel(MasterOpsiPosPalsu(), repo, sesi())

        vm.pilihPos("pos-2")
        vm.pilihShift(StatusShift.ISTIRAHAT)
        vm.simpan()

        assertEquals("pos-2" to StatusShift.ISTIRAHAT, repo.tersimpan)
        assertTrue(vm.uiState.value.berhasil)
        assertEquals("Pos Gedung C", vm.uiState.value.namaPos)
    }

    @Test
    fun sesiIkutDiperbaruiSetelahMenyimpan() = runTest {
        val session = sesi()
        val vm = SatpamShiftViewModel(MasterOpsiPosPalsu(), UserRepoPalsu(petugas), session)

        vm.pilihShift(StatusShift.SELESAI)
        vm.simpan()

        assertEquals(StatusShift.SELESAI, session.currentUser.value.shiftStatus)
        assertEquals("pos-1", session.currentUser.value.posId)
    }

    @Test
    fun tanpaDaftarPosTidakMenyimpanDanMemberiPesan() = runTest {
        val kosong = object : MasterOpsiRepository {
            override suspend fun daftar(kategori: KategoriOpsi): List<OpsiMaster> = emptyList()
            override suspend fun semua() = emptyMap<KategoriOpsi, List<OpsiMaster>>()
            override suspend fun tambah(kategori: KategoriOpsi, nama: String) = Result.success(Unit)
            override suspend fun ubah(id: String, nama: String) = Result.success(Unit)
            override suspend fun hapus(id: String) = Result.success(Unit)
        }
        val repo = UserRepoPalsu(petugas)
        val vm = SatpamShiftViewModel(kosong, repo, sesi())

        vm.simpan()

        assertNull(repo.tersimpan)
        assertEquals("Pilih pos penjagaan lebih dulu.", vm.uiState.value.pesan)
    }
}
