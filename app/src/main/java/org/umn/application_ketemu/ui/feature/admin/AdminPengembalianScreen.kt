package org.umn.application_ketemu.ui.feature.admin

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.io.File
import org.umn.application_ketemu.R
import org.umn.application_ketemu.ui.theme.BrandOrange
import org.umn.application_ketemu.ui.theme.BrandTeal
import org.umn.application_ketemu.ui.theme.BrandTealDark

/** Warna tetap untuk kategori tren agar legenda dan batang tidak berbeda. */
private val WarnaSelesai = BrandTeal

/**
 * Halaman statistik "Tingkat pengembalian".
 *
 * Sebelumnya kartu KPI di dashboard hanya membuka Moderasi karena halaman ini
 * belum ada. Angka dihitung di [AdminPengembalianViewModel] dari data nyata
 * (laporan, klaim, profil) — tidak ada nilai contoh.
 */
@Composable
fun AdminPengembalianScreen(
    viewModel: AdminPengembalianViewModel,
    onBack: (() -> Unit)? = null,
    onOpenReport: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val allowed by viewModel.isAllowed.collectAsStateWithLifecycle()
    val context = LocalContext.current

    if (!allowed) {
        AdminScaffold(title = "Statistik pengembalian", onBack = onBack) { padding ->
            AdminAccessDenied(modifier = Modifier.padding(padding))
        }
        return
    }

    AdminScaffold(title = "Statistik pengembalian", onBack = onBack) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp)
        ) {
            // ---------- Periode + ekspor ----------
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PeriodeStatistik.entries.forEach { periode ->
                    FilterChip(
                        selected = state.periode == periode,
                        onClick = { viewModel.ubahPeriode(periode) },
                        label = { Text(periode.label) },
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                OutlinedButton(
                    onClick = { bagikanCsv(context, viewModel.buatCsv()) }
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text("CSV", style = MaterialTheme.typography.labelMedium)
                }
            }

            Spacer(Modifier.height(10.dp))

            // ---------- Kartu angka utama ----------
            PanelKpiGrid(
                item = listOf(
                    KpiPanel(
                        judul = "Total laporan",
                        nilai = state.total.toString(),
                        ikonRes = R.drawable.ic_admin_document,
                        petunjuk = "",
                        warnaIkon = BrandTeal
                    ),
                    KpiPanel(
                        judul = "Laporan hilang",
                        nilai = state.hilang.toString(),
                        ikonRes = R.drawable.ic_admin_history,
                        petunjuk = "",
                        warnaIkon = BrandOrange
                    ),
                    KpiPanel(
                        judul = "Laporan temuan",
                        nilai = state.temuan.toString(),
                        ikonRes = R.drawable.ic_admin_archive,
                        petunjuk = "",
                        warnaIkon = BrandTealDark
                    ),
                    KpiPanel(
                        judul = "Tingkat pemulihan",
                        nilai = "${state.tingkatPemulihan}%",
                        ikonRes = R.drawable.ic_admin_clipboard_check,
                        petunjuk = "",
                        warnaIkon = WarnaSelesai
                    ),
                    KpiPanel(
                        judul = "Tingkat penyaluran",
                        nilai = "${state.tingkatPenyaluran}%",
                        ikonRes = R.drawable.ic_admin_moderation,
                        petunjuk = "",
                        warnaIkon = BrandTeal
                    ),
                    KpiPanel(
                        judul = "Median waktu kembali",
                        nilai = state.medianHariKembali?.let { "$it hari" } ?: "—",
                        ikonRes = R.drawable.ic_admin_hourglass,
                        petunjuk = "",
                        warnaIkon = BrandOrange
                    )
                )
            )

            Spacer(Modifier.height(12.dp))
            KeadaanSekarangCard(state)

            Spacer(Modifier.height(20.dp))
            AdminSectionHeader(title = "Tren 6 bulan")
            Spacer(Modifier.height(8.dp))
            TrenCard(state.tren)

            Spacer(Modifier.height(20.dp))
            AdminSectionHeader(title = "Perjalanan barang temuan")
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Berapa banyak temuan yang lolos tiap tahap. Selisih antar tahap " +
                    "menunjukkan di mana barang berhenti.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            FunnelCard(state.funnel)

            Spacer(Modifier.height(20.dp))
            AdminSectionHeader(
                title = "Fakultas paling sering kehilangan",
                trailing = {
                    Text(
                        text = "Top 5",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            )
            Spacer(Modifier.height(8.dp))
            PeringkatCard(state.perFakultas, kosong = "Belum ada laporan hilang pada periode ini.")
            if (state.hilangTanpaFakultas > 0) {
                Spacer(Modifier.height(6.dp))
                AdminHintRow(
                    text = "${state.hilangTanpaFakultas} laporan hilang berasal dari akun yang " +
                        "tidak mengisi fakultas, jadi tidak ikut peringkat."
                )
            }

            Spacer(Modifier.height(20.dp))
            AdminSectionHeader(title = "Kategori barang")
            Spacer(Modifier.height(8.dp))
            PeringkatCard(state.perKategori, kosong = "Belum ada laporan pada periode ini.")

            Spacer(Modifier.height(20.dp))
            AdminSectionHeader(title = "Lokasi kejadian")
            Spacer(Modifier.height(8.dp))
            PeringkatCard(state.perLokasi, kosong = "Belum ada laporan pada periode ini.")

            if (state.tindakLanjut.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                AdminSectionHeader(title = "Perlu tindak lanjut")
                Spacer(Modifier.height(8.dp))
                TindakLanjutCard(state.tindakLanjut, onOpenReport)
            }
        }
    }
}

/** Empat angka keadaan saat ini; tidak dibatasi periode karena ini kondisi nyata. */
@Composable
private fun KeadaanSekarangCard(state: StatistikUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            AngkaKecil(state.diPos.toString(), "Saat ini di pos")
            AngkaKecil(state.menungguVerifikasi.toString(), "Menunggu verifikasi")
            AngkaKecil(state.diPosLebihTujuhHari.toString(), "> 7 hari di pos")
            AngkaKecil(state.klaimMenunggu.toString(), "Klaim menunggu")
        }
    }
}

