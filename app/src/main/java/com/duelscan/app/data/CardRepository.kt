package com.duelscan.app.data

import com.duelscan.app.data.local.ScannedCardDao
import com.duelscan.app.data.local.ScannedCardEntity
import com.duelscan.app.data.remote.CardDto
import com.duelscan.app.data.remote.SetInfoDto
import com.duelscan.app.data.remote.YgoApi
import com.duelscan.app.domain.model.*
import com.duelscan.app.domain.util.OcrCardParser
import retrofit2.HttpException
import java.io.IOException

sealed interface LookupResult {
    data class Found(val card: CardDetails, val selected: Printing?, val scannedCode: String) : LookupResult
    data class Matches(val cards: List<CardSummary>) : LookupResult
    data object NotFound : LookupResult
}

class CardRepository(private val api: YgoApi, private val dao: ScannedCardDao) {
    val history = dao.observeAll()

    /** YGOPRODeck answers "no match" with HTTP 400; treat that as null. */
    private suspend fun <T> orNull(call: suspend () -> T): T? = try {
        call()
    } catch (e: HttpException) {
        if (e.code() == 400) null else throw IOException("Card service error ${e.code()}")
    }

    suspend fun lookup(query: ScanQuery): LookupResult {
        val code = query.setCode.trim().uppercase()
        var setInfo: SetInfoDto? = null
        for (candidate in OcrCardParser.lookupCandidates(code)) {
            setInfo = orNull { api.setInfo(candidate) }
            if (setInfo != null) break
        }
        setInfo?.let { info -> card(info.id)?.let { return found(it, code, info) } }

        query.passcode.trim().toLongOrNull()?.let { id -> card(id)?.let { return found(it, code, null) } }

        val name = query.name.trim()
        if (name.isEmpty()) return LookupResult.NotFound
        var cards = orNull { api.cardsByName(name) }?.data.orEmpty()
        val language = OcrCardParser.detectLanguage(code)?.name?.lowercase()
        // The API offers localized names for these languages only (not Spanish).
        if (cards.isEmpty()) {
            val languages = if (language in listOf("de", "fr", "it", "pt")) listOf(language) else listOf("de", "fr", "it", "pt")
            for (l in languages) {
                cards = orNull { api.cardsByName(name, l) }?.data.orEmpty()
                if (cards.isNotEmpty()) break
            }
        }
        val exact = cards.singleOrNull() ?: cards.firstOrNull { it.name.equals(name, true) }
        return when {
            exact != null -> byId(exact.id, code)
            cards.isEmpty() -> LookupResult.NotFound
            else -> LookupResult.Matches(cards.take(50).map {
                CardSummary(it.id, it.nameEn ?: it.name, it.type, it.images.firstOrNull()?.url)
            })
        }
    }

    suspend fun byId(id: Long, code: String): LookupResult =
        card(id)?.let { found(it, code.trim().uppercase(), null) } ?: LookupResult.NotFound

    private suspend fun card(id: Long): CardDto? = orNull { api.cardById(id) }?.data?.firstOrNull()

    private fun price(s: String?) = s?.toDoubleOrNull()?.takeIf { it > 0 }

    private fun CardDto.toDetails(): CardDetails {
        val p = prices.firstOrNull()
        return CardDetails(
            id, nameEn ?: name, type, desc, images.firstOrNull()?.url,
            sets.map { Printing(it.setCode, it.setName, it.setRarity, price(it.setPrice)) },
            price(p?.cardmarket), price(p?.tcgplayer), price(p?.ebay)
        )
    }

    private fun found(dto: CardDto, code: String, info: SetInfoDto?): LookupResult.Found {
        val card = dto.toDetails()
        val matching = card.printings.filter { code.isNotEmpty() && OcrCardParser.samePrinting(it.setCode, code) }
        val selected = matching.firstOrNull { it.rarity == info?.setRarity }
            ?: matching.firstOrNull()
            // Without a code match only pick automatically if there is nothing to choose.
            ?: card.printings.singleOrNull()?.takeIf { code.isEmpty() }
        return LookupResult.Found(card, selected, code.ifEmpty { selected?.setCode.orEmpty() })
    }

    suspend fun save(entity: ScannedCardEntity): Long = dao.insert(entity)
    suspend fun update(entity: ScannedCardEntity) = dao.update(entity)
    suspend fun delete(entity: ScannedCardEntity) = dao.delete(entity)
    suspend fun deleteAll() = dao.deleteAll()
    suspend fun all() = dao.getAll()

    /** Returns how many distinct cards could not be refreshed. */
    suspend fun refreshPrices(): Int {
        var failed = 0
        dao.getAll().groupBy { it.cardId }.forEach { (id, rows) ->
            val card = try { card(id)?.toDetails() } catch (e: IOException) { null }
            if (card == null) { failed++; return@forEach }
            // Re-read so edits or deletes made during the refresh are not overwritten.
            val ids = rows.map { it.id }.toSet()
            dao.getAll().filter { it.id in ids }.forEach { row ->
                val printing = card.printings.firstOrNull {
                    it.rarity == row.rarity && OcrCardParser.samePrinting(it.setCode, row.originalSetCode)
                }
                dao.update(
                    row.copy(
                        cardmarketEur = card.cardmarketEur ?: row.cardmarketEur,
                        tcgplayerUsd = card.tcgplayerUsd ?: row.tcgplayerUsd,
                        ebayUsd = card.ebayUsd ?: row.ebayUsd,
                        setPriceUsd = printing?.priceUsd ?: row.setPriceUsd,
                        priceUpdatedAt = System.currentTimeMillis(),
                    )
                )
            }
        }
        return failed
    }
}
