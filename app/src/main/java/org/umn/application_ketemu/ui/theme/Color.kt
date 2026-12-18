package org.umn.application_ketemu.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * ============================================================================
 *  Design tokens warna "Ketemu" — REMODEL WARNA (design/beranda-warna)
 *
 *  Sumber: design/beranda-warna (preview.html + build_beranda_warna.py).
 *  Semua tampilan terang & gelap memakai keluarga palet yang sama:
 *    - Teal  : #1F868E (utama), #4BA5A7 (terang/aksen), #387780 (pekat),
 *              #3E7C7A (gelap, ujung gradien), #6BC5C6 (teks brand di gelap)
 *    - Hangat: #F0B356 (emas), #F7A53F (amber), #F99732 (orange),
 *              #F3812A (orange pekat: badge, pin, ujung gradien Kehilangan)
 *    - Netral terang: latar #F1F9F8, kartu #FFFFFF, bidang lembut #E6F4F3,
 *      tint #DDF2F0, garis #D4EAE8 / #B9DFDC, teks #123C3E, sekunder #587B7B.
 *    - Netral gelap : latar #0A1D1E, kartu #10292A, lembut #17393A,
 *      tint #1D4445, garis #214A4B / #2E6162, teks #EAF7F5, sekunder #9AB9B7.
 * ============================================================================
 */

// ---------------------------------------------------------------- Merek / brand
/** Teal utama (identitas & aksi utama). */
val BrandTeal = Color(0xFF1F868E)

/** Teal pekat — tekanan tombol / teks teal di atas latar terang. */
val BrandTealDark = Color(0xFF387780)

/** Teal terang — aksen sekunder, gradien, ikon verified. */
val BrandTealLight = Color(0xFF4BA5A7)

/** Teal gelap — ujung gradien Menemukan/Auto-Match, teks di atas bidang lembut. */
val BrandTealDeep = Color(0xFF3E7C7A)

/** Teal terang untuk teks brand di tema gelap. */
val BrandTealBright = Color(0xFF6BC5C6)

/** Orange pekat: badge notifikasi, pin lokasi, ujung gradien Kehilangan. */
val BrandOrange = Color(0xFFF3812A)

/** Orange terang (gradien hangat). */
val BrandOrangeDark = Color(0xFFF99732)

/** Amber hangat (tengah gradien Kehilangan). */
val BrandAmber = Color(0xFFF7A53F)

/** Emas hangat: badge Auto-Match, CTA banner, badge status di pos. */
val BrandGold = Color(0xFFF0B356)

/** Sand (pasir) — aksen lembut. */
val BrandSand = Color(0xFFCBB87B)

/** Bidang lembut teal (light): kotak logo, lonceng, thumbnail. */
val BrandTealSoft = Color(0xFFE6F4F3)

/** Tint teal (light): pill/chip aktif, badge kategori. */
val BrandTealTint = Color(0xFFDDF2F0)

/** Latar emas lembut (light). */
val BrandOrangeSoft = Color(0xFFFFF4E0)

/** Teks di atas latar emas lembut (light). */
val BrandGoldInk = Color(0xFF9A5817)

/** Latar aplikasi (light): #F1F9F8. */
val BrandCanvas = Color(0xFFF1F9F8)

// ===================== LIGHT SCHEME =====================
val LightPrimary = BrandTeal
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = BrandTealTint
val LightOnPrimaryContainer = Color(0xFF123C3E)

val LightSecondary = BrandTealLight
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = BrandTealSoft
val LightOnSecondaryContainer = Color(0xFF123C3E)

val LightTertiary = BrandOrange
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = BrandOrangeSoft
val LightOnTertiaryContainer = BrandGoldInk

val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF410002)

val LightBackground = BrandCanvas
val LightOnBackground = Color(0xFF123C3E)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF123C3E)
val LightSurfaceVariant = BrandTealSoft
val LightOnSurfaceVariant = Color(0xFF587B7B)
val LightSurfaceContainerLow = Color(0xFFF7FCFB)
val LightSurfaceContainer = BrandTealSoft
val LightSurfaceContainerHigh = BrandTealTint
val LightSurfaceContainerHighest = Color(0xFFD4EAE8)
val LightOutline = Color(0xFFB9DFDC)
val LightOutlineVariant = Color(0xFFD4EAE8)

// ===================== DARK SCHEME =====================
val DarkPrimary = Color(0xFF4BA5A7)
val DarkOnPrimary = Color(0xFF06282A)
val DarkPrimaryContainer = Color(0xFF1D4445)
val DarkOnPrimaryContainer = Color(0xFF6BC5C6)

