package com.duelscan.app.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duelscan.app.AppContainer
import com.duelscan.app.data.LookupResult
import com.duelscan.app.data.local.CardTextRecognizer
import com.duelscan.app.data.local.ScannedCardEntity
import com.duelscan.app.domain.model.*
import com.duelscan.app.domain.util.OcrCardParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class Draft(val query: ScanQuery, val photo: Bitmap?, val matches: List<CardSummary> = emptyList())
data class ResultState(val card: CardDetails, val scannedCode: String, val entry: ScannedCardEntity)
data class ScanUiState(
    val cropImage: Bitmap? = null,
    val draft: Draft? = null,
    val result: ResultState? = null,
    val busy: Boolean = false,
    val error: String? = null,
)

enum class ScanEvent { OPEN_CROP, OPEN_RESULT, OCR_SUCCESS }

class ScanViewModel(private val c: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(ScanUiState())
    val state = _state.asStateFlow()
    private val _events = Channel<ScanEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()
    private val recognizer = CardTextRecognizer()
    private val saveLock = Mutex()
    private var job: Job? = null

    private fun launchTask(block: suspend () -> Unit) {
        job?.cancel()
        _state.update { it.copy(busy = true, error = null) }
        job = viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = if (e is java.net.UnknownHostException) "No internet connection." else e.message
                _state.update { it.copy(error = msg ?: "Something went wrong.") }
            }
            _state.update { it.copy(busy = false) }
        }
    }

    fun loadImage(uri: Uri) = launchTask {
        val bitmap = c.images.decodeUpright(uri)
        _state.update { it.copy(cropImage = bitmap, draft = null) }
        _events.send(ScanEvent.OPEN_CROP)
    }

    fun setCropImage(bitmap: Bitmap) = _state.update { it.copy(cropImage = bitmap) }

    fun recognize(photo: Bitmap) = launchTask {
        val parsed = recognizer.read(photo)
        val query = ScanQuery(parsed.setCode, parsed.passcode, parsed.name)
        _state.update { it.copy(draft = Draft(query, photo)) }
        if (parsed.setCode.isNotEmpty() || parsed.passcode.isNotEmpty()) _events.send(ScanEvent.OCR_SUCCESS)
    }

    fun manualSearch() = _state.update { it.copy(draft = Draft(ScanQuery(), null), error = null) }

    fun editQuery(query: ScanQuery) = _state.update { s ->
        s.copy(draft = s.draft?.copy(query = query, matches = emptyList()), error = null)
    }

    fun dismissDraft() {
        job?.cancel()
        _state.update { it.copy(draft = null, busy = false, error = null) }
    }

    fun showError(message: String) = _state.update { it.copy(error = message) }
    fun clearError() = _state.update { it.copy(error = null) }

    fun search() {
        val draft = _state.value.draft ?: return
        launchTask { handle(c.repository.lookup(draft.query), draft) }
    }

    fun pickMatch(id: Long) {
        val draft = _state.value.draft ?: return
        launchTask { handle(c.repository.byId(id, draft.query.setCode), draft) }
    }

    private suspend fun handle(found: LookupResult, draft: Draft) {
        when (found) {
            LookupResult.NotFound -> _state.update { it.copy(error = "No card found. Check the set code, passcode or name.") }
            is LookupResult.Matches -> _state.update { it.copy(draft = draft.copy(matches = found.cards)) }
            is LookupResult.Found -> {
                val prefs = c.settings.settings.first()
                val card = found.card
                val p = found.selected
                val code = found.scannedCode
                val entry = ScannedCardEntity(
                    cardId = card.id, cardName = card.name, originalSetCode = code,
                    setName = p?.setName.orEmpty(), rarity = p?.rarity.orEmpty(), setPriceUsd = p?.priceUsd,
                    cardmarketEur = card.cardmarketEur, tcgplayerUsd = card.tcgplayerUsd, ebayUsd = card.ebayUsd,
                    condition = prefs.condition.name, edition = prefs.edition.name,
                    language = (OcrCardParser.detectLanguage(code) ?: prefs.language).name,
                    thumbnailPath = draft.photo?.let { c.images.saveThumbnail(it) },
                    artworkUrl = card.imageUrl,
                )
                _state.update { it.copy(result = ResultState(card, code, entry), draft = null) }
                _events.send(ScanEvent.OPEN_RESULT)
                if (prefs.autoSave) persist()
            }
        }
    }

    fun selectPrinting(p: Printing) {
        val result = _state.value.result ?: return
        val code = if (OcrCardParser.samePrinting(result.scannedCode, p.setCode)) result.scannedCode else p.setCode
        editEntry(
            result.entry.copy(
                originalSetCode = code, setName = p.setName, rarity = p.rarity, setPriceUsd = p.priceUsd,
                language = OcrCardParser.detectLanguage(code)?.name ?: result.entry.language,
            )
        )
    }

    fun editEntry(entry: ScannedCardEntity) {
        _state.update { s -> s.copy(result = s.result?.copy(entry = entry.copy(id = s.result.entry.id))) }
        if (_state.value.result?.entry?.id != 0L) save()
    }

    fun save() {
        viewModelScope.launch { persist() }
    }

    private suspend fun persist() = saveLock.withLock {
        val entry = _state.value.result?.entry ?: return@withLock
        if (entry.id == 0L) {
            val id = c.repository.save(entry)
            _state.update { s ->
                val r = s.result
                if (r?.entry?.scannedAt == entry.scannedAt) s.copy(result = r.copy(entry = r.entry.copy(id = id))) else s
            }
            // Apply any edit made while the insert was running.
            _state.value.result?.entry?.takeIf { it.id == id }?.let { c.repository.update(it) }
        } else c.repository.update(entry)
    }
}
