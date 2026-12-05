package org.umn.application_ketemu.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import org.umn.application_ketemu.domain.model.akhirHari
import org.umn.application_ketemu.R
import org.umn.application_ketemu.domain.model.ItemType
import org.umn.application_ketemu.ui.LocalAppContainer
import org.umn.application_ketemu.ui.MainViewModel
import org.umn.application_ketemu.ui.components.OfflineBanner
import org.umn.application_ketemu.ui.components.NotificationPermissionEffect
import org.umn.application_ketemu.ui.di.adminAuditViewModelFactory
import org.umn.application_ketemu.ui.di.adminClaimsViewModelFactory
import org.umn.application_ketemu.ui.di.adminDashboardViewModelFactory
import org.umn.application_ketemu.domain.model.butuhLengkapiFakultas
import org.umn.application_ketemu.ui.di.adminLokasiViewModelFactory
import org.umn.application_ketemu.ui.di.adminResolusiViewModelFactory
import org.umn.application_ketemu.ui.di.adminKategoriViewModelFactory
import org.umn.application_ketemu.ui.di.adminKeysViewModelFactory
import org.umn.application_ketemu.ui.di.adminMasterViewModelFactory
import org.umn.application_ketemu.ui.di.pengaturanViewModelFactory
import org.umn.application_ketemu.ui.di.pengumumanUserViewModelFactory
import org.umn.application_ketemu.ui.di.profileViewModelFactory
import org.umn.application_ketemu.ui.di.pengumumanViewModelFactory
import org.umn.application_ketemu.ui.di.serahTerimaViewModelFactory
import org.umn.application_ketemu.ui.di.satpamShiftViewModelFactory
import org.umn.application_ketemu.ui.di.adminArsipViewModelFactory
import org.umn.application_ketemu.ui.di.adminModerationViewModelFactory
import org.umn.application_ketemu.ui.di.adminPengembalianViewModelFactory
import org.umn.application_ketemu.ui.di.staffKeyViewModelFactory
import org.umn.application_ketemu.ui.di.adminUsersViewModelFactory
import org.umn.application_ketemu.ui.di.conversationViewModelFactory
import org.umn.application_ketemu.ui.di.createReportViewModelFactory
import org.umn.application_ketemu.ui.di.homeViewModelFactory
import org.umn.application_ketemu.ui.di.mainViewModelFactory
import org.umn.application_ketemu.ui.di.messagesViewModelFactory
import org.umn.application_ketemu.ui.di.myReportsViewModelFactory
import org.umn.application_ketemu.ui.di.notificationsViewModelFactory
import org.umn.application_ketemu.ui.di.reportDetailViewModelFactory
import org.umn.application_ketemu.ui.feature.admin.AdminAuditScreen
import org.umn.application_ketemu.ui.feature.admin.AdminAuditViewModel
import org.umn.application_ketemu.ui.feature.admin.AdminClaimsScreen
import org.umn.application_ketemu.ui.feature.admin.AdminClaimsViewModel
import org.umn.application_ketemu.ui.feature.admin.AdminDashboardScreen
import org.umn.application_ketemu.ui.feature.admin.AdminDashboardViewModel
import org.umn.application_ketemu.ui.feature.admin.AdminKeysScreen
import org.umn.application_ketemu.ui.feature.admin.AdminKeysViewModel
import org.umn.application_ketemu.ui.feature.admin.AdminModerationScreen
import org.umn.application_ketemu.ui.feature.admin.AdminModerationViewModel
import org.umn.application_ketemu.ui.feature.admin.AdminUsersScreen
import org.umn.application_ketemu.ui.feature.admin.AdminUsersViewModel
import org.umn.application_ketemu.ui.feature.create.CreateReportScreen
import org.umn.application_ketemu.ui.feature.create.CreateReportViewModel
import org.umn.application_ketemu.ui.feature.detail.ReportDetailScreen
import org.umn.application_ketemu.ui.feature.detail.ReportDetailViewModel
import org.umn.application_ketemu.ui.feature.home.HomeScreen
import org.umn.application_ketemu.ui.feature.home.HomeViewModel
import org.umn.application_ketemu.ui.feature.message.ConversationScreen
import org.umn.application_ketemu.ui.feature.message.ConversationViewModel
import org.umn.application_ketemu.ui.feature.message.MessageScreen
import org.umn.application_ketemu.ui.feature.message.MessagesViewModel
import org.umn.application_ketemu.ui.feature.myreports.MyReportsScreen
import org.umn.application_ketemu.ui.feature.myreports.MyReportsViewModel
import org.umn.application_ketemu.ui.feature.notification.NotificationsScreen
import org.umn.application_ketemu.ui.feature.notification.NotificationsViewModel
import org.umn.application_ketemu.ui.feature.profile.ProfileScreen
import org.umn.application_ketemu.ui.feature.profile.StaffKeyScreen
import org.umn.application_ketemu.ui.feature.profile.StaffKeyViewModel

