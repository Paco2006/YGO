package com.duelscan.app.ui.scan

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.duelscan.app.domain.model.AppSettings
import com.duelscan.app.domain.model.Printing
import com.duelscan.app.domain.util.OcrCardParser
import com.duelscan.app.ui.ResultState
import com.duelscan.app.ui.components.*
import java.io.File

private fun label(p: Printing) = "${p.setCode} · ${p.rarity} · ${p.setName}"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardResultScreen(
    result: ResultState, settings: AppSettings, onPrinting: (Printing) -> Unit,
    onEntry: (com.duelscan.app.data.local.ScannedCardEntity) -> Unit, onSave: () -> Unit, onBack: () -> Unit,
) {
    val card = result.card
    val entry = result.entry
    var showAll by remember(card.id) { mutableStateOf(false) }
    val matching = card.printings.filter { OcrCardParser.samePrinting(it.setCode, result.scannedCode) }
    val options = if (showAll || matching.isEmpty()) card.printings else matching
    Scaffold(topBar = {
        TopAppBar({ Text(card.name, maxLines = 1) }, navigationIcon = {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        })
    }) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.Center) {
                entry.thumbnailPath?.let { AsyncImage(File(it), "Your photo", Modifier.weight(1f).height(240.dp)) }
                AsyncImage(card.imageUrl, "Official artwork", Modifier.weight(1f).height(240.dp))
            }
            Text(card.type, style = MaterialTheme.typography.labelLarge)
            if (card.printings.isNotEmpty()) {
                val selected = if (entry.rarity.isEmpty()) "Choose your printing"
                else "${entry.originalSetCode} · ${entry.rarity} · ${entry.setName}"
                Dropdown("Set and rarity", selected, options, ::label, onPick = onPrinting)
                if (matching.isNotEmpty() && matching.size < card.printings.size) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Show all printings", Modifier.weight(1f))
                        Switch(showAll, { showAll = it })
                    }
                }
                if (matching.isEmpty() && result.scannedCode.isNotEmpty()) {
                    Text("Code ${result.scannedCode} is not listed for this card. Pick a printing manually.",
                        color = MaterialTheme.colorScheme.error)
                }
            }
            PriceCards(entry.cardmarketEur, entry.setPriceUsd, entry.tcgplayerUsd, entry.ebayUsd)
            RedirectButtons(entry, settings)
            CollectorFields(entry, onEntry)
            Button(onSave, Modifier.fillMaxWidth(), enabled = entry.id == 0L) {
                Text(if (entry.id == 0L) "Save to History" else "Saved to History")
            }
            Text(card.description, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
