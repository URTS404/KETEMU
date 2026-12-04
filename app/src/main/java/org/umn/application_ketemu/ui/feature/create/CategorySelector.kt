package org.umn.application_ketemu.ui.feature.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.umn.application_ketemu.R
import org.umn.application_ketemu.domain.model.KategoriBarang
import org.umn.application_ketemu.domain.model.KategoriBawaan

/**
 * Pemilih kategori barang.
 *
 * Daftar datang dari tabel `categories` (dikelola admin), bukan enum tetap,
 * supaya kategori baru langsung tersedia tanpa membangun ulang aplikasi.
 * Daftar kosong (offline / migrasi belum jalan) jatuh ke [KategoriBawaan].
 */
@Composable
fun CategorySelector(
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    pilihan: List<KategoriBarang> = KategoriBawaan.DAFTAR
) {
    val daftar = pilihan.ifEmpty { KategoriBawaan.DAFTAR }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.create_field_category),
            style = MaterialTheme.typography.labelLarge
        )
        // FlowRow, bukan Row: di layar HP sempit empat chip tidak muat satu baris
        // dan chip terakhir sempat terjepit sampai teksnya membungkus huruf per
        // huruf ("L a i n n y a"). Dengan FlowRow chip tetap selebar isinya dan
        // turun ke baris berikutnya bila tidak muat.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            daftar.forEach { kategori ->
                FilterChip(
                    selected = selected == kategori.id,
                    onClick = { onSelect(kategori.id) },
                    label = { Text(kategori.nama) }
                )
            }
        }
    }
}
