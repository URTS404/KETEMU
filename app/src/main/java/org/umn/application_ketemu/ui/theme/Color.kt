package org.umn.application_ketemu.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * ============================================================================
 *  Design tokens warna "Ketemu"
 *
 *  Sumber: purwarupa interaktif KETEMU (Purwarupa Interaktif KETEMU.html).
 *  Paletnya sama dengan logo, hanya per nilai hex disamakan dengan purwarupa
 *  agar hasil Compose identik dengan desain yang disetujui:
 *    - Teal Kepercayaan : #1D8A99 (utama), #156E7A (tekanan), #26A6B5 (terang)
 *    - Oranye-Gold Hangat: #F7941D (aksi), #DF7D0A (tekanan), #FDB813 (gold)
 *    - Latar lembut      : #E7F6F8 (tealSoft), #FFF6E6 (orangeSoft), #F6FAFB
 * ============================================================================
 */

/** Teal utama (identitas/trust). */
val BrandTeal = Color(0xFF1D8A99)

/** Teal lebih pekat — dipakai untuk teks/ikon di atas latar terang, dan tombol utama. */
val BrandTealDark = Color(0xFF156E7A)

/** Teal terang untuk gradien dan dark theme. */
val BrandTealLight = Color(0xFF26A6B5)

/** Teal sangat pekat (dipakai gradien header pada purwarupa). */
val BrandTealDeep = Color(0xFF134E57)

/** Orange aksen: HANYA untuk aksi utama (Lapor / Klaim / Serahkan). */
val BrandOrange = Color(0xFFF7941D)

/** Orange tekanan / gradien bawah. */
val BrandOrangeDark = Color(0xFFDF7D0A)

/** Gold hangat untuk badge poin dan aksen gradien. */
val BrandGold = Color(0xFFFDB813)

/** Latar lembut bernuansa teal (chip aktif, kartu info). */
val BrandTealSoft = Color(0xFFE7F6F8)

/** Latar lembut bernuansa orange (badge poin, peringatan lembut). */
val BrandOrangeSoft = Color(0xFFFFF6E6)

/** Latar aplikasi (purwarupa: #F6FAFB). */
val BrandCanvas = Color(0xFFF6FAFB)

// ===================== LIGHT SCHEME =====================
val LightPrimary = BrandTealDark
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = BrandTealSoft
val LightOnPrimaryContainer = BrandTealDeep

val LightSecondary = BrandTeal
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = BrandTealSoft
val LightOnSecondaryContainer = BrandTealDeep

val LightTertiary = BrandOrange
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = BrandOrangeSoft
val LightOnTertiaryContainer = Color(0xFF5A3200)

val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF410002)

val LightBackground = BrandCanvas
val LightOnBackground = Color(0xFF0F1B1D)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF0F1B1D)
val LightSurfaceVariant = Color(0xFFDCEBEE)
val LightOnSurfaceVariant = Color(0xFF3F4B4D)
val LightSurfaceContainer = Color(0xFFEEF7F8)
val LightSurfaceContainerHigh = Color(0xFFE7F1F3)
val LightSurfaceContainerHighest = Color(0xFFE1ECEE)
val LightOutline = Color(0xFFB4C7CB)
val LightOutlineVariant = Color(0xFFD6E3E6)

// ===================== DARK SCHEME =====================
val DarkPrimary = Color(0xFF7FD3DE)
val DarkOnPrimary = Color(0xFF00363A)
val DarkPrimaryContainer = Color(0xFF00565B)
val DarkOnPrimaryContainer = Color(0xFFA6EEF3)

val DarkSecondary = Color(0xFFB0CBCD)
val DarkOnSecondary = Color(0xFF1B3436)
val DarkSecondaryContainer = Color(0xFF324B4D)
val DarkOnSecondaryContainer = Color(0xFFCCE8EA)

val DarkTertiary = Color(0xFFFFB868)
val DarkOnTertiary = Color(0xFF452B00)
val DarkTertiaryContainer = Color(0xFF5E3C00)
val DarkOnTertiaryContainer = Color(0xFFFFDDB6)

val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD6)

