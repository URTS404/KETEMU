package org.umn.application_ketemu.ui.feature.detail

import org.umn.application_ketemu.ui.components.PesanSnackbarHost
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AlertDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Button
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import org.umn.application_ketemu.R
import org.umn.application_ketemu.core.common.UiState
import org.umn.application_ketemu.core.util.RelativeTime
import org.umn.application_ketemu.domain.model.Claim
import org.umn.application_ketemu.domain.model.ClaimStatus
import org.umn.application_ketemu.domain.model.ItemType
import org.umn.application_ketemu.domain.model.PosCatalog
import org.umn.application_ketemu.domain.model.PosLocation
import org.umn.application_ketemu.domain.model.Report
import org.umn.application_ketemu.domain.model.ResolusiKetemu
import org.umn.application_ketemu.domain.model.labelAlasanTolak
import org.umn.application_ketemu.domain.model.StatusResolusi
import org.umn.application_ketemu.domain.model.ringkasanResolusi
import org.umn.application_ketemu.ui.components.EmptyState
import org.umn.application_ketemu.ui.components.FotoZoomDialog
import org.umn.application_ketemu.ui.components.LoadingSkeletonList
import org.umn.application_ketemu.ui.components.ReportCard
import org.umn.application_ketemu.ui.components.ReportLocationSection
import org.umn.application_ketemu.ui.components.StatusChipRow
import org.umn.application_ketemu.ui.components.StatusTimeline

