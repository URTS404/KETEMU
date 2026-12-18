package org.umn.application_ketemu.ui.feature.inbox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.umn.application_ketemu.R
import org.umn.application_ketemu.core.util.RelativeTime
import org.umn.application_ketemu.domain.model.AppNotification
import org.umn.application_ketemu.domain.model.Pengumuman
import org.umn.application_ketemu.ui.components.notificationAccent
import org.umn.application_ketemu.ui.components.notificationIcon
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Tab layar Kotak Masuk. */
enum class TabKotakMasuk(val label: String) {
    NOTIFIKASI("Notifikasi"),
    PENGUMUMAN("Pengumuman")
}

/**
 * Palet mockup `design/notifikasi/inbox-redesign.figcraft`. Mode terang memakai
 * nilai persis mockup; mode gelap mengambil token tema agar kontras tetap aman.
 */
@Immutable
private data class InboxColors(
    val surface: Color,
    val surfaceMuted: Color,
    val border: Color,
    val borderUnread: Color,
    val teal: Color,
    val tealSoft: Color,
    val amber: Color,
    val amberSoft: Color,
    val amberBorder: Color,
    val ink: Color,
    val muted: Color
)

@Composable
private fun rememberInboxColors(): InboxColors {
    val scheme = MaterialTheme.colorScheme
    val terang = scheme.surface.luminance() > 0.5f
    return remember(scheme, terang) {
        if (terang) {
            InboxColors(
                surface = Color(0xFFFFFFFF),
                surfaceMuted = Color(0xFFF7FCFB),
                border = Color(0xFFD4EAE8),
                borderUnread = Color(0xFFDDF2F0),
                teal = Color(0xFF1F868E),
                tealSoft = Color(0xFFDDF2F0),
                amber = Color(0xFF9A5817),
                amberSoft = Color(0xFFFFF4E0),
                amberBorder = Color(0xFFEFD09A),
                ink = Color(0xFF123C3E),
                muted = Color(0xFF587B7B)
            )
        } else {
            InboxColors(
                surface = scheme.surfaceContainerLow,
                surfaceMuted = scheme.surfaceContainer,
                border = scheme.outlineVariant,
                borderUnread = scheme.primary.copy(alpha = 0.55f),
                teal = scheme.primary,
                tealSoft = scheme.primaryContainer,
                amber = Color(0xFFF0B356),
                amberSoft = Color(0xFF3A2E16),
                amberBorder = Color(0xFF775A28),
                ink = scheme.onSurface,
                muted = scheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Layar Kotak Masuk: satu pintu dari lonceng Beranda dengan dua tab —
 * Notifikasi (aktivitas laporan & klaim) dan Pengumuman (siaran admin).
 * Desain mengikuti `design/notifikasi/inbox-redesign.figcraft`.
 */
@Composable
fun KotakMasukScreen(
    viewModel: KotakMasukViewModel,
    onBack: () -> Unit,
    onOpenReport: (String) -> Unit,
    initialTab: TabKotakMasuk = TabKotakMasuk.NOTIFIKASI,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    val colors = rememberInboxColors()

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            InboxHeader(
                state = state,
                tab = tab,
                colors = colors,
                onBack = onBack,
                onTabChange = { tab = it }
            )

            when (tab) {
                TabKotakMasuk.NOTIFIKASI -> NotifikasiTab(
                    state = state,
                    colors = colors,
                    onKlik = { notification ->
                        notification.reportId?.let(onOpenReport)
                    },
                    onTandai = viewModel::tandaiNotifDibaca
                )
                TabKotakMasuk.PENGUMUMAN -> PengumumanTab(
                    state = state,
                    colors = colors,
                    onTandai = viewModel::tandaiPengumumanDibaca
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Header + tab ganda
// ---------------------------------------------------------------------------
@Composable
private fun InboxHeader(
    state: KotakMasukUiState,
    tab: TabKotakMasuk,
    colors: InboxColors,
    onBack: () -> Unit,
    onTabChange: (TabKotakMasuk) -> Unit
) {
    val diNotif = tab == TabKotakMasuk.NOTIFIKASI

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border, CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = colors.ink,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Kotak Masuk",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Notifikasi aktivitas & pengumuman kampus",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            InboxTabItem(
                modifier = Modifier.weight(1f),
                label = TabKotakMasuk.NOTIFIKASI.label,
                ikon = R.drawable.ic_notification_bell,
                jumlah = state.unreadNotif,
                aktif = diNotif,
                aksen = colors.teal,
                aksenLembut = colors.tealSoft,
                colors = colors,
                onClick = { onTabChange(TabKotakMasuk.NOTIFIKASI) }
            )
            InboxTabItem(
                modifier = Modifier.weight(1f),
                label = TabKotakMasuk.PENGUMUMAN.label,
                ikon = R.drawable.ic_megaphone,
                jumlah = state.belumDilihat,
                aktif = !diNotif,
                aksen = colors.amber,
                aksenLembut = colors.amberSoft,
                colors = colors,
                onClick = { onTabChange(TabKotakMasuk.PENGUMUMAN) }
            )
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun InboxTabItem(
    label: String,
    ikon: Int,
    jumlah: Int,
    aktif: Boolean,
    aksen: Color,
    aksenLembut: Color,
    colors: InboxColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bentuk = RoundedCornerShape(26.dp)
    Row(
        modifier = modifier
            .height(52.dp)
            .clip(bentuk)
            .background(if (aktif) colors.teal else colors.surface)
            .border(1.dp, if (aktif) Color.Transparent else colors.border, bentuk)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(ikon),
            contentDescription = null,
            tint = if (aktif) Color.White else colors.muted,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = if (aktif) FontWeight.Bold else FontWeight.SemiBold,
            color = if (aktif) Color.White else colors.muted,
            maxLines = 1
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(if (aktif) Color.White else aksenLembut)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (jumlah > 99) "99+" else jumlah.toString(),
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (aktif) colors.teal else aksen
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Tab Notifikasi
// ---------------------------------------------------------------------------
@Composable
private fun NotifikasiTab(
    state: KotakMasukUiState,
    colors: InboxColors,
    onKlik: (AppNotification) -> Unit,
    onTandai: (String) -> Unit
) {
    when {
        state.memuatNotif -> MemuatBox(colors)

        state.notifKosong -> KotakKosong(
            ikon = R.drawable.ic_notification_bell,
            judul = "Belum ada notifikasi",
            deskripsi = "Kabar tentang laporan dan klaim Anda akan muncul di sini. " +
                "Pengumuman kampus ada di tab Pengumuman.",
            colors = colors
        )

        else -> {
            val kelompok = remember(state.notifications) {
                kelompokPerHari(state.notifications)
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                kelompok.forEach { (label, isi) ->
                    item(key = "label_$label") {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = colors.muted,
                            modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp)
                        )
                    }
                    items(items = isi, key = { it.id }) { notification ->
                        NotifKartu(
                            notification = notification,
                            colors = colors,
                            onClick = { onKlik(notification) },
                            onTandai = { onTandai(notification.id) }
                        )
                    }
                }
                item(key = "hint") {
                    Text(
                        text = "Ketuk \"Tandai telah dibaca\" pada tiap notifikasi untuk menandainya sudah dibaca.",
                        fontSize = 12.sp,
                        color = colors.muted,
                        modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NotifKartu(
    notification: AppNotification,
    colors: InboxColors,
    onClick: () -> Unit,
    onTandai: () -> Unit
) {
    val belumDibaca = !notification.isRead
    val aksen = notificationAccent(notification.type)
    val bentuk = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(if (belumDibaca) colors.surface else colors.surfaceMuted)
            .border(
                width = 1.dp,
                color = if (belumDibaca) colors.borderUnread else colors.border,
                shape = bentuk
            )
            .clickable(enabled = notification.reportId != null, onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(aksen.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = notificationIcon(notification.type),
                contentDescription = null,
                tint = aksen,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = notification.title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = colors.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = notification.message,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = colors.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (belumDibaca) {
                TextButton(
                    onClick = onTandai,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(
                        text = "Tandai telah dibaca",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.teal
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = RelativeTime.format(notification.createdAt),
                fontSize = 11.sp,
                color = colors.muted,
                maxLines = 1
            )
            if (belumDibaca) {
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(colors.teal)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Tab Pengumuman
// ---------------------------------------------------------------------------
@Composable
private fun PengumumanTab(
    state: KotakMasukUiState,
    colors: InboxColors,
    onTandai: (String) -> Unit
) {
    when {
        state.memuatPengumuman -> MemuatBox(colors)

        state.pengumumanKosong -> KotakKosong(
            ikon = R.drawable.ic_megaphone,
            judul = "Belum ada pengumuman",
            deskripsi = "Kabar resmi dari pengelola pos barang temuan akan muncul di sini.",
            colors = colors
        )

        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "label_terbaru") {
                Text(
                    text = "TERBARU",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = colors.muted,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp)
                )
            }
            items(items = state.pengumuman, key = { it.id }) { item ->
                PengumumanKartu(
                    item = item,
                    baru = item.id !in state.dilihatIds,
                    colors = colors,
                    onTandai = { onTandai(item.id) }
                )
            }
        }
    }
}

@Composable
private fun PengumumanKartu(
    item: Pengumuman,
    baru: Boolean,
    colors: InboxColors,
    onTandai: () -> Unit
) {
    val bentuk = RoundedCornerShape(16.dp)
    val waktu = item.publishAt.takeIf { it > 0 } ?: item.dibuatPada

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(if (baru) colors.surface else colors.surfaceMuted)
            .border(
                width = 1.dp,
                color = if (baru) colors.amberBorder else colors.border,
                shape = bentuk
            )
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.amberSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_megaphone),
                    contentDescription = null,
                    tint = colors.amber,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = item.judul,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.ink,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = RelativeTime.format(waktu),
                fontSize = 11.sp,
                color = colors.muted,
                maxLines = 1
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.amberSoft)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = item.labelSasaran(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.amber
                )
            }
            if (baru) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.teal)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Baru",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = item.pesan,
            fontSize = 13.5.sp,
            lineHeight = 20.sp,
            color = colors.ink
        )

        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.ic_shield),
                contentDescription = null,
                tint = colors.teal,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Admin KETEMU · untuk ${item.labelSasaran()}",
                fontSize = 11.sp,
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (baru) {
            TextButton(
                onClick = onTandai,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .align(Alignment.End)
                    .height(32.dp)
            ) {
                Text(
                    text = "Tandai telah dibaca",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.teal
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Komponen bersama
// ---------------------------------------------------------------------------
@Composable
private fun MemuatBox(colors: InboxColors) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = colors.teal)
            Spacer(Modifier.height(10.dp))
            Text("Memuat…", fontSize = 12.sp, color = colors.muted)
        }
    }
}

@Composable
private fun KotakKosong(
    ikon: Int,
    judul: String,
    deskripsi: String,
    colors: InboxColors
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(colors.tealSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(ikon),
                    contentDescription = null,
                    tint = colors.teal,
                    modifier = Modifier.size(44.dp)
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = judul,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.ink,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = deskripsi,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = colors.muted,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Kelompokkan notifikasi per hari (sudah terurut terbaru lebih dulu). */
private fun kelompokPerHari(
    daftar: List<AppNotification>
): List<Pair<String, List<AppNotification>>> {
    val zona = ZoneId.systemDefault()
    val hariIni = LocalDate.now(zona)
    val hasil = LinkedHashMap<String, MutableList<AppNotification>>()
    daftar.forEach { n ->
        val tanggal = Instant.ofEpochMilli(n.createdAt).atZone(zona).toLocalDate()
        val label = when (tanggal) {
            hariIni -> "HARI INI"
            hariIni.minusDays(1) -> "KEMARIN"
            else -> tanggal
                .format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("id-ID")))
                .uppercase(Locale.forLanguageTag("id-ID"))
        }
        hasil.getOrPut(label) { mutableListOf() }.add(n)
    }
    return hasil.map { it.key to it.value.toList() }
}
