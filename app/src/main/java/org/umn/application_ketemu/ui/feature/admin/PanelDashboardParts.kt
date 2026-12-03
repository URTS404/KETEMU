package org.umn.application_ketemu.ui.feature.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.umn.application_ketemu.R
import org.umn.application_ketemu.domain.model.ReportStatus
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.ui.theme.BrandFontFamily
import org.umn.application_ketemu.ui.theme.BrandGold
import org.umn.application_ketemu.ui.theme.BrandOrange
import org.umn.application_ketemu.ui.theme.BrandOrangeSoft
import org.umn.application_ketemu.ui.theme.BrandTeal
import org.umn.application_ketemu.ui.theme.BrandTealDark
import org.umn.application_ketemu.ui.theme.BrandTealDeep
import org.umn.application_ketemu.ui.theme.BrandTealLight
import org.umn.application_ketemu.ui.theme.BrandTealSoft

/**
 * Kepala panel bergaya aplikasi seluler: gradasi teal, kotak maskot, wordmark
 * KETEMU, lencana peran berwarna gold, dan satu baris keterangan konteks.
 *
 * Warna gradasi dibedakan: satpam memakai teal terang (kerja lapangan), admin
 * memakai teal pekat (kendali sistem) — pembeda visual yang sama dengan acuan
 * desain panel.
 */
@Composable
fun PanelHeader(
    judul: String,
    peran: UserRole,
    subjudul: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onBukaMenu: (() -> Unit)? = null
) {
    val gradasi = if (peran == UserRole.ADMIN) {
        listOf(BrandTealDeep, BrandTealDark, BrandTeal)
    } else {
        listOf(BrandTealDark, BrandTeal, BrandTealLight)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp))
            .background(Brush.verticalGradient(gradasi))
            .padding(start = 8.dp, end = 16.dp, top = 10.dp, bottom = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = Color.White
                )
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Image(
                    painter = painterResource(R.drawable.ic_ketemu_maskot),
                    contentDescription = null,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = judul,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = BrandFontFamily,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color.White
                    )
                    Spacer(Modifier.width(6.dp))
                    Surface(shape = RoundedCornerShape(50), color = BrandGold) {
                        Text(
                            text = if (peran == UserRole.ADMIN) "Admin" else "Satpam",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = BrandTealDeep,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = subjudul,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 1
                )
            }
            // Menu daftar: satu tombol di kanan atas, isinya baris menu.
            if (onBukaMenu != null) {
                TombolMenuPanel(onClick = onBukaMenu)
            }
        }
    }
}

/** Satu kotak angka pada kisi 2×2. */
data class KpiPanel(
    val judul: String,
    val nilai: String,
    val ikonRes: Int,
    val petunjuk: String,
    val warnaIkon: Color,
    val onClick: (() -> Unit)? = null
)

/**
 * Kisi 2×2 kartu angka: ikon berwarna di kiri atas, angka besar di tengah,
 * label di bawah, dan petunjuk aksi kecil ("Buka →") di kanan atas.
 *
 * Semua angka berasal dari [AdminDashboardUiState]; tidak ada nilai contoh.
 */
@Composable
fun PanelKpiGrid(
    item: List<KpiPanel>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item.chunked(2).forEach { baris ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                baris.forEach { kpi ->
                    KolomKpi(kpi, Modifier.weight(1f))
                }
                if (baris.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun KolomKpi(kpi: KpiPanel, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.then(
            if (kpi.onClick != null) Modifier.clickable(onClick = kpi.onClick) else Modifier
        ),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(kpi.warnaIkon.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(kpi.ikonRes),
                        contentDescription = null,
                        tint = kpi.warnaIkon,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (kpi.onClick != null) {
                    Text(
                        text = kpi.petunjuk,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandTeal,
                        fontSize = 10.sp
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = kpi.nilai,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = BrandFontFamily,
                    fontWeight = FontWeight.Black
                )
            )
            Text(
                text = kpi.judul,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }
    }
}

/**
 * Kartu ringkasan jumlah laporan per status. Memakai [FlowRow] supaya chip
 * membungkus sendiri saat layar sempit, tanpa perlu perhitungan lebar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PanelStatusRingkasan(
    counts: Map<ReportStatus, Int>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Laporan per status",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReportStatus.entries.forEach { status ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "${labelStatus(status)}: ${counts[status] ?: 0}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            fontSize = 10.5.sp
                        )
                    }
                }
            }
        }
    }
}

/** Label Bahasa Indonesia untuk setiap status laporan. */
fun labelStatus(status: ReportStatus): String = when (status) {
    ReportStatus.DILAPORKAN -> "Dilaporkan"
    ReportStatus.DISERAHKAN_KE_POS -> "Di pos"
    ReportStatus.SIAP_DIAMBIL -> "Siap diambil"
    ReportStatus.SELESAI_DIKLAIM -> "Selesai"
}

/**
 * Peringatan barang mengendap. Hanya ditampilkan bila ada barang yang melewati
 * ambang — kartu kosong hanya menambah kebisingan pada layar kerja.
 */
@Composable
fun PanelPeringatanMengendap(
    jumlah: Int,
    ambangHari: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (jumlah <= 0) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = BrandOrangeSoft
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "⚠ $jumlah barang mengendap > $ambangHari hari",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Black,
                color = Color(0xFF9A4D00)
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "Barang lama menahan loker pos. Tinjau untuk diarsipkan atau dihubungi pemiliknya.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB45309)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Cek barang mengendap →",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = BrandOrange
            )
        }
    }
}

/** Warna ikon yang dipakai kartu angka (disamakan dengan acuan desain). */
internal val kpiTeal = BrandTealSoft
internal val kpiOrange = BrandOrangeSoft
