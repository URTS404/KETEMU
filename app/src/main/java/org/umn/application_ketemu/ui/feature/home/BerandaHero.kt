package org.umn.application_ketemu.ui.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.umn.application_ketemu.R
import org.umn.application_ketemu.domain.model.ItemType
import org.umn.application_ketemu.domain.model.UserProfile
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.ui.theme.BrandGold
import org.umn.application_ketemu.ui.theme.BrandOrange
import org.umn.application_ketemu.ui.theme.BrandOrangeSoft
import org.umn.application_ketemu.ui.theme.BrandTeal
import org.umn.application_ketemu.ui.theme.BrandTealDark
import org.umn.application_ketemu.ui.theme.BrandTealDeep
import org.umn.application_ketemu.ui.theme.BrandTealLight
import org.umn.application_ketemu.ui.theme.BrandTealSoft
import org.umn.application_ketemu.ui.theme.GradienKehilangan
import org.umn.application_ketemu.ui.theme.GradienMenemukan

/**
 * Baris identitas di bawah nama merek: program studi bila tersedia, jika tidak
 * label peran akun. Dipakai sebagai "Nama • Prodi" pada [BerandaHeader].
 */
@Composable
internal fun UserProfile.keteranganIdentitas(): String =
    studyProgram?.takeIf { it.isNotBlank() } ?: stringResource(
        when (role) {
            UserRole.ADMIN -> R.string.admin_role_admin
            UserRole.SATPAM -> R.string.admin_role_satpam
            UserRole.STAFF -> R.string.admin_role_staff
            UserRole.DOSEN -> R.string.admin_role_dosen
            UserRole.USER -> R.string.home_role_mahasiswa
        }
    )

/**
 * Header Beranda mengikuti purwarupa KETEMU: maskot dalam kotak bersudut bulat,
 * nama merek + lencana ".ac.id", lalu identitas pengguna (nama • program studi).
 *
 * Lonceng notifikasi menggantikan tombol stiker QR pada purwarupa, karena QR
 * masih berupa wacana; lonceng adalah fitur yang benar-benar ada.
 */
@Composable
fun BerandaHeader(
    namaPengguna: String,
    keteranganPengguna: String,
    unreadNotifications: Int,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = isSystemInDarkTheme()
    val aksenHeader = if (dark) MaterialTheme.colorScheme.primary else BrandTealDark
    val lembutHeader = if (dark) BrandTeal.copy(alpha = 0.22f) else BrandTealSoft

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            // Header kustom menggantikan TopAppBar, jadi inset status bar harus
            // ditambahkan sendiri (aplikasi memakai edge-to-edge).
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(lembutHeader)
                .border(1.dp, BrandTeal.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                .padding(5.dp),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.Image(
                painter = painterResource(R.drawable.ic_ketemu_maskot),
                contentDescription = null,
                modifier = Modifier.size(32.dp)
            )
        }

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.home_brand_name),
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = org.umn.application_ketemu.ui.theme.BrandFontFamily,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp,
                    color = aksenHeader,
                    maxLines = 1
                )
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = lembutHeader
                ) {
                    Text(
                        text = ".ac.id",
                        style = MaterialTheme.typography.labelSmall,
                        color = aksenHeader,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = "$namaPengguna • $keteranganPengguna",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (dark) BrandTeal.copy(alpha = 0.22f) else BrandTealSoft.copy(alpha = 0.7f))
                    .clickable(onClick = onOpenNotifications),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Notifications,
                    contentDescription = stringResource(R.string.home_notifications),
                    tint = aksenHeader,
                    modifier = Modifier.size(21.dp)
                )
            }
            if (unreadNotifications > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(BrandOrange),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (unreadNotifications > 9) "9+" else unreadNotifications.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

/**
 * Dua tombol aksi utama dari purwarupa: "Saya Kehilangan" bergradien
 * gold→orange, "Saya Menemukan" bergradien cyan→teal.
 *
 * Keduanya membuka formulir yang sama; jenis laporan dipilih di dalam formulir
 * (Hilang/Ditemukan) agar tidak ada jalan buntu saat pengguna berubah pikiran.
 */
@Composable
fun HeroActions(
    onLaporHilang: () -> Unit,
    onLaporTemuan: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Dua tombol berdampingan hanya bila lebarnya cukup. Di HP kecil (<340dp)
    // "Saya Menemukan" + keterangannya tidak terbungkus rapi bila dipaksa dua
    // kolom, jadi tombolnya ditumpuk penuh selebar layar.
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        if (maxWidth < 340.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HeroButton(
                    judul = stringResource(R.string.home_cta_lost_title),
                    keterangan = stringResource(R.string.home_cta_lost_subtitle),
                    ikon = Icons.Outlined.Search,
                    warna = GradienKehilangan,
                    onClick = onLaporHilang,
                    modifier = Modifier.fillMaxWidth()
                )
                HeroButton(
                    judul = stringResource(R.string.home_cta_found_title),
                    keterangan = stringResource(R.string.home_cta_found_subtitle),
                    ikon = Icons.Outlined.PhotoCamera,
                    warna = GradienMenemukan,
                    onClick = onLaporTemuan,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HeroButton(
                    judul = stringResource(R.string.home_cta_lost_title),
                    keterangan = stringResource(R.string.home_cta_lost_subtitle),
                    ikon = Icons.Outlined.Search,
                    warna = GradienKehilangan,
                    onClick = onLaporHilang,
                    modifier = Modifier.weight(1f)
                )
                HeroButton(
                    judul = stringResource(R.string.home_cta_found_title),
                    keterangan = stringResource(R.string.home_cta_found_subtitle),
                    ikon = Icons.Outlined.PhotoCamera,
                    warna = GradienMenemukan,
                    onClick = onLaporTemuan,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroButton(
    judul: String,
    keterangan: String,
    ikon: ImageVector,
    warna: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(Brush.linearGradient(warna))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = ikon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = judul,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            maxLines = 1
        )
        Text(
            text = keterangan,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.9f),
            maxLines = 1
        )
    }
}

/**
 * Sakelar dua tab seperti purwarupa: "Barang Ditemukan" (teal) dan
 * "Barang Hilang" (orange), masing-masing dengan jumlah laporan.
 */
@Composable
fun TipeTabs(
    aktif: ItemType?,
    jumlahTemuan: Int,
    jumlahHilang: Int,
    onPilih: (ItemType?) -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = isSystemInDarkTheme()
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
    // Di layar sangat sempit (<=340dp) lencana jumlah dilepas: dengan label utuh
    // tidak ada ruang untuk keduanya, dan label lebih penting daripada angka.
    val tampilkanJumlah = maxWidth > 340.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(
                if (dark) BrandTeal.copy(alpha = 0.14f) else BrandTealSoft.copy(alpha = 0.8f)
            )
            .border(1.dp, BrandTeal.copy(alpha = 0.16f), MaterialTheme.shapes.medium)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TabItem(
            label = stringResource(R.string.home_tab_found),
            jumlah = jumlahTemuan,
            terpilih = aktif == ItemType.FOUND,
            warnaTerpilih = if (dark) MaterialTheme.colorScheme.primary else BrandTealDark,
            onClick = { onPilih(ItemType.FOUND) },
            tampilkanJumlah = tampilkanJumlah,
            modifier = Modifier.weight(1f)
        )
        TabItem(
            label = stringResource(R.string.home_tab_lost),
            jumlah = jumlahHilang,
            terpilih = aktif == ItemType.LOST,
            warnaTerpilih = if (dark) MaterialTheme.colorScheme.tertiary else BrandOrange,
            onClick = { onPilih(ItemType.LOST) },
            tampilkanJumlah = tampilkanJumlah,
            modifier = Modifier.weight(1f)
        )
    }
    }
}

