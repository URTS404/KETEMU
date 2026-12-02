package org.umn.application_ketemu.ui.feature.auth

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.umn.application_ketemu.R
import org.umn.application_ketemu.domain.model.UserProfile
import org.umn.application_ketemu.ui.theme.BrandFontFamily
import org.umn.application_ketemu.ui.theme.BrandGold
import org.umn.application_ketemu.ui.theme.BrandTeal
import org.umn.application_ketemu.ui.theme.BrandTealDark
import org.umn.application_ketemu.ui.theme.BrandTealDeep
import org.umn.application_ketemu.ui.theme.BrandTealLight
import org.umn.application_ketemu.ui.theme.BrandTealSoft

/**
 * Layar "Berhasil Masuk" — ditampilkan setelah pendaftaran atau login sukses,
 * sebelum pengguna masuk ke Beranda.
 *
 * Mengikuti purwarupa, dengan dua penyesuaian sesuai catatan desain:
 *  - kartu QR pribadi dihapus karena fitur QR masih wacana;
 *  - lencana centang diganti maskot KETEMU (logo aplikasi) sebagai penanda
 *    identitas, bukan ikon verifikasi generik.
 */
@Composable
fun LayarBerhasilMasuk(
    user: UserProfile,
    onLanjut: () -> Unit,
    onGantiAkun: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Color.White)
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.Image(
                painter = painterResource(R.drawable.ic_ketemu_maskot),
                contentDescription = null,
                modifier = Modifier.size(64.dp)
            )
        }

        Surface(shape = RoundedCornerShape(50), color = Color(0xFFD1FAE5)) {
            Text(
                text = "AKUN AKTIF",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                color = Color(0xFF047857),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        Text(
            text = "Selamat Datang di KETEMU!",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = BrandFontFamily,
                fontWeight = FontWeight.Black
            ),
            color = BrandTealDeep,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Akunmu siap dipakai. Laporan yang kamu buat akan langsung terlihat oleh seluruh sivitas kampus.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        // Kartu identitas sivitas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.linearGradient(listOf(BrandTealDark, BrandTeal, BrandTealLight))
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "KARTU SIVITAS KETEMU",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        color = BrandGold,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(shape = RoundedCornerShape(50), color = Color(0xFF34D399).copy(alpha = 0.25f)) {
                        Text(
                            text = user.role.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = user.fullName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = BrandFontFamily,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color.White
                    )
                    Text(
                        text = barisIdentitas(user),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.22f))
                )

                Text(
                    text = user.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.92f)
                )
                Text(
                    text = if (user.phone.isBlank()) {
                        "Nomor HP tidak dicantumkan — komunikasi lewat In-App Chat"
                    } else {
                        user.phone
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f)
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = BrandTealSoft
        ) {
            Text(
                text = "Ingat: jangan bagikan kata sandi atau kode akses ke siapa pun. Petugas KETEMU tidak pernah memintanya.",
                style = MaterialTheme.typography.bodySmall,
                color = BrandTealDeep,
                modifier = Modifier.padding(14.dp)
            )
        }

        Spacer(Modifier.height(4.dp))

        Button(
            onClick = onLanjut,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Text(
                text = "Masuk ke Beranda",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
        OutlinedButton(
            onClick = onGantiAkun,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Text("Ganti akun", style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Baris identitas: NIM/NIDN/NIP • fakultas atau unit kerja. */
private fun barisIdentitas(user: UserProfile): String {
    val nomor = user.nimNidn.takeIf { it.isNotBlank() }
    val satuan = user.fakultas?.takeIf { it.isNotBlank() }
        ?: user.pekerjaan?.takeIf { it.isNotBlank() }
    return listOfNotNull(nomor, satuan).joinToString(" • ").ifBlank { user.role.label }
}

/** Pembungkus kecil agar lebar kartu konsisten saat dipakai di layar lain. */
@Composable
internal fun SpacerWidth(lebar: Int) = Spacer(Modifier.width(lebar.dp))
