package org.umn.application_ketemu.domain.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.umn.application_ketemu.domain.model.KodeSatpam
import kotlin.random.Random

/**
 * Kode satpam (kuota 10 slot) — satu-satunya kunci pada layar "Kunci & Kode
 * Satpam". Logic kunci upgrade peran (staff_keys) sudah dihapus (db/0058).
 */
interface KodeSatpamRepository {

    /** Daftar kode terbaru — hanya berisi data untuk ADMIN (dijaga RLS). */
    fun observeKodeSatpam(): StateFlow<List<KodeSatpam>>

    suspend fun refreshKodeSatpam()

    /**
     * Isi ulang slot kosong hingga total 10 kode:
     * kode milik satpam aktif (belum dicabut) dipertahankan; kode belum terpakai
     * dan kode yang dicabut diganti kode baru.
     *
     * @return jumlah kode baru yang dibuat, atau `null` bila gagal.
     */
    suspend fun generate(): Int?

    /**
     * Cabut kode milik satpam aktif: akun diturunkan menjadi pengguna biasa
     * (USER), kata sandi sementara 8 digit dikirim lewat pengumuman khusus, dan
     * slot kode menjadi kosong (terganti saat generate berikutnya).
     *
     * @return pesan hasil untuk ditampilkan ke admin.
     */
    suspend fun cabut(code: String): String
}

/** Versi in-memory untuk mode tanpa Supabase / pengujian. */
class InMemoryKodeSatpamRepository : KodeSatpamRepository {

    private val isi = MutableStateFlow(seed())
    override fun observeKodeSatpam(): StateFlow<List<KodeSatpam>> = isi.asStateFlow()
    override suspend fun refreshKodeSatpam() = Unit

    override suspend fun generate(): Int? {
        val dipertahankan = isi.value.filter { it.dipakaiAktif }
        val baru = (KUOTA - dipertahankan.size).coerceAtLeast(0)
        val kodeBaru = List(baru) {
            KodeSatpam(code = acak(), aktif = true, dibuatPada = System.currentTimeMillis())
        }
        isi.value = dipertahankan + kodeBaru
        return baru
    }

    override suspend fun cabut(code: String): String {
        val target = isi.value.firstOrNull { it.code == code && it.dipakaiAktif }
            ?: return "Kode tidak bisa dicabut."
        isi.value = isi.value.map {
            if (it.code == code) it.copy(dicabutAt = System.currentTimeMillis()) else it
        }
        return "Akses ${target.labelPemakai ?: "satpam"} dicabut. Kode sementara dikirim lewat pengumuman."
    }

    private companion object {
        const val KUOTA = 10
        const val ABJAD = "abcdefghjkmnpqrstuvwxyz23456789"
        fun acak(): String = (1..10).map { ABJAD[Random.nextInt(ABJAD.length)] }.joinToString("")
        fun seed(): List<KodeSatpam> = List(KUOTA) {
            KodeSatpam(code = acak(), aktif = true, dibuatPada = System.currentTimeMillis())
        }
    }
}
