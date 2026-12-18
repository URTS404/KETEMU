package org.umn.application_ketemu.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Utilitas jadwal pengumuman (epoch millis UTC).
 *
 * Dipisahkan dari layar agar konversi tanggal/jam lokal -> epoch millis bisa
 * diuji tanpa UI. Semua yang disimpan/dikirim ke server adalah epoch millis
 * absolut; tampilan selalu memakai zona waktu perangkat.
 *
 * Catatan bug: platform `TimePickerDialog` dapat mengembalikan jam 12-jam
 * bila pengaturan perangkat 12/24 jam tidak eksplisit (13:15 tersimpan 01:15
 * → pengumuman dianggap dibuat 12 jam lalu). Karena itu layar memakai
 * Material3 `TimePicker` 24 jam dan menggabungkan tanggal+jam di sini.
 */
fun gabungTanggalJam(
    tanggal: LocalDate,
    jam: Int,
    menit: Int,
    zona: ZoneId = ZoneId.systemDefault()
): Long = tanggal
    .atTime(LocalTime.of(jam.coerceIn(0, 23), menit.coerceIn(0, 59)))
    .atZone(zona)
    .toInstant()
    .toEpochMilli()

/** Ganti tanggal jadwal; jam & menit lokal dipertahankan. */
fun gantiTanggalJadwal(
    jadwal: Long,
    tanggal: LocalDate,
    zona: ZoneId = ZoneId.systemDefault()
): Long {
    val waktu = Instant.ofEpochMilli(jadwal).atZone(zona).toLocalTime()
    return gabungTanggalJam(tanggal, waktu.hour, waktu.minute, zona)
}

/** Ganti jam & menit lokal jadwal; tanggal lokal dipertahankan. */
fun gantiJamJadwal(
    jadwal: Long,
    jam: Int,
    menit: Int,
    zona: ZoneId = ZoneId.systemDefault()
): Long {
    val tanggal = Instant.ofEpochMilli(jadwal).atZone(zona).toLocalDate()
    return gabungTanggalJam(tanggal, jam, menit, zona)
}

/**
 * Tanggal lokal dari `selectedDateMillis` Material3 DatePicker.
 *
 * DatePicker memilih tanggal dalam UTC (tengah malam UTC), jadi harus dibaca
 * dengan [ZoneOffset.UTC] — bukan zona perangkat — agar tidak bergeser sehari.
 */
fun tanggalDariPilihanDatePicker(utcMillis: Long): LocalDate =
    Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()

/** Tanggal lokal -> `selectedDateMillis` awal untuk Material3 DatePicker. */
fun tanggalKePilihanDatePicker(tanggal: LocalDate): Long =
    tanggal.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
