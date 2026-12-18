package org.umn.application_ketemu.data

import org.umn.application_ketemu.data.repository.PendingChatStore

import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.umn.application_ketemu.data.auth.HasilPemulihanSesi

import kotlinx.coroutines.SupervisorJob

import kotlinx.coroutines.Dispatchers

import kotlinx.coroutines.CoroutineScope

import android.content.Context
import org.umn.application_ketemu.core.network.NetworkMonitor
import org.umn.application_ketemu.core.notification.AndroidSystemNotifier
import org.umn.application_ketemu.core.notification.NotificationTapRequests
import org.umn.application_ketemu.core.notification.SharedPreferencesSystemNotificationSettings
import org.umn.application_ketemu.core.notification.SystemNotificationSettings
import org.umn.application_ketemu.core.notification.SystemNotifier
import org.umn.application_ketemu.core.visual.VektorFoto
import org.umn.application_ketemu.data.remote.ReportPhotoUploader
import org.umn.application_ketemu.data.auth.FallbackAuthRepository
import org.umn.application_ketemu.data.auth.LocalAuthRepository
import org.umn.application_ketemu.data.auth.SupabaseAuthRepository
import org.umn.application_ketemu.data.remote.SupabaseAuditLogRepository
import org.umn.application_ketemu.data.remote.SupabaseClaimRepository
import org.umn.application_ketemu.data.remote.SupabaseLokasiRepository
import org.umn.application_ketemu.data.remote.SupabaseResolusiRepository
import org.umn.application_ketemu.data.remote.SupabaseMatchRepository
import org.umn.application_ketemu.data.remote.SupabaseNotificationRepository
import org.umn.application_ketemu.data.remote.SupabaseMasterOpsiRepository
import org.umn.application_ketemu.data.remote.SupabaseProvider
import org.umn.application_ketemu.data.repository.MasterOpsiLokal
import org.umn.application_ketemu.data.local.KetemuDatabase
import org.umn.application_ketemu.data.repository.RoomReportRepository
import org.umn.application_ketemu.data.remote.SupabaseChatRepository
import kotlinx.coroutines.flow.distinctUntilChanged
import org.umn.application_ketemu.data.remote.SupabaseKodeSatpamRepository
import org.umn.application_ketemu.data.remote.SupabaseUserRepository
import org.umn.application_ketemu.data.repository.InMemoryAuditLogRepository
import org.umn.application_ketemu.data.repository.InMemoryClaimRepository
import org.umn.application_ketemu.data.repository.InMemoryConversationRepository
import org.umn.application_ketemu.data.repository.InMemoryMatchRepository
import org.umn.application_ketemu.data.repository.InMemoryNotificationRepository
import org.umn.application_ketemu.data.repository.InMemoryReportRepository
import org.umn.application_ketemu.data.repository.InMemoryChatRepository
import org.umn.application_ketemu.domain.repository.InMemoryKodeSatpamRepository
import org.umn.application_ketemu.data.repository.InMemoryUserRepository
import org.umn.application_ketemu.data.repository.SystemNotifyingNotificationRepository
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.repository.AuditLogRepository
import org.umn.application_ketemu.domain.repository.AuthRepository
import org.umn.application_ketemu.domain.repository.ClaimRepository
import org.umn.application_ketemu.domain.repository.ConversationRepository
import org.umn.application_ketemu.domain.repository.MatchRepository
import org.umn.application_ketemu.domain.repository.NotificationRepository
import org.umn.application_ketemu.domain.repository.MasterOpsiRepository
import org.umn.application_ketemu.domain.repository.LokasiLokal
import org.umn.application_ketemu.domain.repository.LokasiRepository
import org.umn.application_ketemu.domain.repository.ReportRepository
import org.umn.application_ketemu.domain.repository.ResolusiRepository
import org.umn.application_ketemu.domain.repository.ResolusiMemori
import org.umn.application_ketemu.domain.repository.ChatRepository
import org.umn.application_ketemu.domain.repository.KodeSatpamRepository
import org.umn.application_ketemu.domain.repository.UserRepository

/** Jeda polling status akun aktif (verifikasi/peran/blokir) dari server. */
private const val STATUS_AKUN_POLL_MS = 5_000L

