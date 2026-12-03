package org.umn.application_ketemu.ui.feature.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import org.umn.application_ketemu.ui.theme.BrandTeal
import org.umn.application_ketemu.ui.theme.BrandTealDeep
import org.umn.application_ketemu.ui.theme.BrandTealSoft

/**
 * Layar serah-terima: petugas pos memverifikasi kode pengambilan milik pemilik
 * sebelum barang diserahkan. Setelah kode cocok, laporan ditandai selesai
 * diklaim dan pemilik menerima notifikasi (aturan server: db/0028).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SerahTerimaScreen(
    viewModel: SerahTerimaViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Serah-terima barang", fontWeight = FontWeight.Bold) },
                navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } }
            )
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
                text = "Barang yang sudah disetujui dan siap diambil. Cocokkan kode " +
                    "pengambilan dari pemilik sebelum menyerahkan barang.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (state.daftar.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = BrandTealSoft
                ) {
                    Text(
                        text = "Belum ada barang siap diserahkan.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = BrandTealDeep,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            state.daftar.forEach { claim ->
                val aktif = claim.id == state.terpilih?.id
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.pilih(claim) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (aktif) BrandTeal else MaterialTheme.colorScheme.outlineVariant
                    ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (aktif) BrandTealSoft
                        else MaterialTheme.colorScheme.surfaceContainerLowest
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = claim.reportTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Pengklaim: ${claim.claimantName} • ${claim.claimantEmail}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Kode tercatat: ${claim.pickupCode ?: "belum terbit"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandTealDeep
                        )
                    }
                }
            }

            state.terpilih?.let { claim ->
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = state.kode,
                    onValueChange = viewModel::ubahKode,
                    label = { Text("Kode pengambilan (6 karakter)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                (state.galat ?: state.info)?.let { pesan ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = if (state.galat != null) MaterialTheme.colorScheme.errorContainer
                        else BrandTealSoft
                    ) {
                        Text(
                            text = pesan,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (state.galat != null) MaterialTheme.colorScheme.onErrorContainer
                            else BrandTealDeep,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = viewModel::konfirmasi,
                    enabled = !state.sibuk,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (state.sibuk) {
                        CircularProgressIndicator(
                            modifier = Modifier.height(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text("Serahkan barang ke ${claim.claimantName}")
                    }
                }
            }

            state.info?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = BrandTealDeep
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
