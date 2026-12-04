package org.umn.application_ketemu.ui.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.InputChip
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import org.umn.application_ketemu.domain.model.HasilCariFoto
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.umn.application_ketemu.R
import org.umn.application_ketemu.core.common.UiState
import org.umn.application_ketemu.domain.model.ItemType
import org.umn.application_ketemu.domain.model.Pengumuman
import org.umn.application_ketemu.domain.model.popupPengumuman
import org.umn.application_ketemu.domain.model.KategoriBarang
import org.umn.application_ketemu.domain.model.ReportStatus
import org.umn.application_ketemu.ui.components.EmptyState
import org.umn.application_ketemu.ui.components.StateIcon
import org.umn.application_ketemu.ui.components.InitialsAvatar
import org.umn.application_ketemu.ui.components.LoadingSkeletonList
import org.umn.application_ketemu.ui.components.ReportPhotoCard
import org.umn.application_ketemu.ui.theme.BrandOrange
import org.umn.application_ketemu.ui.theme.BrandTeal
import org.umn.application_ketemu.ui.theme.BrandTealDeep
import org.umn.application_ketemu.ui.theme.BrandTealSoft
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/*
 * Warna aksi layar ini tidak lagi berupa konstanta lokal. Semuanya diambil dari
 * palet merek yang sama dengan tema — teal #1D8A99/#156E7A dan orange #F7941D —
 * lewat MaterialTheme.colorScheme, sehingga Beranda otomatis ikut berubah saat
 * palet disesuaikan dan skema gelap tetap terbaca.
 */

