package org.umn.application_ketemu.ui.feature.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.umn.application_ketemu.domain.model.KodeSatpam
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Layar "Kunci & Kode Satpam" — hanya untuk ADMIN.
 *
 * Satu-satunya kunci di sini adalah kode satpam 10 karakter (kuota 10 slot):
 *  - tombol "Generate kode satpam" mengisi slot kosong sampai total 10 kode;
 *    kode milik satpam aktif dipertahankan, kode belum terpakai/dicabut diganti;
 *  - tombol "Cabut akses" pada kode terpakai menurunkan akun satpam menjadi
 *    pengguna biasa dan mengirim kode sementara 8 digit lewat pengumuman.
 */
@Composable
fun AdminKeysScreen(
    viewModel: AdminKeysViewModel,
    onBack: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tones = rememberAdminTones()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    var cabutTarget by remember { mutableStateOf<KodeSatpam?>(null) }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearMessage()
    }

    AdminScaffold(
        title = "Kunci & Kode Satpam",
        onBack = onBack,
        snackbarHostState = snackbarHostState
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "summary") {
                AdminReveal(index = 0) {
                    AdminSummaryCard(
                        label = "Ringkasan kode",
                        count = state.jumlahTersedia,
                        unit = "kode tersedia · ${state.jumlahTerpakai} dipakai",
                        iconRes = org.umn.application_ketemu.R.drawable.ic_admin_users,
                        tone = tones.violet
                    )
                }
            }

            item(key = "action") {
                AdminReveal(index = 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = viewModel::generate,
                            enabled = state.canManage && !state.isWorking,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Generate kode satpam")
                        }
                        Text(
                            text = "Mengisi slot kosong hingga total 10 kode. Kode yang sudah dipakai " +
                                "satpam aktif tidak diganti; kode yang dicabut akan terganti.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(key = "section") {
                AdminReveal(index = 2) {
                    AdminSectionHeader(
                        title = "Kode Satpam (10 karakter)",
                        modifier = Modifier.padding(top = 8.dp),
                        trailing = {
                            Text(
                                text = "${state.kodeSatpam.size} kode",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                }
            }

            if (state.kodeSatpam.isEmpty()) {
                item(key = "empty") {
                    AdminReveal(index = 3) {
                        AdminHintCard(
                            title = "Belum ada kode satpam",
                            text = "Tekan tombol di atas untuk membuat 10 kode satpam.",
                            tone = tones.violet
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = state.kodeSatpam,
                    key = { _, item -> item.code }
                ) { index, item ->
                    AdminReveal(index = index + 3, modifier = Modifier.animateItem()) {
                        KodeSatpamCard(
                            item = item,
                            canRevoke = state.canManage && !state.isWorking,
                            onCopy = {
                                clipboard.setText(AnnotatedString(item.code))
                                viewModel.notify("Kode satpam ${item.code} disalin.")
                            },
                            onCabut = { cabutTarget = item }
                        )
                    }
                }
            }

            item(key = "hint") {
                AdminReveal(index = state.kodeSatpam.size + 3) {
                    AdminHintCard(
                        title = "Cara kerja",
                        text = "Kuota 10 kode. Kode dipakai sekali untuk mendaftar dan masuk sebagai satpam. " +
                            "Kode yang dipakai satpam aktif tidak diganti saat generate. " +
                            "Jika satpam berhenti, tekan \"Cabut akses\": akunnya turun menjadi pengguna biasa, " +
                            "kode sementaranya dikirim lewat pengumuman, dan slot kodenya terganti saat generate berikutnya.",
                        tone = tones.mint,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }

    cabutTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { cabutTarget = null },
            title = { Text("Cabut kode satpam?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Akun ${target.labelPemakai ?: "satpam"} akan diturunkan menjadi pengguna biasa " +
                            "dan kode petugasnya tidak berlaku lagi."
                    )
                    Text(
                        "Kode sementara 8 digit untuk masuk kembali dikirim otomatis lewat pengumuman " +
                            "khusus akun tersebut.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.cabutKode(target.code)
                        cabutTarget = null
                    }
                ) {
                    Text("Cabut akses", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { cabutTarget = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun KodeSatpamCard(
    item: KodeSatpam,
    canRevoke: Boolean,
    onCopy: () -> Unit,
    onCabut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tones = rememberAdminTones()
    val formatter = remember { SimpleDateFormat("d MMM yyyy HH:mm", Locale("id", "ID")) }
    val (badgeText, badgeBg, badgeFg) = when {
        item.dicabut -> Triple(
            "Dicabut",
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
        item.dipakaiAktif -> Triple(
            "Dipakai",
            tones.violet.container,
            tones.violet.content
        )
        else -> Triple("Tersedia", tones.mint.container, tones.mint.content)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = item.code,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(shape = CircleShape, color = badgeBg) {
                    Text(
                        text = badgeText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeFg
                    )
                }
            }

            Text(
                text = buildString {
                    when {
                        item.dicabut -> {
                            append("Dicabut ")
                            append(formatter.format(Date(item.dicabutAt ?: 0L)))
                            append(" · akun diturunkan menjadi pengguna biasa")
                        }
                        item.dipakaiAktif -> {
                            append("Dipakai ")
                            item.labelPemakai?.let { append(it); append(" · ") }
                            item.digunakanAt?.let { append(formatter.format(Date(it))) }
                        }
                        else -> append("Dibuat ${formatter.format(Date(item.dibuatPada))}")
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (item.tersedia || item.dipakaiAktif) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onCopy) { Text("Salin") }
                    if (item.dipakaiAktif && canRevoke) {
                        TextButton(onClick = onCabut) {
                            Text("Cabut akses", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}
