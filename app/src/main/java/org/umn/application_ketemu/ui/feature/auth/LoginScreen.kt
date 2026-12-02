package org.umn.application_ketemu.ui.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.umn.application_ketemu.R
import org.umn.application_ketemu.core.util.KodeSatpam
import org.umn.application_ketemu.ui.theme.BrandTeal
import org.umn.application_ketemu.ui.theme.BrandTealDeep
import org.umn.application_ketemu.ui.theme.BrandTealSoft

/**
 * Halaman Masuk.
 *
 * Dua jalur: email kampus + kata sandi untuk mahasiswa/dosen/staf/admin, dan
 * kode akses 10 karakter untuk satpam. Setelah berhasil, pengguna melihat
 * layar "Berhasil Masuk" sebelum masuk ke Beranda.
 */
@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onRegisterClick: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val sukses = uiState.sukses
    if (sukses != null) {
        LayarBerhasilMasuk(
            user = sukses,
            onLanjut = viewModel::selesaikan,
            onGantiAkun = { viewModel.onModeChange(ModeMasuk.EMAIL) },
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
            // Hero: maskot besar, wordmark, dan tagline (purwarupa v2 layar Masuk)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 22.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(R.drawable.ic_ketemu_maskot),
                    contentDescription = null,
                    modifier = Modifier.size(96.dp)
                )
                Text(
                    text = "KETEMU",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = org.umn.application_ketemu.ui.theme.BrandFontFamily,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp
                    ),
                    color = BrandTeal
                )
                Text(
                    text = "Temukan & Kembalikan Barang Kampus",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                modifier = Modifier.padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                // Pemilih cara masuk
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(4.dp)
                ) {
                    listOf(
                        ModeMasuk.EMAIL to "Email Kampus",
                        ModeMasuk.KODE_SATPAM to "Kode Satpam"
                    ).forEach { (mode, label) ->
                        val aktif = uiState.mode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .clickable { viewModel.onModeChange(mode) },
                            shape = RoundedCornerShape(11.dp),
                            color = if (aktif) MaterialTheme.colorScheme.surface else
                                androidx.compose.ui.graphics.Color.Transparent
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (aktif) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (aktif) BrandTealDeep
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 9.dp)
                            )
                        }
                    }
                }

                if (uiState.mode == ModeMasuk.EMAIL) {
                    OutlinedTextField(
                        value = uiState.email,
                        onValueChange = viewModel::onEmailChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        label = { Text("Email Kampus") },
                        placeholder = { Text("nama@student.umn.ac.id") },
                        isError = uiState.error == LoginError.EMAIL_EMPTY ||
                            uiState.error == LoginError.NOT_CAMPUS_EMAIL,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )

                    OutlinedTextField(
                        value = uiState.password,
                        onValueChange = viewModel::onPasswordChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        label = { Text("Kata Sandi") },
                        isError = uiState.error == LoginError.PASSWORD_TOO_SHORT,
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

                    TextButton(
                        onClick = onForgotPasswordClick,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Lupa kata sandi?", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    OutlinedTextField(
                        value = KodeSatpam.tampilan(uiState.kode),
                        onValueChange = viewModel::onKodeChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        label = { Text("Kode Akses Satpam") },
                        placeholder = { Text("ab3d-ef5h-jk") },
                        isError = uiState.error == LoginError.KODE_FORMAT ||
                            uiState.error == LoginError.KODE_INVALID,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = BrandTealSoft
                    ) {
                        Text(
                            text = "Kode 10 karakter ini diberikan admin kampus. Pemakaian pertama " +
                                "sekaligus mengaktifkan akun satpammu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandTealDeep,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                uiState.error?.let { error -> PesanKesalahan(loginErrorMessage(error)) }

                Button(
                    onClick = viewModel::onSignIn,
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
                            text = if (uiState.mode == ModeMasuk.KODE_SATPAM) "Masuk sebagai Satpam"
                            else "Masuk",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (uiState.mode == ModeMasuk.EMAIL && viewModel.trialAccounts.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = BrandTealSoft
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "Akun demo",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            viewModel.trialAccounts.forEach { akun ->
                                Text(
                                    text = "${akun.roleLabel} • ${akun.email}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandTealDeep
                                )
                            }
                        }
                    }
                }

                TextButton(onClick = onRegisterClick, modifier = Modifier.fillMaxWidth()) {
                    Text("Belum punya akun? Daftar")
                }
            }
        }
    }
}

@Composable
private fun loginErrorMessage(error: LoginError): String = when (error) {
    LoginError.EMAIL_EMPTY -> "Email kampus wajib diisi."
    LoginError.PASSWORD_TOO_SHORT -> "Kata sandi terlalu pendek."
    LoginError.NOT_CAMPUS_EMAIL -> "Gunakan email kampus (@umn.ac.id atau @student.umn.ac.id)."
    LoginError.INVALID_CREDENTIALS -> "Email atau kata sandi salah."
    LoginError.RATE_LIMITED -> "Terlalu banyak percobaan. Tunggu sebentar lagi."
    LoginError.NETWORK -> "Gagal menghubungi server. Periksa koneksi internetmu."
    LoginError.ACCOUNT_BLOCKED -> "Akun ini diblokir admin. Hubungi petugas KETEMU."
    LoginError.KODE_FORMAT -> "Kode harus ${KodeSatpam.PANJANG} karakter (huruf kecil dan angka)."
    LoginError.KODE_INVALID -> "Kode tidak dikenali. Minta kode baru ke admin kampus."
}
