package org.umn.application_ketemu.ui.feature.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.umn.application_ketemu.domain.model.Pengaturan
import org.umn.application_ketemu.ui.theme.BrandTealDeep
import org.umn.application_ketemu.ui.theme.BrandTealSoft

/**
 * Layar Pengaturan sistem: jam layanan pos, batas pengambilan, ambang barang
 * mengendap, dan teks Syarat & Ketentuan.
 *
 * Nilai disimpan di tabel `app_settings`; aplikasi membaca jam pos pada kartu
 * pos satpam dan teks S&K pada layar syarat ketentuan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PengaturanScreen(
    viewModel: PengaturanViewModel,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val bisa = state.bolehUbah

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (onBack != null) {
                TopAppBar(
                    title = { Text("Pengaturan sistem", fontWeight = FontWeight.Bold) },
                    navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Jam layanan pos dipakai pada kartu pos satpam. Batas pengambilan " +
                    "dipakai sebagai pengingat, sedangkan ambang mengendap menentukan kapan " +
                    "barang dianggap menumpuk di loker pos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.isi.jamBuka,
                    onValueChange = viewModel::ubahJamBuka,
                    label = { Text("Jam buka") },
                    singleLine = true,
                    enabled = bisa,
                    placeholder = { Text("07:00") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.isi.jamTutup,
                    onValueChange = viewModel::ubahJamTutup,
                    label = { Text("Jam tutup") },
                    singleLine = true,
                    enabled = bisa,
                    placeholder = { Text("17:00") },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.isi.slaHari.toString(),
                    onValueChange = viewModel::ubahSla,
                    label = { Text("Batas ambil (hari)") },
                    singleLine = true,
                    enabled = bisa,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.isi.mengendapHari.toString(),
                    onValueChange = viewModel::ubahMengendap,
                    label = { Text("Mengendap (hari)") },
                    singleLine = true,
                    enabled = bisa,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = state.isi.teksSnk,
                onValueChange = viewModel::ubahSnk,
                label = { Text("Teks Syarat & Ketentuan") },
                minLines = 4,
                enabled = bisa,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.isi.idleLogoutMenit.toString(),
                onValueChange = viewModel::ubahIdle,
                label = { Text("Auto-logout bila aplikasi ditinggal (menit)") },
                supportingText = { Text("Sesi berakhir otomatis setelah aplikasi ditutup/ditinggal lebih lama dari ini.") },
                singleLine = true,
                enabled = bisa,
                modifier = Modifier.fillMaxWidth()
            )

            state.pesan?.let { pesan ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = if (state.berhasil) BrandTealSoft else MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = pesan,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (state.berhasil) BrandTealDeep
                        else MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = viewModel::simpan,
                enabled = bisa && !state.sibuk,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.sibuk) {
                    CircularProgressIndicator(
                        modifier = Modifier.height(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Simpan pengaturan")
                }
            }

            if (!bisa) {
                Text(
                    text = "Hanya admin yang dapat mengubah pengaturan sistem.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = "Batasan: batas ambil ${Pengaturan.SLA_MIN}–${Pengaturan.SLA_MAKS} hari, " +
                    "mengendap ${Pengaturan.MENGENDAP_MIN}–${Pengaturan.MENGENDAP_MAKS} hari.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
