package com.duelscan.app

import android.content.Context
import com.duelscan.app.data.CardRepository
import com.duelscan.app.data.local.AppDatabase
import com.duelscan.app.data.local.ImageStorageManager
import com.duelscan.app.data.local.SettingsDataStore
import com.duelscan.app.data.remote.YgoApi

class AppContainer(context: Context) {
    private val db = AppDatabase.create(context)
    val repository = CardRepository(YgoApi.create(), db.cards())
    val settings = SettingsDataStore(context)
    val images = ImageStorageManager(context)
}