@Composable
private fun AngkaKecil(nilai: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 4.dp)) {
        Text(
            text = nilai,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/** Grafik batang tiga seri per bulan (hilang, temuan, selesai). */
@Composable
private fun TrenCard(tren: List<BulanTren>) {
    val warnaHilang = MaterialTheme.colorScheme.tertiary
    val warnaTemuan = MaterialTheme.colorScheme.primary
    val warnaKisi = MaterialTheme.colorScheme.outlineVariant

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Legenda(warnaHilang, "Hilang")
                Legenda(warnaTemuan, "Temuan")
                Legenda(WarnaSelesai, "Selesai")
            }
            Spacer(Modifier.height(12.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                val maks = tren.maxOfOrNull { maxOf(it.hilang, it.temuan, it.selesai) }
                    ?.coerceAtLeast(1) ?: 1
                // Garis dasar tipis supaya batang kosong tetap terbaca sebagai nol.
                drawLine(
                    color = warnaKisi,
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                val grup = size.width / tren.size.coerceAtLeast(1)
                val lebarBatang = grup * 0.16f
                val jarak = grup * 0.03f

                tren.forEachIndexed { index, bulan ->
                    val awalX = index * grup + grup * 0.14f
                    listOf(
                        bulan.hilang to warnaHilang,
                        bulan.temuan to warnaTemuan,
                        bulan.selesai to WarnaSelesai
                    ).forEachIndexed { seri, (nilai, warna) ->
                        val tinggi = size.height * (nilai.toFloat() / maks)
                        if (tinggi > 0f) {
                            drawRoundRect(
                                color = warna,
                                topLeft = Offset(awalX + seri * (lebarBatang + jarak), size.height - tinggi),
                                size = Size(lebarBatang, tinggi),
                                cornerRadius = CornerRadius(3.dp.toPx())
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                tren.forEach { bulan ->
                    Text(
                        text = bulan.label,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun Legenda(warna: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(warna, CircleShape)
        )
        Spacer(Modifier.size(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Corong tahap barang temuan dengan penurunan antar tahap. */
@Composable
private fun FunnelCard(funnel: List<TahapFunnel>) {
    val warna = MaterialTheme.colorScheme.primary
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (funnel.all { it.jumlah == 0 }) {
                Text(
                    text = "Belum ada laporan temuan pada periode ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            funnel.forEachIndexed { index, tahap ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = tahap.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${tahap.jumlah}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                RoundedCornerShape(4.dp)
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(tahap.persenAwal / 100f)
                                .height(8.dp)
                                .background(warna, RoundedCornerShape(4.dp))
                        )
                    }
                    Text(
                        text = if (index == 0) {
                            "Titik awal periode ini"
                        } else {
                            "${tahap.persenAwal}% dari total · ${tahap.persenSebelum}% dari tahap sebelumnya"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** Peringkat generik: label, jumlah laporan, rasio yang kembali. */
@Composable
private fun PeringkatCard(daftar: List<BarisPeringkat>, kosong: String) {
    val warna = MaterialTheme.colorScheme.primary
    val maks = daftar.maxOfOrNull { it.jumlah }?.coerceAtLeast(1) ?: 1

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (daftar.isEmpty()) {
                Text(
                    text = kosong,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            daftar.forEachIndexed { index, baris ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${index + 1}",
                            modifier = Modifier
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                    CircleShape
                                )
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = baris.label,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${baris.jumlah} · ${baris.kembali} kembali (${baris.rasio}%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                RoundedCornerShape(3.dp)
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(baris.jumlah.toFloat() / maks)
                                .height(6.dp)
                                .background(warna, RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
        }
    }
}

/** Daftar laporan yang mengendap / klaim yang lama menunggu; bisa diketuk. */
@Composable
private fun TindakLanjutCard(daftar: List<TindakLanjut>, onOpenReport: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            daftar.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenReport(item.reportId) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.judul,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${item.alasan} · ${item.hari} hari",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Menulis CSV ke folder cache lalu membuka lembar berbagi Android.
 *
 * Folder `exports/` didaftarkan pada `res/xml/file_paths.xml` supaya bisa
 * dibagikan lewat FileProvider tanpa membocorkan path internal aplikasi.
 */
private fun bagikanCsv(context: Context, isi: String) {
    val folder = File(context.cacheDir, "exports").apply { mkdirs() }
    val berkas = File(folder, "statistik-ketemu.csv").apply { writeText(isi) }
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        berkas
    )
    val kirim = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(kirim, "Bagikan CSV statistik"))
}
