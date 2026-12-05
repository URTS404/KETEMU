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
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.umn.application_ketemu.domain.model.TargetPengumuman
import org.umn.application_ketemu.domain.model.pilihanSasaran
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale
import org.umn.application_ketemu.ui.theme.BrandTealDeep
import org.umn.application_ketemu.ui.theme.BrandTealSoft

/**
 * Layar Pengumuman: admin mengirim pesan singkat ke semua pengguna, peran
 * tertentu, atau fakultas tertentu; riwayat pengumuman tampil di bawahnya.
 *
 * Pengumuman disimpan di tabel `announcements` sehingga bisa dibaca lonceng
 * notifikasi di sisi pengguna.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PengumumanScreen(
    viewModel: PengumumanViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Pengumuman", fontWeight = FontWeight.Bold) },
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
                text = "Kirim kabar singkat ke pengguna, misalnya jam tutup pos atau " +
                    "pemberitahuan layanan.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text("Sasaran", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TargetPengumuman.entries.forEach { target ->
                    FilterChip(
                        selected = state.target == target,
                        onClick = { viewModel.pilihTarget(target) },
                        label = { Text(target.label, maxLines = 1) }
                    )
                }
            }

            if (state.target != TargetPengumuman.SEMUA) {
                // Dropdown, bukan isian bebas: satu huruf salah membuat
                // pengumuman tidak pernah cocok dengan sasaran mana pun.
                SasaranDropdown(
                    label = if (state.target == TargetPengumuman.PERAN) {
                        "Kirim ke peran"
                    } else {
                        "Pilih fakultas"
                    },
                    pilihan = pilihanSasaran(state.target),
                    nilai = state.targetNilai,
                    onPilih = viewModel::ubahTargetNilai
                )
            }

            OutlinedTextField(
                value = state.judul,
                onValueChange = viewModel::ubahJudul,
                label = { Text("Judul") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.pesan,
                onValueChange = viewModel::ubahPesan,
                label = { Text("Pesan") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            JadwalField(
                jadwal = state.jadwal,
                onUbah = viewModel::ubahJadwal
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
                onClick = viewModel::kirim,
                enabled = state.bolehKirim && !state.sibuk,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.sibuk) {
                    CircularProgressIndicator(
                        modifier = Modifier.height(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Kirim pengumuman")
                }
            }

            if (!state.bolehKirim) {
                Text(
                    text = "Hanya admin yang dapat mengirim pengumuman.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = "Riwayat (${state.daftar.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold
            )
            state.daftar.forEach { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = item.judul,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = item.labelTarget,
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandTealDeep
                        )
                        Spacer(Modifier.height(4.dp))
                        // Baris lama (sebelum 0040) belum punya publish_at; pakai
                        // created_at agar tidak tampil "1 Jan 1970".
                        val waktu = item.publishAt.takeIf { it > 0 } ?: item.dibuatPada
                        Text(
                            text = if (item.sudahTayang()) {
                                "Tayang ${formatJadwal(waktu)}"
                            } else {
                                "Dijadwalkan ${formatJadwal(waktu)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.sudahTayang()) BrandTealDeep
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(text = item.pesan, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * Pemilih tanggal + jam tayang memakai dialog bawaan Android.
 *
 * Menjadwalkan ke masa lalu = langsung tayang, jadi admin tidak perlu mengubah
 * apa pun untuk pengumuman mendesak (defaultnya juga "sekarang").
 */
@Composable
private fun JadwalField(jadwal: Long, onUbah: (Long) -> Unit) {
    val context = LocalContext.current
    val kalender = Calendar.getInstance().apply { timeInMillis = jadwal }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Jadwal tayang", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = {
                    android.app.DatePickerDialog(
                        context,
                        { _, tahun, bulan, hari ->
                            val baru = Calendar.getInstance().apply {
                                timeInMillis = jadwal
                                set(Calendar.YEAR, tahun)
                                set(Calendar.MONTH, bulan)
                                set(Calendar.DAY_OF_MONTH, hari)
                            }
                            onUbah(baru.timeInMillis)
                        },
                        kalender.get(Calendar.YEAR),
                        kalender.get(Calendar.MONTH),
                        kalender.get(Calendar.DAY_OF_MONTH)
                    ).show()
                }
            ) {
                Text(
                    Instant.ofEpochMilli(jadwal).atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID")))
                )
            }
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = {
                    android.app.TimePickerDialog(
                        context,
                        { _, jam, menit ->
                            val baru = Calendar.getInstance().apply {
                                timeInMillis = jadwal
                                set(Calendar.HOUR_OF_DAY, jam)
                                set(Calendar.MINUTE, menit)
                                set(Calendar.SECOND, 0)
                            }
                            onUbah(baru.timeInMillis)
                        },
                        kalender.get(Calendar.HOUR_OF_DAY),
                        kalender.get(Calendar.MINUTE),
                        true
                    ).show()
                }
            ) {
                Text(
                    Instant.ofEpochMilli(jadwal).atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("HH.mm", Locale.forLanguageTag("id-ID")))
                )
            }
        }
        Text(
            text = if (jadwal <= System.currentTimeMillis()) "Langsung tayang setelah dikirim"
            else "Akan tayang ${formatJadwal(jadwal)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** "Sen, 5 Des 2026 09.00" — dipakai di jadwal & riwayat. */
private fun formatJadwal(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .format(
            DateTimeFormatter.ofPattern("EEE, d MMM yyyy HH.mm", Locale.forLanguageTag("id-ID"))
        )

/**
 * Dropdown sasaran: menampilkan label manusia, menyimpan nilai kanonik
 * (`SATPAM`, `Fakultas Bisnis`) sehingga cocok dengan data profil pengguna.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SasaranDropdown(
    label: String,
    pilihan: List<Pair<String, String>>,
    nilai: String,
    onPilih: (String) -> Unit
) {
    var terbuka by remember { mutableStateOf(false) }
    val terpilih = pilihan.firstOrNull { it.first == nilai }?.second ?: ""

    ExposedDropdownMenuBox(
        expanded = terbuka,
        onExpandedChange = { terbuka = !terbuka }
    ) {
        OutlinedTextField(
            value = terpilih,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text("Pilih dari daftar") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = terbuka) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
        )
        ExposedDropdownMenu(
            expanded = terbuka,
            onDismissRequest = { terbuka = false }
        ) {
            if (pilihan.isEmpty()) {
                DropdownMenuItem(
                    text = { Text("Belum ada pilihan") },
                    onClick = { terbuka = false },
                    enabled = false
                )
            }
            pilihan.forEach { (kode, teks) ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text(teks, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (teks != kode) {
                                Text(
                                    text = "  ($kode)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    onClick = {
                        onPilih(kode)
                        terbuka = false
                    }
                )
            }
        }
    }
}
