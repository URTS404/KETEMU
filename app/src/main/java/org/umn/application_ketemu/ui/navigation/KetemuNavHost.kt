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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.umn.application_ketemu.ui.components.DOCK_BOTTOM_MARGIN
import org.umn.application_ketemu.ui.components.DOCK_SIDE_MARGIN
import org.umn.application_ketemu.ui.components.DockContainer
import org.umn.application_ketemu.ui.components.DockHeroButton
import org.umn.application_ketemu.ui.components.DockTabItem
import org.umn.application_ketemu.ui.components.rememberDockColors
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import org.umn.application_ketemu.domain.model.akhirHari
import org.umn.application_ketemu.domain.model.visibleTo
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
import org.umn.application_ketemu.ui.di.profileViewModelFactory
import org.umn.application_ketemu.ui.di.pengumumanViewModelFactory
import org.umn.application_ketemu.ui.di.adminArsipViewModelFactory
import org.umn.application_ketemu.ui.di.adminModerationViewModelFactory
import org.umn.application_ketemu.ui.di.adminPengembalianViewModelFactory
import org.umn.application_ketemu.ui.di.adminUsersViewModelFactory
import org.umn.application_ketemu.ui.di.conversationViewModelFactory
import org.umn.application_ketemu.ui.di.createReportViewModelFactory
import org.umn.application_ketemu.ui.di.homeViewModelFactory
import org.umn.application_ketemu.ui.di.mainViewModelFactory
import org.umn.application_ketemu.ui.di.messagesViewModelFactory
import org.umn.application_ketemu.ui.di.myReportsViewModelFactory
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
import org.umn.application_ketemu.ui.feature.inbox.KotakMasukScreen
import org.umn.application_ketemu.ui.feature.inbox.TabKotakMasuk
import org.umn.application_ketemu.ui.di.kotakMasukViewModelFactory
import org.umn.application_ketemu.ui.feature.profile.ProfileScreen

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


    // Lonceng di Aktivitas dan Pesan memakai sumber yang sama dengan Beranda
    // dan Kotak Masuk: notifikasi belum dibaca + pengumuman yang belum ditandai
    // dibaca (`announcement_reads`, db/0057).
    val belumDibaca by remember(container, currentUser) {
        combine(
            container.notificationRepository.observeNotifications(),
            flow {
                while (true) {
                    val daftar = runCatching { container.pengumumanRepository.daftar() }
                        .getOrDefault(emptyList())
                    val dibaca = runCatching {
                        container.pengumumanRepository.daftarSudahDibaca()
                    }.getOrDefault(emptySet())
                    emit(daftar to dibaca)
                    delay(10_000)
                }
            }
        ) { kabar, (pengumumanMentah, dibaca) ->
            val notif = kabar.visibleTo(currentUser.id).count { !it.isRead }
            val pengumuman = org.umn.application_ketemu.domain.model.pengumumanTayang(
                pengumumanMentah,
                currentUser.role.name,
                currentUser.fakultas,
                userId = currentUser.id
            ).count { it.id !in dibaca }
            notif + pengumuman
        }
    }.collectAsStateWithLifecycle(initialValue = 0)

    // Ketukan pada kartu notifikasi panel sistem membuka kotak masuk. Permintaan
    // disimpan di container sehingga tidak hilang bila aplikasi baru dibuka dari
    // keadaan mati; setelah navigasi dijalankan, permintaan dikonsumsi.
    // Badge bottom nav "Pesan" = jumlah PERCAKAPAN yang masih punya pesan
    // belum dibaca (bukan jumlah pesannya); angka per baris chat dihitung
    // terpisah dari ChatThread.unreadCount.
    val chatThreads by container.chatRepository.observeThreads()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val unreadChatThreads = chatThreads.count { it.unreadCount > 0 }

    // Ketukan pada kartu notifikasi chat panel sistem membuka percakapan
    // tersebut langsung (extra EXTRA_OPEN_CONVERSATION dari MainActivity).
    val conversationTap by container.notificationTapRequests.pendingConversation
        .collectAsStateWithLifecycle()
    LaunchedEffect(conversationTap) {
        val id = conversationTap ?: return@LaunchedEffect
        container.notificationTapRequests.consumeConversation()
        navController.navigate(KetemuRoutes.conversation(id)) { launchSingleTop = true }
    }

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
    // Saat keyboard terbuka, bilah bawah disembunyikan dan Area NavHost
    // menyusut di atas IME. Jangan `imePadding()` seluruh Column: itu ikut
    // mengangkat bottom dock ke atas keyboard dan memakan ruang form.
    val keyboardTerbuka = WindowInsets.ime.getBottom(LocalDensity.current) > 0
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
                // Bar bawah tampil di tab utama. Disembunyikan saat:
                // - panel satpam/admin (punya bilah tab sendiri),
                // - formulir Buat Laporan (layar penuh dengan tombol simpan),
                // - percakapan chat (punya kolom tulis sendiri),
                // - keyboard terbuka (agar konten menyusut tanpa gap).
                if (!currentRoute.isBottomBarHidden() && !keyboardTerbuka) {
                    KetemuBottomBar(
                        currentRoute = currentRoute,
                        unreadChatCount = unreadChatThreads,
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
                // Konten menyusut di atas keyboard; bottom dock sudah
                // disembunyikan saat keyboard terbuka sehingga tidak ada gap.
                modifier = Modifier
                    .padding(innerPadding)
                    .imePadding(),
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
                    // Rute lama "pengumuman" kini membuka Kotak Masuk langsung
                    // di tab Pengumuman (pop-up "Lihat semua pengumuman").
                    val viewModel: org.umn.application_ketemu.ui.feature.inbox.KotakMasukViewModel =
                        viewModel(factory = kotakMasukViewModelFactory(container))
                    KotakMasukScreen(
                        viewModel = viewModel,
                        initialTab = TabKotakMasuk.PENGUMUMAN,
                        onBack = { navController.popBackStack() },
                        onOpenReport = { reportId ->
                            navController.navigate(KetemuRoutes.reportDetail(reportId))
                        }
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
                    val viewModel: org.umn.application_ketemu.ui.feature.inbox.KotakMasukViewModel =
                        viewModel(factory = kotakMasukViewModelFactory(container))
                    KotakMasukScreen(
                        viewModel = viewModel,
                        initialTab = TabKotakMasuk.NOTIFIKASI,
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
                    val chatNotificationsEnabled by container.systemNotificationSettings.chatEnabled
                        .collectAsStateWithLifecycle()
                    ProfileScreen(
                        user = currentUser,
                        viewModel = profileViewModel,
                        temaGelap = container.tema.gelap.collectAsStateWithLifecycle().value,
                        onTemaGelapChange = container.tema::setGelap,
                        systemNotificationsEnabled = systemNotificationsEnabled,
                        onSystemNotificationsEnabledChange =
                            container.systemNotificationSettings::setEnabled,
                        chatNotificationsEnabled = chatNotificationsEnabled,
                        onChatNotificationsEnabledChange =
                            container.systemNotificationSettings::setChatEnabled,
                        pengumumanPopupAktif = denganPenundaanHariIni(container),
                        onPengumumanPopupChange = container.pengaturanPengumuman::setAktif,
                        onOpenAdmin = { navController.navigate(KetemuRoutes.ADMIN) },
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

                // ================= Panel Admin & Satpam (satu rute) =================
                // Sejak konsolidasi panel (db/0053): semua fitur panel hidup di
                // AdminPanelScreen dengan bilah tab datar + hub bertab.
                composable(
                    route = KetemuRoutes.ADMIN,
                    enterTransition = { pushEnter },
                    exitTransition = { pushExit },
                    popEnterTransition = { pushPopEnter },
                    popExitTransition = { pushPopExit }
                ) {
                    org.umn.application_ketemu.ui.feature.admin.AdminPanelScreen(
                        onExitPanel = { navController.popBackStack() },
                        onOpenReport = { reportId ->
                            navController.navigate(KetemuRoutes.reportDetail(reportId))
                        },
                        onOpenChatThread = { threadId ->
                            navController.navigate(KetemuRoutes.conversation(threadId))
                        },
                        onOpenChatReport = { reportId ->
                            scope.launch {
                                val conversationId =
                                    container.chatRepository.startConversation(reportId)
                                if (conversationId != null) {
                                    navController.navigate(KetemuRoutes.conversation(conversationId))
                                }
                            }
                        }
                    )
                }

                // Jalur B (kunci staf) sudah dihapus: peran STAFF kini diatur
                // langsung ADMIN dari layar Pengguna; satpam memakai kode satpam.
            }
        }
    }
}

/** Ruang di atas dock untuk tombol aksi tengah ("Lapor") yang menonjol ke atas. */
private val DOCK_TOP_ROOM = 28.dp

/**
 * Bottom bar aplikasi utama bergaya "Floating Capsule Dock" (mockup FigCraft
 * `design/navbar`): kapsul mengambang dengan 4 tab (ikon + label) dan tombol
 * aksi tengah "Lapor" 48dp yang duduk di atas dock.
 */
@Composable
private fun KetemuBottomBar(
    currentRoute: String?,
    unreadChatCount: Int,
    onNavigate: (String) -> Unit,
    onScanClick: () -> Unit
) {
    val dockColors = rememberDockColors()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                start = DOCK_SIDE_MARGIN,
                end = DOCK_SIDE_MARGIN,
                top = DOCK_TOP_ROOM,
                bottom = DOCK_BOTTOM_MARGIN
            )
    ) {
        DockContainer(modifier = Modifier.align(Alignment.BottomCenter)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockTabItem(
                    selected = currentRoute == KetemuRoutes.HOME,
                    onClick = { onNavigate(KetemuRoutes.HOME) },
                    label = stringResource(R.string.nav_home),
                    modifier = Modifier.weight(1f)
                ) { tint ->
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DockTabItem(
                    selected = currentRoute == KetemuRoutes.MY_REPORTS,
                    onClick = { onNavigate(KetemuRoutes.MY_REPORTS) },
                    label = stringResource(R.string.nav_my_reports),
                    modifier = Modifier.weight(1f)
                ) { tint ->
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.List,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                // Slot tengah: hanya label "Lapor"; lingkaran kamera digambar
                // DockHeroButton di atas dock agar menonjol seperti mockup.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Text(
                        text = stringResource(R.string.nav_report),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = dockColors.active,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(top = 40.dp)
                    )
                }
                DockTabItem(
                    selected = currentRoute == KetemuRoutes.MESSAGE,
                    onClick = { onNavigate(KetemuRoutes.MESSAGE) },
                    label = stringResource(R.string.nav_message),
                    badgeCount = unreadChatCount,
                    modifier = Modifier.weight(1f)
                ) { tint ->
                    Icon(
                        painter = painterResource(R.drawable.ic_chat),
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DockTabItem(
                    selected = currentRoute == KetemuRoutes.PROFILE,
                    onClick = { onNavigate(KetemuRoutes.PROFILE) },
                    label = stringResource(R.string.nav_profile),
                    modifier = Modifier.weight(1f)
                ) { tint ->
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        DockHeroButton(
            onClick = onScanClick,
            contentDescription = stringResource(R.string.nav_scan),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-DOCK_TOP_ROOM))
        ) { tint ->
            Icon(
                painter = painterResource(R.drawable.ic_camera),
                contentDescription = stringResource(R.string.nav_scan),
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
        }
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
 * Rute yang tidak menampilkan bilah navigasi utama: panel Admin/Satpam,
 * formulir Buat Laporan (Hilang & Temu), dan layar percakapan chat.
 * Ketiganya sudah punya navigasi/pintu keluar sendiri di bagian atas layar.
 */
private fun String?.isBottomBarHidden(): Boolean =
    isPanelRoute() ||
        this?.startsWith("create_report") == true ||
        this?.startsWith("conversation") == true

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
