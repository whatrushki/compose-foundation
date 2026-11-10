package app.what.foundation.auth.sso

import android.accounts.Account
import android.accounts.AccountManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import app.what.foundation.auth.model.WhatAccount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidSsoBridge(
    private val context: Context
) : WhatSsoBridge {

    companion object {
        const val ACCOUNT_TYPE = "app.what.id"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_DISPLAY_NAME = "display_name"
        private const val KEY_USERNAME = "username"
        private const val KEY_AVATAR_URL = "avatar_url"
        private const val KEY_TELEGRAM_ID = "telegram_id"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_ID_TOKEN = "id_token"
    }

    private val accountManager: AccountManager by lazy {
        AccountManager.get(context)
    }

    override suspend fun getSystemAccounts(): List<SsoSystemAccount> = withContext(Dispatchers.IO) {
        try {
            val accounts = accountManager.getAccountsByType(ACCOUNT_TYPE)
            accounts.mapNotNull { account ->
                val userId = accountManager.getUserData(account, KEY_USER_ID)
                    ?: if (account.name.isNotBlank()) account.name else return@mapNotNull null

                SsoSystemAccount(
                    userId = userId,
                    username = accountManager.getUserData(account, KEY_USERNAME) ?: account.name,
                    displayName = accountManager.getUserData(account, KEY_DISPLAY_NAME),
                    avatarUrl = accountManager.getUserData(account, KEY_AVATAR_URL),
                    telegramId = accountManager.getUserData(account, KEY_TELEGRAM_ID),
                    refreshToken = accountManager.getUserData(account, KEY_REFRESH_TOKEN),
                    idToken = accountManager.getUserData(account, KEY_ID_TOKEN)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    override suspend fun saveAccountToSystem(account: WhatAccount): Unit = withContext(Dispatchers.IO) {
        try {
            val systemAccountName = account.username?.ifBlank { null } ?: account.userId
            val systemAccount = Account(systemAccountName, ACCOUNT_TYPE)

            val existing = accountManager.getAccountsByType(ACCOUNT_TYPE)
                .firstOrNull { it.name == systemAccountName || accountManager.getUserData(it, KEY_USER_ID) == account.userId }

            val targetAccount = existing ?: systemAccount

            val userData = Bundle().apply {
                putString(KEY_USER_ID, account.userId)
                putString(KEY_DISPLAY_NAME, account.displayName ?: "")
                putString(KEY_USERNAME, account.username ?: "")
                putString(KEY_AVATAR_URL, account.avatarUrl ?: "")
                putString(KEY_TELEGRAM_ID, account.telegramId ?: "")
                putString(KEY_REFRESH_TOKEN, account.tokens.refreshToken)
                putString(KEY_ID_TOKEN, account.tokens.idToken ?: "")
            }

            if (existing == null) {
                try {
                    accountManager.addAccountExplicitly(targetAccount, null, userData)
                } catch (se: SecurityException) {
                    // Happens when the app does not share the same signature as the authenticator service
                    println("AndroidSsoBridge: SecurityException on addAccountExplicitly - running as client app without authenticator signature: ${se.message}")
                }
            } else {
                try {
                    accountManager.setUserData(targetAccount, KEY_USER_ID, account.userId)
                    accountManager.setUserData(targetAccount, KEY_DISPLAY_NAME, account.displayName ?: "")
                    accountManager.setUserData(targetAccount, KEY_USERNAME, account.username ?: "")
                    accountManager.setUserData(targetAccount, KEY_AVATAR_URL, account.avatarUrl ?: "")
                    accountManager.setUserData(targetAccount, KEY_TELEGRAM_ID, account.telegramId ?: "")
                    accountManager.setUserData(targetAccount, KEY_REFRESH_TOKEN, account.tokens.refreshToken)
                    accountManager.setUserData(targetAccount, KEY_ID_TOKEN, account.tokens.idToken ?: "")
                } catch (se: SecurityException) {
                    println("AndroidSsoBridge: SecurityException on setUserData: ${se.message}")
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                try {
                    accountManager.setAccountVisibility(targetAccount, null, AccountManager.VISIBILITY_VISIBLE)
                } catch (_: Exception) {}
            }
        } catch (_: Exception) {}
    }

    override suspend fun removeAccountFromSystem(userId: String): Unit = withContext(Dispatchers.IO) {
        try {
            val accounts = accountManager.getAccountsByType(ACCOUNT_TYPE)
            for (acc in accounts) {
                if (accountManager.getUserData(acc, KEY_USER_ID) == userId || acc.name == userId) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                        accountManager.removeAccountExplicitly(acc)
                    }
                }
            }
        } catch (_: Exception) {}
    }

    override suspend fun getAuthToken(account: SsoSystemAccount, clientId: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val sysAcc = accountManager.getAccountsByType(ACCOUNT_TYPE)
                .firstOrNull { accountManager.getUserData(it, KEY_USER_ID) == account.userId || it.name == account.username }
                ?: error("System account not found")

            val token = accountManager.peekAuthToken(sysAcc, clientId)
            if (!token.isNullOrBlank()) {
                token
            } else {
                error("No cached token for $clientId")
            }
        }
    }
}