@Composable
private fun TabItem(
    label: String,
    jumlah: Int,
    terpilih: Boolean,
    warnaTerpilih: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tampilkanJumlah: Boolean = true
) {
    val dark = isSystemInDarkTheme()
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(
                if (terpilih) {
                    if (dark) MaterialTheme.colorScheme.surfaceContainerHigh
                    else MaterialTheme.colorScheme.surface
                } else {
                    Color.Transparent
                }
            )
            .clickable(onClick = onClick)
            // Padding & ukuran huruf dikecilkan: pada layar 320dp, "Barang
            // Ditemukan" dulu terpotong menjadi "Barang Ditemu…".
            .padding(horizontal = 7.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
            color = if (terpilih) warnaTerpilih else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!tampilkanJumlah) return@Row
        Spacer(Modifier.width(4.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = when {
                terpilih && dark -> warnaTerpilih.copy(alpha = 0.22f)
                terpilih -> BrandTealSoft
                dark -> MaterialTheme.colorScheme.surfaceContainerHigh
                else -> MaterialTheme.colorScheme.surface
            }
        ) {
            Text(
                text = jumlah.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = if (terpilih) warnaTerpilih else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
            )
        }
    }
}

/**
 * Kartu pengumuman auto-match di puncak Beranda (purwarupa: gradien teal).
 *
 * Isinya nyata: pasangan laporan kehilangan milik pengguna dengan laporan
 * temuan orang lain yang kategorinya sama. Bila belum ada pasangan, kartu
 * tidak ditampilkan sama sekali — lebih baik kosong daripada janji palsu.
 * Pengguna bisa menyembunyikannya untuk sesi ini.
 */
@Composable
fun AutoMatchBanner(
    kecocokan: KecocokanOtomatis?,
    onLihat: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (kecocokan == null) return
    var tersembunyi by rememberSaveable { mutableStateOf(false) }
    if (tersembunyi) return

    val judul = kecocokan.laporanTemuan.title
    val lokasi = kecocokan.laporanTemuan.lastSeenLocation
    // Satu string utuh dengan placeholder: spasi antar kata dijamin oleh nilai
    // resource, lalu bagian judul & lokasi ditebalkan lewat posisi substring.
    val teks = stringResource(R.string.home_automatch_found, judul, lokasi)
    val pesan = buildAnnotatedString {
        append(teks)
        val awalJudul = teks.indexOf(judul)
        if (awalJudul >= 0) {
            addStyle(
                SpanStyle(fontWeight = FontWeight.ExtraBold),
                awalJudul,
                awalJudul + judul.length
            )
        }
        val awalLokasi = teks.lastIndexOf(lokasi)
        if (awalLokasi >= 0) {
            addStyle(
                SpanStyle(fontWeight = FontWeight.ExtraBold),
                awalLokasi,
                awalLokasi + lokasi.length
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(Brush.horizontalGradient(listOf(BrandTealDeep, BrandTeal, BrandTealLight)))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = BrandGold,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = BrandGold
            ) {
                Text(
                    text = stringResource(R.string.home_automatch_badge),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = BrandTealDeep
                )
            }
            Spacer(Modifier.weight(1f))
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.home_automatch_dismiss),
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { tersembunyi = true }
                    .padding(5.dp)
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = pesan,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(10.dp))
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable { onLihat(kecocokan.laporanTemuan.id) },
            shape = RoundedCornerShape(12.dp),
            color = Color.White
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.home_automatch_cta),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = BrandTealDeep
                )
                Spacer(Modifier.width(3.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = BrandTealDeep,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}
