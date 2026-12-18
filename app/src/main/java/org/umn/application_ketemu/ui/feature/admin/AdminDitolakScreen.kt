package org.umn.application_ketemu.ui.feature.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.umn.application_ketemu.core.util.RelativeTime
import org.umn.application_ketemu.domain.model.BATAS_PENOLAKAN_KLAIM
import org.umn.application_ketemu.domain.model.ResolusiKetemu
import org.umn.application_ketemu.domain.model.labelAlasanTolak

/**
 * Tab "Ditolak" di Panel Petugas (SATPAM & ADMIN).
 *
 * Satu tempat untuk dua hal yang diputus "tidak" oleh petugas dan sebelumnya
 * hilang dari panel: klaim yang ditolak (lengkap dengan urutan penolakan &
 * sisa kesempatan klaim ulang, maks. 3 kali — db/0065) dan pengajuan "barang
 * sudah ketemu" yang ditolak. Bersifat catatan/riwayat; tidak ada aksi balik.
 */
@Composable
fun AdminDitolakScreen(
    viewModel: AdminDitolakViewModel,
    modifier: Modifier = Modifier
) {
    val klaim by viewModel.klaimDitolak.collectAsStateWithLifecycle()
    val resolusi by viewModel.resolusiDitolak.collectAsStateWithLifecycle()
    val allowed by viewModel.isAllowed.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            AdminScreenHeader(
                title = "Klaim & barang ditolak",
                subtitle = "Klaim yang ditolak petugas dan pengajuan \"barang sudah ketemu\" " +
                    "yang ditolak tetap tercatat di sini. Pengklaim yang ditolak masih boleh " +
                    "mengajukan ulang sampai $BATAS_PENOLAKAN_KLAIM kali untuk barang yang sama.",
                onBack = null
            )
        }

        if (!allowed) {
            item(key = "akses") { AdminAccessDenied() }
            return@LazyColumn
        }

        item(key = "judul-klaim") {
            AdminSectionHeader(title = "Klaim ditolak") {
                Text(
                    text = "${klaim.size} klaim",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (klaim.isEmpty()) {
            item(key = "klaim-kosong") {
                KartuKosong("Belum ada klaim yang ditolak petugas.")
            }
        } else {
            items(klaim, key = { "klaim-${it.klaim.id}" }) { item ->
                KartuKlaimDitolak(item)
            }
        }

        item(key = "judul-resolusi") {
            AdminSectionHeader(title = "Pengajuan \"barang sudah ketemu\" ditolak") {
                Text(
                    text = "${resolusi.size} pengajuan",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (resolusi.isEmpty()) {
            item(key = "resolusi-kosong") {
                KartuKosong("Belum ada pengajuan \"barang sudah ketemu\" yang ditolak petugas.")
            }
        } else {
            items(resolusi, key = { "resolusi-${it.id}" }) { item ->
                KartuResolusiDitolak(item)
            }
        }
    }
}

@Composable
private fun KartuKlaimDitolak(item: KlaimDitolak) {
    val klaim = item.klaim
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = klaim.reportTitle.ifBlank { "Laporan tanpa judul" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                ChipDitolak()
            }
            Text(
                text = "Pengklaim: ${klaim.claimantName}" +
                    if (klaim.claimantEmail.isNotBlank()) " · ${klaim.claimantEmail}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            labelAlasanTolak(klaim.rejectCode)?.let { alasan ->
                Text(
                    text = "Alasan penolakan: $alasan",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            klaim.decisionNote?.takeIf { it.isNotBlank() }?.let { catatan ->
                Text(
                    text = "Catatan petugas: $catatan",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(
                text = "Jawaban verifikasi: ${klaim.answer}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Ditolak ke-${item.penolakanKe} dari $BATAS_PENOLAKAN_KLAIM · " +
                    RelativeTime.format(klaim.decidedAt ?: klaim.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (item.sisaKesempatan > 0) {
                    "Sisa kesempatan klaim ulang: ${item.sisaKesempatan} dari $BATAS_PENOLAKAN_KLAIM"
                } else {
                    "Kesempatan klaim habis — pengklaim tidak bisa mengajukan klaim lagi"
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (item.sisaKesempatan > 0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                }
            )
        }
    }
}

@Composable
private fun KartuResolusiDitolak(resolusi: ResolusiKetemu) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = resolusi.reportTitle.ifBlank { "Laporan tanpa judul" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                ChipDitolak()
            }
            Text(
                text = "Pengaju: ${resolusi.requestedName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            resolusi.note?.takeIf { it.isNotBlank() }?.let { catatan ->
                Text(
                    text = "Catatan pengaju: $catatan",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            resolusi.decisionNote?.takeIf { it.isNotBlank() }?.let { alasan ->
                Text(
                    text = "Alasan penolakan petugas: $alasan",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(
                text = "Ditolak · " + RelativeTime.format(resolusi.decidedAt ?: resolusi.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChipDitolak() {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Text(
            text = "Ditolak",
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onErrorContainer
        )
    }
}

@Composable
private fun KartuKosong(teks: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Text(
            text = teks,
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
