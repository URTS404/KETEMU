package org.umn.application_ketemu.ui.feature.admin

import org.umn.application_ketemu.ui.components.PesanSnackbarHost
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.umn.application_ketemu.R
import org.umn.application_ketemu.core.util.RelativeTime
import org.umn.application_ketemu.domain.model.ItemType
import org.umn.application_ketemu.domain.model.KategoriBawaan
import org.umn.application_ketemu.domain.model.PosCatalog
import org.umn.application_ketemu.domain.model.PosLocation
import org.umn.application_ketemu.domain.model.Report
import org.umn.application_ketemu.domain.model.ReportStatus
import org.umn.application_ketemu.ui.components.labelKategori
import org.umn.application_ketemu.ui.components.reportStatusLabel

/**
 * Antrean moderasi: laporan baru yang belum diverifikasi petugas.
 *
 * Aksi utama membuka dialog serah-terima: satpam memilih Pos tujuan yang
 * benar-benar menerima barang, lalu status naik ke [ReportStatus.DISERAHKAN_KE_POS].
 * Aksi kedua mengarsipkan laporan yang tidak relevan.
 *
 * Tampilan mengikuti referensi desain ruang admin: header besar, satu kartu
 * ringkasan mint ("perlu ditinjau"), lalu kartu laporan putih berisi ikon
 * kategori, identitas pelapor, lokasi terakhir, dan dua tombol keputusan.
 */
