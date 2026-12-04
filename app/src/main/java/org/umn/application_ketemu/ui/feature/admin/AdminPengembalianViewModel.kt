package org.umn.application_ketemu.ui.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.umn.application_ketemu.data.session.SessionStore
import org.umn.application_ketemu.domain.model.Claim
import org.umn.application_ketemu.domain.model.ClaimStatus
import org.umn.application_ketemu.domain.model.ItemType
import org.umn.application_ketemu.domain.model.Report
import org.umn.application_ketemu.domain.model.ReportCategory
import org.umn.application_ketemu.domain.model.ReportStatus
import org.umn.application_ketemu.domain.model.UserProfile
import org.umn.application_ketemu.domain.repository.ClaimRepository
import org.umn.application_ketemu.domain.repository.ReportRepository
import org.umn.application_ketemu.domain.repository.UserRepository

/** Rentang waktu yang bisa dipilih pada halaman statistik. */
enum class PeriodeStatistik(val hari: Int, val label: String) {
    TIGA_PULUH(30, "30 hari"),
    SEMBILAN_PULUH(90, "90 hari"),
    SEMUA(0, "Semua");

    /** `true` bila laporan berumur [umurMs] masih masuk periode ini. */
    fun mencakup(umurMs: Long): Boolean =
        hari == 0 || umurMs <= hari.toLong() * HARI_MS
}

private const val HARI_MS = 24L * 60L * 60L * 1000L

/** Satu baris peringkat (fakultas / kategori / lokasi). */
data class BarisPeringkat(
    val label: String,
    val jumlah: Int,
    val kembali: Int
) {
    /** Persentase yang kembali dari kelompok ini (0–100). */
    val rasio: Int get() = if (jumlah == 0) 0 else (kembali * 100) / jumlah
}

/** Satu tahap corong (funnel) proses barang temuan. */
data class TahapFunnel(
    val label: String,
    val jumlah: Int,
    /** Persentase terhadap tahap pertama (0–100). */
    val persenAwal: Int,
    /** Persentase terhadap tahap tepat sebelumnya (0–100). */
    val persenSebelum: Int
)

/** Satu bulan pada grafik tren. */
data class BulanTren(
    val label: String,
    val hilang: Int,
    val temuan: Int,
    val selesai: Int
)

/** Satu baris daftar "perlu tindak lanjut". */
data class TindakLanjut(
    val reportId: String,
    val judul: String,
    val alasan: String,
    val hari: Long
)

/**
 * Seluruh angka halaman statistik pengembalian.
 *
 * Definisi yang dipakai (sengaja eksplisit supaya angka tidak ditafsirkan
 * berbeda oleh petugas):
 *  - [tingkatPemulihan] = laporan HILANG yang berakhir SELESAI_DIKLAIM ÷
 *    seluruh laporan HILANG pada periode. Menjawab "kalau saya kehilangan,
 *    seberapa besar peluang ketemu?".
 *  - [tingkatPenyaluran] = laporan TEMUAN yang sudah diambil pemilik ÷ laporan
 *    TEMUAN yang sudah diverifikasi. Menjawab "barang titipan seberapa sering
 *    kembali?".
 *  - [medianHariKembali] memakai median (bukan rata-rata) supaya satu kasus
 *    ekstrem tidak menggeser seluruh angka.
 */
data class StatistikUiState(
    val periode: PeriodeStatistik = PeriodeStatistik.TIGA_PULUH,
    val total: Int = 0,
    val hilang: Int = 0,
    val temuan: Int = 0,
    val tingkatPemulihan: Int = 0,
    val tingkatPenyaluran: Int = 0,
    /** Median hari dari laporan dibuat sampai barang diserahkan; null bila belum ada. */
    val medianHariKembali: Int? = null,
    // --- Keadaan saat ini (tidak dibatasi periode) ---
    val diPos: Int = 0,
    val menungguVerifikasi: Int = 0,
    val diPosLebihTujuhHari: Int = 0,
    val klaimMenunggu: Int = 0,
    // --- Rincian ---
    val tren: List<BulanTren> = emptyList(),
    val funnel: List<TahapFunnel> = emptyList(),
    val perFakultas: List<BarisPeringkat> = emptyList(),
    val perKategori: List<BarisPeringkat> = emptyList(),
    val perLokasi: List<BarisPeringkat> = emptyList(),
    val tindakLanjut: List<TindakLanjut> = emptyList(),
    /** Laporan hilang milik akun yang tidak mengisi fakultas saat mendaftar. */
    val hilangTanpaFakultas: Int = 0
)