/**
 * Layar Beranda (Home Feed).
 *
 * Elemen wajib PRD ada di sini: filter Hilang/Ditemukan, pencarian, daftar
 * berbentuk Card, dan tombol Call-to-Action berwarna Orange.
 *
 * Catatan MVVM: state input (kata kunci & filter) disimpan di layar agar bisa
 * dipulihkan saat rotasi (rememberSaveable), lalu diteruskan ke ViewModel yang
 * melakukan penyaringan data.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onReportClick: (String) -> Unit,
    onCreateReportClick: (ItemType) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenPengumuman: () -> Unit = {},
    /** Sakelar dari layar Akun; false = jangan tampilkan pop-up sama sekali. */
    popupAktif: Boolean = true,
    sudahDilihatPopup: Set<String> = emptySet(),
    onPopupDilihat: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    val unreadNotifications by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val jumlahTemuan by viewModel.jumlahTemuan.collectAsStateWithLifecycle()
    val jumlahHilang by viewModel.jumlahHilang.collectAsStateWithLifecycle()
    val gedungTersedia by viewModel.gedungTersedia.collectAsStateWithLifecycle()
    val kecocokan by viewModel.kecocokanOtomatis.collectAsStateWithLifecycle()

    var query by rememberSaveable { mutableStateOf("") }

    // Purwarupa membuka Beranda pada tab "Barang Ditemukan"; filter tetap bisa
    // diubah ke "Barang Hilang" lewat sakelar di bawah tombol aksi.
    var filter by remember { mutableStateOf(FilterBeranda(type = ItemType.FOUND)) }

    val sedangMencariFoto by viewModel.sedangMencariFoto.collectAsStateWithLifecycle()
    val hasilCariFoto by viewModel.hasilCariFoto.collectAsStateWithLifecycle()
    val galatCariFoto by viewModel.galatCariFoto.collectAsStateWithLifecycle()
    val posTersedia by viewModel.posTersedia.collectAsStateWithLifecycle()
    val kategoriTersedia by viewModel.kategoriTersedia.collectAsStateWithLifecycle()
    val pengumuman by viewModel.pengumuman.collectAsStateWithLifecycle()
    // Pop-up pengumuman: muncul sekali per pengumuman untuk tiap akun, dan bisa
    // dimatikan lewat sakelar di layar Akun.
    var popupId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(pengumuman, popupAktif, sudahDilihatPopup) {
        if (popupAktif && popupId == null) {
            popupId = popupPengumuman(pengumuman, sudahDilihatPopup)?.id
        }
    }
    val isiPopup = pengumuman.firstOrNull { it.id == popupId }

    if (isiPopup != null) {
        AlertDialog(
            onDismissRequest = {
                onPopupDilihat(isiPopup.id)
                popupId = null
            },
            title = { Text(isiPopup.judul) },
            text = { Text(isiPopup.pesan) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onPopupDilihat(isiPopup.id)
                        popupId = null
                    }
                ) { Text("Mengerti") }
            }
        )
    }
    var tampilkanHasilFoto by rememberSaveable { mutableStateOf(false) }

    // Pengambil foto dari galeri untuk fitur cari-dengan-foto. Pemilih foto
    // sistem (PickVisualMedia) tidak butuh izin penyimpanan sama sekali.
    val pilihFoto = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            tampilkanHasilFoto = true
            viewModel.cariDenganFoto(uri.toString())
        }
    }

    LaunchedEffect(query) { viewModel.onSearchQueryChange(query) }
    LaunchedEffect(filter) { viewModel.terapkanFilter(filter) }

    val isFiltering = query.isNotBlank() || !filter.kosong

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BerandaHeader(
                namaPengguna = user.fullName,
                keteranganPengguna = user.keteranganIdentitas(),
                unreadNotifications = unreadNotifications,
                onOpenNotifications = onOpenNotifications
            )
        }
    ) { innerPadding ->
        // Pull-to-refresh: tarik ke bawah untuk memuat ulang Beranda.
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.refresh() },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 104.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Urutan mengikuti purwarupa: auto-match, dua CTA, tab, filter,
                // lalu umpan kartu laporan satu kolom.
                item(key = "auto_match") {
                    AutoMatchBanner(
                        kecocokan = kecocokan,
                        onLihat = onReportClick
                    )
                }

                item(key = "hero") {
                    HeroActions(
                        onLaporHilang = { onCreateReportClick(ItemType.LOST) },
                        onLaporTemuan = { onCreateReportClick(ItemType.FOUND) }
                    )
                }

                // Pengumuman admin: hanya muncul bila ada yang sudah tayang dan
                // cocok dengan peran/fakultas pengguna.
                pengumuman.firstOrNull()?.let { terbaru ->
                    item(key = "pengumuman") {
                        AnnouncementBanner(
                            pengumuman = terbaru,
                            jumlahLain = pengumuman.size,
                            onLihatSemua = onOpenPengumuman
                        )
                    }
                }

                item(key = "tabs") {
                    TipeTabs(
                        aktif = filter.type,
                        jumlahTemuan = jumlahTemuan,
                        jumlahHilang = jumlahHilang,
                        onPilih = { jenis -> filter = filter.copy(type = jenis) }
                    )
                }

                item(key = "filter") {
                    FilterRingkas(
                        query = query,
                        onQueryChange = { query = it },
                        filter = filter,
                        onFilterChange = { filter = it },
                        gedungTersedia = gedungTersedia,
                        posTersedia = posTersedia,
                        kategoriTersedia = kategoriTersedia,
                        onCariFotoClick = {
                            pilihFoto.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        // Reset mengembalikan filter lanjutan, tetapi tab jenis
                        // yang sedang dipilih tetap dipertahankan.
                        onResetFilter = { filter = FilterBeranda(type = filter.type) }
                    )
                }

                when (val state = uiState) {
                    UiState.Loading -> item(key = "loading") {
                        LoadingSkeletonList()
                    }

                    UiState.Empty -> item(key = "empty") {
                        EmptyState(
                            title = stringResource(
                                if (isFiltering) R.string.empty_search_title
                                else R.string.empty_reports_title
                            ),
                            description = stringResource(
                                if (isFiltering) R.string.empty_search_desc
                                else R.string.empty_reports_desc
                            ),
                            icon = if (isFiltering) Icons.Default.Search else Icons.Default.Info,
                            actionLabel = if (isFiltering) null else stringResource(
                                R.string.action_report_lost
                            ),
                            onAction = if (isFiltering) null else {
                                { onCreateReportClick(ItemType.LOST) }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                        )
                    }

                    is UiState.Error -> item(key = "error") {
                        EmptyState(
                            title = stringResource(R.string.error_generic_title),
                            description = stringResource(R.string.error_generic_desc),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                        )
                    }

                    // Stagger: kartu muncul berurutan (delay bertingkat) agar
                    // daftar terasa hidup saat pertama kali dibuka.
                    is UiState.Success -> itemsIndexed(
                        items = state.data,
                        key = { _, report -> report.id }
                    ) { index, report ->
                        var visible by remember { mutableStateOf(false) }
                        val delayMillis = (index % 6) * 45
                        LaunchedEffect(Unit) { visible = true }

                        AnimatedVisibility(
                            visible = visible,
                            enter = fadeIn(tween(260, delayMillis = delayMillis)) +
                                slideInVertically(
                                    tween(260, delayMillis = delayMillis)
                                ) { it / 5 }
                        ) {
                            BerandaReportCard(
                                report = report,
                                currentUserId = user.id,
                                onClick = { onReportClick(report.id) }
                            )
                        }
                    }
                }
            }
        }

        if (tampilkanHasilFoto) {
            CariFotoSheet(
                sedangMencari = sedangMencariFoto,
                hasil = hasilCariFoto,
                galat = galatCariFoto,
                onReportClick = { id ->
                    tampilkanHasilFoto = false
                    viewModel.bersihkanHasilCariFoto()
                    onReportClick(id)
                },
                onDismiss = {
                    tampilkanHasilFoto = false
                    viewModel.bersihkanHasilCariFoto()
                }
            )
        }
    }
}

