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
    val dibuatPada: Long = 0L,
    /** Kapan pengumuman mulai tampil (epoch millis); 0 = sudah lama tayang. */
    val publishAt: Long = 0L,
    val aktif: Boolean = true
) {
    /** Keterangan sasaran untuk ditampilkan di daftar. */
    val labelTarget: String
        get() = when (target) {
            TargetPengumuman.SEMUA -> "Semua pengguna"
            TargetPengumuman.PERAN -> "Peran: ${targetNilai ?: "-"}"
            TargetPengumuman.FAKULTAS -> "Fakultas: ${targetNilai ?: "-"}"
        }

    /** Sudah waktunya tayang dan tidak dinonaktifkan admin. */
    fun sudahTayang(sekarang: Long = System.currentTimeMillis()): Boolean =
        aktif && publishAt <= sekarang

    /**
     * Sasaran cocok dengan pembaca.
     *
     * [roleKode] = nama [org.umn.application_ketemu.domain.model.UserRole]
     * (USER/DOSEN/STAFF/SATPAM/ADMIN); [fakultas] null berarti akun belum
     * mengisi fakultas sehingga pengumuman bertarget fakultas tidak ditampilkan.
     */
    fun cocokUntuk(roleKode: String, fakultas: String?): Boolean = when (target) {
        TargetPengumuman.SEMUA -> true
        TargetPengumuman.PERAN -> targetNilai.equals(roleKode, ignoreCase = true)
        TargetPengumuman.FAKULTAS -> !fakultas.isNullOrBlank() &&
            targetNilai.equals(fakultas.trim(), ignoreCase = true)
    }
}

/**
 * Pengumuman berikutnya yang perlu muncul sebagai pop-up.
 *
 * [daftar] dianggap sudah disaring (tayang + cocok sasaran) dan terbaru lebih
 * dulu; yang dikembalikan adalah yang belum pernah tampil untuk pengguna ini.
 */
fun popupPengumuman(daftar: List<Pengumuman>, sudahDilihat: Set<String>): Pengumuman? =
    daftar.firstOrNull { it.id !in sudahDilihat }

/**
 * Pengumuman yang layak tampil untuk satu pembaca, terbaru lebih dulu.
 *
 * Dipisahkan dari ViewModel supaya bisa diuji tanpa coroutine dan dipakai
 * bersama oleh banner Beranda dan halaman daftar pengumuman.
 */
fun pengumumanTayang(
    daftar: List<Pengumuman>,
    roleKode: String,
    fakultas: String?,
    sekarang: Long = System.currentTimeMillis()
): List<Pengumuman> = daftar
    .filter { it.sudahTayang(sekarang) && it.cocokUntuk(roleKode, fakultas) }
    .sortedByDescending { it.publishAt }