class AdminPengembalianViewModel(
    private val reportRepository: ReportRepository,
    claimRepository: ClaimRepository,
    userRepository: UserRepository,
    session: SessionStore
) : ViewModel() {

    private val periode = MutableStateFlow(PeriodeStatistik.TIGA_PULUH)

    val isAllowed: StateFlow<Boolean> = session.currentUser
        .map { it.role.canModerate }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = session.currentUser.value.role.canModerate
        )

    val uiState: StateFlow<StatistikUiState> = combine(
        reportRepository.observeReports(),
        reportRepository.observeArchivedReports(),
        claimRepository.observeClaims(),
        userRepository.observeUsers(),
        periode
    ) { aktif, arsip, claims, profil, rentang ->
        hitungStatistik(
            laporanAktif = aktif,
            laporanArsip = arsip,
            klaim = claims,
            profil = profil,
            periode = rentang,
            sekarang = System.currentTimeMillis()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatistikUiState()
    )

    fun ubahPeriode(baru: PeriodeStatistik) {
        periode.value = baru
    }

    /**
     * CSV untuk dibagikan ke dosen/pengelola kampus.
     *
     * Dibuat dari state yang sedang tampil, jadi isi berkas selalu sama dengan
     * layar — tidak ada angka yang dihitung ulang dengan rumus berbeda.
     */
    fun buatCsv(): String = csvStatistik(uiState.value)
}

/**
 * Menghitung seluruh angka statistik dari data mentah.
 *
 * Dipisah dari ViewModel agar bisa diuji tanpa coroutine/database; satu-satunya
 * sumber waktu adalah [sekarang] sehingga hasilnya deterministik.
 */
internal fun hitungStatistik(
    laporanAktif: List<Report>,
    laporanArsip: List<Report>,
    klaim: List<Claim>,
    profil: List<UserProfile>,
    periode: PeriodeStatistik,
    sekarang: Long
): StatistikUiState {
    val semua = laporanAktif + laporanArsip
    val padaPeriode = semua.filter { periode.mencakup(sekarang - it.createdAt) }
    val hilang = padaPeriode.filter { it.type == ItemType.LOST }
    val temuan = padaPeriode.filter { it.type == ItemType.FOUND }

    val hilangKembali = hilang.count { it.status == ReportStatus.SELESAI_DIKLAIM }
    val temuanTerverifikasi = temuan.filter { it.status != ReportStatus.DILAPORKAN }
    val temuanDiambil = temuanTerverifikasi.count { it.status == ReportStatus.SELESAI_DIKLAIM }

    // Median waktu kembali dihitung pada klaim yang barangnya benar-benar
    // diserahkan, dan hanya untuk laporan yang masuk periode terpilih.
    val idPadaPeriode = padaPeriode.mapTo(mutableSetOf()) { it.id }
    val laporanPerId = semua.associateBy { it.id }
    val durasiHari = klaim
        .filter { it.handedOverAt != null && it.reportId in idPadaPeriode }
        .mapNotNull { klaim ->
            val dibuat = laporanPerId[klaim.reportId]?.createdAt ?: return@mapNotNull null
            val selesai = klaim.handedOverAt ?: return@mapNotNull null
            ((selesai - dibuat).coerceAtLeast(0L)) / HARI_MS
        }

    val ambangMengendap = 7L * HARI_MS
    val fakultasPerPemilik = profil.associate { it.id to it.fakultas?.takeIf(String::isNotBlank) }

    return StatistikUiState(
        periode = periode,
        total = padaPeriode.size,
        hilang = hilang.size,
        temuan = temuan.size,
        tingkatPemulihan = persen(hilangKembali, hilang.size),
        tingkatPenyaluran = persen(temuanDiambil, temuanTerverifikasi.size),
        medianHariKembali = median(durasiHari)?.toInt(),
        diPos = laporanAktif.count {
            it.status == ReportStatus.DISERAHKAN_KE_POS || it.status == ReportStatus.SIAP_DIAMBIL
        },
        menungguVerifikasi = laporanAktif.count {
            it.type == ItemType.FOUND && it.status == ReportStatus.DILAPORKAN
        },
        diPosLebihTujuhHari = laporanAktif.count {
            (it.status == ReportStatus.DISERAHKAN_KE_POS || it.status == ReportStatus.SIAP_DIAMBIL) &&
                sekarang - it.updatedAt > ambangMengendap
        },
        klaimMenunggu = klaim.count { it.status == ClaimStatus.MENUNGGU },
        tren = trenBulanan(semua, sekarang),
        funnel = funnelTemuan(temuan),
        perFakultas = peringkatFakultas(hilang, fakultasPerPemilik),
        perKategori = peringkat(
            padaPeriode,
            kunci = { labelKategori(it.category) }
        ),
        perLokasi = peringkat(
            padaPeriode,
            kunci = {
                it.pos?.name ?: it.lastSeenLocation.trim().ifBlank { "Tanpa lokasi" }
                    .lowercase().replaceFirstChar { c -> c.uppercase() }
            }
        ),
        tindakLanjut = daftarTindakLanjut(laporanAktif, klaim, laporanPerId, sekarang),
        hilangTanpaFakultas = hilang.count { fakultasPerPemilik[it.ownerId] == null }
    )
}

