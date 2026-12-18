package org.umn.application_ketemu.ui.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.umn.application_ketemu.core.common.UiState
import org.umn.application_ketemu.core.network.NetworkMonitor
import org.umn.application_ketemu.core.pref.PengaturanPengumuman
import org.umn.application_ketemu.data.repository.KategoriLokal
import org.umn.application_ketemu.data.repository.KategoriStore
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.HasilCariFoto
import org.umn.application_ketemu.domain.model.ItemType
import org.umn.application_ketemu.domain.model.KategoriBarang
import org.umn.application_ketemu.domain.model.Pengumuman
import org.umn.application_ketemu.domain.model.pengumumanTayang
import org.umn.application_ketemu.domain.model.Report
import org.umn.application_ketemu.domain.model.ReportStatus
import org.umn.application_ketemu.domain.model.SyncStatus
import org.umn.application_ketemu.domain.model.UserProfile
import org.umn.application_ketemu.domain.model.visibleTo
import org.umn.application_ketemu.domain.repository.ClaimRepository
import org.umn.application_ketemu.domain.repository.KategoriRepository
import org.umn.application_ketemu.domain.repository.NotificationRepository
import org.umn.application_ketemu.domain.repository.PengumumanMemori
import org.umn.application_ketemu.domain.repository.PengumumanRepository
import org.umn.application_ketemu.domain.repository.ReportRepository

/** Jeda penyegaran daftar kategori (agar perubahan admin terbaca tanpa restart). */
private const val KATEGORI_REFRESH_MS = 15_000L

/**
 * Jeda penyegaran daftar pengumuman selama Beranda aktif. Dulu pengumuman
 * hanya diambil sekali saat ViewModel dibuat, sehingga pengumuman baru dari
 * admin tidak pernah muncul sampai aplikasi ditutup-buka.
 */
private const val PENGUMUMAN_REFRESH_MS = 10_000L

/** Angka ringkas yang ditampilkan pada kartu sapaan di Beranda. */
data class HomeStats(
    val total: Int = 0,
    val readyForPickup: Int = 0,
    val pendingSync: Int = 0
)

/**
 * ViewModel Beranda.
 *
 * Perhatikan: seluruh state dibaca dari repository (pada versi final = Room) dan
 * dirender sebagai satu UiState. View hanya menggambar, tidak memfilter data —
 * inilah pemisahan logika UI/Bisnis/Data yang diminta PRD (MVVM).
 */