val DarkBackground = Color(0xFF0E1515)
val DarkOnBackground = Color(0xFFDEE4E3)
val DarkSurface = Color(0xFF121B1C)
val DarkOnSurface = Color(0xFFDEE4E3)
val DarkSurfaceVariant = Color(0xFF3F4949)
val DarkOnSurfaceVariant = Color(0xFFBEC8C8)
val DarkSurfaceContainer = Color(0xFF1A2222)
val DarkSurfaceContainerHigh = Color(0xFF242C2C)
val DarkSurfaceContainerHighest = Color(0xFF2F3737)
val DarkOutline = Color(0xFF899393)
val DarkOutlineVariant = Color(0xFF3F4949)

/*
 * ===================== WARNA STATUS BARANG =====================
 * Dipetakan dari alur tracking pada PRD:
 * Dilaporkan -> Diserahkan ke Pos -> Siap Diambil -> Selesai Diklaim
 * Ditambah dua state khusus fitur offline-first.
 */
val StatusReportedLight = Color(0xFF5F6B69)
val StatusReportedDark = Color(0xFFBEC8C8)

val StatusAtPosLight = BrandTealDark
val StatusAtPosDark = Color(0xFF6FE3EF)

val StatusReadyLight = Color(0xFF2E7D32)
val StatusReadyDark = Color(0xFF8BDA8F)

val StatusDoneLight = Color(0xFF1B5E20)
val StatusDoneDark = Color(0xFF6FCB74)

val StatusPendingSyncLight = Color(0xFFB35C00)
val StatusPendingSyncDark = Color(0xFFFFB868)

/*
 * ===================== TONE PANEL ADMIN =====================
 * Kartu ringkasan dashboard admin memakai latar pastel dengan teks/ikon
 * bernada pekat dari keluarga warna yang sama. Tujuannya: empat kartu angka
 * tetap mudah dibedakan tanpa keluar dari palet brand (teal + orange).
 */
val AdminToneMintContainerLight = Color(0xFFDDF3E9)
val AdminToneMintContentLight = Color(0xFF0F5138)
val AdminToneMintContainerDark = Color(0xFF16352B)
val AdminToneMintContentDark = Color(0xFFA9E7CF)

val AdminToneAmberContainerLight = Color(0xFFFBEBC9)
val AdminToneAmberContentLight = Color(0xFF6B4A00)
val AdminToneAmberContainerDark = Color(0xFF352A12)
val AdminToneAmberContentDark = Color(0xFFF3D49C)

val AdminToneSlateContainerLight = Color(0xFFE7E8EC)
val AdminToneSlateContentLight = Color(0xFF33383E)
val AdminToneSlateContainerDark = Color(0xFF262B2C)
val AdminToneSlateContentDark = Color(0xFFDCE3E2)

val AdminToneBlueContainerLight = Color(0xFFDEE9FB)
val AdminToneBlueContentLight = Color(0xFF173A70)
val AdminToneBlueContainerDark = Color(0xFF16273D)
val AdminToneBlueContentDark = Color(0xFFC2D6F5)

val AdminToneVioletContainerLight = Color(0xFFEDE8FB)
val AdminToneVioletContentLight = Color(0xFF3F2E75)
val AdminToneVioletContainerDark = Color(0xFF262038)
val AdminToneVioletContentDark = Color(0xFFD9CDF7)

/** Latar kartu panel admin (lebih putih dari latar layar). */
val AdminCardLight = Color(0xFFFFFFFF)
val AdminCardDark = Color(0xFF131B1B)

/*
 * ===================== GRADIEN PURWARUPA =====================
 * Dipakai tombol hero pada Beranda: "Saya Kehilangan" (gold→orange) dan
 * "Saya Menemukan" (cyan→teal). Disimpan sebagai daftar agar urutan warna
 * konsisten di seluruh aplikasi.
 */
val GradienKehilangan = listOf(Color(0xFFFDB813), BrandOrange, BrandOrangeDark)
val GradienMenemukan = listOf(BrandTealLight, BrandTeal, BrandTealDark)
val GradienAutoMatch = listOf(BrandTealDeep, BrandTeal, BrandTealLight)
