package org.umn.application_ketemu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Bahasa desain "Floating Capsule Dock" untuk semua bottom navigation KETEMU
 * (aplikasi utama, Panel Admin, Panel Satpam) — sesuai mockup FigCraft
 * `design/navbar/navbar-redesign.figcraft`:
 *
 *  - dock mengambang: margin samping 10dp, tinggi 70dp, radius 20dp, border
 *    1dp, bayangan lembut;
 *  - tab terdiri dari ikon 20dp + label 10sp;
 *  - tab aktif memakai pill tonal (#E0F4F1) dengan ikon & label teal (#0B7373);
 *  - tab non-aktif memakai #647676.
 *
 * Nilai warna mode terang diambil persis dari mockup; mode gelap memakai token
 * tema agar kontras tetap terjaga.
 */
data class DockColors(
    val surface: Color,
    val border: Color,
    val active: Color,
    val activePill: Color,
    val inactive: Color
)

internal val DOCK_SHAPE = RoundedCornerShape(20.dp)
internal val DOCK_PILL_SHAPE = RoundedCornerShape(16.dp)
internal val DOCK_HEIGHT = 70.dp
internal val DOCK_SIDE_MARGIN = 10.dp
internal val DOCK_BOTTOM_MARGIN = 8.dp

/** Warna dock; mode terang memakai token mockup, mode gelap mengikuti tema. */
@Composable
fun rememberDockColors(): DockColors {
    val scheme = MaterialTheme.colorScheme
    val terang = scheme.surface.luminance() > 0.5f
    return remember(scheme, terang) {
        if (terang) {
            DockColors(
                surface = Color(0xFFFFFFFF),
                border = Color(0xFFD4EAE8),
                active = Color(0xFF1F868E),
                activePill = Color(0xFFDDF2F0),
                inactive = Color(0xFF587B7B)
            )
        } else {
            DockColors(
                surface = scheme.surfaceContainer,
                border = scheme.outlineVariant,
                active = scheme.primary,
                activePill = scheme.secondaryContainer,
                inactive = scheme.onSurfaceVariant
            )
        }
    }
}

/** Kapsul dock mengambang (tinggi 70dp, radius 20dp, border 1dp, shadow). */
@Composable
fun DockContainer(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = rememberDockColors()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(DOCK_HEIGHT)
            .shadow(
                elevation = 14.dp,
                shape = DOCK_SHAPE,
                clip = false,
                ambientColor = Color(0x33123C3E),
                spotColor = Color(0x33123C3E)
            )
            .clip(DOCK_SHAPE)
            .background(colors.surface)
            .border(1.dp, colors.border, DOCK_SHAPE),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Satu tab dock: ikon 20dp di atas label 10sp, pill aktif 72×52dp radius 16dp.
 * `modifier` dari pemanggil biasanya berisi `Modifier.weight(1f)`.
 *
 * @param pillPenuh `true` membuat pill aktif mengisi seluruh lebar slot tab
 *   (dipakai Panel Satpam yang hanya punya 2 tab, agar highlight terlihat
 *   penuh); `false` membatasi pill maksimal 72dp dan rata tengah (dipakai dock
 *   4–5 tab supaya pill tidak melebar sampai tepi kapsul).
 */
@Composable
fun RowScope.DockTabItem(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    /** Angka badge di pojok ikon (mis. jumlah percakapan belum dibaca). 0 = tidak tampil. */
    badgeCount: Int = 0,
    pillPenuh: Boolean = false,
    icon: @Composable (Color) -> Unit
) {
    val colors = rememberDockColors()
    val tint = if (selected) colors.active else colors.inactive
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                // widthIn DULU, baru fillMaxWidth: lebar pill = min(lebar tab, 72dp)
                // dan rata tengah di kolom tab (horizontalAlignment CenterHorizontally).
                // Urutan sebaliknya membuat fillMaxWidth mengunci lebar ke lebar tab
                // sehingga pill tab pertama menempel ke tepi kiri kapsul tanpa celah.
                // pillPenuh = true (Panel Satpam) sengaja mengisi seluruh slot; celah
                // dari tepi kapsul datang dari padding Row di PanelNavBar.
                .then(
                    if (pillPenuh) Modifier.fillMaxWidth()
                    else Modifier.widthIn(max = 72.dp).fillMaxWidth()
                )
                .height(52.dp)
                .clip(DOCK_PILL_SHAPE)
                .background(if (selected) colors.activePill else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
            ) {
                Box(contentAlignment = Alignment.Center) {
                    icon(tint)
                    if (badgeCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 10.dp, y = (-6).dp)
                                .height(16.dp)
                                .widthIn(min = 16.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiary)
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                lineHeight = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = tint,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

/** Ikon tab dok ukuran 20dp dari drawable. */
@Composable
fun DockIcon(resId: Int, tint: Color) {
    Icon(
        painter = painterResource(resId),
        contentDescription = null,
        tint = tint,
        modifier = Modifier.width(20.dp).height(20.dp)
    )
}

/** Tombol aksi tengah aplikasi utama ("Lapor"): lingkaran 48dp dengan halo putih 4dp. */
@Composable
fun DockHeroButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    icon: @Composable (Color) -> Unit
) {
    val colors = rememberDockColors()
    Box(
        modifier = modifier
            .width(56.dp)
            .height(56.dp)
            .shadow(10.dp, CircleShape, clip = false, ambientColor = Color(0x33123C3E), spotColor = Color(0x33123C3E))
            .clip(CircleShape)
            .background(colors.surface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(48.dp)
                .clip(CircleShape)
                .background(colors.active),
            contentAlignment = Alignment.Center
        ) {
            icon(Color.White)
        }
    }
}
