package org.umn.application_ketemu.ui.feature.create

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.umn.application_ketemu.core.network.NetworkMonitor
import org.umn.application_ketemu.data.repository.KategoriLokal
import org.umn.application_ketemu.data.repository.KategoriStore
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.AppNotification
import org.umn.application_ketemu.domain.model.AppNotificationType
import org.umn.application_ketemu.domain.model.GeoPoint
import org.umn.application_ketemu.data.repository.LokasiStore
import org.umn.application_ketemu.domain.model.ItemType
import org.umn.application_ketemu.domain.model.LokasiBarang
import org.umn.application_ketemu.domain.model.KategoriBarang
import org.umn.application_ketemu.domain.model.PosLocation
import org.umn.application_ketemu.domain.model.Report
import org.umn.application_ketemu.domain.model.ReportStatus
import org.umn.application_ketemu.domain.model.SyncStatus
import org.umn.application_ketemu.domain.repository.KategoriRepository
import org.umn.application_ketemu.domain.repository.LokasiLokal
import org.umn.application_ketemu.domain.repository.LokasiRepository
import org.umn.application_ketemu.domain.repository.NotificationRepository
import org.umn.application_ketemu.domain.repository.ReportRepository
import java.util.UUID

/** Hasil simpan laporan, dipakai UI untuk menampilkan pesan yang tepat. */
data class SaveResult(
    val savedOffline: Boolean,
    val reportTitle: String
)

/**
 * Status pengiriman laporan untuk umpan balik layar.
 *
 * Dipisahkan dari [SaveResult] agar UI bisa membedakan "sedang diproses" dan
 * "gagal", dua keadaan yang tidak mungkin diwakili oleh hasil akhir saja.
 */
sealed interface SaveUiState {

    data object Idle : SaveUiState

    data object Saving : SaveUiState

    data class Success(val result: SaveResult) : SaveUiState

    /** Kegagalan penyimpanan; data formulir tetap ada sehingga bisa diulang. */
    data object Error : SaveUiState
}

/** Data formulir yang disimpan sementara agar tombol "Coba Lagi" bisa mengulang. */
private data class PendingReport(
    val type: ItemType,
    val title: String,
    val description: String,
    val category: String,
    val location: String,
    val coordinates: GeoPoint?,
    val pos: PosLocation?,
    val photoUri: String?
)

/**
 * ViewModel pembuatan laporan.
 *
 * Menegakkan dua aturan penting PRD:
 *  1. Laporan SELALU tersimpan lebih dulu secara lokal (tidak pernah gagal
 *     karena tidak ada internet).
 *  2. Status sinkronisasi ditentukan oleh kondisi jaringan saat menyimpan:
 *     online  -> SYNCED (dianggap sudah dikirim ke server)
 *     offline -> PENDING (menunggu WorkManager pada fase M4)
 */
