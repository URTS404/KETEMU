package org.umn.application_ketemu.ui.feature.create

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.remember
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.umn.application_ketemu.R
import org.umn.application_ketemu.domain.model.GeoPoint
import org.umn.application_ketemu.domain.model.ItemType
import org.umn.application_ketemu.domain.model.LokasiBarang
import org.umn.application_ketemu.domain.model.KategoriBawaan
import org.umn.application_ketemu.domain.model.KategoriBarang
import org.umn.application_ketemu.domain.model.PosCatalog
import org.umn.application_ketemu.domain.model.PosLocation
import org.umn.application_ketemu.ui.components.SubmissionFeedbackDialog
import org.umn.application_ketemu.ui.components.SubmissionStatus

/** Isi formulir yang dikirim pengguna saat menekan "Simpan Laporan". */
data class ReportDraft(
    val type: ItemType,
    val title: String,
    val description: String,
    val category: String,
    val location: String,
    /** Titik peta opsional; kolom teks [location] tetap wajib dan bisa diubah. */
    val coordinates: GeoPoint? = null,
    /** Pos titipan yang dipilih pelapor untuk laporan HILANG (boleh diubah petugas). */
    val pos: PosLocation? = null,
    val photoUri: String?
)

/**
 * Formulir laporan barang hilang / ditemukan.
 *
 * Form tetap berfungsi penuh saat offline — inti janji produk pada PRD.
 * Pesan setelah menyimpan membedakan dua kondisi:
 *  - offline -> "Tersimpan di HP. Akan dikirim otomatis saat online."
 *  - online  -> "Laporan berhasil dikirim."
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateReportScreen(
    viewModel: CreateReportViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    /** Jenis yang sudah terpilih saat formulir dibuka (dari hero CTA Beranda). */
    initialType: ItemType = ItemType.LOST
) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val saveState by viewModel.saveState.collectAsStateWithLifecycle()
    val kategori by viewModel.kategori.collectAsStateWithLifecycle()
    val lokasiTersedia by viewModel.lokasi.collectAsStateWithLifecycle()
    val lokasiInfo by viewModel.lokasiInfo.collectAsStateWithLifecycle()
    val isSaving = saveState is SaveUiState.Saving

    val savingTitle = stringResource(R.string.create_saving_title)
    val savingMessage = stringResource(R.string.create_saving_message)
    val successOnlineTitle = stringResource(R.string.create_success_online_title)
    val successOfflineTitle = stringResource(R.string.create_success_offline_title)
    val failedTitle = stringResource(R.string.create_failed_title)
    val failedMessage = stringResource(R.string.create_failed_message)
    val doneLabel = stringResource(R.string.create_feedback_done)
    val retryLabel = stringResource(R.string.create_feedback_retry)
    val closeLabel = stringResource(R.string.create_feedback_close)

    // Selama proses, tombol kembali (termasuk gestur sistem) dinonaktifkan
    // supaya pengguna tidak meninggalkan layar ketika laporan sedang dikirim.
    BackHandler(enabled = isSaving) { }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.create_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        enabled = !isSaving
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        ReportForm(
            isOnline = isOnline,
            isSubmitting = isSaving,
            initialType = initialType,
            kategoriPilihan = kategori,
            lokasiPilihan = lokasiTersedia,
            lokasiInfo = lokasiInfo,
            onUsulkanLokasi = viewModel::usulkanLokasi,
            onBersihkanLokasiInfo = viewModel::bersihkanLokasiInfo,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            onSubmit = { draft ->
                viewModel.saveReport(
                    type = draft.type,
                    title = draft.title,
                    description = draft.description,
                    category = draft.category,
                    location = draft.location,
                    coordinates = draft.coordinates,
                    pos = draft.pos,
                    photoUri = draft.photoUri
                )
            }
        )
    }

    val feedback: SaveFeedbackContent? = when (val state = saveState) {
        SaveUiState.Idle -> null

        SaveUiState.Saving -> SaveFeedbackContent(
            status = SubmissionStatus.SAVING,
            title = savingTitle,
            message = savingMessage,
            onDismiss = { }
        )

        is SaveUiState.Success -> SaveFeedbackContent(
            status = SubmissionStatus.SUCCESS,
            title = if (state.result.savedOffline) {
                successOfflineTitle
            } else {
                successOnlineTitle
            },
            message = if (state.result.savedOffline) {
                stringResource(
                    R.string.create_success_offline_message,
                    state.result.reportTitle
                )
            } else {
                stringResource(
                    R.string.create_success_online_message,
                    state.result.reportTitle
                )
            },
            onDismiss = onSaved,
            primaryLabel = doneLabel,
            onPrimary = onSaved
        )

        SaveUiState.Error -> SaveFeedbackContent(
            status = SubmissionStatus.ERROR,
            title = failedTitle,
            message = failedMessage,
            onDismiss = viewModel::dismissSaveError,
            primaryLabel = retryLabel,
            onPrimary = viewModel::retryLastSave,
            secondaryLabel = closeLabel,
            onSecondary = viewModel::dismissSaveError
        )
    }

    // Satu titik pemanggilan agar dialog tidak ditutup-buka ketika status
    // berubah dari proses -> berhasil/gagal; animasi ilustrasi tetap mulus.
    if (feedback != null) {
        SubmissionFeedbackDialog(
            status = feedback.status,
            title = feedback.title,
            message = feedback.message,
            onDismissRequest = feedback.onDismiss,
            primaryActionLabel = feedback.primaryLabel,
            onPrimaryAction = feedback.onPrimary,
            secondaryActionLabel = feedback.secondaryLabel,
            onSecondaryAction = feedback.onSecondary
        )
    }
}

