package org.umn.application_ketemu.ui.feature.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.umn.application_ketemu.R
import org.umn.application_ketemu.core.notification.SystemNotificationAccess
import org.umn.application_ketemu.domain.model.UserProfile
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.ui.components.InitialsAvatar
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface

/**
 * Layar Profil.
 *
 * Selain menampilkan identitas civitas (email kampus + NIM/NIDN), di sini
 * disediakan sakelar peran untuk KEPERLUAN DEMO, guna membuktikan Acceptance
 * Criteria #1 PRD:
 * "User tidak bisa mengakses halaman Staff/Admin, dan sebaliknya."
 *
 * Sakelar ini akan dihapus pada M2 dan digantikan oleh sesi Supabase Auth.
 *
 * Halaman ini juga memuat [SystemNotificationsSetting], pengaturan perangkat
 * yang benar-benar dipakai aplikasi (bukan simulasi): pengguna bisa mematikan
 * kartu notifikasi di panel sistem tanpa kehilangan kotak masuk in-app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    user: UserProfile,
    viewModel: ProfileViewModel,
    temaGelap: Boolean,
    onTemaGelapChange: (Boolean) -> Unit,
    systemNotificationsEnabled: Boolean,
    onSystemNotificationsEnabledChange: (Boolean) -> Unit,
    chatNotificationsEnabled: Boolean,
    onChatNotificationsEnabledChange: (Boolean) -> Unit,
    pengumumanPopupAktif: Boolean,
    onPengumumanPopupChange: (Boolean) -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_profile)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InitialsAvatar(
                            name = user.fullName,
                            size = 84.dp,
                            textStyle = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = user.fullName,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = user.email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    Text(
                        text = "NIM/NIDN: ${user.nimNidn}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Peran aktif:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = user.role.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = if (user.isVerified) "Status: Terverifikasi kampus"
                        else "Status: Belum diverifikasi",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Pintu masuk panel moderasi ditaruh langsung di bawah kartu akun:
            // sebelumnya letaknya di bawah "Simulasi peran", sehingga di layar HP
            // tombolnya berada di luar layar dan pengguna ADMIN mengira fitur
            // admin tidak ada. Lapis kedua tetap di ViewModel (menolak aksi bila
            // peran berubah saat layar sudah terbuka).
            if (user.role.canModerate) {
                Button(
                    onClick = onOpenAdmin,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(
                            if (user.role == UserRole.SATPAM) R.string.admin_open_satpam
                            else R.string.admin_open
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Text(
                    text = stringResource(R.string.admin_open_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = stringResource(R.string.profile_settings_title),
                style = MaterialTheme.typography.labelLarge
            )

            TemaGelapSetting(gelap = temaGelap, onUbah = onTemaGelapChange)

            KeamananAkunSection(user = user, viewModel = viewModel)

            SystemNotificationsSetting(
                enabled = systemNotificationsEnabled,
                onEnabledChange = onSystemNotificationsEnabledChange
            )

            // Sakelar khusus chat: terpisah dari sakelar notifikasi luar
            // aplikasi, sehingga pengguna bisa mematikan notifikasi chat saja.
            ChatNotificationsSetting(
                enabled = chatNotificationsEnabled,
                onEnabledChange = onChatNotificationsEnabledChange
            )

            // Sakelar terpisah dari notifikasi sistem: pop-up pengumuman hanya
            // muncul sekali per pengumuman saat aplikasi dibuka.
            PengumumanPopupSetting(
                enabled = pengumumanPopupAktif,
                onEnabledChange = onPengumumanPopupChange
            )

            HorizontalDivider()

            // "Simulasi peran" sengaja dihapus: peran hanya boleh berasal dari
            // database (profiles.role), bukan dipilih manual di layar Akun.
            // Untuk demo pengujian, gunakan akun uji yang sudah tersedia.

            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.profile_logout),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

/**
 * Sakelar "Notifikasi luar aplikasi" beserta penjelasan statusnya.
 *
 * Tiga keadaan yang dibedakan:
 *  - Izin POST_NOTIFICATIONS belum diberikan (Android 13+): menyalakan sakelar
 *    langsung memunculkan dialog izin, dan hasilnya menentukan posisi sakelar.
 *  - Izin ada tetapi notifikasi aplikasi diblokir dari Pengaturan Android
 *    (kanal "Kabar Ketemu" dimatikan): sakelar tetap menyala, ditambah petunjuk
 *    dan tombol menuju Pengaturan karena aplikasi tidak bisa membukanya sendiri.
 *  - Semua beres: kartu Ketemu muncul di panel notifikasi.
 *
 * Kotak masuk in-app tidak pernah terpengaruh — kabar tetap tersimpan di
 * lonceng Beranda meskipun notifikasi luar dimatikan.
 */
