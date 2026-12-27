package com.duelscan.app.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.*
import com.duelscan.app.ui.history.HistoryDetailScreen
import com.duelscan.app.ui.history.HistoryScreen
import com.duelscan.app.ui.scan.*
import com.duelscan.app.ui.settings.SettingsScreen

private val tabs = listOf(
    Triple("scan", "Scan", Icons.Default.CameraAlt),
    Triple("history", "History", Icons.Default.History),
    Triple("settings", "Settings", Icons.Default.Settings),
)

@Composable
fun AppNavigation(scan: ScanViewModel, history: HistoryViewModel, settings: SettingsViewModel) {
    val nav = rememberNavController()
    val state by scan.state.collectAsStateWithLifecycle()
    val prefs by settings.settings.collectAsStateWithLifecycle()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    Surface {
        Scaffold(
            contentWindowInsets = WindowInsets(0),
            bottomBar = {
                if (tabs.any { it.first == route }) NavigationBar {
                    tabs.forEach { (dest, label, icon) ->
                        NavigationBarItem(route == dest, {
                            nav.navigate(dest) {
                                popUpTo(nav.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }, { Icon(icon, null) }, label = { Text(label) })
                    }
                }
            }
        ) { pad ->
            NavHost(nav, startDestination = "scan", modifier = Modifier.padding(pad)) {
                composable("scan") {
                    CameraScannerScreen(scan::recognize, scan::loadImage, scan::manualSearch, scan::showError)
                }
                composable("history") { HistoryScreen(history) { nav.navigate("detail/$it") } }
                composable("settings") { SettingsScreen(settings, history) }
                composable("crop") {
                    val image = state.cropImage
                    if (image != null) ImageCropScreen(image, scan::setCropImage, scan::recognize) { nav.popBackStack() }
                    else LaunchedEffect(Unit) { nav.popBackStack() }
                }
                composable("result") {
                    val result = state.result
                    if (result != null) CardResultScreen(
                        result, prefs, scan::selectPrinting, scan::editEntry, scan::save
                    ) { nav.popBackStack() }
                    else LaunchedEffect(Unit) { nav.popBackStack() }
                }
                composable("detail/{id}") { back ->
                    val items by history.state.collectAsStateWithLifecycle()
                    val id = back.arguments?.getString("id")?.toLongOrNull()
                    items.all.firstOrNull { it.id == id }?.let { entry ->
                        HistoryDetailScreen(entry, prefs, history::update) { nav.popBackStack() }
                    }
                }
            }
            // Declared after NavHost so the graph exists before the first event arrives.
            LaunchedEffect(Unit) {
                scan.events.collect { event ->
                    when (event) {
                        ScanEvent.OPEN_CROP -> nav.navigate("crop") { launchSingleTop = true }
                        ScanEvent.OPEN_RESULT -> nav.navigate("result") {
                            popUpTo("crop") { inclusive = true }
                            launchSingleTop = true
                        }
                        ScanEvent.OCR_SUCCESS ->
                            if (settings.settings.value.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
            }
        }
        if (state.busy && state.draft == null) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        }
        VerificationSheet(state, scan)
    }
    // Errors outside the sheet (camera, gallery import) show as a toast.
    LaunchedEffect(state.error) {
        val message = state.error
        if (message != null && state.draft == null) {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            scan.clearError()
        }
    }
}
