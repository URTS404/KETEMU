package org.umn.application_ketemu.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.umn.application_ketemu.domain.model.PilihanProfil
import org.umn.application_ketemu.domain.model.UserProfile

/**
 * Dialog wajib untuk akun mahasiswa/dosen yang belum punya fakultas.
 *
 * Akun baru sudah mengisinya saat mendaftar; dialog ini menangkap akun lama
 * (dibuat sebelum fakultas diwajibkan) agar statistik fakultas dan sasaran
 * pengumuman tidak bolong. Tidak bisa dilewati.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LengkapiFakultasDialog(
    user: UserProfile,
    sedangMenyimpan: Boolean,
    pesanGalat: String?,
    onSimpan: (String) -> Unit,
    onKeluar: () -> Unit
) {
    var fakultas by remember { mutableStateOf("") }
    var terbuka by remember { mutableStateOf(false) }

    AlertDialog(
        // Sengaja tidak bisa ditutup dengan tap di luar / tombol kembali:
        // data ini wajib sebelum memakai aplikasi.
        onDismissRequest = {},
        title = { Text("Lengkapi data akun") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Hai ${user.fullName}. Akunmu belum punya fakultas. " +
                        "Pilih fakultasmu supaya laporan dan pengumuman kampus sampai ke " +
                        "tempat yang benar.",
                    style = MaterialTheme.typography.bodyMedium
                )
                ExposedDropdownMenuBox(
                    expanded = terbuka,
                    onExpandedChange = { terbuka = !terbuka }
                ) {
                    OutlinedTextField(
                        value = fakultas,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        label = { Text("Fakultas") },
                        placeholder = { Text("Pilih fakultas") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = terbuka)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = terbuka,
                        onDismissRequest = { terbuka = false }
                    ) {
                        PilihanProfil.FAKULTAS.forEach { pilihan ->
                            DropdownMenuItem(
                                text = { Text(pilihan) },
                                onClick = {
                                    fakultas = pilihan
                                    terbuka = false
                                }
                            )
                        }
                    }
                }
                pesanGalat?.let { galat ->
                    Text(
                        text = galat,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSimpan(fakultas) },
                enabled = fakultas.isNotBlank() && !sedangMenyimpan
            ) { Text(if (sedangMenyimpan) "Menyimpan…" else "Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onKeluar) { Text("Keluar akun") }
        }
    )
}