/** Halaman detail barang + Dashboard Tracking (timeline status) sesuai PRD. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDetailScreen(
    viewModel: ReportDetailViewModel,
    onBack: () -> Unit,
    onOpenReport: (String) -> Unit,
    onChatClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val candidates by viewModel.candidates.collectAsStateWithLifecycle()
    val myClaim by viewModel.myClaim.collectAsStateWithLifecycle()
    val klaimKartu by viewModel.klaimKartu.collectAsStateWithLifecycle()
    val canClaim by viewModel.canClaim.collectAsStateWithLifecycle()
    val sisaKesempatanKlaim by viewModel.sisaKesempatanKartu.collectAsStateWithLifecycle()
    val canChat by viewModel.canChat.collectAsStateWithLifecycle()
    val isOwner by viewModel.isOwner.collectAsStateWithLifecycle()
    val bolehLihatDetail by viewModel.bolehLihatDetail.collectAsStateWithLifecycle()
    val laporanHilangSaya by viewModel.laporanHilangSaya.collectAsStateWithLifecycle()
    val perjalanan by viewModel.perjalanan.collectAsStateWithLifecycle()
    val sedangHapus by viewModel.sedangHapus.collectAsStateWithLifecycle()
    val terhapus by viewModel.terhapus.collectAsStateWithLifecycle()
    val sedangBatalKlaim by viewModel.sedangBatalKlaim.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val resolusiSaya by viewModel.resolusiSaya.collectAsStateWithLifecycle()
    val bisaAjukanResolusi by viewModel.bisaAjukanResolusi.collectAsStateWithLifecycle()
    val bisaUbahPos by viewModel.bisaUbahPos.collectAsStateWithLifecycle()
    val sedangUbahPos by viewModel.sedangUbahPos.collectAsStateWithLifecycle()
    val pesanUbahPos by viewModel.pesanUbahPos.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showUbahPosDialog by remember { mutableStateOf(false) }

    // Formulir klaim: pemilik menuliskan ciri barang, lalu petugas pos yang
    // memverifikasi. Prosedur pengambilan dijelaskan di dialog yang sama supaya
    // tidak ada kejutan saat barang diambil.
    var showClaimForm by remember { mutableStateOf(false) }

    // Pengajuan "barang sudah ketemu": pemilik mengirim niat, petugas yang
    // memutuskan (db/0041). Catatan bersifat opsional sebagai konteks awal.
    var showResolusiDialog by remember { mutableStateOf(false) }
    var catatanResolusi by remember { mutableStateOf("") }

    // Menu "Hapus laporan": hanya untuk pemilik, dan selalu lewat konfirmasi
    // karena tindakannya permanen (berbeda dengan Arsipkan milik petugas).
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showOwnerMenu by remember { mutableStateOf(false) }

    // Setelah laporan benar-benar terhapus, halaman detail tidak punya data lagi,
    // jadi langsung kembali ke layar sebelumnya.
    LaunchedEffect(terhapus) {
        if (terhapus) onBack()
    }

    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.clearMessage()
    }

    val loadedReport = (uiState as? UiState.Success)?.data

    LaunchedEffect(pesanUbahPos) {
        val text = pesanUbahPos ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.bersihkanPesanUbahPos()
    }

    if (showUbahPosDialog) {
        UbahPosDialog(
            terpilih = loadedReport?.pos,
            sedangSimpan = sedangUbahPos,
            onDismiss = { showUbahPosDialog = false },
            onPilih = { pos ->
                viewModel.ubahPos(pos)
                showUbahPosDialog = false
            }
        )
    }

    if (showClaimForm && loadedReport != null) {
        ClaimRequestDialog(
            report = loadedReport,
            laporanHilang = laporanHilangSaya,
            onDismiss = { showClaimForm = false },
            onSubmit = { lostId, answer, proofUri ->
                viewModel.submitClaim(lostId, answer, proofUri)
                showClaimForm = false
            }
        )
    }

    if (showDeleteDialog) {
        HapusLaporanDialog(
            sedangHapus = sedangHapus,
            onDismiss = { showDeleteDialog = false },
            onConfirm = {
                showDeleteDialog = false
                viewModel.hapusLaporan()
            }
        )
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { PesanSnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.report_detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    // Pemilik boleh menghapus laporannya sendiri (salah kirim,
                    // atau barangnya sudah ditemukan sendiri). Petugas memakai
                    // Arsipkan di panel admin, bukan tombol ini.
                    if (isOwner && loadedReport != null) {
                        Box {
                            IconButton(
                                onClick = { showOwnerMenu = true },
                                enabled = !sedangHapus
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = stringResource(R.string.detail_menu_open)
                                )
                            }
                            DropdownMenu(
                                expanded = showOwnerMenu,
                                onDismissRequest = { showOwnerMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.detail_delete_report)) },
                                    onClick = {
                                        showOwnerMenu = false
                                        showDeleteDialog = true
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = null
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        when (val state = uiState) {
            UiState.Loading -> LoadingSkeletonList(
                modifier = Modifier.padding(innerPadding),
                itemCount = 2
            )

            UiState.Empty -> EmptyState(
                title = stringResource(R.string.detail_missing_title),
                description = stringResource(R.string.detail_missing_desc),
                actionLabel = stringResource(R.string.detail_missing_back),
                onAction = onBack,
                modifier = Modifier.padding(innerPadding)
            )

            is UiState.Error -> EmptyState(
                title = stringResource(R.string.empty_reports_title),
                description = stringResource(R.string.empty_reports_desc),
                modifier = Modifier.padding(innerPadding)
            )

            is UiState.Success -> DetailContent(
                report = state.data,
                candidates = candidates,
                myClaim = klaimKartu,
                canClaim = canClaim,
                sisaKesempatanKlaim = sisaKesempatanKlaim,
                canChat = canChat,
                onClaimClick = { showClaimForm = true },
                bolehLihatDetail = bolehLihatDetail,
                perjalanan = perjalanan,
                onOpenReport = onOpenReport,
                onChatClick = onChatClick,
                sedangBatalKlaim = sedangBatalKlaim,
                onBatalkanKlaim = { viewModel.batalkanKlaim() },
                tampilkanResolusi = isOwner && state.data.type == ItemType.LOST,
                resolusi = resolusiSaya,
                bisaAjukanResolusi = bisaAjukanResolusi,
                onAjukanResolusi = { catatan, foto -> viewModel.ajukanResolusi(catatan, foto) },
                bisaUbahPos = bisaUbahPos,
                onUbahPosClick = { showUbahPosDialog = true },
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

/**
 * Dialog koreksi pos titipan untuk petugas.
 *
 * Hanya daftar [PosCatalog] yang ditampilkan agar id yang dikirim selalu valid
 * terhadap tabel `pos_locations`. Status laporan tidak diubah — ini murni
 * pembetulan data saat pelapor salah memilih pos.
 */
