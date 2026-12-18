package org.umn.application_ketemu.ui.feature.admin

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.umn.application_ketemu.domain.model.KategoriBarang
import org.umn.application_ketemu.domain.model.adalahLainnya
import org.umn.application_ketemu.ui.theme.BrandTealDeep
import org.umn.application_ketemu.ui.theme.BrandTealSoft

/**
 * Layar "Kategori barang" pada panel admin.
 *
 * Kategori disimpan di tabel `categories` dan dipakai formulir laporan serta
 * filter Beranda. Admin dapat:
 *  - menambah kategori (nomor urut otomatis max+1, mulai 0 — trigger db/0054),
 *  - mengubah nama sekaligus nomor urut tampil,
 *  - menghapus kategori yang belum dipakai laporan (yang masih dipakai ditolak
 *    foreign key `reports_category_id_fkey` dan diarahkan ke "Nonaktifkan"),
 *  - menonaktifkan / mengaktifkan kategori.
 */
@Composable
fun AdminKategoriScreen(
    viewModel: AdminKategoriViewModel,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var dialogTambah by remember { mutableStateOf(false) }
    var sedangDiubah by remember { mutableStateOf<KategoriBarang?>(null) }
    var akanDihapus by remember { mutableStateOf<KategoriBarang?>(null) }

    AdminScaffold(title = "Kategori barang", onBack = onBack) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            AdminScreenHeader(
                title = "Kategori barang",
                subtitle = "Dipakai formulir laporan dan filter Beranda. Urutan 0 tampil paling atas; " +
                    "kategori yang masih dipakai laporan tidak bisa dihapus — nonaktifkan saja.",
                onBack = onBack
            )

            Spacer(Modifier.height(14.dp))

            Button(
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
                contentPadding = PaddingValues(bottom = 120.dp)
            ) {
                items(state.daftar, key = { it.id }) { kategori ->
                    KategoriAdminRow(
                        kategori = kategori,
                        onUbah = { sedangDiubah = kategori },
                        onHapus = { akanDihapus = kategori },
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
        DialogKategori(
            judul = "Tambah kategori",
            awalNama = "",
            awalUrutan = null,
            kunciUrutan = false,
            onDismiss = { dialogTambah = false },
            onSimpan = { nama, _ ->
                dialogTambah = false
                viewModel.tambah(nama)
            }
        )
    }

    sedangDiubah?.let { kategori ->
        DialogKategori(
            judul = "Ubah kategori",
            awalNama = kategori.nama,
            awalUrutan = kategori.urutan,
            kunciUrutan = kategori.adalahLainnya(),
            onDismiss = { sedangDiubah = null },
            onSimpan = { nama, urutan ->
                sedangDiubah = null
                viewModel.ubah(kategori.id, nama, if (kategori.adalahLainnya()) null else urutan)
            }
        )
    }

    akanDihapus?.let { kategori ->
        AlertDialog(
            onDismissRequest = { akanDihapus = null },
            title = { Text("Hapus kategori?") },
            text = {
                Text(
                    "\"${kategori.nama}\" akan dihapus permanen. Kategori yang masih dipakai " +
                        "laporan tidak bisa dihapus — pilih Nonaktifkan bila masih diperlukan."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    akanDihapus = null
                    viewModel.hapus(kategori)
                }) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { akanDihapus = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun KategoriAdminRow(
    kategori: KategoriBarang,
    onUbah: () -> Unit,
    onHapus: () -> Unit,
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
                .padding(horizontal = 14.dp, vertical = 8.dp),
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
                    text = if (kategori.adalahLainnya()) {
                        "Selalu terakhir (otomatis) · ${kategori.id} · " +
                            (if (kategori.aktif) "aktif" else "nonaktif")
                    } else {
                        "Urutan ${kategori.urutan} · ${kategori.id} · " +
                            (if (kategori.aktif) "aktif" else "nonaktif")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onToggleAktif) {
                Text(if (kategori.aktif) "Nonaktifkan" else "Aktifkan")
            }
            IconButton(onClick = onUbah) {
                Icon(Icons.Default.Edit, contentDescription = "Ubah nama dan urutan")
            }
            if (!kategori.adalahLainnya()) {
                IconButton(onClick = onHapus) {
                    Icon(Icons.Default.Delete, contentDescription = "Hapus kategori")
                }
            }
        }
    }
}

@Composable
private fun DialogKategori(
    judul: String,
    awalNama: String,
    awalUrutan: Int?,
    kunciUrutan: Boolean,
    onDismiss: () -> Unit,
    onSimpan: (String, Int?) -> Unit
) {
    var nama by remember(awalNama) { mutableStateOf(awalNama) }
    var urutanTeks by remember(awalUrutan) { mutableStateOf(awalUrutan?.toString() ?: "") }
    val urutanBoleh = awalUrutan != null && !kunciUrutan
    val urutanNilai = urutanTeks.toIntOrNull()
    val valid = nama.trim().length >= 2 &&
        (!urutanBoleh || (urutanNilai != null && urutanNilai >= 0))

    AlertDialog(
        modifier = Modifier.imePadding(),
        properties = DialogProperties(decorFitsSystemWindows = false),
        onDismissRequest = onDismiss,
        title = { Text(judul) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it },
                    singleLine = true,
                    label = { Text("Nama kategori") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (urutanBoleh) {
                    OutlinedTextField(
                        value = urutanTeks,
                        onValueChange = { teks -> urutanTeks = teks.filter { it.isDigit() } },
                        singleLine = true,
                        label = { Text("Urutan tampil") },
                        supportingText = { Text("Angka kecil muncul lebih atas (mulai 0)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (kunciUrutan) {
                    Text(
                        text = "Kategori \"Lainnya\" selalu otomatis di urutan terakhir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSimpan(nama.trim(), urutanNilai) },
                enabled = valid
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
