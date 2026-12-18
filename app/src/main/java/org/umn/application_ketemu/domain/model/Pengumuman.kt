package org.umn.application_ketemu.domain.model

/** Sasaran pengumuman yang dikirim admin. */
enum class TargetPengumuman(val label: String) {
    SEMUA("Semua pengguna"),
    PERAN("Peran tertentu"),
    FAKULTAS("Fakultas tertentu"),

    /** Khusus satu akun (dibuat sistem, mis. pemberitahuan pencabutan satpam). */
    PENGGUNA("Pengguna tertentu")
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
            TargetPengumuman.PENGGUNA -> "Khusus pengguna"
        }

    /**
     * Sasaran dalam bahasa manusia untuk dialog pop-up: "Semua Pengguna",
     * "Satpam", atau "Fakultas Teknik Informatika". Tidak memakai istilah
     * "sivitas" agar tidak ada salah istilah di aplikasi.
     */
    fun labelSasaran(): String = when (target) {
        TargetPengumuman.SEMUA -> "Semua Pengguna"
        TargetPengumuman.PERAN -> labelPeran(targetNilai)
        TargetPengumuman.PENGGUNA -> "Khusus kamu"
        TargetPengumuman.FAKULTAS -> targetNilai
            ?.replace('_', ' ')
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let { teks ->
                // Nilai dropdown sudah berbentuk "Fakultas Bisnis"; jangan
                // ditambah kata "Fakultas" lagi.
                if (teks.startsWith("Fakultas", ignoreCase = true)) teks else "Fakultas $teks"
            }
            ?: "Pengguna tertentu"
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
    fun cocokUntuk(roleKode: String, fakultas: String?, userId: String? = null): Boolean = when (target) {
        TargetPengumuman.SEMUA -> true
        TargetPengumuman.PERAN -> targetNilai.equals(roleKode, ignoreCase = true)
        TargetPengumuman.FAKULTAS -> !fakultas.isNullOrBlank() &&
            targetNilai.equals(fakultas.trim(), ignoreCase = true)
        TargetPengumuman.PENGGUNA -> userId != null && targetNilai == userId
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

/** Jumlah pengumuman yang belum pernah dilihat pengguna ini (untuk badge & aksi "Tandai dilihat"). */
fun jumlahBelumDilihat(daftar: List<Pengumuman>, sudahDilihat: Set<String>): Int =
    daftar.count { it.id !in sudahDilihat }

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
    sekarang: Long = System.currentTimeMillis(),
    userId: String? = null
): List<Pengumuman> = daftar
    .filter { it.sudahTayang(sekarang) && it.cocokUntuk(roleKode, fakultas, userId) }
    .sortedByDescending { it.publishAt }
/** Nama peran yang ramah dibaca; kode tak dikenal dikembalikan apa adanya. */
fun labelPeran(kode: String?): String = when (kode?.uppercase()) {
    "USER" -> "Mahasiswa"
    "DOSEN" -> "Dosen"
    "STAFF" -> "Staf"
    "SATPAM" -> "Satpam"
    "ADMIN" -> "Admin"
    null -> "Semua Pengguna"
    else -> kode
}

/**
 * Keterangan waktu relatif untuk meta dialog ("Baru saja", "2 jam lalu", ...).
 * [waktu] 0 berarti tidak diketahui sehingga dikembalikan sebagai string kosong.
 */
fun waktuRelatif(waktu: Long, sekarang: Long = System.currentTimeMillis()): String {
    if (waktu <= 0L) return ""
    val selisih = sekarang - waktu
    if (selisih < 60_000L) return "Baru saja"
    val menit = selisih / 60_000L
    if (menit < 60L) return "$menit menit lalu"
    val jam = selisih / 3_600_000L
    if (jam < 24L) return "$jam jam lalu"
    val hari = selisih / 86_400_000L
    if (hari < 7L) return "$hari hari lalu"
    val tanggal = java.time.Instant.ofEpochMilli(waktu)
        .atZone(java.time.ZoneId.systemDefault())
        .toLocalDate()
    val pola = java.time.format.DateTimeFormatter
        .ofPattern("d MMM yyyy", java.util.Locale("id", "ID"))
    return tanggal.format(pola)
}

/** Epoch millis awal hari berikutnya di zona waktu perangkat. */
fun akhirHari(sekarang: Long = System.currentTimeMillis()): Long =
    java.time.Instant.ofEpochMilli(sekarang)
        .atZone(java.time.ZoneId.systemDefault())
        .toLocalDate()
        .plusDays(1)
        .atStartOfDay(java.time.ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()

/**
 * Pilihan tetap untuk sasaran pengumuman: pasangan (nilai yang disimpan,
 * label yang dibaca admin). Memakai daftar yang sama dengan pendaftaran agar
 * tidak ada salah ketik satu huruf yang membuat pengumuman tidak pernah cocok.
 */
fun pilihanSasaran(target: TargetPengumuman): List<Pair<String, String>> = when (target) {
    TargetPengumuman.SEMUA -> emptyList()
    // Admin tidak dijadikan sasaran pengumuman: pengirim pengumuman adalah
    // admin sendiri, dan pengumuman untuk admin hanya membingungkan (admin
    // tetap bisa membaca semua pengumuman lewat panel/RLS).
    TargetPengumuman.PERAN ->
        UserRole.entries
            .filter { it != UserRole.ADMIN }
            .map { it.name to it.labelSingkat }
    TargetPengumuman.FAKULTAS ->
        PilihanProfil.FAKULTAS.map { it to it }
    // Target pengguna tertentu dibuat sistem, bukan dipilih admin.
    TargetPengumuman.PENGGUNA -> emptyList()
}
