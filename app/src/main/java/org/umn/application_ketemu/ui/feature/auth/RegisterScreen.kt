package org.umn.application_ketemu.ui.feature.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.umn.application_ketemu.domain.model.PilihanProfil
import org.umn.application_ketemu.domain.model.UserRole

/**
 * Halaman Pendaftaran Akun.
 *
 * Alur mengikuti purwarupa KETEMU: kepala gradasi teal dengan tab Daftar/Masuk,
 * formulir berkartu, pemilih peran (mahasiswa/dosen/staf), indikator kekuatan
 * kata sandi, dan persetujuan Syarat & Ketentuan. Layar OTP tidak dipakai
 * karena verifikasi email di project ini dimatikan.
 */
@Composable
fun RegisterScreen(
    viewModel: RegisterViewModel,
    onBack: () -> Unit,
    onBukaSyarat: () -> Unit = {},
    onMasukClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val sukses = uiState.sukses
    if (sukses != null) {
        LayarBerhasilMasuk(
            user = sukses,
            onLanjut = viewModel::selesaikan,
            onGantiAkun = onMasukClick,
            modifier = modifier
        )
        return
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AuthHeader(
                tab = TabAuth.DAFTAR,
                subjudul = "Khusus lingkungan kampus terverifikasi (.ac.id)",
                onTabChange = { if (it == TabAuth.MASUK) onMasukClick() },
                aksi = {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.16f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            androidx.compose.ui.graphics.Color.White.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.clickable { viewModel.isiContoh() }
                    ) {
                        Text(
                            text = "Isi Data Contoh",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            )

            Column(
                modifier = Modifier.padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                if (uiState.isAwaitingEmailConfirmation) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "Cek email kampusmu",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Pendaftaran berhasil. Buka tautan konfirmasi di email, lalu masuk kembali.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                        Text("Kembali ke halaman masuk")
                    }
                    return@Column
                }

                Text(
                    text = "Buat Akun Sivitas",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Gunakan email resmi kampus (.ac.id)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                PeranPilihan(
                    terpilih = uiState.role,
                    onPilih = viewModel::onRoleChange
                )

                OutlinedTextField(
                    value = uiState.fullName,
                    onValueChange = viewModel::onFullNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text("Nama Lengkap") },
                    placeholder = { Text("Raka Pratama") },
                    isError = uiState.error == RegisterError.NAME_EMPTY
                )

                if (uiState.butuhFakultas) {
                    DropdownPilihan(
                        label = PilihanProfil.labelUnit(uiState.role),
                        nilai = uiState.fakultas,
                        pilihan = PilihanProfil.opsiUnit(uiState.role),
                        onPilih = viewModel::onFakultasChange,
                        salah = uiState.error == RegisterError.FAKULTAS_EMPTY
                    )
                }
                if (uiState.butuhPekerjaan || uiState.butuhKode) {
                    DropdownPilihan(
                        label = PilihanProfil.labelUnit(uiState.role),
                        nilai = uiState.pekerjaan,
                        pilihan = PilihanProfil.opsiUnit(uiState.role),
                        onPilih = viewModel::onPekerjaanChange,
                        salah = uiState.error == RegisterError.PEKERJAAN_EMPTY
                    )
                }

                if (!uiState.butuhKode) OutlinedTextField(
                    value = uiState.nimNidn,
                    onValueChange = viewModel::onNimChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text(PilihanProfil.labelIdentitas(uiState.role)) },
                    placeholder = {
                        Text(if (uiState.role == UserRole.USER) "2206081234" else "NIP / ID")
                    },
                    isError = uiState.error == RegisterError.NIM_EMPTY,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                if (uiState.butuhKode) {
                    OutlinedTextField(
                        value = org.umn.application_ketemu.core.util.KodeSatpam.tampilan(uiState.kodeSatpam),
                        onValueChange = viewModel::onKodeSatpamChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        label = { Text("Kode Akses Satpam (10 karakter)") },
                        placeholder = { Text("ab3d-ef5h-jk") },
                        isError = uiState.error == RegisterError.KODE_SATPAM,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = org.umn.application_ketemu.ui.theme.BrandOrangeSoft
                    ) {
                        Text(
                            text = "Kode ini diberikan admin kampus. Pemakaian pertama sekaligus " +
                                "mengaktifkan akun satpammu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = androidx.compose.ui.graphics.Color(0xFF9A4D00),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (!uiState.butuhKode) OutlinedTextField(
                    value = uiState.email,
                    onValueChange = viewModel::onEmailChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text("Email Kampus") },
                    placeholder = { Text("nama@student.umn.ac.id") },
                    isError = uiState.error == RegisterError.EMAIL_EMPTY ||
                        uiState.error == RegisterError.NOT_CAMPUS_EMAIL ||
                        uiState.error == RegisterError.EMAIL_TAKEN,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )

                if (!uiState.butuhKode) OutlinedTextField(
                    value = uiState.phone,
                    onValueChange = viewModel::onPhoneChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text("Nomor HP (opsional)") },
                    placeholder = { Text("81234567890") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )

                if (!uiState.butuhKode) OutlinedTextField(
                    value = uiState.password,
                    onValueChange = viewModel::onPasswordChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text("Kata Sandi") },
                    isError = uiState.error == RegisterError.PASSWORD_WEAK,
                    visualTransformation = if (uiState.isPasswordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        TextButton(onClick = viewModel::onTogglePasswordVisibility) {
                            Text(
                                text = if (uiState.isPasswordVisible) "Sembunyikan" else "Lihat",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                )
                if (!uiState.butuhKode) BarKekuatanSandi(sandi = uiState.password)

                if (!uiState.butuhKode) OutlinedTextField(
                    value = uiState.confirmPassword,
                    onValueChange = viewModel::onConfirmPasswordChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text("Ulangi Kata Sandi") },
                    isError = uiState.error == RegisterError.PASSWORD_MISMATCH,
                    visualTransformation = if (uiState.isPasswordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )

                BarisSyarat(
                    dicentang = uiState.termsAccepted,
                    onUbah = viewModel::onTermsChange,
                    onBukaSyarat = onBukaSyarat
                )

                uiState.error?.let { error ->
                    PesanKesalahan(registerErrorMessage(error))
                }

                Button(
                    onClick = viewModel::onRegister,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    enabled = uiState.canSubmit,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    if (uiState.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.height(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(
                            text = "Daftar",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                TextButton(
                    onClick = onMasukClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Sudah punya akun? Masuk di sini")
                }
            }
        }
    }
}

@Composable
private fun registerErrorMessage(error: RegisterError): String = when (error) {
    RegisterError.NAME_EMPTY -> "Nama lengkap wajib diisi."
    RegisterError.EMAIL_EMPTY -> "Email kampus wajib diisi."
    RegisterError.NOT_CAMPUS_EMAIL -> "Gunakan email kampus (@umn.ac.id atau @student.umn.ac.id)."
    RegisterError.NIM_EMPTY -> "NIM/NIDN/NIP wajib diisi."
    RegisterError.FAKULTAS_EMPTY -> "Pilih fakultasmu."
    RegisterError.PEKERJAAN_EMPTY -> "Pilih unit kerjamu."
    RegisterError.PASSWORD_WEAK ->
        "Kata sandi minimal 8 karakter dan harus memuat huruf serta angka."
    RegisterError.PASSWORD_MISMATCH -> "Kata sandi dan ulangannya belum sama."
    RegisterError.TERMS_REQUIRED -> "Centang persetujuan Syarat & Ketentuan dulu."
    RegisterError.KODE_SATPAM -> "Kode tidak dikenali. Minta kode akses baru ke admin kampus."
    RegisterError.EMAIL_TAKEN -> "Email ini sudah terdaftar. Coba masuk."
    RegisterError.RATE_LIMITED -> "Terlalu banyak percobaan. Tunggu sebentar lagi."
    RegisterError.NETWORK -> "Gagal menghubungi server. Periksa koneksi internetmu."
}