/*
 * ============================================================================
 *  Transisi navigasi
 * ----------------------------------------------------------------------------
 *  Durasi sengaja singkat (~300ms) agar pindah layar terasa responsif.
 *  Tiga pola:
 *   - Tab (Beranda/Aktivitas/Pesan/Akun) : fade cepat, tanpa geser.
 *   - Layar tumpukan (List -> Detail)    : geser dari kanan (pola "push").
 *   - Formulir (Buat Laporan)            : naik dari bawah seperti lembaran.
 * ============================================================================
 */
private const val NAV_ANIM_MS = 300

private val navFadeIn: EnterTransition = fadeIn(tween(NAV_ANIM_MS))
private val navFadeOut: ExitTransition = fadeOut(tween(NAV_ANIM_MS))

/** Push: layar baru masuk dari kanan, layar lama bergeser sedikit ke kiri. */
private val pushEnter: EnterTransition =
    slideInHorizontally(tween(NAV_ANIM_MS), initialOffsetX = { full -> full }) +
        fadeIn(tween(NAV_ANIM_MS))
private val pushExit: ExitTransition =
    slideOutHorizontally(tween(NAV_ANIM_MS), targetOffsetX = { full -> -full / 3 }) +
        fadeOut(tween(NAV_ANIM_MS))
private val pushPopEnter: EnterTransition =
    slideInHorizontally(tween(NAV_ANIM_MS), initialOffsetX = { full -> -full / 3 }) +
        fadeIn(tween(NAV_ANIM_MS))
private val pushPopExit: ExitTransition =
    slideOutHorizontally(tween(NAV_ANIM_MS), targetOffsetX = { full -> full }) +
        fadeOut(tween(NAV_ANIM_MS))

/** Sheet: formulir naik dari bawah, lalu turun lagi saat ditutup. */
private val sheetEnter: EnterTransition =
    slideInVertically(tween(NAV_ANIM_MS), initialOffsetY = { full -> full }) +
        fadeIn(tween(NAV_ANIM_MS))
private val sheetPopExit: ExitTransition =
    slideOutVertically(tween(NAV_ANIM_MS), targetOffsetY = { full -> full }) +
        fadeOut(tween(NAV_ANIM_MS))

/**
 * Kerangka utama aplikasi.
 *
 * Tiga keputusan penting di sini:
 *  1. Banner offline dipasang SEKALI di atas NavHost sehingga seluruh layar
 *     otomatis mematuhi indikator status offline yang diwajibkan PRD.
 *  2. Bottom Navigation hanya tampil pada halaman tingkat atas (Beranda,
 *     Laporan Saya, Profil) mengikuti pola Material 3.
 *  3. ViewModel dibuat lewat factory di ui/di/ViewModelFactories.kt, sehingga
 *     layer tampilan tidak pernah menyentuh repository secara langsung.
 */