@Composable
fun AdminModerationScreen(
    viewModel: AdminModerationViewModel,
    onBack: (() -> Unit)? = null
) {
    val queue by viewModel.queue.collectAsStateWithLifecycle()
    val allowed by viewModel.isAllowed.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Laporan yang menunggu konfirmasi serah-terima. Dialog baru muncul setelah
    // satpam menekan "Verifikasi", sehingga tidak ada status yang berubah tanpa
    // persetujuan eksplisit.
    var handoverTarget by remember { mutableStateOf<Report?>(null) }
    // Laporan yang akan diarsipkan: dialog meminta alasan (opsional) dulu.
    var archiveTarget by remember { mutableStateOf<Report?>(null) }

    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.clearMessage()
    }

    // Pengguna tanpa hak tetap melihat kerangka panel + pesan penolakan.
    if (!allowed) {
        AdminScaffold(
            title = stringResource(R.string.admin_menu_moderation),
            onBack = onBack
        ) { padding ->
            AdminAccessDenied(modifier = Modifier.padding(padding))
        }
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { PesanSnackbarHost(hostState = snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                AdminReveal(index = 0) {
                    AdminScreenHeader(
                        title = stringResource(R.string.admin_menu_moderation),
                        subtitle = stringResource(R.string.admin_moderation_subtitle),
                        onBack = onBack
                    )
                }
            }

            item(key = "summary") {
                AdminReveal(index = 1) {
                    ModerationSummaryCard(
                        count = queue.size,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            item(key = "section") {
                AdminReveal(index = 2) {
                    AdminSectionHeader(
                        title = stringResource(R.string.admin_moderation_queue_section),
                        modifier = Modifier.padding(top = 8.dp),
                        trailing = {
                            Text(
                                // Jumlah pada judul bagian memakai sumber data yang
                                // sama dengan kartu ringkasan, jadi selalu cocok.
                                text = stringResource(
                                    R.string.admin_moderation_queue_count,
                                    queue.size
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                }
            }

            if (queue.isEmpty()) {
                item(key = "empty") {
                    AdminReveal(index = 3) { ModerationEmptyCard() }
                }
            } else {
                itemsIndexed(items = queue, key = { _, report -> report.id }) { index, report ->
                    AdminReveal(index = index + 3, modifier = Modifier.animateItem()) {
                        ModerationCard(
                            report = report,
                            onVerify = { handoverTarget = report },
                            onArchive = { archiveTarget = report }
                        )
                    }
                }
            }

            item(key = "hint") {
                AdminReveal(index = queue.size + 3) {
                    AdminHintRow(
                        text = stringResource(R.string.admin_moderation_hint),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }

    // Dialog konfirmasi: satpam memilih pos tujuan, baru status laporan berubah.
    handoverTarget?.let { report ->
        HandoverDialog(
            report = report,
            onDismiss = { handoverTarget = null },
            onConfirm = { posId ->
                handoverTarget = null
                viewModel.verifyAndForward(report.id, posId)
            }
        )
    }

    // Dialog arsip: alasan ditulis petugas (opsional) sebelum laporan
    // disembunyikan, supaya pelapor tahu sebabnya dan arsip bisa ditelusuri.
    archiveTarget?.let { report ->
        ArchiveDialog(
            report = report,
            onDismiss = { archiveTarget = null },
            onConfirm = { alasan ->
                archiveTarget = null
                viewModel.archive(report.id, alasan)
            }
        )
    }
}

/**
 * Kartu ringkasan antrean: label "perlu ditinjau", angka besar, dan ikon
 * perisai di kotak putih sebagai penanda tugas verifikasi.
 *
 * Bentuknya memakai [AdminSummaryCard] bersama agar gradasi mint dan susunan
 * angkanya identik dengan kartu ringkasan layar admin lain.
 */
@Composable
private fun ModerationSummaryCard(
    count: Int,
    modifier: Modifier = Modifier
) {
    AdminSummaryCard(
        label = stringResource(R.string.admin_moderation_pending_label),
        count = count,
        unit = stringResource(R.string.admin_moderation_pending_unit),
        iconRes = R.drawable.ic_admin_moderation,
        tone = rememberAdminTones().mint,
        modifier = modifier
    )
}

/**
 * Satu laporan pada antrean.
 *
 * Urutan bacaan mengikuti keputusan moderator: status & waktu masuk -> barang
 * apa -> siapa pelapornya -> di mana terakhir terlihat -> aksi.
 */
@Composable
private fun ModerationCard(
    report: Report,
    onVerify: () -> Unit,
    onArchive: () -> Unit,
    modifier: Modifier = Modifier
) {
    val categoryTone = adminCategoryTone(report.category, rememberAdminTones())

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ModerationStatusChip(status = report.status)
                ModerationTypeChip(type = report.type)
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = RelativeTime.format(report.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(categoryTone.container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = adminCategoryIcon(report.category)),
                        contentDescription = null,
                        tint = categoryTone.content,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = report.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            ReportMetaRow(icon = Icons.Default.Person, text = report.ownerName)
            ReportMetaRow(icon = Icons.Default.Place, text = report.lastSeenLocation)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Hanya barang temuan yang punya wujud untuk diserahkan ke Pos.
                // Laporan kehilangan tidak punya barang fisik, jadi cukup bisa
                // diarsipkan bila isinya tidak pantas tampil di Beranda.
                val isFound = report.type == ItemType.FOUND
                if (isFound) {
                    Button(
                        onClick = onVerify,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        // Label panjang ("Verifikasi & teruskan ke Pos") dibatasi satu
                        // baris agar tinggi kedua tombol tetap sejajar.
                        Text(
                            text = stringResource(R.string.admin_action_verify),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedButton(
                    onClick = onArchive,
                    modifier = Modifier
                        // Tanpa tombol Verifikasi, Arsipkan mengisi lebar penuh.
                        .then(if (isFound) Modifier else Modifier.weight(1f))
                        .heightIn(min = 44.dp),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.admin_action_archive),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** Baris metadata berikon (pelapor / lokasi) di dalam kartu laporan. */
@Composable
private fun ReportMetaRow(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Dialog konfirmasi serah-terima.
 *
 * Satpam melihat ringkasan barang lalu memilih pos tempat barang benar-benar
 * dititipkan. Pos sengaja dipilih di sini (bukan oleh pelapor) karena hanya
 * petugas yang tahu ke pos mana barang akhirnya dibawa.
 *
 * @param onConfirm menerima id pos terpilih; dipanggil hanya setelah satpam
 *   menekan tombol konfirmasi.
 */
@Composable
private fun HandoverDialog(
    report: Report,
    onDismiss: () -> Unit,
    onConfirm: (posId: String) -> Unit
) {
    val tones = rememberAdminTones()
    val categoryTone = adminCategoryTone(report.category, tones)
    // Pos yang sudah tercatat (mis. laporan temuan lama) jadi pilihan awal;
    // kalau belum ada, pakai pos pertama sebagai default netral.
    var selectedPosId by rememberSaveable(report.id) {
        mutableStateOf(report.pos?.id ?: PosCatalog.default.id)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.admin_handover_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(categoryTone.container),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = adminCategoryIcon(report.category)),
                            contentDescription = null,
                            tint = categoryTone.content,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = report.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                if (report.type == ItemType.LOST) {
                                    R.string.filter_lost
                                } else {
                                    R.string.filter_found
                                }
                            ) + " · " + labelKategori(report.category),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                ReportMetaRow(icon = Icons.Default.Person, text = report.ownerName)
                ReportMetaRow(icon = Icons.Default.Place, text = report.lastSeenLocation)

                Text(
                    text = stringResource(R.string.admin_handover_pos_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PosCatalog.all.forEach { pos ->
                        PosOptionRow(
                            pos = pos,
                            selected = pos.id == selectedPosId,
                            onClick = { selectedPosId = pos.id }
                        )
                    }
                }

                AdminHintRow(text = stringResource(R.string.admin_handover_hint))
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedPosId) }) {
                Text(text = stringResource(R.string.admin_handover_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.admin_handover_cancel))
            }
        }
    )
}

/**
 * Dialog pengarsipan: petugas boleh menulis alasan (opsional) sebelum laporan
 * disembunyikan dari Beranda. Alasan tampil di kartu Arsip, di halaman detail
 * pelapor, serta ikut ke notifikasi dan audit log.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ArchiveDialog(
    report: Report,
    onDismiss: () -> Unit,
    onConfirm: (alasan: String?) -> Unit
) {
    var alasan by rememberSaveable(report.id) { mutableStateOf("") }
    val saran = listOf(
        "Duplikat",
        "Barang sudah diambil langsung",
        "Tidak relevan",
        "Informasi tidak lengkap"
    )

    AlertDialog(
        modifier = Modifier.imePadding(),
        properties = DialogProperties(decorFitsSystemWindows = false),
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.admin_archive_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.admin_archive_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${report.title} · ${report.ownerName}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                OutlinedTextField(
                    value = alasan,
                    onValueChange = { if (it.length <= MAKS_ALASAN_ARSIP) alasan = it },
                    label = { Text(stringResource(R.string.admin_archive_note_label)) },
                    placeholder = { Text(stringResource(R.string.admin_archive_note_hint)) },
                    minLines = 2,
                    supportingText = { Text("${alasan.length}/$MAKS_ALASAN_ARSIP") },
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    saran.forEach { teks ->
                        FilterChip(
                            selected = alasan == teks,
                            onClick = { alasan = if (alasan == teks) "" else teks },
                            label = { Text(teks) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(alasan) }) {
                Text(text = stringResource(R.string.admin_archive_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.admin_archive_cancel))
            }
        }
    )
}

/** Batas panjang alasan arsip; sama dengan constraint `reports_archive_note_len` (db/0061). */
private const val MAKS_ALASAN_ARSIP = 300

/** Satu pilihan pos pada dialog; bentuknya mengikuti tone pastel panel admin. */
@Composable
private fun PosOptionRow(
    pos: PosLocation,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tone = rememberAdminTones().mint

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) tone.container else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) tone.content else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (selected) tone.content else Color.Transparent)
                    .border(
                        width = 1.dp,
                        color = if (selected) tone.content else MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = tone.container,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pos.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) tone.content else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = pos.building,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Chip status pada kartu antrean.
 *
 * Warna amber dipakai tetap (bukan warna status umum) karena antrean moderasi
 * hanya berisi laporan berstatus "Dilaporkan"; labelnya tetap diambil dari
 * [reportStatusLabel] agar teks status tidak diduplikasi di sini.
 */
@Composable
private fun ModerationStatusChip(status: ReportStatus) {
    val tone = rememberAdminTones().amber

    Surface(
        shape = MaterialTheme.shapes.small,
        color = tone.container
    ) {
        Text(
            text = stringResource(reportStatusLabel(status)),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = tone.content
        )
    }
}

/**
 * Chip penanda jenis laporan (Hilang/Ditemukan).
 *
 * Penting sejak aksi berbeda per jenis: barang temuan bisa diverifikasi ke Pos,
 * sedangkan laporan hilang hanya bisa diarsipkan. Warna netral dipakai agar
 * tidak bersaing dengan chip status amber di sebelahnya.
 */
@Composable
private fun ModerationTypeChip(type: ItemType) {
    val tone = rememberAdminTones().slate

    Surface(
        shape = MaterialTheme.shapes.small,
        color = tone.container
    ) {
        Text(
            text = stringResource(
                if (type == ItemType.FOUND) R.string.report_type_found else R.string.report_type_lost
            ),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = tone.content
        )
    }
}

/**
 * Keadaan "antrean bersih".
 *
 * Header dan kartu ringkasan tetap tampil supaya pengguna tahu layar ini
 * memang kosong, bukan gagal memuat.
 */
@Composable
private fun ModerationEmptyCard(modifier: Modifier = Modifier) {
    val tone = rememberAdminTones().slate

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(tone.container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_admin_clipboard_check),
                    contentDescription = null,
                    tint = tone.content,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.admin_queue_empty),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.admin_queue_empty_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Ikon kategori barang; dipakai sebagai penanda visual cepat pada kartu. */
@DrawableRes
private fun adminCategoryIcon(category: String): Int = when (category) {
    KategoriBawaan.ELEKTRONIK -> R.drawable.ic_admin_device
    KategoriBawaan.DOKUMEN -> R.drawable.ic_admin_document
    KategoriBawaan.AKSESORIS -> R.drawable.ic_admin_bag
    else -> R.drawable.ic_admin_archive
}

/** Tone ikon per kategori, dipilih dari palet pastel panel admin. */
private fun adminCategoryTone(category: String, tones: AdminTones): AdminTone =
    when (category) {
        KategoriBawaan.ELEKTRONIK -> tones.blue
        KategoriBawaan.DOKUMEN -> tones.amber
        KategoriBawaan.AKSESORIS -> tones.violet
        else -> tones.slate
    }

