package org.umn.application_ketemu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import org.umn.application_ketemu.R

/**
 * Menampilkan foto laporan ukuran penuh: cubit dua jari untuk memperbesar atau
 * memperkecil, geser untuk menggeser, dan ketuk dua kali untuk bolak-balik
 * antara ukuran pas layar dan 2,5x. Latar hitam agar detail foto lebih jelas.
 *
 * Dipakai di semua tempat foto laporan/kartu tampil terpotong (kartu Beranda,
 * Aktivitas, formulir Buat Laporan, detail laporan, antrean verifikasi petugas)
 * supaya satu perilaku zoom berlaku di mana pun pengguna mengetuk foto.
 */
@Composable
fun FotoZoomDialog(uri: String, judul: String, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        var skala by remember { mutableStateOf(1f) }
        var geser by remember { mutableStateOf(Offset.Zero) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AsyncImage(
                model = uri,
                contentDescription = judul,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            skala = (skala * zoom).coerceIn(SKALA_MIN, SKALA_MAKS)
                            geser = if (skala > 1f) geser + pan else Offset.Zero
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (skala > 1.05f) {
                                    skala = 1f
                                    geser = Offset.Zero
                                } else {
                                    skala = 2.5f
                                }
                            }
                        )
                    }
                    .graphicsLayer {
                        scaleX = skala
                        scaleY = skala
                        translationX = geser.x
                        translationY = geser.y
                    }
            )

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.report_photo_close),
                    tint = Color.White
                )
            }

            Text(
                text = stringResource(R.string.report_photo_zoom_hint),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.8f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(24.dp)
            )
        }
    }
}

/** Batas pembesaran foto: 1 = pas layar, 6 = paling dekat. */
private const val SKALA_MIN = 1f
private const val SKALA_MAKS = 6f
