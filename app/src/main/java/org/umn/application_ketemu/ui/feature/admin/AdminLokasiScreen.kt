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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.umn.application_ketemu.core.util.RelativeTime
import org.umn.application_ketemu.domain.model.LokasiBarang
import org.umn.application_ketemu.domain.model.UsulanLokasi
import org.umn.application_ketemu.ui.components.PesanSnackbarHost

/**
 * Panel ADMIN: master lokasi + usulan pengguna (db/0042).
 *
 * Usulan disetujui = lokasi ditambahkan ke dropdown semua pengguna. Satpam
 * tidak punya akses tulis di sini (tugasnya hanya ACC barang).
 */
@Composable
fun AdminLokasiScreen(
    viewModel: AdminLokasiViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val daftar by viewModel.daftar.collectAsStateWithLifecycle()
    val usulan by viewModel.usulan.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    var dialogTambah by remember { mutableStateOf(false) }
    var namaBaru by remember { mutableStateOf("") }
    var gedungBaru by remember { mutableStateOf("") }
    var memutuskan by remember { mutableStateOf<UsulanLokasi?>(null) }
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "header") {
                AdminScreenHeader(
                    title = "Lokasi barang",
                    subtitle = "Dipakai dropdown formulir laporan hilang & temuan. " +
                        "Usulan pengguna harus disetujui di sini sebelum bisa dipilih.",
                    onBack = onBack
                )
            }

            if (!isAdmin) {
                item(key = "akses") { AdminAccessDenied() }
                return@LazyColumn
            }

            item(key = "usulan-judul") {
                AdminSectionHeader(title = "Usulan menunggu (${usulan.size})")
            }

            if (usulan.isEmpty()) {
                item(key = "usulan-kosong") {
                    Text(
                        text = "Tidak ada usulan yang menunggu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(usulan, key = { it.id }) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(item.name, fontWeight = FontWeight.Bold)
                        if (item.building.isNotBlank()) {
                            Text(item.building, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            text = "Diusulkan ${item.proposedName} · " +
                                RelativeTime.format(item.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    memutuskan = item
                                    setuju = true
                                    catatan = ""
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Setujui") }
                            OutlinedButton(
                                onClick = {
                                    memutuskan = item
                                    setuju = false
                                    catatan = ""
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Tolak") }
                        }
                    }
                }
            }

            item(key = "daftar-judul") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AdminSectionHeader(
                        title = "Daftar lokasi (${daftar.size})",
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        namaBaru = ""
                        gedungBaru = ""
                        dialogTambah = true
                    }) { Text("Tambah") }
                }
            }

            items(daftar, key = { it.id }) { lokasi ->
                LokasiRow(lokasi = lokasi, onToggle = { viewModel.setAktif(lokasi) })
            }
        }
    }

    if (dialogTambah) {
        AlertDialog(
            onDismissRequest = { dialogTambah = false },
            title = { Text("Tambah lokasi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = namaBaru,
                        onValueChange = { namaBaru = it },
                        label = { Text("Nama lokasi") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = gedungBaru,
                        onValueChange = { gedungBaru = it },
                        label = { Text("Gedung / patokan (opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.tambah(namaBaru, gedungBaru)
                    dialogTambah = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { dialogTambah = false }) { Text("Batal") }
            }
        )
    }

    memutuskan?.let { target ->
        AlertDialog(
            onDismissRequest = { memutuskan = null },
            title = { Text(if (setuju) "Setujui usulan?" else "Tolak usulan?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (setuju) {
                            "\"${target.name}\" akan langsung ditambahkan ke dropdown lokasi."
                        } else {
                            "Tulis alasan agar pengusul tahu mengapa ditolak."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = catatan,
                        onValueChange = { catatan = it },
                        label = { Text(if (setuju) "Catatan (opsional)" else "Alasan penolakan") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.putuskan(target, setuju, catatan)
                    memutuskan = null
                }) { Text(if (setuju) "Setujui" else "Tolak") }
            },
            dismissButton = {
                TextButton(onClick = { memutuskan = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun LokasiRow(lokasi: LokasiBarang, onToggle: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lokasi.name,
                    fontWeight = FontWeight.SemiBold,
                    color = if (lokasi.aktif) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (lokasi.building.isNotBlank()) {
                    Text(
                        text = lokasi.building,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(checked = lokasi.aktif, onCheckedChange = { onToggle() })
        }
    }
}
