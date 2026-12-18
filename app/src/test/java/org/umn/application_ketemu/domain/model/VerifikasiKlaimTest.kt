package org.umn.application_ketemu.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Uji aturan bukti klaim murni (db/0051) tanpa Android. */
class VerifikasiKlaimTest {

    private val judul = "Tumbler Hitam Berstiker UMN"
    private val deskripsi = "Tumbler stainless hitam dengan stiker UMN di badan botol."

    @Test
    fun `deskripsi minimal 20 karakter`() {
        assertFalse(ValidasiKlaim.deskripsiCukup("pendek sekali"))
        assertTrue(
            ValidasiKlaim.deskripsiCukup("Gagang kayu ada inisial R dan tali hitam di ujung")
        )
    }

    @Test
    fun `menyalin judul atau deskripsi publik ditolak`() {
        assertFalse(ValidasiKlaim.bolehDipakai(judul, judul, deskripsi))
        assertFalse(
            ValidasiKlaim.bolehDipakai(
                "Barang saya adalah $deskripsi yang hilang",
                judul,
                deskripsi
            )
        )
        assertTrue(
            ValidasiKlaim.bolehDipakai(
                "Ada nama Budi dan goresan di dasar botol bagian bawah",
                judul,
                deskripsi
            )
        )
    }

    @Test
    fun `checklist verifikasi wajib lengkap semua`() {
        val lengkap = ButirVerifikasiKlaim.entries.associate { it.kode to true }
        assertTrue(checklistLengkap(lengkap))
        assertFalse(checklistLengkap(lengkap - ButirVerifikasiKlaim.CIRI_COCOK.kode))
        assertFalse(checklistLengkap(emptyMap()))
    }

    @Test
    fun `identitas serah terima wajib jenis sah dan catatan 4 karakter`() {
        assertTrue(ValidasiKlaim.identitasCukup("ktm", "NIM 00012345"))
        assertFalse(ValidasiKlaim.identitasCukup("KTP", "NIM 00012345"))
        assertFalse(ValidasiKlaim.identitasCukup("KTM", "AB"))
    }
}
