package org.umn.application_ketemu.ui.feature.admin

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.application_ketemu.R
import org.umn.application_ketemu.ui.LocalAppContainer
import org.umn.application_ketemu.ui.di.adminArsipViewModelFactory
import org.umn.application_ketemu.ui.di.adminAuditViewModelFactory
import org.umn.application_ketemu.ui.di.adminClaimsViewModelFactory
import org.umn.application_ketemu.ui.di.adminDashboardViewModelFactory
import org.umn.application_ketemu.ui.di.adminDitolakViewModelFactory
import org.umn.application_ketemu.ui.di.adminKategoriViewModelFactory
import org.umn.application_ketemu.ui.di.adminKeysViewModelFactory
import org.umn.application_ketemu.ui.di.adminLokasiViewModelFactory
import org.umn.application_ketemu.ui.di.adminMasterViewModelFactory
import org.umn.application_ketemu.ui.di.adminModerationViewModelFactory
import org.umn.application_ketemu.ui.di.adminPengembalianViewModelFactory
import org.umn.application_ketemu.ui.di.adminResolusiViewModelFactory
import org.umn.application_ketemu.ui.di.adminUsersViewModelFactory
import org.umn.application_ketemu.ui.di.pengaturanViewModelFactory
import org.umn.application_ketemu.ui.di.pengumumanViewModelFactory

/**
 * Pintu masuk tunggal Panel Admin & Panel Satpam (rute `admin`).
 *
 * Menggantikan 17 layar + menu hamburger lama dengan:
 *  - bilah bawah datar `PanelNavBar` (3 tab untuk Satpam, 4 tab untuk Admin),
 *  - hub bertab di dalam tiap tab untuk menggabungkan fitur serumpun
 *    (Operasional, Data & Akses, Sistem, Riwayat),
 *  - header gradasi `PanelHeader` tanpa tombol menu.
 */
@Composable
fun AdminPanelScreen(
    onExitPanel: () -> Unit,
    onOpenReport: (String) -> Unit,
    onOpenChatThread: (String) -> Unit,
    onOpenChatReport: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val container = LocalAppContainer.current
    val dashboardViewModel: AdminDashboardViewModel = viewModel(
        factory = adminDashboardViewModelFactory(container)
    )
    val allowed by dashboardViewModel.isAllowed.collectAsStateWithLifecycle()
    val role by dashboardViewModel.role.collectAsStateWithLifecycle()

    if (!allowed) {
        AdminScaffold(
            title = stringResource(R.string.admin_title),
            onBack = onExitPanel
        ) { padding ->
            AdminAccessDenied(modifier = Modifier.padding(padding))
        }
        return
    }

    val tabs = tabPanelUntuk(role)
    var tabTersimpan by rememberSaveable { mutableStateOf<PanelTab?>(null) }
    val tabAktif = tabTersimpan?.takeIf { it in tabs } ?: tabs.first()
    LaunchedEffect(role) { tabTersimpan = tabs.first() }

    var operasionalSub by rememberSaveable { mutableIntStateOf(0) }
    var ringkasanSub by rememberSaveable { mutableIntStateOf(0) }
    var dataSub by rememberSaveable { mutableIntStateOf(0) }
    var masterSub by rememberSaveable { mutableIntStateOf(0) }
    var sistemSub by rememberSaveable { mutableIntStateOf(0) }
    var riwayatSub by rememberSaveable { mutableIntStateOf(0) }

    val subjudul = when (tabAktif) {
        PanelTab.RINGKASAN -> "Kendali sistem • ringkasan & statistik"
        PanelTab.OPERASIONAL -> "Verifikasi, klaim, resolusi, arsip, dan riwayat penolakan"
        PanelTab.DATA_AKSES -> "Akun, kunci akses, dan master data"
        PanelTab.SISTEM -> "Pengumuman, pengaturan, dan jejak audit"
        PanelTab.RIWAYAT -> "Arsip laporan & log aktivitas"
    }

    // Saat keyboard terbuka, bilah tab panel disembunyikan agar konten
    // mendapat ruang penuh di atas keyboard (sama seperti bottom dock utama).
    val keyboardTerbuka = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!keyboardTerbuka) {
                PanelNavBar(
                    current = tabAktif,
                    tabs = tabs,
                    onSelect = { tabTersimpan = it }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            PanelHeader(
                judul = if (role.name == "SATPAM") "Panel Satpam" else "Panel Admin",
                peran = role,
                subjudul = subjudul,
                onBack = onExitPanel
            )

            Box(modifier = Modifier.weight(1f)) {
                when (tabAktif) {
                    PanelTab.RINGKASAN -> HubRingkasan(
                        sub = ringkasanSub,
                        onSub = { ringkasanSub = it },
                        onOpenModeration = {
                            operasionalSub = 0
                            tabTersimpan = PanelTab.OPERASIONAL
                        },
                        onOpenClaims = {
                            operasionalSub = 1
                            tabTersimpan = PanelTab.OPERASIONAL
                        },
                        onOpenArsip = {
                            operasionalSub = 3
                            tabTersimpan = PanelTab.OPERASIONAL
                        },
                        onOpenStatistik = { ringkasanSub = 1 },
                        onOpenReport = onOpenReport
                    )

                    PanelTab.OPERASIONAL -> HubOperasional(
                        sub = operasionalSub,
                        onSub = { operasionalSub = it },
                        onOpenChatReport = onOpenChatReport
                    )

                    PanelTab.DATA_AKSES -> HubDataAkses(
                        sub = dataSub,
                        onSub = { dataSub = it },
                        masterSub = masterSub,
                        onMasterSub = { masterSub = it },
                        onOpenChatThread = onOpenChatThread
                    )

                    PanelTab.SISTEM -> HubSistem(
                        sub = sistemSub,
                        onSub = { sistemSub = it }
                    )

                    PanelTab.RIWAYAT -> HubRiwayat(
                        sub = riwayatSub,
                        onSub = { riwayatSub = it }
                    )
                }
            }
        }
    }
}

