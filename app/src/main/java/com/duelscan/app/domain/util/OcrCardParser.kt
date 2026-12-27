package com.duelscan.app.domain.util

import com.duelscan.app.domain.model.CardLanguage

/** Platform-independent OCR line so the parser can be unit tested. */
data class OcrLine(val text: String, val top: Int, val left: Int, val width: Int, val height: Int)

data class ParsedCard(val setCode: String, val passcode: String, val name: String)

object OcrCardParser {
    // prefix - optional region - number. O/I/L are tolerated in the number and repaired.
    private val SET_CODE = Regex(
        """\b([A-Z0-9]{2,5})\s?[-–—]\s?((?:EN|DE|FR|IT|SP|ES|PT|[EGFISPAK])?)(SE?[0-9OIL]{1,2}|[0-9OIL]{3})\b"""
    )
    private val PASSCODE = Regex("""\b\d{8}\b""")
    private val NOT_NAMES = setOf("SPELL CARD", "TRAP CARD", "LIGHT", "DARK", "EARTH", "WATER", "FIRE", "WIND", "DIVINE", "SPELL", "TRAP")

    fun parse(lines: List<OcrLine>): ParsedCard {
        val ordered = lines.sortedWith(compareBy({ it.top }, { it.left }))
        return ParsedCard(findSetCode(ordered), findPasscode(ordered), findName(ordered))
    }

    fun findSetCode(lines: List<OcrLine>): String =
        lines.firstNotNullOfOrNull { findSetCode(it.text) }.orEmpty()

    fun findSetCode(text: String): String? =
        SET_CODE.findAll(text.uppercase()).firstNotNullOfOrNull { m ->
            val (prefix, region, raw) = m.destructured
            val series = if (raw.startsWith("S")) raw.takeWhile { it == 'S' || it == 'E' } else ""
            val digits = raw.removePrefix(series)
            val valid = prefix.any { it.isLetter() } && digits.any { it.isDigit() }
            if (!valid) null
            else "$prefix-$region$series" + digits.replace('O', '0').replace('I', '1').replace('L', '1')
        }

    private fun findPasscode(lines: List<OcrLine>): String =
        lines.asReversed().firstNotNullOfOrNull { PASSCODE.find(it.text)?.value }.orEmpty()

    private fun findName(lines: List<OcrLine>): String =
        lines.firstOrNull { line ->
            val t = line.text.trim()
            t.count { it.isLetter() } >= 3 && line.width > line.height &&
                t.uppercase().trim('[', ']', ' ') !in NOT_NAMES &&
                findSetCode(t) == null && PASSCODE.find(t) == null
        }?.text?.trim().orEmpty()

    private fun split(code: String): Triple<String, String, String>? {
        val m = SET_CODE.matchEntire(code.trim().uppercase()) ?: return null
        val (prefix, region, number) = m.destructured
        return Triple(prefix, region, number)
    }

    /** Lookup candidates: the printed code first, then English fallbacks. */
    fun lookupCandidates(code: String): List<String> {
        val original = code.trim().uppercase()
        val (prefix, region, number) = split(original) ?: return listOf(original).filter { it.isNotEmpty() }
        return if (region.isEmpty()) listOf(original)
        else listOf(original, "$prefix-EN$number", "$prefix-$number").distinct()
    }

    /** True when two codes are the same printing in different languages. */
    fun samePrinting(a: String, b: String): Boolean {
        val x = split(a) ?: return a.equals(b, ignoreCase = true)
        val y = split(b) ?: return false
        return x.first == y.first && x.third == y.third
    }

    fun detectLanguage(code: String): CardLanguage? = when (split(code)?.second) {
        "EN", "E", "A" -> CardLanguage.EN
        "DE", "G" -> CardLanguage.DE
        "FR", "F" -> CardLanguage.FR
        "IT", "I" -> CardLanguage.IT
        "ES", "SP", "S" -> CardLanguage.ES
        "PT", "P" -> CardLanguage.PT
        else -> null
    }
}