/**
 * Wadah dependensi aplikasi (pengganti sementara Dependency Injection).
 *
 * Pada fase M0-Backend akan diubah memakai Hilt (@HiltAndroidApp + @Module),
 * sehingga kelas ini tidak lagi diperlukan. Struktur ketergantungannya sudah
 * disusun sama seperti rencana versi Hilt agar perpindahannya murni mekanis.
 */
class AppContainer(context: Context) {

    /** Pilihan tema terang/gelap yang bertahan di perangkat. */
    val tema = org.umn.application_ketemu.core.pref.PengaturanTema(context)

    /** Sakelar pop-up pengumuman + penanda "sudah pernah tampil" per akun. */
    val pengaturanPengumuman =
        org.umn.application_ketemu.core.pref.PengaturanPengumuman(context)

    /** Pencatat idle untuk auto-logout setelah aplikasi ditinggal. */
    val idleSesi = org.umn.application_ketemu.core.sesi.IdleSesi(context)

    /** Penyimpan "Ingat saya" (email + sandi terenkripsi Keystore). */
    val kredensialTersimpan =
        org.umn.application_ketemu.core.pref.KredensialTersimpan(context)

    /**
     * Penghitung sidik rupa foto untuk fitur "Lens" (db/0032).
     *
     * Berbentuk lambda agar lapisan UI tidak perlu memegang Context sekaligus
     * memudahkan pengujian: di unit test cukup diberi lambda palsu yang
     * mengembalikan vektor tetap.
     */
    val hitungVektorFoto: suspend (String) -> FloatArray? = { uri ->
        VektorFoto.hitung(context, uri)
    }

    /**
     * Mengunggah foto laporan ke Supabase Storage dan mengembalikan URL publiknya.
     *
     * Berbentuk lambda dengan alasan yang sama seperti [hitungVektorFoto]:
     * lapisan UI tidak memegang Context dan mudah diganti di unit test.
     * Mengembalikan null bila unggahan gagal, sehingga pemanggil dapat jatuh
     * kembali ke URI asal.
     */
    val unggahFotoLaporan: suspend (String) -> String? = { uri ->
        ReportPhotoUploader.unggah(context, uri)
    }

    /**
     * Mengunggah foto bukti kepemilikan klaim ke bucket privat `klaim-bukti`
     * dan mengembalikan path-nya (bukan URL) — db/0051.
     */
    val unggahBuktiKlaim: suspend (String) -> String? = { uri ->
        org.umn.application_ketemu.data.remote.BuktiKlaimUploader.unggah(context, uri)
    }

    /**
     * Mengunggah foto bukti pengajuan "barang sudah ketemu" ke bucket privat
     * `resolusi-bukti` dan mengembalikan path-nya (db/0060).
     */
    val unggahBuktiResolusi: suspend (String) -> String? = { uri ->
        org.umn.application_ketemu.data.remote.BuktiResolusiUploader.unggah(context, uri)
    }

    /**
     * Sesi pengguna aktif.
     *
     * Diletakkan paling atas karena dipakai dekorator notifikasi di bawah
     * (urutan inisialisasi properti Kotlin mengikuti urutan penulisan).
     */
    val session: SessionStore = SessionStore()

    /**
     * Sakelar "notifikasi luar aplikasi" yang diatur pengguna di halaman Akun.
     *
     * Bawaannya aktif; pilihan disimpan di SharedPreferences sehingga bertahan
     * setelah aplikasi ditutup. Dekorator notifikasi di bawah membaca sakelar ini.
     */
    val systemNotificationSettings: SystemNotificationSettings =
        SharedPreferencesSystemNotificationSettings(context)

    /**
     * Pengirim notifikasi panel sistem (di luar aplikasi).
     *
     * Kabar in-app tetap disimpan oleh [notificationRepository]; kelas ini
     * memunculkan salinannya di notification tray Android.
     */
    val systemNotifier: SystemNotifier = AndroidSystemNotifier(context)

    /**
     * Permintaan membuka kotak masuk dari ketukan kartu notifikasi panel sistem.
     * Diisi MainActivity, dikonsumsi KetemuNavHost.
     */
    val notificationTapRequests: NotificationTapRequests = NotificationTapRequests()

    /**
     * Pemantau koneksi.
     *
     * Diletakkan SEBELUM [reportRepository] karena repositori Room memakainya
     * untuk memutuskan kapan antrean tulis dikirim (urutan inisialisasi
     * properti Kotlin mengikuti urutan penulisan; memakai properti yang belum
     * diinisialisasi menghasilkan null/NPE).
     */
    val networkMonitor: NetworkMonitor = NetworkMonitor(context)

