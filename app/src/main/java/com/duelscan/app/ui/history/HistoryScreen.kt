package com.duelscan.app.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.duelscan.app.data.local.ScannedCardEntity
import com.duelscan.app.ui.HistoryViewModel
import com.duelscan.app.ui.SortOrder
import com.duelscan.app.ui.components.CollectorFields
import com.duelscan.app.ui.components.eur
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(vm: HistoryViewModel, onOpen: (Long) -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Card(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Total Cards: ${state.totalCards}")
                        Text(eur(state.totalValue), style = MaterialTheme.typography.headlineMedium)
                        Text("Estimated Collection Value", style = MaterialTheme.typography.bodySmall)
                    }
                    if (state.refreshing) CircularProgressIndicator()
                    else TextButton(vm::refreshPrices) { Text("Refresh Prices") }
                }
            }
            OutlinedTextField(state.query, vm::setQuery, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Search name, set code or notes") })
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SortOrder.entries.forEach { FilterChip(state.sort == it, { vm.setSort(it) }, { Text(it.label) }) }
            }
            if (state.visible.isEmpty()) {
                Text(if (state.all.isEmpty()) "No scans yet. Scan a card to start your collection." else "Nothing matches your search.")
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.visible, key = { it.id }) { item ->
                    HistoryRow(item, onOpen = { onOpen(item.id) }, onEdit = { editing = item.id }, onDelete = {
                        vm.delete(item)
                        scope.launch {
                            val action = snackbar.showSnackbar("${item.cardName} deleted", "Undo", duration = SnackbarDuration.Long)
                            if (action == SnackbarResult.ActionPerformed) vm.restore(item)
                        }
                    })
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
    state.all.firstOrNull { it.id == editing }?.let { entry ->
        ModalBottomSheet({ editing = null }) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) { CollectorFields(entry, vm::update) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryRow(item: ScannedCardEntity, onOpen: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val delete by rememberUpdatedState(onDelete)
    val swipe = rememberSwipeToDismissBoxState(confirmValueChange = {
        if (it != SwipeToDismissBoxValue.Settled) { delete(); true } else false
    })
    SwipeToDismissBox(swipe, backgroundContent = {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer).padding(16.dp)) {
            Icon(Icons.Default.Delete, "Delete", Modifier.align(Alignment.CenterEnd))
        }
    }) {
        ListItem(
            headlineContent = { Text(item.cardName) },
            supportingContent = {
                Text("${item.originalSetCode} ${item.rarity}\n${item.condition} · ${item.language} · ×${item.quantity} · ${eur(item.unitValueEur)}")
            },
            leadingContent = { AsyncImage(item.thumbnailPath?.let(::File) ?: item.artworkUrl, null, Modifier.size(48.dp, 70.dp)) },
            trailingContent = { IconButton(onEdit) { Icon(Icons.Default.Edit, "Edit") } },
            modifier = Modifier.clickable(onClick = onOpen)
        )
    }
}
