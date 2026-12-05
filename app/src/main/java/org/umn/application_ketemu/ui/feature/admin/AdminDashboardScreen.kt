package org.umn.application_ketemu.ui.feature.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.umn.application_ketemu.R
import androidx.compose.ui.graphics.Color
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.ui.theme.BrandOrange
import org.umn.application_ketemu.ui.theme.BrandTeal

/**
 * Dashboard moderator: ringkasan angka + pintu masuk ke tiap alat kerja.
 *
 * Angka diambil langsung dari repository (bukan dihitung di layar), sehingga
 * saat data pindah ke Room/Supabase nilainya otomatis ikut benar.
 *
 * Tampilan mengikuti referensi desain "ruang admin": header besar tanpa
 * TopAppBar, chip peran aktif, empat kartu ringkasan pastel, lalu daftar menu
 * berikon. Warna kartu berasal dari [rememberAdminTones] agar tetap terbaca
 * pada mode terang maupun gelap.
 */
@Composable
fun AdminDashboardScreen(
    viewModel: AdminDashboardViewModel,
    onBack: () -> Unit,
    onOpenModeration: () -> Unit,
    onOpenClaims: () -> Unit,
    onOpenAudit: () -> Unit,
    onOpenUsers: () -> Unit,
    onOpenKeys: () -> Unit,
    onOpenMaster: () -> Unit,
    onOpenKategori: () -> Unit = {},
    onOpenShift: () -> Unit = {},
    onOpenPengaturan: () -> Unit = {},
    onOpenPengumuman: () -> Unit = {},
    onOpenResolusi: () -> Unit = {},
    onOpenLokasi: () -> Unit = {},
    onOpenSerahTerima: () -> Unit = {},
    onOpenArsip: () -> Unit = {},
    onOpenPengembalian: () -> Unit = {},
    onExitPanel: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val allowed by viewModel.isAllowed.collectAsStateWithLifecycle()
    val role by viewModel.role.collectAsStateWithLifecycle()

    // Pengguna tanpa hak tetap melihat kerangka panel + pesan penolakan.
    if (!allowed) {
        AdminScaffold(
            title = stringResource(R.string.admin_title),
            onBack = onBack,
            bottomBar = {
                PanelNavBar(
                    current = PanelTab.DASBOR,
                    onSelect = {
                        when (it) {
                            PanelTab.DASBOR -> Unit
                            PanelTab.MODERASI -> onOpenModeration()
                            PanelTab.KLAIM -> onOpenClaims()
                            PanelTab.LOG -> onOpenAudit()
                        }
                    },
                    onExitApp = onExitPanel
                )
            }
        ) { padding ->
            AdminAccessDenied(modifier = Modifier.padding(padding))
        }
        return
    }

    val tones = rememberAdminTones()
    val roleLabel = adminRoleLabel(role)
    var menuTerbuka by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            PanelNavBar(
                current = PanelTab.DASBOR,
                onSelect = {
                    when (it) {
                        PanelTab.DASBOR -> Unit
                        PanelTab.MODERASI -> onOpenModeration()
                        PanelTab.KLAIM -> onOpenClaims()
                        PanelTab.LOG -> onOpenAudit()
                    }
                },
                onExitApp = onExitPanel
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp)
        ) {
            AdminReveal(index = 0) {
                PanelHeader(
                    judul = if (role == UserRole.SATPAM) "Panel Satpam" else "Panel Admin",
                    peran = role,
                    subjudul = if (role == UserRole.SATPAM) {
                        "Operasional pos • alur lost & found"
                    } else {
                        "Semua pos kampus • ${state.totalReports} laporan"
                    },
                    onBack = onBack,
                    onBukaMenu = { menuTerbuka = true }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Kisi 2x2: satpam melihat antrian kerjanya sendiri, admin melihat
            // angka seluruh kampus. Semua nilai dari AdminDashboardUiState.
            AdminReveal(index = 1) {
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
                            warnaIkon = Color(0xFFDC2626),
                            onClick = onOpenClaims
                        ),
                        KpiPanel(
                            judul = "Siap diserahkan",
                            nilai = state.readyForPickup.toString(),
                            ikonRes = R.drawable.ic_admin_document,
                            petunjuk = "Serahkan →",
                            warnaIkon = Color(0xFF059669),
                            onClick = onOpenModeration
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
                            warnaIkon = Color(0xFF059669),
                            onClick = onOpenPengembalian
                        ),
                        KpiPanel(
                            judul = "Diarsipkan",
                            nilai = state.archivedCount.toString(),
                            ikonRes = R.drawable.ic_admin_archive,
                            petunjuk = "Lihat →",
                            warnaIkon = Color(0xFFDC2626),
                            onClick = onOpenArsip
                        )
                    )
                }
                PanelKpiGrid(item = kpi)
            }

            Spacer(modifier = Modifier.height(12.dp))

            AdminReveal(index = 2) {
                PanelStatusRingkasan(counts = state.statusCounts)
            }

            Spacer(modifier = Modifier.height(12.dp))

            AdminReveal(index = 3) {
                PanelPeringatanMengendap(
                    jumlah = state.staleCount,
                    ambangHari = AdminDashboardUiState.STALE_HARI,
                    onClick = onOpenModeration
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
            AdminReveal(index = 4) {
                AdminSectionHeader(title = stringResource(R.string.admin_section_management))
            }
            Spacer(modifier = Modifier.height(12.dp))

            AdminReveal(index = 5) {
                AdminMenuRow(
                    title = stringResource(R.string.admin_menu_moderation),
                    subtitle = stringResource(R.string.admin_menu_moderation_desc),
                    iconRes = R.drawable.ic_admin_moderation,
                    tone = tones.mint,
                    onClick = onOpenModeration
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            AdminReveal(index = 6) {
                AdminMenuRow(
                    title = stringResource(R.string.admin_menu_claims),
                    subtitle = stringResource(R.string.admin_menu_claims_desc),
                    iconRes = R.drawable.ic_admin_clipboard_check,
                    tone = tones.amber,
                    onClick = onOpenClaims
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            AdminReveal(index = 7) {
                AdminMenuRow(
                    title = "Statistik pengembalian",
                    subtitle = "Tren, corong proses, dan rasio barang kembali",
                    iconRes = R.drawable.ic_admin_history,
                    tone = tones.blue,
                    onClick = onOpenPengembalian
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            AdminReveal(index = 8) {
                AdminMenuRow(
                    title = stringResource(R.string.admin_menu_audit),
                    subtitle = stringResource(R.string.admin_menu_audit_desc),
                    iconRes = R.drawable.ic_admin_history,
                    tone = tones.blue,
                    onClick = onOpenAudit
                )
            }
            // Menu Pengguna adalah wilayah ADMIN: STAFF bekerja pada barang,
            // ADMIN bekerja pada sistem (peran, verifikasi, blokir akun).
            if (role.canManageUsers) {
                Spacer(modifier = Modifier.height(10.dp))
                AdminReveal(index = 8) {
                    AdminMenuRow(
                        title = stringResource(R.string.admin_menu_users),
                        subtitle = stringResource(R.string.admin_menu_users_desc),
                        iconRes = R.drawable.ic_admin_users,
                        tone = tones.violet,
                        onClick = onOpenUsers
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                AdminReveal(index = 9) {
                    AdminMenuRow(
                        title = stringResource(R.string.admin_menu_keys),
                        subtitle = stringResource(R.string.admin_menu_keys_desc),
                        iconRes = R.drawable.ic_admin_users,
                        tone = tones.mint,
                        onClick = onOpenKeys
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                AdminReveal(index = 11) {
                    AdminMenuRow(
                        title = "Lokasi barang",
                        subtitle = "Dropdown lokasi laporan + usulan pengguna",
                        iconRes = R.drawable.ic_map_pin,
                        tone = tones.blue,
                        onClick = onOpenLokasi
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                AdminReveal(index = 12) {
                    AdminMenuRow(
                        title = "Verifikasi sudah ketemu",
                        subtitle = "Pengajuan selesai dari pemilik, menunggu ACC petugas",
                        iconRes = R.drawable.ic_admin_check_circle,
                        tone = tones.mint,
                        onClick = onOpenResolusi
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                AdminReveal(index = 13) {
                    AdminMenuRow(
                        title = "Pengumuman",
                        subtitle = "Kabar singkat untuk pengguna, bisa dijadwalkan",
                        iconRes = R.drawable.ic_admin_document,
                        tone = tones.amber,
                        onClick = onOpenPengumuman
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                AdminReveal(index = 11) {
                    AdminMenuRow(
                        title = "Kategori barang",
                        subtitle = "Tambah atau ubah kategori di formulir laporan",
                        iconRes = R.drawable.ic_admin_bag,
                        tone = tones.violet,
                        onClick = onOpenKategori
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                AdminReveal(index = 10) {
                    AdminMenuRow(
                        title = stringResource(R.string.admin_menu_master),
                        subtitle = stringResource(R.string.admin_menu_master_desc),
                        iconRes = R.drawable.ic_admin_users,
                        tone = tones.amber,
                        onClick = onOpenMaster
                    )
                }
            }

            // Aktivitas terakhir tetap dipertahankan sebagai kertas kerja cepat;
            // daftar lengkapnya ada pada menu "Log aktivitas".
            if (state.recentAudit.isNotEmpty()) {
                Spacer(modifier = Modifier.height(28.dp))
                AdminReveal(index = 9) {
                    AdminSectionHeader(title = stringResource(R.string.admin_recent_audit))
                }
                Spacer(modifier = Modifier.height(12.dp))
                AdminReveal(index = 10) {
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

    PanelMenuSheet(
        tampil = menuTerbuka,
        judul = if (role == UserRole.SATPAM) "Menu Pos" else "Menu Panel",
        keterangan = if (role == UserRole.SATPAM) {
            "Operasional satu pos penjagaan"
        } else {
            "Semua modul pengawasan kampus"
        },
        menu = buildList {
            add(
                MenuPanel(
                    judul = "Moderasi laporan",
                    keterangan = "Verifikasi, arsip, dan status barang",
                    ikonRes = R.drawable.ic_admin_moderation,
                    lencana = state.pendingModeration.takeIf { it > 0 }?.toString(),
                    onClick = onOpenModeration
                )
            )
            add(
                MenuPanel(
                    judul = "Klaim barang",
                    keterangan = "Setujui atau tolak pengajuan klaim",
                    ikonRes = R.drawable.ic_admin_clipboard_check,
                    lencana = state.pendingClaims.takeIf { it > 0 }?.toString(),
                    onClick = onOpenClaims
                )
            )
            add(
                MenuPanel(
                    judul = "Arsip laporan",
                    keterangan = "Laporan yang sudah ditutup petugas",
                    ikonRes = R.drawable.ic_admin_archive,
                    onClick = onOpenArsip
                )
            )
            add(
                MenuPanel(
                    judul = "Statistik pengembalian",
                    keterangan = "Tren 6 bulan, corong proses, dan rasio kembali",
                    ikonRes = R.drawable.ic_admin_history,
                    onClick = onOpenPengembalian
                )
            )
            add(
                MenuPanel(
                    judul = "Log aktivitas",
                    keterangan = "Jejak keputusan moderator",
                    ikonRes = R.drawable.ic_admin_history,
                    onClick = onOpenAudit
                )
            )
            add(
                MenuPanel(
                    judul = "Serah-terima barang",
                    keterangan = "Cocokkan kode pengambilan lalu serahkan barang",
                    ikonRes = R.drawable.ic_admin_archive,
                    onClick = onOpenSerahTerima
                )
            )
            if (role == UserRole.SATPAM) {
                add(
                    MenuPanel(
                        judul = "Profil & shift",
                        keterangan = "Ubah pos penjagaan dan status shift",
                        ikonRes = R.drawable.ic_admin_users,
                        onClick = onOpenShift
                    )
                )
            }
            if (role.canManageUsers) {
                add(
                    MenuPanel(
                        judul = "Data pengguna",
                        keterangan = "Ubah peran, verifikasi, blokir akun",
                        ikonRes = R.drawable.ic_admin_users,
                        onClick = onOpenUsers
                    )
                )
                add(
                    MenuPanel(
                        judul = "Kunci staf",
                        keterangan = "Undangan sekali pakai untuk akun staf",
                        ikonRes = R.drawable.ic_admin_users,
                        onClick = onOpenKeys
                    )
                )
                add(
                    MenuPanel(
                        judul = "Pengumuman",
                        keterangan = "Kirim kabar ke pengguna, peran, atau fakultas",
                        ikonRes = R.drawable.ic_admin_document,
                        onClick = onOpenPengumuman
                    )
                )
                add(
                    MenuPanel(
                        judul = "Pengaturan sistem",
                        keterangan = "Jam pos, batas pengambilan, dan teks S&K",
                        ikonRes = R.drawable.ic_admin_document,
                        onClick = onOpenPengaturan
                    )
                )
                add(
                    MenuPanel(
                        judul = "Data master",
                        keterangan = "Fakultas, unit kerja, dan pos satpam",
                        ikonRes = R.drawable.ic_admin_document,
                        onClick = onOpenMaster
                    )
                )
                add(
                    MenuPanel(
                        judul = "Kategori barang",
                        keterangan = "Dipakai formulir laporan dan filter Beranda",
                        ikonRes = R.drawable.ic_admin_bag,
                        onClick = onOpenKategori
                    )
                )
            }
        },
        onTutup = { menuTerbuka = false }
    )
    }
}

