package org.umn.application_ketemu.ui.feature.home

import org.umn.application_ketemu.domain.model.ItemType
import org.umn.application_ketemu.domain.model.Report
import org.umn.application_ketemu.domain.model.ReportStatus

/**
 * Pasangan laporan yang dipakai kartu "Auto-Match" di Beranda.
 *
 * @property laporanHilang laporan kehilangan milik pengguna yang sedang login.
 * @property laporanTemuan laporan temuan orang lain yang kategorinya sama dan
 *   barangnya masih bisa diambil.
 */
data class KecocokanOtomatis(
    val laporanHilang: Report,
    val laporanTemuan: Report
)

/**
 * Mencari satu kecocokan paling relevan antara laporan kehilangan MILIK
 * [userId] dan laporan temuan pengguna lain.
 *
 * Aturan:
 *  - hanya laporan yang sudah publik yang dipertimbangkan,
 *  - kategori harus sama (sinyal paling andal tanpa model pencocokan),
 *  - temuan yang sudah selesai diklaim tidak ditawarkan lagi,
 *  - laporan hilang terbaru didahulukan, lalu temuan terbaru pada kategori itu.
 *
 * Fungsi ini murni (tanpa Android) supaya aturan pemilihan bisa diuji unit.
 */
internal fun cariKecocokanOtomatis(
    laporan: List<Report>,
    userId: String
): KecocokanOtomatis? {
    val publik = laporan.filter { it.isPublished() }

    val hilangTerbaru = publik
        .filter { it.type == ItemType.LOST && it.ownerId == userId }
        .maxByOrNull { it.createdAt }
        ?: return null

    val temuanCocok = publik
        .filter {
            it.type == ItemType.FOUND &&
                it.ownerId != userId &&
                it.category == hilangTerbaru.category &&
                it.status != ReportStatus.SELESAI_DIKLAIM
        }
        .maxByOrNull { it.createdAt }
        ?: return null

    return KecocokanOtomatis(
        laporanHilang = hilangTerbaru,
        laporanTemuan = temuanCocok
    )
}

/**
 * Nama gedung/area dari lokasi bebas yang diketik pelapor.
 *
 * Lokasi disimpan sebagai teks ("Gedung B, ruang B-301"), jadi bagian sebelum
 * koma dipakai sebagai nama gedung pada dropdown filter. Hasilnya kosong bila
 * pelapor hanya mengisi spasi.
 */
internal fun namaGedung(lokasi: String): String =
    lokasi.substringBefore(',').trim()
