package org.umn.application_ketemu.domain.model

/**
 * Butir checklist yang wajib dicentang petugas sebelum klaim disetujui (db/0051).
 *
 * Checklist disimpan di `claims.review_checklist` (jsonb) dan ikut masuk ke
 * `audit_logs.details`, sehingga keputusan klaim selalu punya dasar yang bisa
 * diaudit — bukan sekadar tombol setujui.
 */
enum class ButirVerifikasiKlaim(val kode: String, val label: String) {
    BUKTI_DIPERIKSA("bukti_diperiksa", "Bukti & ciri barang sudah diperiksa"),
    CIRI_COCOK("ciri_cocok", "Ciri khusus cocok dengan barang fisik"),
    LAPORAN_HILANG_COCOK("laporan_hilang_cocok", "Laporan hilang pengklaim cocok"),
    IDENTITAS_DICEK("identitas_dicek", "Identitas pengklaim akan dicocokkan (KTM/NIM)")
}

/**
 * Semua butir checklist wajib bernilai true. Dipakai ViewModel sebelum
 * mengirim keputusan setuju; server (`putuskan_klaim`) memeriksa hal yang sama.
 */
fun checklistLengkap(jawaban: Map<String, Boolean>): Boolean =
    ButirVerifikasiKlaim.entries.all { jawaban[it.kode] == true }

/** Aturan bukti klaim yang murni (tanpa Android) supaya mudah diuji. */
object ValidasiKlaim {

    /** Panjang minimum ciri khusus; server memakai angka yang sama. */
    const val MIN_DESKRIPSI = 20

    /** Ciri khusus cukup panjang untuk dinilai petugas. */
    fun deskripsiCukup(teks: String): Boolean = teks.trim().length >= MIN_DESKRIPSI

    /**
     * Ciri khusus tidak boleh sekadar salinan judul atau deskripsi barang —
     * penipu tidak boleh menang hanya dengan copy-paste dari layar.
     */
    fun bolehDipakai(deskripsi: String, judulPublik: String, deskripsiPublik: String): Boolean {
        val bersih = deskripsi.trim().lowercase()
        if (bersih.length < MIN_DESKRIPSI) return false
        if (bersih == judulPublik.trim().lowercase()) return false
        val publik = deskripsiPublik.trim().lowercase()
        if (publik.length >= 12 && bersih.contains(publik)) return false
        return true
    }

    /** Jenis identitas yang sah dicatat saat serah terima (db/0051). */
    val JENIS_IDENTITAS = listOf("KTM", "NIM", "EMAIL", "LAINNYA")

    fun identitasCukup(jenis: String, catatan: String): Boolean =
        jenis.uppercase() in JENIS_IDENTITAS && catatan.trim().length >= 4
}
