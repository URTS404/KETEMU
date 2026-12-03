package org.umn.application_ketemu.data.auth

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.application_ketemu.domain.model.UserRole
import org.umn.application_ketemu.domain.repository.AuthErrorReason
import org.umn.application_ketemu.domain.repository.AuthResult
import org.umn.application_ketemu.domain.repository.DataDaftar

/**
 * Pengujian autentikasi lokal (tanpa jaringan).
 *
 * Sejak data dummy dihapus, repositori lokal TIDAK punya akun bawaan; setiap
 * pengujian mendaftarkan akunnya sendiri. Jadi yang diuji adalah alur nyata:
 * daftar -> masuk -> kata sandi diperiksa.
 */
class LocalAuthRepositoryTest {

    private fun pendaftaran(
        email: String = "siswa@student.umn.ac.id",
        nama: String = "Siswa Uji",
        nim: String = "00000999001",
        password: String = "Rahasia123"
    ) = DataDaftar(
        fullName = nama,
        email = email,
        nimNidn = nim,
        phone = "",
        password = password,
        role = UserRole.USER,
        fakultas = "Fakultas Teknik & Informatika",
        pekerjaan = null
    )

    @Test
    fun akunBaruBisaMasukDenganSandiYangDidaftarkan() = runTest {
        val repository = LocalAuthRepository()
        repository.signUp(pendaftaran())

        val hasil = repository.signIn("siswa@student.umn.ac.id", "Rahasia123")

        assertTrue(hasil is AuthResult.Success)
        assertEquals("siswa@student.umn.ac.id", (hasil as AuthResult.Success).user?.email)
        assertEquals(UserRole.USER, hasil.user?.role)
    }

    @Test
    fun sandiSalahDitolak() = runTest {
        val repository = LocalAuthRepository()
        repository.signUp(pendaftaran())

        val hasil = repository.signIn("siswa@student.umn.ac.id", "sandiSalah")

        assertTrue(hasil is AuthResult.Failure)
        assertEquals(
            AuthErrorReason.INVALID_CREDENTIALS,
            (hasil as AuthResult.Failure).reason
        )
    }

    @Test
    fun emailYangBelumTerdaftarDitolak() = runTest {
        val repository = LocalAuthRepository()

        val hasil = repository.signIn("tidak.ada@student.umn.ac.id", "apaSaja123")

        assertTrue(hasil is AuthResult.Failure)
    }
}
