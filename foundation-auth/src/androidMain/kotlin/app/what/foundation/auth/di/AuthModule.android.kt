package app.what.foundation.auth.di

import android.content.Context
import app.what.foundation.auth.data.AuthPreferences
import app.what.foundation.data.settings.AndroidKeyValueStorage
import app.what.foundation.data.settings.AndroidPreferenceEncryptor

fun createAndroidAuthPreferences(context: Context): AuthPreferences {
    val prefs = context.getSharedPreferences("what_auth_secure", Context.MODE_PRIVATE)
    val storage = AndroidKeyValueStorage(prefs)
    val encryptor = AndroidPreferenceEncryptor(keyAlias = "what_auth_keystore_key")
    val authPrefs = AuthPreferences(storage, encryptor)
    if (authPrefs.deviceName.get().isNullOrBlank()) {
        val model = android.os.Build.MODEL ?: ""
        val manufacturer = (android.os.Build.MANUFACTURER ?: "").replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        val name = when {
            model.isBlank() -> "Android Device"
            manufacturer.isBlank() -> model
            model.startsWith(manufacturer, ignoreCase = true) -> model
            else -> "$manufacturer $model"
        }
        authPrefs.deviceName.set(name)
    }
    return authPrefs
}

fun createAndroidSsoBridge(context: Context): app.what.foundation.auth.sso.WhatSsoBridge {
    return app.what.foundation.auth.sso.AndroidSsoBridge(context)
}
