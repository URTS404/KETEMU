package org.umn.application_ketemu.domain.model

/**
 * Status petugas pos pada suatu shift.
 *
 * Dipakai panel satpam: petugas wajib menandai dirinya sedang bertugas,
 * istirahat, atau sudah selesai — informasi ini yang membuat admin tahu
 * apakah sebuah pos sedang dijaga.
 */
enum class StatusShift(val label: String) {
    AKTIF("Aktif bertugas"),
    ISTIRAHAT("Istirahat"),
    SELESAI("Selesai shift");

    companion object {
        /** Nilai dari database tidak dikenal -> AKTIF (kondisi paling aman). */
        fun dariNama(nama: String?): StatusShift =
            entries.firstOrNull { it.name.equals(nama, ignoreCase = true) } ?: AKTIF
    }
}
