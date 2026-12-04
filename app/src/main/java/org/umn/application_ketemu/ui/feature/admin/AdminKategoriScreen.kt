package org.umn.application_ketemu.ui.feature.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.umn.application_ketemu.domain.model.KategoriBarang
import org.umn.application_ketemu.ui.theme.BrandTeal
import org.umn.application_ketemu.ui.theme.BrandTealDeep
import org.umn.application_ketemu.ui.theme.BrandTealSoft

/**
 * Layar "Kategori barang" pada panel admin.
 *
 * Kategori disimpan di tabel `categories` dan dipakai formulir laporan serta
 * filter Beranda. Kategori yang sudah dipakai laporan tidak boleh dihapus
 * (foreign key), jadi tombolnya menonaktifkan — laporan lama tetap terbaca,
 * kategori itu hanya berhenti muncul untuk laporan baru.
 */
@Composable
fun AdminKategoriScreen(
    viewModel: AdminKategoriViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var dialogTambah by remember { mutableStateOf(false) }
    var sedangDiubah by remember { mutableStateOf<KategoriBarang?>(null) }

    AdminScaffold(title = "Kategori barang", onBack = onBack) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            AdminScreenHeader(
                title = "Kategori barang",
                subtitle = "Dipakai formulir laporan dan filter Beranda. " +
                    "Nonaktifkan kategori yang tidak dipakai lagi.",
                onBack = onBack
            )

            Spacer(Modifier.height(14.dp))

            androidx.compose.material3.Button(
                onClick = { dialogTambah = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text("Tambah kategori")
            }

            Spacer(Modifier.height(12.dp))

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
                Spacer(Modifier.height(10.dp))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${state.daftar.count { it.aktif }} aktif · " +
                        "${state.daftar.count { !it.aktif }} nonaktif",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (state.sibuk) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            }

            Spacer(Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                items(state.daftar, key = { it.id }) { kategori ->
                    KategoriAdminRow(
                        kategori = kategori,
                        onUbah = { sedangDiubah = kategori },
                        onToggleAktif = { viewModel.setAktif(kategori) }
                    )
                }
                if (state.daftar.isEmpty() && !state.sibuk) {
                    item {
                        Text(
                            text = "Belum ada kategori. Tekan tombol + untuk menambah.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (dialogTambah) {
        DialogNamaKategori(
            judul = "Tambah kategori",
            awal = "",
            onDismiss = { dialogTambah = false },
            onSimpan = { nama ->
                dialogTambah = false
                viewModel.tambah(nama)
            }
        )
    }

    sedangDiubah?.let { kategori ->
        DialogNamaKategori(
            judul = "Ubah kategori",
            awal = kategori.nama,
            onDismiss = { sedangDiubah = null },
            onSimpan = { nama ->
                sedangDiubah = null
                viewModel.ubah(kategori.id, nama)
            }
        )
    }
}

@Composable
private fun KategoriAdminRow(
    kategori: KategoriBarang,
    onUbah: () -> Unit,
    onToggleAktif: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = kategori.nama,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (kategori.aktif) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${kategori.id} · ${if (kategori.aktif) "aktif" else "nonaktif"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onToggleAktif) {
                Text(if (kategori.aktif) "Nonaktifkan" else "Aktifkan")
            }
            IconButton(onClick = onUbah) {
                Icon(Icons.Default.Edit, contentDescription = "Ubah nama")
            }
        }
    }
}

@Composable
private fun DialogNamaKategori(
    judul: String,
    awal: String,
    onDismiss: () -> Unit,
    onSimpan: (String) -> Unit
) {
    var nama by remember { mutableStateOf(awal) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(judul) },
        text = {
            OutlinedTextField(
                value = nama,
                onValueChange = { nama = it },
                singleLine = true,
                label = { Text("Nama kategori") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onSimpan(nama) }, enabled = nama.trim().length >= 2) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
