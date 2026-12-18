package org.umn.application_ketemu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.umn.application_ketemu.ui.theme.LocalTemaGelap
import org.umn.application_ketemu.R
import org.umn.application_ketemu.ui.theme.BrandOrange
import org.umn.application_ketemu.ui.theme.BrandTeal
import org.umn.application_ketemu.ui.theme.BrandTealDark
import org.umn.application_ketemu.ui.theme.BrandTealSoft

/**
 * Satu-satunya lonceng notifikasi aplikasi — dipakai Beranda, Aktivitas, dan
 * Pesan.
 *
 * Sebelumnya tiap layar menyusun loncengnya sendiri: Beranda memakai kotak
 * bersudut bulat 42dp dengan badge oranye, Aktivitas/Pesan memakai [IconButton]
 * polos dengan badge warna tersier. Akibatnya posisi, ukuran, dan bentuk tombol
 * berubah saat berpindah tab. Komponen ini mengunci satu tampilan:
 * kotak teal 42dp berbadge oranye, dengan sasaran sentuh 48dp.
 */
@Composable
fun LoncengNotifikasi(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = LocalTemaGelap.current
    val aksen = if (dark) MaterialTheme.colorScheme.primary else BrandTealDark
    val latar = if (dark) BrandTeal.copy(alpha = 0.22f) else BrandTealSoft.copy(alpha = 0.7f)

    Box(
        // Tanpa clip di lapisan ini: badge angka harus "pop out" melewati sudut
        // kanan atas tombol, bukan terpotong di dalam kotak ikon (perbaikan
        // permintaan user — sebelumnya badge berada di dalam Box ikon yang
        // di-clip RoundedCornerShape sehingga tampak masuk ke dalam).
        modifier = modifier
            .size(48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(latar),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Notifications,
                contentDescription = stringResource(R.string.home_notifications),
                tint = aksen,
                modifier = Modifier.size(21.dp)
            )
        }

        if (count > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 5.dp, y = (-5).dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(BrandOrange)
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (count > 9) "9+" else count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = if (count > 9) 8.sp else 10.sp,
                    lineHeight = 10.sp,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