@Composable
private fun SystemNotificationsSetting(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit
) {
    val context = LocalContext.current

    // Status sistem dibaca ulang saat layar kembali aktif: pengguna bisa
    // mengubah izin/kanal dari Pengaturan Android lalu kembali ke aplikasi.
    var systemAllows by remember {
        mutableStateOf(SystemNotificationAccess.canPost(context))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        systemAllows = SystemNotificationAccess.canPost(context)
        // Ditolak berarti kartu memang tidak akan tampil; sakelar dikembalikan
        // ke posisi mati supaya tidak menjanjikan sesuatu yang mustahil.
        onEnabledChange(granted)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        systemAllows = SystemNotificationAccess.canPost(context)
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    // Satu target sentuh untuk seluruh baris; TalkBack membacanya
                    // sebagai sakelar karena `role = Role.Switch`.
                    .toggleable(
                        value = enabled,
                        role = Role.Switch,
                        onValueChange = { wanted ->
                            when {
                                !wanted -> onEnabledChange(false)
                                SystemNotificationAccess.hasPermission(context) -> {
                                    onEnabledChange(true)
                                    systemAllows = SystemNotificationAccess.canPost(context)
                                }
                                else -> permissionLauncher.launch(
                                    SystemNotificationAccess.PERMISSION_POST_NOTIFICATIONS
                                )
                            }
                        }
                    )
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.profile_settings_notifications),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = stringResource(R.string.profile_settings_notifications_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                // onCheckedChange = null: penanganan ketukan ada di baris (toggleable).
                Switch(checked = enabled, onCheckedChange = null)
            }
        }

        if (enabled && !systemAllows) {
            Text(
                text = stringResource(R.string.profile_settings_notifications_blocked),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            TextButton(onClick = { SystemNotificationAccess.openSettings(context) }) {
                Text(
                    text = stringResource(R.string.profile_settings_notifications_open),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        } else {
            Text(
                text = stringResource(R.string.profile_settings_notifications_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Sakelar tema gelap.
 *
 * Ikon dipilih sesuai keadaan: matahari saat terang, bulan saat gelap, supaya
 * pengguna tahu apa yang akan terjadi sebelum menekan.
 */
@Composable
private fun TemaGelapSetting(gelap: Boolean, onUbah: (Boolean) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(
                        if (gelap) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.tertiaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (gelap) "🌙" else "☀️",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Mode gelap",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (gelap) "Tampilan gelap aktif" else "Tampilan terang aktif",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = gelap, onCheckedChange = onUbah)
        }
    }
}

/** Sakelar khusus notifikasi pesan/chat (terpisah dari notifikasi luar aplikasi). */
@Composable
private fun ChatNotificationsSetting(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = enabled,
                    role = Role.Switch,
                    onValueChange = onEnabledChange
                )
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.profile_settings_chat_notifications),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = stringResource(R.string.profile_settings_chat_notifications_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = enabled, onCheckedChange = null)
        }
    }
}

/** Sakelar pop-up pengumuman saat aplikasi dibuka (tanpa izin sistem). */
@Composable
private fun PengumumanPopupSetting(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = enabled,
                    role = Role.Switch,
                    onValueChange = onEnabledChange
                )
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.profile_settings_announcement_popup),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = stringResource(R.string.profile_settings_announcement_popup_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = enabled, onCheckedChange = null)
        }
    }
}

/** Jenis dialog keamanan akun yang sedang terbuka. */
private enum class DialogAkun { NAMA, NOMOR_HP, KATA_SANDI }

/**
 * Kartu "Keamanan akun": ubah nomor HP dan kata sandi tanpa keluar aplikasi.
 *
 * Keduanya adalah data milik sendiri; server tetap memeriksa lewat RLS
 * (profiles) dan Supabase Auth (kata sandi), jadi perubahan tidak bisa
 * diarahkan ke akun lain meski permintaannya dimodifikasi.
 */
