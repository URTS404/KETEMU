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
import org.umn.application_ketemu.domain.model.PilihanProfil
import org.umn.application_ketemu.domain.model.UserProfile
import org.umn.application_ketemu.domain.model.UserRole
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
    // Latar eksplisit dari tema: dulu layar ini transparan sehingga pada mode
    // gelap warna latar induk "bocor" dan halaman terlihat gelap padahal
    // pengaturan masih terang.
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
    Column(
        modifier = Modifier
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
                text = "TERVERIFIKASI",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                color = Color(0xFF047857),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        Text(
            text = "Akun Sivitas Aktif!",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = BrandFontFamily,
                fontWeight = FontWeight.Black
            ),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Selamat datang, ${user.fullName}! Laporanmu langsung terlihat seluruh sivitas kampus.",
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

                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.22f))
                )

                BarisKartu(
                    label = PilihanProfil.labelIdentitas(user.role).substringBefore(" /"),
                    nilai = user.nimNidn.ifBlank { "-" }
                )
                BarisKartu(
                    // Admin tidak punya fakultas; yang ditampilkan jabatannya.
                    label = when (user.role) {
                        UserRole.STAFF -> "Unit Kerja"
                        UserRole.SATPAM -> "Pos Penjagaan"
                        UserRole.ADMIN -> "Jabatan"
                        else -> "Fakultas"
                    },
                    nilai = user.fakultas ?: user.pekerjaan ?: "-"
                )
                BarisKartu(label = "Email", nilai = user.email)
                BarisKartu(
                    label = "Nomor HP",
                    nilai = user.phone.ifBlank { "Tidak diisi (In-App Chat)" }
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
                text = "Lanjut ke Beranda KETEMU",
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
            Text("Kembali ke Form Daftar", style = MaterialTheme.typography.labelLarge)
        }
    }
    }
}

/** Satu baris label–nilai di kartu identitas sivitas. */
@Composable
private fun BarisKartu(label: String, nilai: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = nilai,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.4f)
        )
    }
}

/** Pembungkus kecil agar lebar kartu konsisten saat dipakai di layar lain. */
@Composable
internal fun SpacerWidth(lebar: Int) = Spacer(Modifier.width(lebar.dp))
