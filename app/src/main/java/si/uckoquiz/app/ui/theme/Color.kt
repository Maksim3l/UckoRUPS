package si.uckoquiz.app.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * Barvna shema za srednješolce: manj nasičene, "resnejše" barve in nevtralno ozadje.
 * Barva predmeta je samo poudarek (glava poglavja, krogci na poti), glavni gumbi so v barvi UckoInk.
 */

// Glavna barva aplikacije (gumbi, izbrani zavihek)
val UckoInk = Color(0xFF3A4BC8)     // Bitna matematika

// Barve predmetov
val UckoOrange = Color(0xFFE07A3F)   // Matematika
val UckoBlue = Color(0xFF3B6FD8)     // Angleščina
val UckoGreen = Color(0xFF2E9E6A)    // Kemija
val UckoRose = Color(0xFFC2477F)     // Fizika

// Barve za igro in učno pot
val UckoGold = Color(0xFFE3A81B)     // opravljene lekcije, zvezdice
val UckoRed = Color(0xFFD64545)      // napačen odgovor, srčki
val LockedGrey = Color(0xFFC3C8D0)   // zaklenjene lekcije
val UckoHighSchool = Color(0xFF5B45B8) // naslov poglavja za srednješolsko vsebino

// Pravilno / napačno (povratna informacija pri nalogah)
val CorrectTone = Color(0xFF2E9E6A)
val CorrectSoft = Color(0xFFE3F4EB)
val WrongSoft = Color(0xFFFBE7E7)

// Ozadje in besedilo
val BackgroundLight = Color(0xFFF5F6F8)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFECEEF2)
val OutlineLight = Color(0xFFDDE1E7)
val TextDark = Color(0xFF1A1D23)
val TextMutedLight = Color(0xFF5F6673)

val BackgroundDark = Color(0xFF111318)
val SurfaceDark = Color(0xFF1B1E25)
val SurfaceVariantDark = Color(0xFF252932)
val OutlineDark = Color(0xFF353A45)
val TextLight = Color(0xFFEDEFF3)
val TextMutedDark = Color(0xFFA3AAB6)

// Predmeti: dve barvi za preliv na kartici. Prva je barva predmeta tudi drugod (glava, učna pot, gumbi).
// Belo besedilo ima na obeh kontrast vsaj 4,5 : 1.
private val SubjectGradients = mapOf(
    "bit" to listOf(Color(0xFF3730A3), Color(0xFF7C3AED)),      // indigo v vijolično
    "dis" to listOf(Color(0xFF9D174D), Color(0xFFE11D48)),      // škrlatna v rdečo
    "splet" to listOf(Color(0xFF1D4ED8), Color(0xFF0E7490)),    // modra v turkizno
    "rups" to listOf(Color(0xFF065F46), Color(0xFF4D7C0F)),     // smaragdna v limetno
    "elektro" to listOf(Color(0xFFC2410C), Color(0xFFA16207)),  // oranžna v zlato
)

/** Preliv za kartico predmeta. */
fun subjectGradient(subjectId: String): List<Color> =
    SubjectGradients[subjectId] ?: subjectColor(subjectId).let { listOf(it, it) }

/** Barva predmeta po njegovem id-ju. */
fun subjectColor(subjectId: String): Color = SubjectGradients[subjectId]?.first() ?: when (subjectId) {
    "mat" -> UckoOrange
    "nar" -> UckoGreen
    "fiz" -> UckoRose
    else -> Color.Gray
}
