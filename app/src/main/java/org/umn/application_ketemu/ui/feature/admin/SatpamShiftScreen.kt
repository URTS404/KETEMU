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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.umn.application_ketemu.domain.model.StatusShift
import org.umn.application_ketemu.ui.theme.BrandTeal
import org.umn.application_ketemu.ui.theme.BrandTealDeep
import org.umn.application_ketemu.ui.theme.BrandTealSoft

/**
 * Layar "Profil & shift": petugas memilih pos penjagaan (dari data master yang
 * dikelola admin) lalu menandai status shift-nya.
 *
 * Nilai tersimpan di `profiles.pos_id` dan `profiles.shift_status`, sehingga
 * admin bisa melihat pos mana yang sedang dijaga dan aplikasi dapat menyaring
 * antrian per pos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SatpamShiftScreen(
    viewModel: SatpamShiftViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Profil & shift", fontWeight = FontWeight.Bold) },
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
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = BrandTealDeep)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Pos penjagaan aktif",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Text(
                        text = state.namaPos,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Status: ${state.shift.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            Text(
                text = "Pilih pos",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold
            )
            state.daftarPos.forEach { pos ->
                val aktif = pos.id == state.posTerpilih
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.pilihPos(pos.id) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (aktif) BrandTealSoft else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (aktif) BrandTeal else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = pos.nama,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (aktif) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                        if (aktif) {
                            Text(
                                text = "Dipilih",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = BrandTeal
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Status shift",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusShift.entries.forEach { shift ->
                    val aktif = shift == state.shift
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.pilihShift(shift) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (aktif) BrandTeal else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (aktif) BrandTeal else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Text(
                            text = shift.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (aktif) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (aktif) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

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
                        color = if (state.berhasil) BrandTealDeep else MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = viewModel::simpan,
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
                    Text("Simpan pos & shift")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