val DarkSecondary = Color(0xFF4BA5A7)
val DarkOnSecondary = Color(0xFF06282A)
val DarkSecondaryContainer = Color(0xFF1E4748)
val DarkOnSecondaryContainer = Color(0xFF6BC5C6)

val DarkTertiary = BrandGold
val DarkOnTertiary = Color(0xFF1C2B2A)
val DarkTertiaryContainer = Color(0xFF3A2E16)
val DarkOnTertiaryContainer = Color(0xFFF0B356)

val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD6)

val DarkBackground = Color(0xFF0A1D1E)
val DarkOnBackground = Color(0xFFEAF7F5)
val DarkSurface = Color(0xFF10292A)
val DarkOnSurface = Color(0xFFEAF7F5)
val DarkSurfaceVariant = Color(0xFF17393A)
val DarkOnSurfaceVariant = Color(0xFF9AB9B7)
val DarkSurfaceContainerLow = Color(0xFF0E2526)
val DarkSurfaceContainer = Color(0xFF10292A)
val DarkSurfaceContainerHigh = Color(0xFF17393A)
val DarkSurfaceContainerHighest = Color(0xFF1D4445)
val DarkOutline = Color(0xFF2E6162)
val DarkOutlineVariant = Color(0xFF214A4B)

/*
 * ===================== WARNA STATUS BARANG ====================
 * Dipetakan dari alur tracking pada PRD:
 * Dilaporkan -> Diserahkan ke Pos -> Siap Diambil -> Selesai Diklaim
 * Ditambah dua state khusus fitur offline-first. Semua diselaraskan dengan
 * palet baru: teal untuk pos, emas untuk siap diambil, hijau-teal untuk selesai.
 */
val StatusReportedLight = Color(0xFF587B7B)
val StatusReportedDark = Color(0xFF9AB9B7)

val StatusAtPosLight = Color(0xFF1F868E)
val StatusAtPosDark = Color(0xFF6BC5C6)

val StatusReadyLight = Color(0xFF9A5817)
val StatusReadyDark = Color(0xFFF0B356)

val StatusDoneLight = Color(0xFF1E7A5B)
val StatusDoneDark = Color(0xFF7FD9B4)

val StatusPendingSyncLight = Color(0xFF9A5817)
val StatusPendingSyncDark = Color(0xFFF0B356)

/*
 * ===================== TONE PANEL ADMIN ====================
 * Kartu ringkasan dashboard admin memakai latar pastel dengan teks/ikon
 * bernada pekat dari keluarga palet yang sama (teal + emas + netral).
 */
val AdminToneMintContainerLight = Color(0xFFDDF2F0)
val AdminToneMintContentLight = Color(0xFF123C3E)
val AdminToneMintContainerDark = Color(0xFF1D4445)
val AdminToneMintContentDark = Color(0xFF6BC5C6)

val AdminToneAmberContainerLight = Color(0xFFFFF4E0)
val AdminToneAmberContentLight = Color(0xFF9A5817)
val AdminToneAmberContainerDark = Color(0xFF3A2E16)
val AdminToneAmberContentDark = Color(0xFFF0B356)

val AdminToneSlateContainerLight = Color(0xFFE5ECEC)
val AdminToneSlateContentLight = Color(0xFF36595A)
val AdminToneSlateContainerDark = Color(0xFF1B3334)
val AdminToneSlateContentDark = Color(0xFFB6CDCB)

val AdminToneBlueContainerLight = Color(0xFFDCEAF2)
val AdminToneBlueContentLight = Color(0xFF1F4A63)
val AdminToneBlueContainerDark = Color(0xFF15303C)
val AdminToneBlueContentDark = Color(0xFFB3D3E4)

val AdminToneVioletContainerLight = Color(0xFFE9E4F4)
val AdminToneVioletContentLight = Color(0xFF43376B)
val AdminToneVioletContainerDark = Color(0xFF262238)
val AdminToneVioletContentDark = Color(0xFFD6CBF2)

/** Latar kartu panel admin (light putih, dark surface #10292A). */
val AdminCardLight = Color(0xFFFFFFFF)
val AdminCardDark = Color(0xFF10292A)

/*
 * ===================== GRADIEN ====================
 * Dipakai tombol hero pada Beranda: "Saya Kehilangan" (gold→amber→orange)
 * dan "Saya Menemukan" (teal terang→teal→teal gelap), serta banner Auto-Match.
 */
val GradienKehilangan = listOf(BrandGold, BrandAmber, BrandOrange)
val GradienMenemukan = listOf(BrandTealLight, BrandTeal, BrandTealDeep)
val GradienAutoMatch = listOf(BrandTeal, BrandTealDeep)
