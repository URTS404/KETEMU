package org.umn.application_ketemu.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.umn.application_ketemu.R

/**
 * Tipografi Ketemu (Material 3).
 *
 * Dua keluarga huruf, mengikuti purwarupa interaktif:
 *  - **Nunito** (ExtraBold/Black) untuk judul & merek — karakternya ramah,
 *    sejalan dengan maskot KETEMU.
 *  - **Plus Jakarta Sans** untuk teks isi, tombol, dan label — netral serta
 *    tetap terbaca di ukuran kecil.
 *
 * Keduanya berkas variabel (weight axis) yang ikut di dalam APK (±450 KB),
 * jadi tidak ada unduhan saat aplikasi pertama dibuka dan tampilannya tetap
 * sama walau perangkat sedang luring.
 *
 * Kedua berkas TTF tersebut adalah *variable font*: satu berkas memuat seluruh
 * rentang berat — Nunito 200–1000, Plus Jakarta Sans 200–800.
 *
 * Instance bawaan sebuah variable font adalah berat paling ringan yang
 * tersedia (Nunito: ExtraLight 200). Kalau berat hanya ditulis sebagai
 * FontWeight, judul akan tampil tipis karena sumbu `wght` tidak ikut disetel.
 * Karena itu setiap berat didaftarkan bersama [FontVariation]-nya sendiri
 * sehingga Nunito benar-benar tampil 800–900 seperti di purwarupa.
 */
private fun fontVariabel(resId: Int, weight: Int) = Font(
    resId = resId,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight))
)

private val Nunito = FontFamily(
    fontVariabel(R.font.nunito, 400),
    fontVariabel(R.font.nunito, 500),
    fontVariabel(R.font.nunito, 600),
    fontVariabel(R.font.nunito, 700),
    fontVariabel(R.font.nunito, 800),
    fontVariabel(R.font.nunito, 900)
)

private val PlusJakarta = FontFamily(
    fontVariabel(R.font.plus_jakarta_sans, 400),
    fontVariabel(R.font.plus_jakarta_sans, 500),
    fontVariabel(R.font.plus_jakarta_sans, 600),
    fontVariabel(R.font.plus_jakarta_sans, 700),
    fontVariabel(R.font.plus_jakarta_sans, 800)
)

/** Dipakai untuk nama merek "KETEMU" dan judul besar. */
val BrandFontFamily = Nunito

/** Dipakai untuk teks isi aplikasi. */
val BodyFontFamily = PlusJakarta

val KetemuTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = Nunito,
        fontWeight = FontWeight.Black,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = Nunito,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 27.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = Nunito,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 23.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = Nunito,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakarta,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakarta,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakarta,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakarta,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PlusJakarta,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakarta,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakarta,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakarta,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.2.sp
    )
)
