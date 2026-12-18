package org.umn.application_ketemu.ui.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import org.umn.application_ketemu.ui.theme.LocalTemaGelap
import org.umn.application_ketemu.R
import org.umn.application_ketemu.core.util.RelativeTime
import org.umn.application_ketemu.domain.model.ItemType
import org.umn.application_ketemu.domain.model.Report
import org.umn.application_ketemu.domain.model.ReportStatus
import org.umn.application_ketemu.domain.model.SyncStatus
import org.umn.application_ketemu.ui.components.SyncStatusChip
import org.umn.application_ketemu.ui.components.FotoZoomDialog
import org.umn.application_ketemu.ui.components.labelKategori
import org.umn.application_ketemu.ui.components.reportStatusColor
import org.umn.application_ketemu.ui.components.reportStatusLabel
import org.umn.application_ketemu.ui.theme.BrandOrange
import org.umn.application_ketemu.ui.theme.BrandOrangeSoft
import org.umn.application_ketemu.ui.theme.BrandTeal
import org.umn.application_ketemu.ui.theme.BrandTealDeep
import org.umn.application_ketemu.ui.theme.BrandTealSoft

/**
 * Kartu laporan pada umpan Beranda, mengikuti purwarupa KETEMU:
 * foto 80dp di kiri, chip kategori + waktu, judul, lokasi bergaris pin,
 * badge status + pelapor, lalu satu tombol aksi di bagian bawah.
 *
 * Semua aksi mengarah ke halaman Detail karena di sanalah alur klaim, chat,
 * dan status klaim yang sesungguhnya berada. Dengan begitu tombol tidak pernah
 * menjanjikan tindakan yang belum tersedia.
 */
@Composable
fun BerandaReportCard(
    report: Report,
    currentUserId: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pengguna: org.umn.application_ketemu.domain.model.UserProfile? = null,
    klaimSaya: org.umn.application_ketemu.domain.model.Claim? = null,
    klaimTerkait: org.umn.application_ketemu.domain.model.Claim? = null
) {
    // Status & aksi kartu mengikuti keadaan nyata pengguna (klaim ditinjau /
    // disetujui / ditolak, petugas, milik sendiri) — sumber sama dengan Detail.
    val statusKartu = org.umn.application_ketemu.domain.model.statusTampil(report, klaimTerkait)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .border(
                width = 1.dp,
                color = BrandTeal.copy(alpha = 0.15f),
                shape = MaterialTheme.shapes.medium
            )
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BerandaThumbnail(report = report)

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (LocalTemaGelap.current) {
                                BrandTeal.copy(alpha = 0.22f)
                            } else {
                                BrandTealSoft
                            }
                        ) {
                            Text(
                                text = labelKategori(report.category),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (LocalTemaGelap.current) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    BrandTealDeep
                                }
                            )
                        }
                        Text(
                            text = RelativeTime.format(report.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }

                    Text(
                        text = report.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Place,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = BrandOrange
                        )
                        Text(
                            text = report.lastSeenLocation,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(status = statusKartu)
                        if (report.syncStatus != SyncStatus.SYNCED) {
                            SyncStatusChip(syncStatus = report.syncStatus)
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = BrandTeal
                        )
                        Text(
                            text = report.ownerName,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            AksiKartu(
                report = report,
                currentUserId = currentUserId,
                pengguna = pengguna,
                klaimSaya = klaimSaya,
                klaimTerkait = klaimTerkait,
                onClick = onClick
            )
        }
    }
}