    /**
     * Sumber data laporan.
     *
     * Supabase aktif -> Room menjadi sumber data UI, Supabase mengisi cache dan
     * menerima perubahan lewat antrean `outbox` (lihat [RoomReportRepository]).
     * Tanpa kunci -> data contoh in-memory seperti pada tahap UTS. Panel admin,
     * layar detail, dan laporan saya memakai interface yang sama sehingga tidak
     * perlu diubah.
     */
    val reportRepository: ReportRepository = if (SupabaseProvider.isConfigured) {
        RoomReportRepository(
            client = SupabaseProvider.client,
            db = KetemuDatabase.get(context),
            networkMonitor = networkMonitor,
            unggahFoto = unggahFotoLaporan
        )
    } else {
        InMemoryReportRepository(initialReports = emptyList())
    }

    /**
     * Pasangan laporan hilang <-> temuan (Tahap 2).
     *
     * Pencocokan dihitung server (`db/0018_auto_match.sql`): trigger mencatat
     * pasangan sekaligus mengirim notifikasi POSSIBLE_MATCH. Aplikasi hanya
     * membaca hasilnya untuk bagian "Mungkin barangmu" di halaman detail.
     * Tanpa Supabase, pasangan contoh dari [DummyData.matches] dipakai agar
     * bagian tersebut tetap bisa didemokan.
     */
    val matchRepository: MatchRepository = if (SupabaseProvider.isConfigured) {
        SupabaseMatchRepository(SupabaseProvider.client)
    } else {
        InMemoryMatchRepository()
    }

    /** Data percakapan (dummy) - sumber layar Pesan & layar Percakapan. */
    val conversationRepository: ConversationRepository = InMemoryConversationRepository(
        initialThreads = emptyList(),
        initialMessages = emptyList()
    )

    /**
     * Kotak masuk notifikasi (lonceng Beranda + layar Notifikasi).
     *
     * Tanpa Supabase, notifikasi contoh disemai agar badge langsung terlihat
     * saat demo. Dengan Supabase, baris dibaca dari tabel `notifications`
     * (db/0016) dan RLS menentukan milik siapa notifikasi itu.
     *
     * Dibungkus [SystemNotifyingNotificationRepository] supaya kabar baru juga
     * tampil di panel sistem Android (di luar aplikasi), dengan aturan yang sama
     * seperti kotak masuk: hanya milik pengguna aktif dan belum dibaca.
     */
    val notificationRepository: NotificationRepository = SystemNotifyingNotificationRepository(
        delegate = if (SupabaseProvider.isConfigured) {
            SupabaseNotificationRepository(SupabaseProvider.client)
        } else {
            InMemoryNotificationRepository()
        },
        session = session,
        notifier = systemNotifier,
        settings = systemNotificationSettings
    )

    /** Pengajuan klaim + antrean keputusan moderator. */
    val claimRepository: ClaimRepository = if (SupabaseProvider.isConfigured) {
        SupabaseClaimRepository(SupabaseProvider.client)
    } else {
        InMemoryClaimRepository()
    }

    /** Master lokasi kampus + usulan lokasi (db/0042). */
    val lokasiRepository: LokasiRepository = if (SupabaseProvider.isConfigured) {
        SupabaseLokasiRepository(SupabaseProvider.client)
    } else {
        LokasiLokal()
    }

    /** Pengajuan "barang sudah ketemu" + antrean verifikasi petugas (db/0041). */
    val resolusiRepository: ResolusiRepository = if (SupabaseProvider.isConfigured) {
        SupabaseResolusiRepository(SupabaseProvider.client)
    } else {
        ResolusiMemori()
    }

    /** Log aktivitas moderator (append-only). */
    val auditLogRepository: AuditLogRepository = if (SupabaseProvider.isConfigured) {
        SupabaseAuditLogRepository(SupabaseProvider.client)
    } else {
        InMemoryAuditLogRepository()
    }

    /**
     * Manajemen akun (khusus ADMIN): ubah peran, verifikasi, blokir.
     *
     * Tanpa Supabase, daftar akun diisi akun contoh supaya alur kerja admin
     * tetap bisa diperagakan di kelas.
     */
    val userRepository: UserRepository = if (SupabaseProvider.isConfigured) {
        SupabaseUserRepository(SupabaseProvider.client)
    } else {
        InMemoryUserRepository(emptyList())
    }

