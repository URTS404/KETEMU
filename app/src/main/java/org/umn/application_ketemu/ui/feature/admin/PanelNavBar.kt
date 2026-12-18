package org.umn.application_ketemu.ui.feature.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.umn.application_ketemu.R
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.ui.components.DOCK_BOTTOM_MARGIN
import org.umn.application_ketemu.ui.components.DOCK_SIDE_MARGIN
import org.umn.application_ketemu.ui.components.DockContainer
import org.umn.application_ketemu.ui.components.DockIcon
import org.umn.application_ketemu.ui.components.DockTabItem

/**
 * Tujuan navigasi utama panel. Daftar tab yang tampil dibedakan per peran
 * lewat [tabPanelUntuk]:
 *  - SATPAM : Operasional • Riwayat
 *  - ADMIN  : Ringkasan • Operasional • Data & Akses • Sistem
 *
 * Navigasi datar ini menggantikan tombol hamburger + bottom sheet menu. Keluar
 * panel dilakukan lewat panah kembali di header (`PanelHeader`), bukan tombol
 * di navbar.
 */
enum class PanelTab(val label: String, val iconRes: Int) {
    RINGKASAN("Ringkasan", R.drawable.ic_admin_dashboard),
    OPERASIONAL("Operasional", R.drawable.ic_admin_clipboard_check),
    DATA_AKSES("Data & Akses", R.drawable.ic_admin_users),
    SISTEM("Sistem", R.drawable.ic_admin_settings),
    RIWAYAT("Riwayat", R.drawable.ic_admin_history)
}

/** Tab yang boleh dibuka tiap peran. STAFF mengikuti pola ADMIN (kerja sistem). */
fun tabPanelUntuk(role: UserRole): List<PanelTab> =
    if (role == UserRole.SATPAM) {
        listOf(PanelTab.OPERASIONAL, PanelTab.RIWAYAT)
    } else {
        listOf(PanelTab.RINGKASAN, PanelTab.OPERASIONAL, PanelTab.DATA_AKSES, PanelTab.SISTEM)
    }

/**
 * Bilah bawah panel bergaya "Floating Capsule Dock" (lihat mockup FigCraft
 * `design/navbar`): kapsul mengambang dengan ikon + label dan pill tonal untuk
 * tab aktif. Komposisi rata sesuai jumlah tab peran — tidak ada tombol tengah.
 *
 * Khusus SATPAM (2 tab) pill aktif mengisi penuh lebar slot tab, dengan celah
 * 8dp dari tepi kapsul agar highlight tidak menempel border. Untuk ADMIN (4 tab)
 * pill tetap dibatasi 72dp dan rata tengah supaya tidak melebar sampai tepi.
 */
@Composable
fun PanelNavBar(
    current: PanelTab,
    tabs: List<PanelTab>,
    onSelect: (PanelTab) -> Unit,
    modifier: Modifier = Modifier
) {
    // 2 tab (SATPAM) -> pill penuh; 4 tab (ADMIN) -> pill 72dp seperti semula.
    val pillPenuh = tabs.size <= 2
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                start = DOCK_SIDE_MARGIN,
                end = DOCK_SIDE_MARGIN,
                top = 8.dp,
                bottom = DOCK_BOTTOM_MARGIN
            )
    ) {
        DockContainer {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    // Celah pill dari tepi kapsul saat pill mengisi penuh slot.
                    .then(if (pillPenuh) Modifier.padding(horizontal = 8.dp) else Modifier),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                tabs.forEach { tab ->
                    DockTabItem(
                        selected = tab == current,
                        onClick = { onSelect(tab) },
                        label = tab.label,
                        modifier = Modifier.weight(1f),
                        pillPenuh = pillPenuh
                    ) { tint ->
                        DockIcon(resId = tab.iconRes, tint = tint)
                    }
                }
            }
        }
    }
}

/** Tab horizontal di dalam hub (filter chips): dipakai untuk sub-fitur tiap hub. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun PanelHubTabRow(
    label: List<String>,
    terpilih: Int,
    onPilih: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        label.forEachIndexed { index, teks ->
            androidx.compose.material3.FilterChip(
                selected = index == terpilih,
                onClick = { onPilih(index) },
                label = { Text(teks) }
            )
        }
    }
}
