package org.umn.application_ketemu.ui.di

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import org.umn.application_ketemu.data.AppContainer
import org.umn.application_ketemu.ui.MainViewModel
import org.umn.application_ketemu.ui.feature.admin.AdminAuditViewModel
import org.umn.application_ketemu.ui.feature.admin.AdminClaimsViewModel
import org.umn.application_ketemu.ui.feature.admin.AdminDashboardViewModel
import org.umn.application_ketemu.ui.feature.admin.AdminModerationViewModel
import org.umn.application_ketemu.ui.feature.admin.AdminKeysViewModel
import org.umn.application_ketemu.ui.feature.profile.StaffKeyViewModel
import org.umn.application_ketemu.ui.feature.admin.AdminUsersViewModel
import org.umn.application_ketemu.ui.feature.auth.ForgotPasswordViewModel
import org.umn.application_ketemu.ui.feature.auth.LoginViewModel
import org.umn.application_ketemu.ui.feature.auth.RegisterViewModel
import org.umn.application_ketemu.ui.feature.create.CreateReportViewModel
import org.umn.application_ketemu.ui.feature.detail.ReportDetailViewModel
import org.umn.application_ketemu.ui.feature.home.HomeViewModel
import org.umn.application_ketemu.ui.feature.message.ConversationViewModel
import org.umn.application_ketemu.ui.feature.message.MessagesViewModel
import org.umn.application_ketemu.ui.feature.myreports.MyReportsViewModel
import org.umn.application_ketemu.ui.feature.notification.NotificationsViewModel

/**
 * Kumpulan factory ViewModel (penyediaan dependensi manual).
 *
 * Dikumpulkan di satu berkas agar alur dependensi mudah diaudit penguji:
 * ViewModel -> Repository -> sumber data.
 *
 * Saat Hilt dipasang (M0-Backend), berkas ini digantikan oleh @Module +
 * @HiltViewModel, dan setiap ViewModel menerima dependensinya lewat constructor
 * injection — pemanggilan di layer navigasi tetap sama bentuknya.
 */
fun mainViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            MainViewModel(
                networkMonitor = container.networkMonitor,
                reportRepository = container.reportRepository,
                session = container.session
            )
        }
    }

fun loginViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            LoginViewModel(
                session = container.session,
                authRepository = container.authRepository,
                kredensial = container.kredensialTersimpan
            )
        }
    }

fun serahTerimaViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            org.umn.application_ketemu.ui.feature.admin.SerahTerimaViewModel(
                claimRepository = container.claimRepository
            )
        }
    }

fun pengumumanViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            org.umn.application_ketemu.ui.feature.admin.PengumumanViewModel(
                repository = container.pengumumanRepository,
                session = container.session
            )
        }
    }

fun pengaturanViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            org.umn.application_ketemu.ui.feature.admin.PengaturanViewModel(
                repository = container.pengaturanRepository,
                session = container.session
            )
        }
    }

fun satpamShiftViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            org.umn.application_ketemu.ui.feature.admin.SatpamShiftViewModel(
                masterOpsi = container.masterOpsiRepository,
                userRepository = container.userRepository,
                session = container.session
            )
        }
    }

fun adminMasterViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            org.umn.application_ketemu.ui.feature.admin.AdminMasterViewModel(
                repository = container.masterOpsiRepository,
                session = container.session
            )
        }
    }

fun registerViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            RegisterViewModel(
                session = container.session,
                authRepository = container.authRepository,
                masterOpsi = container.masterOpsiRepository
            )
        }
    }

fun forgotPasswordViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            ForgotPasswordViewModel(authRepository = container.authRepository)
        }
    }

fun homeViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            HomeViewModel(
                reportRepository = container.reportRepository,
                networkMonitor = container.networkMonitor,
                session = container.session,
                notificationRepository = container.notificationRepository,
                hitungVektorFoto = container.hitungVektorFoto,
                kategoriRepository = container.kategoriRepository,
                pengumumanRepository = container.pengumumanRepository
            )
        }
    }

fun myReportsViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            MyReportsViewModel(
                reportRepository = container.reportRepository,
                session = container.session
            )
        }
    }

fun createReportViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            CreateReportViewModel(
                reportRepository = container.reportRepository,
                networkMonitor = container.networkMonitor,
                session = container.session,
                notificationRepository = container.notificationRepository,
                // Tanpa ini foto laporan tersimpan sebagai URI galeri perangkat
                // sendiri (content://), sehingga perangkat lain tidak bisa melihatnya.
                unggahFoto = container.unggahFotoLaporan,
                hitungVektorFoto = container.hitungVektorFoto,
                kategoriRepository = container.kategoriRepository,
                lokasiRepository = container.lokasiRepository
            )
        }
    }

