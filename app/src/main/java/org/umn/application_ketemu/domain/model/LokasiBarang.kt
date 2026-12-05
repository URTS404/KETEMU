package org.umn.application_ketemu.domain.model

/** Satu lokasi kampus yang bisa dipilih di formulir laporan (db/0042). */
data class LokasiBarang(
    val id: String,
    val name: String,
    val building: String = "",
    val aktif: Boolean = true
) {
    /** Label dropdown: "Gedung D · Lobby" bila gedung diisi. */
    fun label(): String = if (building.isBlank()) name else "$name · $building"
}

/** Status usulan lokasi baru dari pengguna. */
enum class StatusUsulanLokasi(val label: String) {
    MENUNGGU("Menunggu tinjauan admin"),
    DISETUJUI("Disetujui"),
    DITOLAK("Ditolak")
}

/**
 * Usulan lokasi baru. Pemilik laporan boleh mengusulkan saat lokasinya belum
 * ada di dropdown; hanya ADMIN yang boleh menyetujui/menambahkan (db/0042).
 */
data class UsulanLokasi(
    val id: String,
    val name: String,
    val building: String = "",
    val proposedBy: String = "",
    val proposedName: String = "",
    val status: StatusUsulanLokasi = StatusUsulanLokasi.MENUNGGU,
    val decisionNote: String? = null,
    val createdAt: Long = 0L
) {
    val menunggu: Boolean get() = status == StatusUsulanLokasi.MENUNGGU
}

/**
 * Boleh mengusulkan lokasi ini?
 *
 * Ditolak bila nama kosong, sudah ada di daftar (pengguna tinggal memilih),
 * atau sudah ada usulan yang menunggu dengan nama sama — supaya antrean admin
 * tidak dipenuhi usulan kembar.
 */
fun bolehUsulkanLokasi(
    nama: String,
    daftar: List<LokasiBarang>,
    usulanMenunggu: List<UsulanLokasi>
): Boolean {
    val bersih = nama.trim()
    if (bersih.length < 3) return false
    if (daftar.any { it.name.equals(bersih, ignoreCase = true) }) return false
    return usulanMenunggu.none { it.name.equals(bersih, ignoreCase = true) }
}
