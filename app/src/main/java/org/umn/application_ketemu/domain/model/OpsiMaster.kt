package org.umn.application_ketemu.domain.model

/**
 * Kategori daftar pilihan identitas yang dikelola admin.
 *
 * [kode] adalah nilai yang disimpan di kolom `master_opsi.kategori`, [label]
 * dipakai di panel admin.
 */
enum class KategoriOpsi(val kode: String, val label: String) {
    FAKULTAS("FAKULTAS", "Fakultas"),
    UNIT_KERJA("UNIT_KERJA", "Unit Kerja"),
    POS_SATPAM("POS_SATPAM", "Pos Satpam");

    companion object {
        fun dariKode(kode: String?): KategoriOpsi? =
            entries.firstOrNull { it.kode.equals(kode, ignoreCase = true) }
    }
}

/**
 * Satu baris data master. Daftar ini disimpan di Supabase (`master_opsi`)
 * sehingga admin dapat menambah, mengubah, atau menghapus pilihan tanpa
 * membangun ulang aplikasi.
 */
data class OpsiMaster(
    val id: String,
    val kategori: KategoriOpsi,
    val nama: String,
    val aktif: Boolean = true
)
