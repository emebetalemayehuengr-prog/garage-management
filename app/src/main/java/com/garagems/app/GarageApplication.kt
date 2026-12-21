package com.garagems.app

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.garagems.app.data.local.GarageDatabase
import com.garagems.app.data.remote.GarageApiClient
import com.garagems.app.data.repository.GarageRepository

val Context.garageDataStore: DataStore<Preferences> by preferencesDataStore(name = "garagems_prefs")

class GarageApplication : Application() {
    val database: GarageDatabase by lazy { GarageDatabase.getInstance(this) }
    val apiClient: GarageApiClient by lazy { GarageApiClient() }
    val repository: GarageRepository by lazy {
        GarageRepository(
            dao = database.garageDao(),
            apiClient = apiClient,
            dataStore = applicationContext.garageDataStore
        )
    }
}