fun reportDetailViewModelFactory(
    container: AppContainer,
    reportId: String
): ViewModelProvider.Factory = viewModelFactory {
    initializer {
        ReportDetailViewModel(
            reportRepository = container.reportRepository,
            matchRepository = container.matchRepository,
            claimRepository = container.claimRepository,
            resolusiRepository = container.resolusiRepository,
            session = container.session,
            reportId = reportId
        )
    }
}

fun messagesViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            MessagesViewModel(chatRepository = container.chatRepository)
        }
    }

fun conversationViewModelFactory(
    container: AppContainer,
    conversationId: String
): ViewModelProvider.Factory = viewModelFactory {
    initializer {
        ConversationViewModel(
            chatRepository = container.chatRepository,
            conversationId = conversationId
        )
    }
}

/** Panel admin: dashboard ringkasan. */
fun adminDashboardViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            AdminDashboardViewModel(
                reportRepository = container.reportRepository,
                claimRepository = container.claimRepository,
                auditLogRepository = container.auditLogRepository,
                session = container.session
            )
        }
    }

/** Halaman daftar pengumuman untuk pengguna biasa. */
fun pengumumanUserViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            org.umn.application_ketemu.ui.feature.pengumuman.PengumumanUserViewModel(
                repository = container.pengumumanRepository,
                session = container.session
            )
        }
    }

/** Panel admin: kategori barang yang dipakai formulir laporan. */
/** Panel admin: master lokasi + usulan (db/0042). */
fun adminLokasiViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            org.umn.application_ketemu.ui.feature.admin.AdminLokasiViewModel(
                repository = container.lokasiRepository,
                session = container.session
            )
        }
    }

/** Panel admin: antrean verifikasi "barang sudah ketemu" (db/0041). */
fun adminResolusiViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            org.umn.application_ketemu.ui.feature.admin.AdminResolusiViewModel(
                repository = container.resolusiRepository,
                session = container.session
            )
        }
    }

fun adminKategoriViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            org.umn.application_ketemu.ui.feature.admin.AdminKategoriViewModel(
                repository = container.kategoriRepository,
                session = container.session
            )
        }
    }

/** Panel admin: statistik tingkat pengembalian. */
fun adminPengembalianViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            org.umn.application_ketemu.ui.feature.admin.AdminPengembalianViewModel(
                reportRepository = container.reportRepository,
                claimRepository = container.claimRepository,
                userRepository = container.userRepository,
                session = container.session
            )
        }
    }

/** Panel admin: antrean moderasi laporan. */
fun adminArsipViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            org.umn.application_ketemu.ui.feature.admin.AdminArsipViewModel(
                reportRepository = container.reportRepository,
                session = container.session
            )
        }
    }

fun adminModerationViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            AdminModerationViewModel(
                reportRepository = container.reportRepository,
                auditLogRepository = container.auditLogRepository,
                notificationRepository = container.notificationRepository,
                session = container.session
            )
        }
    }

/** Panel admin: keputusan klaim. */
fun adminClaimsViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            AdminClaimsViewModel(
                claimRepository = container.claimRepository,
                reportRepository = container.reportRepository,
                auditLogRepository = container.auditLogRepository,
                notificationRepository = container.notificationRepository,
                session = container.session
            )
        }
    }

/** Kotak masuk notifikasi (Beranda -> lonceng). */
fun notificationsViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            NotificationsViewModel(
                notificationRepository = container.notificationRepository,
                session = container.session
            )
        }
    }

/** Panel admin: log aktivitas. */
fun adminAuditViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            AdminAuditViewModel(
                auditLogRepository = container.auditLogRepository,
                session = container.session
            )
        }
    }

/** Panel admin: daftar & manajemen akun (aksi tulis hanya untuk ADMIN). */
fun adminUsersViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            AdminUsersViewModel(
                userRepository = container.userRepository,
                staffKeyRepository = container.staffKeyRepository,
                chatRepository = container.chatRepository,
                session = container.session
            )
        }
    }

/** Panel admin: daftar kunci staf (undangan sekali pakai). */
fun adminKeysViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            AdminKeysViewModel(
                staffKeyRepository = container.staffKeyRepository,
                session = container.session
            )
        }
    }

/** Layar Akun: penebusan kunci staf oleh pengguna biasa. */
fun staffKeyViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            StaffKeyViewModel(
                staffKeyRepository = container.staffKeyRepository,
                session = container.session
            )
        }
    }

/** Layar Akun: ubah nomor HP & kata sandi milik sendiri. */
fun profileViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            org.umn.application_ketemu.ui.feature.profile.ProfileViewModel(
                authRepository = container.authRepository,
                userRepository = container.userRepository,
                session = container.session
            )
        }
    }