/**
 * Lembar hasil "cari barang dengan foto".
 *
 * Menampilkan laporan temuan berfoto yang paling mirip beserta persentase
 * kemiripan dari server. Selama model masih menghitung, pengguna melihat
 * indikator proses; bila tidak ada yang cocok, pesan kosong menjelaskan apa
 * yang bisa dicoba berikutnya (bukan galat merah, karena ini keadaan normal).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CariFotoSheet(
    sedangMencari: Boolean,
    hasil: List<HasilCariFoto>,
    galat: Boolean,
    onReportClick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = stringResource(R.string.lens_sheet_title),
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.lens_sheet_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(18.dp))

            when {
                sedangMencari -> Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                    Text(
                        text = stringResource(R.string.lens_loading),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                // Bukan EmptyState ber-tinggi tetap: di sheet sempit teksnya
                // terpotong. Column biasa membiarkan teks membungkus penuh dan
                // sheet menyesuaikan tinggi isinya.
                galat || hasil.isEmpty() -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StateIcon(
                        icon = Icons.Default.Info,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(
                            if (galat) R.string.lens_error_title else R.string.lens_empty_title
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = stringResource(
                            if (galat) R.string.lens_error_desc else R.string.lens_empty_desc
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(hasil, key = { it.id }) { item ->
                        HasilFotoCard(
                            hasil = item,
                            onClick = { onReportClick(item.id) }
                        )
                    }
                }
            }
        }
    }
}

/** Satu kartu hasil pencarian foto: gambar, judul, kemiripan, dan lokasi pos. */
@Composable
private fun HasilFotoCard(
    hasil: HasilCariFoto,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncImage(
                model = hasil.photoUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = hasil.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.lens_similar, hasil.skor),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                hasil.posName?.takeIf { it.isNotBlank() }?.let { pos ->
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = pos,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Bar filter ringkas ala purwarupa: dropdown gedung, kotak pencarian (termasuk
 * cari-dengan-foto), chip kategori yang bisa digeser mendatar, lalu ringkasan
 * filter lanjutan yang masih aktif.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterRingkas(
    query: String,
    onQueryChange: (String) -> Unit,
    filter: FilterBeranda,
    onFilterChange: (FilterBeranda) -> Unit,
    gedungTersedia: List<String>,
    posTersedia: List<String>,
    kategoriTersedia: List<KategoriBarang>,
    onCariFotoClick: () -> Unit,
    onResetFilter: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GedungDropdown(
                gedung = filter.gedung,
                pilihan = gedungTersedia,
                onPilih = { gedung -> onFilterChange(filter.copy(gedung = gedung)) },
                modifier = Modifier.weight(1f)
            )

            FilterBox(
                filter = filter,
                posTersedia = posTersedia,
                kategoriTersedia = kategoriTersedia,
                onFilterChange = onFilterChange
            )
        }

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            placeholder = { Text(stringResource(R.string.home_search_hint)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            // Ikon di kanan kotak pencarian: buka galeri lalu bandingkan fotonya
            // dengan laporan temuan berfoto (fitur "Lens").
            trailingIcon = {
                IconButton(onClick = onCariFotoClick) {
                    Icon(
                        painter = painterResource(R.drawable.ic_cari_foto),
                        contentDescription = stringResource(R.string.home_search_photo)
                    )
                }
            }
        )

        // Chip kategori digeser mendatar agar tidak memakan tinggi layar.
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(end = 4.dp)
        ) {
            item(key = "kategori_semua") {
                KategoriChip(
                    label = stringResource(R.string.filter_semua),
                    terpilih = filter.kategori.isEmpty(),
                    onClick = { onFilterChange(filter.copy(kategori = emptySet())) }
                )
            }
            items(kategoriTersedia, key = { it.id }) { kategori ->
                val terpilih = filter.kategori == setOf(kategori.id)
                KategoriChip(
                    label = kategori.nama,
                    terpilih = terpilih,
                    onClick = {
                        onFilterChange(
                            filter.copy(
                                kategori = if (terpilih) emptySet() else setOf(kategori.id)
                            )
                        )
                    }
                )
            }
        }

        // Ringkasan filter aktif: bisa dilepas satu per satu tanpa membuka sheet.
        // Tab jenis tidak dihitung di sini karena sudah terlihat pada sakelar tab.
        val adaFilterLanjutan = filter.kategori.isNotEmpty() ||
            filter.status != null ||
            filter.pos != null ||
            filter.gedung != null ||
            filter.waktu != RentangWaktu.SEMUA ||
            filter.urutan != Urutan.TERBARU
        if (adaFilterLanjutan) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                filter.status?.let { status ->
                    InputChip(
                        selected = true,
                        onClick = { onFilterChange(filter.copy(status = null)) },
                        label = { Text(statusLabel(status)) },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = chipHijau()
                    )
                }
                filter.pos?.let { pos ->
                    InputChip(
                        selected = true,
                        onClick = { onFilterChange(filter.copy(pos = null)) },
                        label = { Text(pos) },
                        trailingIcon = {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = chipOranye()
                    )
                }
                if (filter.waktu != RentangWaktu.SEMUA) {
                    InputChip(
                        selected = true,
                        onClick = { onFilterChange(filter.copy(waktu = RentangWaktu.SEMUA)) },
                        label = { Text(waktuLabel(filter.waktu)) },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = chipHijau()
                    )
                }
                if (filter.urutan != Urutan.TERBARU) {
                    InputChip(
                        selected = true,
                        onClick = { onFilterChange(filter.copy(urutan = Urutan.TERBARU)) },
                        label = { Text(urutanLabel(filter.urutan)) },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = chipHijau()
                    )
                }
                Text(
                    text = stringResource(R.string.filter_reset_semua),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable(onClick = onResetFilter)
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                )
            }
        }
    }
}