/** Baris tab dalam layar (filter chips) yang selalu berada di atas konten hub. */
@Composable
private fun HubScaffold(
    labels: List<String>,
    sub: Int,
    onSub: (Int) -> Unit,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        PanelHubTabRow(
            label = labels,
            terpilih = sub,
            onPilih = onSub,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )
        Box(modifier = Modifier.weight(1f)) { content() }
    }
}

@Composable
private fun HubRingkasan(
    sub: Int,
    onSub: (Int) -> Unit,
    onOpenModeration: () -> Unit,
    onOpenClaims: () -> Unit,
    onOpenArsip: () -> Unit,
    onOpenStatistik: () -> Unit,
    onOpenReport: (String) -> Unit
) {
    val container = LocalAppContainer.current
    HubScaffold(
        labels = listOf("Ringkasan", "Statistik"),
        sub = sub,
        onSub = onSub
    ) {
        when (sub) {
            0 -> {
                val viewModel: AdminDashboardViewModel = viewModel(
                    factory = adminDashboardViewModelFactory(container)
                )
                AdminDashboardScreen(
                    viewModel = viewModel,
                    onOpenModeration = onOpenModeration,
                    onOpenClaims = onOpenClaims,
                    onOpenArsip = onOpenArsip,
                    onOpenStatistik = onOpenStatistik
                )
            }
            else -> {
                val viewModel: AdminPengembalianViewModel = viewModel(
                    factory = adminPengembalianViewModelFactory(container)
                )
                AdminPengembalianScreen(
                    viewModel = viewModel,
                    onOpenReport = onOpenReport
                )
            }
        }
    }
}

