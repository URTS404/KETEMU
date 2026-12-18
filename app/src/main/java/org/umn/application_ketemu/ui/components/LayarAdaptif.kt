package org.umn.application_ketemu.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Inset samping tambahan untuk jendela lebar (tablet / ponsel lipat terbuka).
 *
 * Padding horizontal tiap layar (16–20dp) adalah ukuran dasar untuk ponsel.
 * Pengukuran lebar jendela dalam dp (bukan dp fisik) mengikuti kelas ukuran
 * Material 3: jendela ≥600dp mendapat 8dp tambahan dan ≥840dp mendapat 16dp,
 * sehingga layar tidak lagi berhenti di "padding tetap" saat dibuka di tablet.
 * Di ponsel nilainya 0dp — tata letak tidak berubah sama sekali.
 */
@Composable
fun insetSampingLayar(): Dp = when {
    LocalConfiguration.current.screenWidthDp >= 840 -> 16.dp
    LocalConfiguration.current.screenWidthDp >= 600 -> 8.dp
    else -> 0.dp
}
