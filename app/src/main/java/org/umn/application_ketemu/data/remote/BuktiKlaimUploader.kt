package org.umn.application_ketemu.data.remote

import android.content.Context
import android.net.Uri
import android.util.Log
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.storage.storage
import org.umn.application_ketemu.core.image.ImageCompressor
import java.util.UUID

/**
 * Mengunggah foto bukti kepemilikan ke bucket **privat** `klaim-bukti` (db/0051).
 *
 * Berbeda dengan foto laporan, bukti klaim tidak boleh dibuka publik: hanya
 * pengklaim (folder `{uid}/…`) dan petugas yang bisa membacanya lewat policy
 * Storage. Yang dikembalikan adalah *path* di bucket, bukan URL.
 */
object BuktiKlaimUploader {

    const val BUCKET = "klaim-bukti"

    private const val TAG = "KlaimBukti"

    suspend fun unggah(context: Context, uriTeks: String): String? = runCatching {
        val client = SupabaseProvider.client
        val userId = client.auth.currentUserOrNull()?.id ?: return null
        val gambar = ImageCompressor.compress(context, Uri.parse(uriTeks)) ?: return null
        val path = "$userId/${UUID.randomUUID()}.webp"
        client.storage.from(BUCKET).upload(path, gambar.bytes) { upsert = false }
        Log.d(TAG, "foto bukti terunggah: $path (${gambar.sizeKb} KB)")
        path
    }.getOrElse { galat ->
        Log.w(TAG, "unggah bukti klaim gagal: ${galat.message}")
        null
    }
}
