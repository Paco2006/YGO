package com.duelscan.app.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import com.duelscan.app.domain.model.*
import com.duelscan.app.ui.HistoryViewModel
import com.duelscan.app.ui.SettingsViewModel
import com.duelscan.app.ui.components.Dropdown
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
private fun Toggle(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(value, onChange)
    }
}

@Composable
private fun Section(title: String) =
    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

@OptIn(ExperimentalCoilApi::class)
@Composable
fun SettingsScreen(vm: SettingsViewModel, history: HistoryViewModel) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirm by remember { mutableStateOf(false) }
    var keyword by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Section("Appearance")
        Dropdown("Theme Mode", s.themeMode.label, ThemeMode.entries, { it.label }) { v -> vm.update { it.copy(themeMode = v) } }
        Dropdown("Accent Color", s.accent.label, Accent.entries, { it.label }) { v -> vm.update { it.copy(accent = v) } }

        Section("Scanning and card defaults")
        Dropdown("Default Condition", s.condition.label, Condition.entries, { it.label }) { v -> vm.update { it.copy(condition = v) } }
        Dropdown("Default Language", s.language.label, CardLanguage.entries, { it.label }) { v -> vm.update { it.copy(language = v) } }
        Dropdown("Default Edition", s.edition.label, Edition.entries, { it.label }) { v -> vm.update { it.copy(edition = v) } }
        Toggle("Auto-save confirmed scans to History", s.autoSave) { v -> vm.update { it.copy(autoSave = v) } }
        Toggle("Haptic feedback on successful scan", s.haptics) { v -> vm.update { it.copy(haptics = v) } }

        Section("Redirects")
        Toggle("Open links in In-App Custom Tab", s.customTabs) { v -> vm.update { it.copy(customTabs = v) } }
        Toggle("Auto-copy Set Code to clipboard", s.autoCopy) { v -> vm.update { it.copy(autoCopy = v) } }
        OutlinedTextField(
            keyword ?: s.extraKeyword,
            { text -> keyword = text; vm.update { it.copy(extraKeyword = text) } },
            Modifier.fillMaxWidth(), singleLine = true, label = { Text("Extra Google search keyword") }
        )

        Section("Data and storage")
        OutlinedButton({ history.exportCsv(context) }, Modifier.fillMaxWidth()) { Text("Export History to CSV") }
        OutlinedButton({
            scope.launch(Dispatchers.IO) {
                context.imageLoader.diskCache?.clear()
                context.imageLoader.memoryCache?.clear()
            }
        }, Modifier.fillMaxWidth()) { Text("Clear Cached Artwork") }
        Button({ confirm = true }, Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        ) { Text("Delete All Scan History") }
        Text("Card data and prices: YGOPRODeck. Not affiliated with Konami or Cardmarket.", style = MaterialTheme.typography.bodySmall)
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Delete all history?") },
            text = { Text("All scans and saved photos will be removed. This cannot be undone.") },
            confirmButton = { TextButton({ vm.deleteHistory(); confirm = false }) { Text("Delete all") } },
            dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } }
        )
    }
}
