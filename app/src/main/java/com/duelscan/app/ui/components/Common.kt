package com.duelscan.app.ui.components

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.duelscan.app.data.local.ScannedCardEntity
import com.duelscan.app.domain.model.*
import com.duelscan.app.domain.util.ExternalLinkBuilder
import java.util.Locale

fun eur(v: Double?) = v?.let { String.format(Locale.GERMANY, "%.2f €", it) } ?: "n/a"
fun usd(v: Double?) = v?.let { String.format(Locale.US, "$%.2f", it) } ?: "n/a"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Dropdown(label: String, selected: String, options: List<T>, text: (T) -> String, modifier: Modifier = Modifier, onPick: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(open, { open = it }, modifier) {
        OutlinedTextField(
            value = selected, onValueChange = {}, readOnly = true, label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
        )
        ExposedDropdownMenu(open, { open = false }) {
            options.forEach { o -> DropdownMenuItem({ Text(text(o)) }, { open = false; onPick(o) }) }
        }
    }
}

@Composable
fun PriceCards(cardmarket: Double?, setPrice: Double?, tcg: Double?, ebay: Double?) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Cardmarket Baseline (EUR)", style = MaterialTheme.typography.titleSmall)
            Text(eur(cardmarket), style = MaterialTheme.typography.displaySmall)
            Text("Card-wide figure. It is not specific to your set, rarity or condition.", style = MaterialTheme.typography.bodySmall)
        }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        listOf("Set printing" to setPrice, "TCGplayer" to tcg, "eBay" to ebay).forEach { (label, value) ->
            Column {
                Text(label, style = MaterialTheme.typography.labelMedium)
                Text(usd(value), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

private fun open(context: Context, url: String, settings: AppSettings, code: String) {
    if (settings.autoCopy && code.isNotBlank()) {
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Set code", code))
    }
    try {
        if (settings.customTabs) CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(url))
        else context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No browser installed", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun RedirectButtons(entry: ScannedCardEntity, settings: AppSettings) {
    val context = LocalContext.current
    val name = entry.cardName
    val code = entry.originalSetCode
    val full = Modifier.fillMaxWidth()
    fun go(url: String) = open(context, url, settings, code)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Button({ go(ExternalLinkBuilder.googlePrice(name, code, entry.rarity, settings.extraKeyword)) }, full) {
            Text("Google Price on Cardmarket")
        }
        FilledTonalButton({ go(ExternalLinkBuilder.googleDirect(name, code, settings.extraKeyword)) }, full) {
            Text("Google Direct Cardmarket Page")
        }
        OutlinedButton({ go(ExternalLinkBuilder.cardmarket(name, code)) }, full) { Text("Open Cardmarket Europe Search") }
        TextButton({ go(ExternalLinkBuilder.cardmarket(name, "")) }, full) { Text("Search Cardmarket by card name") }
        OutlinedButton({ go(ExternalLinkBuilder.ebaySold(name, code)) }, full) { Text("Check eBay Sold Listings") }
    }
}

/** Collector metadata editor, shared by the result and history screens. */
@Composable
fun CollectorFields(entry: ScannedCardEntity, onChange: (ScannedCardEntity) -> Unit) {
    var notes by remember(entry.scannedAt) { mutableStateOf(entry.notes) }
    var price by remember(entry.scannedAt) { mutableStateOf(entry.manualPriceEur?.toString().orEmpty()) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Dropdown("Condition", entry.condition, Condition.entries, { it.label }, Modifier.weight(1f)) {
                onChange(entry.copy(condition = it.name))
            }
            Dropdown("Language", entry.language, CardLanguage.entries, { it.label }, Modifier.weight(1f)) {
                onChange(entry.copy(language = it.name))
            }
        }
        val edition = Edition.entries.firstOrNull { it.name == entry.edition }?.label ?: entry.edition
        Dropdown("Edition", edition, Edition.entries, { it.label }) { onChange(entry.copy(edition = it.name)) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Quantity", Modifier.weight(1f))
            IconButton({ onChange(entry.copy(quantity = entry.quantity - 1)) }, enabled = entry.quantity > 1) {
                Icon(Icons.Default.Remove, "Decrease quantity")
            }
            Text("${entry.quantity}", style = MaterialTheme.typography.titleLarge)
            IconButton({ onChange(entry.copy(quantity = entry.quantity + 1)) }) { Icon(Icons.Default.Add, "Increase quantity") }
        }
        OutlinedTextField(
            price,
            { price = it; onChange(entry.copy(manualPriceEur = it.replace(',', '.').toDoubleOrNull()?.takeIf { v -> v >= 0 })) },
            label = { Text("My price in € (optional)") },
            supportingText = { Text("Used for your collection value instead of the baseline") },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            notes, { notes = it; onChange(entry.copy(notes = it)) },
            label = { Text("Notes") }, modifier = Modifier.fillMaxWidth()
        )
    }
}