/** Badge status: latar warna status dengan alpha rendah + garis tepi senada. */
@Composable
private fun StatusBadge(status: ReportStatus) {
    val accent = reportStatusColor(status)
    val dark = LocalTemaGelap.current
    Surface(
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = if (dark) 0.20f else 0.14f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            accent.copy(alpha = if (dark) 0.50f else 0.35f)
        )
    ) {
        Text(
            text = stringResource(reportStatusLabel(status)),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}

/**
 * Tombol aksi kartu. Label mengikuti keadaan laporan supaya pengguna tahu
 * langkah berikutnya sebelum membuka Detail.
 */
@Composable
private fun AksiKartu(
    report: Report,
    currentUserId: String,
    pengguna: org.umn.application_ketemu.domain.model.UserProfile?,
    klaimSaya: org.umn.application_ketemu.domain.model.Claim?,
    klaimTerkait: org.umn.application_ketemu.domain.model.Claim?,
    onClick: () -> Unit
) {
    val aksi = if (pengguna != null) {
        org.umn.application_ketemu.domain.model.aksiBeranda(
            report = report,
            pengguna = pengguna,
            klaimSaya = klaimSaya,
            klaimTerkaitHilang = klaimTerkait
        )
    } else if (report.status == ReportStatus.SELESAI_DIKLAIM) {
        org.umn.application_ketemu.domain.model.AksiBeranda.TELAH_DIKEMBALIKAN
    } else if (report.ownerId == currentUserId) {
        org.umn.application_ketemu.domain.model.AksiBeranda.LIHAT_LAPORAN_SAYA
    } else if (report.type == ItemType.FOUND) {
        org.umn.application_ketemu.domain.model.AksiBeranda.KLAIM_BARANG
    } else {
        org.umn.application_ketemu.domain.model.AksiBeranda.TELUSURI_HILANG
    }

    if (aksi == org.umn.application_ketemu.domain.model.AksiBeranda.TELAH_DIKEMBALIKAN) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                text = stringResource(R.string.home_card_done),
                modifier = Modifier.padding(vertical = 9.dp),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
        return
    }

    val dark = LocalTemaGelap.current
    val label: Int
    val container: androidx.compose.ui.graphics.Color
    val content: androidx.compose.ui.graphics.Color

    when (aksi) {
        org.umn.application_ketemu.domain.model.AksiBeranda.LIHAT_LAPORAN_SAYA -> {
            label = R.string.home_card_see_my_report
            container = if (dark) BrandTeal.copy(alpha = 0.20f) else BrandTealSoft
            content = if (dark) MaterialTheme.colorScheme.primary else BrandTealDeep
        }

        org.umn.application_ketemu.domain.model.AksiBeranda.KLAIM_BARANG -> {
            label = R.string.home_card_claim
            container = BrandTeal
            content = androidx.compose.ui.graphics.Color.White
        }

        org.umn.application_ketemu.domain.model.AksiBeranda.KLAIM_DITINJAU -> {
            label = R.string.home_card_claim_pending
            container = if (dark) BrandOrange.copy(alpha = 0.20f) else BrandOrangeSoft
            content = if (dark) MaterialTheme.colorScheme.tertiary else BrandOrange
        }

        org.umn.application_ketemu.domain.model.AksiBeranda.AMBIL_BARANG -> {
            label = R.string.home_card_claim_approved
            container = BrandTeal
            content = androidx.compose.ui.graphics.Color.White
        }

        org.umn.application_ketemu.domain.model.AksiBeranda.KLAIM_DITOLAK -> {
            label = R.string.home_card_claim_rejected
            container = MaterialTheme.colorScheme.errorContainer
            content = MaterialTheme.colorScheme.onErrorContainer
        }

        org.umn.application_ketemu.domain.model.AksiBeranda.SUDAH_DIKLAIM_ORANG -> {
            label = R.string.home_card_already_claimed
            container = MaterialTheme.colorScheme.surfaceContainerHigh
            content = MaterialTheme.colorScheme.onSurfaceVariant
        }

        org.umn.application_ketemu.domain.model.AksiBeranda.TELUSURI_HILANG -> {
            label = R.string.home_card_see_lost
            container = if (dark) BrandOrange.copy(alpha = 0.20f) else BrandOrangeSoft
            content = if (dark) MaterialTheme.colorScheme.tertiary else BrandOrange
        }

        else -> {
            label = R.string.home_card_view_detail
            container = MaterialTheme.colorScheme.surfaceContainerHigh
            content = MaterialTheme.colorScheme.onSurfaceVariant
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = container
    ) {
        Text(
            text = stringResource(label),
            modifier = Modifier.padding(vertical = 9.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = content,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

/** Foto 80dp; bila foto belum ada atau gagal dimuat, tampilkan penanda kamera. */
@Composable
private fun BerandaThumbnail(report: Report) {
    var gagalMuat by remember(report.photoUri) { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val foto = report.photoUri?.takeIf { it.isNotBlank() }
    val adaFoto = foto != null && !gagalMuat
    // Ketuk thumbnail untuk memperbesar foto; sisa kartu tetap membuka detail.
    var tampilZoom by remember { mutableStateOf(false) }
    val labelPerbesar = stringResource(R.string.report_photo_tap_zoom)

    Box(
        modifier = Modifier
            .size(80.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .then(
                if (adaFoto) Modifier.clickable(onClickLabel = labelPerbesar) { tampilZoom = true }
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!adaFoto) {
            Icon(
                painter = painterResource(R.drawable.ic_camera),
                contentDescription = stringResource(R.string.report_photo_empty),
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            AsyncImage(
                model = foto,
                contentDescription = report.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(80.dp),
                onState = { keadaan ->
                    if (keadaan is AsyncImagePainter.State.Error) gagalMuat = true
                }
            )
        }
    }

    if (tampilZoom && adaFoto) {
        FotoZoomDialog(
            uri = foto,
            judul = report.title,
            onDismiss = { tampilZoom = false }
        )
    }
}
