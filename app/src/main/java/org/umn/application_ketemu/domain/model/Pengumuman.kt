package org.umn.application_ketemu.domain.model

/** Sasaran pengumuman yang dikirim admin. */
enum class TargetPengumuman(val label: String) {
    SEMUA("Semua pengguna"),
    PERAN("Peran tertentu"),
    FAKULTAS("Fakultas tertentu")
}

/**
 * Pengumuman kampus (mis. "Pos tutup 17.00").
 *
 * Disimpan di tabel `announcements`. [targetNilai] berisi nama peran
 * (`USER`/`DOSEN`/`STAFF`/`SATPAM`/`ADMIN`) atau nama fakultas, tergantung
 * [target]; nilainya `null` untuk target SEMUA.
 */
data class Pengumuman(
    val id: String,
    val judul: String,
    val pesan: String,
    val target: TargetPengumuman = TargetPengumuman.SEMUA,
    val targetNilai: String? = null,
    val dibuatOleh: String? = null,
    val dibuatPada: Long = 0L
) {
    /** Keterangan sasaran untuk ditampilkan di daftar. */
    val labelTarget: String
        get() = when (target) {
            TargetPengumuman.SEMUA -> "Semua pengguna"
            TargetPengumuman.PERAN -> "Peran: ${targetNilai ?: "-"}"
            TargetPengumuman.FAKULTAS -> "Fakultas: ${targetNilai ?: "-"}"
        }
}