/**
 * Dropdown gedung/area. Pilihannya berasal dari lokasi laporan yang ada
 * ([org.umn.application_ketemu.ui.feature.home.HomeViewModel.gedungTersedia]),
 * jadi tidak pernah menawarkan gedung kosong.
 */
@Composable
private fun GedungDropdown(
    gedung: String?,
    pilihan: List<String>,
    onPilih: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var terbuka by remember { mutableStateOf(false) }
    val shape = MaterialTheme.shapes.small

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, BrandTeal.copy(alpha = 0.25f), shape)
                // Selalu bisa ditekan: saat belum ada laporan, daftar gedung
                // kosong dan menu hanya menampilkan keterangan — bukan tombol mati
                // yang membuat pengguna mengira aplikasi rusak.
                .clickable { terbuka = true }
                .padding(horizontal = 10.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Place,
                contentDescription = null,
                tint = BrandOrange,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = gedung ?: stringResource(R.string.home_filter_building_all),
                style = MaterialTheme.typography.labelSmall,
                color = if (gedung == null) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }

        DropdownMenu(
            expanded = terbuka,
            onDismissRequest = { terbuka = false }
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.home_filter_building_all)) },
                onClick = {
                    onPilih(null)
                    terbuka = false
                }
            )
            if (pilihan.isEmpty()) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Belum ada lokasi laporan",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    onClick = { terbuka = false }
                )
            }
            pilihan.forEach { nama ->
                DropdownMenuItem(
                    text = { Text(nama) },
                    onClick = {
                        onPilih(nama)
                        terbuka = false
                    }
                )
            }
        }
    }
}