@Composable
fun KetemuNavHost(modifier: Modifier = Modifier) {
    val container = LocalAppContainer.current
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()

    val mainViewModel: MainViewModel = viewModel(
        factory = mainViewModelFactory(container)
    )

    val isOnline by mainViewModel.isOnline.collectAsStateWithLifecycle()
    val pendingCount by mainViewModel.pendingCount.collectAsStateWithLifecycle()
    val currentUser by mainViewModel.currentUser.collectAsStateWithLifecycle()
    val isLoggedIn by mainViewModel.isLoggedIn.collectAsStateWithLifecycle()

    // Akun lama (sebelum fakultas diwajibkan) diminta melengkapi fakultas dulu;
    // akun baru sudah mengisinya saat mendaftar.
    var fakultasSedangSimpan by remember { mutableStateOf(false) }
    var fakultasGalat by remember { mutableStateOf<String?>(null) }
    if (isLoggedIn && butuhLengkapiFakultas(currentUser)) {
        org.umn.application_ketemu.ui.components.LengkapiFakultasDialog(
            user = currentUser,
            sedangMenyimpan = fakultasSedangSimpan,
            pesanGalat = fakultasGalat,
            onSimpan = { fakultas ->
                if (!fakultasSedangSimpan) {
                    fakultasSedangSimpan = true
                    fakultasGalat = null
                    scope.launch {
                        val hasil = runCatching {
                            container.userRepository.updateFakultas(currentUser.id, fakultas)
                        }.getOrNull()
                        fakultasSedangSimpan = false
                        if (hasil != null) {
                            container.session.signIn(hasil)
                        } else {
                            fakultasGalat = "Gagal menyimpan fakultas. Periksa koneksi lalu coba lagi."
                        }
                    }
                }
            },
            onKeluar = { scope.launch { container.authRepository.signOut() } }
        )
    }


    // Lonceng di Aktivitas dan Pesan memakai sumber yang sama dengan Beranda supaya
    // badge-nya tidak pernah berbeda antar tab.
    val kabar by container.notificationRepository.observeNotifications()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val belumDibaca = kabar.count { !it.isRead }

    // Ketukan pada kartu notifikasi panel sistem membuka kotak masuk. Permintaan
    // disimpan di container sehingga tidak hilang bila aplikasi baru dibuka dari
    // keadaan mati; setelah navigasi dijalankan, permintaan dikonsumsi.
    val notificationTapPending by container.notificationTapRequests.pending
        .collectAsStateWithLifecycle()
    LaunchedEffect(notificationTapPending) {
        if (notificationTapPending) {
            navController.navigate(KetemuRoutes.NOTIFICATIONS) { launchSingleTop = true }
            container.notificationTapRequests.consume()
        }
    }

    // Izin POST_NOTIFICATIONS (Android 13+) diminta sekali setelah pengguna masuk.
    NotificationPermissionEffect(
        onPermissionResult = { granted ->
            // Menolak izin berarti notifikasi luar efektif mati, jadi sakelar di
            // halaman Akun diturunkan agar sesuai kenyataan. Persetujuan tidak
            // memaksa menyalakan kembali sakelar yang sengaja dimatikan pengguna.
            if (!granted) container.systemNotificationSettings.setEnabled(false)
        }
    )

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val topLevelRoutes = listOf(
        KetemuRoutes.HOME,
        KetemuRoutes.MY_REPORTS,
        KetemuRoutes.MESSAGE,
        KetemuRoutes.PROFILE
    )

    Column(modifier = modifier.fillMaxSize()) {
        OfflineBanner(isOnline = isOnline, pendingCount = pendingCount)

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                // Bar bawah tampil di semua layar aplikasi supaya navigasi utama
                // selalu terjangkau. Pengecualian: layar panel satpam/admin —
                // panel punya bilah bawahnya sendiri (4 tab + tombol kembali ke
                // aplikasi), sehingga dua bilah sekaligus akan bertumpuk.
                if (!currentRoute.isPanelRoute()) {
                    KetemuBottomBar(
                        currentRoute = currentRoute,
                        onNavigate = { route -> navController.navigateToTopLevel(route) },
                        onScanClick = {
                            navController.navigate(KetemuRoutes.createReport(ItemType.FOUND))
                        }
                    )
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = KetemuRoutes.HOME,
                modifier = Modifier.padding(innerPadding),
                // Bawaan: fade cepat untuk pergantian tab antar layar tingkat atas.
                enterTransition = { navFadeIn },
                exitTransition = { navFadeOut },
                popEnterTransition = { navFadeIn },
                popExitTransition = { navFadeOut }
            ) {
                composable(KetemuRoutes.HOME) {
                    val viewModel: HomeViewModel = viewModel(
                        factory = homeViewModelFactory(container)
                    )
                    // Akun belum terverifikasi hanya boleh membaca & chat;
                    // membuat laporan ditahan di sini agar tidak masuk formulir.
                    var tampilkanPeringatanVerifikasi by remember { mutableStateOf(false) }
                    val bolehMelapor = currentUser.isVerified ||
                        currentUser.role.name !in setOf("USER", "DOSEN")
                    if (tampilkanPeringatanVerifikasi) {
                        AlertDialog(
                            onDismissRequest = { tampilkanPeringatanVerifikasi = false },
                            title = { Text("Akun belum diverifikasi") },
                            text = {
                                Text(
                                    "Akunmu sedang diaudit admin, jadi belum bisa membuat laporan " +
                                        "hilang/temuan atau mengajukan klaim. Membaca Beranda dan chat tetap boleh."
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = { tampilkanPeringatanVerifikasi = false }) {
                                    Text("Mengerti")
                                }
                            }
                        )
                    }
                    HomeScreen(
                        viewModel = viewModel,
                        onReportClick = { reportId ->
                            navController.navigate(KetemuRoutes.reportDetail(reportId))
                        },
                        onCreateReportClick = { jenis ->
                            if (bolehMelapor) {
                                navController.navigate(KetemuRoutes.createReport(jenis))
                            } else {
                                tampilkanPeringatanVerifikasi = true
                            }
                        },
                        onOpenNotifications = {
                            navController.navigate(KetemuRoutes.NOTIFICATIONS)
                        },
                        onOpenPengumuman = {
                            navController.navigate(KetemuRoutes.PENGUMUMAN)
                        },
                        popupAktif = denganPenundaanHariIni(container),
                        sudahDilihatPopup =
                            container.pengaturanPengumuman.sudahDilihat(currentUser.id),
                        onPopupDitutup = { ids, janganTampilHariIni ->
                            container.pengaturanPengumuman.tandaiDilihat(currentUser.id, ids)
                            if (janganTampilHariIni) {
                                container.pengaturanPengumuman.setTundaSampai(akhirHari())
                            }
                        }
                    )
                }

                composable(
                    route = KetemuRoutes.PENGUMUMAN,
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) {
                    val viewModel:
                        org.umn.application_ketemu.ui.feature.pengumuman.PengumumanUserViewModel =
                        viewModel(factory = pengumumanUserViewModelFactory(container))
                    org.umn.application_ketemu.ui.feature.pengumuman.PengumumanUserScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = KetemuRoutes.NOTIFICATIONS,
                    // Pola "push": kotak masuk dibuka di atas Beranda.
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) {
                    val viewModel: NotificationsViewModel = viewModel(
                        factory = notificationsViewModelFactory(container)
                    )
                    NotificationsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenReport = { reportId ->
                            navController.navigate(KetemuRoutes.reportDetail(reportId))
                        }
                    )
                }

                composable(KetemuRoutes.MY_REPORTS) {
                    val viewModel: MyReportsViewModel = viewModel(
                        factory = myReportsViewModelFactory(container)
                    )
                    MyReportsScreen(
                        viewModel = viewModel,
                        onOpenNotifications = {
                            navController.navigate(KetemuRoutes.NOTIFICATIONS) { launchSingleTop = true }
                        },
                        unreadNotifications = belumDibaca,
                        onReportClick = { reportId ->
                            navController.navigate(KetemuRoutes.reportDetail(reportId))
                        }
                    )
                }

                composable(KetemuRoutes.MESSAGE) {
                    val viewModel: MessagesViewModel = viewModel(
                        factory = messagesViewModelFactory(container)
                    )
                    MessageScreen(
                        viewModel = viewModel,
                        onOpenNotifications = {
                            navController.navigate(KetemuRoutes.NOTIFICATIONS) { launchSingleTop = true }
                        },
                        unreadNotifications = belumDibaca,
                        onThreadClick = { threadId ->
                            navController.navigate(KetemuRoutes.conversation(threadId))
                        }
                    )
                }

                composable(KetemuRoutes.PROFILE) {
                    // Dibaca sebagai state: sakelar langsung berubah saat diketuk
                    // dan tetap benar setelah aplikasi dibuka ulang.
                    val systemNotificationsEnabled by container.systemNotificationSettings.enabled
                        .collectAsStateWithLifecycle()
                    val profileViewModel: org.umn.application_ketemu.ui.feature.profile.ProfileViewModel =
                        viewModel(factory = profileViewModelFactory(container))
                    ProfileScreen(
                        user = currentUser,
                        viewModel = profileViewModel,
                        temaGelap = container.tema.gelap.collectAsStateWithLifecycle().value,
                        onTemaGelapChange = container.tema::setGelap,
                        systemNotificationsEnabled = systemNotificationsEnabled,
                        onSystemNotificationsEnabledChange =
                            container.systemNotificationSettings::setEnabled,
                        pengumumanPopupAktif = denganPenundaanHariIni(container),
                        onPengumumanPopupChange = container.pengaturanPengumuman::setAktif,
                        onOpenAdmin = { navController.navigate(KetemuRoutes.ADMIN) },
                        onOpenStaffKey = { navController.navigate(KetemuRoutes.STAFF_KEY) },
                        onSignOut = {
                            container.session.signOut()
                            scope.launch { container.authRepository.signOut() }
                        }
                    )
                }

                composable(
                    route = KetemuRoutes.CREATE_REPORT,
                    arguments = listOf(
                        navArgument(KetemuRoutes.ARG_REPORT_TYPE) {
                            type = NavType.StringType
                            defaultValue = ItemType.LOST.name
                        }
                    ),
                    // Terasa seperti lembaran yang naik dari bawah.
                    enterTransition = { sheetEnter },
                    exitTransition = { navFadeOut },
                    popEnterTransition = { navFadeIn },
                    popExitTransition = { sheetPopExit }
                ) { entry ->
                    // Jenis dari Beranda ("Saya Kehilangan"/"Saya Menemukan")
                    // langsung menjadi pilihan awal di formulir.
                    val jenisAwal = entry.arguments
                        ?.getString(KetemuRoutes.ARG_REPORT_TYPE)
                        ?.let { nama ->
                            ItemType.entries.firstOrNull { it.name == nama }
                        }
                        ?: ItemType.LOST

                    val viewModel: CreateReportViewModel = viewModel(
                        factory = createReportViewModelFactory(container)
                    )
                    CreateReportScreen(
                        viewModel = viewModel,
                        initialType = jenisAwal,
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }

                composable(
                    route = KetemuRoutes.REPORT_DETAIL,
                    arguments = listOf(
                        navArgument(KetemuRoutes.ARG_REPORT_ID) {
                            type = NavType.StringType
                        }
                    ),
                    // Pola "push": geser dari kanan saat membuka detail.
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) { entry ->
                    val reportId = entry.arguments
                        ?.getString(KetemuRoutes.ARG_REPORT_ID)
                        .orEmpty()

                    val viewModel: ReportDetailViewModel = viewModel(
                        factory = reportDetailViewModelFactory(container, reportId)
                    )
                    ReportDetailScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenReport = { targetReportId ->
                            navController.navigate(KetemuRoutes.reportDetail(targetReportId))
                        },
                        onChatClick = { targetReportId ->
                            scope.launch {
                                val conversationId =
                                    container.chatRepository.startConversation(targetReportId)
                                if (conversationId != null) {
                                    navController.navigate(KetemuRoutes.conversation(conversationId))
                                }
                            }
                        }
                    )
                }

                composable(
                    route = KetemuRoutes.CONVERSATION,
                    arguments = listOf(
                        navArgument(KetemuRoutes.ARG_THREAD_ID) {
                            type = NavType.StringType
                        }
                    ),
                    // Pola "push": geser dari kanan saat membuka percakapan.
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) { entry ->
                    val threadId = entry.arguments
                        ?.getString(KetemuRoutes.ARG_THREAD_ID)
                        .orEmpty()

                    val viewModel: ConversationViewModel = viewModel(
                        factory = conversationViewModelFactory(container, threadId)
                    )
                    ConversationScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                // ================= Panel admin (STAFF/ADMIN) =================
                composable(
                    route = KetemuRoutes.ADMIN,
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) {
                    val viewModel: AdminDashboardViewModel = viewModel(
                        factory = adminDashboardViewModelFactory(container)
                    )
                    AdminDashboardScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenModeration = { navController.navigate(KetemuRoutes.ADMIN_MODERATION) },
                        onOpenClaims = { navController.navigate(KetemuRoutes.ADMIN_CLAIMS) },
                        onOpenAudit = { navController.navigate(KetemuRoutes.ADMIN_AUDIT) },
                        onOpenUsers = { navController.navigate(KetemuRoutes.ADMIN_USERS) },
                        onOpenKeys = { navController.navigate(KetemuRoutes.ADMIN_KEYS) },
                        onOpenMaster = { navController.navigate(KetemuRoutes.ADMIN_MASTER) },
                        onOpenKategori = { navController.navigate(KetemuRoutes.ADMIN_KATEGORI) },
                        onOpenShift = { navController.navigate(KetemuRoutes.ADMIN_SHIFT) },
                        onOpenPengaturan = { navController.navigate(KetemuRoutes.ADMIN_PENGATURAN) },
                        onOpenPengumuman = { navController.navigate(KetemuRoutes.ADMIN_PENGUMUMAN) },
                        onOpenResolusi = { navController.navigate(KetemuRoutes.ADMIN_RESOLUSI) },
                        onOpenLokasi = { navController.navigate(KetemuRoutes.ADMIN_LOKASI) },
                        onOpenSerahTerima = { navController.navigate(KetemuRoutes.ADMIN_SERAH_TERIMA) },
                        onOpenArsip = { navController.navigate(KetemuRoutes.ADMIN_ARSIP) },
                        onOpenPengembalian = { navController.navigate(KetemuRoutes.ADMIN_PENGEMBALIAN) },
                        onExitPanel = { navController.popBackStack(KetemuRoutes.ADMIN, inclusive = true) }
                    )
                }

                composable(
                    route = KetemuRoutes.ADMIN_ARSIP,
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) {
                    val viewModel: org.umn.application_ketemu.ui.feature.admin.AdminArsipViewModel =
                        viewModel(factory = adminArsipViewModelFactory(container))
                    org.umn.application_ketemu.ui.feature.admin.AdminArsipScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = KetemuRoutes.ADMIN_PENGEMBALIAN,
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) {
                    val viewModel:
                        org.umn.application_ketemu.ui.feature.admin.AdminPengembalianViewModel =
                        viewModel(factory = adminPengembalianViewModelFactory(container))
                    org.umn.application_ketemu.ui.feature.admin.AdminPengembalianScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenReport = { reportId ->
                            navController.navigate(KetemuRoutes.reportDetail(reportId))
                        }
                    )
                }

                composable(
                    route = KetemuRoutes.ADMIN_MODERATION,
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) {
                    val viewModel: AdminModerationViewModel = viewModel(
                        factory = adminModerationViewModelFactory(container)
                    )
                    AdminModerationScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onNavigate = { tab ->
                            when (tab) {
                                org.umn.application_ketemu.ui.feature.admin.PanelTab.DASBOR ->
                                    navController.popBackStack(KetemuRoutes.ADMIN, inclusive = false)
                                org.umn.application_ketemu.ui.feature.admin.PanelTab.MODERASI ->
                                    navController.navigate(KetemuRoutes.ADMIN_MODERATION) { launchSingleTop = true }
                                org.umn.application_ketemu.ui.feature.admin.PanelTab.KLAIM ->
                                    navController.navigate(KetemuRoutes.ADMIN_CLAIMS) { launchSingleTop = true }
                                org.umn.application_ketemu.ui.feature.admin.PanelTab.LOG ->
                                    navController.navigate(KetemuRoutes.ADMIN_AUDIT) { launchSingleTop = true }
                            }
                        },
                        onExitPanel = { navController.popBackStack(KetemuRoutes.ADMIN, inclusive = true) }
                    )
                }

                composable(
                    route = KetemuRoutes.ADMIN_CLAIMS,
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) {
                    val viewModel: AdminClaimsViewModel = viewModel(
                        factory = adminClaimsViewModelFactory(container)
                    )
                    AdminClaimsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onNavigate = { tab ->
                            when (tab) {
                                org.umn.application_ketemu.ui.feature.admin.PanelTab.DASBOR ->
                                    navController.popBackStack(KetemuRoutes.ADMIN, inclusive = false)
                                org.umn.application_ketemu.ui.feature.admin.PanelTab.MODERASI ->
                                    navController.navigate(KetemuRoutes.ADMIN_MODERATION) { launchSingleTop = true }
                                org.umn.application_ketemu.ui.feature.admin.PanelTab.KLAIM ->
                                    navController.navigate(KetemuRoutes.ADMIN_CLAIMS) { launchSingleTop = true }
                                org.umn.application_ketemu.ui.feature.admin.PanelTab.LOG ->
                                    navController.navigate(KetemuRoutes.ADMIN_AUDIT) { launchSingleTop = true }
                            }
                        },
                        onExitPanel = { navController.popBackStack(KetemuRoutes.ADMIN, inclusive = true) }
                    )
                }

                composable(
                    route = KetemuRoutes.ADMIN_AUDIT,
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) {
                    val viewModel: AdminAuditViewModel = viewModel(
                        factory = adminAuditViewModelFactory(container)
                    )
                    AdminAuditScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onNavigate = { tab ->
                            when (tab) {
                                org.umn.application_ketemu.ui.feature.admin.PanelTab.DASBOR ->
                                    navController.popBackStack(KetemuRoutes.ADMIN, inclusive = false)
                                org.umn.application_ketemu.ui.feature.admin.PanelTab.MODERASI ->
                                    navController.navigate(KetemuRoutes.ADMIN_MODERATION) { launchSingleTop = true }
                                org.umn.application_ketemu.ui.feature.admin.PanelTab.KLAIM ->
                                    navController.navigate(KetemuRoutes.ADMIN_CLAIMS) { launchSingleTop = true }
                                org.umn.application_ketemu.ui.feature.admin.PanelTab.LOG ->
                                    navController.navigate(KetemuRoutes.ADMIN_AUDIT) { launchSingleTop = true }
                            }
                        },
                        onExitPanel = { navController.popBackStack(KetemuRoutes.ADMIN, inclusive = true) }
                    )
                }

                composable(
                    route = KetemuRoutes.ADMIN_USERS,
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) {
                    val viewModel: AdminUsersViewModel = viewModel(
                        factory = adminUsersViewModelFactory(container)
                    )
                    AdminUsersScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenChatThread = { id ->
                            navController.navigate(KetemuRoutes.conversation(id))
                        }
                    )
                }

                composable(
                    route = KetemuRoutes.ADMIN_SERAH_TERIMA,
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) {
                    val viewModel: org.umn.application_ketemu.ui.feature.admin.SerahTerimaViewModel =
                        viewModel(factory = serahTerimaViewModelFactory(container))
                    org.umn.application_ketemu.ui.feature.admin.SerahTerimaScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = KetemuRoutes.ADMIN_LOKASI,
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) {
                    val viewModel: org.umn.application_ketemu.ui.feature.admin.AdminLokasiViewModel =
                        viewModel(factory = adminLokasiViewModelFactory(container))
                    org.umn.application_ketemu.ui.feature.admin.AdminLokasiScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = KetemuRoutes.ADMIN_RESOLUSI,
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) {
                    val viewModel: org.umn.application_ketemu.ui.feature.admin.AdminResolusiViewModel =
                        viewModel(factory = adminResolusiViewModelFactory(container))
                    org.umn.application_ketemu.ui.feature.admin.AdminResolusiScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenChat = { reportId ->
                            scope.launch {
                                val conversationId =
                                    container.chatRepository.startConversation(reportId)
                                if (conversationId != null) {
                                    navController.navigate(
                                        KetemuRoutes.conversation(conversationId)
                                    )
                                }
                            }
                        }
                    )
                }

                composable(
                    route = KetemuRoutes.ADMIN_PENGUMUMAN,
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) {
                    val viewModel: org.umn.application_ketemu.ui.feature.admin.PengumumanViewModel =
                        viewModel(factory = pengumumanViewModelFactory(container))
                    org.umn.application_ketemu.ui.feature.admin.PengumumanScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = KetemuRoutes.ADMIN_PENGATURAN,
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) {
                    val viewModel: org.umn.application_ketemu.ui.feature.admin.PengaturanViewModel =
                        viewModel(factory = pengaturanViewModelFactory(container))
                    org.umn.application_ketemu.ui.feature.admin.PengaturanScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = KetemuRoutes.ADMIN_SHIFT,
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) {
                    val viewModel: org.umn.application_ketemu.ui.feature.admin.SatpamShiftViewModel =
                        viewModel(factory = satpamShiftViewModelFactory(container))
                    org.umn.application_ketemu.ui.feature.admin.SatpamShiftScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = KetemuRoutes.ADMIN_MASTER,
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) {
                    val viewModel: org.umn.application_ketemu.ui.feature.admin.AdminMasterViewModel =
                        viewModel(factory = adminMasterViewModelFactory(container))
                    org.umn.application_ketemu.ui.feature.admin.AdminMasterScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = KetemuRoutes.ADMIN_KATEGORI,
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) {
                    val viewModel: org.umn.application_ketemu.ui.feature.admin.AdminKategoriViewModel =
                        viewModel(factory = adminKategoriViewModelFactory(container))
                    org.umn.application_ketemu.ui.feature.admin.AdminKategoriScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = KetemuRoutes.ADMIN_KEYS,
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) {
                    val viewModel: AdminKeysViewModel = viewModel(
                        factory = adminKeysViewModelFactory(container)
                    )
                    AdminKeysScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                // Jalur B: pengguna biasa menebus kunci staf yang diberikan admin.
                composable(
                    route = KetemuRoutes.STAFF_KEY,
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) {
                    val viewModel: StaffKeyViewModel = viewModel(
                        factory = staffKeyViewModelFactory(container)
                    )
                    StaffKeyScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}

/** Tinggi bar navigasi, tinggi tonjolan, dan ukuran tombol scan ("ngambang"). */
// Tinggi isi bilah. 72dp + overhang tombol scan membuat bilah terlihat jauh
// lebih tinggi dari halaman lain; 64dp adalah tinggi bilah Material standar dan
// tombol scan kini menonjol keluar, bukan memakan ruang di dalam bilah.
private val BAR_HEIGHT = 64.dp
private val SCAN_OVERHANG = 0.dp
private val SCAN_BUTTON_SIZE = 52.dp

@Composable
private fun KetemuBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onScanClick: () -> Unit
) {
    // Latar bar ikut mengisi area navigasi sistem (tombol home/back/recent),
    // sedangkan isi bar diangkat dengan windowInsetsPadding(WindowInsets.navigationBars).
    // Tanpa ini, tombol sistem menimpa tab dan menyisakan pita gelap di area
    // navigasi HP yang memakai tombol (bukan gestur).
    // Dipakai Surface (bukan Box + background) supaya area navigasi sistem
    // mendapat warna tonal yang SAMA dengan bar: background polos tampak sebagai
    // pita putih yang memotong bar yang bertona.
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp
    ) {
        // Tinggi slot = tinggi bar + ruang tonjolan tombol scan.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(BAR_HEIGHT)
        ) {
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BAR_HEIGHT)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomBarItem(
                    selected = currentRoute == KetemuRoutes.HOME,
                    onClick = { onNavigate(KetemuRoutes.HOME) },
                    icon = { tint -> Icon(Icons.Default.Home, contentDescription = null, tint = tint) },
                    label = stringResource(R.string.nav_home),
                    modifier = Modifier.weight(1f)
                )
                BottomBarItem(
                    selected = currentRoute == KetemuRoutes.MY_REPORTS,
                    onClick = { onNavigate(KetemuRoutes.MY_REPORTS) },
                    icon = { tint ->
                        Icon(
                            Icons.AutoMirrored.Filled.List,
                            contentDescription = null,
                            tint = tint
                        )
                    },
                    label = stringResource(R.string.nav_my_reports),
                    modifier = Modifier.weight(1f)
                )
                // Ruang kosong di tengah agar tombol scan tidak menutupi tab lain.
                Spacer(modifier = Modifier.weight(1f))
                BottomBarItem(
                    selected = currentRoute == KetemuRoutes.MESSAGE,
                    onClick = { onNavigate(KetemuRoutes.MESSAGE) },
                    icon = { tint ->
                        Icon(painterResource(R.drawable.ic_chat), contentDescription = null, tint = tint)
                    },
                    label = stringResource(R.string.nav_message),
                    modifier = Modifier.weight(1f)
                )
                BottomBarItem(
                    selected = currentRoute == KetemuRoutes.PROFILE,
                    onClick = { onNavigate(KetemuRoutes.PROFILE) },
                    icon = { tint -> Icon(Icons.Default.Person, contentDescription = null, tint = tint) },
                    label = stringResource(R.string.nav_profile),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Tombol scan duduk DI DALAM bilah, tepat di slot kosong tengah.
        // Sebelumnya tombol ditonjolkan ke atas, tetapi Surface bilah meng-clip
        // isinya sehingga lingkaran kamera terpotong di bagian bawah.
        FloatingActionButton(
            onClick = onScanClick,
            modifier = Modifier
                .align(Alignment.Center)
                .size(SCAN_BUTTON_SIZE),
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_camera),
                contentDescription = stringResource(R.string.nav_scan),
                modifier = Modifier.size(28.dp)
            )
        }
        }
    }
}

