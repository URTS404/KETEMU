package org.umn.application_ketemu.data.remote

import android.content.Context
import android.net.Uri
import android.util.Log
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.storage.storage
import org.umn.application_ketemu.core.image.ImageCompressor
import java.util.UUID

/**
 * Mengunggah foto bukti pengajuan "Barang sudah ketemu" ke bucket **privat**
 * `resolusi-bukti` (db/0060).
 *
 * Hanya pemilik pengajuan (folder `{uid}/...`) dan petugas yang dapat membaca
 * foto lewat policy Storage. Yang dikembalikan adalah *path* bucket, bukan URL.
 */
object BuktiResolusiUploader {

    const val BUCKET = "resolusi-bukti"

    private const val TAG = "ResolusiBukti"

    suspend fun unggah(context: Context, uriTeks: String): String? = runCatching {
        val client = SupabaseProvider.client
        val userId = client.auth.currentUserOrNull()?.id ?: return null
        val gambar = ImageCompressor.compress(context, Uri.parse(uriTeks)) ?: return null
        val path = "$userId/${UUID.randomUUID()}.webp"
        client.storage.from(BUCKET).upload(path, gambar.bytes) { upsert = false }
        Log.d(TAG, "foto bukti resolusi terunggah: $path (${gambar.sizeKb} KB)")
        path
    }.getOrElse { galat ->
        Log.w(TAG, "unggah bukti resolusi gagal: ${galat.message}")
        null
    }
}
