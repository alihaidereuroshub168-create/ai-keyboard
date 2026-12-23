package com.hamza.ai_keyboard.ime

/**
 * Key rows for each layout. Every key is a single character, except the special
 * keys at the end of a row.
 *
 * The prompt gives the English and Roman Urdu rows as four rows and the Urdu
 * layout as four rows. A standard four-row phone keyboard has 10 + 9 + 9 + 11
 * letters. The bottom row (space and symbols) is added separately.
 */
object KeyboardLayout {

    val englishRows: List<List<Char>> = listOf(
        listOf('q', 'w', 'e', 'r', 't', 'y', 'u', 'i', 'o', 'p'),
        listOf('a', 's', 'd', 'f', 'g', 'h', 'j', 'k', 'l'),
        listOf('z', 'x', 'c', 'v', 'b', 'n', 'm'),
    )

    /** Roman Urdu uses the same letters as English. */
    val romanUrduRows: List<List<Char>> = englishRows

    val urduRows: List<List<String>> = listOf(
        listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ہ", "خ", "ح"),
        listOf("ش", "س", "ی", "ب", "ل", "ا", "ت", "ن", "م", "ک"),
        listOf("ج", "چ", "ط", "ز", "ر", "ذ", "ڈ", "د", "پ"),
        listOf("و", "ڑ", "ے", "گ", "ھ", "ں", "ؤ", "ئ", "آ", "۔"),
    )

    val modes: List<Pair<String, String>> = listOf(
        "en" to "English",
        "roman_urdu" to "Roman Urdu",
        "ur" to "اردو",
    )

    fun rowsFor(mode: String): List<List<Char>> = when (mode) {
        "ur" -> urduRows.map { row -> row.map { it.first() as Char } }
        else -> if (mode == "roman_urdu") romanUrduRows else englishRows
    }
}