@Composable
private fun BottomBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    // Warna ikon & "pill" dianimasikan halus saat tab berpindah.
    val tint by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "tabTint"
    )
    val pillColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            Color.Transparent
        },
        label = "tabPill"
    )

    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Lebar pil TIDAK dipaku 56dp: pada HP sempit (slot tab ~55dp) pil yang
        // lebih lebar dari slotnya membuat ikon & label terdorong keluar layar —
        // itulah sebabnya "Beranda"/"Akun" terpotong di tepi. Kini pil mengikuti
        // lebar slot dengan batas atas 56dp.
        Box(
            modifier = Modifier
                .height(30.dp)
                .fillMaxWidth()
                .widthIn(max = 56.dp)
                .clip(CircleShape)
                .background(pillColor),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                icon(tint)
            }
        }
        // Label dipotong elipsis di dalam slotnya: pada layar sempit atau font
        // besar, "Aktivitas" dulu menabrak label tab sebelahnya.
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Perpindahan antar menu utama tidak menumpuk di back stack, sehingga pengguna
 * tidak perlu menekan tombol kembali berkali-kali.
 */
private fun NavHostController.navigateToTopLevel(route: String) {
    navigate(route) {
        // `saveState`/`restoreState` dimatikan: keduanya menyimpan tumpukan
        // halaman non-tab (mis. Notifikasi) dan memulihkannya kembali, sehingga
        // pengguna terlihat "tersangkut" di Notifikasi walau sudah menekan tab.
        popUpTo(graph.startDestinationId) { inclusive = false }
        launchSingleTop = true
    }
}

/**
 * Apakah rute ini bagian dari panel satpam/admin.
 *
 * Dipakai untuk menyembunyikan bilah navigasi aplikasi: panel menggambar
 * bilahnya sendiri, jadi menampilkan keduanya membuat tombol bertumpuk dan
 * zona jempol tidak bisa dipakai.
 */
private fun String?.isPanelRoute(): Boolean =
    this != null && (this == "admin" || this.startsWith("admin/"))

/**
 * Sakelar pop-up yang sebenarnya: menghormati pilihan manual di Akun dan
 * penundaan "jangan tampilkan lagi hari ini" (kedaluwarsa otomatis besok).
 */
@Composable
private fun denganPenundaanHariIni(container: org.umn.application_ketemu.data.AppContainer): Boolean {
    val aktif = container.pengaturanPengumuman.aktif.collectAsStateWithLifecycle().value
    val tunda = container.pengaturanPengumuman.tunda.collectAsStateWithLifecycle().value
    return aktif && System.currentTimeMillis() >= tunda
}
