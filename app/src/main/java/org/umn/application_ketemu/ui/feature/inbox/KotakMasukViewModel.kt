package org.umn.application_ketemu.ui.feature.inbox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.umn.application_ketemu.core.pref.PengaturanPengumuman
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.AppNotification
import org.umn.application_ketemu.domain.model.Pengumuman
import org.umn.application_ketemu.domain.model.jumlahBelumDilihat
import org.umn.application_ketemu.domain.model.pengumumanTayang
import org.umn.application_ketemu.domain.model.visibleTo
import org.umn.application_ketemu.domain.repository.NotificationRepository
import org.umn.application_ketemu.domain.repository.PengumumanRepository

/**
 * Isi layar Kotak Masuk yang menggabungkan dua jenis kabar berbeda:
 *
 *  - [notifications]: pesan transaksional personal (laporan, klaim, temuan baru)
 *    dari tabel `notifications`, masing-masing punya status baca di server.
 *  - [pengumuman]: siaran resmi admin dari tabel `announcements` sesuai sasaran
 *    peran/fakultas; status "sudah dilihat" hanya penanda lokal per pengguna
 *    (SharedPreferences lewat [PengaturanPengumuman]).
 */
data class KotakMasukUiState(
    val notifications: List<AppNotification> = emptyList(),
    val unreadNotif: Int = 0,
    val pengumuman: List<Pengumuman> = emptyList(),
    val dilihatIds: Set<String> = emptySet(),
    val belumDilihat: Int = 0,
    val memuatNotif: Boolean = true,
    val memuatPengumuman: Boolean = true
) {
    val notifKosong: Boolean get() = !memuatNotif && notifications.isEmpty()
    val pengumumanKosong: Boolean get() = !memuatPengumuman && pengumuman.isEmpty()
}

/**
 * ViewModel layar Kotak Masuk (Notifikasi + Pengumuman dalam dua tab).
 *
 * Pengumuman diambil ulang tiap [PENGUMUMAN_INBOX_REFRESH_MS] selama layar
 * hidup supaya pengumuman baru/suntingan admin langsung tampak tanpa restart.
 * Notifikasi sudah reaktif lewat [NotificationRepository.observeNotifications]
 * (Realtime + polling).
 */
class KotakMasukViewModel(
    private val notificationRepository: NotificationRepository,
    private val pengumumanRepository: PengumumanRepository,
    private val session: SessionStore,
    private val pengaturanPengumuman: PengaturanPengumuman
) : ViewModel() {

    private val currentUser = session.currentUser
    private val pengumumanMentah = MutableStateFlow<List<Pengumuman>>(emptyList())
    private val pengumumanDibaca = MutableStateFlow<Set<String>>(emptySet())
    private val pengumumanSiap = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            while (isActive) {
                runCatching { pengumumanRepository.daftar() }
                    .getOrNull()
                    ?.let {
                        pengumumanMentah.value = it
                        pengumumanSiap.value = true
                    }
                runCatching { pengumumanRepository.daftarSudahDibaca() }
                    .getOrNull()
                    ?.let { pengumumanDibaca.value = it }
                delay(PENGUMUMAN_INBOX_REFRESH_MS)
            }
        }
    }

    val uiState: StateFlow<KotakMasukUiState> = combine(
        currentUser,
        notificationRepository.observeNotifications(),
        pengumumanMentah,
        pengumumanDibaca,
        pengumumanSiap
    ) { user, semuaNotif, mentah, dibaca, siap ->
        val notif = semuaNotif.visibleTo(user.id)
        val daftar = pengumumanTayang(mentah, user.role.name, user.fakultas, userId = user.id)
        KotakMasukUiState(
            notifications = notif,
            unreadNotif = notif.count { !it.isRead },
            pengumuman = daftar,
            dilihatIds = dibaca,
            belumDilihat = jumlahBelumDilihat(daftar, dibaca),
            memuatNotif = false,
            memuatPengumuman = !siap
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), KotakMasukUiState())

    /** Menandai satu notifikasi sudah dibaca (server `notifications.is_read` + cache lokal). */
    fun tandaiNotifDibaca(notificationId: String) {
        viewModelScope.launch { notificationRepository.markRead(notificationId) }
    }

    /**
     * Menandai satu pengumuman sudah dibaca:
     *  1. optimistis menambah id ke daftar dibaca agar UI langsung berubah;
     *  2. simpan ke server lewat RPC `tandai_pengumuman_dibaca` (db/0057);
     *  3. penanda lokal `PengaturanPengumuman` ikut diperbarui supaya pop-up
     *     tidak muncul lagi untuk pengumuman yang sudah ditandai dibaca.
     *
     * Bila gagal (offline), perubahan optimistis dikembalikan.
     */
    fun tandaiPengumumanDibaca(pengumumanId: String) {
        viewModelScope.launch {
            val sebelum = pengumumanDibaca.value
            pengumumanDibaca.value = sebelum + pengumumanId
            val hasil = pengumumanRepository.tandaiDibaca(pengumumanId)
            if (hasil.isSuccess) {
                pengaturanPengumuman.tandaiDilihat(currentUser.value.id, pengumumanId)
            } else {
                pengumumanDibaca.value = sebelum
            }
        }
    }
}

/** Jeda penyegaran pengumuman selama layar Kotak Masuk terbuka. */
private const val PENGUMUMAN_INBOX_REFRESH_MS = 10_000L