@Composable
private fun HubOperasional(
    sub: Int,
    onSub: (Int) -> Unit,
    onOpenChatReport: (String) -> Unit
) {
    val container = LocalAppContainer.current
    HubScaffold(
        labels = listOf("Verifikasi", "Klaim", "Resolusi", "Arsip", "Ditolak"),
        sub = sub,
        onSub = onSub
    ) {
        when (sub) {
            0 -> {
                val viewModel: AdminModerationViewModel = viewModel(
                    factory = adminModerationViewModelFactory(container)
                )
                AdminModerationScreen(viewModel = viewModel)
            }
            1 -> {
                val viewModel: AdminClaimsViewModel = viewModel(
                    factory = adminClaimsViewModelFactory(container)
                )
                AdminClaimsScreen(viewModel = viewModel)
            }
            2 -> {
                val viewModel: AdminResolusiViewModel = viewModel(
                    factory = adminResolusiViewModelFactory(container)
                )
                AdminResolusiScreen(
                    viewModel = viewModel,
                    onOpenChat = onOpenChatReport
                )
            }
            3 -> {
                val viewModel: AdminArsipViewModel = viewModel(
                    factory = adminArsipViewModelFactory(container)
                )
                AdminArsipScreen(viewModel = viewModel)
            }
            else -> {
                val viewModel: AdminDitolakViewModel = viewModel(
                    factory = adminDitolakViewModelFactory(container)
                )
                AdminDitolakScreen(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun HubDataAkses(
    sub: Int,
    onSub: (Int) -> Unit,
    masterSub: Int,
    onMasterSub: (Int) -> Unit,
    onOpenChatThread: (String) -> Unit
) {
    val container = LocalAppContainer.current
    HubScaffold(
        labels = listOf("Pengguna", "Kunci & Kode", "Master"),
        sub = sub,
        onSub = onSub
    ) {
        when (sub) {
            0 -> {
                val viewModel: AdminUsersViewModel = viewModel(
                    factory = adminUsersViewModelFactory(container)
                )
                AdminUsersScreen(
                    viewModel = viewModel,
                    onOpenChatThread = onOpenChatThread
                )
            }
            1 -> {
                val viewModel: AdminKeysViewModel = viewModel(
                    factory = adminKeysViewModelFactory(container)
                )
                AdminKeysScreen(viewModel = viewModel)
            }
            else -> {
                // Sub-tab master data: Kategori | Lokasi & Pos | Opsi.
                Column(modifier = Modifier.fillMaxSize()) {
                    PanelHubTabRow(
                        label = listOf("Kategori", "Lokasi & Pos", "Opsi"),
                        terpilih = masterSub,
                        onPilih = onMasterSub,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        when (masterSub) {
                            0 -> {
                                val viewModel: AdminKategoriViewModel = viewModel(
                                    factory = adminKategoriViewModelFactory(container)
                                )
                                AdminKategoriScreen(viewModel = viewModel)
                            }
                            1 -> {
                                val viewModel: AdminLokasiViewModel = viewModel(
                                    factory = adminLokasiViewModelFactory(container)
                                )
                                AdminLokasiScreen(viewModel = viewModel)
                            }
                            else -> {
                                val viewModel: AdminMasterViewModel = viewModel(
                                    factory = adminMasterViewModelFactory(container)
                                )
                                AdminMasterScreen(viewModel = viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubSistem(
    sub: Int,
    onSub: (Int) -> Unit
) {
    val container = LocalAppContainer.current
    HubScaffold(
        labels = listOf("Pengumuman", "Pengaturan", "Audit Log"),
        sub = sub,
        onSub = onSub
    ) {
        when (sub) {
            0 -> {
                val viewModel: PengumumanViewModel = viewModel(
                    factory = pengumumanViewModelFactory(container)
                )
                PengumumanScreen(viewModel = viewModel)
            }
            1 -> {
                val viewModel: PengaturanViewModel = viewModel(
                    factory = pengaturanViewModelFactory(container)
                )
                PengaturanScreen(viewModel = viewModel)
            }
            else -> {
                val viewModel: AdminAuditViewModel = viewModel(
                    factory = adminAuditViewModelFactory(container)
                )
                AdminAuditScreen(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun HubRiwayat(
    sub: Int,
    onSub: (Int) -> Unit
) {
    val container = LocalAppContainer.current
    HubScaffold(
        labels = listOf("Arsip", "Log Aktivitas"),
        sub = sub,
        onSub = onSub
    ) {
        when (sub) {
            0 -> {
                val viewModel: AdminArsipViewModel = viewModel(
                    factory = adminArsipViewModelFactory(container)
                )
                AdminArsipScreen(viewModel = viewModel)
            }
            else -> {
                val viewModel: AdminAuditViewModel = viewModel(
                    factory = adminAuditViewModelFactory(container)
                )
                AdminAuditScreen(viewModel = viewModel)
            }
        }
    }
}