/** Isi dialog yang diturunkan dari [SaveUiState], agar pemanggilan dialog tunggal. */
private data class SaveFeedbackContent(
    val status: SubmissionStatus,
    val title: String,
    val message: String,
    val onDismiss: () -> Unit,
    val primaryLabel: String? = null,
    val onPrimary: (() -> Unit)? = null,
    val secondaryLabel: String? = null,
    val onSecondary: (() -> Unit)? = null
)

/**
 * Isi formulir. State input disimpan dengan rememberSaveable sehingga terpulihkan
 * saat rotasi layar maupun proses sistem mematikan aplikasi sementara — penting
 * karena pengguna bisa saja sedang kehilangan sinyal ketika mengisi laporan.
 */
@Composable
private fun ReportForm(
    isOnline: Boolean,
    isSubmitting: Boolean,
    initialType: ItemType,
    kategoriPilihan: List<KategoriBarang>,
    lokasiPilihan: List<LokasiBarang>,
    lokasiInfo: String?,
    onUsulkanLokasi: (String, String) -> Unit,
    onBersihkanLokasiInfo: () -> Unit,
    onSubmit: (ReportDraft) -> Unit,
    modifier: Modifier = Modifier
) {
    var type by rememberSaveable { mutableStateOf(initialType) }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(KategoriBawaan.LAINNYA) }
    var location by rememberSaveable { mutableStateOf("") }
    // Pos titipan hanya untuk laporan TEMUAN: penemu memilih pos tempat ia
    // menitipkan barang. Laporan HILANG tidak punya barang fisik untuk dititipkan.
    var posId by rememberSaveable { mutableStateOf<String?>(null) }

    var showUsulanDialog by remember { mutableStateOf(false) }
    var usulanNama by remember { mutableStateOf("") }
    var usulanGedung by remember { mutableStateOf("") }
    // Titik peta disimpan sebagai dua Double (bukan objek GeoPoint) agar tetap
    // bertahan saat rotasi layar lewat rememberSaveable.
    var latitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var longitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var photoUri by rememberSaveable { mutableStateOf<String?>(null) }

    val coordinates = latitude?.let { lat ->
        longitude?.let { lng -> GeoPoint(latitude = lat, longitude = lng) }
    }

    // Baru di-set true setelah pengguna menekan "Simpan Laporan"; memicu
    // tampilnya pesan error per-field (isError + supportingText).
    var showErrors by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        if (!isOnline) {
            Text(
                text = stringResource(R.string.create_offline_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary
            )
        }

        Text(
            text = stringResource(R.string.create_type_label),
            style = MaterialTheme.typography.labelLarge
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = type == ItemType.LOST,
                onClick = { type = ItemType.LOST },
                label = { Text(stringResource(R.string.filter_lost)) }
            )
            FilterChip(
                selected = type == ItemType.FOUND,
                onClick = { type = ItemType.FOUND },
                label = { Text(stringResource(R.string.filter_found)) }
            )
        }

        PhotoPickerField(
            photoUri = photoUri,
            onPhotoTaken = { photoUri = it }
        )

        // Foto wajib untuk laporan temuan: hanya laporan berfoto yang punya
        // sidik rupa untuk dicocokkan lewat pencarian foto (db/0032). Tanpa
        // aturan ini, pencarian foto akan selalu kosong untuk data baru.
        if (type == ItemType.FOUND) {
            Text(
                text = stringResource(
                    if (showErrors && photoUri == null) {
                        R.string.create_error_photo
                    } else {
                        R.string.create_photo_found_hint
                    }
                ),
                style = MaterialTheme.typography.bodySmall,
                color = if (showErrors && photoUri == null) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            label = { Text(stringResource(R.string.create_field_title)) },
            placeholder = { Text(stringResource(R.string.create_field_title_hint)) },
            isError = showErrors && title.isBlank(),
            supportingText = if (showErrors && title.isBlank()) {
                { Text(stringResource(R.string.create_error_title)) }
            } else {
                null
            }
        )

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            shape = MaterialTheme.shapes.small,
            label = { Text(stringResource(R.string.create_field_description)) },
            placeholder = {
                Text(stringResource(R.string.create_field_description_hint))
            }
        )

        CategorySelector(
            selected = category,
            onSelect = { category = it },
            pilihan = kategoriPilihan
        )

        // Lokasi kini dipilih dari master (db/0042), bukan diketik bebas:
        // statistik lokasi tetap rapi dan pengguna tidak menulis tempat fiktif.
        // Bila belum ada, pengguna mengusulkan dan ADMIN yang menambahkannya.
        LokasiField(
            pilihan = lokasiPilihan,
            terpilih = location,
            isError = showErrors && location.isBlank(),
            onPilih = { location = it },
            onUsulkan = {
                usulanNama = ""
                usulanGedung = ""
                showUsulanDialog = true
            }
        )

        // Laporan TEMUAN: penemu memilih pos tempat barang dititipkan agar
        // pemilik/satpam tahu harus mengambilnya di mana. Satpam tetap dapat
        // mengoreksi bila barang ternyata masuk ke pos lain.
        if (type == ItemType.FOUND) {
            PosTitipanField(
                terpilih = PosCatalog.byId(posId),
                isError = showErrors && posId == null,
                onPilih = { posId = it.id }
            )
        }

        if (lokasiInfo != null) {
            AlertDialog(
                onDismissRequest = { onBersihkanLokasiInfo() },
                title = { Text("Usulan lokasi") },
                text = { Text(lokasiInfo.orEmpty()) },
                confirmButton = {
                    TextButton(onClick = { onBersihkanLokasiInfo() }) {
                        Text("Mengerti")
                    }
                }
            )
        }

        if (showUsulanDialog) {
            AlertDialog(
                modifier = Modifier.imePadding(),
                properties = DialogProperties(decorFitsSystemWindows = false),
                onDismissRequest = { showUsulanDialog = false },
                title = { Text("Usulkan lokasi baru") },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Usulan dikirim ke ADMIN untuk ditambahkan. Setelah " +
                                "disetujui, lokasi muncul di dropdown semua pengguna.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(
                            value = usulanNama,
                            onValueChange = { usulanNama = it },
                            label = { Text("Nama lokasi") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = usulanGedung,
                            onValueChange = { usulanGedung = it },
                            label = { Text("Gedung / patokan (opsional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onUsulkanLokasi(usulanNama, usulanGedung)
                            showUsulanDialog = false
                        }
                    ) { Text("Kirim usulan") }
                },
                dismissButton = {
                    TextButton(onClick = { showUsulanDialog = false }) { Text("Batal") }
                }
            )
        }

        LocationPickerField(
            point = coordinates,
            onPointChange = { point ->
                latitude = point?.latitude
                longitude = point?.longitude
                // Kolom teks tetap bisa diedit bebas. Isi otomatis hanya bila
                // masih kosong supaya deskripsi yang sudah ditulis tidak hilang.
                if (point != null && location.isBlank()) {
                    location = point.toCoordinateText()
                }
            }
        )

        }

        // Tombol simpan berada di bawah area scroll (bukan menumpuk di atasnya).
        // Dengan begitu kolom fokus selalu digulir ke ruang yang benar-benar
        // terlihat: di atas tombol dan di atas keyboard.
        Button(
            onClick = {
                // Submission diblokir sampai field wajib valid; bila belum,
                // tampilkan pesan error alih-alih mengirim laporan. Laporan
                // temuan juga wajib berfoto (lihat alasan di PhotoPickerField).
                if (title.isBlank() || location.isBlank() ||
                    (type == ItemType.FOUND && photoUri == null) ||
                    (type == ItemType.FOUND && posId == null)
                ) {
                    showErrors = true
                } else {
                    onSubmit(
                        ReportDraft(
                            type = type,
                            title = title,
                            description = description,
                            category = category,
                            location = location,
                            coordinates = coordinates,
                            pos = PosCatalog.byId(posId).takeIf { type == ItemType.FOUND },
                            photoUri = photoUri
                        )
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            enabled = !isSubmitting,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary
            )
        ) {
            Text(
                text = stringResource(R.string.create_save),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

/**
 * Dropdown lokasi: nilai yang disimpan adalah **nama** lokasi (kolom
 * `last_seen_location` tetap dipakai laporan lama dan statistik), tetapi asalnya
 * selalu dari master `locations`. Pilihan terakhir membuka usulan ke admin.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LokasiField(
    pilihan: List<LokasiBarang>,
    terpilih: String,
    isError: Boolean,
    onPilih: (String) -> Unit,
    onUsulkan: () -> Unit
) {
    var terbuka by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = terbuka,
        onExpandedChange = { terbuka = !terbuka }
    ) {
        OutlinedTextField(
            value = terpilih,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(),
            shape = MaterialTheme.shapes.small,
            label = { Text(stringResource(R.string.create_field_location)) },
            placeholder = { Text(stringResource(R.string.create_field_location_hint)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = terbuka) },
            isError = isError,
            supportingText = if (isError) {
                { Text(stringResource(R.string.create_error_location)) }
            } else {
                null
            }
        )
        ExposedDropdownMenu(
            expanded = terbuka,
            onDismissRequest = { terbuka = false }
        ) {
            pilihan.forEach { lokasi ->
                DropdownMenuItem(
                    text = { Text(lokasi.label(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = {
                        onPilih(lokasi.name)
                        terbuka = false
                    }
                )
            }
            DropdownMenuItem(
                text = {
                    Text(
                        "+ Usulkan lokasi baru…",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                onClick = {
                    terbuka = false
                    onUsulkan()
                }
            )
        }
    }
}

/**
 * Dropdown pos titipan untuk laporan HILANG.
 *
 * Daftar pos berasal dari [PosCatalog] (id sama dengan tabel `pos_locations`)
 * sehingga laporan bisa langsung menunjuk pos yang valid. Satpam dapat
 * mengubahnya lewat tombol "Ubah pos titipan" di halaman detail bila barang
 * ternyata masuk ke pos lain.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PosTitipanField(
    terpilih: PosLocation?,
    isError: Boolean,
    onPilih: (PosLocation) -> Unit
) {
    var terbuka by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = terbuka,
        onExpandedChange = { terbuka = !terbuka }
    ) {
        OutlinedTextField(
            value = terpilih?.let { "${it.name} · ${it.building}" }.orEmpty(),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(),
            shape = MaterialTheme.shapes.small,
            label = { Text("Dititipkan di pos") },
            placeholder = { Text("Pilih pos tujuan titipan") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = terbuka) },
            isError = isError,
            supportingText = {
                Text(
                    if (isError) {
                        "Pilih pos agar pemilik barang tahu harus mengambil di mana."
                    } else {
                        "Barang akan dititipkan di pos ini. Satpam boleh mengoreksi."
                    }
                )
            }
        )
        ExposedDropdownMenu(
            expanded = terbuka,
            onDismissRequest = { terbuka = false }
        ) {
            PosCatalog.all.forEach { pos ->
                DropdownMenuItem(
                    text = { Text("${pos.name} · ${pos.building}") },
                    onClick = {
                        onPilih(pos)
                        terbuka = false
                    }
                )
            }
        }
    }
}
