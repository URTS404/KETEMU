package org.umn.application_ketemu.core.pref

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Data login yang diingat untuk mengisi formulir otomatis. */
data class KredensialDiingat(
    val email: String,
    val password: String,
    val nama: String
)

/**
 * "Ingat saya" untuk formulir Masuk.
 *
 * Password TIDAK disimpan sebagai teks biasa. Nilainya dienkripsi AES-GCM
 * dengan kunci yang dibuat di Android Keystore (tidak pernah keluar dari
 * perangkat). Ini meniru kenyamanan autofill situs kampus tanpa menyimpan
 * sandi telanjang di SharedPreferences, yang bisa dibaca begitu saja pada
 * perangkat yang di-root.
 *
 * Catatan keamanan: perangkat yang sudah terbuka dan di-root masih berpotensi
 * membaca sandi (batas semua autofill lokal), karena itu opsi ini default MATI
 * dan hanya aktif bila pengguna mencentangnya.
 */
class KredensialTersimpan(context: Context) {

    private val prefs = context.getSharedPreferences("ketemu_ingat_saya", Context.MODE_PRIVATE)

    fun tersedia(): Boolean = prefs.getBoolean(KEY_AKTIF, false)

    fun simpan(kredensial: KredensialDiingat) {
        val payload = listOf(kredensial.email, kredensial.password, kredensial.nama)
            .joinToString("\u001F")
        val terenkripsi = runCatching { enkripsi(payload) }.getOrNull() ?: return
        prefs.edit()
            .putBoolean(KEY_AKTIF, true)
            .putString(KEY_DATA, terenkripsi)
            .putString(KEY_EMAIL, kredensial.email)
            .apply()
    }

    fun muat(): KredensialDiingat? {
        if (!tersedia()) return null
        val data = prefs.getString(KEY_DATA, null) ?: return null
        return runCatching {
            val bagian = dekripsi(data).split("\u001F")
            if (bagian.size < 3) null else KredensialDiingat(
                email = bagian[0],
                password = bagian[1],
                nama = bagian[2]
            )
        }.getOrNull()
    }

    /** Email saja; dipakai sebagai teks bantuan tanpa membuka sandi. */
    fun emailTersimpan(): String? = prefs.getString(KEY_EMAIL, null)

    fun hapus() {
        prefs.edit().clear().apply()
    }

    private fun enkripsi(teks: String): String {
        val cipher = Cipher.getInstance(TRANSFORMASI)
        cipher.init(Cipher.ENCRYPT_MODE, kunci())
        val iv = cipher.iv
        val isi = cipher.doFinal(teks.toByteArray(Charsets.UTF_8))
        val gabungan = iv + isi
        return Base64.encodeToString(gabungan, Base64.NO_WRAP)
    }

    private fun dekripsi(data: String): String {
        val gabungan = Base64.decode(data, Base64.NO_WRAP)
        val iv = gabungan.copyOfRange(0, IV_PANJANG)
        val isi = gabungan.copyOfRange(IV_PANJANG, gabungan.size)
        val cipher = Cipher.getInstance(TRANSFORMASI)
        cipher.init(Cipher.DECRYPT_MODE, kunci(), GCMParameterSpec(TAG_BIT, iv))
        return String(cipher.doFinal(isi), Charsets.UTF_8)
    }

    private fun kunci(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "ketemu_ingat_saya"
        const val TRANSFORMASI = "AES/GCM/NoPadding"
        const val IV_PANJANG = 12
        const val TAG_BIT = 128
        const val KEY_AKTIF = "aktif"
        const val KEY_DATA = "data_terenkripsi"
        const val KEY_EMAIL = "email"
    }
}