class HomeViewModel(
    private val reportRepository: ReportRepository,
    networkMonitor: NetworkMonitor,
    session: SessionStore,
    private val notificationRepository: NotificationRepository,
    /**
     * Sumber status klaim milik pengguna aktif untuk kartu Beranda
     * ("Klaim sedang ditinjau", "Ambil barang", dst). Default in-memory agar
     * unit test lama tetap jalan.
     */
    private val claimRepository: ClaimRepository =
        org.umn.application_ketemu.data.repository.InMemoryClaimRepository(),
    /**
     * Penghitung sidik rupa foto (fitur "Lens"). Disuntikkan sebagai lambda agar
     * ViewModel tidak memegang Context dan tetap bisa diuji tanpa model TFLite.
     * `null` berarti fitur cari-dengan-foto tidak tersedia di perangkat ini.
     */
    private val hitungVektorFoto: (suspend (String) -> FloatArray?)? = null,
    /** Sumber daftar kategori (admin); kosong = kategori bawaan. */
    private val kategoriRepository: KategoriRepository = KategoriLokal(),
    /** Pengumuman kampus; kosong saat mode lokal tanpa data. */
    private val pengumumanRepository: PengumumanRepository = PengumumanMemori(),
    /**
     * Penanda "sudah dilihat" pengumuman untuk badge lonceng gabungan
     * (notifikasi belum dibaca + pengumuman belum dilihat). Default null di
     * unit test lama: dianggap belum ada pengumuman yang dilihat.
     */
    private val pengaturanPengumuman: PengaturanPengumuman? = null,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val typeFilter = MutableStateFlow<ItemType?>(null)
    /** Seluruh isian filter Beranda dalam satu objek (lihat [FilterBeranda]). */
    private val filter = MutableStateFlow(FilterBeranda())

    /** Kategori untuk chip filter; disegarkan berkala agar perubahan admin terbaca. */
    val kategoriTersedia: StateFlow<List<KategoriBarang>> = KategoriStore.daftar

    /** Daftar mentah pengumuman dari server; diperbarui oleh polling di init. */
    private val _pengumumanMentah = MutableStateFlow<List<Pengumuman>>(emptyList())

    /** Id pengumuman yang sudah ditandai dibaca pengguna (tabel `announcement_reads`). */
    private val _pengumumanDibaca = MutableStateFlow<Set<String>>(emptySet())

    init {
        viewModelScope.launch {
            while (isActive) {
                KategoriStore.simpan(kategoriRepository.daftar())
                delay(KATEGORI_REFRESH_MS)
            }
        }
        // Selama Beranda aktif, muat pengumuman segera lalu tiap 10 detik
        // (plus saat tarik-untuk-refresh) agar pengumuman baru, perubahan
        // sasaran, atau jadwal tayang terbaca tanpa restart.
        viewModelScope.launch {
            while (isActive) {
                runCatching { pengumumanRepository.daftar() }
                    .getOrNull()
                    ?.let { _pengumumanMentah.value = it }
                runCatching { pengumumanRepository.daftarSudahDibaca() }
                    .getOrNull()
                    ?.let { _pengumumanDibaca.value = it }
                delay(PENGUMUMAN_REFRESH_MS)
            }
        }
        // Setelah pengguna menandai pengumuman dibaca di Kotak Masuk (penanda
        // lokal versi naik), badge lonceng langsung disegarkan tanpa menunggu
        // polling 10 detik.
        viewModelScope.launch {
            pengaturanPengumuman?.versi?.collect {
                runCatching { pengumumanRepository.daftarSudahDibaca() }
                    .getOrNull()
                    ?.let { _pengumumanDibaca.value = it }
            }
        }
    }

    /** Sumber status online — menggerakkan banner offline di seluruh aplikasi. */
    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val currentUser: StateFlow<UserProfile> = session.currentUser

    /**
     * Klaim milik pengguna aktif (sebagai pengklaim). Dipakai Beranda untuk
     * menampilkan aksi yang benar pada kartu laporan: "Ini Barang Saya" hanya
     * muncul bila barang masih bisa diklaim oleh pengguna ini, bukan bila ia
     * sudah mengklaim, klaimnya disetujui, atau ia petugas.
     */
    val klaimPengguna: StateFlow<List<org.umn.application_ketemu.domain.model.Claim>> = combine(
        claimRepository.observeClaims(),
        currentUser
    ) { claims, user ->
        claims.filter { it.claimantId == user.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Pengumuman yang sudah tayang dan cocok untuk pengguna ini.
     *
     * RLS server sudah menyembunyikan yang belum waktunya; filter [pengumumanTayang]
     * tetap dijalankan di klien untuk sasaran PERAN/FAKULTAS (RLS tidak bisa
     * membaca role/fakultas pembaca) dan untuk mode lokal.
     */
    val pengumuman: StateFlow<List<Pengumuman>> =
        combine(
            _pengumumanMentah,
            currentUser
        ) { daftar, user ->
            pengumumanTayang(daftar, user.role.name, user.fakultas, userId = user.id)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Laporan yang boleh dilihat pengguna ini di Beranda. */
    private fun Report.terlihatOleh(userId: String): Boolean =
        isPublished() || ownerId == userId

    /** Jumlah laporan yang menunggu antrean sinkron (ditampilkan pada banner). */
    val pendingCount: StateFlow<Int> = reportRepository.observeReports()
        .map { reports -> reports.count { it.syncStatus == SyncStatus.PENDING } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Jumlah temuan yang tampil publik — dipakai tab "Barang Ditemukan". */
    val jumlahTemuan: StateFlow<Int> =
        combine(reportRepository.observeReports(), currentUser) { reports, user ->
            reports.count { it.type == ItemType.FOUND && it.terlihatOleh(user.id) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Jumlah laporan kehilangan yang tampil publik — dipakai tab "Barang Hilang". */
    val jumlahHilang: StateFlow<Int> =
        combine(reportRepository.observeReports(), currentUser) { reports, user ->
            reports.count { it.type == ItemType.LOST && it.terlihatOleh(user.id) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /**
     * Daftar gedung/area yang muncul pada dropdown Beranda.
     *
     * Diturunkan dari lokasi laporan yang sudah publik supaya pilihan tidak
     * pernah kosong atau menunjuk gedung yang tidak punya laporan sama sekali.
     */
    val gedungTersedia: StateFlow<List<String>> = reportRepository.observeReports()
        .map { reports ->
            reports
                .filter { it.isPublished() }
                .map { namaGedung(it.lastSeenLocation) }
                .filter { it.isNotBlank() }
                .distinct()
                .sorted()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Kecocokan otomatis untuk kartu di puncak Beranda: laporan kehilangan
     * pengguna vs laporan temuan berkategori sama milik orang lain.
     * `null` berarti belum ada yang bisa ditawarkan, dan kartunya disembunyikan.
     */
    val kecocokanOtomatis: StateFlow<KecocokanOtomatis?> =
        combine(reportRepository.observeReports(), currentUser) { reports, user ->
            cariKecocokanOtomatis(reports, user.id)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Ringkasan angka untuk kartu sapaan: total laporan, yang siap diambil
     * (sudah di pos), dan yang masih menunggu sinkron. Dihitung di ViewModel
     * agar layar tetap hanya bertugas menggambar.
     */
    val stats: StateFlow<HomeStats> = reportRepository.observeReports()
        .map { reports ->
            // Angka "Laporan" mengikuti isi Beranda: temuan yang belum diverifikasi
            // belum dihitung publik. "Menunggu sinkron" tetap dihitung dari semua
            // laporan karena itu soal unggahan perangkat pengguna sendiri.
            val published = reports.filter { it.isPublished() }
            HomeStats(
                total = published.size,
                readyForPickup = published.count {
                    it.status == ReportStatus.SIAP_DIAMBIL ||
                        it.status == ReportStatus.DISERAHKAN_KE_POS
                },
                pendingSync = reports.count { it.syncStatus == SyncStatus.PENDING }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeStats())

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    /**
     * Jumlah notifikasi tersimpan yang belum dibaca. Dipakai oleh badge lonceng
     * di Beranda, sehingga angkanya selalu sama dengan layar Notifikasi.
     */
    val unreadNotificationCount: StateFlow<Int> = combine(
        currentUser,
        notificationRepository.observeNotifications()
    ) { user, all -> all.visibleTo(user.id).count { !it.isRead } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /**
     * Total badge lonceng Beranda: notifikasi belum dibaca + pengumuman yang
     * belum ditandai dibaca pengguna ini (`announcement_reads` di server).
     * Harus dideklarasikan setelah [_pengumumanDibaca] & [pengumuman]
     * (urutan inisialisasi).
     */
    val unreadInboxCount: StateFlow<Int> = combine(
        combine(unreadNotificationCount, pengumuman) { notif, daftar -> Pair(notif, daftar) },
        _pengumumanDibaca
    ) { (notif, daftar), dibaca ->
        notif + daftar.count { it.id !in dibaca }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /**
     * Memuat ulang data Beranda. Pada prototipe ini hanya memberi jeda singkat
     * sebagai umpan balik visual; tahap berikutnya akan memicu sinkronisasi.
     */
    fun refresh() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            // Tarik-untuk-refresh juga memuat ulang kategori dan pengumuman
            // (bukan hanya daftar laporan), supaya pengumuman admin terbaru
            // langsung tampil tanpa menunggu polling 10 detik.
            runCatching { pengumumanRepository.daftar() }
                .getOrNull()
                ?.let { _pengumumanMentah.value = it }
            runCatching { pengumumanRepository.daftarSudahDibaca() }
                .getOrNull()
                ?.let { _pengumumanDibaca.value = it }
            KategoriStore.simpan(kategoriRepository.daftar())
            delay(700)
            _isRefreshing.value = false
        }
    }

    // ── Cari dengan foto ("Lens") ────────────────────────────────────────────

    private val _sedangMencariFoto = MutableStateFlow(false)

    /** True selama model dan server masih membandingkan foto. */
    val sedangMencariFoto: StateFlow<Boolean> = _sedangMencariFoto.asStateFlow()

    private val _hasilCariFoto = MutableStateFlow<List<HasilCariFoto>>(emptyList())

    /** Hasil terurut dari yang paling mirip; kosong = belum ada yang cocok. */
    val hasilCariFoto: StateFlow<List<HasilCariFoto>> = _hasilCariFoto.asStateFlow()

    private val _galatCariFoto = MutableStateFlow(false)

    /** True bila pencarian berhenti karena masalah teknis (foto gagal dibaca). */
    val galatCariFoto: StateFlow<Boolean> = _galatCariFoto.asStateFlow()

    /**
     * Mencocokkan foto galeri [uri] dengan laporan temuan berfoto.
     *
     * Alurnya: foto -> vektor (di HP, tanpa jaringan) -> RPC `cari_barang_mirip`
     * (perbandingan vektor di database). Bila perangkat sedang offline, daftar
     * hasil kosong dan pengguna tetap melihat pesan "belum ada yang mirip" —
     * bukan galat, karena memang tidak ada yang bisa dibandingkan.
     */
    fun cariDenganFoto(uri: String) {
        if (_sedangMencariFoto.value) return
        viewModelScope.launch {
            _sedangMencariFoto.value = true
            _galatCariFoto.value = false
            _hasilCariFoto.value = emptyList()
            try {
                val penghitung = hitungVektorFoto
                if (penghitung == null) {
                    Log.w(TAG_FOTO, "cariDenganFoto: penghitung vektor tidak tersedia")
                    _galatCariFoto.value = true
                    return@launch
                }
                val vektor = penghitung(uri)
                if (vektor == null) {
                    Log.w(TAG_FOTO, "cariDenganFoto: foto tidak bisa dibaca")
                    _galatCariFoto.value = true
                    return@launch
                }
                val hasil = reportRepository.cariDenganFoto(vektor)
                _hasilCariFoto.value = hasil
                Log.d(TAG_FOTO, "cariDenganFoto: ${hasil.size} hasil")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG_FOTO, "cariDenganFoto gagal: ${e.message}", e)
                _galatCariFoto.value = true
            } finally {
                _sedangMencariFoto.value = false
            }
        }
    }

    /** Menutup lembar hasil (dipanggil ketika pengguna menutup atau membuka detail). */
    fun bersihkanHasilCariFoto() {
        _hasilCariFoto.value = emptyList()
        _galatCariFoto.value = false
    }

    val uiState: StateFlow<UiState<List<Report>>> = combine(
        reportRepository.observeReports(),
        searchQuery,
        filter,
        currentUser
    ) { reports, query, isian, user ->
        // Beranda menampilkan laporan publik (laporan hilang langsung tampil,
        // temuan setelah diverifikasi petugas), TETAPI laporan milik sendiri
        // selalu tampil: tanpa ini pengguna mengira unggahannya gagal karena
        // temuannya baru muncul setelah admin memverifikasi.
        applyFilter(reports.filter { it.terlihatOleh(user.id) }, query, isian)
    }
        .map { filtered ->
            if (filtered.isEmpty()) UiState.Empty else UiState.Success(filtered)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    /**
     * Nama Pos yang punya laporan, dipakai sebagai pilihan filter "Dititipkan di Pos".
     *
     * Diambil dari seluruh laporan (bukan hasil filter) supaya pilihan Pos tidak
     * ikut menyusut saat pengguna menyaring jenis atau waktu.
     */
    val posTersedia: StateFlow<List<String>> = combine(
        reportRepository.observeReports(),
        // Diambil sekali dari tabel pos_locations; kalau jaringan gagal, daftar
        // tetap diisi dari nama Pos yang muncul di laporan.
        flow { emit(reportRepository.daftarNamaPos()) }
    ) { daftarLaporan, dariServer ->
        (dariServer + daftarLaporan.mapNotNull { it.pos?.name }).distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onSearchQueryChange(value: String) {
        searchQuery.value = value
    }

    /** Mengubah filter jenis: null = semua, LOST = hilang, FOUND = ditemukan. */
    fun onTypeFilterChange(value: ItemType?) {
        filter.value = filter.value.copy(type = value)
    }

    /** Tombol Terapkan: seluruh isian filter diganti sekaligus. */
    fun terapkanFilter(nilai: FilterBeranda) {
        filter.value = nilai
    }

    /** Tombol Reset: semua isian dikosongkan, urutan kembali terbaru. */
    fun hapusSemuaFilter() {
        filter.value = FilterBeranda()
    }

    private fun applyFilter(
        reports: List<Report>,
        query: String,
        isian: FilterBeranda
    ): List<Report> {
        val normal = query.trim().lowercase()
        val batasWaktu = isian.waktu.millis?.let { System.currentTimeMillis() - it }

        val hasil = reports.filter { report ->
            (isian.type == null || report.type == isian.type) &&
                (isian.kategori.isEmpty() || report.category in isian.kategori) &&
                (isian.status == null || report.status == isian.status) &&
                (batasWaktu == null || report.createdAt >= batasWaktu) &&
                (isian.pos == null || report.pos?.name == isian.pos) &&
                (isian.gedung == null ||
                    report.lastSeenLocation.contains(isian.gedung, ignoreCase = true)) &&
                (normal.isEmpty() ||
                    report.title.lowercase().contains(normal) ||
                    report.description.lowercase().contains(normal) ||
                    report.lastSeenLocation.lowercase().contains(normal))
        }

        // Pengurutan setelah penyaringan: terbaru berarti terbaru di antara
        // hasil filter, bukan di antara seluruh laporan.
        return when (isian.urutan) {
            Urutan.TERBARU -> hasil.sortedByDescending { it.createdAt }
            Urutan.TERLAMA -> hasil.sortedBy { it.createdAt }
            Urutan.ABJAD -> hasil.sortedBy { it.title.lowercase() }
        }
    }

    private companion object {
        const val TAG_FOTO = "Lens"
    }
}
