package org.umn.application_ketemu.ui.feature.detail

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.umn.application_ketemu.core.common.UiState
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.Claim
import org.umn.application_ketemu.domain.model.ItemType
import org.umn.application_ketemu.domain.model.Report
import org.umn.application_ketemu.domain.model.ReportStatus
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.domain.model.ResolusiKetemu
import org.umn.application_ketemu.domain.model.ValidasiKlaim
import org.umn.application_ketemu.domain.model.bolehAjukanResolusi
import org.umn.application_ketemu.domain.repository.ClaimRepository
import org.umn.application_ketemu.domain.repository.ResolusiRepository
import org.umn.application_ketemu.domain.repository.MatchRepository
import org.umn.application_ketemu.domain.repository.ReportRepository

private const val TAG = "DetailLaporan"

/**
 * ViewModel halaman detail barang.
 *
 * Mengamati daftar laporan lalu mengambil satu record berdasarkan id. Dengan cara
 * ini halaman detail otomatis ikut berubah saat status barang berubah (mis. staff
 * menandai "Selesai Diklaim"), tanpa perlu mekanisme refresh manual.
 *
 * [candidates] mengisi bagian "Mungkin barangmu": pasangan yang dihitung server
 * (`db/0018_auto_match.sql`) diubah menjadi laporan sisi seberang. Kandidat yang
 * belum publik (temuan belum diverifikasi), sudah selesai diklaim, atau
 * diarsipkan dibuang agar daftar hanya berisi peluang yang masih terbuka.
 *
 * [canClaim] + [submitClaim] adalah pintu masuk klaim sisi pengguna (Tahap 4):
 * pemilik menekan "Ini Barang Saya" pada laporan TEMUAN yang sudah ada di pos,
 * menuliskan ciri yang hanya diketahui pemilik, lalu klaim masuk ke antrean
 * "Verifikasi klaim" milik satpam. Klaim disimpan lewat [ClaimRepository]
 * sehingga mode offline (in-memory) dan Supabase memakai alur yang sama.
 */
