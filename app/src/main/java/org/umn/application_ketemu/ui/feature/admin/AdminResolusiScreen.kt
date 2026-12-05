package org.umn.application_ketemu.ui.feature.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.umn.application_ketemu.core.util.RelativeTime
import org.umn.application_ketemu.domain.model.ResolusiKetemu
import org.umn.application_ketemu.ui.components.PesanSnackbarHost

/**
 * Antrean "barang sudah ketemu" untuk satpam/admin (db/0041).
 *
 * Bukti diperiksa lewat chat dulu; tombol setujui menutup laporan, tombol tolak
 * wajib menyertakan alasan yang akan dibaca pemilik.
 */
@Composable
fun AdminResolusiScreen(
    viewModel: AdminResolusiViewModel,
    onBack: () -> Unit,
    /** Membuka utas chat dengan pemilik laporan agar bukti diminta di sana. */
    onOpenChat: (reportId: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val daftar by viewModel.pending.collectAsStateWithLifecycle()
    val allowed by viewModel.isAllowed.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    var memutuskan by remember { mutableStateOf<ResolusiKetemu?>(null) }
    var setuju by remember { mutableStateOf(true) }
    var catatan by remember { mutableStateOf("") }

    LaunchedEffect(message) {
        val teks = message ?: return@LaunchedEffect
        snackbar.showSnackbar(teks)
        viewModel.clearMessage()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { PesanSnackbarHost(hostState = snackbar) }
    ) { padding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                AdminScreenHeader(
                    title = "Verifikasi sudah ketemu",
                    subtitle = "Pemilik mengajukan laporannya selesai. Periksa bukti lewat chat " +
                        "sebelum menyetujui — laporan baru ditutup setelah disetujui.",
                    onBack = onBack
                )
            }

            if (!allowed) {
                item(key = "akses") { AdminAccessDenied() }
                return@LazyColumn
            }

            if (daftar.isEmpty()) {
                item(key = "kosong") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    ) {
                        Text(
                            text = "Belum ada pengajuan yang menunggu. Antrean akan muncul di sini " +
                                "ketika pemilik menekan \"Barang sudah ketemu\".",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            items(daftar, key = { it.id }) { resolusi ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = resolusi.reportTitle.ifBlank { "Laporan tanpa judul" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Diajukan oleh ${resolusi.requestedName} · " +
                                RelativeTime.format(resolusi.createdAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        resolusi.note?.takeIf { it.isNotBlank() }?.let { catatanPemilik ->
                            Text(
                                text = "\"$catatanPemilik\"",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        TextButton(
                            onClick = { onOpenChat(resolusi.reportId) },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Text("Chat dengan pemilik (minta bukti)")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    memutuskan = resolusi
                                    setuju = true
                                    catatan = ""
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Setujui") }
                            OutlinedButton(
                                onClick = {
                                    memutuskan = resolusi
                                    setuju = false
                                    catatan = ""
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Tolak") }
                        }
                    }
                }
            }
        }
    }

    memutuskan?.let { target ->
        AlertDialog(
            onDismissRequest = { memutuskan = null },
            title = { Text(if (setuju) "Setujui pengajuan?" else "Tolak pengajuan?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (setuju) {
                            "Pastikan bukti sudah diperiksa lewat chat. Laporan akan ditutup " +
                                "sebagai selesai dan tidak bisa diajukan lagi."
                        } else {
                            "Tulis alasan agar pemilik tahu apa yang harus dilengkapi. " +
                                "Alasan ini tampil di halaman laporannya."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = catatan,
                        onValueChange = { catatan = it },
                        label = {
                            Text(if (setuju) "Catatan (opsional)" else "Alasan penolakan")
                        },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.putuskan(target, setuju, catatan)
                        memutuskan = null
                    }
                ) { Text(if (setuju) "Setujui" else "Tolak") }
            },
            dismissButton = {
                TextButton(onClick = { memutuskan = null }) { Text("Batal") }
            }
        )
    }
}
