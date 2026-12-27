package com.duelscan.app.ui.history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.duelscan.app.data.local.ScannedCardEntity
import com.duelscan.app.domain.model.AppSettings
import com.duelscan.app.ui.components.*
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryDetailScreen(entry: ScannedCardEntity, settings: AppSettings, onChange: (ScannedCardEntity) -> Unit, onBack: () -> Unit) {
    Scaffold(topBar = {
        TopAppBar({ Text(entry.cardName, maxLines = 1) }, navigationIcon = {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        })
    }) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth()) {
                entry.thumbnailPath?.let { AsyncImage(File(it), "Your photo", Modifier.weight(1f).height(260.dp)) }
                AsyncImage(entry.artworkUrl, "Official artwork", Modifier.weight(1f).height(260.dp))
            }
            Text("${entry.originalSetCode} · ${entry.rarity} · ${entry.setName}")
            PriceCards(entry.cardmarketEur, entry.setPriceUsd, entry.tcgplayerUsd, entry.ebayUsd)
            RedirectButtons(entry, settings)
            CollectorFields(entry, onChange)
        }
    }
}