    /** Pengirim notifikasi chat panel sistem; dipakai pemantau pesan masuk. */
    val chatNotifier: org.umn.application_ketemu.core.notification.ChatNotifier =
        org.umn.application_ketemu.core.notification.AndroidChatNotifier(
            context,
            systemNotificationSettings,
            notificationTapRequests
        )

    /** Percakapan per laporan (db/0019). Realtime layar + pemantau pesan masuk. */
    private val pendingChatStore = PendingChatStore(context)

    val chatRepository: ChatRepository = if (SupabaseProvider.isConfigured) {
        SupabaseChatRepository(
            SupabaseProvider.client,
            pendingChatStore,
            java.io.File(context.filesDir, "chat_outbox"),
            chatNotifier = chatNotifier
        )
    } else {
        InMemoryChatRepository()
    }

    /** Kode satpam (kuota 10 slot) — dibaca penuh hanya oleh ADMIN. */
    val kodeSatpamRepository: KodeSatpamRepository = if (SupabaseProvider.isConfigured) {
        SupabaseKodeSatpamRepository(SupabaseProvider.client)
    } else {
        InMemoryKodeSatpamRepository()
    }

    /**
     * Data master pilihan identitas (fakultas / unit kerja / pos satpam).
     *
     * Dibaca dari tabel `master_opsi` supaya admin bisa menambah, mengubah, dan
     * menghapus pilihan tanpa membangun ulang aplikasi. Saat Supabase belum
     * dikonfigurasi (mode lokal), dipakai daftar bawaan di [MasterOpsiLokal].
     */
    val masterOpsiRepository: MasterOpsiRepository = if (SupabaseProvider.isConfigured) {
        SupabaseMasterOpsiRepository(SupabaseProvider.client)
    } else {
        MasterOpsiLokal()
    }

    /**
     * Kategori barang (tabel `categories`), dikelola admin di panel.
     *
     * Laporan menyimpan `category_id` sebagai teks sehingga kategori baru tidak
     * memerlukan perubahan skema; [KategoriStore] menyimpan salinan nama untuk
     * dipakai kartu & filter.
     */
    val kategoriRepository: org.umn.application_ketemu.domain.repository.KategoriRepository =
        if (SupabaseProvider.isConfigured) {
            org.umn.application_ketemu.data.remote.SupabaseKategoriRepository(SupabaseProvider.client)
        } else {
            org.umn.application_ketemu.data.repository.KategoriLokal()
        }

    /** Pengumuman kampus (tabel announcements). */
    val pengumumanRepository: org.umn.application_ketemu.domain.repository.PengumumanRepository =
        if (SupabaseProvider.isConfigured) {
            org.umn.application_ketemu.data.remote.SupabasePengumumanRepository(SupabaseProvider.client)
        } else {
            org.umn.application_ketemu.domain.repository.PengumumanMemori()
        }

    /** Pengaturan aplikasi (jam pos, SLA, ambang mengendap, teks S&K). */
    val pengaturanRepository: org.umn.application_ketemu.domain.repository.PengaturanRepository =
        if (SupabaseProvider.isConfigured) {
            org.umn.application_ketemu.data.remote.SupabasePengaturanRepository(SupabaseProvider.client)
        } else {
            org.umn.application_ketemu.domain.repository.PengaturanMemori()
        }

    /**
     * Autentikasi.
     *
     * Bila `local.properties` berisi SUPABASE_URL + kunci publishable, aplikasi
     * memakai Supabase Auth sungguhan; akun demo lokal tetap tersedia sebagai
     * cadangan agar demo kelas tidak bergantung jaringan. Tanpa kunci, seluruh
     * autentikasi berjalan lokal (mode UTS).
     */
    val authRepository: AuthRepository = if (SupabaseProvider.isConfigured) {
        // Supabase aktif = login WAJIB lewat Supabase. Cadangan lokal hanya
        // dipakai bila Supabase memang tidak dikonfigurasi; kalau tidak, login
        // akan tampak "berhasil" tetapi tanpa JWT sehingga semua data hilang.
        SupabaseAuthRepository(SupabaseProvider.client)
    } else {
        LocalAuthRepository()
    }