class CreateReportViewModel(
    private val reportRepository: ReportRepository,
    private val notificationRepository: NotificationRepository,
    networkMonitor: NetworkMonitor,
    private val session: SessionStore,
    /**
     * Penghitung sidik rupa foto (fitur "Lens"). Disuntikkan sebagai lambda agar
     * ViewModel tidak memegang Context; `null` berarti fitur dimatikan.
     */
    private val hitungVektorFoto: (suspend (String) -> FloatArray?)? = null,
    /** Mengunggah foto laporan ke Storage; null = tanpa unggahan. */
    private val unggahFoto: (suspend (String) -> String?)? = null,
    /** Sumber daftar kategori (dikelola admin); kosong = pakai kategori bawaan. */
    private val kategoriRepository: KategoriRepository = KategoriLokal(),
    /** Sumber master lokasi (db/0042); usulan diteruskan ke admin. */
    private val lokasiRepository: LokasiRepository = LokasiLokal(),
) : ViewModel() {

    /** Kategori yang ditampilkan di formulir; ikut berubah bila admin menambah. */
    val kategori: StateFlow<List<KategoriBarang>> = KategoriStore.daftar

    /** Lokasi yang bisa dipilih di formulir; ikut berubah saat admin menambah. */
    val lokasi: StateFlow<List<LokasiBarang>> = LokasiStore.daftar

    init {
        viewModelScope.launch {
            KategoriStore.simpan(kategoriRepository.daftar())
            runCatching { LokasiStore.simpan(lokasiRepository.daftar()) }
        }
    }

    private val _lokasiInfo = MutableStateFlow<String?>(null)

    /** Pesan sekali tampil setelah mengusulkan lokasi baru. */
    val lokasiInfo: StateFlow<String?> = _lokasiInfo.asStateFlow()

    fun bersihkanLokasiInfo() {
        _lokasiInfo.value = null
    }

    /**
     * Mengusulkan lokasi baru. Tidak menambah lokasi langsung — usulan masuk
     * antrean admin (db/0042) supaya hanya admin yang menambah lokasi.
     */
    fun usulkanLokasi(nama: String, gedung: String) = viewModelScope.launch {
        runCatching {
            lokasiRepository.usulkan(nama.trim(), gedung)
        }.onSuccess { hasil ->
            _lokasiInfo.value = hasil.fold(
                onSuccess = { "Usulan terkirim. Admin akan meninjaunya." },
                onFailure = { galat ->
                    if (galat.message ==
                        org.umn.application_ketemu.data.remote.SupabaseLokasiRepository.MIGRASI_BELUM
                    ) {
                        "Fitur lokasi belum aktif. Jalankan db/0042_lokasi_kampus.sql di Supabase."
                    } else {
                        "Usulan gagal dikirim. Pastikan nama belum terdaftar."
                    }
                }
            )
        }.onFailure {
            _lokasiInfo.value = "Usulan gagal dikirim. Coba lagi."
        }
    }

    private val _saveState = MutableStateFlow<SaveUiState>(SaveUiState.Idle)
    val saveState: StateFlow<SaveUiState> = _saveState.asStateFlow()

    /** Disimpan sampai berhasil supaya kegagalan bisa dicoba ulang tanpa isi ulang. */
    private var pendingReport: PendingReport? = null

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun saveReport(
        type: ItemType,
        title: String,
        description: String,
        category: String,
        location: String,
        coordinates: GeoPoint?,
        pos: PosLocation?,
        photoUri: String?
    ) {
        if (title.isBlank() || location.isBlank()) return
        if (_saveState.value == SaveUiState.Saving ||
            _saveState.value is SaveUiState.Success
        ) {
            return
        }

        val input = PendingReport(
            type = type,
            title = title,
            description = description,
            category = category,
            location = location,
            coordinates = coordinates,
            pos = pos,
            photoUri = photoUri
        )
        pendingReport = input
        startSave(input)
    }

    /**
     * Mengulang pengiriman dengan isi formulir yang sama setelah gagal.
     * Formulir tidak perlu diisi ulang sehingga kesalahan jaringan sesaat
     * tidak menghilangkan data pengguna.
     */
    fun retryLastSave() {
        val input = pendingReport ?: return
        startSave(input)
    }

    /** Menutup dialog gagal dan kembali ke formulir tanpa menghapus isinya. */
    fun dismissSaveError() {
        if (_saveState.value is SaveUiState.Error) {
            _saveState.value = SaveUiState.Idle
        }
    }

    private fun startSave(input: PendingReport) {
        if (_saveState.value == SaveUiState.Saving ||
            _saveState.value is SaveUiState.Success
        ) {
            return
        }
        _saveState.value = SaveUiState.Saving

        viewModelScope.launch {
            val startedAt = System.currentTimeMillis()
            try {
                val online = isOnline.first()
                val now = System.currentTimeMillis()
                val owner = session.currentUser.value
                // Lapis kedua setelah tombol Beranda: deep link tetap ditolak.
                if ((owner.role == org.umn.application_ketemu.domain.model.UserRole.USER ||
                        owner.role == org.umn.application_ketemu.domain.model.UserRole.DOSEN) &&
                    !owner.isVerified
                ) {
                    _saveState.value = SaveUiState.Error
                    return@launch
                }

                // Foto diunggah lebih dulu: baris laporan harus menyimpan URL
                // https, bukan URI lokal HP yang tak terbaca perangkat lain.
                val fotoTerunggah = if (online && input.photoUri != null) {
                    unggahFoto?.invoke(input.photoUri) ?: input.photoUri
                } else {
                    input.photoUri
                }

                val report = Report(
                    // UUID dibuat di klien supaya pengiriman ulang bersifat idempoten.
                    id = UUID.randomUUID().toString(),
                    ownerId = owner.id,
                    ownerName = owner.fullName,
                    type = input.type,
                    title = input.title.trim(),
                    description = input.description.trim(),
                    category = input.category,
                    photoUri = fotoTerunggah,
                    lastSeenLocation = input.location.trim(),
                    pos = input.pos,
                    // Titik GPS hanya disimpan bila valid; kolom teks lokasi tetap
                    // menjadi deskripsi utama yang dibaca petugas.
                    coordinates = input.coordinates?.takeIf { it.isValid },
                    status = ReportStatus.DILAPORKAN,
                    syncStatus = if (online) SyncStatus.SYNCED else SyncStatus.PENDING,
                    createdAt = now
                )

                reportRepository.addReport(report)
                // Sidik rupa dihitung dari URI LOKAL (input.photoUri), bukan
                // report.photoUri yang sudah berisi URL https hasil unggahan:
                // ContentResolver tidak bisa membaca URL http sehingga dulu
                // penghitungan selalu gagal dan foto_embedding tidak pernah
                // tersimpan (akibatnya cari-dengan-foto selalu "Belum ada yang
                // mirip").
                simpanVektorFoto(report.id, hitungVektorLokal(input.photoUri), online)
                notifyReportCreated(report, savedOffline = !online)
                waitForMinimumFeedback(startedAt)

                pendingReport = null
                _saveState.value = SaveUiState.Success(
                    SaveResult(
                        savedOffline = !online,
                        reportTitle = report.title
                    )
                )
            } catch (cancelled: CancellationException) {
                // Jangan ubah pembatalan coroutine menjadi pesan gagal palsu.
                throw cancelled
            } catch (_: Exception) {
                // Pesan teknis tidak ditampilkan; pengguna hanya perlu tahu
                // bahwa laporan belum terkirim dan bisa mencoba lagi.
                waitForMinimumFeedback(startedAt)
                _saveState.value = SaveUiState.Error
            }
        }
    }

    /**
     * Menerbitkan notifikasi konfirmasi untuk pelapor, plus siaran "barang
     * temuan baru" bagi pengguna lain ketika yang diunggah adalah barang temuan.
     *
     * Notifikasi bersifat pelengkap: kegagalannya tidak boleh membatalkan
     * laporan yang sudah tersimpan, sehingga error-nya hanya dicatat di log.
     */
    private suspend fun notifyReportCreated(report: Report, savedOffline: Boolean) {
        val now = System.currentTimeMillis()
        val isFound = report.type == ItemType.FOUND

        try {
            notificationRepository.publish(
                AppNotification(
                    id = UUID.randomUUID().toString(),
                    type = if (isFound) {
                        AppNotificationType.FOUND_REPORT_CREATED
                    } else {
                        AppNotificationType.LOST_REPORT_CREATED
                    },
                    title = if (isFound) {
                        "Barang temuan Anda sudah diunggah"
                    } else {
                        "Laporan barang hilang terkirim"
                    },
                    message = confirmationMessage(report, savedOffline),
                    createdAt = now,
                    reportId = report.id,
                    recipientId = report.ownerId,
                    actorId = report.ownerId
                )
            )

            // Siaran lintas pengguna hanya untuk barang temuan. Pada mode
            // Supabase, baris ini dibangkitkan trigger server (db/0016) agar
            // semua pengguna menerimanya; implementasi remote mengabaikannya.
            if (isFound) {
                notificationRepository.publish(
                    AppNotification(
                        id = UUID.randomUUID().toString(),
                        type = AppNotificationType.NEW_FOUND_ITEM,
                        title = "Barang temuan baru: ${report.title}",
                        message = "Ditemukan di ${report.lastSeenLocation}. Buka detail " +
                            "untuk memeriksa apakah ini barang Anda.",
                        createdAt = now,
                        reportId = report.id,
                        actorId = report.ownerId
                    )
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            android.util.Log.w("CreateReport", "notifikasi laporan gagal: ${e.message}")
        }
    }

    /** Pesan konfirmasi mengikuti kondisi jaringan dan jenis laporan. */
    private fun confirmationMessage(report: Report, savedOffline: Boolean): String = when {
        savedOffline ->
            "Laporan \"${report.title}\" aman di HP Anda dan akan dikirim otomatis " +
                "saat internet tersedia."

        report.type == ItemType.FOUND ->
            "Laporan \"${report.title}\" tercatat. Serahkan barang ke pos terdekat agar " +
                "bisa diklaim pemiliknya."

        else ->
            "Laporan \"${report.title}\" sudah masuk sistem. Petugas pos akan " +
                "mencocokkannya dengan barang temuan."
    }

    /**
     * Penyimpanan lokal bisa selesai dalam hitungan milidetik. Jeda minimum
     * kecil ini membuat animasi "sedang memproses" sempat terlihat, sehingga
     * perubahan status tidak terasa seperti lompatan yang membingungkan.
     */
    private suspend fun waitForMinimumFeedback(startedAt: Long) {
        val elapsed = System.currentTimeMillis() - startedAt
        val remaining = MIN_SAVING_FEEDBACK_MS - elapsed
        if (remaining > 0) delay(remaining)
    }

    /**
     * Menghitung sidik rupa dari URI lokal foto (content:// / file://) yang
     * dipilih di formulir. Null bila foto tidak ada atau model gagal dibaca —
     * tidak pernah fatal untuk penyimpanan laporan.
     */
    private suspend fun hitungVektorLokal(uri: String?): FloatArray? {
        if (uri.isNullOrBlank()) return null
        val penghitung = hitungVektorFoto ?: return null
        return runCatching { penghitung(uri) }
            .onFailure { Log.w(TAG, "vektor foto gagal dibuat: ${it.message}") }
            .getOrNull()
    }

    /**
     * Menyimpan sidik rupa foto ke server (db/0032) agar laporan ikut muncul
     * di hasil cari-dengan-foto. Sengaja TIDAK fatal: bila model visual belum
     * siap, foto tidak terbaca, atau jaringan bermasalah, laporan tetap
     * tersimpan. Akibatnya paling buruk laporan itu tidak ikut ditemukan lewat
     * pencarian foto.
     */
    private suspend fun simpanVektorFoto(reportId: String, vektor: FloatArray?, online: Boolean) {
        if (vektor == null) {
            Log.d(TAG, "sidik foto $reportId: vektor tidak tersedia")
            return
        }
        if (!online) {
            // Laporan masuk antrean offline; sidik foto baru dibuat saat daring.
            Log.d(TAG, "sidik foto dilewati: laporan disimpan offline")
            return
        }
        val tersimpan = reportRepository.simpanVektorFoto(reportId, vektor)
        Log.d(TAG, "sidik foto $reportId: ${if (tersimpan) "tersimpan" else "tidak tersimpan"}")
    }

    private companion object {
        const val MIN_SAVING_FEEDBACK_MS = 450L
        const val TAG = "Laporan"
    }
}
