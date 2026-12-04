package org.umn.application_ketemu.ui.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.AuditLogEntry
import org.umn.application_ketemu.domain.model.ItemType
import org.umn.application_ketemu.domain.model.Report
import org.umn.application_ketemu.domain.model.ReportStatus
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.domain.repository.AuditLogRepository
import org.umn.application_ketemu.domain.repository.ClaimRepository
import org.umn.application_ketemu.domain.repository.ReportRepository

/**
 * Ringkasan angka yang ditampilkan pada dashboard moderator.
 *
 * Semua nilai dihitung dari laporan yang benar-benar ada di penyimpanan —
 * tidak ada angka contoh. [staleCount] memakai ambang [STALE_HARI] yang sama
 * dengan kartu peringatan pada desain panel.
 */
data class AdminDashboardUiState(
    val pendingModeration: Int = 0,
    val pendingClaims: Int = 0,
    val archivedCount: Int = 0,
    val totalReports: Int = 0,
    /** Laporan berstatus `SIAP_DIAMBIL` — siap diserahkan petugas. */
    val readyForPickup: Int = 0,
    /** Laporan berstatus `DISERAHKAN_KE_POS` — sedang disimpan di pos. */
    val inPos: Int = 0,
    /** Laporan yang sudah > [STALE_HARI] hari berada di pos. */
    val staleCount: Int = 0,
    /** Persentase laporan yang sudah selesai diklaim (0–100). */
    val returnRate: Int = 0,
    val statusCounts: Map<ReportStatus, Int> = emptyMap(),
    val recentAudit: List<AuditLogEntry> = emptyList()
) {
    companion object {
        /** Ambang "barang mengendap" pada panel (hari). */
        const val STALE_HARI = 14
    }
}

/**
 * ViewModel dashboard admin.
 *
 * Menggabungkan sumber data lewat `combine`, meniru pola yang nanti dipakai
 * Room (satu aliran per tabel). Tidak ada logika tulis di sini: dashboard
 * murni membaca.
 */
class AdminDashboardViewModel(
    reportRepository: ReportRepository,
    claimRepository: ClaimRepository,
    auditLogRepository: AuditLogRepository,
    session: SessionStore
) : ViewModel() {

    val isAllowed: StateFlow<Boolean> = session.currentUser
        .map { it.role.canModerate }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = session.currentUser.value.role.canModerate
        )

    /** Peran aktif untuk chip pada header dashboard ("Satpam"/"Admin"). */
    val role: StateFlow<UserRole> = session.currentUser
        .map { it.role }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = session.currentUser.value.role
        )

    val uiState: StateFlow<AdminDashboardUiState> = combine(
        reportRepository.observeReports(),
        reportRepository.observeModerationQueue(),
        reportRepository.observeArchivedReports(),
        claimRepository.observePendingClaims(),
        auditLogRepository.observeEntries()
    ) { reports, queue, archived, claims, audit ->
        hitungRingkasan(
            laporanAktif = reports,
            laporanArsip = archived,
            jumlahAntrean = queue.size,
            jumlahKlaim = claims.size,
            audit = audit,
            sekarang = System.currentTimeMillis()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AdminDashboardUiState()
    )
}

/**
 * Menghitung seluruh angka dashboard dari data mentah.
 *
 * Dipisah dari [AdminDashboardViewModel] agar bisa diuji tanpa coroutine atau
 * database: satu-satunya masukan waktu adalah [sekarang], sehingga ambang
 * "mengendap" bisa diuji dengan tanggal tetap.
 */
internal fun hitungRingkasan(
    laporanAktif: List<Report>,
    laporanArsip: List<Report>,
    jumlahAntrean: Int,
    jumlahKlaim: Int,
    audit: List<AuditLogEntry>,
    sekarang: Long
): AdminDashboardUiState {
    val ambang = AdminDashboardUiState.STALE_HARI * 24L * 60L * 60L * 1000L
    val semua = laporanAktif + laporanArsip
    val hilang = semua.filter { it.type == ItemType.LOST }
    val hilangTuntas = hilang.count { it.status == ReportStatus.SELESAI_DIKLAIM }

    return AdminDashboardUiState(
        pendingModeration = jumlahAntrean,
        pendingClaims = jumlahKlaim,
        archivedCount = laporanArsip.size,
        totalReports = semua.size,
        readyForPickup = semua.count { it.status == ReportStatus.SIAP_DIAMBIL },
        inPos = semua.count { it.status == ReportStatus.DISERAHKAN_KE_POS },
        staleCount = semua.count {
            it.status == ReportStatus.DISERAHKAN_KE_POS && sekarang - it.updatedAt > ambang
        },
        // Sama dengan definisi di halaman statistik: tingkat pemulihan dihitung
        // dari sisi pemilik (laporan hilang yang tuntas), bukan seluruh laporan.
        returnRate = if (hilang.isEmpty()) 0 else (hilangTuntas * 100) / hilang.size,
        statusCounts = semua.groupingBy { it.status }.eachCount(),
        recentAudit = audit.take(3)
    )
}