/** Chip kategori pada baris mendatar; terpilih = teal penuh. */
@Composable
private fun KategoriChip(
    label: String,
    terpilih: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = if (terpilih) BrandTeal else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (terpilih) BrandTeal else BrandTeal.copy(alpha = 0.25f)
        )
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (terpilih) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}


/** Kotak filter di samping kotak pencarian, dengan badge jumlah filter aktif. */
@Composable
private fun FilterBox(
    filter: FilterBeranda,
    posTersedia: List<String>,
    kategoriTersedia: List<KategoriBarang>,
    onFilterChange: (FilterBeranda) -> Unit
) {
    val aktif = filter.aktif
    // Status buka/tutup lembar disimpan lokal supaya tidak ikut tersimpan
    // sebagai bagian isi filter.
    var tampilkanLembar by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.size(56.dp),
        shape = MaterialTheme.shapes.small,
        color = if (aktif > 0) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (aktif > 0) MaterialTheme.colorScheme.onPrimaryContainer
        else MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        // Surface di atas tidak dipakai sebagai pemicu: sentuhan ditangani Box
        // di dalamnya supaya badge dan ikon tidak memecah area klik.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable { tampilkanLembar = true },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_filter),
                contentDescription = stringResource(R.string.home_filter_title),
                modifier = Modifier.size(22.dp)
            )
            if (aktif > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = aktif.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiary
                    )
                }
            }
        }
    }

    if (tampilkanLembar) {
        FilterSheet(
            filter = filter,
            posTersedia = posTersedia,
            kategoriTersedia = kategoriTersedia,
            onFilterChange = onFilterChange,
            onDismiss = { tampilkanLembar = false }
        )
    }
}

