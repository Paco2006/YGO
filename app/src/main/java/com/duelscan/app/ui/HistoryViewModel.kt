package com.duelscan.app.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duelscan.app.AppContainer
import com.duelscan.app.data.local.ScannedCardEntity
import com.duelscan.app.domain.util.CsvExporter
import com.duelscan.app.domain.util.CsvRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date

enum class SortOrder(val label: String) {
    NEWEST("Newest"), PRICE_DESC("Price: High to Low"), PRICE_ASC("Price: Low to High"), NAME("Name A-Z")
}

data class HistoryUiState(
    val all: List<ScannedCardEntity> = emptyList(),
    val visible: List<ScannedCardEntity> = emptyList(),
    val query: String = "",
    val sort: SortOrder = SortOrder.NEWEST,
    val refreshing: Boolean = false,
) {
    val totalCards get() = all.sumOf { it.quantity }
    val totalValue get() = all.sumOf { it.unitValueEur * it.quantity }
}

class HistoryViewModel(private val c: AppContainer) : ViewModel() {
    private val query = MutableStateFlow("")
    private val sort = MutableStateFlow(SortOrder.NEWEST)
    private val refreshing = MutableStateFlow(false)
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages = _messages.asSharedFlow()

    val state = combine(c.repository.history, query, sort, refreshing) { all, q, s, busy ->
        val filtered = all.filter { e ->
            q.isBlank() || listOf(e.cardName, e.originalSetCode, e.notes).any { it.contains(q.trim(), true) }
        }
        val sorted = when (s) {
            SortOrder.NEWEST -> filtered.sortedByDescending { it.scannedAt }
            SortOrder.PRICE_DESC -> filtered.sortedByDescending { it.unitValueEur }
            SortOrder.PRICE_ASC -> filtered.sortedBy { it.unitValueEur }
            SortOrder.NAME -> filtered.sortedBy { it.cardName.lowercase() }
        }
        HistoryUiState(all, sorted, q, s, busy)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HistoryUiState())

    fun setQuery(value: String) { query.value = value }
    fun setSort(value: SortOrder) { sort.value = value }
    fun update(entry: ScannedCardEntity) { viewModelScope.launch { c.repository.update(entry) } }
    fun delete(entry: ScannedCardEntity) { viewModelScope.launch { c.repository.delete(entry) } }
    fun restore(entry: ScannedCardEntity) { viewModelScope.launch { c.repository.save(entry.copy(id = 0)) } }

    fun refreshPrices() {
        if (refreshing.value) return
        refreshing.value = true
        viewModelScope.launch {
            val message = try {
                val failed = c.repository.refreshPrices()
                if (failed == 0) "Prices updated" else "$failed cards could not be updated"
            } catch (e: Exception) {
                "Refresh failed: ${e.message}"
            }
            refreshing.value = false
            _messages.emit(message)
        }
    }

    fun exportCsv(context: Context) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                val rows = c.repository.all().map { e ->
                    CsvRow(
                        listOf(
                            e.cardName, e.originalSetCode, e.setName, e.rarity, e.condition, e.edition, e.language,
                            e.quantity, e.cardmarketEur, e.manualPriceEur, e.setPriceUsd, e.tcgplayerUsd, e.ebayUsd,
                            e.notes, DateFormat.getDateTimeInstance().format(Date(e.scannedAt))
                        )
                    )
                }
                File(context.cacheDir, "exports").apply { mkdirs() }
                    .resolve("duelscan-history.csv").apply { writeText(CsvExporter.toCsv(rows)) }
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
            val send = Intent(Intent.ACTION_SEND).setType("text/csv")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            send.clipData = ClipData.newRawUri("CSV", uri)
            context.startActivity(Intent.createChooser(send, "Export history"))
        }
    }
}
