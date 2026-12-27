package com.duelscan.app.ui.scan

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.duelscan.app.ui.ScanUiState
import com.duelscan.app.ui.ScanViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerificationSheet(state: ScanUiState, vm: ScanViewModel) {
    val draft = state.draft ?: return
    val q = draft.query
    ModalBottomSheet(onDismissRequest = vm::dismissDraft, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(if (draft.photo != null) "Check what was read" else "Search for a card", style = MaterialTheme.typography.titleLarge)
            draft.photo?.let {
                Image(it.asImageBitmap(), "Scanned card", Modifier.height(160.dp).align(Alignment.CenterHorizontally))
            }
            val caps = KeyboardOptions(capitalization = KeyboardCapitalization.Characters)
            OutlinedTextField(q.setCode, { vm.editQuery(q.copy(setCode = it)) }, Modifier.fillMaxWidth(),
                label = { Text("Set Code") }, singleLine = true, keyboardOptions = caps)
            OutlinedTextField(q.passcode, { vm.editQuery(q.copy(passcode = it.filter(Char::isDigit).take(8))) }, Modifier.fillMaxWidth(),
                label = { Text("Passcode") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            OutlinedTextField(q.name, { vm.editQuery(q.copy(name = it)) }, Modifier.fillMaxWidth(),
                label = { Text("Card Name") }, singleLine = true)
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            Button(vm::search, Modifier.fillMaxWidth(),
                enabled = !state.busy && (q.setCode.isNotBlank() || q.passcode.isNotBlank() || q.name.isNotBlank())
            ) { Text("Find card and prices") }
            if (draft.matches.isNotEmpty()) Text("Several cards match. Pick yours:")
            draft.matches.forEach { card ->
                ListItem(
                    headlineContent = { Text(card.name) },
                    supportingContent = { Text(card.type) },
                    leadingContent = { AsyncImage(card.imageUrl, null, Modifier.size(40.dp, 58.dp)) },
                    modifier = Modifier.clickable(enabled = !state.busy) { vm.pickMatch(card.id) }
                )
            }
        }
    }
}
