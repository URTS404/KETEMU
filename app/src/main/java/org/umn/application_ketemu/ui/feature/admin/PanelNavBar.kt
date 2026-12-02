package org.umn.application_ketemu.ui.feature.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.umn.application_ketemu.ui.theme.BrandTeal
import org.umn.application_ketemu.ui.theme.BrandTealDeep
import org.umn.application_ketemu.ui.theme.BrandTealSoft

/** Tujuan navigasi pada bilah bawah panel. */
enum class PanelTab(val label: String) {
    DASBOR("Dasbor"),
    MODERASI("Moderasi"),
    KLAIM("Klaim"),
    LOG("Log")
}

/**
 * Bilah bawah panel satpam/admin: empat tujuan ditambah satu tombol di tengah
 * untuk kembali ke aplikasi utama.
 *
 * Tombol tengah sengaja dibuat menonjol (lingkaran teal) supaya petugas yang
 * sedang bekerja di panel tidak terjebak — dari mana pun di panel, jalur pulang
 * ke aplikasi selalu terlihat di zona jempol.
 */
@Composable
fun PanelNavBar(
    current: PanelTab,
    onSelect: (PanelTab) -> Unit,
    onExitApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp
    ) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(70.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                PanelNavItem(PanelTab.DASBOR, current, onSelect, Modifier.weight(1f))
                PanelNavItem(PanelTab.MODERASI, current, onSelect, Modifier.weight(1f))
                TombolKembali(onExitApp, Modifier.weight(1f))
                PanelNavItem(PanelTab.KLAIM, current, onSelect, Modifier.weight(1f))
                PanelNavItem(PanelTab.LOG, current, onSelect, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PanelNavItem(
    tab: PanelTab,
    current: PanelTab,
    onSelect: (PanelTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val aktif = tab == current
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .selectable(selected = aktif, onClick = { onSelect(tab) })
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (aktif) FontWeight.ExtraBold else FontWeight.Medium,
            color = if (aktif) BrandTealDeep else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            fontSize = 11.sp
        )
        if (aktif) {
            Box(
                Modifier
                    .size(width = 18.dp, height = 3.dp)
                    .clip(CircleShape)
                    .background(BrandTeal)
            )
        }
    }
}

@Composable
private fun TombolKembali(onExitApp: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            onClick = onExitApp,
            modifier = Modifier
                .offset(y = (-6).dp)
                .size(48.dp)
                .shadow(10.dp, CircleShape),
            shape = CircleShape,
            color = BrandTeal,
            contentColor = androidx.compose.ui.graphics.Color.White
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali ke aplikasi",
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text(
            text = "Aplikasi",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = BrandTealDeep,
            fontSize = 9.5.sp,
            maxLines = 1
        )
    }
}

/** Latar lembut agar ikon/tombol panel tetap terbaca pada mode gelap. */
internal val panelPermukaanLembut = BrandTealSoft
