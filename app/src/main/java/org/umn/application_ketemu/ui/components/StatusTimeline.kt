package org.umn.application_ketemu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.umn.application_ketemu.R
import org.umn.application_ketemu.core.util.RelativeTime
import org.umn.application_ketemu.domain.model.KeadaanTahap
import org.umn.application_ketemu.domain.model.Report
import org.umn.application_ketemu.domain.model.TahapPerjalanan
import org.umn.application_ketemu.domain.model.perjalananBarang

/**
 * Timeline "Perjalanan Barang".
 *
 * Sejak db/0052 daftar tahap TIDAK lagi diambil dari `ReportStatus.entries`,
 * melainkan dari [perjalananBarang] — alur HILANG dan TEMUAN dipisah karena
 * jalurnya memang berbeda (laporan hilang tidak pernah lewat pos penitipan).
 *
 * Aturan tampilan:
 *  - tahap SELESAI: bulatan penuh berwarna aksen + waktu kejadian bila ada,
 *  - tahap SEKARANG: cincin berwarna aksen dengan titik tengah, judul tebal,
 *  - tahap AKAN_DATANG: bulatan netral, tanpa label "Menunggu" yang membingungkan.
 */
@Composable
fun StatusTimeline(
    report: Report,
    tahap: List<TahapPerjalanan>,
    modifier: Modifier = Modifier
) {
    val accent = reportStatusColor(report.status)
    val daftar = tahap.ifEmpty { perjalananBarang(report) }

    Column(
        modifier = modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        Text(
            text = stringResource(R.string.report_timeline_title),
            style = MaterialTheme.typography.titleMedium
        )

        Column(modifier = Modifier.padding(top = 12.dp)) {
            daftar.forEachIndexed { index, item ->
                val berikutnya = daftar.getOrNull(index + 1)
                TimelineStep(
                    item = item,
                    accent = accent,
                    isLast = index == daftar.lastIndex,
                    sambunganAktif = berikutnya != null &&
                        berikutnya.keadaan != KeadaanTahap.AKAN_DATANG
                )
            }
        }
    }
}

@Composable
private fun TimelineStep(
    item: TahapPerjalanan,
    accent: androidx.compose.ui.graphics.Color,
    isLast: Boolean,
    sambunganAktif: Boolean
) {
    val tercapai = item.keadaan != KeadaanTahap.AKAN_DATANG
    val sedangBerjalan = item.keadaan == KeadaanTahap.SEKARANG
    val subtitle = listOfNotNull(
        item.waktu?.let { RelativeTime.format(it) },
        item.keterangan?.takeIf { it.isNotBlank() }
    ).joinToString(" · ")

    Row {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .then(
                        when (item.keadaan) {
                            KeadaanTahap.SELESAI ->
                                Modifier.background(accent)
                            KeadaanTahap.SEKARANG ->
                                Modifier
                                    .border(2.dp, accent, CircleShape)
                                    .background(
                                        MaterialTheme.colorScheme.surface,
                                        CircleShape
                                    )
                            KeadaanTahap.AKAN_DATANG ->
                                Modifier.background(MaterialTheme.colorScheme.outlineVariant)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (sedangBerjalan) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                }
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(32.dp)
                        .background(
                            if (sambunganAktif) accent.copy(alpha = 0.4f)
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                )
            }
        }

        Column(modifier = Modifier.padding(start = 12.dp, bottom = 10.dp)) {
            Text(
                text = item.judul,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (sedangBerjalan) FontWeight.SemiBold else FontWeight.Normal,
                color = if (tercapai) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
