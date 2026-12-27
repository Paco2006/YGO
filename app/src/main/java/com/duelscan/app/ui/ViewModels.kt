package com.duelscan.app.ui

import android.app.Application
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.duelscan.app.DuelScanApp

object ViewModels {
    fun factory(application: Application) = viewModelFactory {
        val c = (application as DuelScanApp).container
        initializer { ScanViewModel(c) }
        initializer { HistoryViewModel(c) }
        initializer { SettingsViewModel(c) }
    }
}
