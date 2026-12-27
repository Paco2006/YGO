package com.duelscan.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scanned_cards")
data class ScannedCardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cardId: Long,
    val cardName: String,
    val originalSetCode: String,
    val setName: String,
    val rarity: String,
    val setPriceUsd: Double?,
    val cardmarketEur: Double?,
    val tcgplayerUsd: Double?,
    val ebayUsd: Double?,
    val manualPriceEur: Double? = null,
    val condition: String,
    val edition: String,
    val language: String,
    val quantity: Int = 1,
    val notes: String = "",
    val thumbnailPath: String?,
    val artworkUrl: String?,
    val scannedAt: Long = System.currentTimeMillis(),
    val priceUpdatedAt: Long = System.currentTimeMillis(),
) {
    /** The user's own price wins over the card-wide baseline. */
    val unitValueEur: Double get() = manualPriceEur ?: cardmarketEur ?: 0.0
}
