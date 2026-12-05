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
import org.umn.application_ketemu.domain.model.Claim
import org.umn.application_ketemu.domain.model.ClaimStatus
import org.umn.application_ketemu.domain.model.HandoverResult
import org.umn.application_ketemu.domain.model.ReportStatus
import org.umn.application_ketemu.domain.repository.ClaimRepository

private fun klaim(
    id: String = "klaim-1",
    kode: String? = "ABC234",
    status: ClaimStatus = ClaimStatus.DISETUJUI,
    reportStatus: ReportStatus = ReportStatus.SIAP_DIAMBIL,
    diserahkan: Long? = null
) = Claim(
    id = id,
    reportId = "lap-1",
    reportTitle = "Tumbler Hitam",
    claimantId = "user-1",
    claimantName = "Indra Rizky",
    claimantEmail = "indra.rizky@student.umn.ac.id",
    answer = "ada stiker",
    status = status,
    createdAt = 1L,
    pickupCode = kode,
    reportStatus = reportStatus,
    handedOverAt = diserahkan
)

private class ClaimRepoPalsu(awal: List<Claim>) : ClaimRepository {
    private val flow = MutableStateFlow(awal)
    var kodeDipakai: String? = null
        private set

    override fun observeClaims(): StateFlow<List<Claim>> = flow
    override fun observePendingClaims(): StateFlow<List<Claim>> =
        MutableStateFlow(flow.value.filter { claim -> claim.status == ClaimStatus.MENUNGGU })

    override suspend fun getClaim(id: String): Claim? = flow.value.firstOrNull { it.id == id }
    override suspend fun submit(claim: Claim) = Unit
    override suspend fun decide(
        claimId: String,
        approve: Boolean,
        decidedBy: String,
        note: String?,
        rejectCode: String?
    ): Claim? = null

    override suspend fun completeHandover(claimId: String, code: String?): HandoverResult {
        kodeDipakai = code
        val target = flow.value.firstOrNull { it.id == claimId } ?: return HandoverResult(false)
        if (code != null && !code.equals(target.pickupCode, ignoreCase = true)) {
            return HandoverResult(false)
        }
        flow.value = flow.value.map {
            if (it.id == claimId) it.copy(handedOverAt = 99L, reportStatus = ReportStatus.SELESAI_DIKLAIM)
            else it
        }
        return HandoverResult(true, auditDiServer = true)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SerahTerimaViewModelTest {

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun hanyaKlaimSiapDiambilYangTampil() = runTest {
        val vm = SerahTerimaViewModel(
            ClaimRepoPalsu(
                listOf(
                    klaim(id = "a"),
                    klaim(id = "b", status = ClaimStatus.MENUNGGU),
                    klaim(id = "c", reportStatus = ReportStatus.DISERAHKAN_KE_POS),
                    klaim(id = "d", diserahkan = 5L)
                )
            )
        )

        assertEquals(listOf("a"), vm.uiState.value.daftar.map { it.id })
    }

    @Test
    fun kodeSalahDitolakSebelumKeServer() = runTest {
        val repo = ClaimRepoPalsu(listOf(klaim()))
        val vm = SerahTerimaViewModel(repo)

        vm.pilih(vm.uiState.value.daftar.first())
        vm.ubahKode("ZZZ999")
        vm.konfirmasi()

        assertNull(repo.kodeDipakai)
        assertEquals("Kode tidak cocok dengan data klaim ini.", vm.uiState.value.galat)
    }

    @Test
    fun kodePendekDitolak() = runTest {
        val repo = ClaimRepoPalsu(listOf(klaim()))
        val vm = SerahTerimaViewModel(repo)

        vm.pilih(vm.uiState.value.daftar.first())
        vm.ubahKode("AB")
        vm.konfirmasi()

        assertNull(repo.kodeDipakai)
        assertTrue(vm.uiState.value.galat.orEmpty().contains("6 karakter"))
    }

    @Test
    fun kodeBenarMenyerahkanBarangDanMengosongkanPilihan() = runTest {
        val repo = ClaimRepoPalsu(listOf(klaim()))
        val vm = SerahTerimaViewModel(repo)

        vm.pilih(vm.uiState.value.daftar.first())
        vm.ubahKode("abc234")
        vm.konfirmasi()

        assertEquals("ABC234", repo.kodeDipakai)  // input dinormalkan ke huruf besar
        assertNull(vm.uiState.value.terpilih)
        assertTrue(vm.uiState.value.info.orEmpty().contains("diserahkan"))
        assertTrue(vm.uiState.value.daftar.isEmpty())
    }
}
