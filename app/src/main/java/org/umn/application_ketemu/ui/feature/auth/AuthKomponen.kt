package org.umn.application_ketemu.ui.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.umn.application_ketemu.R
import org.umn.application_ketemu.core.util.AturanSandi
import org.umn.application_ketemu.domain.model.PilihanProfil
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.ui.theme.BrandFontFamily
import org.umn.application_ketemu.ui.theme.BrandGold
import org.umn.application_ketemu.ui.theme.BrandOrangeSoft
import org.umn.application_ketemu.ui.theme.BrandOrange
import org.umn.application_ketemu.ui.theme.BrandTeal
import org.umn.application_ketemu.ui.theme.BrandTealDark
import org.umn.application_ketemu.ui.theme.BrandTealDeep
import org.umn.application_ketemu.ui.theme.BrandTealLight
import org.umn.application_ketemu.ui.theme.BrandTealSoft

/** Dua tab utama alur autentikasi. */
enum class TabAuth { DAFTAR, MASUK }

/**
 * Kepala halaman autentikasi: gradasi teal, maskot dalam kotak putih, wordmark
 * KETEMU + lencana "Kampus", dan pemilih tab Daftar/Masuk.
 */
@Composable
internal fun AuthHeader(
    tab: TabAuth,
    subjudul: String,
    onTabChange: (TabAuth) -> Unit,
    modifier: Modifier = Modifier,
    aksi: (@Composable () -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
            .background(
                Brush.verticalGradient(
                    listOf(BrandTealDark, BrandTeal, BrandTealLight)
                )
            )
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .padding(5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.foundation.Image(
                        painter = painterResource(R.drawable.ic_ketemu_maskot),
                        contentDescription = null,
                        modifier = Modifier.size(42.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "KETEMU",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = BrandFontFamily,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = Color.White
                        )
                        Spacer(Modifier.width(6.dp))
                        Surface(shape = RoundedCornerShape(50), color = BrandGold) {
                            Text(
                                text = "Kampus",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = BrandTealDeep,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = subjudul,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
                Spacer(Modifier.weight(1f))
                aksi?.invoke()
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.15f))
                    .padding(4.dp)
            ) {
                listOf(TabAuth.DAFTAR to "Daftar", TabAuth.MASUK to "Masuk").forEach { (nilai, label) ->
                    val aktif = nilai == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (aktif) Color.White else Color.Transparent)
                            .clickable { onTabChange(nilai) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = BrandFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = if (aktif) BrandTealDark else Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Pemilih peran bergaya grid 2x2: tiap kartu memuat ikon, nama peran, dan
 * keterangan kolom identitas yang akan diminta (mengikuti purwarupa v2).
 */
@Composable
internal fun PeranPilihan(
    terpilih: UserRole,
    onPilih: (UserRole) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Pilih Peran di Kampus",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Surface(shape = RoundedCornerShape(50), color = BrandTealSoft) {
                Text(
                    text = terpilih.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = BrandTealDeep,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }

        // Dua baris berisi dua kartu peran.
        UserRole.pilihanDaftar.chunked(2).forEach { baris ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                baris.forEach { peran ->
                    KartuPeran(
                        peran = peran,
                        terpilih = peran == terpilih,
                        onPilih = { onPilih(peran) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (baris.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        if (terpilih == UserRole.SATPAM) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = BrandOrangeSoft,
                border = androidx.compose.foundation.BorderStroke(1.dp, BrandOrange.copy(alpha = 0.38f))
            ) {
                Text(
                    text = "Akun satpam dibuat admin. Masuk memakai kode akses 10 karakter " +
                        "yang diberikan petugas pos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF9A4D00),
                    modifier = Modifier.padding(11.dp)
                )
            }
        }
    }
}

@Composable
private fun KartuPeran(
    peran: UserRole,
    terpilih: Boolean,
    onPilih: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onPilih() },
        shape = RoundedCornerShape(16.dp),
        color = if (terpilih) BrandTealSoft else MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            if (terpilih) 2.dp else 1.dp,
            if (terpilih) BrandTeal else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (terpilih) BrandTeal else Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = ikonPeran(peran),
                        contentDescription = null,
                        tint = if (terpilih) Color.White else BrandTeal,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                if (terpilih) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = BrandTeal,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = peran.labelSingkat,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = BrandTealDeep
            )
            Text(
                text = PilihanProfil.deskripsi(peran),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Ikon per peran, memakai ikon Material yang sudah tersedia di proyek. */
internal fun ikonPeran(peran: UserRole) = when (peran) {
    UserRole.USER -> Icons.Filled.School
    UserRole.DOSEN -> Icons.Filled.MenuBook
    UserRole.STAFF -> Icons.Filled.Work
    UserRole.SATPAM -> Icons.Filled.Shield
    UserRole.ADMIN -> Icons.Filled.AdminPanelSettings
}

/** Pemilih sederhana berupa kotak yang membuka daftar pilihan. */
@Composable
internal fun DropdownPilihan(
    label: String,
    nilai: String?,
    pilihan: List<String>,
    onPilih: (String) -> Unit,
    modifier: Modifier = Modifier,
    salah: Boolean = false
) {
    var terbuka by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    .border(
                        1.dp,
                        if (salah) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(14.dp)
                    )
                    .clickable { terbuka = true }
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = nilai ?: "Pilih $label",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (nilai == null) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
            }
            DropdownMenu(expanded = terbuka, onDismissRequest = { terbuka = false }) {
                pilihan.forEach { opsi ->
                    DropdownMenuItem(
                        text = { Text(opsi, style = MaterialTheme.typography.bodyMedium) },
                        onClick = {
                            onPilih(opsi)
                            terbuka = false
                        }
                    )
                }
            }
        }
    }
}

/**
 * Indikator kekuatan kata sandi tiga segmen, mengikuti purwarupa:
 * lemah (merah), sedang (oranye), kuat (hijau).
 */
@Composable
internal fun BarKekuatanSandi(sandi: String, modifier: Modifier = Modifier) {
    val kekuatan = AturanSandi.kekuatan(sandi)
    val aktif = AturanSandi.segmen(sandi)
    val warna = when (kekuatan) {
        AturanSandi.Kekuatan.KOSONG, AturanSandi.Kekuatan.LEMAH -> MaterialTheme.colorScheme.error
        AturanSandi.Kekuatan.SEDANG -> BrandOrange
        AturanSandi.Kekuatan.KUAT -> Color(0xFF10B981)
    }
    val label = when (kekuatan) {
        AturanSandi.Kekuatan.KOSONG -> "Minimal ${AturanSandi.MIN_PANJANG} karakter, ada huruf & angka"
        AturanSandi.Kekuatan.LEMAH -> "Sandi lemah"
        AturanSandi.Kekuatan.SEDANG -> "Sandi sedang"
        AturanSandi.Kekuatan.KUAT -> "Sandi kuat"
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { i ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (i < aktif) warna
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (kekuatan == AturanSandi.Kekuatan.KOSONG) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                warna
            }
        )
    }
}

/** Baris centang syarat & ketentuan dengan tautan ke halaman lengkap. */
@Composable
internal fun BarisSyarat(
    dicentang: Boolean,
    onUbah: (Boolean) -> Unit,
    onBukaSyarat: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = dicentang, onCheckedChange = onUbah)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Saya menyetujui Syarat & Ketentuan serta Kebijakan Privasi",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "Baca syarat",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = BrandTeal,
                modifier = Modifier.clickable { onBukaSyarat() }
            )
        }
    }
}

/** Kotak pesan kesalahan di bawah formulir. */
@Composable
internal fun PesanKesalahan(teks: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Text(
            text = teks,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        )
    }
}