/** Lembar filter lengkap: jenis, status, kategori, waktu, dan urutan. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(
    filter: FilterBeranda,
    posTersedia: List<String>,
    kategoriTersedia: List<KategoriBarang>,
    onFilterChange: (FilterBeranda) -> Unit,
    onDismiss: () -> Unit
) {
    // Draf lokal: perubahan baru berlaku setelah tombol Terapkan ditekan,
    // sehingga daftar di belakang tidak "berkedip" setiap chip disentuh.
    var draf by remember { mutableStateOf(filter) }
    val jumlahHasil = 0

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.home_filter_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(R.string.filter_reset_semua),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier
                        .clickable { draf = FilterBeranda() }
                        .padding(4.dp)
                )
            }

            FilterGroup(title = stringResource(R.string.filter_group_jenis)) {
                FilterChip(
                    selected = draf.type == null,
                    onClick = { draf = draf.copy(type = null) },
                    label = { Text(stringResource(R.string.filter_semua)) }
                )
                FilterChip(
                    selected = draf.type == ItemType.LOST,
                    onClick = { draf = draf.copy(type = ItemType.LOST) },
                    label = { Text(stringResource(R.string.filter_jenis_hilang)) },
                    colors = chipOranye()
                )
                FilterChip(
                    selected = draf.type == ItemType.FOUND,
                    onClick = { draf = draf.copy(type = ItemType.FOUND) },
                    label = { Text(stringResource(R.string.filter_jenis_temuan)) },
                    colors = chipHijau()
                )
            }

            FilterGroup(title = stringResource(R.string.filter_group_status)) {
                FilterChip(
                    selected = draf.status == null,
                    onClick = { draf = draf.copy(status = null) },
                    label = { Text(stringResource(R.string.filter_semua)) }
                )
                ReportStatus.entries.forEach { status ->
                    FilterChip(
                        selected = draf.status == status,
                        onClick = { draf = draf.copy(status = status) },
                        label = { Text(statusLabel(status)) },
                        colors = if (status == ReportStatus.SIAP_DIAMBIL) chipOranye() else chipHijau()
                    )
                }
            }

            FilterGroup(title = stringResource(R.string.filter_group_kategori)) {
                // Pilihan Semua selalu ada: melepas semua kategori berarti kembali ke Semua.
                FilterChip(
                    selected = draf.kategori.isEmpty(),
                    onClick = { draf = draf.copy(kategori = emptySet()) },
                    label = { Text(stringResource(R.string.filter_semua)) }
                )
                kategoriTersedia.forEach { kategori ->
                    FilterChip(
                        selected = kategori.id in draf.kategori,
                        onClick = {
                            draf = draf.copy(
                                kategori = if (kategori.id in draf.kategori) {
                                    draf.kategori - kategori.id
                                } else {
                                    draf.kategori + kategori.id
                                }
                            )
                        },
                        label = { Text(kategori.nama) },
                        colors = chipHijau()
                    )
                }
            }

            if (posTersedia.isNotEmpty()) {
                FilterGroup(title = stringResource(R.string.filter_group_pos)) {
                    FilterChip(
                        selected = draf.pos == null,
                        onClick = { draf = draf.copy(pos = null) },
                        label = { Text(stringResource(R.string.filter_semua)) }
                    )
                    posTersedia.forEach { pos ->
                        FilterChip(
                            selected = draf.pos == pos,
                            onClick = {
                                draf = draf.copy(pos = if (draf.pos == pos) null else pos)
                            },
                            label = { Text(pos) },
                            colors = chipOranye()
                        )
                    }
                }
            }

            FilterGroup(title = stringResource(R.string.filter_group_waktu)) {
                RentangWaktu.entries.forEach { rentang ->
                    FilterChip(
                        selected = draf.waktu == rentang,
                        onClick = { draf = draf.copy(waktu = rentang) },
                        label = { Text(waktuLabel(rentang)) },
                        colors = chipHijau()
                    )
                }
            }

            FilterGroup(title = stringResource(R.string.filter_group_urutan)) {
                Urutan.entries.forEach { urutan ->
                    FilterChip(
                        selected = draf.urutan == urutan,
                        onClick = { draf = draf.copy(urutan = urutan) },
                        label = { Text(urutanLabel(urutan)) },
                        colors = chipHijau()
                    )
                }
            }

            Button(
                onClick = {
                    onFilterChange(draf)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(
                    text = if (jumlahHasil > 0) {
                        stringResource(R.string.filter_terapkan_hasil, jumlahHasil)
                    } else {
                        stringResource(R.string.filter_terapkan)
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun chipHijau() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun chipOranye() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
)

@Composable
private fun statusLabel(status: ReportStatus): String = when (status) {
    ReportStatus.DILAPORKAN -> stringResource(R.string.filter_status_dilaporkan)
    ReportStatus.DISERAHKAN_KE_POS -> stringResource(R.string.filter_status_di_pos)
    ReportStatus.SIAP_DIAMBIL -> stringResource(R.string.filter_status_siap_diambil)
    ReportStatus.SELESAI_DIKLAIM -> stringResource(R.string.filter_status_selesai)
}

@Composable
private fun waktuLabel(waktu: RentangWaktu): String = when (waktu) {
    RentangWaktu.SEMUA -> stringResource(R.string.filter_waktu_semua)
    RentangWaktu.HARI_INI -> stringResource(R.string.filter_waktu_24jam)
    RentangWaktu.TUJUH_HARI -> stringResource(R.string.filter_waktu_7hari)
    RentangWaktu.TIGA_PULUH_HARI -> stringResource(R.string.filter_waktu_30hari)
}

@Composable
private fun urutanLabel(urutan: Urutan): String = when (urutan) {
    Urutan.TERBARU -> stringResource(R.string.filter_urutan_terbaru)
    Urutan.TERLAMA -> stringResource(R.string.filter_urutan_terlama)
    Urutan.ABJAD -> stringResource(R.string.filter_urutan_abjad)
}
/** Kelompok pilihan pada lembar filter: judul + chip yang otomatis membungkus. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterGroup(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            content()
        }
    }
}

/**
 * Kartu sapaan — kotak paling atas pada Beranda.
 *
 * Berisi identitas pengguna, tanggal hari ini, dan tiga angka ringkas. Latar
 * solid + ornamen lingkaran lembut + elevasi memberi kesan kedalaman (depth)
 * tanpa efek 3D yang berlebihan dan tetap aman untuk mode terang/gelap.
 */