@Composable
private fun KeamananAkunSection(
    user: UserProfile,
    viewModel: ProfileViewModel
) {
    var dialog by remember { mutableStateOf<DialogAkun?>(null) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column {
            Text(
                text = "Keamanan akun",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp)
            )
            BarisPengaturan(
                judul = "Nama",
                nilai = user.fullName,
                aksi = "Ubah"
            ) { dialog = DialogAkun.NAMA }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            BarisPengaturan(
                judul = "Nomor HP",
                nilai = user.phone.ifBlank { "Belum diisi (memakai chat in-app)" },
                aksi = "Ubah"
            ) { dialog = DialogAkun.NOMOR_HP }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            BarisPengaturan(
                judul = "Kata sandi",
                nilai = "••••••••",
                aksi = "Ubah"
            ) { dialog = DialogAkun.KATA_SANDI }
        }
    }

    when (dialog) {
        DialogAkun.NAMA -> DialogUbahNama(
            namaAwal = user.fullName,
            state = state,
            onSimpan = viewModel::simpanNama,
            onTutup = {
                dialog = null
                viewModel.bersihkanPesan()
            }
        )
        DialogAkun.NOMOR_HP -> DialogUbahNomorHp(
            nomorAwal = user.phone,
            state = state,
            onSimpan = viewModel::simpanNomorHp,
            onTutup = {
                dialog = null
                viewModel.bersihkanPesan()
            }
        )
        DialogAkun.KATA_SANDI -> DialogUbahSandi(
            state = state,
            onSimpan = viewModel::ubahKataSandi,
            onTutup = {
                dialog = null
                viewModel.bersihkanPesan()
            }
        )
        null -> Unit
    }
}

@Composable
private fun BarisPengaturan(
    judul: String,
    nilai: String,
    aksi: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = judul, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = nilai,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = onClick) { Text(aksi) }
    }
}

@Composable
private fun DialogUbahNama(
    namaAwal: String,
    state: ProfilUiState,
    onSimpan: (String) -> Unit,
    onTutup: () -> Unit
) {
    var nama by remember { mutableStateOf(namaAwal) }
    AlertDialog(
        modifier = Modifier.imePadding(),
        properties = DialogProperties(decorFitsSystemWindows = false),
        onDismissRequest = { if (!state.sibuk) onTutup() },
        title = { Text("Ubah nama") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Nama ini tampil di profil, laporan, dan chat. Bisa diubah kapan saja tanpa membuat akun baru.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it },
                    label = { Text("Nama tampilan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                PesanDialog(state)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSimpan(nama) },
                enabled = !state.sibuk && nama.trim().length >= 2
            ) { Text(if (state.sibuk) "Menyimpan…" else "Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onTutup, enabled = !state.sibuk) { Text("Tutup") }
        }
    )
}

@Composable
private fun DialogUbahNomorHp(
    nomorAwal: String,
    state: ProfilUiState,
    onSimpan: (String) -> Unit,
    onTutup: () -> Unit
) {
    var nomor by remember { mutableStateOf(nomorAwal) }
    AlertDialog(
        modifier = Modifier.imePadding(),
        properties = DialogProperties(decorFitsSystemWindows = false),
        onDismissRequest = { if (!state.sibuk) onTutup() },
        title = { Text("Ubah nomor HP") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Nomor ini dipakai petugas untuk menghubungi Anda. Kosongkan bila ingin memakai chat in-app saja.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = nomor,
                    onValueChange = { nomor = it },
                    label = { Text("Nomor HP") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                PesanDialog(state)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSimpan(nomor) },
                enabled = !state.sibuk
            ) { Text(if (state.sibuk) "Menyimpan…" else "Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onTutup, enabled = !state.sibuk) { Text("Tutup") }
        }
    )
}

@Composable
private fun DialogUbahSandi(
    state: ProfilUiState,
    onSimpan: (String, String, String) -> Unit,
    onTutup: () -> Unit
) {
    var lama by remember { mutableStateOf("") }
    var baru by remember { mutableStateOf("") }
    var ulangi by remember { mutableStateOf("") }
    AlertDialog(
        modifier = Modifier.imePadding(),
        properties = DialogProperties(decorFitsSystemWindows = false),
        onDismissRequest = { if (!state.sibuk) onTutup() },
        title = { Text("Ubah kata sandi") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = lama,
                    onValueChange = { lama = it },
                    label = { Text("Kata sandi lama") },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = baru,
                    onValueChange = { baru = it },
                    label = { Text("Kata sandi baru (min. 8)") },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ulangi,
                    onValueChange = { ulangi = it },
                    label = { Text("Ulangi kata sandi baru") },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                PesanDialog(state)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSimpan(lama, baru, ulangi) },
                enabled = !state.sibuk
            ) { Text(if (state.sibuk) "Menyimpan…" else "Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onTutup, enabled = !state.sibuk) { Text("Tutup") }
        }
    )
}

@Composable
private fun PesanDialog(state: ProfilUiState) {
    val pesan = state.galat ?: state.pesan
    if (pesan != null) {
        Text(
            text = pesan,
            style = MaterialTheme.typography.bodySmall,
            color = if (state.galat != null) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.primary
        )
    }
}