@Composable
private fun UbahPosDialog(
    terpilih: PosLocation?,
    sedangSimpan: Boolean,
    onDismiss: () -> Unit,
    onPilih: (PosLocation) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ubah pos titipan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Pilih pos tempat barang benar-benar dititipkan. Pelapor akan " +
                        "melihat pos ini di laporan.",
                    style = MaterialTheme.typography.bodySmall
                )
                PosCatalog.all.forEach { pos ->
                    TextButton(
                        onClick = { onPilih(pos) },
                        enabled = !sedangSimpan,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${pos.name} · ${pos.building}" +
                                if (pos.id == terpilih?.id) "  ✓" else "",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !sedangSimpan) {
                Text("Batal")
            }
        }
    )
}

/**
 * Konfirmasi hapus laporan milik sendiri.
 *
 * Penghapusan bersifat permanen (baris di server ikut hilang beserta klaim dan
 * pencocokan yang menunjuknya), jadi selalu lewat dialog — bukan sekali tekan.
 * Kasus pemakaiannya: salah kirim laporan, atau barang hilang sudah ditemukan
 * sendiri sehingga laporannya tidak perlu dicari lagi.
 */
@Composable
private fun HapusLaporanDialog(
    sedangHapus: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.detail_delete_title)) },
        text = { Text(stringResource(R.string.detail_delete_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !sedangHapus) {
                Text(stringResource(R.string.detail_delete_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.detail_delete_cancel))
            }
        }
    )
}

/**
 * Formulir pengajuan klaim.
 *
 * Petugas pos tidak bisa menilai kepemilikan tanpa bukti, jadi pengguna wajib
 * menuliskan ciri yang hanya diketahui pemilik (nama di bagian bawah, isi tas,
 * goresan, dsb.). Prosedur pengambilan tetap dijelaskan di dialog ini agar
 * pengguna tahu bahwa barang baru diserahkan setelah KTM dicocokkan.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ClaimRequestDialog(
    report: Report,
    laporanHilang: List<Report>,
    onDismiss: () -> Unit,
    onSubmit: (String?, String, String?) -> Unit
) {
    var answer by remember(report.id) { mutableStateOf("") }
    var lostId by remember(report.id) { mutableStateOf<String?>(null) }
    var bukaPilihan by remember(report.id) { mutableStateOf(false) }
    var fotoBukti by remember(report.id) { mutableStateOf<String?>(null) }

    val pilihFoto = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> if (uri != null) fotoBukti = uri.toString() }

    val isValid = !lostId.isNullOrBlank() &&
        answer.trim().length >= ClaimUiText.MIN_ANSWER_LENGTH

    AlertDialog(
        modifier = Modifier.imePadding(),
        properties = DialogProperties(decorFitsSystemWindows = false),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.claim_form_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.claim_info_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.claim_info_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = report.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                // Bukti 1: laporan HILANG milik sendiri (draft 0051).
                if (laporanHilang.isEmpty()) {
                    Text(
                        text = "Belum ada laporan barang hilang milikmu. Buat laporan " +
                            "\"Saya Kehilangan\" dulu, lalu ajukan klaim ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Text(
                        text = "Pilih laporan hilangmu (bukti kepemilikan):",
                        style = MaterialTheme.typography.labelMedium
                    )
                    ExposedDropdownMenuBox(
                        expanded = bukaPilihan,
                        onExpandedChange = { bukaPilihan = !bukaPilihan }
                    ) {
                        val terpilih = laporanHilang.firstOrNull { it.id == lostId }
                        OutlinedTextField(
                            value = terpilih?.let { "${it.title} · ${it.lastSeenLocation}" } ?: "",
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            label = { Text("Laporan hilang saya") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = bukaPilihan)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = bukaPilihan,
                            onDismissRequest = { bukaPilihan = false }
                        ) {
                            laporanHilang.forEach { laporan ->
                                DropdownMenuItem(
                                    text = { Text("${laporan.title} · ${laporan.lastSeenLocation}") },
                                    onClick = {
                                        lostId = laporan.id
                                        bukaPilihan = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Bukti 2: ciri khusus yang tidak tampil di deskripsi publik.
                OutlinedTextField(
                    value = answer,
                    onValueChange = { answer = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.claim_form_answer_label)) },
                    placeholder = { Text(stringResource(R.string.claim_form_answer_placeholder)) },
                    supportingText = {
                        Text("Minimal ${ClaimUiText.MIN_ANSWER_LENGTH} karakter, tulis dengan kalimatmu sendiri.")
                    },
                    minLines = 3,
                    maxLines = 5
                )

                // Bukti 3 (opsional): foto bukti kepemilikan (nota, serial, foto lama).
                Text(
                    text = "Foto bukti kepemilikan (opsional, mempercepat verifikasi):",
                    style = MaterialTheme.typography.labelMedium
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = { pilihFoto.launch("image/*") }) {
                        Text(if (fotoBukti == null) "Pilih foto bukti" else "Ganti foto")
                    }
                    if (fotoBukti != null) {
                        TextButton(onClick = { fotoBukti = null }) { Text("Hapus") }
                    }
                }
                if (fotoBukti != null) {
                    Text(
                        text = "Foto bukti siap diunggah.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(lostId, answer, fotoBukti) },
                enabled = isValid
            ) {
                Text(text = stringResource(R.string.claim_form_submit))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.claim_form_cancel))
            }
        }
    )
}

/**
 * Kartu status klaim milik pengguna aktif pada barang ini.
 *
 * Setelah klaim dikirim, tombol "Ini Barang Saya" diganti kartu ini supaya
 * pengguna tahu klaimnya sedang diperiksa; saat disetujui, kode pengambilan
 * ditampilkan di sini (sumber yang sama dengan notifikasi).
 */