    /** Apakah project Supabase sudah dikonfigurasi pada build ini. */
    /**
     * Begitu jaringan kembali, pesan yang tertahan di outbox dikirim ulang
     * otomatis — tanpa pengguna harus membuka layar percakapan.
     */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        // Pulihkan sesi Supabase yang tersimpan agar tidak perlu login ulang.
        appScope.launch {
            runCatching {
                when (val hasil = (authRepository as? SupabaseAuthRepository)?.restoreSession()) {
                    is HasilPemulihanSesi.Diblokir -> {
                        // Akun diblokir admin: jangan pulihkan sesi, tampilkan
                        // layar blokir beserta alasannya (bukan hanya di login).
                        android.util.Log.i("Auth", "sesi tersimpan diblokir admin")
                        runCatching { authRepository.signOut() }
                        idleSesi.lupakan()
                        session.tandaiDiblokir(hasil.alasan)
                    }
                    is HasilPemulihanSesi.Aktif -> {
                        val profil = hasil.profil
                        // Aplikasi ditinggal lebih lama dari batas admin: jangan
                        // pulihkan sesi, langsung minta masuk lagi.
                        if (idleSesi.kedaluwarsa()) {
                            android.util.Log.i("Auth", "sesi kedaluwarsa karena idle")
                            runCatching { authRepository.signOut() }
                            idleSesi.lupakan()
                        } else {
                            session.signIn(profil)
                            android.util.Log.i("Auth", "sesi dipulihkan: " + profil.email)
                            // Antrean hanya bisa dikirim setelah sesi tersedia; tanpa ini
                            // pesan/gambar tertunda menunggu sampai jaringan berubah.
                            runCatching { chatRepository.flushPending() }
                            android.util.Log.i("Chat", "antrean dikirim setelah sesi dipulihkan")
                        }
                    }
                    else -> Unit
                }
            }.onFailure {
                android.util.Log.w("Auth", "pemulihan sesi gagal: " + it.message)
            }
            session.markRestored()
        }

        // Pantau status akun aktif (verifikasi, peran, blokir) selama aplikasi
        // hidup. Perubahan dari Panel Admin — cabut/aktifkan verifikasi, blokir,
        // ubah peran — langsung berlaku di perangkat ini tanpa restart/relogin.
        appScope.launch {
            while (isActive) {
                delay(STATUS_AKUN_POLL_MS)
                if (!session.isLoggedIn.value) continue
                val status = runCatching { authRepository.cekStatusAkun() }.getOrNull() ?: continue
                if (status.isBanned) {
                    android.util.Log.i("Auth", "akun diblokir admin saat aktif — keluar paksa")
                    runCatching { authRepository.signOut() }
                    idleSesi.lupakan()
                    session.tandaiDiblokir(status.bannedReason)
                } else {
                    session.perbaruiStatusAkun(status.isVerified, status.role)
                }
            }
        }

        // Cache batas idle dari app_settings supaya pemeriksaan berikutnya
        // tidak bergantung jaringan.
        appScope.launch {
            runCatching { pengaturanRepository.muat() }.getOrNull()?.let { pengaturan ->
                idleSesi.simpanBatas(pengaturan.idleLogoutMenit)
            }
        }

        appScope.launch {
            networkMonitor.isOnline.collect { online ->
                if (online) runCatching { chatRepository.flushPending() }
            }
        }

        // Pantau pesan chat masuk selama proses aplikasi hidup (termasuk saat
        // aplikasi di latar belakang) untuk memunculkan notifikasi sistem.
        // Dimulai setelah sesi pulih/login dan dilepas saat keluar.
        appScope.launch {
            kotlinx.coroutines.flow.combine(
                session.isLoggedIn,
                session.currentUser
            ) { masuk, pengguna -> if (masuk) pengguna.id else null }
                .distinctUntilChanged()
                .collect { userId ->
                    val repo = chatRepository as? SupabaseChatRepository ?: return@collect
                    if (userId.isNullOrBlank()) {
                        repo.stopInboxWatch()
                    } else {
                        runCatching { repo.startInboxWatch(userId) }
                            .onFailure {
                                android.util.Log.w("Chat", "pemantau chat gagal: " + it.message)
                            }
                    }
                }
        }
    }

    fun supabaseConfigured(): Boolean = SupabaseProvider.isConfigured
}
