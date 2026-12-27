package com.duelscan.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duelscan.app.ui.*
import com.duelscan.app.ui.theme.DuelTheme

class MainActivity : ComponentActivity() {
    private val scan: ScanViewModel by viewModels { ViewModels.factory(application) }
    private val history: HistoryViewModel by viewModels { ViewModels.factory(application) }
    private val settings: SettingsViewModel by viewModels { ViewModels.factory(application) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleShare(intent)
        setContent {
            val prefs by settings.settings.collectAsStateWithLifecycle()
            DuelTheme(prefs.themeMode, prefs.accent) { AppNavigation(scan, history, settings) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShare(intent)
    }

    private fun handleShare(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND || intent.type?.startsWith("image/") != true) return
        IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let(scan::loadImage)
    }
}
