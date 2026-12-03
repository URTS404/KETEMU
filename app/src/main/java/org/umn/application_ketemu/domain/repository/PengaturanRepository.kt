package org.umn.application_ketemu.domain.repository

import org.umn.application_ketemu.domain.model.Pengaturan

/** Akses pengaturan aplikasi (tabel `app_settings`). */
interface PengaturanRepository {

    /** Ambil pengaturan terbaru; memakai nilai bawaan bila belum ada. */
    suspend fun muat(): Pengaturan

    /** Simpan seluruh pengaturan sekaligus. */
    suspend fun simpan(pengaturan: Pengaturan): Result<Unit>
}

/** Penyimpanan sementara untuk mode lokal/pengujian. */
class PengaturanMemori(
    awal: Pengaturan = Pengaturan.BAWAAN
) : PengaturanRepository {

    private var nilai = awal

    override suspend fun muat(): Pengaturan = nilai

    override suspend fun simpan(pengaturan: Pengaturan): Result<Unit> {
        nilai = pengaturan
        return Result.success(Unit)
    }
}
