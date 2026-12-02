package org.umn.application_ketemu.ui.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.umn.application_ketemu.ui.theme.BrandTealDeep
import org.umn.application_ketemu.ui.theme.BrandTealSoft

/**
 * Syarat & Ketentuan serta Kebijakan Privasi KETEMU.
 *
 * Isi disusun mengikuti persyaratan Google Play untuk aplikasi yang menyimpan
 * data pengguna: keterbukaan data yang dikumpulkan, tujuan pemakaian, dasar
 * persetujuan, retensi, hak pengguna, dan kontak pengelola.
 */
@Composable
fun SyaratKetentuanScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TextButton(onClick = onBack) { Text("Kembali") }

            Text(
                text = "Syarat & Ketentuan",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "Berlaku untuk seluruh pengguna aplikasi KETEMU di lingkungan " +
                    "Universitas Multimedia Nusantara.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Bagian(
                judul = "1. Data yang kami kumpulkan",
                isi = listOf(
                    "Identitas kampus: nama lengkap, NIM/NIDN/NIP, fakultas atau unit kerja, " +
                        "dan email resmi kampus.",
                    "Nomor HP bersifat opsional dan hanya dipakai bila kamu mengisinya.",
                    "Isi laporan: judul, deskripsi, kategori, lokasi, dan foto barang.",
                    "Percakapan dalam aplikasi (In-App Chat) antara pelapor dan penemu.",
                    "Catatan teknis: waktu akses, jenis perangkat, dan log aktivitas " +
                        "untuk keamanan sistem."
                )
            )

            Bagian(
                judul = "2. Tujuan pemakaian data",
                isi = listOf(
                    "Menampilkan laporan barang hilang/temuan kepada sivitas kampus.",
                    "Menghubungkan pelapor dengan penemu melalui fitur chat.",
                    "Memverifikasi klaim barang oleh petugas pos sebelum serah-terima.",
                    "Menjaga keamanan akun, mencegah penyalahgunaan, dan menindak pelanggaran."
                )
            )

            Bagian(
                judul = "3. Yang tidak kami lakukan",
                isi = listOf(
                    "Nomor HP kamu tidak pernah ditampilkan ke pengguna lain.",
                    "Data tidak dijual atau dibagikan ke pihak ketiga untuk iklan.",
                    "Kami tidak meminta kata sandi atau kode akses melalui chat, telepon, " +
                        "atau email.",
                    "Kami tidak membaca isi chat untuk keperluan komersial."
                )
            )

            Bagian(
                judul = "4. Keamanan akun",
                isi = listOf(
                    "Kata sandi disimpan dalam bentuk terenkripsi oleh penyedia autentikasi; " +
                        "kami tidak pernah melihat kata sandi aslimu.",
                    "Kata sandi minimal 8 karakter dan harus memuat huruf serta angka.",
                    "Jangan bagikan kata sandi atau kode akses satpam kepada siapa pun.",
                    "Akun yang terbukti menyalahgunakan sistem dapat diblokir oleh admin."
                )
            )

            Bagian(
                judul = "5. Penyimpanan dan penghapusan",
                isi = listOf(
                    "Data disimpan selama akun aktif dan diperlukan untuk operasional kampus.",
                    "Laporan yang sudah selesai dapat diarsipkan atau dihapus oleh petugas.",
                    "Kamu dapat meminta penghapusan akun dan datanya melalui admin KETEMU.",
                    "Setelah penghapusan, data tidak dapat dipulihkan."
                )
            )

            Bagian(
                judul = "6. Hak pengguna",
                isi = listOf(
                    "Melihat dan memperbarui identitas akunmu.",
                    "Menghapus laporan milikmu sendiri.",
                    "Meminta salinan atau penghapusan data pribadi.",
                    "Menolak memberikan nomor HP tanpa kehilangan akses fitur utama."
                )
            )

            Bagian(
                judul = "7. Batasan tanggung jawab",
                isi = listOf(
                    "KETEMU mempertemukan pelapor dan penemu; kepastian kepemilikan barang " +
                        "diverifikasi petugas pos.",
                    "Pengguna wajib memberikan informasi yang benar. Laporan palsu dapat " +
                        "dikenai sanksi akademik sesuai aturan kampus."
                )
            )

            Bagian(
                judul = "8. Perubahan ketentuan",
                isi = listOf(
                    "Perubahan atas ketentuan ini akan diumumkan di aplikasi. Penggunaan " +
                        "berlanjut setelah perubahan berarti kamu menyetujui versi terbaru."
                )
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = BrandTealSoft
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Kontak pengelola",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = BrandTealDeep
                    )
                    Text(
                        "Unit Pos Keamanan Kampus UMN — pos@umn.ac.id",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandTealDeep
                    )
                    Text(
                        "Terakhir diperbarui: Desember 2026",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandTealDeep
                    )
                }
            }
        }
    }
}

@Composable
private fun Bagian(judul: String, isi: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = judul,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        isi.forEach { baris ->
            Text(
                text = "•  $baris",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
