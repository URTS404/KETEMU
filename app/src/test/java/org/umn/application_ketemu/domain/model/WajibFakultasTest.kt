package org.umn.application_ketemu.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fakultas wajib untuk mahasiswa/dosen, tidak untuk staf/satpam/admin. */
class WajibFakultasTest {

    private fun user(role: UserRole, fakultas: String?) = UserProfile(
        id = "u1",
        fullName = "Indra",
        email = "indra@student.umn.ac.id",
        nimNidn = "00000133155",
        role = role,
        fakultas = fakultas
    )

    @Test
    fun mahasiswaTanpaFakultasWajibMelengkapi() {
        assertTrue(butuhLengkapiFakultas(user(UserRole.USER, null)))
        assertTrue(butuhLengkapiFakultas(user(UserRole.USER, "  ")))
        assertTrue(butuhLengkapiFakultas(user(UserRole.DOSEN, null)))
    }

    @Test
    fun sudahTerisiAtauPeranLainTidakDiminta() {
        assertFalse(butuhLengkapiFakultas(user(UserRole.USER, "Fakultas Bisnis")))
        assertFalse(butuhLengkapiFakultas(user(UserRole.STAFF, null)))
        assertFalse(butuhLengkapiFakultas(user(UserRole.SATPAM, null)))
        assertFalse(butuhLengkapiFakultas(user(UserRole.ADMIN, null)))
    }
}