@Composable
private fun HomeGreetingCard(
    userName: String,
    stats: HomeStats,
    modifier: Modifier = Modifier
) {
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    // Ornamen lingkaran lembut -> kesan kedalaman.
                    drawCircle(
                        color = onPrimary.copy(alpha = 0.10f),
                        radius = size.minDimension * 0.55f,
                        center = Offset(size.width * 1.02f, size.height * 0.05f)
                    )
                    drawCircle(
                        color = onPrimary.copy(alpha = 0.06f),
                        radius = size.minDimension * 0.38f,
                        center = Offset(size.width * 0.62f, size.height * 1.05f)
                    )
                }
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                InitialsAvatar(
                    name = userName,
                    size = 54.dp,
                    containerColor = onPrimary.copy(alpha = 0.22f),
                    contentColor = onPrimary
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(
                            R.string.home_greeting,
                            userName.substringBefore(' ')
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = onPrimary
                    )
                    Text(
                        text = todayLabel(),
                        style = MaterialTheme.typography.bodySmall,
                        color = onPrimary.copy(alpha = 0.85f)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                StatItem(
                    value = stats.total,
                    label = stringResource(R.string.home_stat_total),
                    modifier = Modifier.weight(1f)
                )
                StatItem(
                    value = stats.readyForPickup,
                    label = stringResource(R.string.home_stat_ready),
                    modifier = Modifier.weight(1f)
                )
                StatItem(
                    value = stats.pendingSync,
                    label = stringResource(R.string.home_stat_pending),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/** Satu angka ringkas pada kartu sapaan. */
@Composable
private fun StatItem(value: Int, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
            textAlign = TextAlign.Center
        )
    }
}

/** "Sabtu, 14 Oktober 2026" mengikuti tanggal perangkat. */
private fun todayLabel(): String =
    LocalDate.now().format(
        DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.forLanguageTag("id-ID"))
    )

/**
 * Kartu pengumuman di Beranda.
 *
 * Isinya berasal dari tabel `announcements` (bukan teks tetap seperti versi
 * purwarupa) dan hanya yang sudah tayang + cocok sasaran. Ketuk kartu membuka
 * daftar seluruh pengumuman agar pesan panjang tetap terbaca.
 */
@Composable
private fun AnnouncementBanner(
    pengumuman: Pengumuman,
    jumlahLain: Int,
    onLihatSemua: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onLihatSemua),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.home_announcement_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    text = pengumuman.judul,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    text = pengumuman.pesan,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (jumlahLain > 1) {
                    Text(
                        text = "Lihat semua pengumuman ($jumlahLain) →",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }
    }
}
