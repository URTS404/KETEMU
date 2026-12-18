package org.umn.application_ketemu.ui.feature.admin

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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
import org.umn.application_ketemu.data.repository.InMemoryReportRepository
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.UserRole

/**
 * Regresi tombol "Pulihkan" di Panel Satpam: sebelumnya penjaga peran di
 * ViewModel memeriksa `STAFF/ADMIN`, padahal petugas lapangan berperan SATPAM
 * (`canModerate`), sehingga menekan Pulihkan tidak mengubah apa pun.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AdminArsipViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class Fixture(
        val viewModel: AdminArsipViewModel,
        val reports: InMemoryReportRepository
    )

    private fun fixtureAs(role: UserRole): Fixture {
        // rpt-001 diarsipkan disertai catatan alasan (db/0061).
        val awal = DummyData.reports().map { laporan ->
            if (laporan.id == "rpt-001") {
                laporan.copy(isArchived = true, archiveNote = "Duplikat")
            } else {
                laporan
            }
        }
        val reports = InMemoryReportRepository(awal)
        val session = SessionStore()
        val user = when (role) {
            UserRole.USER -> DummyData.student
            UserRole.DOSEN -> DummyData.student.copy(role = UserRole.DOSEN)
            UserRole.STAFF -> DummyData.staff.copy(role = UserRole.STAFF)
            UserRole.SATPAM -> DummyData.staff.copy(role = UserRole.SATPAM)
            UserRole.ADMIN -> DummyData.staff.copy(role = UserRole.ADMIN)
        }
        session.signIn(user)
        return Fixture(AdminArsipViewModel(reports, session), reports)
    }

    @Test
    fun `satpam dapat memulihkan laporan arsip`() = runTest {
        val fixture = fixtureAs(UserRole.SATPAM)
        val arsip = fixture.reports.getReport("rpt-001")!!
        assertTrue(arsip.isArchived)

        fixture.viewModel.pulihkan(arsip)

        val sesudah = fixture.reports.getReport("rpt-001")!!
        assertEquals(false, sesudah.isArchived)
        assertTrue(fixture.reports.observeReports().first().any { it.id == "rpt-001" })
        assertTrue(fixture.reports.observeArchivedReports().first().none { it.id == "rpt-001" })
        assertTrue(fixture.viewModel.pesan.value.orEmpty().contains("kembali ke daftar aktif"))
    }

    @Test
    fun `pemulihan mengosongkan alasan arsip lama`() = runTest {
        val fixture = fixtureAs(UserRole.ADMIN)
        val arsip = fixture.reports.getReport("rpt-001")!!

        fixture.viewModel.pulihkan(arsip)

        assertEquals(null, fixture.reports.getReport("rpt-001")?.archiveNote)
    }

    @Test
    fun `peran user biasa ditolak saat memulihkan`() = runTest {
        val fixture = fixtureAs(UserRole.USER)
        val arsip = fixture.reports.getReport("rpt-001")!!

        fixture.viewModel.pulihkan(arsip)

        assertEquals(true, fixture.reports.getReport("rpt-001")?.isArchived)
        assertEquals(AdminUiText.ACCESS_DENIED, fixture.viewModel.pesan.value)
    }
}