private fun persen(bagian: Int, total: Int): Int =
    if (total <= 0) 0 else (bagian * 100) / total

/** Median bulat; rata-rata dua nilai tengah bila jumlahnya genap. */
internal fun median(nilai: List<Long>): Long? {
    if (nilai.isEmpty()) return null
    val urut = nilai.sorted()
    val tengah = urut.size / 2
    return if (urut.size % 2 == 1) {
        urut[tengah]
    } else {
        (urut[tengah - 1] + urut[tengah]) / 2
    }
}

/** Corong barang temuan: dilaporkan → terverifikasi → siap diambil → selesai. */
private fun funnelTemuan(temuan: List<Report>): List<TahapFunnel> {
    val tahap = listOf(
        "Dilaporkan" to { _: Report -> true },
        "Diverifikasi" to { r: Report -> r.status != ReportStatus.DILAPORKAN },
        "Siap diambil" to { r: Report ->
            r.status == ReportStatus.SIAP_DIAMBIL || r.status == ReportStatus.SELESAI_DIKLAIM
        },
        "Selesai" to { r: Report -> r.status == ReportStatus.SELESAI_DIKLAIM }
    )

    var sebelumnya = temuan.size
    return tahap.mapIndexed { index, (label, syarat) ->
        val jumlah = temuan.count(syarat)
        val hasil = TahapFunnel(
            label = label,
            jumlah = jumlah,
            persenAwal = persen(jumlah, temuan.size),
            persenSebelum = if (index == 0) 100 else persen(jumlah, sebelumnya)
        )
        sebelumnya = jumlah
        hasil
    }
}

/** Tren 6 bulan terakhir; selesai dihitung dari bulan `updatedAt`. */
private fun trenBulanan(semua: List<Report>, sekarang: Long): List<BulanTren> {
    val zona = ZoneId.systemDefault()
    val bulanIni = Instant.ofEpochMilli(sekarang).atZone(zona).toLocalDate()
        .withDayOfMonth(1)
    val formatter = DateTimeFormatter.ofPattern("MMM", Locale.forLanguageTag("id-ID"))

    return (5 downTo 0).map { mundur ->
        val awal = bulanIni.minusMonths(mundur.toLong())
        val akhir = awal.plusMonths(1)
        val awalMs = awal.atStartOfDay(zona).toInstant().toEpochMilli()
        val akhirMs = akhir.atStartOfDay(zona).toInstant().toEpochMilli()
        val dalamBulan = semua.filter { it.createdAt >= awalMs && it.createdAt < akhirMs }
        BulanTren(
            label = awal.format(formatter).replaceFirstChar { it.uppercase() },
            hilang = dalamBulan.count { it.type == ItemType.LOST },
            temuan = dalamBulan.count { it.type == ItemType.FOUND },
            selesai = semua.count {
                it.status == ReportStatus.SELESAI_DIKLAIM &&
                    it.updatedAt >= awalMs && it.updatedAt < akhirMs
            }
        )
    }
}

private fun peringkat(
    laporan: List<Report>,
    kunci: (Report) -> String,
    batas: Int = 5
): List<BarisPeringkat> = laporan
    .groupBy(kunci)
    .map { (label, isi) ->
        BarisPeringkat(
            label = label,
            jumlah = isi.size,
            kembali = isi.count { it.status == ReportStatus.SELESAI_DIKLAIM }
        )
    }
    .sortedWith(compareByDescending<BarisPeringkat> { it.jumlah }.thenBy { it.label })
    .take(batas)

/**
 * Fakultas pemilik laporan hilang. Akun yang tidak mengisi fakultas (mis. akun
 * lama atau petugas) tidak dimasukkan ke peringkat; jumlahnya dilaporkan
 * terpisah agar pembaca tahu angkanya tidak mencakup semua laporan.
 */
private fun peringkatFakultas(
    hilang: List<Report>,
    fakultasPerPemilik: Map<String, String?>
): List<BarisPeringkat> = hilang
    .mapNotNull { laporan ->
        fakultasPerPemilik[laporan.ownerId]?.let { fakultas -> fakultas to laporan }
    }
    .groupBy({ it.first }, { it.second })
    .map { (fakultas, isi) ->
        BarisPeringkat(
            label = fakultas,
            jumlah = isi.size,
            kembali = isi.count { it.status == ReportStatus.SELESAI_DIKLAIM }
        )
    }
    .sortedWith(compareByDescending<BarisPeringkat> { it.jumlah }.thenBy { it.label })
    .take(5)

