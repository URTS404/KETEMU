package org.umn.application_ketemu.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Mengunci perbaikan bug jadwal pengumuman: jam yang dipilih admin (mis. 13:15
 * WIB) dulu tersimpan bergeser 12 jam (01:15) sehingga pengumuman tampil
 * "dibuat 12 jam lalu". Helper di bawah bekerja dengan zona waktu lokal dan
 * harus menghasilkan epoch yang benar.
 */
class JadwalPengumumanTest {

    private val wib = ZoneId.of("Asia/Jakarta")

    @Test
    fun siangWibTersimpanSebagaiJamLokalYangBenar() {
        val epoch = gabungTanggalJam(LocalDate.of(2026, 12, 18), 13, 15, wib)

        // 13:15 WIB = 06:15 UTC (bukan 01:15 WIB / 18:15 UTC hari sebelumnya).
        assertEquals("2026-12-18T06:15:00Z", Instant.ofEpochMilli(epoch).toString())
        assertEquals(13, Instant.ofEpochMilli(epoch).atZone(wib).hour)
    }

    @Test
    fun gantiJamMempertahankanTanggalLokal() {
        val awal = gabungTanggalJam(LocalDate.of(2026, 12, 18), 13, 15, wib)
        val diubah = gantiJamJadwal(awal, 9, 30, wib)

        val hasil = Instant.ofEpochMilli(diubah).atZone(wib)
        assertEquals(LocalDate.of(2026, 12, 18), hasil.toLocalDate())
        assertEquals(9, hasil.hour)
        assertEquals(30, hasil.minute)
    }

    @Test
    fun gantiTanggalMempertahankanJamLokal() {
        val awal = gabungTanggalJam(LocalDate.of(2026, 12, 18), 13, 15, wib)
        val diubah = gantiTanggalJadwal(awal, LocalDate.of(2026, 12, 20), wib)

        val hasil = Instant.ofEpochMilli(diubah).atZone(wib)
        assertEquals(LocalDate.of(2026, 12, 20), hasil.toLocalDate())
        assertEquals(13, hasil.hour)
        assertEquals(15, hasil.minute)
    }

    @Test
    fun datePickerDibacaDalamUtcTidakBergeserSehari() {
        // Material3 DatePicker mengembalikan tengah malam UTC tanggal terpilih.
        val utcMillis = Instant.parse("2026-12-18T00:00:00Z").toEpochMilli()

        assertEquals(LocalDate.of(2026, 12, 18), tanggalDariPilihanDatePicker(utcMillis))
        // Di WIB, tengah malam UTC itu adalah pukul 07:00 tanggal yang sama.
        assertEquals(7, Instant.ofEpochMilli(utcMillis).atZone(wib).hour)
    }

    @Test
    fun tanggalKePilihanDatePickerBolakBalik() {
        val tanggal = LocalDate.of(2026, 12, 18)
        assertEquals(
            tanggal,
            tanggalDariPilihanDatePicker(tanggalKePilihanDatePicker(tanggal))
        )
    }
}