class ReportDetailViewModel(
    private val reportRepository: ReportRepository,
    matchRepository: MatchRepository,
    private val claimRepository: ClaimRepository,
    private val resolusiRepository: ResolusiRepository,
    private val session: SessionStore,
    private val reportId: String,
    /** Mengunggah foto bukti klaim ke bucket privat (db/0051); null = fitur tanpa foto. */
    private val unggahBukti: (suspend (String) -> String?)? = null,
    /** Mengunggah foto bukti "barang sudah ketemu" ke bucket privat (db/0060). */
    private val unggahBuktiResolusi: (suspend (String) -> String?)? = null
) : ViewModel() {

    /**
     * Hasil satu kali tarikan dari server untuk tautan yang menunjuk laporan
     * yang belum pernah masuk cache perangkat (mis. notifikasi lama).
     * `null` selama permintaan belum selesai.
     */
    private val _tarikAwal = MutableStateFlow<UiState<Report>?>(null)

    /**
     * Detail laporan yang sedang dibuka.
     *
     * Sumbernya cache Room lewat [ReportRepository.observeReports] **dan**
     * [ReportRepository.observeArchivedReports]. Laporan yang diarsipkan
     * petugas sengaja tidak tampil di Beranda, tetapi tetap harus bisa dibuka
     * dari Aktivitas atau notifikasi lama — dulu halaman detail hanya membaca
     * daftar aktif sehingga laporan berarsip tampil kosong.
     *
     * Bila tidak ada di cache sama sekali, [getReport] mencoba mengambilnya
     * sekali dari server; bila tetap tidak ditemukan, hasilnya [UiState.Empty]
     * dan layar menampilkan pesan "laporan tidak ditemukan" — bukan halaman
     * kosong tanpa penjelasan.
     */
    val uiState: StateFlow<UiState<Report>> = combine(
        reportRepository.observeReports(),
        reportRepository.observeArchivedReports(),
        _tarikAwal
    ) { aktif, arsip, tarik ->
        val lokal = (aktif + arsip).firstOrNull { it.id == reportId }
        when {
            lokal != null -> UiState.Success(lokal)
            tarik != null -> tarik
            else -> UiState.Loading
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    /** Riwayat status untuk timeline (db/0052). */
    private val _riwayat = MutableStateFlow<List<org.umn.application_ketemu.domain.model.RiwayatStatus>>(
        emptyList()
    )

    init {
        viewModelScope.launch {
            // Cache hit langsung dikembalikan getReport(); cache miss memicu
            // satu permintaan server (tarikSatu) di RoomReportRepository.
            val dariServer = runCatching { reportRepository.getReport(reportId) }.getOrNull()
            _tarikAwal.value =
                dariServer?.let { UiState.Success(it) } ?: UiState.Empty
        }
        // Riwayat status (db/0052) memuat waktu asli tiap tahap; dimuat ulang
        // setiap updatedAt laporan berubah (mis. setelah verifikasi/klaim).
        viewModelScope.launch {
            var terakhir: Long? = null
            uiState.collect { state ->
                val laporan = (state as? UiState.Success)?.data ?: return@collect
                if (laporan.updatedAt != terakhir) {
                    terakhir = laporan.updatedAt
                    _riwayat.value = runCatching {
                        reportRepository.riwayatStatus(reportId)
                    }.getOrDefault(emptyList())
                }
            }
        }
    }

    /** Laporan seberang yang mirip dengan laporan ini, terbaru lebih dahulu. */
    val candidates: StateFlow<List<Report>> = matchRepository.observeMatchesFor(reportId)
        .map { matches ->
            matches.mapNotNull { it.candidateFor(reportId) }
                // Hanya sarankan kandidat yang mungkin dilihat pemilik di Beranda:
                // temuan yang belum diverifikasi belum publik, jadi belum disarankan.
                .filter { candidate ->
                    candidate.isPublished() && candidate.status != ReportStatus.SELESAI_DIKLAIM
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Klaim milik pengguna aktif atas laporan ini — apa pun statusnya.
     *
     * Satu pengguna hanya boleh punya satu klaim per barang (batasan yang sama
     * dipakai tabel `claims` di Supabase lewat unique `report_id, claimant_id`),
     * sehingga hasil pertama sudah cukup untuk menentukan status di layar.
     */
    val myClaim: StateFlow<Claim?> = combine(
        claimRepository.observeClaims(),
        session.currentUser
    ) { claims, user ->
        // Klaim terbaru: setelah DITOLAK, pengguna boleh mengajukan ulang
        // (sampai 3 kali ditolak, db/0065) sehingga yang ditampilkan adalah
        // baris klaim paling baru, bukan klaim lama.
        claims.filter { it.reportId == reportId && it.claimantId == user.id }
            .maxByOrNull { it.createdAt }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Sisa kesempatan mengajukan klaim untuk laporan ini (3 - jumlah ditolak). */
    val sisaKesempatanLaporan: StateFlow<Int> = combine(
        claimRepository.observeClaims(),
        session.currentUser
    ) { claims, user ->
        org.umn.application_ketemu.domain.model.sisaKesempatanKlaim(claims, reportId, user.id)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        org.umn.application_ketemu.domain.model.BATAS_PENOLAKAN_KLAIM
    )

    /**
     * Klaim milik pengguna aktif yang menautkan laporan HILANG ini sebagai bukti
     * kepemilikan (db/0051, `lost_report_id`). Dari sini pemilik laporan hilang
     * melihat status klaim & kode pengambilan tanpa harus mencari laporan temuan.
     */
    val klaimTerkaitHilang: StateFlow<Claim?> = combine(
        claimRepository.observeClaims(),
        session.currentUser
    ) { claims, user ->
        claims.filter { it.lostReportId == reportId && it.claimantId == user.id }
            .maxByOrNull { it.createdAt }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Klaim yang kartu statusnya ditampilkan di Detail: klaim atas laporan
     * TEMUAN ini (pengklaim) atau klaim tertaut ke laporan HILANG ini (pemilik).
     */
    val klaimKartu: StateFlow<Claim?> = combine(myClaim, klaimTerkaitHilang) { klaim, terkait ->
        klaim ?: terkait
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Sisa kesempatan untuk kartu klaim yang tampil (bisa klaim atas laporan
     * temuan ini, atau klaim tertaut ke laporan HILANG yang sedang dibuka).
     */
    val sisaKesempatanKartu: StateFlow<Int> = combine(
        claimRepository.observeClaims(),
        klaimKartu,
        session.currentUser
    ) { claims, kartu, user ->
        val idLaporan = kartu?.reportId ?: reportId
        org.umn.application_ketemu.domain.model.sisaKesempatanKlaim(claims, idLaporan, user.id)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        org.umn.application_ketemu.domain.model.BATAS_PENOLAKAN_KLAIM
    )

    /**
     * Menentukan apakah tombol "Ini Barang Saya" layak ditampilkan: barang
     * TEMUAN, sudah dititipkan di pos (atau siap diambil), masih aktif, bukan
     * laporan pengguna sendiri, belum pernah diklaim, dan pengguna bukan petugas
     * (petugas memverifikasi, bukan mengklaim).
     */
    val canClaim: StateFlow<Boolean> = combine(
        uiState,
        myClaim,
        session.currentUser,
        sisaKesempatanLaporan
    ) { state, claim, user, sisa ->
        val report = (state as? UiState.Success)?.data ?: return@combine false
        report.type == ItemType.FOUND &&
            !report.isArchived &&
            report.status in CLAIMABLE_STATUSES &&
            report.ownerId != user.id &&
            !user.role.canModerate &&
            sisa > 0 &&
            (claim == null ||
                claim.status == org.umn.application_ketemu.domain.model.ClaimStatus.DITOLAK)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /**
     * Tombol "Chat penemu / pemilik" muncul untuk laporan orang lain yang masih
     * aktif — baik laporan HILANG (mengobrol dengan penemu) maupun TEMUAN
     * (mengobrol dengan pemilik). Petugas juga melihatnya untuk memantau.
     */
    val canChat: StateFlow<Boolean> = combine(
        uiState,
        session.currentUser
    ) { state, user ->
        val report = (state as? UiState.Success)?.data ?: return@combine false
        !report.isArchived && report.ownerId != user.id
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /**
     * Pengajuan "barang sudah ketemu" terakhir untuk laporan ini milik pengguna
     * aktif. Menunggu = tombol diganti kartu status; ditolak = alasan tampil
     * dan pemilik boleh mengajukan lagi setelah melengkapi bukti di chat.
     */
    val resolusiSaya: StateFlow<ResolusiKetemu?> = combine(
        resolusiRepository.observeMine(),
        session.currentUser
    ) { daftar, user ->
        daftar.firstOrNull { it.reportId == reportId && it.requestedBy == user.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Tombol "Barang sudah ketemu" hanya untuk pemilik laporan HILANG yang terbuka. */
    val bisaAjukanResolusi: StateFlow<Boolean> = combine(
        uiState,
        resolusiSaya,
        klaimTerkaitHilang,
        session.currentUser
    ) { state, resolusi, klaimTerkait, user ->
        val report = (state as? UiState.Success)?.data ?: return@combine false
        // Bila klaim atas barang temuan tertaut sudah diajukan/disetujui, tombol
        // "Barang sudah ketemu" disembunyikan: jalurnya sudah lewat petugas pos.
        val klaimBerjalan = klaimTerkait?.takeIf {
            it.handedOverAt == null &&
                (it.status == org.umn.application_ketemu.domain.model.ClaimStatus.MENUNGGU ||
                    it.status == org.umn.application_ketemu.domain.model.ClaimStatus.DISETUJUI)
        }
        klaimBerjalan == null &&
            bolehAjukanResolusi(report, user.id, resolusi?.takeIf { it.menunggu })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /**
     * Timeline "Perjalanan Barang" dengan alur terpisah untuk HILANG vs TEMUAN
     * (lihat [perjalananBarang]): laporan hilang tidak menampilkan tahap pos,
     * laporan temuan menampilkan pos & status klaim secara berurutan.
     */
    val perjalanan: StateFlow<List<org.umn.application_ketemu.domain.model.TahapPerjalanan>> =
        combine(
            uiState,
            myClaim,
            resolusiSaya,
            _riwayat,
            klaimTerkaitHilang
        ) { state, claim, resolusi, riwayat, klaimTerkait ->
            val laporan = (state as? UiState.Success)?.data ?: return@combine emptyList()
            org.umn.application_ketemu.domain.model.perjalananBarang(
                report = laporan,
                klaimSaya = claim,
                resolusiSaya = resolusi,
                riwayat = riwayat,
                klaimTerkaitHilang = klaimTerkait
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    /** Pesan sekali tampil untuk snackbar (berhasil/gagal mengirim klaim). */
    val message: StateFlow<String?> = _message.asStateFlow()

    /**
     * Detail lengkap (deskripsi & foto) hanya untuk pemilik laporan dan petugas
     * (SATPAM/STAFF/ADMIN). Pengguna lain melihat versi publik yang ringkas —
     * server sudah menyembunyikan datanya, flag ini hanya mengatur tampilan.
     */
    val bolehLihatDetail: StateFlow<Boolean> = combine(
        uiState,
        session.currentUser
    ) { state, user ->
        val report = (state as? UiState.Success)?.data ?: return@combine false
        report.ownerId == user.id ||
            user.role in setOf(UserRole.SATPAM, UserRole.STAFF, UserRole.ADMIN)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /**
     * Laporan HILANG milik pengguna aktif yang bisa ditautkan saat mengklaim
     * (bukti kepemilikan terstruktur, db/0051).
     */
    val laporanHilangSaya: StateFlow<List<Report>> = combine(
        reportRepository.observeReports(),
        session.currentUser
    ) { daftar, user ->
        daftar.filter {
            it.ownerId == user.id &&
                it.type == ItemType.LOST &&
                !it.isArchived &&
                it.status != ReportStatus.SELESAI_DIKLAIM
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Mengirim klaim barang temuan atas nama pengguna aktif (db/0051).
     *
     * Wajib memilih laporan HILANG milik sendiri, menulis ciri khusus minimal
     * 20 karakter, dan boleh melampirkan foto bukti kepemilikan. Semua aturan
     * diperiksa ulang di server lewat RPC `ajukan_klaim`.
     */
    fun submitClaim(lostReportId: String?, answer: String, proofUri: String? = null) =
        viewModelScope.launch {
        val actor = session.currentUser.value
        val report = (uiState.value as? UiState.Success)?.data

        when {
            (actor.role == UserRole.USER || actor.role == UserRole.DOSEN) && !actor.isVerified -> {
                _message.value = ClaimUiText.BELUM_VERIFIKASI
                return@launch
            }

            report == null -> {
                _message.value = ClaimUiText.REPORT_NOT_FOUND
                return@launch
            }

            report.ownerId == actor.id -> {
                _message.value = ClaimUiText.OWN_REPORT
                return@launch
            }

            report.type != ItemType.FOUND ||
                report.isArchived ||
                report.status !in CLAIMABLE_STATUSES -> {
                _message.value = ClaimUiText.NOT_AT_POS
                return@launch
            }

            myClaim.value?.takeIf {
                it.status == org.umn.application_ketemu.domain.model.ClaimStatus.MENUNGGU ||
                    it.status == org.umn.application_ketemu.domain.model.ClaimStatus.DISETUJUI
            } != null -> {
                _message.value = ClaimUiText.ALREADY_SUBMITTED
                return@launch
            }

            sisaKesempatanLaporan.value <= 0 -> {
                _message.value = ClaimUiText.KESEMPATAN_HABIS
                return@launch
            }

            lostReportId.isNullOrBlank() -> {
                _message.value = ClaimUiText.LOST_REPORT_REQUIRED
                return@launch
            }

            !ValidasiKlaim.deskripsiCukup(answer) -> {
                _message.value = ClaimUiText.ANSWER_TOO_SHORT
                return@launch
            }
        }

        try {
            // Unggah foto bukti ke bucket privat lebih dulu; bila gagal, klaim
            // tetap dikirim tanpa foto (petugas tetap punya ciri + laporan hilang).
            val proofPath = proofUri?.takeIf { it.isNotBlank() }?.let { uri ->
                runCatching { unggahBukti?.invoke(uri) }.getOrNull()
            }
            claimRepository.submit(
                Claim(
                    id = UUID.randomUUID().toString(),
                    reportId = report.id,
                    reportTitle = report.title,
                    claimantId = actor.id,
                    claimantName = actor.fullName,
                    claimantEmail = actor.email,
                    answer = answer.trim(),
                    createdAt = System.currentTimeMillis(),
                    lostReportId = lostReportId,
                    proofPhotoPath = proofPath
                )
            )
            _message.value = ClaimUiText.SUBMITTED
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            android.util.Log.e("ReportDetail", "pengajuan klaim gagal: ${e.message}", e)
            val mentah = e.message.orEmpty()
            _message.value = when {
                e.isDuplicateClaim() || mentah.contains("klaim aktif", ignoreCase = true) ->
                    ClaimUiText.ALREADY_ACTIVE
                mentah.contains("Kesempatan klaim habis", ignoreCase = true) ->
                    ClaimUiText.KESEMPATAN_HABIS
                mentah.contains("Terlalu banyak klaim ditolak", ignoreCase = true) ->
                    ClaimUiText.RATE_LIMITED
                mentah.contains("24 jam", ignoreCase = true) ->
                    "Dua klaim Anda ditolak dalam 24 jam terakhir. Coba lagi besok."
                mentah.contains("laporan hilang", ignoreCase = true) ->
                    ClaimUiText.LOST_REPORT_INVALID
                mentah.contains("ajukan_klaim", ignoreCase = true) &&
                    (mentah.contains("Could not find", ignoreCase = true) ||
                        mentah.contains("PGRST202")) -> ClaimUiText.FITUR_BELUM_AKTIF
                mentah.contains("minimal 20", ignoreCase = true) ||
                    mentah.contains("kalimat sendiri", ignoreCase = true) ->
                    "Ciri khusus minimal 20 karakter dan ditulis dengan kalimat sendiri."
                else -> ClaimUiText.SUBMIT_FAILED
            }
        }
    }

    /**
     * Mengajukan "barang sudah ketemu".
     *
     * Catatan pemilik dikirim apa adanya sebagai konteks untuk petugas; status
     * laporan TIDAK diubah di sini — database menunggu keputusan petugas
     * (db/0041), yang juga meminta bukti lewat chat bila perlu.
     */
    fun ajukanResolusi(note: String, fotoUri: String? = null) = viewModelScope.launch {
        val actor = session.currentUser.value
        val report = (uiState.value as? UiState.Success)?.data
        if (report == null) {
            _message.value = "Laporan tidak ditemukan."
            return@launch
        }
        if (!bolehAjukanResolusi(report, actor.id, resolusiSaya.value?.takeIf { it.menunggu })) {
            _message.value = "Pengajuan tidak bisa dikirim sekarang."
            return@launch
        }
        try {
            // Foto bukti opsional; bila dipilih tetapi gagal diunggah, jangan
            // kirim pengajuan tanpa foto diam-diam — beri tahu pengguna.
            val proofPath = if (!fotoUri.isNullOrBlank()) {
                val path = unggahBuktiResolusi?.invoke(fotoUri)
                if (path.isNullOrBlank()) {
                    _message.value = "Foto bukti gagal diunggah. Periksa koneksi lalu coba lagi."
                    return@launch
                }
                path
            } else {
                null
            }
            resolusiRepository.ajukan(report.id, note, proofPath)
            _message.value = "Pengajuan terkirim. Petugas akan memeriksa foto/catatan bukti."
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            android.util.Log.e("ReportDetail", "ajukan resolusi gagal: ${e.message}", e)
            // Fitur ini butuh tabel baru (db/0041). Tanpa itu server menolak;
            // beri langkah perbaikan, bukan "coba lagi" yang tidak akan berhasil.
            _message.value =
                if (e.message ==
                    org.umn.application_ketemu.data.remote.SupabaseResolusiRepository.MIGRASI_BELUM
                ) {
                    "Fitur verifikasi belum aktif. Jalankan db/0041_resolusi_ketemu.sql di Supabase."
                } else {
                    "Pengajuan gagal dikirim. Coba lagi sebentar."
                }
        }
    }

    /**
     * Laporan ini milik pengguna aktif? Hanya pemilik yang boleh menghapus.
     *
     * Tombol hapus sengaja tidak ditampilkan untuk petugas: penanganan petugas
     * adalah *Arsipkan* (masih bisa dipulihkan dan tetap tercatat di audit),
     * bukan menghapus permanen milik orang lain.
     */
    val isOwner: StateFlow<Boolean> = combine(
        uiState,
        session.currentUser
    ) { state, user ->
        val report = (state as? UiState.Success)?.data ?: return@combine false
        report.ownerId == user.id
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _sedangHapus = MutableStateFlow(false)

    /**
     * Petugas (satpam/staf/admin) boleh mengoreksi pos titipan laporan TEMUAN.
     *
     * Penemu memilih pos saat membuat laporan; bila barang nyatanya masuk ke
     * pos lain, satpam mengubahnya tanpa perlu admin dan tanpa mengubah status.
     */
    val bisaUbahPos: StateFlow<Boolean> = combine(
        uiState,
        session.currentUser
    ) { state, user ->
        val report = (state as? UiState.Success)?.data ?: return@combine false
        report.type == ItemType.FOUND &&
            user.role in setOf(UserRole.SATPAM, UserRole.STAFF, UserRole.ADMIN)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _sedangUbahPos = MutableStateFlow(false)
    val sedangUbahPos: StateFlow<Boolean> = _sedangUbahPos.asStateFlow()

    private val _pesanUbahPos = MutableStateFlow<String?>(null)

    /** Pesan sekali tampil setelah koreksi pos (berhasil/gagal). */
    val pesanUbahPos: StateFlow<String?> = _pesanUbahPos.asStateFlow()

    fun bersihkanPesanUbahPos() {
        _pesanUbahPos.value = null
    }

    fun ubahPos(pos: org.umn.application_ketemu.domain.model.PosLocation) {
        if (_sedangUbahPos.value) return
        viewModelScope.launch {
            _sedangUbahPos.value = true
            runCatching { reportRepository.ubahPos(reportId, pos) }
                .onSuccess { _pesanUbahPos.value = "Pos titipan diperbarui ke ${pos.name}." }
                .onFailure {
                    Log.e(TAG, "ubah pos gagal: ${it.message}", it)
                    _pesanUbahPos.value = "Pos titipan gagal diperbarui. Coba lagi."
                }
            _sedangUbahPos.value = false
        }
    }

    /** Menandai proses hapus berjalan agar tombol tidak ditekan dua kali. */
    val sedangHapus: StateFlow<Boolean> = _sedangHapus.asStateFlow()

    private val _terhapus = MutableStateFlow(false)

    /** Bernilai true setelah laporan benar-benar hilang; layar detail lalu ditutup. */
    val terhapus: StateFlow<Boolean> = _terhapus.asStateFlow()

    /**
     * Menghapus laporan milik pengguna.
     *
     * Dipakai ketika laporan salah kirim atau barang hilangnya sudah ditemukan
     * sehingga tidak perlu dicari lagi. Server menolak bila masih ada klaim
     * aktif, dan penolakan itu diterjemahkan menjadi pesan yang bisa dibaca
     * pengguna (bukan kode PostgREST).
     */
    /** `true` selama permintaan batal klaim sedang diproses. */
    private val _sedangBatalKlaim = MutableStateFlow(false)
    val sedangBatalKlaim: StateFlow<Boolean> = _sedangBatalKlaim.asStateFlow()

    /**
     * Membatalkan pengajuan klaim milik pengguna pada laporan ini.
     *
     * Setelah berhasil, klaim hilang dari server sehingga pengguna bisa
     * mengajukan lagi (db/0033 mengizinkan klaim baru setelah batal/ditolak).
     */
    fun batalkanKlaim() {
        val klaim = myClaim.value ?: return
        if (_sedangBatalKlaim.value) return

        viewModelScope.launch {
            _sedangBatalKlaim.value = true
            try {
                claimRepository.batalkanKlaim(klaim.id)
                _message.value = ClaimUiText.CANCEL_DONE
            } catch (galat: CancellationException) {
                throw galat
            } catch (galat: Exception) {
                Log.e("ReportDetail", "batalkanKlaim gagal: ${galat.message}", galat)
                _message.value = ClaimUiText.CANCEL_FAILED
            } finally {
                _sedangBatalKlaim.value = false
            }
        }
    }

    fun hapusLaporan() {
        if (_sedangHapus.value) return
        _sedangHapus.value = true
        viewModelScope.launch {
            try {
                reportRepository.hapusLaporan(reportId)
                _terhapus.value = true
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                android.util.Log.e("ReportDetail", "hapus laporan gagal: ${e.message}", e)
                _message.value = if (e.isActiveClaimBlockingDelete()) {
                    ClaimUiText.DELETE_BLOCKED_BY_CLAIM
                } else {
                    ClaimUiText.DELETE_FAILED
                }
            } finally {
                _sedangHapus.value = false
            }
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    private companion object {
        /** Status laporan yang barangnya sudah berada di pos, jadi boleh diklaim. */
        val CLAIMABLE_STATUSES = setOf(
            ReportStatus.DISERAHKAN_KE_POS,
            ReportStatus.SIAP_DIAMBIL
        )
    }
}

/**
 * Apakah kegagalan ini berasal dari indeks unik klaim aktif (db/0029)?
 *
 * PostgREST membalas kode `23505` dengan pesan yang menyebut nama indeksnya,
 * jadi dua penanda itu dipakai. Pemeriksaan sengaja longgar karena pesan bisa
 * berubah antar versi Supabase.
 */
private fun Throwable.isDuplicateClaim(): Boolean {
    val pesan = message.orEmpty()
    return pesan.contains("23505") ||
        pesan.contains("claims_one_active_per_user") ||
        pesan.contains("claims_unique_active")
}

/**
 * Apakah penolakan hapus ini karena laporan masih punya klaim aktif?
 *
 * Kebijakan RLS `reports_delete_own` (db/0031) hanya mengizinkan hapus bila
 * tidak ada klaim `MENUNGGU`/`DISETUJUI`. PostgREST melaporkannya sebagai
 * pelanggaran RLS (`42501`) atau sebagai nol baris terhapus tanpa galat — jadi
 * pengguna diberi pesan "masih diproses petugas" agar tidak bingung.
 */
private fun Throwable.isActiveClaimBlockingDelete(): Boolean {
    val pesan = message.orEmpty()
    return pesan.contains("42501") ||
        pesan.contains("row-level security") ||
        pesan.contains("reports_delete_own") ||
        // Penjaga di RoomReportRepository saat server melaporkan "0 baris terhapus":
        // kebijakan RLS belum ada, laporan bukan milik akun ini, atau klaim masih aktif.
        pesan.contains("tidak terhapus")
}