/** Laporan yang butuh tindakan: mengendap di pos > 7 hari atau klaim > 2 hari. */
private fun daftarTindakLanjut(
    laporanAktif: List<Report>,
    klaim: List<Claim>,
    laporanPerId: Map<String, Report>,
    sekarang: Long,
    batas: Int = 8
): List<TindakLanjut> {
    val ambangPos = 7L * HARI_MS
    val ambangKlaim = 2L * HARI_MS

    val mengendap = laporanAktif
        .filter {
            (it.status == ReportStatus.DISERAHKAN_KE_POS || it.status == ReportStatus.SIAP_DIAMBIL) &&
                sekarang - it.updatedAt > ambangPos
        }
        .map {
            TindakLanjut(
                reportId = it.id,
                judul = it.title,
                alasan = "Belum diambil",
                hari = (sekarang - it.updatedAt) / HARI_MS
            )
        }

    val klaimLama = klaim
        .filter { it.status == ClaimStatus.MENUNGGU && sekarang - it.createdAt > ambangKlaim }
        .map {
            TindakLanjut(
                reportId = it.reportId,
                judul = laporanPerId[it.reportId]?.title ?: it.reportTitle,
                alasan = "Klaim belum diputuskan",
                hari = (sekarang - it.createdAt) / HARI_MS
            )
        }

    return (mengendap + klaimLama)
        .distinctBy { it.reportId }
        .sortedByDescending { it.hari }
        .take(batas)
}

@androidx.annotation.VisibleForTesting
internal fun labelKategori(kategori: ReportCategory): String = when (kategori) {
    ReportCategory.ELEKTRONIK -> "Elektronik"
    ReportCategory.DOKUMEN -> "Dokumen"
    ReportCategory.AKSESORIS -> "Aksesoris"
    ReportCategory.LAINNYA -> "Lainnya"
}

/**
 * CSV statistik. Diberi pemisah koma dan tanda kutip pada teks bebas
 * (judul/lokasi) supaya aman dibuka di Excel/Google Sheets.
 */
internal fun csvStatistik(state: StatistikUiState, sekarang: Long = System.currentTimeMillis()): String {
    fun baris(vararg kolom: String) = kolom.joinToString(",") { sel ->
        if (sel.contains(',') || sel.contains('"') || sel.contains('\n')) {
            "\"" + sel.replace("\"", "\"\"") + "\""
        } else {
            sel
        }
    }

    val csv = StringBuilder()
    val tanggal = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.forLanguageTag("id-ID"))
        .format(java.util.Date(sekarang))
    csv.appendLine(baris("Statistik pengembalian KETEMU"))
    csv.appendLine(baris("Periode", state.periode.label, "Dibuat", tanggal))
    csv.appendLine()
    csv.appendLine(baris("Metrik", "Nilai"))
    csv.appendLine(baris("Total laporan", state.total.toString()))
    csv.appendLine(baris("Laporan hilang", state.hilang.toString()))
    csv.appendLine(baris("Laporan temuan", state.temuan.toString()))
    csv.appendLine(baris("Tingkat pemulihan (%)", state.tingkatPemulihan.toString()))
    csv.appendLine(baris("Tingkat penyaluran (%)", state.tingkatPenyaluran.toString()))
    csv.appendLine(baris("Median waktu kembali (hari)", state.medianHariKembali?.toString() ?: ""))
    csv.appendLine(baris("Barang sedang di pos", state.diPos.toString()))
    csv.appendLine(baris("Menunggu verifikasi", state.menungguVerifikasi.toString()))
    csv.appendLine(baris("Di pos > 7 hari", state.diPosLebihTujuhHari.toString()))
    csv.appendLine(baris("Klaim menunggu", state.klaimMenunggu.toString()))
    csv.appendLine()
    csv.appendLine(baris("Fakultas", "Laporan hilang", "Kembali", "Rasio (%)"))
    state.perFakultas.forEach {
        csv.appendLine(baris(it.label, it.jumlah.toString(), it.kembali.toString(), it.rasio.toString()))
    }
    csv.appendLine()
    csv.appendLine(baris("Kategori", "Laporan", "Kembali", "Rasio (%)"))
    state.perKategori.forEach {
        csv.appendLine(baris(it.label, it.jumlah.toString(), it.kembali.toString(), it.rasio.toString()))
    }
    csv.appendLine()
    csv.appendLine(baris("Lokasi", "Laporan", "Kembali", "Rasio (%)"))
    state.perLokasi.forEach {
        csv.appendLine(baris(it.label, it.jumlah.toString(), it.kembali.toString(), it.rasio.toString()))
    }
    csv.appendLine()
    csv.appendLine(baris("Bulan", "Hilang", "Temuan", "Selesai"))
    state.tren.forEach {
        csv.appendLine(baris(it.label, it.hilang.toString(), it.temuan.toString(), it.selesai.toString()))
    }
    return csv.toString()
}
