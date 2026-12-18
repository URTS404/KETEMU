package org.umn.application_ketemu.domain.repository

import kotlinx.coroutines.flow.Flow
import org.umn.application_ketemu.domain.model.ResolusiKetemu

/**
 * Kontrak pengajuan "barang sudah ketemu".
 *
 * Pemilik hanya bisa mengajukan; keputusan (setuju/tolak) milik petugas.
 * Penutupan laporan dilakukan trigger database (db/0041) saat pengajuan
 * disetujui, sehingga aplikasi tidak bisa menutup laporan sepihak.
 */
interface ResolusiRepository {

    /** Semua pengajuan milik pengguna aktif (semua status), terbaru dulu. */
    fun observeMine(): Flow<List<ResolusiKetemu>>

    /** Antrean pengajuan yang masih MENUNGGU, untuk panel satpam/admin. */
    fun observePending(): Flow<List<ResolusiKetemu>>

    suspend fun ajukan(
        reportId: String,
        note: String? = null,
        proofPhotoPath: String? = null
    ): ResolusiKetemu

    /** @return pengajuan setelah diputuskan, atau `null` bila id tidak dikenal. */
    suspend fun putuskan(
        resolusiId: String,
        setuju: Boolean,
        decisionNote: String? = null
    ): ResolusiKetemu?

    /** Membatalkan pengajuan sendiri selama masih MENUNGGU. */
    suspend fun batalkan(resolusiId: String)
}

/** Implementasi kosong untuk mode tanpa Supabase / unit test. */
class ResolusiMemori : ResolusiRepository {
    override fun observeMine(): Flow<List<ResolusiKetemu>> =
        kotlinx.coroutines.flow.flowOf(emptyList())

    override fun observePending(): Flow<List<ResolusiKetemu>> =
        kotlinx.coroutines.flow.flowOf(emptyList())

    override suspend fun ajukan(
        reportId: String,
        note: String?,
        proofPhotoPath: String?
    ): ResolusiKetemu =
        throw UnsupportedOperationException("Pengajuan belum didukung penyimpanan ini.")

    override suspend fun putuskan(
        resolusiId: String,
        setuju: Boolean,
        decisionNote: String?
    ): ResolusiKetemu? = null

    override suspend fun batalkan(resolusiId: String) = Unit
}
