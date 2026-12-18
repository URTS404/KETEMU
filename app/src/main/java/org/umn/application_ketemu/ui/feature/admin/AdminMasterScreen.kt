package org.umn.application_ketemu.ui.feature.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.umn.application_ketemu.domain.model.KategoriOpsi
import org.umn.application_ketemu.domain.model.OpsiMaster
import org.umn.application_ketemu.ui.theme.BrandTeal
import org.umn.application_ketemu.ui.theme.BrandTealDeep
import org.umn.application_ketemu.ui.theme.BrandTealSoft

/**
 * Layar "Data master": admin mengelola daftar fakultas, unit kerja, dan pos
 * satpam yang muncul di formulir pendaftaran.
 *
 * Perubahan langsung tersimpan di tabel `master_opsi` Supabase, sehingga
 * pengguna baru akan melihat daftar terbaru tanpa membangun ulang aplikasi.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AdminMasterScreen(
    viewModel: AdminMasterViewModel,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var dialogTambah by remember { mutableStateOf(false) }
    var sedangDiubah by remember { mutableStateOf<OpsiMaster?>(null) }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (onBack != null) {
                TopAppBar(
                    title = { Text("Data Master", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        TextButton(onClick = onBack) { Text("Kembali") }
                    }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Daftar ini dipakai formulir pendaftaran. Tambah, ubah, atau hapus " +
                    "pilihan di bawah — perubahan langsung berlaku untuk pengguna baru.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Pemilih kategori
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KategoriOpsi.entries.forEach { kategori ->
                    val aktif = kategori == state.kategori
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.pilihKategori(kategori) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (aktif) BrandTeal else MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (aktif) BrandTeal else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Text(
                            text = kategori.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (aktif) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (aktif) androidx.compose.ui.graphics.Color.White
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 10.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            state.pesan?.let { pesan ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = BrandTealSoft
                ) {
                    Text(
                        text = pesan,
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandTealDeep,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (state.sibuk) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Memuat…", style = MaterialTheme.typography.bodySmall)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.opsi, key = { it.id }) { item ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.nama,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { sedangDiubah = item },
                                enabled = state.canManage
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Ubah")
                            }
                            IconButton(
                                onClick = { viewModel.hapus(item) },
                                enabled = state.canManage
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus")
                            }
                        }
                    }
                }
            }

            if (state.canManage) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { dialogTambah = true },
                    shape = RoundedCornerShape(16.dp),
                    color = BrandTeal,
                    )
                {
                    Row(
                        modifier = Modifier.padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = null,
                            tint = androidx.compose.ui.graphics.Color.White
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Tambah ${state.kategori.label}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = androidx.compose.ui.graphics.Color.White
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            } else {
                Text(
                    text = "Hanya admin yang dapat mengubah data master.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (dialogTambah) {
        DialogNama(
            judul = "Tambah ${state.kategori.label}",
            nilaiAwal = "",
            onTutup = { dialogTambah = false },
            onSimpan = { nama ->
                viewModel.tambah(nama)
                dialogTambah = false
            }
        )
    }

    sedangDiubah?.let { item ->
        DialogNama(
            judul = "Ubah nama",
            nilaiAwal = item.nama,
            onTutup = { sedangDiubah = null },
            onSimpan = { nama ->
                viewModel.ubah(item.id, nama)
                sedangDiubah = null
            }
        )
    }
}

@Composable
private fun DialogNama(
    judul: String,
    nilaiAwal: String,
    onTutup: () -> Unit,
    onSimpan: (String) -> Unit
) {
    var teks by remember { mutableStateOf(nilaiAwal) }
    AlertDialog(
        modifier = Modifier.imePadding(),
        properties = DialogProperties(decorFitsSystemWindows = false),
        onDismissRequest = onTutup,
        title = { Text(judul, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = teks,
                    onValueChange = { teks = it },
                    singleLine = true,
                    label = { Text("Nama") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSimpan(teks) }, enabled = teks.isNotBlank()) {
                Text("Simpan")
            }
        },
        dismissButton = { TextButton(onClick = onTutup) { Text("Batal") } }
    )
}
