package org.umn.application_ketemu.core.pref

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pilihan tema terang/gelap yang disimpan di perangkat.
 *
 * Disengaja hanya dua keadaan (terang / gelap) tanpa opsi "ikut sistem":
 * pengguna menekan sakelar dan aplikasi langsung berubah — perilaku yang paling
 * mudah dipahami saat demo, dan tidak ada kondisi "tiba-tiba gelap mengikuti HP".
 */
class PengaturanTema(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("ketemu_tema", Context.MODE_PRIVATE)

    private val _gelap = MutableStateFlow(prefs.getBoolean(KEY_GELAP, false))
    val gelap: StateFlow<Boolean> = _gelap.asStateFlow()

    /** Ubah tema; nilai langsung disimpan agar bertahan setelah aplikasi ditutup. */
    fun setGelap(nilai: Boolean) {
        prefs.edit().putBoolean(KEY_GELAP, nilai).apply()
        _gelap.value = nilai
    }

    fun ganti() = setGelap(!_gelap.value)

    private companion object {
        const val KEY_GELAP = "gelap"
    }
}
