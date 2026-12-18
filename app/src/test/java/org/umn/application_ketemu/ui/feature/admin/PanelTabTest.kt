package org.umn.application_ketemu.ui.feature.admin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.application_ketemu.domain.model.UserRole

/** Uji navigasi datar panel: tab yang tampil dibedakan per peran (maks 4 tab). */
class PanelTabTest {

    @Test
    fun `satpam hanya mendapat tab operasional lapangan`() {
        val tabs = tabPanelUntuk(UserRole.SATPAM)
        assertEquals(
            listOf(PanelTab.OPERASIONAL, PanelTab.RIWAYAT),
            tabs
        )
        assertFalse(tabs.contains(PanelTab.DATA_AKSES))
        assertFalse(tabs.contains(PanelTab.SISTEM))
        assertTrue(tabs.size <= 4)
    }

    @Test
    fun `admin mendapat empat tab tata kelola`() {
        val tabs = tabPanelUntuk(UserRole.ADMIN)
        assertEquals(
            listOf(
                PanelTab.RINGKASAN,
                PanelTab.OPERASIONAL,
                PanelTab.DATA_AKSES,
                PanelTab.SISTEM
            ),
            tabs
        )
        assertTrue(tabs.size <= 4)
    }
}