@Composable
private fun MyClaimCard(
    claim: Claim,
    modifier: Modifier = Modifier,
    sedangBatal: Boolean = false,
    onBatalkan: () -> Unit = {},
    sisaKesempatan: Int? = null,
    onAjukanUlang: (() -> Unit)? = null
) {
    val sudahDiambil = claim.handedOverAt != null
    val (statusText, statusColor) = when {
        // Serah terima sudah dicatat petugas: kode pengambilan tidak relevan lagi.
        sudahDiambil -> stringResource(R.string.claim_status_taken) to
            MaterialTheme.colorScheme.primary
        claim.status == ClaimStatus.MENUNGGU -> stringResource(R.string.claim_status_pending) to
            MaterialTheme.colorScheme.tertiary
        claim.status == ClaimStatus.DISETUJUI -> stringResource(R.string.claim_status_approved) to
            MaterialTheme.colorScheme.primary
        else -> stringResource(R.string.claim_status_rejected) to
            MaterialTheme.colorScheme.error
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.claim_status_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = statusColor
            )

            when {
                sudahDiambil -> {
                    Text(
                        text = stringResource(R.string.claim_status_taken_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                claim.status == ClaimStatus.DISETUJUI && claim.pickupCode != null -> {
                    Text(
                        text = stringResource(
                            R.string.claim_status_pickup_code,
                            claim.pickupCode
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.claim_status_pickup_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                claim.status == ClaimStatus.DITOLAK -> {
                    // Alasan tetap (kode) + catatan bebas petugas, apa adanya —
                    // pemilik harus tahu apa yang harus diperbaiki.
                    val alasan = labelAlasanTolak(claim.rejectCode)
                    val catatan = claim.decisionNote?.takeIf { it.isNotBlank() }
                    Text(
                        text = when {
                            alasan != null && catatan != null -> "$alasan. $catatan"
                            alasan != null -> alasan
                            catatan != null ->
                                stringResource(R.string.claim_status_rejected_note, catatan)
                            else -> stringResource(R.string.claim_status_rejected_desc)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (sisaKesempatan != null) {
                        val batas = org.umn.application_ketemu.domain.model.BATAS_PENOLAKAN_KLAIM
                        Text(
                            text = if (sisaKesempatan > 0) {
                                "Kesempatan klaim ulang: $sisaKesempatan dari $batas kali."
                            } else {
                                "Kesempatan klaim habis — klaim untuk barang ini sudah ditolak " +
                                    "$batas kali. Hubungi petugas pos bila barang benar milik Anda."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (sisaKesempatan > 0) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                    }
                }

                else -> {
                    Text(
                        text = stringResource(R.string.claim_status_pending_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = stringResource(R.string.claim_status_your_answer, claim.answer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )

            if (claim.status == ClaimStatus.DITOLAK && onAjukanUlang != null) {
                Button(
                    onClick = onAjukanUlang,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    )
                ) {
                    Text(
                        text = "Ajukan klaim ulang",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailContent(
    report: Report,
    candidates: List<Report>,
    myClaim: Claim?,
    canClaim: Boolean,
    sisaKesempatanKlaim: Int,
    canChat: Boolean,
    onClaimClick: () -> Unit,
    bolehLihatDetail: Boolean,
    perjalanan: List<org.umn.application_ketemu.domain.model.TahapPerjalanan>,
    onChatClick: (String) -> Unit,
    onOpenReport: (String) -> Unit,
    sedangBatalKlaim: Boolean,
    onBatalkanKlaim: () -> Unit,
    tampilkanResolusi: Boolean,
    resolusi: ResolusiKetemu?,
    bisaAjukanResolusi: Boolean,
    onAjukanResolusi: (String, String?) -> Unit,
    bisaUbahPos: Boolean,
    onUbahPosClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Dialog pengajuan disimpan di sini agar DetailContent cukup menerima data.
    var showResolusiDialog by remember { mutableStateOf(false) }
    var catatanResolusi by remember { mutableStateOf("") }
    var fotoBuktiResolusi by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Foto: laporan TEMUAN yang sudah diverifikasi petugas boleh dilihat
        // semua pengguna (db/0062); selain itu hanya pemilik & petugas (0051).
        if (bolehLihatDetail || !report.photoUri.isNullOrBlank()) {
            ReportPhoto(report)
        } else {
            // Detail barang (foto & deskripsi) sensitif: server hanya
            // mengirimkannya ke pemilik laporan & petugas (db/0051).
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Foto & detail barang hanya terlihat oleh petugas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp)
                )
            }
        }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Laporan bisa dibuka dari Aktivitas/notifikasi lama walau sudah
            // diarsipkan petugas (tidak tampil lagi di Beranda). Tanpa catatan
            // ini, pengguna mengira laporannya hilang dari sistem.
            if (report.isArchived) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.detail_archived_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        // Alasan dari petugas (db/0061) — hanya terisi bila
                        // petugas menuliskannya saat mengarsipkan.
                        report.archiveNote?.takeIf { it.isNotBlank() }?.let { alasan ->
                            Text(
                                text = stringResource(R.string.detail_archived_reason, alasan),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        if (report.type == ItemType.LOST) R.string.filter_lost
                        else R.string.filter_found
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (report.type == ItemType.LOST) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
                StatusChipRow(status = report.status, syncStatus = report.syncStatus)
            }

            Text(text = report.title, style = MaterialTheme.typography.headlineSmall)
            if (bolehLihatDetail) {
                Text(text = report.description, style = MaterialTheme.typography.bodyLarge)
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "Deskripsi lengkap barang ini hanya dapat dilihat oleh " +
                            "petugas pos. Memilikinya? Tekan \"Ini Barang Saya\" dan sertakan " +
                            "bukti kepemilikan (laporan hilang Anda + ciri khusus).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Place,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = report.lastSeenLocation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Laporan TEMUAN: pos titipan adalah tempat barang diserahkan,
            // terpisah dari lokasi penemuan. Laporan HILANG tidak punya pos.
            if (report.type == ItemType.FOUND) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Place,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = report.pos?.let { "Dititipkan di ${it.name} · ${it.building}" }
                            ?: "Belum dititipkan ke pos",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (bisaUbahPos) {
                    OutlinedButton(
                        onClick = onUbahPosClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Ubah pos titipan", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Titik GPS hanya muncul bila laporan memang menyimpannya, sehingga
            // laporan lama (tanpa koordinat) tetap tampil seperti sebelumnya.
            report.coordinates?.takeIf { it.isValid }?.let { point ->
                ReportLocationSection(
                    point = point,
                    label = report.lastSeenLocation,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Text(
                text = "Dilaporkan oleh ${report.ownerName} · " +
                    RelativeTime.format(report.createdAt),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            StatusTimeline(report = report, tahap = perjalanan, modifier = Modifier.fillMaxWidth())

            // Pemilik laporan HILANG: pengajuan selesai tidak sepihak. Selama
            // menunggu, tombol diganti kartu status agar tidak dobel.
            if (tampilkanResolusi) {
                ResolusiSection(
                    resolusi = resolusi,
                    bisaAjukan = bisaAjukanResolusi,
                    onAjukan = {
                        catatanResolusi = ""
                        fotoBuktiResolusi = null
                        showResolusiDialog = true
                    }
                )
            }

            if (showResolusiDialog) {
                ResolusiAjukanDialog(
                    sedangKirim = false,
                    catatan = catatanResolusi,
                    onCatatanChange = { catatanResolusi = it },
                    fotoBukti = fotoBuktiResolusi,
                    onFotoChange = { fotoBuktiResolusi = it },
                    onDismiss = { showResolusiDialog = false },
                    onKonfirmasi = {
                        onAjukanResolusi(catatanResolusi, fotoBuktiResolusi)
                        showResolusiDialog = false
                    }
                )
            }

            // Pintu masuk percakapan (db/0019): muncul untuk laporan orang lain,
            // baik laporan HILANG (chat dengan penemu) maupun TEMUAN (chat dengan
            // pemilik). Petugas juga melihat tombol ini dan ikut memantau utas.
            if (canChat) {
                // Label mengikuti jenis laporan: pada laporan HILANG lawan
                // bicaranya adalah orang yang kehilangan, pada laporan TEMUAN
                // lawan bicaranya adalah penemu.
                val chatLabel = if (report.type == ItemType.FOUND) {
                    R.string.action_chat_found
                } else {
                    R.string.action_chat_lost
                }
                OutlinedButton(
                    onClick = { onChatClick(report.id) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(chatLabel),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // Satu pengguna satu klaim aktif per barang. Klaim yang DITOLAK boleh
            // diajukan ulang sampai 3 kali (db/0065): kartu menampilkan alasan
            // penolakan, sisa kesempatan, dan tombol ajukan ulang selama
            // kesempatan masih ada. Setelah 3 kali ditolak, tombolnya tidak muncul.
            if (myClaim != null && myClaim.status != ClaimStatus.DITOLAK) {
                MyClaimCard(
                    claim = myClaim,
                    sedangBatal = sedangBatalKlaim,
                    onBatalkan = onBatalkanKlaim
                )
            } else if (myClaim != null && myClaim.status == ClaimStatus.DITOLAK) {
                val bisaAjukanUlang = if (report.type == ItemType.FOUND) {
                    canClaim
                } else {
                    sisaKesempatanKlaim > 0
                }
                MyClaimCard(
                    claim = myClaim,
                    sisaKesempatan = sisaKesempatanKlaim,
                    onAjukanUlang = if (bisaAjukanUlang) {
                        {
                            if (report.type == ItemType.FOUND) {
                                onClaimClick()
                            } else {
                                // Dari detail laporan HILANG: buka laporan temuan
                                // tertaut untuk mengajukan klaim ulang di sana.
                                onOpenReport(myClaim.reportId)
                            }
                        }
                    } else null
                )
            } else if (canClaim) {
                Button(
                    onClick = { onClaimClick() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.action_claim),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (candidates.isNotEmpty()) {
                MatchSection(
                    report = report,
                    candidates = candidates,
                    onOpenReport = onOpenReport
                )
            }
        }
    }
}

/**
 * Bagian "Mungkin barangmu": pasangan yang ditemukan server (db/0018) untuk
 * laporan ini. Kartu kandidat membuka detail laporan seberang; klaim diajukan
 * dari halaman detail barang temuan tersebut ("Ini Barang Saya"), sehingga
 * bukti ciri barang dan lokasi pos yang dipakai petugas selalu satu sumber.
 */
@Composable
private fun MatchSection(
    report: Report,
    candidates: List<Report>,
    onOpenReport: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(
                if (report.type == ItemType.LOST) R.string.match_section_title_lost
                else R.string.match_section_title_found
            ),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = stringResource(R.string.match_section_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        candidates.forEach { candidate ->
            ReportCard(
                report = candidate,
                onClick = { onOpenReport(candidate.id) }
            )
        }
    }
}

@Composable
private fun ReportPhoto(report: Report) {
    // Foto bisa gagal dimuat (URI lokal perangkat pembuat laporan yang sudah tidak
    // bisa diakses). Lebih jujur menampilkan "belum ada foto" daripada kotak kosong.
    var gagalMuat by remember(report.photoUri) { mutableStateOf(false) }

    if (report.photoUri.isNullOrBlank() || gagalMuat) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.report_photo_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        // Foto bisa diketuk untuk diperbesar, supaya pengguna dapat memeriksa
        // rincian barang (jahitan, logo, warna) sebelum mengajukan klaim.
        var tampilZoom by remember { mutableStateOf(false) }

        AsyncImage(
            model = report.photoUri,
            contentDescription = report.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                .clickable { tampilZoom = true },
            onState = { keadaan ->
                if (keadaan is AsyncImagePainter.State.Error) gagalMuat = true
            }
        )

        if (tampilZoom) {
            FotoZoomDialog(
                uri = report.photoUri,
                judul = report.title,
                onDismiss = { tampilZoom = false }
            )
        }
    }
}


/**
 * Kartu status pengajuan "barang sudah ketemu" milik pemilik laporan HILANG.
 *
 * Tiga keadaan: belum mengajukan (tombol), menunggu verifikasi (petugas akan
 * meminta bukti lewat chat), dan ditolak (alasan petugas + tombol ajukan lagi).
 */
@Composable
private fun ResolusiSection(
    resolusi: ResolusiKetemu?,
    bisaAjukan: Boolean,
    onAjukan: () -> Unit
) {
    when {
        resolusi != null && resolusi.menunggu -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Menunggu verifikasi petugas",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = ringkasanResolusi(resolusi),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        resolusi != null && resolusi.status == StatusResolusi.DISETUJUI -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Barang sudah ketemu",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = ringkasanResolusi(resolusi),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Laporan ditutup oleh petugas. Terima kasih sudah mengonfirmasi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        resolusi != null && resolusi.status == StatusResolusi.DITOLAK -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Pengajuan ditolak",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = ringkasanResolusi(resolusi),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    if (bisaAjukan) {
                        OutlinedButton(onClick = onAjukan, modifier = Modifier.fillMaxWidth()) {
                            Text("Ajukan lagi", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        bisaAjukan -> {
            OutlinedButton(
                onClick = onAjukan,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Barang sudah ketemu",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

/** Dialog konfirmasi pengajuan; menegaskan bahwa petugas yang memutuskan. */
@Composable
private fun ResolusiAjukanDialog(
    sedangKirim: Boolean,
    catatan: String,
    onCatatanChange: (String) -> Unit,
    fotoBukti: String?,
    onFotoChange: (String?) -> Unit,
    onDismiss: () -> Unit,
    onKonfirmasi: () -> Unit
) {
    val pilihFoto = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> if (uri != null) onFotoChange(uri.toString()) }
    // Pratinjau foto bukti tampil terpotong (160dp, Crop); ketuk untuk melihat
    // seluruh foto sebelum mengirim pengajuan.
    var tampilZoomFotoBukti by remember { mutableStateOf(false) }
    val labelPerbesarFoto = stringResource(R.string.report_photo_tap_zoom)

    AlertDialog(
        modifier = Modifier.imePadding(),
        properties = DialogProperties(decorFitsSystemWindows = false),
        onDismissRequest = onDismiss,
        title = { Text("Barang sudah ketemu?") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Pengajuan ini dikirim ke petugas pos. Kamu bisa melampirkan foto bukti " +
                        "(mis. foto barang di tanganmu) agar petugas tidak perlu lama meminta " +
                        "bukti lewat chat — laporan tidak langsung selesai.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = catatan,
                    onValueChange = onCatatanChange,
                    label = { Text("Catatan untuk petugas (opsional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Foto bukti (opsional, mempercepat verifikasi):",
                    style = MaterialTheme.typography.labelMedium
                )
                if (fotoBukti != null) {
                    AsyncImage(
                        model = fotoBukti,
                        contentDescription = "Pratinjau foto bukti",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClickLabel = labelPerbesarFoto) {
                                tampilZoomFotoBukti = true
                            }
                    )
                    Text(
                        text = labelPerbesarFoto,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (tampilZoomFotoBukti) {
                        FotoZoomDialog(
                            uri = fotoBukti,
                            judul = "Foto bukti",
                            onDismiss = { tampilZoomFotoBukti = false }
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = { pilihFoto.launch("image/*") }) {
                        Text(if (fotoBukti == null) "Pilih foto bukti" else "Ganti foto")
                    }
                    if (fotoBukti != null) {
                        TextButton(onClick = { onFotoChange(null) }) { Text("Hapus") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onKonfirmasi, enabled = !sedangKirim) {
                Text("Kirim pengajuan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
