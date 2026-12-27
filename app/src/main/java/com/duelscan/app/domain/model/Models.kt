package com.duelscan.app.domain.model

enum class Condition(val label: String) { MT("MT"), NM("NM"), EX("EX"), GD("GD"), LP("LP"), PL("PL"), PO("PO") }
enum class Edition(val label: String) { FIRST("1st Edition"), UNLIMITED("Unlimited"), LIMITED("Limited") }
enum class CardLanguage(val label: String) { EN("EN"), DE("DE"), FR("FR"), IT("IT"), ES("ES"), PT("PT") }
enum class ThemeMode(val label: String) { SYSTEM("System Default"), LIGHT("Light"), DARK("Dark"), AMOLED("AMOLED Pure Black") }
enum class Accent(val label: String) {
    DYNAMIC("Dynamic (Material You)"), DARK_MAGICIAN("Dark Magician"),
    BLUE_EYES("Blue-Eyes"), MILLENNIUM("Millennium Gold")
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accent: Accent = Accent.DARK_MAGICIAN,
    val condition: Condition = Condition.NM,
    val language: CardLanguage = CardLanguage.EN,
    val edition: Edition = Edition.UNLIMITED,
    val autoSave: Boolean = true,
    val haptics: Boolean = true,
    val customTabs: Boolean = true,
    val autoCopy: Boolean = false,
    val extraKeyword: String = "",
)

data class Printing(val setCode: String, val setName: String, val rarity: String, val priceUsd: Double?)

data class CardDetails(
    val id: Long,
    val name: String,
    val type: String,
    val description: String,
    val imageUrl: String?,
    val printings: List<Printing>,
    val cardmarketEur: Double?,
    val tcgplayerUsd: Double?,
    val ebayUsd: Double?,
)

data class CardSummary(val id: Long, val name: String, val type: String, val imageUrl: String?)

/** What the user confirmed in the verification sheet. */
data class ScanQuery(val setCode: String = "", val passcode: String = "", val name: String = "")
