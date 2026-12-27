package com.duelscan.app.domain.util

data class CsvRow(val values: List<Any?>)

object CsvExporter {
    val header = listOf(
        "Name", "Set Code", "Set Name", "Rarity", "Condition", "Edition", "Language", "Quantity",
        "Cardmarket Baseline EUR", "My Price EUR", "Set Price USD", "TCGplayer USD", "eBay USD",
        "Notes", "Scanned At"
    )

    private fun cell(v: Any?): String {
        var s = v?.toString().orEmpty()
        // Stop spreadsheet apps from running OCR'd or typed text as a formula.
        if (v is String && s.firstOrNull() in listOf('=', '+', '-', '@')) s = "'$s"
        return "\"" + s.replace("\"", "\"\"") + "\""
    }

    fun toCsv(rows: List<CsvRow>): String =
        "\uFEFF" + (listOf(header) + rows.map { it.values })
            .joinToString("\r\n") { row -> row.joinToString(",") { cell(it) } }
}
