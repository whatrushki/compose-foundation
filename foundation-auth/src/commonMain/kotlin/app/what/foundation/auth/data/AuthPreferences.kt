package app.what.foundation.auth.data

import app.what.foundation.auth.model.AccountRegistry
import app.what.foundation.auth.model.WhatAccount
import app.what.foundation.data.settings.KeyValueStorage
import app.what.foundation.data.settings.PreferenceEncryptor
import app.what.foundation.data.settings.PreferenceStorage

class AuthPreferences(
    storage: KeyValueStorage,
    encryptor: PreferenceEncryptor? = null
) : PreferenceStorage(storage, encryptor) {

    // Hardware-encrypted multi-account registry
    val accounts = model<AccountRegistry>(
        key = "what_auth_accounts",
        defaultValue = AccountRegistry(),
        title = "Сохранённые аккаунты",
        isEncrypted = true
    )

    // Client device installation ID
    val deviceId = string(
        key = "what_auth_device_id",
        defaultValue = "",
        title = "ID устройства"
    )

    // Human-readable device name (e.g. "Samsung S24")
    val deviceName = string(
        key = "what_auth_device_name",
        defaultValue = "",
        title = "Имя устройства"
    )

    fun getRegistry(): AccountRegistry = accounts.get() ?: AccountRegistry()

    fun updateRegistry(transform: (AccountRegistry) -> AccountRegistry) {
        val current = getRegistry()
        val updated = transform(current)
        accounts.set(updated)
    }

    fun getActiveAccount(): WhatAccount? = getRegistry().activeAccount

    fun saveAccount(account: WhatAccount, makeActive: Boolean = true) {
        updateRegistry { it.withAccount(account, makeActive) }
    }

    fun removeAccount(userId: String) {
        updateRegistry { it.withoutAccount(userId) }
    }

    fun setActiveAccount(userId: String) {
        updateRegistry { it.withActive(userId) }
    }

    fun clearAll() {
        accounts.set(AccountRegistry())
    }
}
