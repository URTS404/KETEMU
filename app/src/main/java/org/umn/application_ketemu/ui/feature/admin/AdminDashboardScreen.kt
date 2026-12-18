package org.umn.application_ketemu.ui.feature.admin

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.umn.application_ketemu.R
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.ui.theme.BrandOrange
import org.umn.application_ketemu.ui.theme.BrandTeal

/**
 * Isi tab "Ringkasan" pada Panel Admin / Satpam: empat kartu KPI, ringkasan
 * status laporan, peringatan laporan mengendap, dan cuplikan audit terakhir.
 *
 * Dulu fungsi ini juga menggambar PanelHeader + tombol hamburger + bottom sheet
 * berisi 15 menu. Sejak konsolidasi panel, navigasi diserahkan ke
 * `AdminPanelScreen` (bilah tab datar + hub), sehingga layar ini murni angka.
 */
@Composable
fun AdminDashboardScreen(
    viewModel: AdminDashboardViewModel,
    onOpenModeration: () -> Unit = {},
    onOpenClaims: () -> Unit = {},
    onOpenStatistik: () -> Unit = {},
    onOpenArsip: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val role by viewModel.role.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp)
    ) {
        val kpi = if (role == UserRole.SATPAM) {
            listOf(
                KpiPanel(
                    judul = "Menunggu verifikasi",
                    nilai = state.pendingModeration.toString(),
                    ikonRes = R.drawable.ic_admin_hourglass,
                    petunjuk = "Validasi →",
                    warnaIkon = BrandOrange,
                    onClick = onOpenModeration
                ),
                KpiPanel(
                    judul = "Barang di pos",
                    nilai = state.inPos.toString(),
                    ikonRes = R.drawable.ic_admin_archive,
                    petunjuk = "Kelola →",
                    warnaIkon = BrandTeal,
                    onClick = onOpenModeration
                ),
                KpiPanel(
                    judul = "Klaim menunggu",
                    nilai = state.pendingClaims.toString(),
                    ikonRes = R.drawable.ic_admin_clipboard_check,
                    petunjuk = "Periksa →",
                    warnaIkon = BrandOrange,
                    onClick = onOpenClaims
                ),
                KpiPanel(
                    judul = "Siap diserahkan",
                    nilai = state.readyForPickup.toString(),
                    ikonRes = R.drawable.ic_admin_document,
                    petunjuk = "Serahkan →",
                    warnaIkon = BrandTeal,
                    onClick = onOpenClaims
                )
            )
        } else {
            listOf(
                KpiPanel(
                    judul = "Total laporan",
                    nilai = state.totalReports.toString(),
                    ikonRes = R.drawable.ic_admin_document,
                    petunjuk = "Buka →",
                    warnaIkon = BrandTeal,
                    onClick = onOpenModeration
                ),
                KpiPanel(
                    judul = "Klaim menunggu",
                    nilai = state.pendingClaims.toString(),
                    ikonRes = R.drawable.ic_admin_clipboard_check,
                    petunjuk = "Cek →",
                    warnaIkon = BrandOrange,
                    onClick = onOpenClaims
                ),
                KpiPanel(
                    judul = "Tingkat pengembalian",
                    nilai = "${state.returnRate}%",
                    ikonRes = R.drawable.ic_admin_history,
                    petunjuk = "Detail →",
                    warnaIkon = BrandTeal,
                    onClick = onOpenStatistik
                ),
                KpiPanel(
                    judul = "Diarsipkan",
                    nilai = state.archivedCount.toString(),
                    ikonRes = R.drawable.ic_admin_archive,
                    petunjuk = "Lihat →",
                    warnaIkon = BrandOrange,
                    onClick = onOpenArsip
                )
            )
        }
        PanelKpiGrid(item = kpi)

        Spacer(modifier = Modifier.height(12.dp))
        PanelStatusRingkasan(counts = state.statusCounts)

        Spacer(modifier = Modifier.height(12.dp))
        PanelPeringatanMengendap(
            jumlah = state.staleCount,
            ambangHari = AdminDashboardUiState.STALE_HARI,
            onClick = onOpenModeration
        )

        if (state.recentAudit.isNotEmpty()) {
            Spacer(modifier = Modifier.height(20.dp))
            AdminSectionHeader(title = stringResource(R.string.admin_recent_audit))
            Spacer(modifier = Modifier.height(10.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                )
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    state.recentAudit.forEach { entry ->
                        AuditRow(entry = entry)
                    }
                }
            }
        }
    }
}
